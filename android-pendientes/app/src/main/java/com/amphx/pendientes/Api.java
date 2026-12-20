package com.amphx.pendientes;
import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.security.KeyStore;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Locale;

final class Api {
 private static final String BASE="https://tdentkkksydawctcezrs.supabase.co";
 private static final String KEY="sb_publishable_WJJH9gIvf7vb-fMrVtz5Cw_MzHGK4wh";
 private static final String ALIAS="amphx_pendientes_session";
 static final String[] TABLES={"amp_reposicion","amp_compras_pendientes","amp_por_hacer","amp_compras_tienda"};
 static final String[] LABELS={"PRODUCTOS POR REPONER","COMPRAS PENDIENTES","HACER","TIENDA"};
 static class Denied extends Exception { Denied(){super("Inicia sesión con tu cuenta de administrador.");} }
 static class HttpError extends IOException { final int code; HttpError(int c){super("HTTP "+c);code=c;} }
 static int kind(int i){return i>=0&&i<TABLES.length?i:0;}
 static String request(String method,String path,String token,JSONObject body) throws Exception {
  HttpURLConnection conn=(HttpURLConnection)new URL(BASE+path).openConnection();
  try {
   conn.setConnectTimeout(10000);conn.setReadTimeout(15000);conn.setInstanceFollowRedirects(false);conn.setRequestMethod(method);
   conn.setRequestProperty("apikey",KEY);conn.setRequestProperty("Accept","application/json");
   if(token!=null)conn.setRequestProperty("Authorization","Bearer "+token);
   if(body!=null){conn.setDoOutput(true);conn.setRequestProperty("Content-Type","application/json");conn.setRequestProperty("Prefer","return=representation");
    try(OutputStream out=conn.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}}
   int code=conn.getResponseCode();if(code<200||code>=300)throw new HttpError(code);
   try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toString("UTF-8");}
  } finally {conn.disconnect();}
 }
 static SecretKey key() throws Exception {
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias(ALIAS)){KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");kg.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());kg.generateKey();}
  return (SecretKey)ks.getKey(ALIAS,null);
 }
 static void save(Context c,JSONObject session) throws Exception {
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());byte[] data=cipher.doFinal(session.toString().getBytes(StandardCharsets.UTF_8));
  if(!c.getSharedPreferences("auth",0).edit().putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).putString("data",Base64.encodeToString(data,Base64.NO_WRAP)).commit())throw new IOException("No se pudo guardar la sesión");
 }
 static JSONObject load(Context c) throws Exception {
  String data=c.getSharedPreferences("auth",0).getString("data",null),iv=c.getSharedPreferences("auth",0).getString("iv",null);if(data==null||iv==null)throw new Denied();
  try{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));return new JSONObject(new String(cipher.doFinal(Base64.decode(data,Base64.NO_WRAP)),StandardCharsets.UTF_8));}catch(Exception e){clear(c);throw new Denied();}
 }
 static boolean hasSession(Context c){return c.getSharedPreferences("auth",0).contains("data");}
 static synchronized void clear(Context c){c.getSharedPreferences("auth",0).edit().clear().commit();}
 static JSONObject auth(String grant,JSONObject b) throws Exception {
  JSONObject j=new JSONObject(request("POST","/auth/v1/token?grant_type="+grant,null,b));
  j.put("expiry_local",System.currentTimeMillis()/1000+j.optLong("expires_in",3600));return j;
 }
 static void administrator(String token) throws Exception {
  String ok=request("POST","/rest/v1/rpc/soy_administrador",token,new JSONObject()).trim();if(!"true".equals(ok))throw new Denied();
 }
 static synchronized void signIn(Context c,String email,String password) throws Exception {
  JSONObject s=auth("password",new JSONObject().put("email",email).put("password",password));administrator(s.getString("access_token"));save(c,s);if(!c.getSharedPreferences("auth",0).edit().putString("owner",s.getJSONObject("user").getString("id")).commit())throw new IOException("No se pudo identificar la sesión");
 }
 static String token(Context c) throws Exception {
  JSONObject s=load(c);if(s.optLong("expiry_local")<=System.currentTimeMillis()/1000+90){
   try{s=auth("refresh_token",new JSONObject().put("refresh_token",s.getString("refresh_token")));save(c,s);}
   catch(HttpError e){if(e.code==400||e.code==401||e.code==403){clear(c);throw new Denied();}throw e;}
  }
  String t=s.getString("access_token");administrator(t);return t;
 }
 static synchronized void signOut(Context c) throws Exception {
  try{if(hasSession(c)){String t=token(c);request("POST","/auth/v1/logout?scope=local",t,new JSONObject());}}finally{clear(c);}
 }
 static synchronized JSONArray pending(Context c,int k) throws Exception {
  k=kind(k);String t=token(c);JSONArray all=new JSONArray();int offset=0;
  while(true){JSONArray page=new JSONArray(request("GET","/rest/v1/"+TABLES[k]+"?select=id,fecha,producto,creado_en,completado_en,archivado_en,papelera_en"+(k==0?",cantidad":"")+"&order=id.asc&limit=100&offset="+offset,t,null));
   if(page.length()==0)break;for(int n=0;n<page.length();n++)all.put(page.getJSONObject(n));offset+=page.length();
  }return all;
 }
 static synchronized void insertQueued(Context c,int k,JSONObject body) throws Exception {
  k=kind(k);String t=token(c),id=body.getString("id");
  try {
   JSONArray result=new JSONArray(request("POST","/rest/v1/"+TABLES[k],t,body));
   if(result.length()!=1)throw new IOException("No se confirmó el guardado");
  } catch(HttpError e) {
   if(e.code!=409)throw e;
   JSONArray existing=new JSONArray(request("GET","/rest/v1/"+TABLES[k]+"?id=eq."+id+"&select=id,fecha,producto"+(k==0?",cantidad":""),t,null));
   JSONObject row=existing.optJSONObject(0);
   if(row==null||!row.optString("producto").equals(body.getString("producto"))||!row.optString("fecha").equals(body.getString("fecha"))||(k==0&&row.optInt("cantidad")!=body.getInt("cantidad")))throw e;
  }
 }
 static synchronized void editQueued(Context c,int k,JSONObject action)throws Exception {
  String id=action.getString("id");if(!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IllegalArgumentException("Identificador inválido");
  JSONObject body=new JSONObject().put("producto",action.getString("producto"));if(kind(k)==0)body.put("cantidad",action.getInt("cantidad"));
  JSONArray rows=new JSONArray(request("PATCH","/rest/v1/"+TABLES[kind(k)]+"?id=eq."+id,token(c),body));
  if(rows.length()!=1)throw new IOException("No se confirmó la edición");
 }
 static synchronized void setCompleted(Context c,int k,String id,boolean done,String time) throws Exception {
  if(id==null||!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IllegalArgumentException("Identificador inválido");
  String path="/rest/v1/"+TABLES[kind(k)]+"?id=eq."+id,t=token(c);
  JSONObject body=new JSONObject().put("completado_en",done?(Object)(time.isEmpty()?Instant.now().toString():time):JSONObject.NULL);
  JSONArray result=new JSONArray(request("PATCH",path+"&completado_en="+(done?"is.null":"not.is.null"),t,body));
  if(result.length()==0){JSONArray check=new JSONArray(request("GET",path+"&select=id,completado_en",t,null));JSONObject r=check.optJSONObject(0);if(r==null||(!r.isNull("completado_en"))!=done)throw new IOException("No se confirmó el cambio");}
 }
}
