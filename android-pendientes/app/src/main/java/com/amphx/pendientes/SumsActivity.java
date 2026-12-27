package com.amphx.pendientes;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import android.graphics.Insets;

public final class SumsActivity extends Activity {
 private WebView web;
 private String owner,initial;
 private final android.os.Handler widgetHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 private final Runnable updateWidget=()->{for(int id:PendingWidget.ids(this))if(PendingWidget.selected(this,id)==PendingWidget.SUMAS)PendingWidget.showLocal(this,id);};
 @Override public void onCreate(Bundle state){
  super.onCreate(state);owner=LocalStore.owner(this);
  if(owner.isEmpty()||!Api.hasSession(this)){startActivity(new Intent(this,MainActivity.class));finish();return;}
  initial=getIntent().getStringExtra("sheet");if(initial==null)initial="";
  if(getIntent().getBooleanExtra("newSheet",false))initial="__new__";
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setOnApplyWindowInsetsListener((v,i)->{Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
  web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setCacheMode(WebSettings.LOAD_NO_CACHE);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
  web.addJavascriptInterface(new Bridge(),"AmphxSheets");
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
  });
  web.setWebChromeClient(new WebChromeClient());
  web.loadUrl("file:///android_asset/sumas/index.html?v=254");
 }
 private final class Bridge {
  @JavascriptInterface public String load(){return SumStore.read(SumsActivity.this,owner).toString();}
  @JavascriptInterface public String initial(){return initial;}
  @JavascriptInterface public boolean save(String raw){boolean ok=SumStore.write(SumsActivity.this,owner,raw);if(ok){widgetHandler.removeCallbacks(updateWidget);widgetHandler.postDelayed(updateWidget,300);}return ok;}
  @JavascriptInterface public void close(){runOnUiThread(()->finish());}
 }
 @Override public void onPause(){super.onPause();widgetHandler.removeCallbacks(updateWidget);updateWidget.run();}
 @Override public void onResume(){super.onResume();if(owner!=null&&!owner.equals(LocalStore.owner(this)))finish();}
 @Override public void onBackPressed(){if(web!=null)web.evaluateJavascript("window.amphxBack && window.amphxBack()",null);else super.onBackPressed();}
 @Override protected void onDestroy(){if(web!=null){web.removeJavascriptInterface("AmphxSheets");web.destroy();web=null;}super.onDestroy();}
}
