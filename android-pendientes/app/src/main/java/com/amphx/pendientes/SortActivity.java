package com.amphx.pendientes;
import android.app.*;import android.content.*;import android.os.Bundle;
public final class SortActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);if(!Api.hasSession(this)){finish();return;}int k=TabPrefs.kind(getIntent().getIntExtra("kind",0));
  String[] opts=k==4?new String[]{"RECIÉN AGREGADOS","ABECEDARIO (A–Z)","ORGANIZAR PESTAÑAS",TabPrefs.grid(this)?"VISTA DE LISTA":"VISTA DE CUADRÍCULA"}:new String[]{"RECIÉN AGREGADOS","ABECEDARIO (A–Z)","ORGANIZAR PESTAÑAS"};
  AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle("ORDENAR · "+TabPrefs.NAMES[k]).setSingleChoiceItems(opts,TabPrefs.alpha(this,k)?1:0,(dialog,which)->{dialog.dismiss();if(which<=1)TabPrefs.setAlpha(this,k,which==1);else if(which==2)startActivity(new Intent(this,OrganizeActivity.class));else TabPrefs.setGrid(this,!TabPrefs.grid(this));finish();});
  d.setNegativeButton("CANCELAR",(a,z)->finish());d.setOnCancelListener(x->finish());d.show();
 }
}
