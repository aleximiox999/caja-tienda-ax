package com.amphx.pendientes;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.text.*;
import android.view.WindowManager;
import android.widget.*;

public class EntryActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);
  if(!Api.hasSession(this)){startActivity(new Intent(this,MainActivity.class));finish();return;}
  int k=Api.kind(getIntent().getIntExtra("kind",0));setTitle(Api.LABELS[k]);
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(24,16,24,16);
  TextView title=new TextView(this);title.setText(Api.LABELS[k]);title.setTextSize(19);box.addView(title);
  EditText text=new EditText(this);text.setHint(k==0?"PRODUCTO":k==1?"COMPRA":"TAREA");text.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);text.setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(k==0?240:500)});box.addView(text);
  EditText qty=new EditText(this);qty.setHint("CANTIDAD");qty.setInputType(InputType.TYPE_CLASS_NUMBER);qty.setText("1");if(k==0)box.addView(qty);
  TextView status=new TextView(this);box.addView(status);Button save=new Button(this);save.setText("AÑADIR");box.addView(save);Button close=new Button(this);close.setText("CERRAR");box.addView(close);close.setOnClickListener(v->finish());
  setContentView(box);text.requestFocus();getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  save.setOnClickListener(v->{String value=text.getText().toString().trim();int n=1;try{if(k==0)n=Integer.parseInt(qty.getText().toString());}catch(Exception ex){status.setText("Cantidad inválida");return;}if(value.isEmpty()||n<1||n>100000){status.setText("Completa los campos");return;}final int count=n;try{LocalStore.add(this,k,value,count);text.setText("");qty.setText("1");status.setText("GUARDADO EN EL TELÉFONO · sincronización automática");PendingWidget.showLocalAll(this);PendingWidget.refresh(this);text.requestFocus();}catch(Exception ex){status.setText("No se guardó. Conservamos el texto; inténtalo de nuevo.");}});
 }
}
