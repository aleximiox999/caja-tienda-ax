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
 private EditText text,qty;
 private TextView status;
 private int kind; private String editId;
 @Override public void onCreate(Bundle b){super.onCreate(b);
  if(!Api.hasSession(this)){startActivity(new Intent(this,MainActivity.class));finish();return;}
  int k=Api.kind(getIntent().getIntExtra("kind",0));kind=k;editId=getIntent().getStringExtra("row");setTitle(Api.LABELS[k]);
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(24,16,24,16);
  TextView title=new TextView(this);title.setText(Api.LABELS[k]);title.setTextSize(19);box.addView(title);
  text=new EditText(this);text.setHint(k==0?"PRODUCTO":k==2?"TAREA":"COMPRA");text.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);text.setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(k==0?240:500)});box.addView(text);
  qty=new EditText(this);qty.setHint("CANTIDAD");qty.setInputType(InputType.TYPE_CLASS_NUMBER);qty.setText("1");if(k==0)box.addView(qty);
  if(editId!=null){org.json.JSONObject row=LocalStore.find(this,k,editId);if(row==null||LocalStore.completed(row)){finish();return;}text.setText(row.optString("producto"));qty.setText(row.optString("cantidad","1"));}
  status=new TextView(this);box.addView(status);Button mic=new Button(this);mic.setText("DICTAR");box.addView(mic);mic.setOnClickListener(v->startVoice());Button save=new Button(this);save.setText(editId==null?"AÑADIR":"GUARDAR");box.addView(save);Button close=new Button(this);close.setText("CERRAR");box.addView(close);close.setOnClickListener(v->finish());
  setContentView(box);text.requestFocus();getWindow().setSoftInputMode(getIntent().getBooleanExtra("voice",false)?WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN:WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  save.setOnClickListener(v->{String value=text.getText().toString().trim();int n=1;try{if(k==0)n=Integer.parseInt(qty.getText().toString());}catch(Exception ex){status.setText("Cantidad inválida");return;}if(value.isEmpty()||n<1||n>100000){status.setText("Completa los campos");return;}final int count=n;try{if(editId==null)LocalStore.add(this,k,value,count);else LocalStore.edit(this,k,editId,value,count);PendingWidget.showLocalAll(this);PendingWidget.refresh(this);finish();}catch(Exception ex){status.setText("No se guardó. Conservamos el texto; inténtalo de nuevo.");}});
  if(getIntent().getBooleanExtra("voice",false)&&b==null)text.post(()->startVoice());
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
  text.setText(spoken);text.setSelection(text.length());
  status.setText("Revisa el dictado"+(kind==0?" y la cantidad":"")+" antes de añadir.");
 }
}
