package com.amphx.pendientes;
import android.app.PendingIntent;
import android.app.ActivityOptions;
import android.os.Build;
import java.util.HashMap;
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
 static final int NOTES=4, SUMAS=5;
 static int tabKind(int k){return k==SUMAS?SUMAS:k==NOTES?NOTES:Api.kind(k);}
 static int selected(Context c,int id){return tabKind(c.getSharedPreferences("widgets",0).getInt("tab"+id,0));}
 static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,PendingWidget.class));}
 static PendingIntent action(Context c,int id,String action,int kind,boolean mutable){
  Intent i=new Intent(c,PendingWidget.class).setAction(action).setData(Uri.parse("amphx://widget/"+id+"/"+action+"/"+kind)).putExtra("widget",id).putExtra("kind",kind);
  i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
  return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|(mutable?PendingIntent.FLAG_MUTABLE:PendingIntent.FLAG_IMMUTABLE));
 }
 static PendingIntent activity(Context c,int id,int k,boolean add){
  Intent i=new Intent(c,add?(k==NOTES?NoteEditorActivity.class:EntryActivity.class):NotesActivity.class).setData(Uri.parse("amphx://entry/"+id+"/"+k+"/"+add)).putExtra("kind",k).putExtra("panel",!add).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static PendingIntent tab(Context c,int id,int k){
  Intent i=new Intent(c,TabActivity.class).setData(Uri.parse("amphx://navigate/"+id+"/"+k)).putExtra("widget",id).putExtra("kind",k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  ActivityOptions options=ActivityOptions.makeBasic();
  if(Build.VERSION.SDK_INT>=34)options.setPendingIntentCreatorBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
  return PendingIntent.getActivity(c,id*8+k,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE,options.toBundle());
 }
 static final Object PUBLISH=new Object();
 static final HashMap<Integer,Long> generations=new HashMap<>();
 static long sequence;
 // Navigation never starts a sync worker or waits for a network response. Build from local data.
 static void render(Context c,int id,int k,JSONArray rows,String message){
  final long generation;
  synchronized(PUBLISH){if(selected(c,id)!=k)return;generation=++sequence;generations.put(id,generation);}
  if(k==SUMAS){renderSums(c,id,generation);return;}
  boolean grid=TabPrefs.grid(c,k);
  String owner=LocalStore.owner(c);
  if(rows==null)rows=k==NOTES?NoteStore.view(c):LocalStore.view(c,k);
  RemoteViews.RemoteCollectionItems collection=WidgetCollection.build(c,k,grid,owner,rows);
  boolean streamed=collection==null;
  // Give each tab/mode its own identity, so Android must install the current collection
  // and cannot retain the previous tab's child views or click bindings.
  int[] legacyLists={R.layout.widget_reponer,R.layout.widget_compras,R.layout.widget_hacer,R.layout.widget_tienda,R.layout.widget_notas};
  int[] legacyGrids={R.layout.widget_reponer_grid,R.layout.widget_compras_grid,R.layout.widget_hacer_grid,R.layout.widget_tienda_grid,R.layout.widget_notas_grid};
  int root=(grid?legacyGrids:legacyLists)[k];
  RemoteViews v=new RemoteViews(c.getPackageName(),root);int[] tabs={R.id.reponer,R.id.tienda,R.id.compras,R.id.hacer,R.id.notas};
  int[] order=TabPrefs.order(c);
  for(int pos=0;pos<5;pos++){
   int n=order[pos],slot=tabs[pos];Integer custom=TabPrefs.color(c,n);
   int bg=custom!=null?custom:(n==k?0xffd5e8d6:0xfffaf9f4);
   v.setTextViewText(slot,(n==k?"• ":"")+TabPrefs.NAMES[n]);
   v.setContentDescription(slot,TabPrefs.NAMES[n]+". Dos toques para dictar");
   v.setTextColor(slot,TabPrefs.foreground(bg));v.setInt(slot,"setBackgroundColor",bg);
   // One explicit, immutable user-triggered navigation route for every tab.
   v.setOnClickPendingIntent(slot,tab(c,id,n));
  }
  bindSumsTab(c,id,v,false);
  for(int control:new int[]{R.id.sort,R.id.view_mode,R.id.refresh})v.setViewVisibility(control,View.VISIBLE);
  v.setOnClickPendingIntent(R.id.sort,PendingIntent.getActivity(c,k,new Intent(c,SortActivity.class).putExtra("kind",k),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  v.setTextViewText(R.id.undo,"↶");v.setContentDescription(R.id.undo,"Deshacer último completado");
  v.setContentDescription(R.id.add,k==NOTES?"Nueva nota":"Añadir pendiente");
  v.setOnClickPendingIntent(R.id.title,activity(c,id,k,false));v.setOnClickPendingIntent(R.id.add,activity(c,id,k,true));v.setOnClickPendingIntent(R.id.refresh,action(c,id,REFRESH,k,false));
  v.setTextViewText(R.id.status,message);
  int list=grid?R.id.note_grid:R.id.items;
  v.setTextViewText(R.id.view_mode,grid?"☰":"▦");
  v.setContentDescription(R.id.view_mode,(grid?"Ver lista de ":"Ver tarjetas de ")+TabPrefs.NAMES[k]);
  v.setOnClickPendingIntent(R.id.view_mode,action(c,id,NOTE_MODE,k,false));
  v.setViewVisibility(R.id.undo,k==NOTES?View.GONE:View.VISIBLE);
  if(k!=NOTES)v.setOnClickPendingIntent(R.id.undo,action(c,id,UNDO,k,false));
  v.setViewVisibility(R.id.items,grid?View.GONE:View.VISIBLE);
  v.setViewVisibility(R.id.note_grid,grid?View.VISIBLE:View.GONE);
  String path=id+"/"+k+"/"+grid;
  // Very large collections retain the streamed adapter, without dropping any rows.
  if(streamed){
   Intent service=new Intent(c,k==NOTES?NoteRowsService.class:RowsService.class)
       .putExtra("kind",k).putExtra("grid",grid).setData(Uri.parse("amphx://rows/"+path));
   v.setRemoteAdapter(list,service);
  }else v.setRemoteAdapter(list,collection);
  Intent rowIntent=new Intent(c,k==NOTES?NotesActivity.class:RowActivity.class)
      .setData(Uri.parse("amphx://row/"+path)).putExtra("widget",id).putExtra("kind",k).putExtra("panel",true)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  if(k!=NOTES)rowIntent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
  ActivityOptions rowOptions=ActivityOptions.makeBasic();
  if(Build.VERSION.SDK_INT>=34)rowOptions.setPendingIntentCreatorBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
  v.setPendingIntentTemplate(list,PendingIntent.getActivity(c,0,rowIntent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE,rowOptions.toBundle()));
  // Discard work started before a newer navigation, view toggle or local edit.
  synchronized(PUBLISH){
   if(selected(c,id)!=k||!Long.valueOf(generation).equals(generations.get(id))||!owner.equals(LocalStore.owner(c)))return;
   android.util.Log.d("AMPHX_WIDGET","publish widget="+id+" tab="+k+" grid="+grid+" rows="+rows.length()+" streamed="+streamed);
   AppWidgetManager.getInstance(c).updateAppWidget(id,v);
   if(streamed)AppWidgetManager.getInstance(c).notifyAppWidgetViewDataChanged(id,list);
  }
 }
 static void bindSumsTab(Context c,int id,RemoteViews v,boolean selected){
  v.setTextViewText(R.id.sumas,selected?"• SUMAS":"SUMAS");
  v.setInt(R.id.sumas,"setBackgroundColor",selected?0xffd5e8d6:0xfffaf9f4);
  v.setTextColor(R.id.sumas,0xff203529);
  v.setOnClickPendingIntent(R.id.sumas,tab(c,id,SUMAS));
 }
 static PendingIntent openSums(Context c,int id,boolean add,boolean mutable){
  Intent i=new Intent(c,SumsActivity.class).setData(Uri.parse("amphx://sumas/"+id+"/"+add+"/"+mutable))
    .putExtra("newSheet",add).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  ActivityOptions opts=ActivityOptions.makeBasic();
  if(Build.VERSION.SDK_INT>=34)opts.setPendingIntentCreatorBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|(mutable?PendingIntent.FLAG_MUTABLE:PendingIntent.FLAG_IMMUTABLE),opts.toBundle());
 }
 static void renderSums(Context c,int id,long generation){
  String owner=LocalStore.owner(c);JSONArray rows=SumStore.read(c,owner);
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_sumas);
  int[] tabs={R.id.reponer,R.id.tienda,R.id.compras,R.id.hacer,R.id.notas};int[] order=TabPrefs.order(c);
  for(int pos=0;pos<5;pos++){int n=order[pos],slot=tabs[pos];Integer custom=TabPrefs.color(c,n);int bg=custom!=null?custom:0xfffaf9f4;
   v.setTextViewText(slot,TabPrefs.NAMES[n]);v.setTextColor(slot,TabPrefs.foreground(bg));v.setInt(slot,"setBackgroundColor",bg);v.setOnClickPendingIntent(slot,tab(c,id,n));}
  bindSumsTab(c,id,v,true);
  v.setTextViewText(R.id.title,"SUMAS AMPHX");v.setTextViewText(R.id.status,SumStore.status(c));
  v.setViewVisibility(R.id.items,View.GONE);v.setViewVisibility(R.id.note_grid,View.VISIBLE);
  for(int hidden:new int[]{R.id.sort,R.id.undo,R.id.view_mode,R.id.refresh})v.setViewVisibility(hidden,View.GONE);
  v.setContentDescription(R.id.add,"Nueva ficha de sumas");
  v.setOnClickPendingIntent(R.id.title,openSums(c,id,false,false));v.setOnClickPendingIntent(R.id.add,openSums(c,id,true,false));
  boolean streamed=rows.length()>100;
  if(streamed){Intent svc=new Intent(c,SumRowsService.class).setData(Uri.parse("amphx://sumas-rows/"+id));v.setRemoteAdapter(R.id.note_grid,svc);}
  else v.setRemoteAdapter(R.id.note_grid,SumRowsService.inline(c,rows));
  v.setPendingIntentTemplate(R.id.note_grid,openSums(c,id,false,true));
  synchronized(PUBLISH){
   if(selected(c,id)!=SUMAS||!Long.valueOf(generation).equals(generations.get(id))||!owner.equals(LocalStore.owner(c)))return;
   AppWidgetManager.getInstance(c).updateAppWidget(id,v);
   if(streamed)AppWidgetManager.getInstance(c).notifyAppWidgetViewDataChanged(id,R.id.note_grid);
  }
 }
 static void blankAll(Context c,String status){for(int id:ids(c))render(c,id,selected(c,id),new JSONArray(),status);}
 static void showLocalAll(Context c){for(int id:ids(c))showLocal(c,id);}
 static void showLocal(Context c,int id){int k=selected(c,id);if(k==SUMAS){render(c,id,k,null,SumStore.status(c));return;}int n=LocalStore.waiting(c,LocalStore.owner(c));if(k==NOTES){render(c,id,k,NoteStore.view(c),NoteStore.localStatus(c));return;}render(c,id,k,LocalStore.view(c,k),!Api.hasSession(c)?"Inicia sesión":n>0?"Guardado local · "+n+" por sincronizar":"Última lista guardada · ↻ actualizar");}
 static void selectTab(Context c,int id,int k,long now){
  boolean exists=false;for(int widget:ids(c))if(widget==id){exists=true;break;}
  if(!exists)return;
  k=tabKind(k);
  synchronized(PUBLISH){
   generations.put(id,++sequence);
   c.getSharedPreferences("widgets",0).edit().putInt("tab"+id,k)
      .putInt("tapKind"+id,k).putLong("tapTime"+id,now).apply();
  }
  android.util.Log.d("AMPHX_WIDGET","select widget="+id+" tab="+k);
  // Switching lists is local; periodic sync, refresh and edits retain their existing schedules.
  showLocal(c,id);
 }
 static void queue(Context c,String row,int k){
  enqueue(c,row,k,ExistingWorkPolicy.APPEND_OR_REPLACE);
 }
 static void enqueue(Context c,String row,int k,ExistingWorkPolicy policy){
  Data.Builder b=new Data.Builder().putInt("kind",k);if(row!=null)b.putString("row",row);
  WorkManager.getInstance(c).enqueueUniqueWork("amphx_widget_actions",policy,new OneTimeWorkRequest.Builder(SyncWorker.class).setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).setInputData(b.build()).build());
 }
 static void refresh(Context c){queue(c,null,0);}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)showLocal(c,id);refresh(c);}
 @Override public void onEnabled(Context c){WorkManager.getInstance(c).enqueueUniquePeriodicWork("amphx_widget_periodic",ExistingPeriodicWorkPolicy.KEEP,new PeriodicWorkRequest.Builder(SyncWorker.class,15,TimeUnit.MINUTES).setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build());}
 @Override public void onDisabled(Context c){WorkManager.getInstance(c).cancelUniqueWork("amphx_widget_periodic");}
 @Override public void onDeleted(Context c,int[] ids){synchronized(PUBLISH){for(int id:ids){generations.remove(id);c.getSharedPreferences("widgets",0).edit().remove("tab"+id).remove("tapTime"+id).remove("tapKind"+id).apply();}}}
 @Override public void onReceive(Context c,Intent i){
  super.onReceive(c,i);int id=i.getIntExtra("widget",-1),k=tabKind(i.getIntExtra("kind",0));
  if(TAB.equals(i.getAction())){
   if(id>0)selectTab(c,id,k,android.os.SystemClock.elapsedRealtime());
  }
  else if(REFRESH.equals(i.getAction())){showLocal(c,id);refresh(c);}
  else if(NOTE_MODE.equals(i.getAction())&&selected(c,id)==k&&k!=SUMAS&&Api.hasSession(c)){TabPrefs.toggleGrid(c,k);}
  else if(UNDO.equals(i.getAction())&&k!=NOTES&&k!=SUMAS&&selected(c,id)==k){try{LocalStore.undo(c,k);showLocalAll(c);refresh(c);}catch(Exception e){render(c,id,k,LocalStore.view(c,k),"No se pudo recuperar la tarea");}}
 }
}

