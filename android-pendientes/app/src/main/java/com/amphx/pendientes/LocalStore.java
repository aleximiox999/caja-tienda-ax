package com.amphx.pendientes;
import android.content.*;
import org.json.*;
import java.time.*;
import java.util.*;

final class LocalStore {
 static String owner(Context c){return c.getSharedPreferences("auth",0).getString("owner","");}
 static android.content.SharedPreferences prefs(Context c,String owner){return c.getSharedPreferences("pending_"+owner,0);}
 static JSONArray read(Context c,String o,String key){try{return new JSONArray(prefs(c,o).getString(key,"[]"));}catch(JSONException e){return new JSONArray();}}
 static void write(Context c,String o,String key,JSONArray data)throws Exception{if(!prefs(c,o).edit().putString(key,data.toString()).commit())throw new java.io.IOException("No se pudo guardar en el teléfono");}
 static synchronized void add(Context c,int k,String value,int qty)throws Exception{
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))throw new Api.Denied();
  k=Api.kind(k);String clean=value.trim().replaceAll("\\s+"," ").toUpperCase(Locale.ROOT);
  if(clean.isEmpty()||clean.length()>(k==0?240:500)||k==0&&(qty<1||qty>100000))throw new IllegalArgumentException("Revisa el texto y la cantidad");
  JSONObject row=new JSONObject().put("id",UUID.randomUUID().toString()).put("producto",clean).put("fecha",LocalDate.now(ZoneId.of("America/La_Paz")).toString());
  if(k==0)row.put("cantidad",qty);
  JSONArray q=read(c,o,"queue");q.put(new JSONObject().put("op","add").put("kind",k).put("row",row));write(c,o,"queue",q);
 }
 static synchronized void done(Context c,int k,String id)throws Exception{
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))throw new Api.Denied();
  if(id==null||!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IllegalArgumentException();
  JSONArray q=read(c,o,"queue");for(int n=0;n<q.length();n++){JSONObject a=q.optJSONObject(n);if(a!=null&&"done".equals(a.optString("op"))&&id.equals(a.optString("id"))&&k==a.optInt("kind"))return;}
  q.put(new JSONObject().put("op","done").put("kind",k).put("id",id));write(c,o,"queue",q);
 }
 static synchronized JSONObject first(Context c,String o){return read(c,o,"queue").optJSONObject(0);}
 static synchronized int waiting(Context c,String o){return o.isEmpty()?0:read(c,o,"queue").length();}
 static synchronized void ack(Context c,String o,JSONObject action)throws Exception{
  JSONArray q=read(c,o,"queue");if(q.length()==0||!q.getJSONObject(0).toString().equals(action.toString()))throw new java.io.IOException("La cola cambió");
  int k=action.getInt("kind");JSONArray cached=read(c,o,"cache"+k);LinkedHashMap<String,JSONObject> map=new LinkedHashMap<>();
  if("add".equals(action.getString("op"))){JSONObject row=action.getJSONObject("row");map.put(row.getString("id"),row);}
  for(int i=0;i<cached.length();i++){JSONObject row=cached.optJSONObject(i);if(row!=null)map.putIfAbsent(row.optString("id"),row);}
  if("done".equals(action.getString("op")))map.remove(action.getString("id"));
  JSONArray next=new JSONArray();for(JSONObject r:map.values())next.put(r);
  write(c,o,"cache"+k,next);q.remove(0);write(c,o,"queue",q);
 }
 static synchronized void cache(Context c,String o,int k,JSONArray rows)throws Exception{write(c,o,"cache"+k,rows);}
 static synchronized JSONArray view(Context c,int k){
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))return new JSONArray();
  LinkedHashMap<String,JSONObject> map=new LinkedHashMap<>();JSONArray rows=read(c,o,"cache"+k),q=read(c,o,"queue");
  for(int i=0;i<q.length();i++){JSONObject a=q.optJSONObject(i);if(a!=null&&a.optInt("kind")==k&&"add".equals(a.optString("op"))){JSONObject r=a.optJSONObject("row");if(r!=null)map.put(r.optString("id"),r);}}
  for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r!=null)map.putIfAbsent(r.optString("id"),r);}
  for(int i=0;i<q.length();i++){JSONObject a=q.optJSONObject(i);if(a!=null&&a.optInt("kind")==k&&"done".equals(a.optString("op")))map.remove(a.optString("id"));}
  JSONArray result=new JSONArray();for(JSONObject r:map.values())result.put(r);return result;
 }
}
