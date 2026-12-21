package com.amphx.pendientes;
import android.content.*;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class LocalStore {
 static String owner(Context c){return c.getSharedPreferences("auth",0).getString("owner","");}
 static SharedPreferences prefs(Context c,String o){return c.getSharedPreferences("pending_"+o,0);}
 static JSONArray read(Context c,String o,String key){try{return new JSONArray(prefs(c,o).getString(key,"[]"));}catch(JSONException e){return new JSONArray();}}
 static void write(Context c,String o,String key,JSONArray data)throws Exception{if(!prefs(c,o).edit().putString(key,data.toString()).commit())throw new java.io.IOException("No se pudo guardar en el teléfono");}
 static boolean completed(JSONObject r){return !r.isNull("completado_en")&&!r.optString("completado_en","").isEmpty();}
 static String date(JSONObject r){String raw=r.optString(completed(r)?"completado_en":"creado_en","");try{return OffsetDateTime.parse(raw).atZoneSameInstant(ZoneId.of("America/La_Paz")).format(DateTimeFormatter.ofPattern("dd-MM-yyyy · HH:mm"));}catch(Exception e){try{return LocalDate.parse(r.optString("fecha")).format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));}catch(Exception ignored){return r.optString("fecha");}}}
 static Instant instant(JSONObject r){String raw=r.optString(completed(r)?"completado_en":"creado_en","");try{return OffsetDateTime.parse(raw).toInstant();}catch(Exception e){try{return LocalDate.parse(r.optString("fecha")).atStartOfDay(ZoneId.of("America/La_Paz")).toInstant();}catch(Exception ignored){return Instant.EPOCH;}}}
 static synchronized void add(Context c,int k,String value,int qty)throws Exception{
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))throw new Api.Denied();
  k=Api.kind(k);String clean=value.trim().replaceAll("\\s+"," ").toUpperCase(Locale.ROOT);
  if(clean.isEmpty()||clean.length()>(k==0?240:500)||k==0&&(qty<1||qty>100000))throw new IllegalArgumentException("Revisa el texto y la cantidad");
  JSONObject row=new JSONObject().put("id",UUID.randomUUID().toString()).put("producto",clean).put("fecha",LocalDate.now(ZoneId.of("America/La_Paz")).toString()).put("creado_en",Instant.now().toString());
  if(k==0)row.put("cantidad",qty);
  JSONArray q=read(c,o,"queue");q.put(new JSONObject().put("op","add").put("kind",k).put("row",row));write(c,o,"queue",q);
 }
 static synchronized void edit(Context c,int k,String id,String value,int qty)throws Exception{
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))throw new Api.Denied();
  k=Api.kind(k);JSONObject old=find(c,k,id);if(old==null||completed(old))throw new IllegalStateException("La tarea ya no está pendiente");
  String clean=value.trim().replaceAll("\\s+"," ").toUpperCase(Locale.ROOT);
  if(clean.isEmpty()||clean.length()>(k==0?240:500)||k==0&&(qty<1||qty>100000))throw new IllegalArgumentException("Revisa el texto y la cantidad");
  JSONObject a=new JSONObject().put("op","edit").put("kind",k).put("id",id).put("producto",clean);
  if(k==0)a.put("cantidad",qty);
  JSONArray q=read(c,o,"queue");q.put(a);write(c,o,"queue",q);
 }
 static synchronized JSONObject find(Context c,int k,String id){if(id==null)return null;JSONArray a=view(c,k);for(int n=0;n<a.length();n++){JSONObject r=a.optJSONObject(n);if(r!=null&&id.equals(r.optString("id")))return r;}return null;}
 static synchronized void done(Context c,int k,String id)throws Exception{setDone(c,k,id,true);}
 static synchronized void setDone(Context c,int k,String id,boolean done)throws Exception{
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))throw new Api.Denied();
  if(id==null||!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IllegalArgumentException();
  JSONObject row=find(c,k,id);if(row==null||completed(row)==done)return;
  JSONArray q=read(c,o,"queue");q.put(new JSONObject().put("op",done?"done":"restore").put("kind",k).put("id",id).put("time",Instant.now().toString()));
  SharedPreferences.Editor e=prefs(c,o).edit().putString("queue",q.toString());
  if(done)e.putString("undo"+k,id);else if(id.equals(prefs(c,o).getString("undo"+k,"")))e.remove("undo"+k);
  if(!e.commit())throw new java.io.IOException("No se pudo guardar");
 }
 static synchronized void undo(Context c,int k)throws Exception{String id=prefs(c,owner(c)).getString("undo"+k,"");if(!id.isEmpty())setDone(c,k,id,false);}
 static synchronized JSONObject first(Context c,String o){return read(c,o,"queue").optJSONObject(0);}
 static synchronized int waiting(Context c,String o){return o.isEmpty()?0:read(c,o,"queue").length();}
 static void apply(LinkedHashMap<String,JSONObject> map,JSONObject action)throws Exception{
  String op=action.optString("op");
  if("folder".equals(op)){Folders.apply(map,action);return;}
  if("add".equals(op)){JSONObject r=action.getJSONObject("row");map.put(r.getString("id"),r);return;}
  JSONObject r=map.get(action.optString("id"));
  if(r!=null&&"edit".equals(op)){JSONObject copy=new JSONObject(r.toString());copy.put("producto",action.getString("producto"));if(action.has("cantidad"))copy.put("cantidad",action.getInt("cantidad"));map.put(copy.getString("id"),copy);return;}
  if(r!=null&&("done".equals(op)||"restore".equals(op))){JSONObject copy=new JSONObject(r.toString());copy.put("completado_en","done".equals(op)?(Object)action.optString("time",Instant.now().toString()):JSONObject.NULL);map.put(copy.getString("id"),copy);}
 }
 static LinkedHashMap<String,JSONObject> asMap(JSONArray a){LinkedHashMap<String,JSONObject> m=new LinkedHashMap<>();for(int n=0;n<a.length();n++){JSONObject r=a.optJSONObject(n);if(r!=null)m.put(r.optString("id"),r);}return m;}
 static synchronized void ack(Context c,String o,JSONObject action)throws Exception{
  JSONArray q=read(c,o,"queue");if(q.length()==0||!q.getJSONObject(0).toString().equals(action.toString()))throw new java.io.IOException("La cola cambió");
  int k=action.getInt("kind");LinkedHashMap<String,JSONObject> map=asMap(read(c,o,"cache"+k));apply(map,action);
  JSONArray next=new JSONArray();for(JSONObject r:map.values())next.put(r);q.remove(0);
  if(!prefs(c,o).edit().putString("cache"+k,next.toString()).putString("queue",q.toString()).commit())throw new java.io.IOException("No se pudo guardar");
 }
 static synchronized void cache(Context c,String o,int k,JSONArray rows)throws Exception{write(c,o,"cache"+k,rows);}
 static synchronized JSONArray view(Context c,int k){return view(c,k,0);}
 static synchronized JSONArray view(Context c,int k,int folder){
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))return new JSONArray();
  LinkedHashMap<String,JSONObject> map=asMap(read(c,o,"cache"+k));JSONArray q=read(c,o,"queue");
  for(int i=0;i<q.length();i++){JSONObject a=q.optJSONObject(i);if(a!=null&&a.optInt("kind")==k)try{apply(map,a);}catch(Exception ignored){}}
  ArrayList<JSONObject> sorted=new ArrayList<>(map.values());sorted.sort((a,b)->{int group=Boolean.compare(completed(a),completed(b));if(group!=0)return group;if(TabPrefs.alpha(c,k)&&!completed(a)){java.text.Collator col=java.text.Collator.getInstance(new Locale("es","BO"));col.setStrength(java.text.Collator.PRIMARY);int n=col.compare(a.optString("producto"),b.optString("producto"));if(n!=0)return n;}int t=instant(b).compareTo(instant(a));return t!=0?t:b.optString("id").compareTo(a.optString("id"));});
  JSONArray result=new JSONArray();for(JSONObject r:sorted)if(Folders.folder(r)==folder&&!Folders.expired(r))result.put(r);return result;
 }
 static int pendingCount(JSONArray a){int count=0;for(int n=0;n<a.length();n++){JSONObject r=a.optJSONObject(n);if(r!=null&&!completed(r))count++;}return count;}
 // Task colors belong to the account, list and row, independently of the layout.
 static int taskColor(Context c,int k,String id,boolean done){
  Integer chosen=color(c,k,id);
  if(chosen!=null)return chosen;
  return done?0xFFDCEEDB:0xFFFFFEFA;
 }
 static String colorKey(int k,String id){return "color_"+k+"_"+id;}
 static Integer color(Context c,int k,String id){SharedPreferences p=prefs(c,owner(c));String key=colorKey(k,id);return p.contains(key)?p.getInt(key,0):null;}
 static synchronized void saveColor(Context c,int k,String id,Integer color)throws Exception{String o=owner(c);if(o.isEmpty()||!Api.hasSession(c)||find(c,k,id)==null)throw new IllegalStateException();SharedPreferences.Editor e=prefs(c,o).edit();if(color==null)e.remove(colorKey(k,id));else e.putInt(colorKey(k,id),color);if(!e.commit())throw new java.io.IOException("No se pudo guardar el color");}
}
