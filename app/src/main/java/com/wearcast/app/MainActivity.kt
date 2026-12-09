package com.wearcast.app
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.app.TimePickerDialog
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import android.location.LocationManager
import android.Manifest
import android.content.pm.PackageManager
import android.os.CancellationSignal
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.location.Geocoder
import java.util.Locale
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
 private var data by mutableStateOf("")
 private var status by mutableStateOf("Search for a city")
 private var city by mutableStateOf("")
 private val prefs by lazy { getPreferences(0) }
 private var mode by mutableStateOf("city")
 private var requestId = 0
 private var locationSignal: CancellationSignal? = null
 private var aqi by mutableStateOf(-1)
 private var savedPlaces by mutableStateOf<List<Place>>(emptyList())
 private var lastRefresh by mutableStateOf(0L)
 private var defaultCity by mutableStateOf("")
 private var activeCity by mutableStateOf("")
 private fun cacheKey(name:String)= "forecast:"+name
 private fun showCache(name:String){val key=cacheKey(name);data=prefs.getString(key,"") ?: "";city=name;aqi=prefs.getInt(key+":aqi",-1);lastRefresh=prefs.getLong(key+":updated",0);status=if(data.isEmpty())"Loading forecast" else "Cached forecast"}
 private var suggestions by mutableStateOf<List<Place>>(emptyList())
 private var searchStatus by mutableStateOf("")
 private val handler=Handler(Looper.getMainLooper())
 private var searchTask:Runnable?=null
 private var searchId=0
 private data class Place(val name:String,val lat:Double,val lon:Double)
 private fun refresh() {
 if(mode=="live") locate()
 else if(prefs.contains("lat")) load(prefs.getString("lat","0")!!.toDouble(),prefs.getString("lon","0")!!.toDouble(),prefs.getString("savedCity","")!!)
 else status="Choose a city in Settings."
 }
 override fun onStart(){ super.onStart(); refresh() }
 override fun onStop(){ requestId++; locationSignal?.cancel(); super.onStop() }
 private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
 if(granted && mode=="live") locate() else status="Location unavailable; choose a city in Settings."
 }
 private fun locate() {
 if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){status="Allow location in Settings.";return}
 locationSignal?.cancel()
 val token=++requestId
 status="Finding location..."
 val lm=getSystemService(LOCATION_SERVICE) as LocationManager
 val cached=lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
 var finished=false
 fun accept(l:android.location.Location?,fallback:Boolean){
 if(finished || token!=requestId || mode!="live")return
 finished=true
 locationSignal?.cancel()
 if(l!=null) load(l.latitude,l.longitude,if(fallback)"Last known location" else "Current location")
 else if(prefs.contains("liveLat")) load(prefs.getString("liveLat","0")!!.toDouble(),prefs.getString("liveLon","0")!!.toDouble(),"Last known location")
 else status="Location unavailable. Enable device location or choose a city; tap Refresh to retry."
 }
 handler.postDelayed({accept(cached,true)},12000)
 try {
 val providers=lm.getProviders(true).filter{it==LocationManager.NETWORK_PROVIDER || it==LocationManager.GPS_PROVIDER || it=="fused"}
 if(providers.isEmpty()){accept(cached,true);return}
 if(Build.VERSION.SDK_INT>=30){
 val signal=CancellationSignal();locationSignal=signal
 providers.forEach{provider->runCatching{lm.getCurrentLocation(provider,signal,mainExecutor){if(it!=null)accept(it,false)}}}
 } else {
 val listener=object:android.location.LocationListener{
 override fun onLocationChanged(location:android.location.Location){lm.removeUpdates(this);accept(location,false)}
 override fun onProviderEnabled(provider:String){}
 override fun onProviderDisabled(provider:String){}
 override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
 }
 providers.forEach{provider->runCatching{lm.requestSingleUpdate(provider,listener,mainLooper)}}
 handler.postDelayed({lm.removeUpdates(listener)},12000)
 }
 } catch(e:Exception){accept(cached,true)}
 }
 private fun checkUpdates(){
 thread {
 val message=runCatching{
 val release=request("https://api.github.com/repos/roshanravan/WearCast/releases/latest")
 val tag=release.getString("tag_name")
 val parts=tag.removePrefix("v").split(".").map{it.toIntOrNull()?:0}
 val newer=(parts.getOrElse(0){0}>1)||(parts.getOrElse(0){0}==1 && (parts.getOrElse(1){0}>0 || parts.getOrElse(2){0}>1))
 if(newer)"Update available: "+tag else "You have the latest published version."
 }.getOrDefault("Unable to check for updates. The repository may still be private or no release is published.")
 runOnUiThread{if(!isFinishing && !isDestroyed)android.app.AlertDialog.Builder(this).setTitle("WearCast updates").setMessage(message).setPositiveButton("Open releases"){_,_->startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/roshanravan/WearCast/releases")))}.setNegativeButton("Close",null).show()}
 }
 }
 private fun request(url:String):JSONObject {
 val c=URL(url).openConnection(); c.connectTimeout=15000; c.readTimeout=15000
 return JSONObject(c.getInputStream().bufferedReader().use { it.readText() })
 }
 private fun search(q:String) {
 val token=++searchId
 searchTask?.let{handler.removeCallbacks(it)}
 suggestions=emptyList()
 if(q.trim().length<2){searchStatus="Type at least two characters";return}
 searchStatus="Searching..."
 val task=Runnable {
 thread {
 val places=mutableListOf<Place>()
 try {
 val arr=request("https://geocoding-api.open-meteo.com/v1/search?count=8&language=en&name="+URLEncoder.encode(q.trim(),"UTF-8")).optJSONArray("results")
 if(arr!=null) for(i in 0 until arr.length()){
 val r=arr.getJSONObject(i)
 val label=listOf(r.optString("name"),r.optString("admin1"),r.optString("country")).filter{it.isNotBlank()}.distinct().joinToString(", ")
 places.add(Place(label,r.getDouble("latitude"),r.getDouble("longitude")))
 }
 }catch(_:Exception){}
 if(Geocoder.isPresent())try{
 @Suppress("DEPRECATION")
 val addresses=Geocoder(this,Locale.getDefault()).getFromLocationName(q.trim(),5)
 addresses?.forEach{a->
 val label=listOfNotNull(a.subLocality ?: a.featureName ?: a.locality,a.locality,a.adminArea,a.countryName).distinct().joinToString(", ")
 if(a.hasLatitude() && a.hasLongitude() && label.isNotBlank())places.add(Place(label,a.latitude,a.longitude))
 }
 }catch(_:Exception){}
 runOnUiThread{if(token==searchId){suggestions=places.distinctBy{it.name}.take(10);searchStatus=if(suggestions.isEmpty())"No matches. Try a nearby city or check spelling." else "Select a matching location"}}
 }
 }
 searchTask=task;handler.postDelayed(task,350)
 }
 private fun selectPlace(p:Place){
 savedPlaces=(savedPlaces+ p).distinctBy{it.name}.take(20);persistPlaces()
 searchId++;suggestions=emptyList();searchStatus="";mode="city";activeCity=p.name;showCache(p.name)
 if(defaultCity.isEmpty()){defaultCity=p.name;prefs.edit().putString("defaultCity",p.name).apply()}
 prefs.edit().putString("mode",mode).putString("lat",p.lat.toString()).putString("lon",p.lon.toString()).putString("savedCity",p.name).apply()
 load(p.lat,p.lon,p.name)
 }
 private fun persistPlaces(){
 val arr=org.json.JSONArray();savedPlaces.forEach{arr.put(JSONObject().put("name",it.name).put("lat",it.lat).put("lon",it.lon))}
 prefs.edit().putString("places",arr.toString()).apply()
 }
 private fun load(lat:Double,lon:Double,name:String){
 val token=++requestId
 status="Refreshing forecast..."
 thread {
 try {
 val r=request("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&forecast_days=7&current=temperature_2m,apparent_temperature,weather_code,is_day,wind_speed_10m,precipitation&hourly=apparent_temperature,relative_humidity_2m,precipitation_probability,weather_code,wind_speed_10m,uv_index")
 val air=runCatching{request("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=us_aqi").getJSONObject("current").optInt("us_aqi",-1)}.getOrDefault(-1)
 runOnUiThread { if(token==requestId){ aqi=air; if(mode=="live")prefs.edit().putString("liveLat",lat.toString()).putString("liveLon",lon.toString()).apply(); data=r.toString(); city=name; lastRefresh=System.currentTimeMillis(); status="Updated "+java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(lastRefresh)); prefs.edit().putString("data",data).putString("city",city).putLong("updated",lastRefresh).putInt("aqi",aqi).putString(cacheKey(name),data).putInt(cacheKey(name)+":aqi",aqi).putLong(cacheKey(name)+":updated",lastRefresh).apply(); WearWidget.updateAll(this) } }
 } catch(e:Exception){runOnUiThread {if(token==requestId)status="Update failed; cached forecast may be shown."}}
 }
 }
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState)
 data=getPreferences(0).getString("data","") ?: ""; city=getPreferences(0).getString("city","") ?: ""
 mode=prefs.getString("mode","city") ?: "city"
 lastRefresh=prefs.getLong("updated",0)
 aqi=prefs.getInt("aqi",-1)
 savedPlaces=runCatching{val a=org.json.JSONArray(prefs.getString("places","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);Place(o.getString("name"),o.getDouble("lat"),o.getDouble("lon"))}}.getOrDefault(emptyList())
 defaultCity=prefs.getString("defaultCity",prefs.getString("savedCity","")) ?: ""
 activeCity=prefs.getString("savedCity","") ?: ""
 if(mode=="city"){savedPlaces.firstOrNull{it.name==defaultCity}?.let{p->activeCity=p.name;prefs.edit().putString("lat",p.lat.toString()).putString("lon",p.lon.toString()).putString("savedCity",p.name).apply();if(city!=p.name)showCache(p.name)}}
 if(data.isNotEmpty()) status="Cached forecast"
 setContent {
 var query by remember { mutableStateOf("") }
 var fahrenheit by remember { mutableStateOf(prefs.getBoolean("fahrenheit",true)) }
 var sensitivity by remember { mutableStateOf(prefs.getInt("sensitivity",0)) }
 var theme by remember { mutableStateOf(prefs.getString("theme","system") ?: "system") }
 var settings by remember { mutableStateOf(false) }
 var privacy by remember { mutableStateOf(false) }
 var dynamic by remember { mutableStateOf(prefs.getBoolean("dynamic",false)) }
 var notify by remember { mutableStateOf(prefs.getBoolean("notify",false)) }
 var minute by remember { mutableStateOf(prefs.getInt("notifyMinute",420)) }
 var widgetSettings by remember { mutableStateOf(false) }
 var about by remember { mutableStateOf(false) }
 val dark=theme=="dark" || theme=="amoled" || (theme=="system" && isSystemInDarkTheme())
 fun temp(t:Double)= if(fahrenheit) "${(t*1.8+32).toInt()} °F" else "${t.toInt()} °C"
 MaterialTheme(colorScheme=if(theme=="amoled") darkColorScheme(background=Color.Black,surface=Color.Black) else if(dynamic && Build.VERSION.SDK_INT>=31) {if(dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)} else if(dark) darkColorScheme() else lightColorScheme()){
 Surface(Modifier.fillMaxSize()){
 PullToRefreshBox(isRefreshing=status.startsWith("Refreshing") || status.startsWith("Finding"),onRefresh={refresh()}){
 Column(Modifier.safeDrawingPadding().padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text("WearCast",style=MaterialTheme.typography.headlineLarge)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={settings=true}){Text("Settings")};OutlinedButton(onClick={refresh()}){Text("Refresh")}}
 Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
 FilterChip(mode=="live",{mode="live";prefs.edit().putString("mode",mode).apply();showCache("Current location");if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)},{Text("Current location")})
 savedPlaces.forEach{p->FilterChip(mode=="city" && activeCity==p.name,{selectPlace(p)},{Text((if(defaultCity==p.name)"★ " else "")+p.name.substringBefore(","))})}
 TextButton(onClick={settings=true}){Text("+ Add city")}
 }
 Text(status)
 if(lastRefresh>0) Text("Last successful update: "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(lastRefresh)),style=MaterialTheme.typography.bodySmall)
 if(settings){
 AlertDialog(onDismissRequest={settings=false},title={Text("Settings")},confirmButton={TextButton(onClick={settings=false}){Text("Done")}},text={
 Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
 Text("Location")
 Text("Choose a saved city or follow your current location.",style=MaterialTheme.typography.bodySmall)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 FilterChip(mode=="city",{mode="city";requestId++;locationSignal?.cancel();prefs.edit().putString("mode",mode).apply();refresh()},{Text("Saved city")})
 FilterChip(mode=="live",{mode="live";prefs.edit().putString("mode",mode).apply();if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)},{Text("Live location")})
 }
 if(mode=="city"){
 Text(prefs.getString("savedCity","No city selected") ?: "")
 savedPlaces.forEach{p->Column{TextButton(onClick={selectPlace(p)}){Text(p.name)};Row{TextButton(onClick={defaultCity=p.name;prefs.edit().putString("defaultCity",p.name).apply()}){Text(if(defaultCity==p.name)"★ Default" else "Set default")};TextButton(onClick={savedPlaces=savedPlaces.filter{it!=p};persistPlaces();if(defaultCity==p.name){defaultCity=savedPlaces.firstOrNull()?.name ?: "";prefs.edit().putString("defaultCity",defaultCity).apply()}}){Text("Remove")}}}}
 OutlinedTextField(query,{query=it;search(it)},label={Text("City or neighborhood")},singleLine=true)
 Text(searchStatus,style=MaterialTheme.typography.bodySmall)
 suggestions.forEach{p->TextButton(onClick={selectPlace(p);query=""}){Text(p.name)}}
 Button(onClick={search(query)}){Text("Search")}
 }
 Text("Temperature units")
 Text("Choose Fahrenheit or Celsius for displayed temperatures.",style=MaterialTheme.typography.bodySmall)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(true,false).forEach{f->FilterChip(fahrenheit==f,{fahrenheit=f;prefs.edit().putBoolean("fahrenheit",f).apply();WearWidget.updateAll(this@MainActivity)},{Text(if(f)"Fahrenheit" else "Celsius")})}}
 Text("Appearance")
 Text("Choose a theme or match your device. Wallpaper colors are supported on Android 12 and newer.",style=MaterialTheme.typography.bodySmall)
 listOf("system" to "Follow system","light" to "Day / light","dark" to "Night / dark","amoled" to "AMOLED black").forEach{(key,label)->FilterChip(theme==key,{theme=key;prefs.edit().putString("theme",key).apply()},{Text(label)})}
 Row{Checkbox(dynamic,{dynamic=it;prefs.edit().putBoolean("dynamic",it).apply()});Text("Wallpaper colors")}
 TextButton(onClick={settings=false;widgetSettings=true}){Text("Widget appearance")}
 Text("Customize the background, text color and font size of your home screen widgets.",style=MaterialTheme.typography.bodySmall)
 Text("Morning notification")
 Text("Receive daily clothing advice around your selected time. Delivery time is approximate.",style=MaterialTheme.typography.bodySmall)
 Row{Checkbox(notify,{notify=it;prefs.edit().putBoolean("notify",it).apply();if(it && Build.VERSION.SDK_INT>=33)requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"),22);DailyWorker.schedule(this@MainActivity)});Text("Daily clothing advice")}
 TextButton(onClick={TimePickerDialog(this@MainActivity,{_,h,m->minute=h*60+m;prefs.edit().putInt("notifyMinute",minute).apply();DailyWorker.schedule(this@MainActivity)},minute/60,minute%60,false).show()}){Text(String.format(Locale.US,"%02d:%02d",minute/60,minute%60))}
 Text("Temperature sensitivity")
 Text("Adjust clothing advice to your personal comfort. This does not change the weather forecast.",style=MaterialTheme.typography.bodySmall)
 listOf(-1,0,1).forEach{s->FilterChip(sensitivity==s,{sensitivity=s;prefs.edit().putInt("sensitivity",s).apply();WearWidget.updateAll(this@MainActivity)},{Text(when(s){-1->"Feel cold";1->"Feel warm";else->"Normal"})});Text(when(s){-1->"For those who get cold easily and generally prefer warmer clothing or additional layers.";1->"For those who naturally feel warmer and prefer lighter clothing or fewer layers.";else->"Balanced clothing recommendations for average temperature sensitivity."},style=MaterialTheme.typography.bodySmall)}
 Text(status)
 TextButton(onClick={settings=false;privacy=true}){Text("Privacy and licenses")}
 TextButton(onClick={checkUpdates()}){Text("Check for updates")}
 TextButton(onClick={settings=false;about=true}){Text("About WearCast")}
 }
 })
 }
 if(widgetSettings) WidgetAppearance(prefs,onClose={widgetSettings=false;settings=true},onApply={WearWidget.updateAll(this@MainActivity)})
 if(privacy) AlertDialog(onDismissRequest={privacy=false},title={Text("Privacy and licenses")},confirmButton={TextButton(onClick={privacy=false}){Text("Close")}},text={Column(Modifier.verticalScroll(rememberScrollState())){Text("Location coordinates and city queries are sent to Open-Meteo and Android Geocoder. Settings and forecasts are stored locally. No advertising or analytics are implemented. Notifications use local scheduling. Open-Meteo data attribution: CC BY 4.0; AndroidX, Compose and WorkManager: Apache 2.0.");TextButton(onClick={startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/en/terms")))}){Text("Weather data terms")};TextButton(onClick={startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.apache.org/licenses/LICENSE-2.0")))}){Text("Apache license")}}})
 if(about) AlertDialog(onDismissRequest={about=false},title={Text("About WearCast")},confirmButton={TextButton(onClick={about=false}){Text("Close")}},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("WearCast 1.0.1");Text("Created by Farshid Roshanravan");Text("A personal weather and clothing advisor that translates forecast conditions into practical clothing recommendations for morning, afternoon, evening and night.");Text("Weather and geocoding: Open-Meteo. Additional place search: Android Geocoder, when available.");Text("Preferences and cached forecasts are stored on your device. Location and search queries are sent to weather and geocoding providers to retrieve results.");Text("Clothing advice is general guidance.")}})
 if(data.isNotEmpty()){
 val root=JSONObject(data); val h=root.getJSONObject("hourly"); val current=root.getJSONObject("current")
 Text(city,style=MaterialTheme.typography.headlineMedium)
 Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
 Text(temp(current.getDouble("temperature_2m")),style=MaterialTheme.typography.displayMedium)
 if(current.has("weather_code"))Text(condition(current.optInt("weather_code"),current.optInt("is_day",1)==1).first,style=MaterialTheme.typography.displayMedium)
 }
 if(current.has("weather_code"))Text(condition(current.optInt("weather_code"),current.optInt("is_day",1)==1).second)
 Text("Feels like "+temp(current.getDouble("apparent_temperature")))
 Text("Wind: "+current.optDouble("wind_speed_10m",0.0).let{if(fahrenheit)"%.0f mph".format(it/1.609344) else "%.0f km/h".format(it)}+" · Precipitation: "+current.optDouble("precipitation",0.0).let{if(fahrenheit)"%.2f in".format(it/25.4) else "%.1f mm".format(it)})
 Text(if(aqi>=0)"US AQI: $aqi · "+when{aqi<=50->"Good";aqi<=100->"Moderate";aqi<=150->"Sensitive groups should limit prolonged exertion";else->"Reduce outdoor exertion"} else "Air quality unavailable")
 val summary=DailyAdvice.summary(root,sensitivity)
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text("Today at a glance",style=MaterialTheme.typography.titleLarge);Text(summary);TextButton(onClick={startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"WearCast · "+city+"\n"+summary),"Share clothing advice"))}){Text("Share advice")}}}
 val times=h.getJSONArray("time")
 for(day in 0..6){
 val start=day*24
 if(start+23>=times.length())break
 var expanded by remember(day,times.getString(start)){mutableStateOf(day==0)}
 TextButton(onClick={expanded=!expanded}){Text(runCatching{val date=java.time.LocalDate.parse(times.getString(start).take(10));val today=java.time.LocalDate.now(java.time.ZoneId.of(root.optString("timezone","UTC")));val formatted=date.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d",Locale.getDefault()));when(date){today->"Today · $formatted";today.plusDays(1)->"Tomorrow · $formatted";else->date.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM d",Locale.getDefault()))}}.getOrDefault(times.getString(start).take(10))+if(expanded)"  ▴" else "  ▾",style=MaterialTheme.typography.titleLarge)}
 if(expanded){
 for((label,range) in listOf("Morning" to 6..10,"Afternoon" to 11..15,"Evening" to 16..20,"Night" to 21..23)){
 val ids=range.map{start+it}
 val t=ids.map{h.getJSONArray("apparent_temperature").optDouble(it,Double.NaN)}.filter{it.isFinite()}.average()
 if(!t.isFinite())continue
 val rain=ids.maxOf{h.getJSONArray("precipitation_probability").optInt(it)}
 val wind=ids.maxOf{h.getJSONArray("wind_speed_10m").optDouble(it,0.0)}
 val uv=ids.maxOf{h.getJSONArray("uv_index").optDouble(it,0.0)}
 val humidity=ids.map{h.getJSONArray("relative_humidity_2m").optDouble(it,0.0)}.average()
 val codes=ids.map{h.getJSONArray("weather_code").optInt(it,-1)}
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text("$label · "+temp(t),style=MaterialTheme.typography.titleMedium);Text(advice(t+sensitivity*3));Text(DailyAdvice.layers(t+sensitivity*3),style=MaterialTheme.typography.bodySmall);if(rain>=40)Text("Bring rain protection ($rain% chance).");if(wind>=25)Text("Wear a wind-resistant outer layer.");if(uv>=3)Text("Use sun protection.");if(humidity>=80 && t>=20)Text("Choose breathable fabrics.");if(codes.any{it in 71..77 || it in 85..86})Text("Snow: insulated waterproof footwear.");if(codes.any{it>=95})Text("Thunderstorms: seek indoor shelter.")}}
 }
 }
 }
 }
 Text("Forecast: Open-Meteo. Clothing advice is general guidance.")
 }
 }
 }
 }
 }
 }
 private fun condition(code:Int,day:Boolean):Pair<String,String> = when(code){
 0 -> (if(day)"☀️" else "🌙") to "Clear"
 1,2 -> (if(day)"🌤️" else "☁️") to "Partly cloudy"
 3 -> "☁️" to "Overcast"
 45,48 -> "🌫️" to "Fog"
 in 51..57 -> "🌦️" to "Drizzle"
 in 61..67,in 80..82 -> "🌧️" to "Rain"
 in 71..77,85,86 -> "🌨️" to "Snow"
 95,96,99 -> "⛈️" to "Thunderstorms"
 else -> "🌡️" to "Weather conditions unavailable"
 }
 private fun advice(t:Double)=when{
 t< -40 -> "Extreme cold: avoid exposure; expedition layers and face protection."
 t< -30 -> "Insulated parka, thermal layers, mittens and winter boots."
 t< -20 -> "Heavy winter coat, thermal base layers and insulated boots."
 t< -10 -> "Heavy coat, sweater, thermal leggings and gloves."
 t<0 -> "Winter coat, warm trousers, hat and gloves."
 t<5 -> "Insulated jacket, scarf and warm footwear."
 t<10 -> "Warm jacket, long pants and thick socks."
 t<15 -> "Light jacket or sweater and long pants."
 t<20 -> "Light layers and long or short sleeves."
 t<25 -> "Comfortable short sleeves and breathable trousers."
 t<30 -> "Lightweight breathable clothing and sunglasses."
 t<35 -> "Loose clothing, hat and breathable fabrics."
 else -> "Light moisture-wicking clothing; limit heat exposure."
 }
}

