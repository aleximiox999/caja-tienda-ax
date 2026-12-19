package com.amphx.pendientes;
import android.app.*;import android.content.*;import android.os.Bundle;
public final class SortActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);if(!Api.hasSession(this)){finish();return;}int k=TabPrefs.kind(getIntent().getIntExtra("kind",0));
  String[] opts={"RECIÉN AGREGADOS","ABECEDARIO (A–Z)","ORGANIZAR PESTAÑAS",TabPrefs.grid(this,k)?"VISTA DE LISTA":"VISTA DE CUADRÍCULA"};
  AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle("ORDENAR · "+TabPrefs.NAMES[k]).setSingleChoiceItems(opts,TabPrefs.alpha(this,k)?1:0,(dialog,which)->{dialog.dismiss();if(which<=1)TabPrefs.setAlpha(this,k,which==1);else if(which==2)startActivity(new Intent(this,OrganizeActivity.class));else TabPrefs.toggleGrid(this,k);finish();});
  d.setNegativeButton("CANCELAR",(a,z)->finish());d.setOnCancelListener(x->finish());d.show();
 }
}
