package com.wearcast.app
import org.json.JSONObject
object DailyAdvice {
 fun layers(t:Double):String=when {
 t<0 -> "Base: thermal • Middle: fleece • Outer: insulated coat"
 t<10 -> "Base: long sleeves • Middle: sweater • Outer: warm jacket"
 t<18 -> "Base: shirt • Middle: optional sweater • Outer: light jacket"
 t<25 -> "Base: breathable shirt • Middle: optional light layer • Outer: as needed"
 else -> "Base: breathable lightweight clothing • Middle: none • Outer: optional sun protection"
 }
 fun summary(root:JSONObject,sensitivity:Int):String {
 val h=root.getJSONObject("hourly")
 val times=h.getJSONArray("time")
 val date=root.getJSONObject("current").getString("time").take(10)
 val ids=(0 until times.length()).filter{times.getString(it).startsWith(date)}
 if(ids.isEmpty())return "Today's forecast unavailable."
 val t=ids.map{h.getJSONArray("apparent_temperature").optDouble(it,Double.NaN)}.filter{it.isFinite()}
 if(t.isEmpty())return "Today's temperature unavailable."
 val cold=t.minOrNull()!!+sensitivity*3
 val warm=t.maxOrNull()!!+sensitivity*3
 val rain=ids.maxOf{h.getJSONArray("precipitation_probability").optInt(it)}
 val uv=ids.maxOf{h.getJSONArray("uv_index").optDouble(it,0.0)}
 val wind=ids.maxOf{h.getJSONArray("wind_speed_10m").optDouble(it,0.0)}
 return buildString{
 append(layers(cold))
 if(warm-cold>=8)append("\nRemove layers as it warms up.")
 if(rain>=40)append("\nCarry rain protection.")
 if(wind>=25)append("\nChoose a wind-resistant outer layer.")
 append("\nPeak UV: "+uv.toInt())
 if(uv>=3)append(" — use sun protection.")
 }
 }
}
