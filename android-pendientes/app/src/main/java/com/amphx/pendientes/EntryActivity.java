package com.amphx.pendientes;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import java.util.ArrayList;
import java.util.Locale;
import android.text.*;
import android.view.WindowManager;
import android.widget.*;

public class EntryActivity extends Activity {
 private static final int VOICE=501;
 private EditText text;
 private TextView status;
 private int kind; private String editId; private boolean submitting;
 @Override public void onCreate(Bundle b){super.onCreate(b);
  if(!Api.hasSession(this)){startActivity(new Intent(this,MainActivity.class));finish();return;}
  int k=Api.kind(getIntent().getIntExtra("kind",0));kind=k;editId=getIntent().getStringExtra("row");setTitle(Api.LABELS[k]);
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(24,16,24,16);
  TextView title=new TextView(this);title.setText(Api.LABELS[k]);title.setTextSize(19);box.addView(title);
  text=new EditText(this);text.setHint(k==0?"PRODUCTO Y CANTIDAD":k==2?"TAREA":"COMPRA");if(k==0)text.setSingleLine(true);text.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);text.setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(k==0?270:500)});box.addView(text);
  if(editId!=null){org.json.JSONObject row=LocalStore.find(this,k,editId);if(row==null||LocalStore.completed(row)){finish();return;}text.setText(k==0?row.optString("producto")+" X "+row.optInt("cantidad",1):row.optString("producto"));}
  status=new TextView(this);box.addView(status);if(k==0){text.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){preview();}public void afterTextChanged(Editable e){}});preview();}Button mic=new Button(this);mic.setText("DICTAR");box.addView(mic);mic.setOnClickListener(v->startVoice());Button save=new Button(this);save.setText(editId==null?"AÑADIR":"GUARDAR");box.addView(save);Button close=new Button(this);close.setText("CERRAR");box.addView(close);close.setOnClickListener(v->finish());
  setContentView(box);text.requestFocus();getWindow().setSoftInputMode(getIntent().getBooleanExtra("voice",false)?WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN:WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  save.setOnClickListener(v->submit());if(k==0){text.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);text.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE||(event!=null&&event.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER&&event.getAction()==android.view.KeyEvent.ACTION_DOWN)){submit();return true;}return false;});}
  if(getIntent().getBooleanExtra("voice",false)&&b==null)text.post(()->startVoice());
 }
 private void preview(){
  if(kind!=0||status==null)return;
  String raw=text.getText().toString();
  if(raw.trim().isEmpty()){status.setText("EJ.: COCA-COLA 2 LT X 4");return;}
  try{ReplenishmentEntry r=ReplenishmentEntry.parse(raw,true);status.setText(r.product+" × "+r.quantity);}
  catch(IllegalArgumentException e){status.setText(e.getMessage());}
 }
 private void submit(){
  if(submitting)return;
  String value=text.getText().toString().trim();int n=1;
  try{if(kind==0){ReplenishmentEntry r=ReplenishmentEntry.parse(value,true);value=r.product;n=r.quantity;}else if(value.isEmpty())throw new IllegalArgumentException("COMPLETA EL CAMPO");}
  catch(IllegalArgumentException e){status.setText(e.getMessage());return;}
  submitting=true;
  try{if(editId==null)LocalStore.add(this,kind,value,n);else LocalStore.edit(this,kind,editId,value,n);PendingWidget.showLocalAll(this);PendingWidget.refresh(this);finish();}
  catch(Exception e){submitting=false;status.setText("No se guardó. Conservamos el texto; inténtalo de nuevo.");}
 }
 private void startVoice(){
  Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"es-BO").putExtra(RecognizerIntent.EXTRA_PROMPT,Api.LABELS[kind]);
  try{startActivityForResult(i,VOICE);}catch(android.content.ActivityNotFoundException ex){status.setText("No hay un servicio de dictado disponible. Puedes escribir.");}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=VOICE||result!=RESULT_OK||data==null)return;
  ArrayList<String> phrases=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
  if(phrases==null||phrases.isEmpty())return;
  String spoken=phrases.get(0).trim().toUpperCase(Locale.ROOT);
  if(spoken.isEmpty())return;
  if(kind==0){
   try{ReplenishmentEntry r=ReplenishmentEntry.parse(spoken,false);text.setText(r.product+" X "+r.quantity);text.setSelection(text.length());preview();}
   catch(IllegalArgumentException e){text.setText(spoken);text.setSelection(text.length());status.setText(e.getMessage());}
  }else{text.setText(spoken);text.setSelection(text.length());status.setText("Revisa el dictado antes de añadir.");}
 }
}
