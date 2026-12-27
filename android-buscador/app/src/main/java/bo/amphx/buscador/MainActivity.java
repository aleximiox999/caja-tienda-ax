package bo.amphx.buscador;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.widget.Toast;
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
import android.widget.FrameLayout;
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
    private GradientDrawable metalizado(int radius) {
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xFA303030,0xFA141414,0xFA080808,0xFA191919});
        d.setCornerRadius(dp(radius)); d.setStroke(dp(1),0xFF555555); return d;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window w=getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT); w.setNavigationBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(0);
        setFinishOnTouchOutside(false);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0,0,0,0);
        root.setBackgroundColor(Color.TRANSPARENT);
        heading=new TextView(this);
        heading.setText("TIENDA AMPHX"); heading.setTextSize(14); heading.setTextColor(Color.WHITE);
        heading.setGravity(Gravity.CENTER); heading.setSingleLine(true); heading.setPadding(dp(64),dp(10),dp(64),dp(10));
        FrameLayout titleRow=new FrameLayout(this); titleRow.setBackground(rounded(Color.BLACK,18));
        titleRow.addView(heading,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
        TextView closeLogin=new TextView(this); closeLogin.setText("Cerrar"); closeLogin.setGravity(Gravity.CENTER); closeLogin.setTextColor(Color.WHITE); closeLogin.setPadding(dp(12),dp(10),dp(12),dp(10)); closeLogin.setOnClickListener(v->finish());
        titleRow.addView(closeLogin,new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL));
        root.addView(titleRow,new LinearLayout.LayoutParams(-1,-2));
        bar=new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable searchBg=rounded(Color.BLACK,23); searchBg.setStroke(dp(1),0xFF454545);
        bar.setBackground(searchBg); bar.setPadding(dp(10),0,dp(8),0);
        search=new EditText(this); search.setSingleLine(true); search.setHint("TIENDA AMPHX"); search.setTextSize(16); search.setGravity(Gravity.CENTER);
        search.setTextColor(Color.WHITE); search.setHintTextColor(0xFFE5E5E5); search.setBackgroundColor(Color.TRANSPARENT);
        search.setPadding(dp(10),0,dp(6),0); search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        bar.addView(search,new LinearLayout.LayoutParams(0,-1,1));
        TextView clear=new TextView(this); clear.setText("×"); clear.setTextSize(25); clear.setTextColor(Color.WHITE); clear.setGravity(Gravity.CENTER);
        clear.setContentDescription("Borrar búsqueda"); clear.setOnClickListener(v->search.setText(""));
        bar.addView(clear,new LinearLayout.LayoutParams(dp(36),-1));
        TextView close=new TextView(this); close.setText("Cerrar"); close.setTextColor(Color.WHITE); close.setGravity(Gravity.CENTER); close.setPadding(dp(8),0,dp(8),0); close.setContentDescription("Cerrar buscador sin cerrar sesión"); close.setOnClickListener(v->finish());
        bar.addView(close,new LinearLayout.LayoutParams(-2,-1));
        LinearLayout.LayoutParams barParams=new LinearLayout.LayoutParams(-1,dp(48)); barParams.bottomMargin=dp(3);
        root.addView(bar,barParams); bar.setVisibility(View.GONE);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        search.setOnEditorActionListener((v,action,event)->{if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE)return false; InputMethodManager ime=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE); if(ime!=null)ime.hideSoftInputFromWindow(search.getWindowToken(),0); return true;});
        web=new WebView(this); web.setBackgroundColor(Color.TRANSPARENT);
        web.getSettings().setJavaScriptEnabled(true); web.getSettings().setDomStorageEnabled(true);
        android.webkit.CookieManager.getInstance().setAcceptCookie(true);
        web.getSettings().setAllowFileAccess(false); web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                if(!req.isForMainFrame())return false;
                Uri uri=req.getUrl();
                if(URL.equals(uri.toString()))return false;
                // Only the explicit user-selected AMPHX product link may leave the widget.
                if(req.hasGesture() && "https".equals(uri.getScheme())
                    && "aleximiox999.github.io".equals(uri.getHost())
                    && "/caja-tienda-ax/costos-real.html".equals(uri.getPath())){
                    String id=uri.getQueryParameter("producto");
                    if(id!=null && id.matches("[0-9]{1,20}")){
                        try{
                            Intent open=new Intent(Intent.ACTION_VIEW,uri);
                            open.addCategory(Intent.CATEGORY_BROWSABLE);
                            startActivity(open);
                            finish();
                        }catch(ActivityNotFoundException e){
                            Toast.makeText(MainActivity.this,"No hay navegador disponible para abrir la ficha",Toast.LENGTH_LONG).show();
                        }
                    }
                }
                return true;
            }
            @Override public void onPageFinished(WebView view,String url) {
                ready=URL.equals(url);
                if(!ready)return;
                String css="html,body{background:transparent!important;color:#fff!important;font-size:14px!important;color-scheme:dark!important}header,footer{display:none!important}main{padding:0!important;margin:0!important;max-width:none!important}#estado{color:#fff!important;font-size:11px!important;min-height:0!important;margin:3px 4px 6px!important}#app>.box{display:none!important}#login.box{margin:0!important;padding:10px!important;border:0!important;background:#191919!important;color:#fff!important}#login h1,#login p{display:none!important}#login label{color:#fff!important;font-size:12px!important;margin:2px 0!important}#login input{color:#fff!important;background:#242424!important;border:1px solid #858585!important;min-height:34px!important;font-size:14px!important;padding:6px 8px!important;margin-bottom:5px!important}#login button{background:#303030!important;color:#fff!important;border:1px solid #888!important;min-height:34px!important;padding:6px 12px!important}#resultados{gap:0!important}.item{text-decoration:none!important;cursor:pointer!important;background:transparent!important;border:0!important;border-bottom:1px solid #555!important;border-radius:0!important;padding:8px 4px!important;flex-direction:row!important;align-items:center!important;color:#fff!important}.item strong{font-size:13px!important;color:#fff!important}.item .precio{font-size:15px!important;color:#fff!important}.empty{border:0!important;padding:10px!important;font-size:13px!important;color:#fff!important}#salir{background:#252525!important;color:#fff!important;border-color:#888!important;display:block;margin:6px 4px 2px auto;font-size:11px!important;min-height:25px!important;padding:3px 8px!important}#salir.hidden{display:none!important}";
                view.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent="+JSONObject.quote(css)+";document.head.appendChild(s);var b=document.getElementById('buscar');if(b){b.removeAttribute('autofocus');b.tabIndex=-1;}var out=document.getElementById('salir');if(out){out.textContent='Cerrar sesión';document.querySelector('main').appendChild(out);}})()",null);
            }
        });
        LinearLayout resultsPanel=new LinearLayout(this);
        resultsPanel.setOrientation(LinearLayout.VERTICAL);
        resultsPanel.setPadding(dp(10),dp(8),dp(10),dp(8));
        resultsPanel.setBackground(rounded(Color.BLACK,18));
        resultsPanel.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(resultsPanel,new LinearLayout.LayoutParams(-1,0,1));
        FrameLayout frame=new FrameLayout(this);
        frame.setBackgroundColor(Color.TRANSPARENT);
        frame.setOnClickListener(v->finish());
        root.setClickable(true);
        // Choose the opening direction from the original launcher position.
        // Keep that direction even while the keyboard temporarily reduces usable space.
        final android.graphics.Rect source=getIntent().getSourceBounds();
        final int displayHeight=getResources().getDisplayMetrics().heightPixels;
        final int screenHeight=android.os.Build.VERSION.SDK_INT>=30
            ?getWindowManager().getCurrentWindowMetrics().getBounds().height():displayHeight;
        FrameLayout.LayoutParams panel=new FrameLayout.LayoutParams(-1,dp(280),Gravity.TOP|Gravity.LEFT);
        frame.addView(root,panel);
        frame.getViewTreeObserver().addOnGlobalLayoutListener(()->{
            int width=frame.getWidth(), fullHeight=frame.getHeight();
            if(width<=0||fullHeight<=0)return;
            int[] origin=new int[2]; frame.getLocationOnScreen(origin);
            int stableBottom=frame.getRootWindowInsets()!=null
                ?frame.getRootWindowInsets().getStableInsetBottom():0;
            int normalBottom=Math.max(dp(100),screenHeight-origin[1]-stableBottom);
            android.graphics.Rect visible=new android.graphics.Rect();
            frame.getWindowVisibleDisplayFrame(visible);
            int available=Math.min(fullHeight,visible.bottom-origin[1]);
            if(available<=0)return;
            boolean anchored=source!=null && source.width()>=dp(140) &&
                source.height()>=dp(28) && source.height()<=dp(120) &&
                source.left>=origin[0]-dp(8) && source.right<=origin[0]+width+dp(8) &&
                source.top>=origin[1]-dp(8) &&
                source.bottom<=origin[1]+normalBottom+dp(12);
            int left=anchored?Math.max(0,source.left-origin[0]):dp(8);
            int barHeight=anchored?Math.max(dp(42),Math.min(dp(48),source.height())):dp(48);
            int originalTop=anchored?Math.max(0,source.top-origin[1]+Math.max(0,(source.height()-barHeight)/2)):dp(18);
            int panelWidth=anchored?Math.min(width-left,source.width()):Math.max(1,width-2*dp(8));
            int spaceAbove=originalTop;
            int spaceBelow=Math.max(0,normalBottom-originalTop-barHeight);
            boolean opensUp=anchored && spaceAbove>spaceBelow;
            int gap=dp(3);
            int maxPanelHeight=Math.max(barHeight+gap,normalBottom/2);
            int visibleBarTop=Math.max(0,Math.min(originalTop,available-barHeight));
            // If the keyboard covers a low widget, move the bar just above it until typing ends.
            int free=opensUp?visibleBarTop:Math.max(0,available-visibleBarTop-barHeight);
            int resultsHeight=Math.min(Math.max(0,maxPanelHeight-barHeight-gap),Math.max(0,free-gap));
            int wanted=Math.max(1,Math.min(available,barHeight+gap+resultsHeight));
            int top=opensUp?Math.max(0,visibleBarTop-resultsHeight-gap):visibleBarTop;
            if(!authorized){
                // Login remains readable, independent of the search-panel direction.
                top=Math.max(0,Math.min(originalTop,available-Math.min(dp(300),available)));
                wanted=Math.max(1,Math.min(available-top,Math.max(dp(300),maxPanelHeight)));
            }
            boolean placeAbove=opensUp && authorized;
            View last=root.getChildAt(root.getChildCount()-1);
            View desiredLast=placeAbove?bar:resultsPanel;
            if(last!=desiredLast)root.bringChildToFront(desiredLast);
            int topGap=placeAbove?gap:0, bottomGap=placeAbove?0:gap;
            if(barParams.height!=barHeight||barParams.topMargin!=topGap||barParams.bottomMargin!=bottomGap){
                barParams.height=barHeight;barParams.topMargin=topGap;barParams.bottomMargin=bottomGap;
                bar.setLayoutParams(barParams);
            }
            FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)root.getLayoutParams();
            if(lp.width!=panelWidth||lp.height!=wanted||lp.leftMargin!=left||lp.topMargin!=top){
                lp.width=panelWidth;lp.height=wanted;lp.leftMargin=left;lp.topMargin=top;
                root.setLayoutParams(lp);
            }
        });
        setContentView(frame);
        sizeWindow();
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){search.setGravity(s.length()==0?Gravity.CENTER:Gravity.START|Gravity.CENTER_VERTICAL);applyQuery();}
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