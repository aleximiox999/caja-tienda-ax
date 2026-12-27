package com.amphx.pendientes;
import android.content.*;
import android.graphics.Color;
import android.widget.*;
import org.json.*;

public final class SumRowsService extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent i){return new Factory(getApplicationContext());}
 static RemoteViews card(Context c,JSONObject row){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.sum_card);
  String title=SumStore.upper(row.optString("title","").trim());if(title.isEmpty())title="SIN TÍTULO";
  int bg=NoteStore.DEFAULT_COLOR;try{bg=Color.parseColor(row.optString("color","#ffe9a8"));}catch(Exception ignored){}
  v.setTextViewText(R.id.sum_name,title);v.setInt(R.id.sum_card,"setBackgroundColor",bg);v.setTextColor(R.id.sum_name,TabPrefs.foreground(bg));
  v.setOnClickFillInIntent(R.id.sum_card,new Intent().putExtra("sheet",row.optString("id")));
  return v;
 }
 static RemoteViews.RemoteCollectionItems inline(Context c,JSONArray rows){
  RemoteViews.RemoteCollectionItems.Builder b=new RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1).setHasStableIds(false);
  for(int j=0;j<rows.length();j++){JSONObject row=rows.optJSONObject(j);if(row!=null)b.addItem(j,card(c,row));}return b.build();
 }
 static final class Factory implements RemoteViewsFactory {
  final Context c;JSONArray rows=new JSONArray();
  Factory(Context c){this.c=c;}
  public void onCreate(){}
  public void onDataSetChanged(){rows=SumStore.read(c,LocalStore.owner(c));}
  public void onDestroy(){rows=new JSONArray();}
  public int getCount(){return rows.length();}
  public RemoteViews getViewAt(int n){JSONObject r=rows.optJSONObject(n);return r==null?null:card(c,r);}
  public RemoteViews getLoadingView(){return null;}
  public int getViewTypeCount(){return 1;}
  public long getItemId(int n){return n;}
  public boolean hasStableIds(){return false;}
 }
}
