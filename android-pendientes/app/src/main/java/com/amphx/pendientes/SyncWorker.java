package com.amphx.pendientes;
import android.content.Context;
import androidx.work.*;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
public class SyncWorker extends Worker {
 private static final Object LOCK=new Object();
 public SyncWorker(Context c,WorkerParameters p){super(c,p);}
 @Override public Result doWork(){synchronized(LOCK){
  Context c=getApplicationContext();String owner=LocalStore.owner(c);
  if(owner.isEmpty()||!Api.hasSession(c)){PendingWidget.blankAll(c,"Inicia sesión");return Result.success();}
  try{
   JSONObject action;
   while((action=LocalStore.first(c,owner))!=null){
    synchronized(Api.class){if(!owner.equals(LocalStore.owner(c)))return Result.success();int k=action.getInt("kind");
     if("folder".equals(action.getString("op")))Folders.sync(c,owner,action);else if("add".equals(action.getString("op")))Api.insertQueued(c,k,action.getJSONObject("row"));else if("edit".equals(action.getString("op")))Api.editQueued(c,k,action);else Api.setCompleted(c,k,action.getString("id"),"done".equals(action.getString("op")),action.optString("time",""));
     LocalStore.ack(c,owner,action);
    }
   }
   for(int k=0;k<Api.TABLES.length;k++){synchronized(Api.class){if(!owner.equals(LocalStore.owner(c)))return Result.success();LocalStore.cache(c,owner,k,Api.pending(c,k));}}
   boolean notesSynced=false;
   try{NoteApi.sync(c,owner);notesSynced=true;}catch(Api.Denied denied){throw denied;}catch(Exception noteError){/* keep notes cached; never interfere with task sync */}
   if(!owner.equals(LocalStore.owner(c)))return Result.success();
   int remaining=LocalStore.waiting(c,owner);
   for(int id:PendingWidget.ids(c)){int k=PendingWidget.selected(c,id);if(k==PendingWidget.SUMAS){PendingWidget.showLocal(c,id);continue;}if(k==PendingWidget.NOTES){PendingWidget.render(c,id,k,NoteStore.view(c),notesSynced?NoteStore.localStatus(c):"Notas locales · sin sincronizar");continue;}JSONArray rows=LocalStore.view(c,k);String time=ZonedDateTime.now(ZoneId.of("America/La_Paz")).format(DateTimeFormatter.ofPattern("HH:mm"));PendingWidget.render(c,id,k,rows,remaining>0?"Guardado local · "+remaining+" por sincronizar":LocalStore.pendingCount(rows)+" pendientes · "+time);}
   c.sendBroadcast(new android.content.Intent("com.amphx.pendientes.NOTES_CHANGED").setPackage(c.getPackageName()));
   return remaining>0||NoteStore.waiting(c,owner)>0?Result.retry():Result.success();
  }catch(Api.Denied e){synchronized(Api.class){if(owner.equals(LocalStore.owner(c)))Api.clear(c);}PendingWidget.blankAll(c,e.getMessage());return Result.success();}
  catch(Exception e){if(owner.equals(LocalStore.owner(c))){PendingWidget.showLocalAll(c);for(int id:PendingWidget.ids(c)){int k=PendingWidget.selected(c,id);if(k==PendingWidget.SUMAS)continue;PendingWidget.render(c,id,k,k==PendingWidget.NOTES?NoteStore.view(c):LocalStore.view(c,k),"Sin sincronizar · datos locales · ↻");}}return Result.retry();}
 }}
}

