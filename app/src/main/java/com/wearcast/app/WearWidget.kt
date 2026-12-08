package com.wearcast.app
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONObject
class WearWidget:AppWidgetProvider(){
 override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){updateAll(context)}
 companion object {
 fun updateAll(context:Context){
 val p=context.getSharedPreferences("MainActivity",Context.MODE_PRIVATE)
 val text=runCatching{
 val root=JSONObject(p.getString("data","")!!)
 val c=root.getJSONObject("current")
 fun temp(t:Double)=if(p.getBoolean("fahrenheit",true))"%.0f°F".format(t*1.8+32) else "%.0f°C".format(t)
 p.getString("city","WearCast")+"\n"+temp(c.getDouble("temperature_2m"))+" · Feels "+temp(c.getDouble("apparent_temperature"))+"\n"+DailyAdvice.layers(c.getDouble("apparent_temperature")+p.getInt("sensitivity",0)*3)+"\nCached forecast · tap to refresh"
 }.getOrDefault("WearCast — open app to load forecast")
 val m=AppWidgetManager.getInstance(context)
 val v=RemoteViews(context.packageName,R.layout.wear_widget)
 v.setTextViewText(R.id.widget_text,text)
 v.setInt(R.id.widget_text,"setBackgroundColor",p.getInt("widgetBg",0xFF173B57.toInt()))
 v.setTextColor(R.id.widget_text,p.getInt("widgetFg",0xFFFFFFFF.toInt()))
 v.setTextViewTextSize(R.id.widget_text,android.util.TypedValue.COMPLEX_UNIT_SP,p.getFloat("widgetSize",14f))
 v.setOnClickPendingIntent(R.id.widget_text,PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
 m.updateAppWidget(android.content.ComponentName(context,WearWidget::class.java),v)
 }
 }
}
