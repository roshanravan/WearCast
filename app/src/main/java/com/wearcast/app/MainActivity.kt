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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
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
import java.net.URLEncoder
import kotlin.concurrent.thread

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
class MainActivity : ComponentActivity() {
 private var data by mutableStateOf("")
 private var status by mutableStateOf("Search for a city")
 private var city by mutableStateOf("")
 private val store by lazy { PlaceStore(this) }
 private val prefs get() = store.prefs
 private val weather by lazy { WeatherRepository.get(this) }
 private var alertReading by mutableStateOf(AlertReading(emptyList(), false))
 private var displayedPlace by mutableStateOf<Place?>(null)
 private var displayedLive by mutableStateOf(false)
 private var page by mutableStateOf("Today")
 private var activity by mutableStateOf(ActivityProfile.EVERYDAY)
 private var mode by mutableStateOf("city")
 private var requestId = 0
 private var locationSignal: CancellationSignal? = null
 private var aqi by mutableIntStateOf(-1)
 private var savedPlaces by mutableStateOf<List<Place>>(emptyList())
 private var lastRefresh by mutableLongStateOf(0L)
 private var defaultCity by mutableStateOf("")
 private var activeCity by mutableStateOf("")
 private fun showCache(place: Place?, live: Boolean = false) {
 val snapshot = place?.let { weather.cached(it,live) }
 applyWeather(place,live,snapshot)
 alertReading = place?.let { weather.alertReading(it,false) } ?: AlertReading(emptyList(),false)
 status=if(data.isEmpty()) "Forecast unavailable" else "Cached forecast"
 }
 private fun applyWeather(place: Place?, live: Boolean, snapshot: WeatherSnapshot?) {
 displayedPlace=place
 displayedLive=live
 data=snapshot?.cached?.json.orEmpty()
 aqi=snapshot?.cached?.aqi ?: -1
 lastRefresh=snapshot?.cached?.updated ?: 0
 city=place?.name.orEmpty()
 }
 private var suggestions by mutableStateOf<List<Place>>(emptyList())
 private var searchStatus by mutableStateOf("")
 private val handler=Handler(Looper.getMainLooper())
 private var searchTask:Runnable?=null
 private var searchId=0
 private fun refresh() {
 if(mode=="live") locate()
 else store.active()?.let { load(it.lat,it.lon,it.name) } ?: run { status="Choose a city in Settings." }
 }
 override fun onStart() {
 super.onStart()
 WearWidget.updateAll(this)
 if (!status.startsWith("Refreshing") && !status.startsWith("Finding") &&
 displayedPlace?.let { !weather.cached(it, displayedLive).fresh(System.currentTimeMillis()) } != false) refresh()
 else displayedPlace?.let { place ->
 if(prefs.getBoolean("weatherAlerts",false)) thread {
 val reading=weather.alertReading(place)
 runOnUiThread{if(displayedPlace==place)alertReading=reading}
 }
 }
 }
 override fun onStop(){ requestId++; locationSignal?.cancel(); if(status.startsWith("Refreshing") || status.startsWith("Finding"))status="Refresh paused"; super.onStop() }
 private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
 if(granted && mode=="live") locate() else status="Location unavailable; choose a city in Settings."
 }
 @Suppress("DEPRECATION")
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
 val current=packageManager.getPackageInfo(packageName,0).versionName.orEmpty().split(".").map{it.toIntOrNull()?:0}
 val newer=(0..2).map{parts.getOrElse(it){0}.compareTo(current.getOrElse(it){0})}.firstOrNull{it!=0}==1
 if(newer)"Update available: "+tag else "You have the latest published version."
 }.getOrDefault("Unable to check for updates. The repository may still be private or no release is published.")
 runOnUiThread{if(!isFinishing && !isDestroyed)android.app.AlertDialog.Builder(this).setTitle("WearCast updates").setMessage(message).setPositiveButton("Open releases"){_,_->startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/roshanravan/WearCast/releases")))}.setNegativeButton("Close",null).show()}
 }
 }
 private fun request(url:String)=WeatherService.request(url)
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
 runOnUiThread{if(token==searchId){suggestions=places.distinctBy{it.id}.take(10);searchStatus=if(suggestions.isEmpty())"No matches. Try a nearby city or check spelling." else "Select a matching location"}}
 }
 }
 searchTask=task;handler.postDelayed(task,350)
 }
 private fun selectPlace(place:Place){
 if(savedPlaces.none { it.id==place.id }) {
 savedPlaces=savedPlaces+place
 store.savePlaces(savedPlaces)
 }
 requestId++
 locationSignal?.cancel()
 searchId++
 suggestions=emptyList()
 searchStatus=""
 mode="city"
 activeCity=place.id
 if(defaultCity.isBlank())defaultCity=place.id
 prefs.edit().putString("mode",mode).putString("activePlace",activeCity).putString("defaultPlace",defaultCity).apply()
 showCache(place)
 if(!weather.cached(place).fresh(System.currentTimeMillis()) || prefs.getBoolean("weatherAlerts",false))refresh()
 else WearWidget.updateAll(this)
 }
 private fun selectLive(){
 requestId++
 mode="live"
 prefs.edit().putString("mode",mode).apply()
 showCache(store.live(),true)
 if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) locate()
 else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
 }
 private fun remove(place: Place){
 savedPlaces=savedPlaces.filter { it.id!=place.id }
 store.savePlaces(savedPlaces)
 store.remove(place)
 if(defaultCity==place.id){
 defaultCity=savedPlaces.firstOrNull()?.id.orEmpty()
 prefs.edit().putString("defaultPlace",defaultCity).apply()
 }
 if(activeCity==place.id){
 activeCity=defaultCity
 prefs.edit().putString("activePlace",activeCity).apply()
 if(mode=="city"){ requestId++;showCache(store.active());refresh() }
 }
 WearWidget.updateAll(this)
 }
 private fun load(lat:Double,lon:Double,name:String){
 val token=++requestId
 val place=Place(name,lat,lon)
 val live=mode=="live"
 if(live && store.live()?.id!=place.id)showCache(place,true)
 status="Refreshing forecast..."
 thread {
 try {
 val result=weather.update(place,live)
 runOnUiThread{
 if(token==requestId){
 applyWeather(place,live,result)
 status=when {
 !result.available -> "Forecast unavailable. Check connection or source coverage."
 !result.fresh(System.currentTimeMillis()) -> "Showing stale cached forecast"
 else -> "Forecast updated"
 }
 WearWidget.updateAll(this)
 }
 }
 val alerts=weather.alertReading(place)
 runOnUiThread{if(token==requestId)alertReading=alerts}
 }catch(_:Exception){runOnUiThread{if(token==requestId)status="Refresh failed. Check your connection."}}
 }
 }
 override fun onNewIntent(intent: Intent) {
 super.onNewIntent(intent)
 setIntent(intent)
 openWidget(intent)
 }
 override fun onSaveInstanceState(outState: Bundle) {
 outState.putString("page", page)
 outState.putString("activity", activity.name)
 super.onSaveInstanceState(outState)
 }
 private fun openWidget(intent:Intent){
 val id=intent.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID,-1)
 if(id<0)return
 val config=WidgetConfig.read(prefs,id)
 activity=config.activity
 page=if(activity==ActivityProfile.EVERYDAY)"Today" else "Activities"
 if(WearWidget.isLive(store,config))selectLive()
 else WearWidget.place(store,config)?.let(::selectPlace)
 }
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState)
 mode=prefs.getString("mode","city") ?: "city"
 savedPlaces=store.places()
 defaultCity=store.default()?.id.orEmpty()
 activeCity=store.active()?.id.orEmpty()
 if(mode=="live")showCache(store.live(),true) else showCache(store.active())
 if (savedInstanceState == null) openWidget(intent) else {
 page = savedInstanceState.getString("page") ?: "Today"
 activity = ActivityProfile.entries.firstOrNull { it.name == savedInstanceState.getString("activity") } ?: ActivityProfile.EVERYDAY
 }
 setContent {
 var query by remember { mutableStateOf("") }
 val root=remember(data){runCatching{JSONObject(data)}.getOrNull()}
 val forecast=remember(root,lastRefresh){root?.hourlyForecast(lastRefresh)}
 var fahrenheit by remember { mutableStateOf(prefs.getBoolean("fahrenheit",true)) }
 var sensitivity by remember { mutableIntStateOf(prefs.getInt("sensitivity",0)) }
 var theme by remember { mutableStateOf(prefs.getString("theme","system") ?: "system") }
 var settings by remember { mutableStateOf(false) }
 var weatherSettings by remember { mutableStateOf(false) }
 var comparison by remember(displayedPlace?.id) { mutableStateOf<Pair<java.time.Instant,java.time.Duration>?>(null) }
 var privacy by remember { mutableStateOf(false) }
 var dynamic by remember { mutableStateOf(prefs.getBoolean("dynamic",false)) }
 var notify by remember { mutableStateOf(prefs.getBoolean("notify",false)) }
 var minute by remember { mutableIntStateOf(prefs.getInt("notifyMinute",420).coerceIn(0,1439)) }
 var display by remember { mutableStateOf(DisplayMode.entries.firstOrNull { it.name==prefs.getString("displayMode",null) } ?: DisplayMode.BALANCED) }
 var about by remember { mutableStateOf(false) }
 val wardrobeStore = remember { WardrobeStore(applicationContext) }
 androidx.compose.runtime.DisposableEffect(wardrobeStore) {
     onDispose { wardrobeStore.close() }
 }
 var wardrobeOpen by remember { mutableStateOf(false) }
 var wardrobeProfile by remember { mutableStateOf(prefs.getString("wardrobeProfile", null) ?: WardrobeStore.DEFAULT_PROFILE) }
 var wardrobeRevision by remember { mutableStateOf(0) }
 var personalize by remember { mutableStateOf(prefs.getBoolean("personalizeWardrobe.$wardrobeProfile", false)) }
 var owned by remember { mutableStateOf(emptyList<WardrobeItem>()) }
 androidx.compose.runtime.LaunchedEffect(personalize, wardrobeProfile, wardrobeRevision) {
     owned = emptyList()
     if (personalize) owned = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
         try {
             wardrobeStore.items(wardrobeProfile)
         } catch (_: android.database.sqlite.SQLiteException) {
             emptyList()
         }
     }
 }
 WearTheme(theme,dynamic){
 Surface(Modifier.fillMaxSize()){
 PullToRefreshBox(isRefreshing=status.startsWith("Refreshing") || status.startsWith("Finding"),onRefresh={refresh()}){
 Box(Modifier.fillMaxWidth(),contentAlignment=androidx.compose.ui.Alignment.TopCenter){
 Column(Modifier.safeDrawingPadding().widthIn(max=720.dp).fillMaxWidth().padding(horizontal=16.dp).verticalScroll(rememberScrollState()).padding(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Row(Modifier.fillMaxWidth(), verticalAlignment=androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)){
 androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.ic_wearcast),null,Modifier.size(42.dp))
 Text("WearCast",Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium)
 IconButton(onClick={refresh()}){WearIcon(R.drawable.wc_refresh,"Refresh forecast")}
 }
 Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
 FilterChip(page=="Today",{page="Today"},{Text("Today")},leadingIcon={WearIcon(R.drawable.wc_home,size=18)})
 FilterChip(page=="Activities",{page="Activities"},{Text("Activities")},leadingIcon={WearIcon(R.drawable.wc_hike,size=18)})
 TextButton(onClick={wardrobeOpen=true}){Text("Wardrobe")}
 TextButton(onClick={settings=true}){WearIcon(R.drawable.wc_settings);Spacer(Modifier.width(6.dp));Text("Settings")}
 }
 Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
 Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
 FilterChip(mode=="live",::selectLive,{Text("Current location")},leadingIcon={WearIcon(R.drawable.wc_pin,size=18)})
 savedPlaces.forEach { p ->
 FilterChip(mode=="city" && activeCity==p.id,{selectPlace(p)},{Text(p.name.substringBefore(","))},
 leadingIcon=if(defaultCity==p.id){{WearIcon(R.drawable.wc_star,"Default city",18)}}else null)
 }
 }
 IconButton(onClick={settings=true}){WearIcon(R.drawable.wc_add,"Add a saved city")}
 }
 val syncing=status.startsWith("Refreshing") || status.startsWith("Finding")
 val error=status.startsWith("Refresh failed") || status.startsWith("Location unavailable")
 Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
 color=if(error)MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant){
 Row(Modifier.padding(horizontal=12.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),
 verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
 if(syncing)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)
 else WearIcon(if(error)R.drawable.wc_info else R.drawable.wc_clock,size=17,
 tint=if(error)MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant)
 Text(status,style=MaterialTheme.typography.bodySmall,
 color=if(error)MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant)
 }
 }
 if (lastRefresh > 0) {
 val localUpdate = Instant.ofEpochMilli(lastRefresh).atZone(forecast?.zone ?: ZoneId.systemDefault())
 val formatted = localUpdate.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
 val label = if (System.currentTimeMillis() - lastRefresh > WeatherService.STALE_MILLIS) "Stale forecast" else "Updated"
 Text("$label - $formatted", style=MaterialTheme.typography.bodySmall)
 }
 if(settings){
 AlertDialog(onDismissRequest={settings=false},icon={WearIcon(R.drawable.wc_settings)},title={Text("Settings")},confirmButton={TextButton(onClick={settings=false}){Text("Done")}},text={
 Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
 SettingsHeading("Location", R.drawable.wc_pin)
 Text("Choose a saved city or follow your current location.",style=MaterialTheme.typography.bodySmall)
 TextButton(onClick=::selectLive){Text("Use current location")}
 savedPlaces.forEachIndexed { index, place ->
 TextButton(onClick={selectPlace(place)}){Text(place.name)}
 FlowRow {
 TextButton(onClick={
 defaultCity=place.id
 prefs.edit().putString("defaultPlace",defaultCity).apply()
 WearWidget.updateAll(this@MainActivity)
 }){Text(if(defaultCity==place.id)"Default city" else "Set default")}
 if(index>0)TextButton(onClick={
 savedPlaces=savedPlaces.toMutableList().apply{add(index-1,removeAt(index))}
 store.savePlaces(savedPlaces)
 }){Text("Move up")}
 TextButton(onClick={remove(place)}){Text("Remove")}
 }
 }
 OutlinedTextField(query,{query=it;search(it)},label={Text("City or neighborhood")},singleLine=true,leadingIcon={WearIcon(R.drawable.wc_search)})
 Text(searchStatus,style=MaterialTheme.typography.bodySmall)
 suggestions.forEach{p->TextButton(onClick={selectPlace(p);query=""}){Text(p.name)}}
 Button(onClick={search(query)}){Text("Search")}
 SettingsHeading("Temperature units", R.drawable.wc_heat)
 Text("Choose Fahrenheit or Celsius for displayed temperatures.",style=MaterialTheme.typography.bodySmall)
 FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(true,false).forEach{f->FilterChip(fahrenheit==f,{fahrenheit=f;prefs.edit().putBoolean("fahrenheit",f).apply();WearWidget.updateAll(this@MainActivity)},{Text(if(f)"Fahrenheit" else "Celsius")})}}
 SettingsHeading("Appearance", R.drawable.wc_sun)
 Text("Choose a theme or match your device. Wallpaper colors are supported on Android 12 and newer.",style=MaterialTheme.typography.bodySmall)
 listOf("system" to "Follow system","light" to "Day / light","dark" to "Night / dark","amoled" to "AMOLED black").forEach{(key,label)->FilterChip(theme==key,{theme=key;prefs.edit().putString("theme",key).apply()},{Text(label)})}
 Row{Checkbox(dynamic,{dynamic=it;prefs.edit().putBoolean("dynamic",it).apply()});Text("Wallpaper colors")}
 SettingsHeading("Dashboard detail", R.drawable.wc_home)
 Text("Simple shows the essentials. Balanced adds outfit and weather details. Detailed adds period advice.",style=MaterialTheme.typography.bodySmall)
 FlowRow { DisplayMode.entries.forEach { option ->
 FilterChip(display==option,{display=option;prefs.edit().putString("displayMode",option.name).apply()},{Text(option.label)})
 } }
 Text("Use the gear button on a widget to configure it.",style=MaterialTheme.typography.bodySmall)
 SettingsHeading("Morning notification", R.drawable.wc_clock)
 Text("Receive daily clothing advice around your selected time. Delivery time is approximate.",style=MaterialTheme.typography.bodySmall)
 Row{Checkbox(notify,{notify=it;prefs.edit().putBoolean("notify",it).apply();if(it && Build.VERSION.SDK_INT>=33)requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"),22);DailyWorker.schedule(this@MainActivity)});Text("Daily clothing advice")}
 TextButton(onClick={TimePickerDialog(this@MainActivity,{_,h,m->minute=h*60+m;prefs.edit().putInt("notifyMinute",minute).apply();DailyWorker.schedule(this@MainActivity)},minute/60,minute%60,false).show()}){Text(String.format(Locale.US,"%02d:%02d",minute/60,minute%60))}
 SettingsHeading("Temperature sensitivity", R.drawable.wc_cold)
 Text("Adjust clothing advice to your personal comfort. This does not change the weather forecast.",style=MaterialTheme.typography.bodySmall)
 listOf(-1,0,1).forEach{s->FilterChip(sensitivity==s,{sensitivity=s;prefs.edit().putInt("sensitivity",s).apply();WearWidget.updateAll(this@MainActivity)},{Text(when(s){-1->"Feel cold";1->"Feel warm";else->"Normal"})});Text(when(s){-1->"For those who get cold easily and generally prefer warmer clothing or additional layers.";1->"For those who naturally feel warmer and prefer lighter clothing or fewer layers.";else->"Balanced clothing recommendations for average temperature sensitivity."},style=MaterialTheme.typography.bodySmall)}
 Text(status)
 TextButton(onClick={settings=false;weatherSettings=true}){Text("Weather Intelligence")}
 TextButton(onClick={settings=false;privacy=true}){Text("Privacy and licenses")}
 TextButton(onClick={checkUpdates()}){Text("Check for updates")}
 TextButton(onClick={settings=false;about=true}){Text("About WearCast")}
 }
 })
 }
 if(weatherSettings) WeatherPreferencesDialog(store,weather,displayedPlace,
 onDismiss={weatherSettings=false;refresh()},onApply={weatherSettings=false;refresh()})
 val comparisonPlace=displayedPlace
 val comparisonWindow=comparison
 if(comparisonPlace!=null && comparisonWindow!=null) WeatherComparisonDialog(weather,comparisonPlace,displayedLive,
 comparisonWindow.first,comparisonWindow.second,forecast?.zone ?: ZoneId.systemDefault(),fahrenheit){comparison=null}
 if(privacy) AlertDialog(onDismissRequest={privacy=false},title={Text("Privacy and licenses")},confirmButton={TextButton(onClick={privacy=false}){Text("Close")}},text={Column(Modifier.verticalScroll(rememberScrollState())){Text("Forecast coordinates go to the chosen weather service and authorized fallback. Official alerts, when enabled, use NOAA/NWS. City search uses Open-Meteo and Android Geocoder. Settings and forecasts are stored locally. No advertising or analytics are implemented. Notifications use local scheduling. Open-Meteo data attribution: CC BY 4.0; AndroidX, Compose and WorkManager: Apache 2.0.");TextButton(onClick={startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/en/terms")))}){Text("Weather data terms")};TextButton(onClick={startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.apache.org/licenses/LICENSE-2.0")))}){Text("Apache license")}}})
 if(about) AlertDialog(onDismissRequest={about=false},icon={WearIcon(R.drawable.wc_info)},title={Text("About WearCast")},confirmButton={TextButton(onClick={about=false}){Text("Close")}},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("WearCast "+packageManager.getPackageInfo(packageName,0).versionName);Text("Created by Farshid Roshanravan");Text("A personal weather and clothing advisor that translates forecast conditions into practical clothing recommendations for morning, afternoon, evening and night.");Text("Weather: Open-Meteo and NOAA/NWS. Place search: Open-Meteo and Android Geocoder when available.");Text("Preferences and cached forecasts are stored on your device. Location and search queries are sent to weather and geocoding providers to retrieve results.");Text("Clothing advice is general guidance.")}})
 val catalog=remember{MasterCatalog.get(this@MainActivity)}
 if (wardrobeOpen) AlertDialog(onDismissRequest={wardrobeOpen=false}, title={Text("My Wardrobe")},
     confirmButton={TextButton(onClick={wardrobeOpen=false}){Text("Done")}}, text={
         Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(8.dp)) {
             FilterChip(personalize, {
                 personalize = !personalize
                 prefs.edit().putBoolean("personalizeWardrobe.$wardrobeProfile",personalize).apply()
             }, {Text("Use owned clothing in forecasts")})
             androidx.compose.runtime.key(wardrobeProfile) {
                 WardrobeScreen(wardrobeStore,catalog,wardrobeProfile, { profile ->
                     owned = emptyList()
                     wardrobeProfile = profile
                     personalize = prefs.getBoolean("personalizeWardrobe.$profile", false)
                     prefs.edit().putString("wardrobeProfile",profile).apply()
                 }) { wardrobeRevision++ }
             }
         }
     })

 if(city.isNotBlank()) Text(city,style=MaterialTheme.typography.headlineSmall)
 if(root!=null){
 val source=WeatherRegistry.choice(root.optString("wc_source")) ?: WeatherRegistry.best
 Text(root.sourceName()+(if(root.optBoolean("wc_fallback"))" · Alternate source" else ""),style=MaterialTheme.typography.labelLarge)
 Text(source.vendor.attribution,style=MaterialTheme.typography.bodySmall)
 root.optString("wc_issued").takeIf{it.isNotBlank() && it!="null"}?.let{issued->
 parseInstant(issued)?.atZone(forecast?.zone ?: ZoneId.systemDefault())?.let { Text("Issued ${it.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))}",style=MaterialTheme.typography.bodySmall) }
 }
 }
 if(prefs.getBoolean("weatherAlerts",false) && displayedPlace!=null) OfficialAlertPanel(this@MainActivity,alertReading,forecast?.zone ?: ZoneId.systemDefault())
 if(page=="Activities"){
 ActivityForecast(this@MainActivity,forecast ?: HourlyForecast(java.time.ZoneId.systemDefault(),emptyList(),null,null),catalog,sensitivity,activity,fahrenheit,
 alertReading.alerts,aqi.takeIf{root?.optLong("wc_aqi_updated",0)?.let{stamp->System.currentTimeMillis()-stamp<WeatherService.STALE_MILLIS}==true && it>=0}, owned.takeIf { personalize }
 ){start,duration->if(displayedPlace!=null)comparison=start to duration}
 }else if(root!=null && forecast!=null){
 if(displayedPlace!=null) TextButton(onClick={comparison=java.time.Instant.now() to java.time.Duration.ofHours(12)}){Text("Compare forecasts")}
 TodayForecast(root,forecast,catalog,sensitivity,fahrenheit,aqi,display,owned.takeIf { personalize }){summary->
 startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"WearCast - $city\n$summary"),"Share clothing advice"))
 }
 }
 Text("Clothing advice is general guidance.",style=MaterialTheme.typography.bodySmall)
 }
 }
 }
 }
 }
 }
 }
}


@Composable
private fun SettingsHeading(label: String, icon: Int) {
    HorizontalDivider(Modifier.padding(top = 8.dp))
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WearIcon(icon)
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
