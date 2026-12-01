package com.wearcast.app
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.*
import java.util.Calendar
import java.util.concurrent.TimeUnit
import org.json.JSONObject
class DailyWorker(val ctx:Context,params:WorkerParameters):Worker(ctx,params){
 override fun doWork():Result{
 val p=ctx.getSharedPreferences("MainActivity",Context.MODE_PRIVATE)
 if(!p.getBoolean("notify",false))return Result.success()
 val msg=runCatching{
 val live=p.getString("mode","city")=="live"
 val lat=p.getString(if(live)"liveLat" else "lat",null)?:error("No location")
 val lon=p.getString(if(live)"liveLon" else "lon",null)?:error("No location")
 val c=java.net.URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&timezone=auto&forecast_days=1&current=temperature_2m,apparent_temperature&hourly=apparent_temperature,precipitation_probability,uv_index,wind_speed_10m").openConnection()
 c.connectTimeout=15000;c.readTimeout=15000
 DailyAdvice.summary(JSONObject(c.getInputStream().bufferedReader().use{it.readText()}),p.getInt("sensitivity",0))
 }.getOrDefault("Open WearCast to refresh today's clothing advice.")
 val nm=ctx.getSystemService(NotificationManager::class.java)
 nm.createNotificationChannel(NotificationChannel("daily","Daily clothing advice",NotificationManager.IMPORTANCE_DEFAULT))
 val pi=PendingIntent.getActivity(ctx,1,Intent(ctx,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
 if(android.os.Build.VERSION.SDK_INT<33 || ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED){
 nm.notify(1,android.app.Notification.Builder(ctx,"daily").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("WearCast • Today's clothing advice").setContentText(msg).setStyle(android.app.Notification.BigTextStyle().bigText(msg)).setContentIntent(pi).setAutoCancel(true).build())
 }
 return Result.success()
 }
 companion object{
 fun schedule(ctx:Context){
 val p=ctx.getSharedPreferences("MainActivity",Context.MODE_PRIVATE)
 val wm=WorkManager.getInstance(ctx)
 if(!p.getBoolean("notify",false)){wm.cancelUniqueWork("wearcast_daily");return}
 val min=p.getInt("notifyMinute",420)
 val now=Calendar.getInstance()
 val next=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,min/60);set(Calendar.MINUTE,min%60);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0);if(!after(now))add(Calendar.DAY_OF_YEAR,1)}
 val req=PeriodicWorkRequestBuilder<DailyWorker>(24,TimeUnit.HOURS).setInitialDelay(next.timeInMillis-now.timeInMillis,TimeUnit.MILLISECONDS).build()
 wm.enqueueUniquePeriodicWork("wearcast_daily",ExistingPeriodicWorkPolicy.UPDATE,req)
 }
 }
}
