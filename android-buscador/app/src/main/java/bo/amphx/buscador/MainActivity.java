package bo.amphx.buscador;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String URL = "https://aleximiox999.github.io/caja-tienda-ax/buscar-precios.html";
    private WebView web;
    private EditText search;
    private LinearLayout bar;
    private TextView heading;
    private boolean ready, authorized, alive;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int dp(float x) { return (int)(x*getResources().getDisplayMetrics().density+.5f); }
    private GradientDrawable rounded(int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window w=getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(0xBFFFFFFF); w.setNavigationBarColor(0xBFFFFFFF);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        setFinishOnTouchOutside(false);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10),dp(10),dp(10),dp(8));
        root.setBackground(rounded(0xBFFFFFFF,18));
        heading=new TextView(this);
        heading.setText("TIENDA AMPHX"); heading.setTextSize(14); heading.setTextColor(Color.DKGRAY);
        heading.setGravity(Gravity.CENTER); heading.setPadding(0,dp(2),0,dp(6));
        LinearLayout titleRow=new LinearLayout(this); titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        TextView closeLogin=new TextView(this); closeLogin.setText("Cerrar"); closeLogin.setGravity(Gravity.CENTER); closeLogin.setTextColor(Color.DKGRAY); closeLogin.setPadding(dp(12),dp(10),dp(12),dp(10)); closeLogin.setOnClickListener(v->finish());
        titleRow.addView(closeLogin,new LinearLayout.LayoutParams(-2,-2));
        root.addView(titleRow,new LinearLayout.LayoutParams(-1,-2));
        bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(rounded(0xE6FFFFFF,24)); bar.setPadding(dp(12),0,dp(8),0);
        search=new EditText(this); search.setSingleLine(true); search.setHint("TIENDA AMPHX"); search.setTextSize(17);
        search.setTextColor(Color.rgb(32,33,36)); search.setHintTextColor(Color.DKGRAY); search.setBackgroundColor(Color.TRANSPARENT);
        search.setPadding(dp(10),0,dp(6),0); search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        bar.addView(search,new LinearLayout.LayoutParams(0,-1,1));
        TextView clear=new TextView(this); clear.setText("×"); clear.setTextSize(25); clear.setGravity(Gravity.CENTER);
        clear.setContentDescription("Borrar búsqueda"); clear.setOnClickListener(v->search.setText(""));
        bar.addView(clear,new LinearLayout.LayoutParams(dp(36),-1));
        TextView close=new TextView(this); close.setText("Cerrar"); close.setTextColor(Color.DKGRAY); close.setGravity(Gravity.CENTER); close.setPadding(dp(8),0,dp(8),0); close.setContentDescription("Cerrar buscador sin cerrar sesión"); close.setOnClickListener(v->finish());
        bar.addView(close,new LinearLayout.LayoutParams(-2,-1));
        root.addView(bar,new LinearLayout.LayoutParams(-1,dp(48))); bar.setVisibility(View.GONE);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        search.setOnEditorActionListener((v,action,event)->{if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE)return false; InputMethodManager ime=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE); if(ime!=null)ime.hideSoftInputFromWindow(search.getWindowToken(),0); return true;});
        web=new WebView(this); web.setBackgroundColor(Color.TRANSPARENT);
        web.getSettings().setJavaScriptEnabled(true); web.getSettings().setDomStorageEnabled(true);
        android.webkit.CookieManager.getInstance().setAcceptCookie(true);
        web.getSettings().setAllowFileAccess(false); web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return req.isForMainFrame() && !URL.equals(req.getUrl().toString());
            }
            @Override public void onPageFinished(WebView view,String url) {
                ready=URL.equals(url);
                if(!ready)return;
                String css="html,body{background:transparent!important;font-size:14px!important;color:#111!important}header,footer{display:none!important}main{padding:0!important;margin:0!important}#estado{font-size:11px!important;min-height:0!important;margin:3px 4px 6px!important}#app>.box{display:none!important}#login.box{margin:0!important;padding:10px!important;border:0!important;background:rgba(255,255,255,.94)!important}#login h1,#login p{display:none!important}#login label{font-size:12px!important;margin:2px 0!important}#login input{min-height:34px!important;font-size:14px!important;padding:6px 8px!important;margin-bottom:5px!important}#login button{min-height:34px!important;padding:6px 12px!important}#resultados{gap:0!important}.item{background:transparent!important;border:0!important;border-bottom:1px solid rgba(45,45,45,.20)!important;border-radius:0!important;padding:8px 4px!important;flex-direction:row!important;align-items:center!important}.item strong{font-size:13px!important}.item .precio{font-size:15px!important;color:#202124!important}.empty{border:0!important;padding:10px!important;font-size:13px!important}#salir{background:rgba(255,255,255,.8)!important;display:block;margin:6px 4px 2px auto;font-size:11px!important;min-height:25px!important;padding:3px 8px!important}#salir.hidden{display:none!important}";
                view.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent="+JSONObject.quote(css)+";document.head.appendChild(s);var b=document.getElementById('buscar');if(b){b.removeAttribute('autofocus');b.tabIndex=-1;}var out=document.getElementById('salir');if(out){out.textContent='Cerrar sesión';document.querySelector('main').appendChild(out);}})()",null);
            }
        });
        root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        sizeWindow();
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){applyQuery();}
            public void afterTextChanged(Editable e){}
        });
        alive=true; web.loadUrl(URL); handler.postDelayed(poll,250);
    }
    private void sizeWindow(){
        Window w=getWindow(); WindowManager.LayoutParams a=w.getAttributes();
        a.width=WindowManager.LayoutParams.MATCH_PARENT; a.height=WindowManager.LayoutParams.MATCH_PARENT;
        a.gravity=Gravity.FILL; a.y=0; w.setAttributes(a);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    @Override protected void onStart(){super.onStart();sizeWindow();}
    private final Runnable poll=new Runnable(){ public void run(){
        if(!alive||web==null)return;
        if(ready)web.evaluateJavascript("(function(){var a=document.getElementById('app');var l=document.getElementById('login');return a&&!a.classList.contains('hidden')?'ok':l&&!l.classList.contains('hidden')?'login':'loading';})()",v->{
            if(!alive)return; boolean ok="\"ok\"".equals(v);
            if(ok&&!authorized){authorized=true; ((View)heading.getParent()).setVisibility(View.GONE);bar.setVisibility(View.VISIBLE);sizeWindow();applyQuery();search.requestFocus();search.postDelayed(()->{if(alive&&authorized){InputMethodManager ime=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);if(ime!=null)ime.showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);}},180);}
            else if(!ok&&authorized){authorized=false;search.setText("");bar.setVisibility(View.GONE);((View)heading.getParent()).setVisibility(View.VISIBLE);sizeWindow();}
        });
        handler.postDelayed(this,350);
    }};
    private void applyQuery(){
        if(!ready||!authorized||web==null)return;
        String q=JSONObject.quote(search.getText().toString());
        web.evaluateJavascript("(function(){var b=document.getElementById('buscar');if(b){b.value="+q+";b.dispatchEvent(new Event('input',{bubbles:true}));}})()",null);
    }
    @Override protected void onPause(){ android.webkit.CookieManager.getInstance().flush(); super.onPause(); }
    @Override protected void onDestroy(){alive=false;handler.removeCallbacksAndMessages(null);if(web!=null){web.destroy();web=null;}super.onDestroy();}
}