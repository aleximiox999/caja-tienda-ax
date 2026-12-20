package com.amphx.pendientes;

import android.content.*;
import org.json.*;
import java.time.*;
import java.util.*;

final class Folders {
 static int folder(JSONObject row){return RowState.folder(row.optString(RowState.ARCHIVED),row.optString(RowState.DELETED));}
 static boolean expired(JSONObject row){
  try{return folder(row)==2&&!Instant.now().isBefore(RowState.expires(row.getString(RowState.DELETED)));}
  catch(Exception invalid){return false;}
 }
 static void apply(LinkedHashMap<String,JSONObject> map,JSONObject action){
  JSONObject r=map.get(action.optString("id")),patch=action.optJSONObject("patch");
  if(r==null||patch==null)return;
  try{for(String key:new String[]{RowState.ARCHIVED,RowState.DELETED})r.put(key,patch.get(key));}
  catch(JSONException ignored){}
 }
 static void move(Context c,String owner,int k,JSONObject row,int from,int to)throws Exception{
  if(k<0||k>4||from==to||from!=folder(row)||to<0||to>2||expired(row))throw new IllegalArgumentException();
  String id=row.getString("id");String now=Instant.now().toString();
  synchronized(k==4?NoteStore.class:LocalStore.class){
   NoteStore.require(c,owner);
   JSONArray rows=k==4?NoteStore.view(c,from):LocalStore.view(c,k,from);
   JSONObject current=LocalStore.asMap(rows).get(id);
   if(current==null||expired(current))throw new IllegalStateException();
   Object archive=to==1?(current.isNull(RowState.ARCHIVED)?now:current.get(RowState.ARCHIVED)):JSONObject.NULL;
   if(to==2&&from==1)archive=current.get(RowState.ARCHIVED);
   JSONObject patch=new JSONObject().put(RowState.ARCHIVED,archive).put(RowState.DELETED,to==2?now:JSONObject.NULL);
   String key=k==4?"notes_queue":"queue";
   JSONArray q=LocalStore.read(c,owner,key);
   q.put(new JSONObject().put("op","folder").put("kind",k).put("id",id).put("patch",patch));
   LocalStore.write(c,owner,key,q);
  }
  if(k!=4&&to!=0)TaskAlarm.cancel(c,TaskAlarm.key(owner,k,id));
  PendingWidget.showLocalAll(c);PendingWidget.refresh(c);
 }
 static void sync(Context c,String owner,JSONObject a)throws Exception{
  int k=a.getInt("kind");String id=a.getString("id");
  if(k<0||k>4||!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IllegalArgumentException();
  String url=k==4?NoteApi.item(owner,id):"/rest/v1/"+Api.TABLES[k]+"?id=eq."+id;
  String token=Api.token(c);
  JSONArray changed=new JSONArray(Api.request("PATCH",url,token,a.getJSONObject("patch")));
  if(changed.length()==0&&new JSONArray(Api.request("GET",url+"&select=id",token,null)).length()!=0)
   throw new java.io.IOException("No se confirmó el cambio");
 }
 // Called after a complete server refresh. Retain attachments while a note can still be recovered.
 static void cleanExpiredMedia(Context c,String owner,JSONArray previous,JSONArray fresh)throws Exception{
  Map<String,JSONObject> current=LocalStore.asMap(fresh);
  SharedPreferences p=c.getSharedPreferences("tab_options_"+owner,0);
  for(int i=0;i<previous.length();i++){
   JSONObject r=previous.optJSONObject(i);if(r==null)continue;
   String id=r.optString("id");
   if(!expired(r)||current.containsKey(id))continue;
   try{
    JSONArray files=new JSONObject(p.getString("art"+id,"{}")).optJSONArray("items");
    if(files!=null)for(int j=0;j<files.length();j++){
     String name=files.optString(j);if(name.matches("img-[a-fA-F0-9-]{36}[.]jpg"))c.deleteFile(name);
    }
   }catch(JSONException ignored){}
   p.edit().remove("art"+id).remove("pin"+id).apply();
  }
 }
}
