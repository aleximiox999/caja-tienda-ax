package com.amphx.pendientes;
import android.content.*;
public final class AlarmReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
  String key=i.getStringExtra("key");if(key==null)return;
  try{if("stop".equals(i.getAction()))AlarmSound.stop(c,key);else TaskAlarm.fire(c,key);}
  catch(Exception e){TaskAlarm.cancel(c,key);}
  PendingWidget.showLocalAll(c);
 }
}
