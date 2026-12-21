package com.amphx.pendientes;

import android.content.*;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Separate account-scoped notes queue. Never touches task tables or task completion state. */
final class NoteStore {
 static final int DEFAULT_COLOR=0xFFFFE9A8;
 static final int[] COLORS={0xFFFFE9A8,0xFFF6CBD7,0xFFC8E8C2,0xFFBEE2F3,0xFFD9C9F4,0xFFF5D3AD,0xFFF5F2E8,0xFFBFE4DB,0xFFFFD0B9,0xFFD1DDF8,0xFFE8E3BD,0xFFE2E2E2};
 static SharedPreferences prefs(Context c,String o){return LocalStore.prefs(c,o);}
 static JSONArray read(Context c,String o,String key){return LocalStore.read(c,o,key);}
 static String owner(Context c){return LocalStore.owner(c);}
 static void require(Context c,String o) throws Exception {if(o.isEmpty()||!o.equals(owner(c))||!Api.hasSession(c))throw new Api.Denied();}
 static boolean pinned(Context c,JSONObject r){return TabPrefs.prefs(c).getBoolean("pin"+r.optString("id"),false);}
 static String title(JSONObject row){String t=row.optString("texto");int i=t.indexOf('\n');return i<0?t:t.substring(0,i);}
 static String body(JSONObject row){String t=row.optString("texto");int i=t.indexOf('\n');return i<0?"":t.substring(i+1);}
 static String date(JSONObject row){try{return OffsetDateTime.parse(row.optString("creada")).atZoneSameInstant(ZoneId.of("America/La_Paz")).format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));}catch(Exception e){return "";}}
 static Instant when(JSONObject row){try{return OffsetDateTime.parse(row.optString("creada")).toInstant();}catch(Exception e){return Instant.EPOCH;}}
 static int color(JSONObject row){return row==null?DEFAULT_COLOR:row.optInt("color_argb",DEFAULT_COLOR);}
 static int color(Context c,String id){return color(find(c,id));}
 static boolean grid(Context c){return prefs(c,owner(c)).getBoolean("note_grid",false);}
 static void setGrid(Context c,boolean grid){prefs(c,owner(c)).edit().putBoolean("note_grid",grid).apply();}
 static synchronized JSONArray view(Context c){return view(c,0);}
 static synchronized JSONArray view(Context c,int folder){
  String o=owner(c);if(o.isEmpty()||!Api.hasSession(c))return new JSONArray();
  LinkedHashMap<String,JSONObject> map=LocalStore.asMap(read(c,o,"notes_cache"));
  JSONArray q=read(c,o,"notes_queue");
  for(int i=0;i<q.length();i++){JSONObject a=q.optJSONObject(i);if(a!=null)apply(map,a);}
  ArrayList<JSONObject> sorted=new ArrayList<>(map.values());java.text.Collator col=java.text.Collator.getInstance(new Locale("es","BO"));col.setStrength(java.text.Collator.PRIMARY);boolean alpha=TabPrefs.alpha(c,4);
  sorted.sort((a,b)->{int pin=Boolean.compare(pinned(c,b),pinned(c,a));if(pin!=0)return pin;if(alpha){int cmp=col.compare(title(a),title(b));if(cmp!=0)return cmp;}int n=when(b).compareTo(when(a));return n!=0?n:b.optString("id").compareTo(a.optString("id"));});
  JSONArray out=new JSONArray();for(JSONObject r:sorted)if(Folders.folder(r)==folder&&!Folders.expired(r))out.put(r);return out;
 }
 static void apply(LinkedHashMap<String,JSONObject> m,JSONObject action){
  String id=action.optString("id");
  if("folder".equals(action.optString("op")))Folders.apply(m,action);
  else if("delete".equals(action.optString("op")))m.remove(id);
  else {JSONObject row=action.optJSONObject("row");if(row!=null)m.put(id,row);}
 }
 static synchronized JSONObject find(Context c,String id){
  if(id==null)return null;JSONArray rows=view(c);for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r!=null&&id.equals(r.optString("id")))return r;}return null;
 }
 static synchronized void saveColor(Context c,String expectedOwner,String id,int chosen)throws Exception{
  require(c,expectedOwner);
  JSONObject old=find(c,id);
  if(old==null)throw new IllegalStateException("La nota ya no existe");
  if(chosen==color(old))return;
  JSONObject row=new JSONObject(old.toString()).put("color_argb",chosen);
  JSONArray q=read(c,expectedOwner,"notes_queue");
  q.put(new JSONObject().put("op","edit").put("id",id).put("row",row)
    .put("text_changed",false).put("color_changed",true));
  LocalStore.write(c,expectedOwner,"notes_queue",q);
 }
 static synchronized String save(Context c,String expectedOwner,String id,String heading,String details,int color) throws Exception{
  require(c,expectedOwner);String h=heading.trim().replaceAll("[\\r\\n]+"," ").toUpperCase(Locale.ROOT),d=details.trim().toUpperCase(Locale.ROOT);
  if(h.isEmpty())throw new IllegalArgumentException("Escribe un título");
  String text=h+(d.isEmpty()?"":"\n"+d);if(text.length()>2000)throw new IllegalArgumentException("Máximo 2000 caracteres");
  JSONObject old=id==null?null:find(c,id);if(id!=null&&old==null)throw new IllegalStateException("La nota ya no existe");
  boolean add=old==null;if(add)id=UUID.randomUUID().toString();
  JSONObject row=add?new JSONObject().put("id",id).put("creada",Instant.now().toString()):new JSONObject(old.toString());row.put("texto",text).put("color_argb",color);
  JSONArray queue=read(c,expectedOwner,"notes_queue");
  boolean textChanged=add||!text.equals(old.optString("texto")),colorChanged=add||color!=color(old);
  if(textChanged||colorChanged)queue.put(new JSONObject().put("op",add?"add":"edit").put("id",id).put("row",row).put("text_changed",textChanged).put("color_changed",colorChanged));
  if(!prefs(c,expectedOwner).edit().putString("notes_queue",queue.toString()).commit())throw new java.io.IOException("No se pudo guardar");
  return id;
 }
 static synchronized JSONObject first(Context c,String o){return read(c,o,"notes_queue").optJSONObject(0);}
 static synchronized int waiting(Context c,String o){return o.isEmpty()?0:read(c,o,"notes_queue").length();}
 static synchronized void ack(Context c,String o,JSONObject a)throws Exception{
  JSONArray q=read(c,o,"notes_queue");
  if(q.length()==0||!q.getJSONObject(0).toString().equals(a.toString()))throw new java.io.IOException("La cola cambió");
  LinkedHashMap<String,JSONObject> map=LocalStore.asMap(read(c,o,"notes_cache"));apply(map,a);
  JSONArray cache=new JSONArray();for(JSONObject r:map.values())cache.put(r);q.remove(0);
  if(!prefs(c,o).edit().putString("notes_cache",cache.toString()).putString("notes_queue",q.toString()).commit())throw new java.io.IOException("No se pudo guardar");
 }
 static synchronized void cache(Context c,String o,JSONArray rows)throws Exception{Folders.cleanExpiredMedia(c,o,read(c,o,"notes_cache"),rows);LocalStore.write(c,o,"notes_cache",rows);}
 static String localStatus(Context c){if(!Api.hasSession(c))return "Inicia sesión";int n=waiting(c,owner(c));return n>0?n+" cambio(s) por sincronizar":view(c).length()+" notas · guardadas";}
}
