package com.amphx.pendientes;
import android.content.Context;
import androidx.work.*;
import org.json.JSONArray;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class SyncWorker extends Worker {
 public SyncWorker(Context c,WorkerParameters p){super(c,p);}
 @Override public Result doWork(){
  Context c=getApplicationContext();String notice="";
  try{String row=getInputData().getString("row");if(row!=null){Api.complete(c,getInputData().getInt("kind",0),row);notice="Guardado · ";}}
  catch(Api.Denied e){PendingWidget.blankAll(c,e.getMessage());return Result.success();}
  catch(Exception e){notice="No se confirmó el cambio · ";}
  JSONArray[] cache=new JSONArray[3];
  for(int id:PendingWidget.ids(c)){
   int k=PendingWidget.selected(c,id);
   try{if(cache[k]==null)cache[k]=Api.pending(c,k);JSONArray rows=cache[k];
    String time=ZonedDateTime.now(ZoneId.of("America/La_Paz")).format(DateTimeFormatter.ofPattern("HH:mm"));
    PendingWidget.render(c,id,k,rows,notice+(rows.length()==150?"150 mostrados":rows.length()+" pendientes")+" · "+time);
   }catch(Api.Denied e){PendingWidget.blankAll(c,e.getMessage());return Result.success();}
   catch(Exception e){PendingWidget.render(c,id,k,new JSONArray(),notice+"Sin conexión o acceso. Pulsa ↻.");}
  }
  return Result.success();
 }
}
