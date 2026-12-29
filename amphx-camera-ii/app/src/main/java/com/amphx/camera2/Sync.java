package com.amphx.camera2;
import android.accounts.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.security.MessageDigest;

public class Sync extends JobService {
 static final String SCOPE="oauth2:https://www.googleapis.com/auth/drive.file";
 static final String BASE="https://www.googleapis.com/drive/v3/files";
 String token;
 volatile Thread active;
 static void schedule(Context c){
  SharedPreferences p=c.getSharedPreferences("app",0);
  if(!p.contains("account"))return;
  JobScheduler j=c.getSystemService(JobScheduler.class);
  if(j.getPendingJob(22)==null)j.schedule(new JobInfo.Builder(22,new ComponentName(c,Sync.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setBackoffCriteria(60000,JobInfo.BACKOFF_POLICY_EXPONENTIAL).build());
 }
 public boolean onStopJob(JobParameters p){Thread t=active;active=null;if(t!=null)t.interrupt();return true;}
 public boolean onStartJob(JobParameters job){
  active=new Thread(()->{
   SharedPreferences p=getSharedPreferences("app",0);
   boolean retry=false;
   try{
    AccountManager am=AccountManager.get(this);
    token=am.blockingGetAuthToken(new Account(p.getString("account",""),"com.google"),SCOPE,false);
    if(token==null)throw new IOException("VOLVÉ A VINCULAR");
    String root=folder("root","RECIBOS AMPHX");
    if(!p.getString("state","").startsWith("VERIFICADA"))p.edit().putString("state","CARPETA DISPONIBLE").apply();
    for(String key:new TreeSet<>(p.getAll().keySet())){
     if(active!=Thread.currentThread())return;
     if(!key.startsWith("q"))continue;
     String parent=folder(root,p.getString(key,""));
     Uri uri=Uri.parse(key.substring(1));
     String id=p.getString("id"+key,null),name=p.getString("name"+key,null);
     if(id==null){
      id=request(BASE+"/generateIds?count=1",null,null).getJSONArray("ids").getString(0);
      int next=p.getInt("next",1);name=next+".jpg";
      if(!p.edit().putString("id"+key,id).putString("name"+key,name).putInt("next",next+1).commit())throw new IOException("SIN ESPACIO");
     }
     JSONObject meta=new JSONObject().put("id",id).put("name",name).put("parents",new JSONArray().put(parent));
     JSONObject remote;
     try{remote=request("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,md5Checksum,parents,trashed",meta,uri);}
     catch(IOException e){if(!"HTTP 409".equals(e.getMessage()))throw e;remote=request(BASE+"/"+id+"?fields=id,md5Checksum,parents,trashed",null,null);}
     MessageDigest md=MessageDigest.getInstance("MD5");
     try(InputStream in=getContentResolver().openInputStream(uri)){
      byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)md.update(buf,0,n);
     }
     String digest=String.format(Locale.ROOT,"%032x",new java.math.BigInteger(1,md.digest()));
     if(!id.equals(remote.getString("id"))||remote.optBoolean("trashed")||!parent.equals(remote.getJSONArray("parents").getString(0))||!digest.equals(remote.getString("md5Checksum")))throw new IOException("FALTA VERIFICAR");
     p.edit().remove(key).remove("id"+key).remove("name"+key).putString("state","VERIFICADA · "+p.getString(key,"")+" / "+name).commit();
    }
    for(String key:p.getAll().keySet())if(key.startsWith("q"))retry=true;
   }catch(Exception e){
    if("HTTP 401".equals(e.getMessage()))AccountManager.get(this).invalidateAuthToken("com.google",token);
    p.edit().putString("state","PENDIENTE · "+e.getMessage()).apply();retry=true;
   }
   if(active==Thread.currentThread())jobFinished(job,retry);
  });active.start();return true;
 }
 String folder(String parent,String name)throws Exception{
  String mime="application/vnd.google-apps.folder";
  String safe=name.replace("\\","\\\\").replace("'","\\'");
  String q="'"+parent+"' in parents and trashed=false and mimeType='"+mime+"' and name='"+safe+"'";
  JSONArray f=request(BASE+"?q="+Uri.encode(q),null,null).getJSONArray("files");
  if(f.length()>0)return f.getJSONObject(0).getString("id");
  return request(BASE,new JSONObject().put("name",name).put("mimeType",mime).put("parents",new JSONArray().put(parent)),null).getString("id");
 }
 JSONObject request(String url,JSONObject meta,Uri image)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(90000);c.setRequestProperty("Authorization","Bearer "+token);
  try{
   if(meta!=null){
    c.setDoOutput(true);String boundary=UUID.randomUUID().toString();
    c.setRequestProperty("Content-Type",image==null?"application/json; charset=UTF-8":"multipart/related; boundary="+boundary);
    if(image!=null)c.setChunkedStreamingMode(65536);
    try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(c.getOutputStream()))){
     if(image!=null)out.writeBytes("--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n");
     out.write(meta.toString().getBytes("UTF-8"));
     if(image!=null){
      out.writeBytes("\r\n--"+boundary+"\r\nContent-Type: image/jpeg\r\n\r\n");
      try(InputStream in=getContentResolver().openInputStream(image)){
       byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){if(Thread.interrupted())throw new InterruptedIOException();out.write(buf,0,n);}
      }
      out.writeBytes("\r\n--"+boundary+"--\r\n");
     }
    }
   }
   int code=c.getResponseCode();if(code/100!=2)throw new IOException("HTTP "+code);
   try(Scanner scan=new Scanner(c.getInputStream(),"UTF-8")){return new JSONObject(scan.useDelimiter("\\A").next());}
  }finally{c.disconnect();}
 }
}
