package com.amphx.pendientes;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class NoteEditorActivity extends Activity {
 private static final int VOICE=601;
 private String owner,id; private int picked=NoteStore.DEFAULT_COLOR;
 private EditText title,body; private TextView preview,status; private LinearLayout paper;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);owner=NoteStore.owner(this);id=getIntent().getStringExtra("row");
  if(!Api.hasSession(this)||owner.isEmpty()){startActivity(new Intent(this,MainActivity.class));finish();return;}
  if(getIntent().hasExtra("owner")&&!owner.equals(getIntent().getStringExtra("owner"))){finish();return;}
  org.json.JSONObject old=id==null?null:NoteStore.find(this,id);
  if(id!=null&&old==null){finish();return;}
  if(id!=null)picked=NoteStore.color(this,id);
  if(state!=null)picked=state.getInt("color",picked);
  setTitle(id==null?"NUEVA NOTA":"EDITAR NOTA");
  ScrollView scroll=new ScrollView(this);LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(14),dp(16),dp(14));box.setBackgroundColor(0xFFF4F1E8);scroll.addView(box);setContentView(scroll);
  TextView heading=new TextView(this);heading.setText(id==null?"NUEVA NOTA":"EDITAR NOTA");heading.setTextColor(0xFF203529);heading.setTextSize(20);heading.setTypeface(null,Typeface.BOLD);box.addView(heading);
  paper=new LinearLayout(this);paper.setOrientation(LinearLayout.VERTICAL);paper.setPadding(dp(12),dp(12),dp(12),dp(12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);box.addView(paper,lp);
  title=new EditText(this);title.setId(R.id.note_edit_title);title.setSingleLine(true);title.setHint("TÍTULO");title.setTextSize(19);title.setTypeface(null,Typeface.BOLD);
  title.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);title.setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(2000)});paper.addView(title);
  body=new EditText(this);body.setId(R.id.note_edit_body);body.setHint("ESCRIBE TU NOTA…");body.setTextSize(16);body.setMinLines(5);body.setGravity(Gravity.TOP|Gravity.START);body.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);body.setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(2000)});paper.addView(body,new LinearLayout.LayoutParams(-1,-2));
  if(old!=null){title.setText(NoteStore.title(old));body.setText(NoteStore.body(old));}
  preview=new TextView(this);preview.setText("COLOR");preview.setTextSize(12);preview.setTextColor(0xFF40534A);preview.setPadding(0,dp(14),0,dp(5));box.addView(preview);
  for(int i=0;i<2;i++){LinearLayout colors=new LinearLayout(this);colors.setOrientation(LinearLayout.HORIZONTAL);box.addView(colors);
   for(int j=0;j<6;j++){int color=NoteStore.COLORS[i*6+j];TextView swatch=new TextView(this);swatch.setContentDescription("Seleccionar color "+(i*6+j+1));swatch.setBackground(background(color,dp(6)));LinearLayout.LayoutParams c=new LinearLayout.LayoutParams(0,dp(42),1);c.setMargins(dp(3),dp(3),dp(3),dp(3));colors.addView(swatch,c);swatch.setOnClickListener(v->{picked=color;applyColor();});}}
  Button custom=new Button(this);custom.setText("COLOR PERSONALIZADO");box.addView(custom);custom.setOnClickListener(v->customColor());
  status=new TextView(this);status.setTextColor(0xFFA12A21);box.addView(status);
  LinearLayout controls=new LinearLayout(this);box.addView(controls);Button mic=new Button(this);mic.setText("DICTAR");controls.addView(mic,new LinearLayout.LayoutParams(0,-2,1));mic.setOnClickListener(v->startVoice());
  Button save=new Button(this);save.setText("GUARDAR");controls.addView(save,new LinearLayout.LayoutParams(0,-2,1));save.setOnClickListener(v->save());
  if(id!=null){Button delete=new Button(this);delete.setText("ELIMINAR NOTA");box.addView(delete);delete.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("ELIMINAR NOTA").setMessage("¿Eliminar esta nota y sus elementos asociados de forma permanente?").setNegativeButton("CANCELAR",null).setPositiveButton("ELIMINAR",(d,w)->remove()).show());}
  Button close=new Button(this);close.setText("CANCELAR");box.addView(close);close.setOnClickListener(v->finish());
  applyColor();title.requestFocus();
  if(state==null&&getIntent().getBooleanExtra("voice",false))body.post(this::startVoice);
 }
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable background(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
 void applyColor(){paper.setBackground(background(picked,dp(9)));int fg=Color.luminance(picked)<0.179?Color.WHITE:0xFF202820;title.setTextColor(fg);body.setTextColor(fg);title.setHintTextColor(fg);body.setHintTextColor(fg);}
 void customColor(){
  final float[] h={0f,0.4f,1f};Color.colorToHSV(picked,h);LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(20),dp(10),dp(20),dp(6));
  TextView sample=new TextView(this);sample.setText("VISTA PREVIA");sample.setGravity(Gravity.CENTER);content.addView(sample,new LinearLayout.LayoutParams(-1,dp(65)));
  Runnable update=()->{int col=Color.HSVToColor(h);sample.setBackgroundColor(col);sample.setTextColor(Color.luminance(col)<0.179?Color.WHITE:Color.BLACK);};
  for(int k=0;k<3;k++){final int index=k;TextView l=new TextView(this);l.setText(new String[]{"TONO","SATURACIÓN","LUMINOSIDAD"}[k]);content.addView(l);SeekBar seek=new SeekBar(this);seek.setMax(k==0?359:100);seek.setProgress(Math.round(k==0?h[k]:h[k]*100));content.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){h[index]=index==0?p:p/100f;update.run();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});}
  update.run();new AlertDialog.Builder(this).setTitle("COLOR PERSONALIZADO").setView(content).setNegativeButton("CANCELAR",null).setPositiveButton("APLICAR",(d,w)->{picked=Color.HSVToColor(h);applyColor();}).show();
 }
 void save(){try{NoteStore.save(this,owner,id,title.getText().toString(),body.getText().toString(),picked);PendingWidget.showLocalAll(this);PendingWidget.refresh(this);finish();}catch(Exception e){status.setText(e.getMessage()==null?"No se guardó la nota":e.getMessage());}}
 void remove(){try{NoteStore.delete(this,owner,id);PendingWidget.showLocalAll(this);PendingWidget.refresh(this);finish();}catch(Exception e){status.setText("No se pudo eliminar la nota");}}
 void startVoice(){try{startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"es-BO").putExtra(RecognizerIntent.EXTRA_PROMPT,"DICTAR NOTA"),VOICE);}catch(ActivityNotFoundException e){status.setText("Dictado no disponible");}}
 @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==VOICE&&res==RESULT_OK&&data!=null){ArrayList<String> p=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(p!=null&&!p.isEmpty()){if(title.length()==0)title.setText(p.get(0).toUpperCase(Locale.ROOT));else{if(body.length()>0)body.append("\n");body.append(p.get(0).toUpperCase(Locale.ROOT));}body.requestFocus();body.setSelection(body.length());}}}
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("color",picked);}
}
