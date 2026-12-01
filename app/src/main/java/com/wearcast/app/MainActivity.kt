package com.wearcast.app
import android.os.Bundle
import android.location.LocationManager
import android.Manifest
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
 private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
 if(granted) locate() else status="Location denied; search for a city."
 }
 private fun locate() {
 try {
 val lm=getSystemService(LOCATION_SERVICE) as LocationManager
 val l=lm.getProviders(true).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
 if(l!=null) load(l.latitude,l.longitude,"Current location") else status="No cached location. Search for a city."
 } catch(e:SecurityException){ permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
 }
 private fun request(url:String):JSONObject {
 val c=URL(url).openConnection(); c.connectTimeout=15000; c.readTimeout=15000
 return JSONObject(c.getInputStream().bufferedReader().use { it.readText() })
 }
 private fun search(q:String) {
 status="Searching..."
 thread {
 try {
 val r=request("https://geocoding-api.open-meteo.com/v1/search?count=1&name="+URLEncoder.encode(q,"UTF-8")).getJSONArray("results").getJSONObject(0)
 runOnUiThread { load(r.getDouble("latitude"),r.getDouble("longitude"),r.getString("name")) }
 } catch(e:Exception){runOnUiThread {status="City search failed. Try another name."}}
 }
 }
 private fun load(lat:Double,lon:Double,name:String){
 status="Loading forecast..."
 thread {
 try {
 val r=request("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&forecast_days=7&current=temperature_2m,apparent_temperature&hourly=apparent_temperature,relative_humidity_2m,precipitation_probability,weather_code,wind_speed_10m,uv_index")
 runOnUiThread { data=r.toString(); city=name; status="Updated"; getPreferences(0).edit().putString("data",data).putString("city",city).apply() }
 } catch(e:Exception){runOnUiThread {status="Update failed; cached forecast may be shown."}}
 }
 }
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState)
 data=getPreferences(0).getString("data","") ?: ""; city=getPreferences(0).getString("city","") ?: ""
 if(data.isNotEmpty()) status="Cached forecast"
 setContent {
 var query by remember { mutableStateOf("") }
 var fahrenheit by remember { mutableStateOf(true) }
 var sensitivity by remember { mutableStateOf(0) }
 var dark by remember { mutableStateOf(true) }
 fun temp(t:Double)= if(fahrenheit) "${(t*1.8+32).toInt()} °F" else "${t.toInt()} °C"
 MaterialTheme(colorScheme=if(dark) darkColorScheme() else lightColorScheme()){
 Surface(Modifier.fillMaxSize()){
 Column(Modifier.safeDrawingPadding().padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
 Text("WearCast",style=MaterialTheme.typography.headlineLarge)
 OutlinedTextField(query,{query=it},label={Text("City")},modifier=Modifier.fillMaxWidth(),singleLine=true)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={if(query.isNotBlank())search(query)}){Text("Search")}; OutlinedButton(onClick={permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)}){Text("Locate")}}
 Text(status)
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(fahrenheit,{fahrenheit=!fahrenheit},{Text(if(fahrenheit)"°F" else "°C")});FilterChip(dark,{dark=!dark},{Text("Dark")})}
 Text("Temperature sensitivity")
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(-1,0,1).forEach { s -> FilterChip(sensitivity==s,{sensitivity=s},{Text(when(s){-1->"Feel cold";1->"Feel warm";else->"Normal"})}) }}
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
