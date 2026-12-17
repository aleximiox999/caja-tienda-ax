package com.amphx.pendientes;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import java.util.Calendar;
import org.json.*;
public final class AlarmActivity extends Activity {
 private String key,owner,id;private int kind;private Calendar when;private Button date,time;
 @Override public void onCreate(Bundle b){super.onCreate(b);
 owner=LocalStore.owner(this);id=getIntent().getStringExtra("row");kind=Api.kind(getIntent().getIntExtra("kind",0));key=TaskAlarm.key(owner,kind,id);
 JSONObject row=LocalStore.find(this,kind,id);if(row==null||LocalStore.completed(row)||!Api.hasSession(this)){finish();return;}
 if(TaskAlarm.state(this,key)==2){AlarmSound.stop(this,key);finish();return;}
 JSONObject old=TaskAlarm.read(this,key);when=Calendar.getInstance();when.setTimeInMillis(old.optLong("next",System.currentTimeMillis()+60000));when.set(Calendar.SECOND,0);when.set(Calendar.MILLISECOND,0);
 LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(24,16,24,16);
 TextView title=new TextView(this);title.setText("⏰ "+row.optString("producto"));title.setTextSize(18);box.addView(title);
 date=new Button(this);time=new Button(this);box.addView(date);box.addView(time);labels();
 date.setOnClickListener(v->new DatePickerDialog(this,(p,y,m,d)->{when.set(y,m,d);labels();},when.get(Calendar.YEAR),when.get(Calendar.MONTH),when.get(Calendar.DAY_OF_MONTH)).show());
 time.setOnClickListener(v->new TimePickerDialog(this,(p,h,m)->{when.set(Calendar.HOUR_OF_DAY,h);when.set(Calendar.MINUTE,m);labels();},when.get(Calendar.HOUR_OF_DAY),when.get(Calendar.MINUTE),true).show());
 NumberPicker repeats=picker(box,"VECES QUE SONARÁ",1,3,old.optInt("remaining",1));
 NumberPicker interval=picker(box,"INTERVALO (MINUTOS)",1,1440,old.optInt("interval",5));
 NumberPicker duration=picker(box,"DURACIÓN DEL SONIDO (MINUTOS)",1,10,old.optInt("duration",1));
 Button save=new Button(this);save.setText("GUARDAR ALARMA");box.addView(save);
 save.setOnClickListener(v->{try{
 if(!TaskAlarm.canSchedule(this)){startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));return;}
 if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},19);return;}
 if(when.getTimeInMillis()<=System.currentTimeMillis())throw new IllegalArgumentException("Selecciona una hora futura");
 if(repeats.getValue()>1&&interval.getValue()<duration.getValue())throw new IllegalArgumentException("El intervalo no puede ser menor que la duración");
 JSONObject d=new JSONObject().put("owner",owner).put("kind",kind).put("id",id).put("next",when.getTimeInMillis()).put("remaining",repeats.getValue()).put("interval",interval.getValue()).put("duration",duration.getValue());
 TaskAlarm.schedule(this,key,d);PendingWidget.showLocalAll(this);finish();
 }catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}});
 Button cancel=new Button(this);cancel.setText("DESACTIVAR ALARMA");box.addView(cancel);cancel.setOnClickListener(v->{TaskAlarm.cancel(this,key);PendingWidget.showLocalAll(this);finish();});
 Button close=new Button(this);close.setText("CERRAR");box.addView(close);close.setOnClickListener(v->finish());ScrollView scroll=new ScrollView(this);scroll.addView(box);setContentView(scroll);
 }
 private NumberPicker picker(LinearLayout box,String label,int min,int max,int val){TextView t=new TextView(this);t.setText(label);box.addView(t);NumberPicker p=new NumberPicker(this);p.setMinValue(min);p.setMaxValue(max);p.setValue(Math.max(min,Math.min(max,val)));box.addView(p);return p;}
 private void labels(){date.setText(new java.text.SimpleDateFormat("dd-MM-yyyy",java.util.Locale.ROOT).format(when.getTime()));time.setText(new java.text.SimpleDateFormat("HH:mm",java.util.Locale.ROOT).format(when.getTime()));}
}
