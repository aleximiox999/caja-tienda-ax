package com.amphx.pendientes;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;

public class MainActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);show();}
 void show(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(30,20,30,20);
  TextView title=new TextView(this);title.setText("AMPHX · PENDIENTES");title.setTextSize(20);box.addView(title);
  TextView status=new TextView(this);box.addView(status);setContentView(box);
  if(Api.hasSession(this)){
   status.setText("Sesión guardada. Añade el widget al escritorio. Toca + para anotar.");
   Button pin=new Button(this);pin.setText("Añadir widget al escritorio");box.addView(pin);pin.setOnClickListener(v->{AppWidgetManager m=AppWidgetManager.getInstance(this);if(m.isRequestPinAppWidgetSupported())m.requestPinAppWidget(new ComponentName(this,PendingWidget.class),null,null);else status.setText("Mantén pulsado el escritorio → Widgets → AMPHX Pendientes.");});
   Button orgTabs=new Button(this);orgTabs.setText("ORGANIZAR PESTAÑAS");box.addView(orgTabs);orgTabs.setOnClickListener(v->startActivity(new Intent(this,OrganizeActivity.class)));
   Button notes=new Button(this);notes.setText("NOTAS");box.addView(notes);notes.setOnClickListener(v->startActivity(new Intent(this,NotesActivity.class)));
   Button sums=new Button(this);sums.setText("SUMAS");box.addView(sums);sums.setOnClickListener(v->startActivity(new Intent(this,SumsActivity.class)));
   Button logout=new Button(this);logout.setText("Cerrar sesión");box.addView(logout);logout.setOnClickListener(v->{if((LocalStore.waiting(this,LocalStore.owner(this))+NoteStore.waiting(this,LocalStore.owner(this)))>0){status.setText("Hay cambios sin sincronizar. Actualiza antes de cerrar sesión.");return;}logout.setEnabled(false);new Thread(()->{try{Api.signOut(this);}catch(Exception ignored){}runOnUiThread(()->{PendingWidget.blankAll(this,"Sesión cerrada");show();});}).start();});return;
  }
  status.setText("Usa la misma cuenta de administrador de AMPHX.");
  EditText email=new EditText(this);email.setHint("Correo");email.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);box.addView(email);
  EditText pwd=new EditText(this);pwd.setHint("Contraseña");pwd.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);box.addView(pwd);
  Button login=new Button(this);login.setText("Ingresar");box.addView(login);
  login.setOnClickListener(v->{String e=email.getText().toString().trim(),p=pwd.getText().toString();if(e.isEmpty()||p.isEmpty())return;login.setEnabled(false);status.setText("Verificando…");new Thread(()->{try{Api.signIn(this,e,p);PendingWidget.refresh(this);runOnUiThread(this::show);}catch(Exception ex){runOnUiThread(()->{login.setEnabled(true);status.setText("No se confirmó el acceso. Revisa la cuenta y conexión.");});}}).start();});
 }
}


