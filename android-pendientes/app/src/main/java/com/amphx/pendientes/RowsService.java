package com.amphx.pendientes;
import android.content.*;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import org.json.*;

public class RowsService extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent i){return new Rows(getApplicationContext(),Api.kind(i.getIntExtra("kind",0)));}
 static final class Rows implements RemoteViewsFactory {
  final Context c;final int k;JSONArray rows=new JSONArray();String owner="";
  Rows(Context c,int k){this.c=c;this.k=k;}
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
   RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.item);boolean done=LocalStore.completed(r);String id=r.optString("id"),date=LocalStore.date(r);
   v.setTextViewText(R.id.itemtext,r.optString("producto")+(k==0?"  × "+r.optString("cantidad"):""));
   v.setTextViewText(R.id.itemdate,date);
   v.setInt(R.id.itemtext,"setPaintFlags",Paint.ANTI_ALIAS_FLAG|(done?Paint.STRIKE_THRU_TEXT_FLAG:0));
   v.setTextViewText(R.id.check,done?"●":"○");
   Integer picked=LocalStore.color(c,k,id);int bg=picked!=null?picked:done?0xFFDCEEDB:0x00000000;
   int fg=bg!=0&&Color.luminance(bg)<0.179?Color.WHITE:Color.BLACK;
   v.setInt(R.id.note,"setBackgroundColor",bg);v.setTextColor(R.id.itemtext,fg);v.setTextColor(R.id.itemdate,fg);v.setTextColor(R.id.check,fg);v.setTextColor(R.id.palette,fg);
   JSONObject prev=pos>0?rows.optJSONObject(pos-1):null;boolean heading=done&&(prev==null||!LocalStore.completed(prev)||!LocalStore.date(prev).split(" · ")[0].equals(date.split(" · ")[0]));
   v.setViewVisibility(R.id.section,heading?View.VISIBLE:View.GONE);if(heading)v.setTextViewText(R.id.section,"REALIZADAS · "+date.split(" · ")[0]);
   v.setOnClickFillInIntent(R.id.row,new Intent().putExtra("command","none"));
   v.setOnClickFillInIntent(R.id.itemtext,new Intent().putExtra("command","edit").putExtra("row",id).putExtra("owner",owner));
   v.setOnClickFillInIntent(R.id.description,new Intent().putExtra("command","edit").putExtra("row",id).putExtra("owner",owner));
   v.setOnClickFillInIntent(R.id.check,new Intent().putExtra("command",done?"restore":"done").putExtra("row",id).putExtra("owner",owner));
   v.setOnClickFillInIntent(R.id.palette,new Intent().putExtra("command","color").putExtra("row",id).putExtra("owner",owner));
   int alarm=TaskAlarm.state(c,TaskAlarm.key(owner,k,id));
   v.setViewVisibility(R.id.alarm,done?View.GONE:View.VISIBLE);
   v.setTextViewText(R.id.alarm,alarm==2?"◴":"◷");
   v.setTextColor(R.id.alarm,alarm==2?(AlarmSound.bright()?0xFFD50000:0xFF810000):alarm==1?0xFF008A24:0xFF808080);
   v.setOnClickFillInIntent(R.id.alarm,new Intent().putExtra("command","alarm").putExtra("row",id).putExtra("owner",owner));
   return v;
  }
 }
}
