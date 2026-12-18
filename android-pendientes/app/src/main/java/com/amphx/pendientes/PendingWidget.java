package com.amphx.pendientes;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.widget.RemoteViews;
import android.view.View;
import androidx.work.*;
import org.json.*;
import java.util.concurrent.TimeUnit;

public class PendingWidget extends AppWidgetProvider {
 static final String TAB="com.amphx.pendientes.TAB",REFRESH="com.amphx.pendientes.REFRESH",DONE="com.amphx.pendientes.DONE",UNDO="com.amphx.pendientes.UNDO",NOTE_MODE="com.amphx.pendientes.NOTE_MODE";
 static final int NOTES=4;
 static int tabKind(int k){return k==NOTES?NOTES:Api.kind(k);}
 static int selected(Context c,int id){return tabKind(c.getSharedPreferences("widgets",0).getInt("tab"+id,0));}
 static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,PendingWidget.class));}
 static PendingIntent action(Context c,int id,String action,int kind,boolean mutable){
  Intent i=new Intent(c,PendingWidget.class).setAction(action).setData(Uri.parse("amphx://widget/"+id+"/"+action+"/"+kind)).putExtra("widget",id).putExtra("kind",kind);
  return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|(mutable?PendingIntent.FLAG_MUTABLE:PendingIntent.FLAG_IMMUTABLE));
 }
 static PendingIntent activity(Context c,int id,int k,boolean add){
  Intent i=new Intent(c,k==NOTES?(add?NoteEditorActivity.class:NotesActivity.class):(add?EntryActivity.class:MainActivity.class)).setData(Uri.parse("amphx://entry/"+id+"/"+k+"/"+add)).putExtra("kind",k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static PendingIntent tab(Context c,int id,int k){
  Intent i=new Intent(c,TabActivity.class).setData(Uri.parse("amphx://tab/"+id+"/"+k)).putExtra("widget",id).putExtra("kind",k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static void render(Context c,int id,int k,JSONArray rows,String message){
  if(selected(c,id)!=k)return;
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);int[] tabs={R.id.reponer,R.id.tienda,R.id.compras,R.id.hacer,R.id.notas};
  int[] order=TabPrefs.order(c);
  for(int pos=0;pos<5;pos++){
   int n=order[pos],slot=tabs[pos];Integer custom=TabPrefs.color(c,n);
   int bg=custom!=null?custom:(n==k?0xffd5e8d6:0xfffaf9f4);
   v.setTextViewText(slot,(n==k?"• ":"")+TabPrefs.NAMES[n]);
   v.setContentDescription(slot,TabPrefs.NAMES[n]+". Dos toques para dictar");
   v.setTextColor(slot,TabPrefs.foreground(bg));v.setInt(slot,"setBackgroundColor",bg);
   v.setOnClickPendingIntent(slot,tab(c,id,n));
  }
  v.setOnClickPendingIntent(R.id.sort,PendingIntent.getActivity(c,k,new Intent(c,SortActivity.class).putExtra("kind",k),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  v.setTextViewText(R.id.undo,"↶");v.setContentDescription(R.id.undo,"Deshacer último completado");
  v.setContentDescription(R.id.add,k==NOTES?"Nueva nota":"Añadir pendiente");
  v.setOnClickPendingIntent(R.id.title,activity(c,id,k,false));v.setOnClickPendingIntent(R.id.add,activity(c,id,k,true));v.setOnClickPendingIntent(R.id.refresh,action(c,id,REFRESH,k,false));
  v.setTextViewText(R.id.status,message);
  if(k==NOTES){
   boolean grid=NoteStore.grid(c);
   v.setTextViewText(R.id.undo,grid?"☰":"▦");v.setContentDescription(R.id.undo,grid?"Ver notas en lista":"Ver notas como pósits");
   v.setOnClickPendingIntent(R.id.undo,action(c,id,NOTE_MODE,k,false));
   v.setViewVisibility(R.id.items,grid?View.GONE:View.VISIBLE);v.setViewVisibility(R.id.note_grid,grid?View.VISIBLE:View.GONE);
   int list=grid?R.id.note_grid:R.id.items;
   Intent notes=new Intent(c,NoteRowsService.class).putExtra("grid",grid).setData(Uri.parse("amphx://notes/"+id+"/"+grid));
   v.setRemoteAdapter(list,notes);
   Intent note=new Intent(c,NoteEditorActivity.class).setData(Uri.parse("amphx://note/"+id+"/"+grid)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   v.setPendingIntentTemplate(list,PendingIntent.getActivity(c,0,note,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE));
   AppWidgetManager.getInstance(c).updateAppWidget(id,v);AppWidgetManager.getInstance(c).notifyAppWidgetViewDataChanged(id,list);return;
  }
  v.setViewVisibility(R.id.items,View.VISIBLE);v.setViewVisibility(R.id.note_grid,View.GONE);
  v.setOnClickPendingIntent(R.id.undo,action(c,id,UNDO,k,false));
  Intent service=new Intent(c,RowsService.class).putExtra("kind",k).setData(Uri.parse("amphx://rows/"+id+"/"+k));
  v.setRemoteAdapter(R.id.items,service);
  Intent rowIntent=new Intent(c,RowActivity.class).setData(Uri.parse("amphx://row/"+id+"/"+k)).putExtra("widget",id).putExtra("kind",k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  v.setPendingIntentTemplate(R.id.items,PendingIntent.getActivity(c,0,rowIntent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE));
  AppWidgetManager.getInstance(c).updateAppWidget(id,v);
  AppWidgetManager.getInstance(c).notifyAppWidgetViewDataChanged(id,R.id.items);
 }
 static void blankAll(Context c,String status){for(int id:ids(c))render(c,id,selected(c,id),new JSONArray(),status);}
 static void showLocalAll(Context c){for(int id:ids(c))showLocal(c,id);}
 static void showLocal(Context c,int id){int k=selected(c,id);int n=LocalStore.waiting(c,LocalStore.owner(c));if(k==NOTES){render(c,id,k,NoteStore.view(c),NoteStore.localStatus(c));return;}render(c,id,k,LocalStore.view(c,k),!Api.hasSession(c)?"Inicia sesión":n>0?"Guardado local · "+n+" por sincronizar":"Última lista guardada · ↻ actualizar");}
 static void queue(Context c,String row,int k){
  Data.Builder b=new Data.Builder().putInt("kind",k);if(row!=null)b.putString("row",row);
  WorkManager.getInstance(c).enqueueUniqueWork("amphx_widget_actions",ExistingWorkPolicy.APPEND_OR_REPLACE,new OneTimeWorkRequest.Builder(SyncWorker.class).setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).setInputData(b.build()).build());
 }
 static void refresh(Context c){queue(c,null,0);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)showLocal(c,id);refresh(c);}
 @Override public void onEnabled(Context c){WorkManager.getInstance(c).enqueueUniquePeriodicWork("amphx_widget_periodic",ExistingPeriodicWorkPolicy.KEEP,new PeriodicWorkRequest.Builder(SyncWorker.class,15,TimeUnit.MINUTES).setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build());}
 @Override public void onDisabled(Context c){WorkManager.getInstance(c).cancelUniqueWork("amphx_widget_periodic");}
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)c.getSharedPreferences("widgets",0).edit().remove("tab"+id).remove("tapTime"+id).remove("tapKind"+id).apply();}
 @Override public void onReceive(Context c,Intent i){
  super.onReceive(c,i);int id=i.getIntExtra("widget",-1),k=tabKind(i.getIntExtra("kind",0));
  if(TAB.equals(i.getAction())){c.getSharedPreferences("widgets",0).edit().putInt("tab"+id,k).apply();showLocal(c,id);refresh(c);}
  else if(REFRESH.equals(i.getAction())){showLocal(c,id);refresh(c);}
  else if(NOTE_MODE.equals(i.getAction())&&selected(c,id)==NOTES&&Api.hasSession(c)){NoteStore.setGrid(c,!NoteStore.grid(c));showLocalAll(c);}
  else if(UNDO.equals(i.getAction())&&k!=NOTES&&selected(c,id)==k){try{LocalStore.undo(c,k);showLocalAll(c);refresh(c);}catch(Exception e){render(c,id,k,LocalStore.view(c,k),"No se pudo recuperar la tarea");}}
 }
}

