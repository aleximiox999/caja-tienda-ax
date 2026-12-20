package com.amphx.pendientes;

import android.content.Context;
import org.json.*;

final class NoteApi {
 static String path(String owner){if(!owner.matches("[A-Za-z0-9_-]{1,100}"))throw new IllegalArgumentException("Usuario inválido");return "/rest/v1/amp_notas?user_id=eq."+owner+"&tipo=eq.nota";}
 static String item(String owner,String id){if(!id.matches("[A-Za-z0-9_-]{1,100}"))throw new IllegalArgumentException("Identificador inválido");return path(owner)+"&id=eq."+id;}
 static JSONArray all(Context c,String owner)throws Exception {
  String token=Api.token(c);JSONArray result=new JSONArray();int off=0;
  while(true){
   JSONArray page=new JSONArray(Api.request("GET",path(owner)+"&select=id,texto,creada,color_argb,archivado_en,papelera_en&order=id.asc&limit=100&offset="+off,token,null));
   if(page.length()==0)return result;for(int i=0;i<page.length();i++)result.put(page.getJSONObject(i));off+=page.length();
  }
 }
 static void apply(Context c,String owner,JSONObject a)throws Exception {
  if("folder".equals(a.optString("op"))){Folders.sync(c,owner,a);return;}
  String token=Api.token(c),op=a.getString("op"),id=a.getString("id"),url=item(owner,id);
  if("add".equals(op)){
   String text=a.getJSONObject("row").getString("texto");
   JSONObject body=new JSONObject().put("id",id).put("tipo","nota").put("texto",text).put("user_id",owner).put("color_argb",a.getJSONObject("row").getInt("color_argb"));
   try{JSONArray res=new JSONArray(Api.request("POST","/rest/v1/amp_notas",token,body));if(res.length()!=1)throw new java.io.IOException("No se confirmó la nota");}
   catch(Api.HttpError e){if(e.code!=409)throw e;JSONArray matches=new JSONArray(Api.request("GET",url+"&select=id,texto,color_argb",token,null));JSONObject r=matches.optJSONObject(0);if(r==null||(!text.equals(r.optString("texto"))||r.optInt("color_argb")!=a.getJSONObject("row").getInt("color_argb")))throw e;}
  }else if("edit".equals(op)){
   JSONObject row=a.getJSONObject("row"),patch=new JSONObject();if(a.optBoolean("text_changed"))patch.put("texto",row.getString("texto"));if(a.optBoolean("color_changed"))patch.put("color_argb",row.getInt("color_argb"));
   JSONArray res=new JSONArray(Api.request("PATCH",url,token,patch));if(res.length()!=1)throw new java.io.IOException("No se confirmó la edición");
  }else if("delete".equals(op)){
   Api.request("DELETE",url,token,null);
   JSONArray check=new JSONArray(Api.request("GET",url+"&select=id",token,null));
   if(check.length()!=0)throw new java.io.IOException("No se confirmó la eliminación");
  }else throw new IllegalArgumentException("Operación inválida");
 }
 static void sync(Context c,String owner)throws Exception {
  synchronized(Api.class){
   NoteStore.require(c,owner);JSONObject a;
   while((a=NoteStore.first(c,owner))!=null){NoteStore.require(c,owner);apply(c,owner,a);NoteStore.ack(c,owner,a);}
   NoteStore.require(c,owner);NoteStore.cache(c,owner,all(c,owner));
  }
 }
}
