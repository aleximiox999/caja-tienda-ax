package com.amphx.pendientes;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.text.TextUtils;
import org.json.*;

public final class NotesActivity extends Activity {
 private static final int INK=0xff203529, GREEN=0xff174531, PAPER=0xfff4f1e8;
 private int kind,folder;
 private String owner,focus;
 private boolean subscribed,grid,panel;
 private LinearLayout root,body;
 private TextView title,mode,status,add,undo;
 private final TextView[] tabs=new TextView[3];
 private AbsListView list;
 private JSONArray rows=new JSONArray();
 private final BroadcastReceiver changes=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){render(false);}};
 private final Runnable hideUndo=()->undo.setVisibility(View.GONE);
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color,int radius){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(radius));return b;}
 LinearLayout box(boolean vertical){
  LinearLayout l=new LinearLayout(this);l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;
 }
 TextView label(String value,int size,boolean bold){
  TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(INK);t.setGravity(Gravity.CENTER_VERTICAL);t.setIncludeFontPadding(false);
  if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
 }
 TextView control(LinearLayout host,String value,int size,int h,Runnable click){
  TextView t=label(value,size,true);t.setGravity(Gravity.CENTER);t.setMaxLines(1);
  t.setAutoSizeTextTypeUniformWithConfiguration(8,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  t.setOnClickListener(v->click.run());t.setFocusable(true);host.addView(t,new LinearLayout.LayoutParams(0,dp(h),1));return t;
 }
 @Override public void onCreate(Bundle saved){
  panel=getIntent().getBooleanExtra("panel",false);
  if(panel)setTheme(android.R.style.Theme_Material_Light_Dialog_NoActionBar);
  super.onCreate(saved);
  owner=LocalStore.owner(this);
  if(owner.isEmpty()||!Api.hasSession(this)){startActivity(new Intent(this,MainActivity.class));finish();return;}
  if(getIntent().hasExtra("owner")&&!owner.equals(getIntent().getStringExtra("owner"))){finish();return;}
  kind=TabPrefs.kind(getIntent().getIntExtra("kind",4));focus=getIntent().getStringExtra("row");
  if(kind==PendingWidget.NOTES&&"color".equals(getIntent().getStringExtra("command"))){
   if(NoteStore.find(this,focus)!=null)openColor(focus,true);
   finish();return;
  }
  if(saved!=null){kind=saved.getInt("kind");folder=saved.getInt("folder");focus=saved.getString("focus");}
  root=box(true);root.setBackground(bg(PAPER,panel?22:0));root.setPadding(dp(12),dp(10),dp(12),dp(10));setContentView(root);
  if(panel){
   Window w=getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setDimAmount(.20f);
   Rect r=getWindowManager().getCurrentWindowMetrics().getBounds();
   w.setLayout(Math.min(dp(580),r.width()-dp(12)),(int)(r.height()*.80f));setFinishOnTouchOutside(true);
  }else root.setOnApplyWindowInsetsListener((v,i)->{
   android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(bars.left+dp(12),bars.top+dp(8),bars.right+dp(12),bars.bottom+dp(8));return i;
  });
  LinearLayout top=box(false);root.addView(top);
  title=label("",22,true);top.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
  title.setOnClickListener(v->chooseKind());title.setContentDescription("Cambiar de lista");
  add=label("+",27,true);add.setGravity(Gravity.CENTER);add.setTextColor(Color.WHITE);add.setBackground(bg(GREEN,12));
  add.setContentDescription("Añadir");top.addView(add,new LinearLayout.LayoutParams(dp(46),dp(44)));add.setOnClickListener(v->edit(null));
  if(panel){TextView close=label("×",26,false);close.setGravity(Gravity.CENTER);close.setContentDescription("Cerrar");close.setOnClickListener(v->finish());top.addView(close,new LinearLayout.LayoutParams(dp(42),dp(46)));}
  LinearLayout strip=box(false);strip.setBackground(bg(0xffe8e4da,15));strip.setPadding(dp(3),dp(3),dp(3),dp(3));root.addView(strip);
  String[] names={"ACTIVAS","ARCHIVADAS","PAPELERA"};
  for(int i=0;i<3;i++){final int pos=i;tabs[i]=control(strip,names[i],12,40,()->{folder=pos;focus=null;render(true);});}
  LinearLayout controls=box(false);root.addView(controls);
  mode=control(controls,"",12,44,()->{TabPrefs.toggleGrid(this,kind);render(true);});
  control(controls,"↕  ORDENAR",12,44,()->startActivity(new Intent(this,SortActivity.class).putExtra("kind",kind)));
  control(controls,"↻  ACTUALIZAR",12,44,()->{PendingWidget.refresh(this);status.setText("Actualizando…");});
  status=label("",12,false);status.setPadding(dp(3),0,dp(3),dp(8));status.setTextColor(0xff40534a);root.addView(status);
  body=box(true);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  undo=label("",13,true);undo.setGravity(Gravity.CENTER);undo.setBackground(bg(GREEN,12));undo.setTextColor(Color.WHITE);undo.setVisibility(View.GONE);root.addView(undo,new LinearLayout.LayoutParams(-1,dp(48)));
  PendingWidget.refresh(this);
 }
 void chooseKind(){
  int[] order=TabPrefs.order(this);String[] options=new String[5];for(int i=0;i<5;i++)options[i]=TabPrefs.NAMES[order[i]];
  new AlertDialog.Builder(this).setItems(options,(d,i)->{kind=order[i];folder=0;focus=null;undo.setVisibility(View.GONE);render(true);}).show();
 }
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("kind",kind);out.putInt("folder",folder);out.putString("focus",focus);}
 @Override protected void onResume(){super.onResume();if(root==null)return;render(false);androidx.core.content.ContextCompat.registerReceiver(this,changes,new IntentFilter("com.amphx.pendientes.NOTES_CHANGED"),androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);subscribed=true;}
 @Override protected void onPause(){if(subscribed){unregisterReceiver(changes);subscribed=false;}super.onPause();}
 void edit(String id){
  Intent i=new Intent(this,kind==4?NoteEditorActivity.class:EntryActivity.class).putExtra("kind",kind).putExtra("owner",owner);
  if(id!=null)i.putExtra("row",id);startActivity(i);
 }
 void render(boolean reset){
  if(!owner.equals(LocalStore.owner(this))||!Api.hasSession(this)){finish();return;}
  int pos=0,y=0;
  if(!reset&&list!=null&&list.getChildCount()>0){pos=list.getFirstVisiblePosition();y=list.getChildAt(0).getTop();}
  grid=TabPrefs.grid(this,kind);mode.setText(grid?"☰  VER LISTA":"▦  VER PÓSITS");
  title.setText(TabPrefs.NAMES[kind]+"  ▾");add.setVisibility(folder==0?View.VISIBLE:View.INVISIBLE);
  for(int i=0;i<3;i++){tabs[i].setBackground(i==folder?bg(GREEN,12):null);tabs[i].setTextColor(i==folder?Color.WHITE:INK);tabs[i].setSelected(i==folder);}
  body.removeAllViews();list=null;
  rows=kind==4?NoteStore.view(this,folder):LocalStore.view(this,kind,folder);
  int pending=kind==4?NoteStore.waiting(this,owner):LocalStore.waiting(this,owner);
  status.setText(folder==2?"Se eliminan definitivamente después de 1 mes.":folder==1?"Sin vencimiento":pending>0?pending+" cambio(s) por sincronizar":kind==4?NoteStore.localStatus(this):LocalStore.pendingCount(rows)+" pendientes");
  if(rows.length()==0){
   TextView empty=label(folder==2?"Papelera vacía":folder==1?"Sin elementos archivados":"Tocá + para empezar",15,false);
   empty.setGravity(Gravity.CENTER);body.addView(empty,new LinearLayout.LayoutParams(-1,-1));return;
  }
  if(grid){GridView g=new GridView(this);g.setNumColumns(2);g.setHorizontalSpacing(dp(7));g.setVerticalSpacing(dp(7));list=g;}
  else{ListView l=new ListView(this);l.setDivider(new ColorDrawable(Color.TRANSPARENT));l.setDividerHeight(dp(7));list=l;}
  list.setSelector(new ColorDrawable(Color.TRANSPARENT));list.setVerticalScrollBarEnabled(false);
  list.setAdapter(new BaseAdapter(){
   public int getCount(){return rows.length();}
   public JSONObject getItem(int i){return rows.optJSONObject(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View recycled,ViewGroup parent){return card(getItem(i));}
  });
  body.addView(list,new LinearLayout.LayoutParams(-1,-1));
  if(focus!=null){for(int i=0;i<rows.length();i++)if(focus.equals(rows.optJSONObject(i).optString("id"))){pos=i;y=0;break;}focus=null;}
  list.setSelectionFromTop(Math.min(pos,rows.length()-1),y);
 }
 void openColor(String id,boolean note){
  Intent intent=new Intent(this,ColorActivity.class).putExtra("kind",kind).putExtra("row",id).putExtra("owner",owner);
  if(note)intent.putExtra("target","saved_note");
  startActivity(intent);
 }
 View card(JSONObject r){
  String id=r.optString("id");boolean note=kind==4,done=!note&&LocalStore.completed(r);
  int color=note?NoteStore.color(r):LocalStore.taskColor(this,kind,id,done);
  int fg=Color.luminance(color)<.179?Color.WHITE:0xff202820;
  LinearLayout card=box(true);card.setBackground(bg(color,13));card.setPadding(dp(9),dp(8),dp(9),dp(8));
  card.setMinimumHeight(dp(grid?(folder==2?192:158):74));
  LinearLayout line=box(false);card.addView(line);
  if(!note&&folder==0){
   TextView check=label(done?"●":"○",25,false);check.setTextColor(fg);check.setGravity(Gravity.CENTER);
   check.setContentDescription((done?"Recuperar ":"Completar ")+r.optString("producto"));
   line.addView(check,new LinearLayout.LayoutParams(dp(grid?32:42),dp(48)));
   check.setOnClickListener(v->{try{
    LocalStore.setDone(this,kind,id,!done);if(!done)TaskAlarm.cancel(this,TaskAlarm.key(owner,kind,id));
    PendingWidget.showLocalAll(this);PendingWidget.refresh(this);render(false);
   }catch(Exception e){status.setText("No se pudo guardar el cambio");}});
  }
  LinearLayout words=box(true);line.addView(words,new LinearLayout.LayoutParams(0,-2,1));
  String heading=note?(NoteStore.pinned(this,r)?"📌 ":"")+NoteStore.title(r):r.optString("producto")+(kind==0?"  × "+r.optString("cantidad"):"");
  TextView name=label(heading,grid?14:16,true);name.setTextColor(fg);name.setMaxLines(grid?2:4);name.setEllipsize(TextUtils.TruncateAt.END);words.addView(name);
  if(done)name.setPaintFlags(name.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);
  if(note&&!NoteStore.body(r).isEmpty()){
   TextView text=label(NoteStore.body(r),14,false);text.setTextColor(fg);text.setMaxLines(grid?(folder==0?3:2):7);text.setEllipsize(TextUtils.TruncateAt.END);text.setPadding(0,dp(4),0,0);words.addView(text);
  }
  String date=note?NoteStore.date(r):LocalStore.date(r);
  if(folder==2)try{date="Se elimina el "+RowState.deadline(r.getString(RowState.DELETED));}catch(Exception ignored){date="En papelera";}
  TextView stamp=label(date,11,false);stamp.setTextColor(fg);stamp.setPadding(0,dp(6),0,0);words.addView(stamp);
  if(folder==0){
   TextView dot=label("◉",22,false);dot.setGravity(Gravity.CENTER);dot.setTextColor(fg);
   dot.setContentDescription("Cambiar color de "+heading);
   dot.setOnClickListener(v->openColor(id,note));
   LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(44),dp(44));
   size.gravity=grid?Gravity.END:Gravity.CENTER_VERTICAL;
   (grid?card:line).addView(dot,size);
  }
  int from=folder;
  if(from!=0){
   TextView restore=label(from==2?"↶  RESTAURAR":"↶  DESARCHIVAR",12,true);restore.setTextColor(fg);restore.setGravity(Gravity.CENTER);
   card.addView(restore,new LinearLayout.LayoutParams(-1,dp(44)));restore.setOnClickListener(v->move(r,from,from==2&&!r.isNull(RowState.ARCHIVED)?1:0));
  }
  card.setOnClickListener(v->{
   if(from==0&&!done)edit(id);
   else new AlertDialog.Builder(this).setTitle(heading).setMessage(note?NoteStore.body(r):LocalStore.date(r)).setPositiveButton("CERRAR",null).show();
  });
  if(from!=2)card.setOnLongClickListener(v->{
   String[] choices=note||from!=0||done?new String[]{from==0?"Archivar":"Desarchivar","Enviar a la papelera"}:new String[]{"Archivar","Enviar a la papelera","Color","Alarma"};
   new AlertDialog.Builder(this).setTitle(heading).setItems(choices,(d,i)->{
    if(i<2)move(r,from,i==0?1-from:2);
    else startActivity(new Intent(this,i==2?ColorActivity.class:AlarmActivity.class).putExtra("kind",kind).putExtra("row",id).putExtra("owner",owner));
   }).show();return true;
  });
  return new SwipeRow(this,card,from,to->move(r,from,to));
 }
 void move(JSONObject r,int from,int to){
  try{
   Folders.move(this,owner,kind,r,from,to);
   JSONObject moved=new JSONObject(r.toString());
   if(to==2)moved.put(RowState.DELETED,java.time.Instant.now().toString());else moved.remove(RowState.DELETED);
   if(to==1)moved.put(RowState.ARCHIVED,java.time.Instant.now().toString());else if(to==0)moved.remove(RowState.ARCHIVED);
   render(false);undo.removeCallbacks(hideUndo);
   undo.setText((to==2?"En papelera":from==2?"Restaurado":to==1?"Archivado":"Desarchivado")+"       DESHACER");
   undo.setVisibility(View.VISIBLE);undo.postDelayed(hideUndo,5500);
   undo.setOnClickListener(v->{try{
    Folders.move(this,owner,kind,moved,to,from);render(false);undo.setVisibility(View.GONE);
   }catch(Exception e){status.setText("No se pudo deshacer");}});
  }catch(Exception e){render(false);status.setText("No se pudo mover. Actualizá la lista.");}
 }
}
