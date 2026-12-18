package com.amphx.pendientes;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
public final class OrganizeActivity extends Activity {
 LinearLayout box; int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);if(!Api.hasSession(this)){finish();return;}box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setOnApplyWindowInsetsListener((view,insets)->{
  android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
  view.setPadding(bars.left+dp(15),bars.top+dp(15),bars.right+dp(15),bars.bottom+dp(15));return insets;
 });ScrollView scroll=new ScrollView(this);scroll.addView(box);setContentView(scroll);draw();}
 @Override protected void onResume(){super.onResume();if(box!=null)draw();}
 Button button(String s,java.lang.Runnable r){Button b=new Button(this);b.setText(s);b.setMinWidth(dp(38));b.setMinimumWidth(dp(38));b.setPadding(dp(7),0,dp(7),0);b.setOnClickListener(v->r.run());return b;}
 void draw(){box.removeAllViews();TextView title=new TextView(this);title.setText("ORGANIZAR PESTAÑAS");title.setTextSize(20);title.setTypeface(null,android.graphics.Typeface.BOLD);box.addView(title);
  TextView hint=new TextView(this);hint.setText("Arrastra una pestaña o usa las flechas. Toca el color para cambiarlo.");box.addView(hint);int[] order=TabPrefs.order(this);
  for(int j=0;j<5;j++){final int pos=j,k=order[j];LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(5),0,dp(5));box.addView(row,new LinearLayout.LayoutParams(-1,-2));
   TextView handle=new TextView(this);handle.setText("⠿");handle.setTextSize(25);handle.setGravity(Gravity.CENTER);row.addView(handle,new LinearLayout.LayoutParams(dp(32),dp(44)));
   handle.setOnLongClickListener(v->{v.startDragAndDrop(ClipData.newPlainText("tab",String.valueOf(pos)),new View.DragShadowBuilder(row),pos,0);return true;});
   row.setOnDragListener((v,event)->{switch(event.getAction()){case DragEvent.ACTION_DRAG_STARTED:return event.getLocalState() instanceof Integer;case DragEvent.ACTION_DROP:TabPrefs.move(this,(Integer)event.getLocalState(),pos);draw();return true;default:return true;}});
   TextView name=new TextView(this);name.setText(TabPrefs.NAMES[k]);name.setTextSize(15);name.setTypeface(null,android.graphics.Typeface.BOLD);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
   Button up=button("↑",()->{TabPrefs.move(this,pos,pos-1);draw();});up.setEnabled(pos>0);row.addView(up,new LinearLayout.LayoutParams(dp(42),dp(44)));
   Button down=button("↓",()->{TabPrefs.move(this,pos,pos+1);draw();});down.setEnabled(pos<4);row.addView(down,new LinearLayout.LayoutParams(dp(42),dp(44)));
   TextView swatch=new TextView(this);swatch.setText("◉");swatch.setTextSize(22);swatch.setGravity(Gravity.CENTER);Integer color=TabPrefs.color(this,k);if(color!=null){swatch.setBackgroundColor(color);swatch.setTextColor(TabPrefs.foreground(color));}swatch.setContentDescription("Color de "+TabPrefs.NAMES[k]);row.addView(swatch,new LinearLayout.LayoutParams(dp(44),dp(44)));swatch.setOnClickListener(v->startActivity(new Intent(this,ColorActivity.class).putExtra("target","tab").putExtra("kind",k).putExtra("owner",LocalStore.owner(this))));
  }
  box.addView(button("LISTO",this::finish));
 }
}
