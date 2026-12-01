package com.wearcast.app
import android.os.Bundle
import android.location.LocationManager
import android.Manifest
import android.content.pm.PackageManager
import android.os.CancellationSignal
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
 private var data by mutableStateOf("")
 private var status by mutableStateOf("Search for a city")
 private var city by mutableStateOf("")
 private val prefs by lazy { getPreferences(0) }
 private var mode by mutableStateOf("city")
 private var requestId = 0
 private var locationSignal: CancellationSignal? = null
 private var lastRefresh = 0L
 private fun refresh() {
 if(mode=="live") locate()
 else if(prefs.contains("lat")) load(prefs.getString("lat","0")!!.toDouble(),prefs.getString("lon","0")!!.toDouble(),prefs.getString("savedCity","")!!)
 else status="Choose a city in Settings."
 }
 override fun onStart(){ super.onStart(); refresh() }
 override fun onStop(){ locationSignal?.cancel(); super.onStop() }
 private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
 if(granted && mode=="live") locate() else status="Location unavailable; choose a city in Settings."
 }
 private fun locate() {
 if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){status="Allow location in Settings.";return}
 val token=++requestId
 status="Finding location..."
 try {
 val lm=getSystemService(LOCATION_SERVICE) as LocationManager
 val provider=lm.getProviders(true).firstOrNull { it==LocationManager.NETWORK_PROVIDER } ?: lm.getProviders(true).firstOrNull { it==LocationManager.GPS_PROVIDER }
 val cached=lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
 fun accept(l:android.location.Location?){
 if(token!=requestId || mode!="live")return
 if(l!=null) load(l.latitude,l.longitude,"Current location") else status="Location unavailable; showing cached forecast."
 }
 if(Build.VERSION.SDK_INT>=30 && provider!=null){
 locationSignal?.cancel()
 val signal=CancellationSignal(); locationSignal=signal
 lm.getCurrentLocation(provider,signal,mainExecutor){accept(it ?: cached)}
 } else if(provider!=null){
 @Suppress("DEPRECATION")
 lm.requestSingleUpdate(provider,object:android.location.LocationListener{
 override fun onLocationChanged(location:android.location.Location){accept(location)}
 override fun onProviderEnabled(provider:String){}
 override fun onProviderDisabled(provider:String){accept(cached)}
 override fun onStatusChanged(provider:String?,status:Int,extras:Bundle?){}
 },mainLooper)
 } else accept(cached)
 } catch(e:Exception){status="Location unavailable; showing cached forecast."}
 }
 private fun request(url:String):JSONObject {
 val c=URL(url).openConnection(); c.connectTimeout=15000; c.readTimeout=15000
 return JSONObject(c.getInputStream().bufferedReader().use { it.readText() })
 }
 private fun search(q:String) {
 val token=++requestId
 status="Searching..."
 thread {
 try {
 val r=request("https://geocoding-api.open-meteo.com/v1/search?count=1&name="+URLEncoder.encode(q,"UTF-8")).getJSONArray("results").getJSONObject(0)
 runOnUiThread { if(token==requestId){ mode="city"; val lat=r.getDouble("latitude"); val lon=r.getDouble("longitude"); val name=r.getString("name"); prefs.edit().putString("mode",mode).putString("lat",lat.toString()).putString("lon",lon.toString()).putString("savedCity",name).apply(); load(lat,lon,name) } }
 } catch(e:Exception){runOnUiThread {if(token==requestId)status="City search failed. Try another name."}}
 }
 }
 private fun load(lat:Double,lon:Double,name:String){
 val token=++requestId
 status="Refreshing forecast..."
 thread {
 try {
 val r=request("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&forecast_days=7&current=temperature_2m,apparent_temperature&hourly=apparent_temperature,relative_humidity_2m,precipitation_probability,weather_code,wind_speed_10m,uv_index")
 runOnUiThread { if(token==requestId){ data=r.toString(); city=name; lastRefresh=System.currentTimeMillis(); status="Updated "+java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(lastRefresh)); prefs.edit().putString("data",data).putString("city",city).putLong("updated",lastRefresh).apply() } }
 } catch(e:Exception){runOnUiThread {if(token==requestId)status="Update failed; cached forecast may be shown."}}
 }
 }
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState)
 data=getPreferences(0).getString("data","") ?: ""; city=getPreferences(0).getString("city","") ?: ""
 mode=prefs.getString("mode","city") ?: "city"
 lastRefresh=prefs.getLong("updated",0)
 if(data.isNotEmpty()) status="Cached forecast"
 setContent {
 var query by remember { mutableStateOf("") }
 var fahrenheit by remember { mutableStateOf(prefs.getBoolean("fahrenheit",true)) }
 var sensitivity by remember { mutableStateOf(prefs.getInt("sensitivity",0)) }
 var theme by remember { mutableStateOf(prefs.getString("theme","system") ?: "system") }
 var settings by remember { mutableStateOf(false) }
 val dark=theme=="dark" || theme=="amoled" || (theme=="system" && isSystemInDarkTheme())
 fun temp(t:Double)= if(fahrenheit) "${(t*1.8+32).toInt()} °F" else "${t.toInt()} °C"
 MaterialTheme(colorScheme=if(theme=="amoled") darkColorScheme(background=Color.Black,surface=Color.Black) else if(dark) darkColorScheme() else lightColorScheme()){
 Surface(Modifier.fillMaxSize()){
 Column(Modifier.safeDrawingPadding().padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text("WearCast",style=MaterialTheme.typography.headlineLarge)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={settings=true}){Text("Settings")};OutlinedButton(onClick={refresh()}){Text("Refresh")}}
 Text(status)
 if(lastRefresh>0) Text("Last successful update: "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(lastRefresh)),style=MaterialTheme.typography.bodySmall)
 if(settings){
 AlertDialog(onDismissRequest={settings=false},title={Text("Settings")},confirmButton={TextButton(onClick={settings=false}){Text("Done")}},text={
 Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
 Text("Location")
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
 FilterChip(mode=="city",{mode="city";requestId++;locationSignal?.cancel();prefs.edit().putString("mode",mode).apply();refresh()},{Text("Saved city")})
 FilterChip(mode=="live",{mode="live";prefs.edit().putString("mode",mode).apply();if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)},{Text("Live location")})
 }
 if(mode=="city"){
 Text(prefs.getString("savedCity","No city selected") ?: "")
 OutlinedTextField(query,{query=it},label={Text("City")},singleLine=true)
 Button(onClick={if(query.isNotBlank())search(query)}){Text("Save city")}
 }
 Text("Temperature units")
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(true,false).forEach{f->FilterChip(fahrenheit==f,{fahrenheit=f;prefs.edit().putBoolean("fahrenheit",f).apply()},{Text(if(f)"Fahrenheit" else "Celsius")})}}
 Text("Appearance")
 listOf("system" to "Follow system","light" to "Day / light","dark" to "Night / dark","amoled" to "AMOLED black").forEach{(key,label)->FilterChip(theme==key,{theme=key;prefs.edit().putString("theme",key).apply()},{Text(label)})}
 Text("Temperature sensitivity")
 listOf(-1,0,1).forEach{s->FilterChip(sensitivity==s,{sensitivity=s;prefs.edit().putInt("sensitivity",s).apply()},{Text(when(s){-1->"Feel cold";1->"Feel warm";else->"Normal"})})}
 Text(status)
 }
 })
 }
 if(data.isNotEmpty()){
 val root=JSONObject(data); val h=root.getJSONObject("hourly"); val current=root.getJSONObject("current")
 Text(city,style=MaterialTheme.typography.headlineMedium)
 Text(temp(current.getDouble("temperature_2m")),style=MaterialTheme.typography.displayMedium)
 Text("Feels like "+temp(current.getDouble("apparent_temperature")))
 val times=h.getJSONArray("time")
 for(day in 0..6){
 val start=day*24
 if(start+23>=times.length())break
 Text(times.getString(start).take(10),style=MaterialTheme.typography.titleLarge)
 for((label,range) in listOf("Morning" to 6..10,"Afternoon" to 11..15,"Evening" to 16..20,"Night" to 21..23)){
 val ids=range.map{start+it}
 val t=ids.map{h.getJSONArray("apparent_temperature").getDouble(it)}.average()
 val rain=ids.maxOf{h.getJSONArray("precipitation_probability").optInt(it)}
 val wind=ids.maxOf{h.getJSONArray("wind_speed_10m").optDouble(it,0.0)}
 val uv=ids.maxOf{h.getJSONArray("uv_index").optDouble(it,0.0)}
 val humidity=ids.map{h.getJSONArray("relative_humidity_2m").optDouble(it,0.0)}.average()
 val codes=ids.map{h.getJSONArray("weather_code").optInt(it)}
 Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp)){Text("$label · "+temp(t),style=MaterialTheme.typography.titleMedium);Text(advice(t+sensitivity*3));if(rain>=40)Text("Bring rain protection ($rain% chance).");if(wind>=25)Text("Wear a wind-resistant outer layer.");if(uv>=3)Text("Use sun protection.");if(humidity>=80 && t>=20)Text("Choose breathable fabrics.");if(codes.any{it in 71..77 || it in 85..86})Text("Snow: insulated waterproof footwear.");if(codes.any{it>=95})Text("Thunderstorms: seek indoor shelter.")}}
 }
 }
 }
 Text("Forecast: Open-Meteo. Clothing advice is general guidance.")
 }
 }
 }
 }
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
