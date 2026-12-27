package com.amphx.pendientes;
import android.content.Context;
import org.json.*;
import java.util.Locale;
import java.util.Iterator;

final class SumStore {
 private static final String KEY="sumas_workbooks_v1";
 static String upper(String v){return v.toUpperCase(Locale.ROOT);}
 private static void normalize(JSONObject b) throws JSONException {
  b.put("title",upper(b.optString("title","")));
  JSONArray h=b.optJSONArray("headers");
  if(h!=null)for(int j=0;j<h.length();j++)h.put(j,upper(h.optString(j,"")));
  JSONObject cells=b.optJSONObject("cells");
  if(cells!=null){Iterator<String> keys=cells.keys();while(keys.hasNext()){String k=keys.next();cells.put(k,upper(cells.optString(k,"")));}}
 }
 static JSONArray read(Context c,String owner){
  if(owner==null||owner.isEmpty()||!owner.equals(LocalStore.owner(c))||!Api.hasSession(c))return new JSONArray();
  try{JSONArray a=new JSONArray(LocalStore.prefs(c,owner).getString(KEY,"[]"));for(int i=0;i<a.length();i++){JSONObject b=a.optJSONObject(i);if(b!=null)normalize(b);}return a;}catch(Exception e){return new JSONArray();}
 }
 static boolean write(Context c,String owner,String raw){
  if(owner==null||owner.isEmpty()||!owner.equals(LocalStore.owner(c))||!Api.hasSession(c)||raw==null||raw.length()>4_000_000)return false;
  try{JSONArray a=new JSONArray(raw);if(a.length()>500)return false;
   for(int i=0;i<a.length();i++){JSONObject b=a.getJSONObject(i);
    if(b.getString("id").isEmpty()||b.getString("title").length()>100||b.getInt("rows")<1||b.getInt("rows")>500||b.getJSONArray("headers").length()<3||b.getJSONArray("headers").length()>52||b.getJSONObject("cells").length()>26000)return false;
    normalize(b);
   }
   return LocalStore.prefs(c,owner).edit().putString(KEY,a.toString()).commit();
  }catch(Exception e){return false;}
 }
 static String status(Context c){
  if(!Api.hasSession(c))return "Inicia sesión";
  int n=read(c,LocalStore.owner(c)).length();return n+" fichas · guardadas localmente";
 }
}
