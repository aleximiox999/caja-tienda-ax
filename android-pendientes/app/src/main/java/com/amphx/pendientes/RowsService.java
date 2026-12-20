package com.amphx.pendientes;
import android.content.*;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import org.json.*;

public class RowsService extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent i){return new Rows(getApplicationContext(),Api.kind(i.getIntExtra("kind",0)),i.getBooleanExtra("grid",false));}
 static final class Rows implements RemoteViewsFactory {
  static final int[] PAPER={0xFFFFE9A8,0xFFCDEBC9,0xFFCBE7FA,0xFFFFD4C2,0xFFE1D6F8};
  final Context c;final int k;final boolean grid;JSONArray rows=new JSONArray();String owner="";
  Rows(Context c,int k,boolean grid){this.c=c;this.k=k;this.grid=grid;}
  public void onCreate(){onDataSetChanged();}
  public void onDataSetChanged(){owner=LocalStore.owner(c);rows=LocalStore.view(c,k);}
  public void onDestroy(){rows=new JSONArray();}
  public int getCount(){return owner.equals(LocalStore.owner(c))&&Api.hasSession(c)?rows.length():0;}
  public RemoteViews getLoadingView(){return null;}
  public int getViewTypeCount(){return 1;}
  public long getItemId(int pos){return pos;}
  public boolean hasStableIds(){return false;}
  public RemoteViews getViewAt(int pos){
   if(pos<0||pos>=getCount())return null;JSONObject r=rows.optJSONObject(pos);if(r==null)return null;
   RemoteViews v=new RemoteViews(c.getPackageName(),grid?R.layout.task_postit:R.layout.item);boolean done=LocalStore.completed(r);String id=r.optString("id"),date=LocalStore.date(r);
   String name=r.optString("producto"),qty=k==0?"× "+r.optString("cantidad"):"";
   String label=grid?(done?"✓ ":"📍 ")+(k==0?qty+"  ":"")+name:name+(k==0?"  "+qty:"");
   v.setTextViewText(R.id.itemtext,label);
   v.setContentDescription(R.id.check,(done?"Recuperar ":"Completar ")+name);
   v.setTextViewText(R.id.itemdate,date);
   v.setInt(R.id.itemtext,"setPaintFlags",Paint.ANTI_ALIAS_FLAG|(done?Paint.STRIKE_THRU_TEXT_FLAG:0));
   v.setTextViewText(R.id.check,done?"●":"○");
   Integer picked=LocalStore.color(c,k,id);int bg=picked!=null?picked:done?0xFFDCEEDB:grid?PAPER[Math.floorMod(id.hashCode(),PAPER.length)]:0x00000000;
   int fg=bg!=0&&Color.luminance(bg)<0.179?Color.WHITE:Color.BLACK;
   v.setInt(R.id.note,"setBackgroundColor",bg);v.setTextColor(R.id.itemtext,fg);v.setTextColor(R.id.itemdate,fg);v.setTextColor(R.id.check,fg);v.setTextColor(R.id.palette,fg);
   if(!grid){
    JSONObject prev=pos>0?rows.optJSONObject(pos-1):null;
    boolean heading=done&&(prev==null||!LocalStore.completed(prev)||!LocalStore.date(prev).split(" · ")[0].equals(date.split(" · ")[0]));
    v.setViewVisibility(R.id.section,heading?View.VISIBLE:View.GONE);
    if(heading)v.setTextViewText(R.id.section,"REALIZADAS · "+date.split(" · ")[0]);
   }
   Intent edit=new Intent().putExtra("command","edit").putExtra("row",id).putExtra("owner",owner);
   v.setOnClickFillInIntent(R.id.row,edit);
   v.setOnClickFillInIntent(R.id.description,new Intent(edit));
   v.setOnClickFillInIntent(R.id.check,new Intent().putExtra("command",done?"restore":"done").putExtra("row",id).putExtra("owner",owner));
   v.setOnClickFillInIntent(R.id.palette,new Intent().putExtra("command","color").putExtra("row",id).putExtra("owner",owner));
   int alarm=TaskAlarm.state(c,TaskAlarm.key(owner,k,id));
   v.setViewVisibility(R.id.palette,View.GONE);
   v.setViewVisibility(R.id.alarm,done||alarm==0?View.GONE:View.VISIBLE);
   v.setImageViewResource(R.id.alarm,alarm==2?(AlarmSound.bright()?R.drawable.ic_alarm_ringing:R.drawable.ic_alarm_dim):alarm==1?R.drawable.ic_alarm_set:R.drawable.ic_alarm_off);
   v.setContentDescription(R.id.alarm,alarm==2?"Apagar alarma":alarm==1?"Alarma programada":"Programar alarma");
   v.setOnClickFillInIntent(R.id.alarm,new Intent().putExtra("command","alarm").putExtra("row",id).putExtra("owner",owner));
   return v;
  }
 }
}
