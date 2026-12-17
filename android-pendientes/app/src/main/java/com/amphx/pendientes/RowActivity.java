package com.amphx.pendientes;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
public final class RowActivity extends Activity {
 private static final long DOUBLE_TAP_MS=1200L;
 @Override public void onCreate(Bundle b){super.onCreate(b);try{
  Intent i=getIntent();String op=i.getStringExtra("command"),id=i.getStringExtra("row");int k=Api.kind(i.getIntExtra("kind",0)),widget=i.getIntExtra("widget",-1);
  boolean exists=false;for(int w:PendingWidget.ids(this))if(w==widget){exists=true;break;}
  if(!exists||PendingWidget.selected(this,widget)!=k||!Api.hasSession(this)||!LocalStore.owner(this).equals(i.getStringExtra("owner"))||LocalStore.find(this,k,id)==null)return;
  if("edit".equals(op)){
   org.json.JSONObject row=LocalStore.find(this,k,id);if(row==null||LocalStore.completed(row))return;
   String key="tap_"+widget;String target=k+"_"+id;android.content.SharedPreferences taps=getSharedPreferences("row_taps",0);
   long now=android.os.SystemClock.elapsedRealtime(),last=taps.getLong(key,-10000);
   if(now>=last&&now-last<=DOUBLE_TAP_MS&&target.equals(taps.getString(key+"_target",""))){taps.edit().remove(key).remove(key+"_target").commit();startActivity(new Intent(this,EntryActivity.class).putExtra("kind",k).putExtra("row",id));}
   else taps.edit().putLong(key,now).putString(key+"_target",target).commit();
  }
  else if("alarm".equals(op)){String key=TaskAlarm.key(LocalStore.owner(this),k,id);if(TaskAlarm.state(this,key)==2)AlarmSound.stop(this,key);else startActivity(new Intent(this,AlarmActivity.class).putExtra("kind",k).putExtra("row",id));}
  else if("color".equals(op)){startActivity(new Intent(this,ColorActivity.class).putExtra("kind",k).putExtra("row",id).putExtra("owner",LocalStore.owner(this)));}
  else if("done".equals(op)||"restore".equals(op)){LocalStore.setDone(this,k,id,"done".equals(op));if("done".equals(op))TaskAlarm.cancel(this,TaskAlarm.key(LocalStore.owner(this),k,id));PendingWidget.showLocalAll(this);PendingWidget.refresh(this);}
 }catch(Exception e){Toast.makeText(this,"No se pudo guardar el cambio",Toast.LENGTH_SHORT).show();}finally{finish();overridePendingTransition(0,0);}}
}
