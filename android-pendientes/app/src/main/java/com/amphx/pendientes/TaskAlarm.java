package com.amphx.pendientes;
import android.app.*;
import android.content.*;
import android.net.Uri;
import org.json.*;
final class TaskAlarm {
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("task_alarms",0);}
 static String key(String owner,int kind,String id){return owner+"/"+kind+"/"+id;}
 static JSONObject read(Context c,String key){try{return new JSONObject(prefs(c).getString(key,"{}"));}catch(Exception e){return new JSONObject();}}
 static PendingIntent intent(Context c,String key){Intent i=new Intent(c,AlarmReceiver.class).setData(Uri.parse("amphx-alarm://task/"+Uri.encode(key))).putExtra("key",key);return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static boolean canSchedule(Context c){return c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 static void schedule(Context c,String key,JSONObject data)throws Exception{
  if(!canSchedule(c))throw new IllegalStateException("Autoriza alarmas exactas en Ajustes");
  if(!prefs(c).edit().putString(key,data.toString()).commit())throw new IllegalStateException("No se pudo guardar");
  try{c.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,data.getLong("next"),intent(c,key));}
  catch(Exception e){prefs(c).edit().remove(key).commit();throw e;}
 }
 static void cancel(Context c,String key){c.getSystemService(AlarmManager.class).cancel(intent(c,key));prefs(c).edit().remove(key).commit();AlarmSound.stop(c,key);}
 static int state(Context c,String key){return AlarmSound.isRinging(key)?2:read(c,key).optInt("remaining",0)>0?1:0;}
 static boolean valid(Context c,JSONObject d){if(!Api.hasSession(c)||!LocalStore.owner(c).equals(d.optString("owner")))return false;JSONObject row=LocalStore.find(c,d.optInt("kind"),d.optString("id"));return row!=null&&!LocalStore.completed(row);}
 static void fire(Context c,String key)throws Exception{
  JSONObject d=read(c,key);int remaining=d.optInt("remaining",0);if(remaining<1||!valid(c,d)){cancel(c,key);return;}
  long due=d.getLong("next");if(System.currentTimeMillis()+1000<due)return;
  d.put("remaining",remaining-1);
  if(remaining>1){d.put("next",Math.max(due+d.getLong("interval")*60000L,System.currentTimeMillis()+1000));schedule(c,key,d);}else prefs(c).edit().remove(key).commit();
  AlarmSound.start(c,key,d);
 }
}