@Composable
private fun WidgetAppearance(prefs:android.content.SharedPreferences,onClose:()->Unit,onApply:()->Unit){
 var bg by remember { mutableStateOf(String.format(Locale.US,"%08X",prefs.getInt("widgetBg",0xFF173B57.toInt()))) }
 var fg by remember { mutableStateOf(String.format(Locale.US,"%08X",prefs.getInt("widgetFg",0xFFFFFFFF.toInt()))) }
 var size by remember { mutableStateOf(prefs.getFloat("widgetSize",14f).coerceIn(10f,24f)) }
 fun parse(s:String):Int?=runCatching{android.graphics.Color.parseColor("#"+s.removePrefix("#"))}.getOrNull()
 val b=parse(bg);val f=parse(fg)
 AlertDialog(onDismissRequest=onClose,title={Text("Widget appearance")},text={
 Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
 Text("Background")
 listOf("Original blue" to "FF173B57","Transparent" to "00000000","Black" to "FF000000","White" to "FFFFFFFF").forEach{(label,value)->FilterChip(bg==value,{bg=value},{Text(label)})}
 OutlinedTextField(bg,{bg=it},label={Text("Background hex (RGB or ARGB)")},singleLine=true,isError=b==null)
 Text("Font color")
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(fg=="FFFFFFFF",{fg="FFFFFFFF"},{Text("White")});FilterChip(fg=="FF000000",{fg="FF000000"},{Text("Black")})}
 OutlinedTextField(fg,{fg=it},label={Text("Font hex (RGB or ARGB)")},singleLine=true,isError=f==null)
 Text("Font size: "+size.toInt()+" sp")
 Slider(value=size,onValueChange={size=it},valueRange=10f..24f,steps=13)
 Text("Preview")
 Surface(color=Color(b?:0xFF173B57.toInt()),modifier=Modifier.fillMaxWidth()){
 Text("WearCast · 7°C\nFeels 3°C\nBase: long sleeves · Middle: sweater",color=Color(f?:-1),fontSize=androidx.compose.ui.unit.TextUnit(size,androidx.compose.ui.unit.TextUnitType.Sp),modifier=Modifier.padding(16.dp))
 }
 TextButton(onClick={bg="FF173B57";fg="FFFFFFFF";size=14f}){Text("Reset to default")}
 }
 },confirmButton={TextButton(enabled=b!=null && f!=null,onClick={prefs.edit().putInt("widgetBg",b!!).putInt("widgetFg",f!!).putFloat("widgetSize",size).apply();onApply();onClose()}){Text("Apply")}},dismissButton={TextButton(onClick=onClose){Text("Cancel")}})
}
