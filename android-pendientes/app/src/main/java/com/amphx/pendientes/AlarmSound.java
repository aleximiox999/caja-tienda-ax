package com.amphx.pendientes;
import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import org.json.*;
import java.util.*;
public final class AlarmSound extends Service {
 private static final String CHANNEL="task_alarms_v1";
 private static final Set<String> ringing=Collections.synchronizedSet(new HashSet<>());
 private final Map<String,MediaPlayer> players=new HashMap<>();
 private final Map<String,Runnable> timers=new HashMap<>();
 private final Handler handler=new Handler(Looper.getMainLooper());
 private static volatile boolean bright=true;
 static boolean bright(){return bright;}
 private final Runnable blink=new Runnable(){public void run(){
  if(players.isEmpty())return;
  if(getSystemService(PowerManager.class).isInteractive()){
   bright=!bright;android.appwidget.AppWidgetManager m=android.appwidget.AppWidgetManager.getInstance(AlarmSound.this);
   for(int id:PendingWidget.ids(AlarmSound.this))m.notifyAppWidgetViewDataChanged(id,R.id.items);
  }
  handler.postDelayed(this,1000);
 }};

 static boolean isRinging(String key){return ringing.contains(key);}
 static void start(Context c,String key,JSONObject d){
  c.startForegroundService(new Intent(c,AlarmSound.class).putExtra("key",key).putExtra("data",d.toString()));
 }
 static void stop(Context c,String key){if(isRinging(key))try{c.startService(new Intent(c,AlarmSound.class).setAction("stop").putExtra("key",key));}catch(Exception ignored){}}
 private Notification notice(String key,String title){
  Intent i=new Intent(this,AlarmReceiver.class).setAction("stop").setData(Uri.parse("amphx-stop://task/"+Uri.encode(key))).putExtra("key",key);
  PendingIntent p=PendingIntent.getBroadcast(this,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(this,CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("AMPHX · RECORDATORIO").setContentText(title).setStyle(new Notification.BigTextStyle().bigText(title)).setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(true).addAction(new Notification.Action.Builder(null,"APAGAR",p).build()).build();
 }
 @Override public void onCreate(){super.onCreate();NotificationChannel ch=new NotificationChannel(CHANNEL,"Alarmas de pendientes",NotificationManager.IMPORTANCE_HIGH);ch.setSound(null,null);getSystemService(NotificationManager.class).createNotificationChannel(ch);}
 @Override public int onStartCommand(Intent i,int flags,int startId){
  if(i==null){stopSelf();return START_NOT_STICKY;}
  String key=i.getStringExtra("key");if(key==null){stopSelf();return START_NOT_STICKY;}
  if("stop".equals(i.getAction())){end(key);return START_NOT_STICKY;}
  try{
   JSONObject d=new JSONObject(i.getStringExtra("data"));JSONObject row=LocalStore.find(this,d.getInt("kind"),d.getString("id"));String title=row==null?"TAREA PENDIENTE":row.optString("producto");
   startForeground(451,notice(key,title));
   if(players.containsKey(key))release(key);
   MediaPlayer mp=new MediaPlayer();players.put(key,mp);
   mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   Uri uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);if(uri==null)uri=RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
   mp.setDataSource(this,uri);mp.setLooping(true);mp.prepare();mp.start();ringing.add(key);if(players.size()==1){bright=true;handler.removeCallbacks(blink);handler.postDelayed(blink,1000);}
   Runnable stop=()->end(key);timers.put(key,stop);handler.postDelayed(stop,Math.max(1,Math.min(10,d.optInt("duration",1)))*60000L);
   PendingWidget.showLocalAll(this);
  }catch(Exception e){end(key);}
  return START_NOT_STICKY;
 }
 private void release(String key){Runnable r=timers.remove(key);if(r!=null)handler.removeCallbacks(r);MediaPlayer mp=players.remove(key);if(mp!=null)try{mp.release();}catch(Exception ignored){}ringing.remove(key);}
 private void end(String key){release(key);PendingWidget.showLocalAll(this);if(players.isEmpty()){handler.removeCallbacks(blink);bright=true;stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}}
 @Override public void onDestroy(){handler.removeCallbacks(blink);bright=true;for(String key:new ArrayList<>(players.keySet()))release(key);super.onDestroy();}
 @Override public IBinder onBind(Intent i){return null;}
}
