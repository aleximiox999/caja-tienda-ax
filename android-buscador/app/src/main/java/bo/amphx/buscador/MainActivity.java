package bo.amphx.buscador;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String SEARCH_URL = "https://aleximiox999.github.io/caja-tienda-ax/buscar-precios.html";
    private WebView web;
    private EditText search;
    private boolean ready = false;
    private boolean keyboardRequested = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        DisplayMetrics dm = getResources().getDisplayMetrics();
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(Color.WHITE);
        search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("BUSCAR");
        search.setTextSize(18);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setSelectAllOnFocus(false);
        search.setContentDescription("Buscar productos");
        int pad = (int)(16 * dm.density);
        search.setPadding(pad, pad/2, pad, pad/2);
        container.addView(search, new LinearLayout.LayoutParams(-1, -2));
        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                ready = SEARCH_URL.equals(url);
                if (ready) {
                    view.evaluateJavascript("(function(){var b=document.getElementById('buscar');if(!b)return; b.removeAttribute('autofocus');b.tabIndex=-1;b.style.display='none';var row=b.parentElement;if(row)row.style.display='none';var l=document.querySelector('label[for=buscar]');if(l)l.style.display='none';})()", null);
                    applyQuery();
                }
            }
        });
        container.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(container);
        getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, (int)(dm.heightPixels * .82));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) { applyQuery(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        search.requestFocus();
        web.loadUrl(SEARCH_URL);
    }

    private void applyQuery() {
        if (!ready || web == null || search == null) return;
        String q = JSONObject.quote(search.getText().toString());
        web.evaluateJavascript("(function(){var b=document.getElementById('buscar');if(b){b.value="+q+";b.dispatchEvent(new Event('input',{bubbles:true}));}})()", null);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if(hasFocus && !keyboardRequested && search != null) {
            keyboardRequested = true;
            search.requestFocus();
            search.post(() -> {
                InputMethodManager ime=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
                if(ime!=null) ime.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
            });
        }
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        ready=false;
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }
}