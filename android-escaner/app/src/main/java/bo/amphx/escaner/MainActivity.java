package bo.amphx.escaner;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.webkit.*;
import android.net.Uri;
import java.io.ByteArrayInputStream;

public class MainActivity extends Activity {
 private static final String HOST="appassets.androidplatform.net";
 private static final String URL="https://"+HOST+"/consulta-precios.html";
 private WebView web;
 private PermissionRequest pending;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  getWindow().setStatusBarColor(Color.BLACK);
  getWindow().setNavigationBarColor(Color.BLACK);
  web=new WebView(this);
  web.setBackgroundColor(Color.BLACK);
  WebSettings settings=web.getSettings();
  settings.setJavaScriptEnabled(true);
  settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(false);
  settings.setAllowContentAccess(false);
  settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){
    return req.isForMainFrame() && !URL.equals(req.getUrl().toString());
   }
   @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest req){
    Uri u=req.getUrl();
    if(!"https".equals(u.getScheme())||!HOST.equals(u.getHost()))return null;
    String p=u.getPath(), mime;
    if("/consulta-precios.html".equals(p))mime="text/html";
    else if("/manifest-consulta.webmanifest".equals(p))mime="application/manifest+json";
    else if("/icono-consulta.svg".equals(p))mime="image/svg+xml";
    else return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
    try{return new WebResourceResponse(mime,"UTF-8",getAssets().open(p.substring(1)));}
    catch(java.io.IOException e){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
   }
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onPermissionRequest(PermissionRequest req){
    runOnUiThread(()->{
     Uri origin=req.getOrigin();
     boolean wantsVideo=java.util.Arrays.asList(req.getResources()).contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE);
     if(!"https".equals(origin.getScheme())||!HOST.equals(origin.getHost())||!wantsVideo){req.deny();return;}
     if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED){req.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});return;}
     if(pending!=null){req.deny();return;}
     pending=req;
     requestPermissions(new String[]{Manifest.permission.CAMERA},101);
    });
   }
   @Override public void onPermissionRequestCanceled(PermissionRequest req){runOnUiThread(()->{if(pending==req)pending=null;});}
  });
  setContentView(web);web.loadUrl(URL);
 }
 @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
  super.onRequestPermissionsResult(requestCode,permissions,results);
  if(requestCode!=101||pending==null)return;
  PermissionRequest req=pending;pending=null;
  if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)req.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});else req.deny();
 }
 @Override protected void onPause(){if(web!=null){web.onPause();web.evaluateJavascript("document.getElementById('cerrar')?.click()",null);}super.onPause();}
 @Override protected void onResume(){super.onResume();if(web!=null)web.onResume();}
 @Override protected void onDestroy(){if(pending!=null){pending.deny();pending=null;}if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
