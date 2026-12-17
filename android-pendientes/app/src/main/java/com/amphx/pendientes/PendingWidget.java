package com.amphx.pendientes;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.widget.RemoteViews;
import androidx.work.*;
import org.json.*;
import java.util.concurrent.TimeUnit;

public class PendingWidget extends AppWidgetProvider {
 static final String TAB="com.amphx.pendientes.TAB",REFRESH="com.amphx.pendientes.REFRESH",DONE="com.amphx.pendientes.DONE";
 static int selected(Context c,int id){return Api.kind(c.getSharedPreferences("widgets",0).getInt("tab"+id,0));}
 static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,PendingWidget.class));}
 static PendingIntent action(Context c,int id,String action,int kind,boolean mutable){
  Intent i=new Intent(c,PendingWidget.class).setAction(action).setData(Uri.parse("amphx://widget/"+id+"/"+action+"/"+kind)).putExtra("widget",id).putExtra("kind",kind);
  return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|(mutable?PendingIntent.FLAG_MUTABLE:PendingIntent.FLAG_IMMUTABLE));
 }
 static PendingIntent activity(Context c,int id,int k,boolean add){
  Intent i=new Intent(c,add?EntryActivity.class:MainActivity.class).setData(Uri.parse("amphx://entry/"+id+"/"+k+"/"+add)).putExtra("kind",k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static PendingIntent tab(Context c,int id,int k){
  Intent i=new Intent(c,TabActivity.class).setData(Uri.parse("amphx://tab/"+id+"/"+k)).putExtra("widget",id).putExtra("kind",k).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static void render(Context c,int id,int k,JSONArray rows,String message){
  if(selected(c,id)!=k)return;
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);int[] tabs={R.id.reponer,R.id.compras,R.id.hacer};
  for(int n=0;n<3;n++){v.setOnClickPendingIntent(tabs[n],tab(c,id,n));v.setInt(tabs[n],"setBackgroundColor",Color.parseColor(n==k?"#D5E8D6":"#00000000"));}
  v.setOnClickPendingIntent(R.id.title,activity(c,id,k,false));v.setOnClickPendingIntent(R.id.add,activity(c,id,k,true));v.setOnClickPendingIntent(R.id.refresh,action(c,id,REFRESH,k,false));
  v.setTextViewText(R.id.status,message);
  RemoteViews.RemoteCollectionItems.Builder list=new RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(false).setViewTypeCount(1);
  for(int n=0;n<rows.length();n++){JSONObject r=rows.optJSONObject(n);if(r==null)continue;RemoteViews row=new RemoteViews(c.getPackageName(),R.layout.item);
   row.setTextViewText(R.id.itemtext,r.optString("producto")+(k==0?"  × "+r.optString("cantidad"):"")+"\n"+r.optString("fecha"));
   Intent fill=new Intent().putExtra("row",r.optString("id"));
   row.setOnClickFillInIntent(R.id.check,fill);list.addItem(n,row);
  }
  v.setRemoteAdapter(R.id.items,list.build());v.setPendingIntentTemplate(R.id.items,action(c,id,DONE,k,true));
  AppWidgetManager.getInstance(c).updateAppWidget(id,v);
 }
 static void blankAll(Context c,String status){for(int id:ids(c))render(c,id,selected(c,id),new JSONArray(),status);}
 static void showLocalAll(Context c){for(int id:ids(c))showLocal(c,id);}
 static void showLocal(Context c,int id){int k=selected(c,id);int n=LocalStore.waiting(c,LocalStore.owner(c));render(c,id,k,LocalStore.view(c,k),!Api.hasSession(c)?"Inicia sesión":n>0?"Guardado local · "+n+" por sincronizar":"Última lista guardada · ↻ actualizar");}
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
  super.onReceive(c,i);int id=i.getIntExtra("widget",-1),k=Api.kind(i.getIntExtra("kind",0));
  if(TAB.equals(i.getAction())){c.getSharedPreferences("widgets",0).edit().putInt("tab"+id,k).apply();showLocal(c,id);refresh(c);}
  else if(REFRESH.equals(i.getAction())){showLocal(c,id);refresh(c);}
  else if(DONE.equals(i.getAction())){String row=i.getStringExtra("row");if(row!=null){try{LocalStore.done(c,k,row);showLocalAll(c);refresh(c);}catch(Exception e){render(c,id,k,LocalStore.view(c,k),"No se pudo guardar el cambio");}}}
 }
}
