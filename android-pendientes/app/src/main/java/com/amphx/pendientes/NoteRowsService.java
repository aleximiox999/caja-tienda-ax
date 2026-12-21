package com.amphx.pendientes;

import android.content.*;
import android.graphics.Color;
import android.widget.*;
import org.json.*;

public final class NoteRowsService extends RemoteViewsService {
 @Override public RemoteViewsFactory onGetViewFactory(Intent i){return new Rows(getApplicationContext(),i.getBooleanExtra("grid",false));}
 static final class Rows implements RemoteViewsFactory {
  final Context c;final boolean grid;String owner="";JSONArray rows=new JSONArray();
  Rows(Context c,boolean grid){this.c=c;this.grid=grid;}
  public void onCreate(){onDataSetChanged();}
  public void onDataSetChanged(){owner=NoteStore.owner(c);rows=NoteStore.view(c);}
  public void onDestroy(){rows=new JSONArray();}
  public int getCount(){return Api.hasSession(c)&&owner.equals(NoteStore.owner(c))?rows.length():0;}
  public RemoteViews getViewAt(int pos){
   if(pos<0||pos>=getCount())return null;JSONObject r=rows.optJSONObject(pos);if(r==null)return null;
   String id=r.optString("id");int color=NoteStore.color(r),fg=Color.luminance(color)<0.179?Color.WHITE:0xFF202820;
   RemoteViews v=new RemoteViews(c.getPackageName(),grid?R.layout.note_postit:R.layout.note_row);
   v.setInt(R.id.note_card,"setBackgroundColor",color);
   v.setTextViewText(R.id.note_title,(NoteStore.pinned(c,r)?"📌 ":grid?"📍 ":"")+NoteStore.title(r));v.setTextViewText(R.id.note_body,NoteStore.body(r));v.setTextViewText(R.id.note_date,NoteStore.date(r));
   v.setTextColor(R.id.note_title,fg);v.setTextColor(R.id.note_body,fg);v.setTextColor(R.id.note_date,fg);
   v.setTextColor(R.id.palette,fg);
   v.setTextViewText(R.id.palette,"◉");
   v.setViewVisibility(R.id.palette,android.view.View.VISIBLE);
   v.setContentDescription(R.id.palette,"Cambiar color de "+NoteStore.title(r));
   v.setOnClickFillInIntent(R.id.palette,new Intent().putExtra("command","color").putExtra("row",id).putExtra("owner",owner));
   Intent fill=new Intent().putExtra("row",id).putExtra("owner",owner);v.setOnClickFillInIntent(R.id.note_card,fill);return v;
  }
  public RemoteViews getLoadingView(){return null;}public int getViewTypeCount(){return 1;}public long getItemId(int pos){return pos;}public boolean hasStableIds(){return false;}
 }
}

