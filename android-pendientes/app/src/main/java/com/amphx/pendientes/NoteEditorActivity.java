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
 String owner,id; private int picked=NoteStore.DEFAULT_COLOR;
 EditText title,body; TextView preview,status; Creative art; boolean dirty,closed; private LinearLayout paper;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);owner=NoteStore.owner(this);id=getIntent().getStringExtra("row");
  if(!Api.hasSession(this)||owner.isEmpty()){startActivity(new Intent(this,MainActivity.class));finish();return;}
  if(getIntent().hasExtra("owner")&&!owner.equals(getIntent().getStringExtra("owner"))){finish();return;}
  org.json.JSONObject old=id==null?null:NoteStore.find(this,id);
  if(id!=null&&old==null){finish();return;}
  if(state!=null&&state.containsKey("row")){id=state.getString("row");old=NoteStore.find(this,id);}if(id!=null)picked=NoteStore.color(this,id);
  if(state!=null)picked=state.getInt("color",picked);
  setTitle(id==null?"NUEVA NOTA":"EDITAR NOTA");
  ScrollView scroll=new ScrollView(this);LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setOnApplyWindowInsetsListener((view,insets)->{
  android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
  view.setPadding(bars.left+dp(16),bars.top+dp(14),bars.right+dp(16),bars.bottom+dp(14));return insets;
 });box.setBackgroundColor(0xFFF4F1E8);scroll.addView(box);setContentView(scroll);
  TextView heading=new TextView(this);heading.setText(id==null?"NUEVA NOTA":"EDITAR NOTA");heading.setTextColor(0xFF203529);heading.setTextSize(20);heading.setTypeface(null,Typeface.BOLD);box.addView(heading);
  paper=new LinearLayout(this);paper.setOrientation(LinearLayout.VERTICAL);paper.setPadding(dp(12),dp(12),dp(12),dp(12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);box.addView(paper,lp);
  title=new EditText(this);title.setId(R.id.note_edit_title);title.setSingleLine(true);title.setHint("TÍTULO");title.setTextSize(19);title.setTypeface(null,Typeface.BOLD);
  title.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);title.setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(2000)});paper.addView(title);
  body=new EditText(this);body.setId(R.id.note_edit_body);body.setHint("ESCRIBE TU NOTA…");body.setTextSize(16);body.setMinLines(5);body.setGravity(Gravity.TOP|Gravity.START);body.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);body.setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(2000)});paper.addView(body,new LinearLayout.LayoutParams(-1,-2));
  if(old!=null){title.setText(NoteStore.title(old));body.setText(NoteStore.body(old));}
  art=new Creative(this,box);
  Button custom=new Button(this);custom.setText("🎨 COLOR DE LA NOTA");box.addView(custom);custom.setOnClickListener(v->choose(602));
  status=new TextView(this);status.setTextColor(0xFFA12A21);box.addView(status);
  LinearLayout controls=new LinearLayout(this);box.addView(controls);Button mic=new Button(this);mic.setText("DICTAR");controls.addView(mic,new LinearLayout.LayoutParams(0,-2,1));mic.setOnClickListener(v->startVoice());
  Button save=new Button(this);save.setText("GUARDAR");controls.addView(save,new LinearLayout.LayoutParams(0,-2,1));save.setOnClickListener(v->save());
  if(id!=null){Button delete=new Button(this);delete.setText("ELIMINAR NOTA");box.addView(delete);delete.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("ELIMINAR NOTA").setMessage("¿Eliminar esta nota y sus elementos asociados de forma permanente?").setNegativeButton("CANCELAR",null).setPositiveButton("ELIMINAR",(d,w)->remove()).show());}
  Button close=new Button(this);close.setText("CERRAR");box.addView(close);close.setOnClickListener(v->onBackPressed());
  TextWatcher listener=new TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){}public void afterTextChanged(Editable e){changed();}};
  title.addTextChangedListener(listener);body.addTextChangedListener(listener);
  TextView hint=new TextView(this);hint.setText("Desliza las herramientas para ver más. Selecciona texto para darle formato. Las imágenes, el formato y las chinchetas se guardan en este dispositivo.");box.addView(hint);
  applyColor();title.requestFocus();
  if(state==null&&getIntent().getBooleanExtra("voice",false))body.post(this::startVoice);
 }
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable background(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
 void applyColor(){paper.setBackground(background(picked,dp(9)));int fg=Color.luminance(picked)<0.179?Color.WHITE:0xFF202820;title.setTextColor(fg);body.setTextColor(fg);title.setHintTextColor(fg);body.setHintTextColor(fg);}
 void choose(int request){startActivityForResult(new Intent(this,ColorActivity.class).putExtra("target","note").putExtra("owner",owner).putExtra("color",picked),request);}
 final Runnable auto=()->{if(dirty&&!closed&&!title.getText().toString().trim().isEmpty())write();};
 void changed(){dirty=true;body.removeCallbacks(auto);body.postDelayed(auto,1000);status.setText("Editando…");}
 boolean write(){try{
  body.removeCallbacks(auto);
  id=NoteStore.save(this,owner,id,title.getText().toString(),body.getText().toString(),picked);
  getIntent().putExtra("row",id);art.save();dirty=false;status.setText("Guardado en este dispositivo");
  PendingWidget.showLocalAll(this);PendingWidget.refresh(this);return true;
 }catch(Exception e){status.setText(e.getMessage()==null?"No se guardó la nota":e.getMessage());return false;}}
 void save(){if(write()){closed=true;finish();}}
 @Override public void onBackPressed(){if(!dirty||write()){closed=true;finish();}else new AlertDialog.Builder(this).setMessage("No se pudo guardar. ¿Descartar los cambios sin guardar?").setNegativeButton("VOLVER",null).setPositiveButton("DESCARTAR",(d,w)->{closed=true;finish();}).show();}
 @Override protected void onPause(){if(body!=null){body.removeCallbacks(auto);auto.run();}super.onPause();}
 void remove(){try{NoteStore.delete(this,owner,id);closed=true;body.removeCallbacks(auto);TabPrefs.prefs(this).edit().remove("pin"+id).remove("art"+id).apply();PendingWidget.showLocalAll(this);PendingWidget.refresh(this);finish();}catch(Exception e){status.setText("No se pudo eliminar la nota");}}
 void startVoice(){try{startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"es-BO").putExtra(RecognizerIntent.EXTRA_PROMPT,"DICTAR NOTA"),VOICE);}catch(ActivityNotFoundException e){status.setText("Dictado no disponible");}}
 @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(res==RESULT_OK&&data!=null){
 if(req==602){picked=data.getIntExtra("color",picked);applyColor();changed();}
 if(req==603&&data.getData()!=null)art.photo(data.getData());
 if(req==604)art.apply(new android.text.style.ForegroundColorSpan(data.getIntExtra("color",Color.BLACK)));
 }if(req==VOICE&&res==RESULT_OK&&data!=null){ArrayList<String> p=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(p!=null&&!p.isEmpty()){if(title.length()==0)title.setText(p.get(0).toUpperCase(Locale.ROOT));else{if(body.length()>0)body.append("\n");body.append(p.get(0).toUpperCase(Locale.ROOT));}body.requestFocus();body.setSelection(body.length());}}}
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("color",picked);if(id!=null)out.putString("row",id);}
}

