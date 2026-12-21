package com.amphx.pendientes;
import android.app.PendingIntent;
import android.app.ActivityOptions;
import android.os.Build;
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
  Intent i=new Intent(c,add?(k==NOTES?NoteEditorActivity.class:EntryActivity.class):NotesActivity.class).setData(Uri.parse("amphx://entry/"+id+"/"+k+"/"+add)).putExtra("kind",k).putExtra("panel",!add).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static PendingIntent tab(Context c,int id,int k){
  Intent i=new Intent(c,TabActivity.class).setData(Uri.parse("amphx://navigate/"+id+"/"+k)).putExtra("widget",id).putExtra("kind",k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  ActivityOptions options=ActivityOptions.makeBasic();
  if(Build.VERSION.SDK_INT>=34)options.setPendingIntentCreatorBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
  return PendingIntent.getActivity(c,id*8+k,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE,options.toBundle());
 }
 static int layoutFor(int k,boolean grid){
  int[] lists={R.layout.widget_reponer,R.layout.widget_compras,R.layout.widget_hacer,R.layout.widget_tienda,R.layout.widget_notas};
  int[] grids={R.layout.widget_reponer_grid,R.layout.widget_compras_grid,R.layout.widget_hacer_grid,R.layout.widget_tienda_grid,R.layout.widget_notas_grid};
  return (grid?grids:lists)[tabKind(k)];
 }
 static synchronized void render(Context c,int id,int k,JSONArray rows,String message){
  if(selected(c,id)!=k)return;
  boolean grid=TabPrefs.grid(c,k);
  // A distinct layout resource per tab and mode forces the host to inflate a fresh
  // collection rather than keeping a stale RemoteViews adapter or click mapping.
  RemoteViews v=new RemoteViews(c.getPackageName(),layoutFor(k,grid));int[] tabs={R.id.reponer,R.id.tienda,R.id.compras,R.id.hacer,R.id.notas};
  int[] order=TabPrefs.order(c);
  for(int pos=0;pos<5;pos++){
   int n=order[pos],slot=tabs[pos];Integer custom=TabPrefs.color(c,n);
   int bg=custom!=null?custom:(n==k?0xffd5e8d6:0xfffaf9f4);
   v.setTextViewText(slot,(n==k?"• ":"")+TabPrefs.NAMES[n]);
   v.setContentDescription(slot,TabPrefs.NAMES[n]+". Dos toques para dictar");
   v.setTextColor(slot,TabPrefs.foreground(bg));v.setInt(slot,"setBackgroundColor",bg);
   // All tabs use the same explicit, immutable, user-triggered navigation path.
   v.setOnClickPendingIntent(slot,tab(c,id,n));
  }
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
  // Android compares adapter intents without extras. Include the tab and view in the URI.
  String path=id+"/"+k+"/"+grid;
  Intent service=new Intent(c,k==NOTES?NoteRowsService.class:RowsService.class)
      .putExtra("kind",k).putExtra("grid",grid).setData(Uri.parse("amphx://rows/"+path));
  v.setRemoteAdapter(list,service);
  Intent rowIntent=new Intent(c,k==NOTES?NotesActivity.class:RowActivity.class)
      .setData(Uri.parse("amphx://row/"+path)).putExtra("widget",id).putExtra("kind",k).putExtra("panel",true)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  if(k!=NOTES)rowIntent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
  v.setPendingIntentTemplate(list,PendingIntent.getActivity(c,0,rowIntent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE));
  // A sync may have started before the last tap.
  if(selected(c,id)!=k)return;
  AppWidgetManager.getInstance(c).updateAppWidget(id,v);
  AppWidgetManager.getInstance(c).notifyAppWidgetViewDataChanged(id,list);
 }
 static void blankAll(Context c,String status){for(int id:ids(c))render(c,id,selected(c,id),new JSONArray(),status);}
 static void showLocalAll(Context c){for(int id:ids(c))showLocal(c,id);}
 static void showLocal(Context c,int id){int k=selected(c,id);int n=LocalStore.waiting(c,LocalStore.owner(c));if(k==NOTES){render(c,id,k,NoteStore.view(c),NoteStore.localStatus(c));return;}render(c,id,k,LocalStore.view(c,k),!Api.hasSession(c)?"Inicia sesión":n>0?"Guardado local · "+n+" por sincronizar":"Última lista guardada · ↻ actualizar");}
 static synchronized void selectTab(Context c,int id,int k,long now){
  boolean exists=false;for(int widget:ids(c))if(widget==id){exists=true;break;}
  if(!exists)return;
  k=tabKind(k);
  boolean changed=selected(c,id)!=k;
  c.getSharedPreferences("widgets",0).edit().putInt("tab"+id,k)
     .putInt("tapKind"+id,k).putLong("tapTime"+id,now).apply();
  // RemoteViewsService loads the actual data. Do not sort or parse it on a tap.
  render(c,id,k,null,Api.hasSession(c)?TabPrefs.NAMES[k]+" · Vista local":"Inicia sesión");
  if(changed)enqueue(c,null,k,ExistingWorkPolicy.KEEP);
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
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)c.getSharedPreferences("widgets",0).edit().remove("tab"+id).remove("tapTime"+id).remove("tapKind"+id).apply();}
 @Override public void onReceive(Context c,Intent i){
  super.onReceive(c,i);int id=i.getIntExtra("widget",-1),k=tabKind(i.getIntExtra("kind",0));
  if(TAB.equals(i.getAction())){
   if(id>0)selectTab(c,id,k,android.os.SystemClock.elapsedRealtime());
  }
  else if(REFRESH.equals(i.getAction())){showLocal(c,id);refresh(c);}
  else if(NOTE_MODE.equals(i.getAction())&&selected(c,id)==k&&Api.hasSession(c)){TabPrefs.toggleGrid(c,k);}
  else if(UNDO.equals(i.getAction())&&k!=NOTES&&selected(c,id)==k){try{LocalStore.undo(c,k);showLocalAll(c);refresh(c);}catch(Exception e){render(c,id,k,LocalStore.view(c,k),"No se pudo recuperar la tarea");}}
 }
}
