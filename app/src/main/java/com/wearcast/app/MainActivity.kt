package com.wearcast.app
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.app.TimePickerDialog
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
 private var liveRoute by mutableStateOf<String?>(null)
 private var page by mutableStateOf("Home")
 private var activity by mutableStateOf(ActivityProfile.EVERYDAY)
 private var appUpdates by mutableStateOf(false)
 private var mode by mutableStateOf("city")
 private var requestId = 0
 private var locationSignal: CancellationSignal? = null
 private var aqi by mutableIntStateOf(-1)
 private var savedPlaces by mutableStateOf<List<Place>>(emptyList())
 private var lastRefresh by mutableLongStateOf(0L)
 private var displaySnapshot: WeatherSnapshot? = null
 private var startedOnce = false
 private var defaultCity by mutableStateOf("")
 private var activeCity by mutableStateOf("")
 private fun showCache(place: Place?, live: Boolean = false) {
 val snapshot = place?.let { weather.cached(it,live) }
 applyWeather(place,live,snapshot)
 alertReading = place?.let { weather.alertReading(it,false) } ?: AlertReading(emptyList(),false)
 status=if(data.isEmpty()) "Forecast unavailable" else "Cached forecast"
 }
 private fun applyWeather(place: Place?, live: Boolean, snapshot: WeatherSnapshot?) {
 displaySnapshot=snapshot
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
 WearCastLiveWorker.refresh(this)
 lifecycleScope.launch(Dispatchers.IO) { WearWidget.updateAll(applicationContext) }
 val snapshot = if (startedOnce) displayedPlace?.let { weather.cached(it, displayedLive) } else displaySnapshot
 startedOnce = true
 if (!status.startsWith("Refreshing") && !status.startsWith("Finding") &&
 snapshot?.fresh(System.currentTimeMillis()) != true) refresh()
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
 clearKustomPlace(applicationContext, place.id)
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
 WearCastLiveWorker.refresh(this)
 }
 private fun load(lat:Double,lon:Double,name:String,force:Boolean = false){
 val token=++requestId
 val place=Place(name,lat,lon)
 val live=mode=="live"
 if(live && store.live()?.id!=place.id)showCache(place,true)
 status="Refreshing forecast..."
 thread {
 try {
 val result=weather.update(place,live,force)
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
 if(UpdateManager.shouldOpenFromIntent(intent)) appUpdates=true
 openWidget(intent)
 }
 override fun onSaveInstanceState(outState: Bundle) {
 outState.putString("page", page)
 outState.putString("activity", activity.name)
 super.onSaveInstanceState(outState)
 }
 private fun openWidget(intent:Intent){
 liveRoute=intent.getStringExtra("liveRoute")
 if (liveRoute=="studio") page="Settings"

 val id=intent.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID,-1)
 if(id<0)return
 val config=WidgetConfig.read(prefs,id)
 activity=config.activity
 page=if(activity==ActivityProfile.EVERYDAY)"Home" else "Activities"
 if(WearWidget.isLive(store,config))selectLive()
 else WearWidget.place(store,config)?.let(::selectPlace)
 }
 override fun onResume() {
     super.onResume()
     lifecycleScope.launch(Dispatchers.IO) { syncKustomFromSavedCities(this@MainActivity) }
 }
 override fun onCreate(savedInstanceState:Bundle?){
 enableEdgeToEdge()
 super.onCreate(savedInstanceState)
 if (!prefs.contains("setup.step")) {
     val info = packageManager.getPackageInfo(packageName, 0)
     val fresh = needsSetup(info.firstInstallTime, info.lastUpdateTime, store.places().isNotEmpty(), prefs.all.keys)
     val edit = prefs.edit().putInt("setup.step", if (fresh) 0 else -1)
     if (fresh) {
         val region = Locale.getDefault().country
         edit.putBoolean("fahrenheit", region in setOf("US","BS","BZ","KY","PW"))
             .putBoolean("wind.mph", region in setOf("US","GB"))
     }
     edit.apply()
 }
 UpdateManager.schedule(this)
 appUpdates = UpdateManager.shouldOpenFromIntent(intent)
 mode=prefs.getString("mode","city") ?: "city"
 savedPlaces=store.places()
 val initialCity = store.active(savedPlaces)
 defaultCity=store.default(savedPlaces)?.id.orEmpty()
 activeCity=initialCity?.id.orEmpty()
 if(mode=="live")showCache(store.live(),true) else showCache(initialCity)
 if (savedInstanceState == null) openWidget(intent) else {
 page = savedInstanceState.getString("page") ?: "Home"
 activity = ActivityProfile.entries.firstOrNull { it.name == savedInstanceState.getString("activity") } ?: ActivityProfile.EVERYDAY
 }
 setContent {
 var illustrations by remember { mutableStateOf(prefs.getBoolean("home.icons", true)) }
 var adaptive by remember { mutableStateOf(prefs.getBoolean("adaptive", true)) }
 var mph by remember { mutableStateOf(prefs.getBoolean("wind.mph", prefs.getBoolean("fahrenheit",true))) }
 var dashboard by remember { mutableStateOf(Dashboard.read(prefs)) }
 var nav by remember { mutableStateOf(prefs.getString("navigation",null) ?: "Floating") }
 val navigate: (String) -> Unit = { target ->
     page = target
 }
 var query by remember { mutableStateOf("") }
 val root=remember(data){runCatching{JSONObject(data)}.getOrNull()}
 val forecast=remember(root,lastRefresh){root?.hourlyForecast(lastRefresh)}
 var fahrenheit by remember { mutableStateOf(prefs.getBoolean("fahrenheit",true)) }
 var theme by remember { mutableStateOf(prefs.getString("theme","system") ?: "system") }
 var typography by remember { mutableStateOf(WearTypeSettings.read(prefs)) }
 var typographyOpen by rememberSaveable { mutableStateOf(false) }
 var settingsArea by rememberSaveable { mutableStateOf(if(liveRoute=="studio") SettingsArea.NOTIFICATIONS else null) }
 var settingsSearch by rememberSaveable { mutableStateOf("") }
 var wardrobeArea by rememberSaveable { mutableStateOf(WardrobeArea.GARMENTS) }
 var weatherSettings by rememberSaveable { mutableStateOf(false) }
 var weatherHeading by remember(displayedPlace?.id) { mutableStateOf(displayedPlace?.let { prefs.getInt("weatherHeading:${it.id}", -1).takeIf { angle -> angle in 0..359 } }) }

 var comparison by remember(displayedPlace?.id) { mutableStateOf<Pair<java.time.Instant,java.time.Duration>?>(null) }
 var privacy by remember { mutableStateOf(false) }
 var dynamic by remember { mutableStateOf(prefs.getBoolean("dynamic",false)) }
 var notify by remember { mutableStateOf(prefs.getBoolean("notify",false)) }
 var minute by remember { mutableIntStateOf(prefs.getInt("notifyMinute",420).coerceIn(0,1439)) }
 var display by remember { mutableStateOf(DisplayMode.entries.firstOrNull { it.name==prefs.getString("displayMode",null) } ?: DisplayMode.BALANCED) }
 var about by remember { mutableStateOf(false) }
 var helpSupport by rememberSaveable { mutableStateOf(false) }
 val wardrobeStore = remember { WardrobeStore(applicationContext) }
 androidx.compose.runtime.DisposableEffect(wardrobeStore) {
     onDispose { wardrobeStore.close() }
 }
 var kustomOpen by remember { mutableStateOf(false) }
 val profileVibes = remember { mutableStateMapOf<String, DatedVibe>() }
 val profileLifestyleOverrides = remember { mutableStateMapOf<String, TodayLifestyleOverride>() }
 var wardrobeProfile by remember { mutableStateOf(prefs.getString("wardrobeProfile", null) ?: WardrobeStore.DEFAULT_PROFILE) }
 var weatherDetailsSettings by remember { mutableStateOf(WeatherDetailsSettings.read(prefs)) }
 var lifestyleProfile by remember(wardrobeProfile) { mutableStateOf(prefs.lifestyleProfile(wardrobeProfile)) }
 var environmentalAudiences by remember(wardrobeProfile) { mutableStateOf(prefs.environmentalAudiences(wardrobeProfile)) }
 val comfortHistory = remember(wardrobeProfile) { ComfortHistory(applicationContext, wardrobeProfile) }
 val plannerPreferences = remember(wardrobeProfile) { PlannerPreferences(applicationContext, wardrobeProfile) }
 val sensitivityKey = temperatureSensitivityKey(wardrobeProfile)
 var sensitivity by remember(sensitivityKey) { mutableIntStateOf(prefs.getInt(sensitivityKey, 0)) }
 var todayActivity by remember {
     mutableStateOf(ActivityProfile.entries.firstOrNull { it.name == prefs.getString("todayActivity", null) }
         ?: ActivityProfile.EVERYDAY)
 }
 var wardrobeRevision by remember { mutableStateOf(0) }
 var personalize by remember { mutableStateOf(prefs.getBoolean("personalizeWardrobe.$wardrobeProfile", false)) }
 var owned by remember(wardrobeProfile) { mutableStateOf(emptyList<WardrobeItem>()) }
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
 WearTheme(theme,dynamic,typography){
 CompositionLocalProvider(LocalIllustrations provides illustrations, LocalMph provides mph) {
 Surface(Modifier.fillMaxSize()){
 val todayScroll = rememberScrollState()
 val weatherDetailsScroll = rememberScrollState()
 val activityScroll = rememberScrollState()
 val wardrobeScroll = rememberScrollState()
 val settingsScroll = rememberScrollState()
 LaunchedEffect(displayedPlace?.id) { weatherDetailsScroll.scrollTo(0) }
 LaunchedEffect(wardrobeArea) { wardrobeScroll.scrollTo(0) }
 LaunchedEffect(settingsArea) { settingsScroll.scrollTo(0) }
 val destinationState = rememberSaveableStateHolder()
 var step by remember { mutableIntStateOf(prefs.getInt("setup.step",-1)) }
 val wizard = step in 0..7 && !appUpdates
 fun setup(next: Int) {
     step=next
     prefs.edit().putInt("setup.step",next).apply()
     settingsArea=null
     page="Home"
 }
 LaunchedEffect(liveRoute) {
     val route=liveRoute ?: return@LaunchedEffect
     if(route=="studio") {
         page="Settings"
         settingsArea=SettingsArea.NOTIFICATIONS
         settingsScroll.scrollTo(0)
     } else if(route=="outfit") {
         val livePrefs=getSharedPreferences("wearcast_live",MODE_PRIVATE)
         when(val target=livePrefs.getString("city",WidgetConfig.FOLLOW_APP)) {
             WidgetConfig.DEFAULT -> store.default()?.let(::selectPlace)
             WidgetConfig.FOLLOW_APP -> Unit
             else -> savedPlaces.firstOrNull { it.id==target }?.let(::selectPlace)
         }
         todayActivity=ActivityProfile.entries.firstOrNull { it.name==livePrefs.getString("activity",null) } ?: ActivityProfile.EVERYDAY
         page="Home"
         todayScroll.scrollTo(0)
     }
     liveRoute=null
 }
 // Read route state directly inside Surface so navigation transitions always recompose the active tree.
 val destination = page
 val forecastPage = !wizard && (destination == "Home" || destination == "Activities" || destination == "Weather details")
 BackHandler(enabled = destination != "Home") {
     if (destination == "Settings" && settingsArea != null) settingsArea = null else page = "Home"
 }
 BackHandler(wizard) { setup(step-1) }
 val config = LocalConfiguration.current
 val windowWidth = config.screenWidthDp.dp
 val windowHeight = config.screenHeightDp.dp
 val layouts = remember { androidx.window.layout.WindowInfoTracker.getOrCreate(this@MainActivity)
     .windowLayoutInfo(this@MainActivity) }
 val layout by layouts.collectAsState(initial = null)
 val fold = layout?.displayFeatures?.filterIsInstance<androidx.window.layout.FoldingFeature>()
     ?.firstOrNull { it.isSeparating || it.occlusionType == androidx.window.layout.FoldingFeature.OcclusionType.FULL }
 val density = LocalDensity.current
 val safePane = with(density) {
     when (fold?.orientation) {
         androidx.window.layout.FoldingFeature.Orientation.VERTICAL -> Modifier.padding(start = fold.bounds.right.toDp())
         androidx.window.layout.FoldingFeature.Orientation.HORIZONTAL -> Modifier.padding(bottom =
             (windowHeight - fold.bounds.top.toDp()).coerceAtLeast(0.dp))
         else -> Modifier
     }
 }
 Box(safePane.safeDrawingPadding().fillMaxSize(),contentAlignment=androidx.compose.ui.Alignment.TopCenter){
 val wide = adaptive && windowWidth >= 840.dp * density.fontScale && windowHeight >= 400.dp
 val rail = wide && !wizard && nav!="Three-dot menu"
 Row(Modifier.widthIn(max=if(wide)1280.dp else 720.dp).fillMaxSize()) {
 if(rail) NavigationRail {
     destinations.forEach { (name, icon) ->
         NavigationRailItem(destination==name,{ navigate(name) },{ WearIcon(icon) },label={ Text(name) })
     }
 }
 Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal=16.dp),
 verticalArrangement=Arrangement.spacedBy(8.dp)){
 Spacer(Modifier.height(4.dp))
 Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).zIndex(2f), verticalAlignment=androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(10.dp)){
 androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.ic_wearcast),null,Modifier.size(42.dp))
 Text("WearCast",Modifier.weight(1f),style=MaterialTheme.typography.headlineMedium)
 if (forecastPage) IconButton(onClick={refresh()}, modifier = Modifier.minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("header_refresh")){WearIcon(R.drawable.wc_refresh,"Refresh forecast")}
 if (!wizard) IconButton(onClick={settingsArea=null;page="Settings"}, modifier = Modifier.minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("header_settings")){WearIcon(R.drawable.wc_preferences,"Settings")}
 if(!wizard && nav=="Three-dot menu") DestinationMenu(navigate)
 }
 if (forecastPage) {
 Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).zIndex(1f), verticalAlignment=androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(4.dp)){
 val cityScroll = rememberScrollState()
 LaunchedEffect(mode, activeCity) { cityScroll.scrollTo(0) }
 Row(Modifier.weight(1f).clipToBounds().horizontalScroll(cityScroll), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
     val names = remember(savedPlaces) { savedPlaces.groupingBy { it.name.substringBefore(",") }.eachCount() }
     val active = savedPlaces.firstOrNull { mode=="city" && it.id==activeCity }
     val options = listOfNotNull(active) + listOf<Place?>(null) + savedPlaces.filterNot { it == active }
     options.forEach { place ->
         if (place == null) {
             FilterChip(mode=="live", ::selectLive, { Text("Current location") },
                 leadingIcon={ WearIcon(R.drawable.wc_pin,size=18) })
         } else {
             val short = place.name.substringBefore(",")
             FilterChip(active==place, { selectPlace(place) }, { Text(if(names[short]==1) short else place.name) },
                 leadingIcon=if(defaultCity==place.id) {{ WearIcon(R.drawable.wc_star,"Default city",18) }} else null)
         }
     }
 }
 IconButton(
     onClick={settingsArea=SettingsArea.LOCATIONS;page="Settings"},
     modifier = Modifier.zIndex(1f).minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("home_add_location")
 ){WearIcon(R.drawable.wc_add,"Add a saved city")}
 }
 }
 val LocationControls: @Composable () -> Unit = {
 Text("Choose a saved city or follow your current location.",style=MaterialTheme.typography.bodySmall)
 var pendingRemoval by remember { mutableStateOf<Place?>(null) }
 FilterChip(selected = mode == "live", onClick = ::selectLive,
     label = { Text("Use current location") }, leadingIcon = { WearIcon(R.drawable.wc_pin) })
 if (savedPlaces.isNotEmpty()) Text("Saved cities", style = MaterialTheme.typography.titleMedium)
 savedPlaces.forEachIndexed { index, place ->
     OutlinedCard(Modifier.fillMaxWidth()) {
         Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
             FilterChip(selected = mode == "city" && activeCity == place.id,
                 onClick = { selectPlace(place) }, label = { Text(place.name) },
                 leadingIcon = { WearIcon(R.drawable.wc_pin) })
             FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                 FilterChip(selected = defaultCity == place.id, onClick = {
                     defaultCity = place.id
                     prefs.edit().putString("defaultPlace", defaultCity).apply()
                     WearWidget.updateAll(this@MainActivity)
                 }, label = { Text(if (defaultCity == place.id) "Default city" else "Set default") })
                 if (index > 0) OutlinedButton(onClick = {
                     savedPlaces = savedPlaces.toMutableList().apply { add(index - 1, removeAt(index)) }
                     store.savePlaces(savedPlaces)
                 }) { Text("Move up") }
                 IconButton(onClick = { pendingRemoval = place }, modifier = Modifier.minimumInteractiveComponentSize().sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                     WearIcon(R.drawable.wc_delete, "Delete ${place.name}", tint = MaterialTheme.colorScheme.error)
                 }
             }
         }
     }
 }
 pendingRemoval?.let { place ->
     AlertDialog(onDismissRequest = { pendingRemoval = null },
         title = { Text("Delete saved city?") },
         text = { Text(place.name) },
         confirmButton = {
             TextButton(onClick = { remove(place); pendingRemoval = null }) { Text("Delete") }
         },
         dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text("Cancel") } })
 }
 OutlinedTextField(query,{query=it;search(it)},modifier=Modifier.fillMaxWidth(),label={Text("City or neighborhood")},singleLine=true,leadingIcon={WearIcon(R.drawable.wc_search)})
 Text(searchStatus,style=MaterialTheme.typography.bodySmall)
 suggestions.forEach{p->TextButton(onClick={selectPlace(p);query=""}){Text(p.name)}}
 Button(onClick={search(query)}){Text("Search")}
 }
 val catalog by remember { lazy { MasterCatalog.get(this@MainActivity) } }
 var style by remember(wardrobeProfile) { mutableStateOf(prefs.personalStyle(wardrobeProfile)) }
 val ComfortControls: @Composable () -> Unit = {
 Text("Adjust clothing advice to your personal comfort. This does not change the weather forecast.",style=MaterialTheme.typography.bodySmall)
 Text("Applies to the selected wardrobe profile in Home and Activities. Widgets and reminders use the default profile.", style = MaterialTheme.typography.bodySmall)
 listOf(-1, 0, 1).forEach { value ->
     FilterChip(selected = sensitivity == value, onClick = {
         sensitivity = value
         prefs.edit().putInt(sensitivityKey, value).apply()
         WearCastLiveWorker.refresh(this@MainActivity)
         if (wardrobeProfile == WardrobeStore.DEFAULT_PROFILE) lifecycleScope.launch(Dispatchers.IO) {
             WearWidget.updateAll(this@MainActivity)
             syncKustomFromSavedCities(applicationContext)
         }
     }, label = { Text(when (value) { -1 -> "Feel cold"; 1 -> "Feel warm"; else -> "Normal" }) })
 }
 StyleControls(style, catalog, wizard) { next ->
     style = next
     prefs.edit().putString("style1.$wardrobeProfile", next.sorted().joinToString(",")).apply()
     WearCastLiveWorker.refresh(this@MainActivity)
     if (wardrobeProfile == WardrobeStore.DEFAULT_PROFILE) lifecycleScope.launch(Dispatchers.IO) {
         WearWidget.updateAll(this@MainActivity)
         syncKustomFromSavedCities(applicationContext)
     }
 }
 LifestyleProfileControls(lifestyleProfile, fahrenheit, wizard) { next ->
     lifestyleProfile = next
     prefs.saveLifestyleProfile(next)
 }
 if (!wizard) {
     OutlinedCard(Modifier.fillMaxWidth()) {
         Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
             Text("Environmental advisory audience", style = MaterialTheme.typography.titleMedium)
             Text("Optional local-only planning audience. Stored on this device only and never shared with widgets, KWGT, or AI.", style = MaterialTheme.typography.bodySmall)
             FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                 EnvironmentalAudience.entries.forEach { aud ->
                     val selected = aud in environmentalAudiences
                     FilterChip(
                         selected = selected,
                         onClick = {
                             val next = if (aud == EnvironmentalAudience.GENERAL_ADULT) {
                                 setOf(EnvironmentalAudience.GENERAL_ADULT)
                             } else {
                                 val updated = if (selected) environmentalAudiences - aud else (environmentalAudiences - EnvironmentalAudience.GENERAL_ADULT) + aud
                                 updated.ifEmpty { setOf(EnvironmentalAudience.GENERAL_ADULT) }
                             }
                             environmentalAudiences = next
                             prefs.saveEnvironmentalAudiences(wardrobeProfile, next)
                         },
                         label = { Text(aud.label) }
                     )
                 }
             }
         }
     }
 }
 if (!wizard) {
     val reading = forecast?.let { root?.weatherForNow(it, Instant.now()) }
     Text("Current preview", style = MaterialTheme.typography.titleMedium)
     Text(if (reading == null || reading.stale) "A fresh cached forecast is needed."
          else RecommendationEngine(catalog).recommend(ActivityRequest(sensitivity=sensitivity,
              style=style.withWardrobe(owned.takeIf { personalize }, catalog.styleReference)),listOf(reading.hour)).summary())
 }
 }
 val NotificationControls: @Composable () -> Unit = {
 WearCastLiveSettings(savedPlaces, wizard)
 Text("Receive daily clothing advice around your selected time. Delivery time is approximate.",style=MaterialTheme.typography.bodySmall)
 SettingsSwitch("Daily clothing advice", notify) {
     notify = it
     prefs.edit().putBoolean("notify", it).apply()
     if (it && Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 22)
     DailyWorker.schedule(this@MainActivity)
 }
 TextButton(onClick={TimePickerDialog(this@MainActivity,{_,h,m->minute=h*60+m;prefs.edit().putInt("notifyMinute",minute).apply();DailyWorker.schedule(this@MainActivity)},minute/60,minute%60,false).show()}){Text(String.format(Locale.US,"%02d:%02d",minute/60,minute%60))}
 }
 if (wizard) {
     val wizardScroll = rememberScrollState()
     LaunchedEffect(step) { wizardScroll.scrollTo(0) }
     Column(Modifier.weight(1f).verticalScroll(wizardScroll), verticalArrangement=sectionGap) {
         val titles=listOf("Welcome to WearCast","Navigation","Appearance","Home","Location and units","Comfort","Notifications","Review")
         Text("${step+1} / 8 · ${titles[step]}",style=MaterialTheme.typography.headlineSmall)
         when(step) {
             0 -> Text("Know the weather. Dress accordingly. Choices save as you go. Skip to keep your current settings. No account required.")
             1 -> NavigationChoices(nav) { nav=it; prefs.edit().putString("navigation",it).apply() }
             2 -> {
                 Choices("Theme",listOf("system","light","dark","amoled"),theme) {
                     theme=it; prefs.edit().putString("theme",it).apply()
                 }
                 Choices("Typeface",listOf("System","Sans serif","Serif","Monospace"),typography.family) {
                     typography=typography.copy(family=it); typography.save(prefs)
                 }
                 Text("What to Wear Now",style=MaterialTheme.typography.titleLarge)
                 Text("Light jacket · Walking shoes")
             }
             3 -> DashboardEditor(dashboard) { dashboard=it; it.save(prefs) }
             4 -> {
                 Choices("Temperature",listOf("°C","°F"),if(fahrenheit)"°F" else "°C") {
                     fahrenheit=it=="°F"; prefs.edit().putBoolean("fahrenheit",fahrenheit).apply()
                 }
                 Choices("Wind",listOf("mph","km/h"),if(mph)"mph" else "km/h") {
                     mph=it=="mph"; prefs.edit().putBoolean("wind.mph",mph).apply()
                 }
                 Text(status)
                 LocationControls()
             }
             5 -> {
                 ComfortControls()
                 Choices("Clothing detail",DisplayMode.entries.map { it.label },display.label) { label ->
                     display=DisplayMode.entries.first { it.label==label }
                     prefs.edit().putString("displayMode",display.name).apply()
                 }
             }
             6 -> {
                 NotificationControls()
                 var official by remember { mutableStateOf(prefs.getBoolean("weatherAlerts",false)) }
                 SettingsSwitch("Official weather alerts where available",official) {
                     official=it; prefs.edit().putBoolean("weatherAlerts",it).apply()
                 }
             }
             7 -> {
                 Text("$nav · $theme · ${typography.family} · ${dashboard.mode}")
                 Text("${city.ifBlank { "No city yet" }} · ${if(fahrenheit)"°F" else "°C"} · ${if(mph)"mph" else "km/h"}")
                 Text("${display.label} clothing · Daily advice ${if(notify)"on" else "off"}")
             }
         }
     }
     FlowRow {
         if(step>0) TextButton({ setup(step-1) }) { Text("Back") }
         if(step<7) TextButton({ setup(-1) }) { Text("Skip") }
         Button({ setup(if(step==7)-1 else step+1) }) { Text(if(step==7)"Finish" else "Continue") }
     }
 } else if (destination == "Travel") {
     destinationState.SaveableStateProvider("Travel") {
         TravelPackingScreen(store, wardrobeStore, wardrobeProfile, Modifier.weight(1f)) {
             settingsArea = SettingsArea.LOCATIONS
             page = "Settings"
         }
     }
 } else {
 val scrollBody: @Composable (Modifier) -> Unit = { bodyModifier ->
 Column(bodyModifier.fillMaxSize().verticalScroll(when(destination) {
     "Weather details" -> weatherDetailsScroll
     "Activities" -> activityScroll
     "Wardrobe" -> wardrobeScroll
     "Settings" -> settingsScroll
     else -> todayScroll
 }).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
 if (forecastPage) {
 val syncing=status.startsWith("Refreshing") || status.startsWith("Finding")
 val error=status.startsWith("Refresh failed") || status.startsWith("Location unavailable")
 if(status !in setOf("Forecast updated", "Cached forecast") || lastRefresh==0L) Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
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
 if (savedPlaces.isEmpty() && !syncing && mode!="live") TextButton(onClick = { settingsArea=SettingsArea.LOCATIONS;page="Settings" }) { Text("Add a city") }
 if (lastRefresh > 0) {
 val localUpdate = Instant.ofEpochMilli(lastRefresh).atZone(forecast?.zone ?: ZoneId.systemDefault())
 val formatted = localUpdate.format(if (localUpdate.toLocalDate() == java.time.LocalDate.now(localUpdate.zone))
     DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) else DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
 val label = when {
     System.currentTimeMillis() - lastRefresh > WeatherService.STALE_MILLIS -> "Stale forecast"
     status=="Cached forecast" -> "Cached"
     else -> "Updated"
 }
 Text("$label · $formatted · ${root?.sourceName().orEmpty()}", style=MaterialTheme.typography.bodySmall)
 }
 }
 if(destination=="Settings"){
 val area = settingsArea
 if (area == SettingsArea.WIDGETS && kustomOpen) {
     KustomStudio(store, activity, wardrobeStore, wardrobeProfile) { kustomOpen = false }
 } else if (area == null) {
     SettingsDirectory(settingsSearch, { settingsSearch = it.take(100) }, detail = { section ->
         when (section) {
             SettingsArea.LOCATIONS -> savedPlaces.firstOrNull { it.id == defaultCity }?.let { "Default · ${it.name}" }
             SettingsArea.APPEARANCE -> when (theme) {
                 "light" -> "Light"
                 "dark" -> "Dark"
                 "amoled" -> "AMOLED black"
                 else -> "Follow system"
             }
             SettingsArea.COMFORT -> "Clothing, styles and coverage · " + when (sensitivity) { -1 -> "Feel cold"; 1 -> "Feel warm"; else -> "Normal" }
             SettingsArea.NOTIFICATIONS -> if (notify) "Daily advice on" else "Daily advice off"
             else -> null
         }
     }) { settingsArea = it }
 } else {
 TextButton(onClick = { settingsArea = null }) { Text("All settings") }
 if(area!=SettingsArea.NOTIFICATIONS) Text(area.label, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
 when (area) {
 SettingsArea.LOCATIONS -> {
 LocationControls()
 }
 SettingsArea.APPEARANCE -> {
 TextButton({ setup(0) }) { Text("Run setup again") }
 DashboardEditor(dashboard) { dashboard=it; it.save(prefs) }
 NavigationChoices(nav) { nav=it; prefs.edit().putString("navigation",it).apply() }
 SettingsSwitch("Illustrate garments", illustrations) { illustrations=it; prefs.edit().putBoolean("home.icons",it).apply() }
 SettingsSwitch("Adapt to wide windows", adaptive) { adaptive=it; prefs.edit().putBoolean("adaptive",it).apply() }
 TextButton({ settingsArea=SettingsArea.NOTIFICATIONS }) { Text("Notification Studio") }
 TextButton({
     theme="system"; dynamic=false; typography=WearTypeSettings(); typography.save(prefs)
     nav="Floating"; illustrations=true; adaptive=true
     prefs.edit().remove("navigation").remove("theme").remove("dynamic").remove("home.icons").remove("adaptive").apply()
 }) { Text("Reset theme, type and navigation") }
 Choices("Wind speed", listOf("mph", "km/h"), if(mph)"mph" else "km/h") {
     mph=it=="mph"; prefs.edit().putBoolean("wind.mph",mph).apply()
 }
 SettingsHeading("Temperature units", R.drawable.wc_heat)
 Text("Choose Fahrenheit or Celsius for displayed temperatures.",style=MaterialTheme.typography.bodySmall)
 FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf(true,false).forEach{f->FilterChip(fahrenheit==f,{fahrenheit=f;prefs.edit().putBoolean("fahrenheit",f).apply();WearWidget.updateAll(this@MainActivity)},{Text(if(f)"Fahrenheit" else "Celsius")})}}
 SettingsHeading("Appearance", R.drawable.wc_sun)
 Text("Choose a theme or match your device. Wallpaper colors are supported on Android 12 and newer.",style=MaterialTheme.typography.bodySmall)
 FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
     listOf("system" to "Follow system", "light" to "Day / light", "dark" to "Night / dark", "amoled" to "AMOLED black")
         .forEach { (key, label) ->
             FilterChip(theme == key, { theme = key; prefs.edit().putString("theme", key).apply() }, { Text(label) })
         }
 }
 SettingsSwitch("Wallpaper colors", dynamic, enabled = Build.VERSION.SDK_INT >= 31) {
     dynamic = it
     prefs.edit().putBoolean("dynamic", it).apply()
 }
 Button(onClick={typographyOpen=true}){Text("Typography")}
 SettingsHeading("Clothing detail", R.drawable.wc_home)
 Text("Simple shows the essentials. Balanced adds outfit and weather details. Detailed adds period advice.",style=MaterialTheme.typography.bodySmall)
 FlowRow { DisplayMode.entries.forEach { option ->
 FilterChip(display==option,{display=option;prefs.edit().putString("displayMode",option.name).apply()},{Text(option.label)})
 } }
 SettingsHeading("Weather Details visuals", R.drawable.wc_overcast)
 WeatherDetailsAppearanceEditor(weatherDetailsSettings) { next ->
     weatherDetailsSettings = next
     next.save(prefs)
 }
 }
 SettingsArea.NOTIFICATIONS -> {
 NotificationControls()
 }
 SettingsArea.COMFORT -> {
 ComfortControls()
 }
 SettingsArea.WEATHER -> {
     Button(onClick={weatherSettings=true}){Text("Choose forecast sources")}
     OutlinedButton(onClick={page="Weather details"}, enabled = root != null && forecast != null) { Text("Weather details and optional data") }
     OutlinedButton(onClick={settingsArea=SettingsArea.APPEARANCE}) { Text("Customize Weather Snapshot") }
 }
 SettingsArea.AI -> AiIntelligenceSettings()
 SettingsArea.WARDROBE -> Button(onClick={wardrobeArea=WardrobeArea.PROFILES;page="Wardrobe"}){Text("Manage local profiles")}
 SettingsArea.BACKUP -> {
     SettingsExport()
     Button(onClick = { wardrobeArea = WardrobeArea.BACKUP; page = "Wardrobe" }) {
         Text("Open inventory files")
     }
 }
 SettingsArea.TRAVEL -> Button(onClick={page="Travel"}){Text("Open travel planner")}
 SettingsArea.WIDGETS -> {
     Text("Add WearCast in the Android launcher. Open the gear on a widget to change its city, layout and colors.")
     Button(onClick={kustomOpen=true}){Text("Open KWGT Studio")}
 }
 SettingsArea.PRIVACY -> Button(onClick={privacy=true}){Text("Privacy and licenses")}
 SettingsArea.SUPPORT -> Button(onClick={helpSupport=true}){Text("Open help and feedback")}
 SettingsArea.ABOUT -> {
     Text("WearCast ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}")
     UpdateManager.AboutButton { appUpdates = true }
     TextButton(onClick={about=true}){Text("About WearCast")}
 }
 }
 }
 }
 UpdateManager.DialogHost(appUpdates) { appUpdates = false }
 if(typographyOpen) WearTypographyDialog(typography, onApply = {
     typography = it
     it.save(prefs)
     typographyOpen = false
 }) { typographyOpen = false }
 if(helpSupport) HelpSupportDialog(theme, fahrenheit) { helpSupport=false }
 if(weatherSettings) WeatherPreferencesDialog(store,weather,displayedPlace,
 onDismiss={weatherSettings=false;refresh()},onApply={weatherSettings=false;refresh()})
 val comparisonPlace=displayedPlace
 val comparisonWindow=comparison
 if(comparisonPlace!=null && comparisonWindow!=null) WeatherComparisonDialog(weather,comparisonPlace,displayedLive,
 comparisonWindow.first,comparisonWindow.second,forecast?.zone ?: ZoneId.systemDefault(),fahrenheit){comparison=null}
 if (privacy) AlertDialog(
     onDismissRequest = { privacy = false },
     title = { Text("Privacy and licenses") },
     confirmButton = { TextButton(onClick = { privacy = false }) { Text("Close") } },
     text = {
         Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
             Text("Forecast coordinates go to the selected weather service and any enabled fallback. Optional US alerts use NOAA/NWS. City search sends your query to Open-Meteo or Android Geocoder.")
             Text("Settings, cached forecasts and wardrobe records stay on your device. You can manage these records in WearCast and clear app data in Android settings. Files you export are managed separately. WearCast has no advertising or analytics.")
             Text("Open-Meteo data: CC BY 4.0. AndroidX, Compose and WorkManager: Apache 2.0. Astronomy Engine 2.1.19: MIT, Don Cross.")
             DeveloperContact()
             TextButton(onClick = {
                 startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/roshanravan/WearCast/blob/main/PRIVACY.md")))
             }) { Text("Privacy policy") }
             TextButton(onClick = {
                 startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/en/terms")))
             }) { Text("Weather data terms") }
             TextButton(onClick = {
                 startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.apache.org/licenses/LICENSE-2.0")))
             }) { Text("Apache license") }
         }
     }
 )
 if (about) AlertDialog(
     onDismissRequest = { about = false },
     icon = { WearIcon(R.drawable.wc_info) },
     title = { Text("About WearCast") },
     confirmButton = { TextButton(onClick = { about = false }) { Text("Close") } },
     text = {
         Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
             Text("WearCast ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE} · ${BuildConfig.DISTRIBUTION_CHANNEL}")
             SupportWearCastCard()
             AboutProjectLinks()
             TextButton(onClick = { about = false; helpSupport = true }) { Text("Help & Support") }
             DeveloperContact()
             Text("A personal weather and clothing advisor that translates forecast conditions into practical clothing recommendations for morning, afternoon, evening and night.")
             Text("Weather: Open-Meteo and NOAA/NWS. Place search: Open-Meteo and Android Geocoder when available.")
             Text("Preferences and cached forecasts are stored on your device. Location and search queries are sent to weather and geocoding providers to retrieve results.")
             Text("Clothing advice is general guidance.")
         }
     }
 )

 if (destination == "Wardrobe") {
             Text("My Wardrobe", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
             SettingsSwitch("Use owned clothing in forecasts", personalize) {
                 personalize = it
                 prefs.edit().putBoolean("personalizeWardrobe.$wardrobeProfile",personalize).apply()
             }
             Text("Show ready garments from the active profile alongside forecast advice.",
                 style = MaterialTheme.typography.bodySmall)
             TextButton(onClick = { page = "Travel" }) { Text("Travel packing") }
             destinationState.SaveableStateProvider("Wardrobe:$wardrobeProfile") {
                 WardrobeScreen(wardrobeStore, catalog, wardrobeProfile, prefs, wardrobeArea, { wardrobeArea = it },
                     onProfile = { profile ->
                         owned = emptyList()
                         if (wardrobeProfile != profile) clearKustomWardrobe(applicationContext)
                         wardrobeProfile = profile
                         personalize = prefs.getBoolean("personalizeWardrobe.$profile", false)
                         prefs.edit().putString("wardrobeProfile", profile).apply()
                     },
                     onProfileDeleted = { profile ->
                         profileVibes.remove(profile)
                         profileLifestyleOverrides.remove(profile)
                         ComfortHistory(applicationContext, profile).removeProfile()
                         PlannerPreferences(applicationContext, profile).clear()
                         prefs.edit()
                             .remove(temperatureSensitivityKey(profile))
                             .remove("personalizeWardrobe.$profile")
                             .remove("style1.$profile")
                             .remove(lifestylePrefsKey(profile))
                             .remove(audiencePrefsKey(profile))
                             .apply()
                     },
                     onChanged = {
                         clearKustomWardrobe(applicationContext)
                         style = prefs.personalStyle(wardrobeProfile)
                         val restoredSensitivity = prefs.getInt(sensitivityKey, 0)
                         if (sensitivity != restoredSensitivity) {
                             sensitivity = restoredSensitivity
                             if (wardrobeProfile == WardrobeStore.DEFAULT_PROFILE) WearWidget.updateAll(this@MainActivity)
                         }
                         personalize = prefs.getBoolean("personalizeWardrobe.$wardrobeProfile", false)
                         wardrobeRevision++
                     }
                 )
             }
 }

 if (forecastPage) {
 if(prefs.getBoolean("weatherAlerts",false) && displayedPlace!=null) OfficialAlertPanel(this@MainActivity,alertReading,forecast?.zone ?: ZoneId.systemDefault())
 if(destination=="Activities"){
 key(wardrobeProfile) {
 ActivityForecast(this@MainActivity,forecast ?: HourlyForecast(java.time.ZoneId.systemDefault(),emptyList(),null,null),catalog,sensitivity,activity,fahrenheit,
 alertReading.alerts,aqi.takeIf{root?.optLong("wc_aqi_updated",0)?.let{stamp->System.currentTimeMillis()-stamp<WeatherService.STALE_MILLIS}==true && it>=0}, owned.takeIf { personalize }, comfortHistory, plannerPreferences, style,
 root = root, audiences = environmentalAudiences, advancedAir = displayedPlace?.let { prefs.getBoolean("weatherAirAdvanced:${it.id}", false) } == true
 ){start,duration->if(displayedPlace!=null)comparison=start to duration}
 }
 }else if(destination=="Home" && root!=null && forecast!=null){
 key(wardrobeProfile) {
 TodayForecast(wide, dashboard, { dashboard=it; it.save(prefs) }, root, forecast, catalog, sensitivity, fahrenheit, aqi, display, owned.takeIf { personalize },
     todayActivity, { selected ->
         todayActivity = selected
         prefs.edit().putString("todayActivity", selected.name).apply()
     }, style, wardrobeProfile, profileVibes,
     lifestyleProfile = lifestyleProfile,
     lifestyleOverrides = profileLifestyleOverrides,
     locationId = displayedPlace?.id ?: "active",
     alerts = alertReading.alerts,
     audiences = environmentalAudiences,
     advancedAir = displayedPlace?.let { prefs.getBoolean("weatherAirAdvanced:${it.id}", false) } == true,
     onWeatherDetails = { page = "Weather details" }) { summary ->
 startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"WearCast - $city\n$summary"),"Share clothing advice"))
 }
 }
 }
 if (destination == "Weather details" && root != null && forecast != null) AdvancedWeatherDetails(root, forecast, city, aqi, fahrenheit,
     displayedPlace?.let { prefs.getBoolean("weatherAdvanced:${it.id}", false) } == true,
     onAdvanced = { enabled -> displayedPlace?.let { place ->
         store.setWeatherDetailPreference(place, displayedLive, "weatherAdvanced", enabled)
         if (enabled) load(place.lat, place.lon, place.name, force = true) else { showCache(place, displayedLive); lifecycleScope.launch(Dispatchers.IO) { WearWidget.updateAll(applicationContext); syncKustomFromSavedCities(applicationContext) } }
     } }, advancedAir = displayedPlace?.let { prefs.getBoolean("weatherAirAdvanced:${it.id}", false) } == true,
     onAdvancedAir = { enabled -> displayedPlace?.let { place ->
         store.setWeatherDetailPreference(place, displayedLive, "weatherAirAdvanced", enabled)
         if (enabled) load(place.lat, place.lon, place.name, force = true) else { showCache(place, displayedLive); lifecycleScope.launch(Dispatchers.IO) { WearWidget.updateAll(applicationContext); syncKustomFromSavedCities(applicationContext) } }
     } }, alertFields = officialAlertValues(prefs.getBoolean("weatherAlerts", false), displayedPlace?.let(WeatherRegistry::mayHaveNwsCoverage) == true, alertReading), heading = weatherHeading, onHeading = { heading ->
     weatherHeading = heading
     displayedPlace?.let { place -> prefs.edit().putInt("weatherHeading:${place.id}", heading ?: -1).apply() }
     lifecycleScope.launch(Dispatchers.IO) { syncKustomFromSavedCities(applicationContext) }
 }, alertReading = alertReading,
     detailsSettings = weatherDetailsSettings,
     onDetailsSettings = { next -> weatherDetailsSettings = next; next.save(prefs) },
     audiences = environmentalAudiences,
     onAudiences = { next -> environmentalAudiences = next; prefs.saveEnvironmentalAudiences(wardrobeProfile, next) },
     ownedWardrobe = owned.takeIf { personalize },
     onCompare = displayedPlace?.let { { comparison = Instant.now() to java.time.Duration.ofHours(12) } }
 ) { page = "Home" }
 if(destination=="Home" && displayedPlace!=null) OutlinedButton(onClick={comparison=java.time.Instant.now() to java.time.Duration.ofHours(12)}){Text("Compare forecasts")}
 if(city.isNotBlank()) Text(city,Modifier.semantics { heading() },style=MaterialTheme.typography.headlineSmall)
 if(root!=null){
 val source=WeatherRegistry.choice(root.optString("wc_source")) ?: WeatherRegistry.best
 Text(root.sourceName()+(if(root.optBoolean("wc_fallback"))" · Alternate source" else ""),style=MaterialTheme.typography.labelLarge)
 Text(source.vendor.attribution,style=MaterialTheme.typography.bodySmall)
 root.optString("wc_issued").takeIf{it.isNotBlank() && it!="null"}?.let{issued->
 parseInstant(issued)?.atZone(forecast?.zone ?: ZoneId.systemDefault())?.let { Text("Issued ${it.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))}",style=MaterialTheme.typography.bodySmall) }
 }
 }
 Text("Clothing advice is general guidance.",style=MaterialTheme.typography.bodySmall)
 }
 }
 }
 key(destination) {
     if (forecastPage) {
         val refreshState = rememberPullToRefreshState()
         PullToRefreshBox(
             isRefreshing = status.startsWith("Refreshing") || status.startsWith("Finding"),
             onRefresh = { refresh() },
             state = refreshState,
             modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()
         ) {
             scrollBody(Modifier)
         }
     } else {
         Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
             scrollBody(Modifier)
         }
     }
 }
 }
 if(!wizard && !rail && nav!="Three-dot menu") Destinations(nav,destination,navigate)
 }
 }
 }
 }
 }
 }
 }
 }
}

@Composable
private fun DeveloperContact() {
    Column {
        Text("Developed by Farshid Roshanravan (roshanravan)")
        SelectionContainer {
            Text("Support email: $SUPPORT_EMAIL")
        }
    }
}

internal fun temperatureSensitivityKey(profileId: String): String =
    if (profileId == WardrobeStore.DEFAULT_PROFILE) "sensitivity" else "sensitivity.$profileId"

@Composable
private fun SettingsHeading(label: String, icon: Int) {
    HorizontalDivider(Modifier.padding(top = 8.dp))
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WearIcon(icon)
        Text(label, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SettingsSwitch(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, Modifier.weight(1f), color = if (enabled) LocalContentColor.current
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}
