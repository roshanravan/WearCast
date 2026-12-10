package com.wearcast.app
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.*
import java.util.Calendar
import java.util.concurrent.TimeUnit
import java.time.Instant
import org.json.JSONObject
class DailyWorker(val ctx:Context,params:WorkerParameters):Worker(ctx,params){
 override fun doWork():Result{
 val store=PlaceStore(ctx)
 val p=store.prefs
 if(!p.getBoolean("notify",false))return Result.success()
 val live=p.getString("mode","city")=="live"
 val place=if(live)store.live() else store.default()
 val msg=place?.let {
     val key=if(live)"live:"+it.id else it.id
     val cached=store.cache(key)
     val now=Instant.now()
     val fallback=runCatching { JSONObject(cached.json).hourlyForecast(cached.updated) }.getOrNull()
     val forecast=if(fallback!=null && !fallback.isStale(now))fallback else
         runCatching { WeatherService.forecast(it.lat,it.lon,1).hourlyForecast(System.currentTimeMillis()) }.getOrNull() ?: fallback
     val hours=forecast?.let { f -> f.byLocalDay()[now.atZone(f.zone).toLocalDate()] }.orEmpty()
     if(hours.isEmpty()) null else buildString {
         append(it.name)
         if(forecast?.isStale(now)==true)append(" (stale forecast)")
         append("\n")
         append(RecommendationEngine(MasterCatalog.get(ctx)).recommend(ActivityRequest(sensitivity=p.getInt("sensitivity",0)),hours).summary())
     }
 } ?: "Open WearCast to refresh today's clothing advice."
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
 val min=p.getInt("notifyMinute",420).coerceIn(0,1439)
 val now=Calendar.getInstance()
 val next=Calendar.getInstance().apply{set(Calendar.HOUR_OF_DAY,min/60);set(Calendar.MINUTE,min%60);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0);if(!after(now))add(Calendar.DAY_OF_YEAR,1)}
 val req=PeriodicWorkRequestBuilder<DailyWorker>(24,TimeUnit.HOURS).setInitialDelay(next.timeInMillis-now.timeInMillis,TimeUnit.MILLISECONDS).build()
 wm.enqueueUniquePeriodicWork("wearcast_daily",ExistingPeriodicWorkPolicy.UPDATE,req)
 }
 }
}
