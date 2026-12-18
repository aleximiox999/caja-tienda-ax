package com.amphx.pendientes;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;

public final class NotesActivity extends Activity {
 private LinearLayout content;private Button mode;private TextView status;private boolean subscribed;
 private final BroadcastReceiver changes=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){if(content!=null)render();}};
 @Override public void onCreate(Bundle state){super.onCreate(state);
  if(!Api.hasSession(this)){startActivity(new Intent(this,MainActivity.class));finish();return;}
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xFFF4F1E8);root.setOnApplyWindowInsetsListener((view,insets)->{
  android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
  view.setPadding(bars.left+dp(12),bars.top+dp(8),bars.right+dp(12),bars.bottom+dp(8));return insets;
 });
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);root.addView(top);
  TextView title=new TextView(this);title.setText("NOTAS");title.setTextSize(23);title.setTypeface(null,Typeface.BOLD);title.setTextColor(0xFF203529);top.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
  Button add=new Button(this);add.setText("+");add.setContentDescription("Nueva nota");top.addView(add,new LinearLayout.LayoutParams(dp(56),dp(48)));add.setOnClickListener(v->edit(null)); 
  LinearLayout controls=new LinearLayout(this);root.addView(controls);
  mode=new Button(this);controls.addView(mode,new LinearLayout.LayoutParams(0,-2,1));mode.setOnClickListener(v->{NoteStore.setGrid(this,!NoteStore.grid(this));PendingWidget.showLocalAll(this);render();});
  Button sort=new Button(this);sort.setText("ORDENAR");controls.addView(sort,new LinearLayout.LayoutParams(0,-2,1));sort.setOnClickListener(v->startActivity(new Intent(this,SortActivity.class).putExtra("kind",4)));
  Button reload=new Button(this);reload.setText("ACTUALIZAR");controls.addView(reload,new LinearLayout.LayoutParams(0,-2,1));reload.setOnClickListener(v->{PendingWidget.refresh(this);render();});
  status=new TextView(this);status.setTextColor(0xFF40534A);root.addView(status);
  ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);
  setContentView(root);PendingWidget.refresh(this);
 }
 @Override protected void onResume(){super.onResume();if(content!=null){render();androidx.core.content.ContextCompat.registerReceiver(this,changes,new IntentFilter("com.amphx.pendientes.NOTES_CHANGED"),androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);subscribed=true;}}
 @Override protected void onPause(){if(subscribed){unregisterReceiver(changes);subscribed=false;}super.onPause();}
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void edit(String id){Intent i=new Intent(this,NoteEditorActivity.class).putExtra("owner",NoteStore.owner(this));if(id!=null)i.putExtra("row",id);startActivity(i);}
 void render(){
  content.removeAllViews();boolean grid=NoteStore.grid(this);mode.setText(grid?"VER LISTA":"VER PÓSITS");status.setText(NoteStore.localStatus(this));JSONArray rows=NoteStore.view(this);
  if(rows.length()==0){TextView empty=new TextView(this);empty.setText("Sin notas. Tocá + para crear una.");empty.setPadding(dp(10),dp(16),dp(10),0);content.addView(empty);return;}
  LinearLayout pair=null;
  for(int n=0;n<rows.length();n++){JSONObject r=rows.optJSONObject(n);if(r==null)continue;String id=r.optString("id");int color=NoteStore.color(r),fg=Color.luminance(color)<0.179?Color.WHITE:0xFF202820;
   LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(10),dp(12),dp(10));GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(8));card.setBackground(bg);card.setOnClickListener(v->edit(id));card.setContentDescription("Editar nota "+(NoteStore.pinned(this,r)?"📌 ":grid?"📍 ":"")+NoteStore.title(r));
   TextView name=new TextView(this);name.setText((NoteStore.pinned(this,r)?"📌 ":grid?"📍 ":"")+NoteStore.title(r));name.setTextSize(16);name.setTypeface(null,Typeface.BOLD);name.setTextColor(fg);name.setMaxLines(grid?2:4);name.setEllipsize(android.text.TextUtils.TruncateAt.END);card.addView(name);
   TextView text=new TextView(this);text.setText(NoteStore.body(r));text.setTextSize(14);text.setTextColor(fg);text.setMaxLines(grid?5:7);text.setEllipsize(android.text.TextUtils.TruncateAt.END);card.addView(text,new LinearLayout.LayoutParams(-1,grid?0:-2,grid?1:0));
   TextView date=new TextView(this);date.setText(NoteStore.date(r));date.setTextSize(11);date.setTextColor(fg);card.addView(date);
   if(grid){if(n%2==0){pair=new LinearLayout(this);content.addView(pair);}int width=(getResources().getDisplayMetrics().widthPixels-dp(40))/2;LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Math.max(dp(136),width),1);p.setMargins(dp(4),dp(4),dp(4),dp(4));pair.addView(card,p);if(n==rows.length()-1&&n%2==0)pair.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));}
   else{LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(dp(4),dp(3),dp(4),dp(3));content.addView(card,p);}
  }
 }
}

