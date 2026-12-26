package com.amphx.pendientes;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;

/** Single tap selects the list; two rapid taps on the same tab open its dictation. */
public final class TabActivity extends Activity {
 private static final long DOUBLE_TAP_MS=550L;
 @Override public void onCreate(Bundle saved){
  super.onCreate(saved);
  try{
   int id=getIntent().getIntExtra("widget",-1);
   int k=PendingWidget.tabKind(getIntent().getIntExtra("kind",0));
   android.util.Log.d("AMPHX_WIDGET","activity widget="+id+" tab="+k);
   boolean exists=false;
   for(int widget:PendingWidget.ids(this))if(widget==id){exists=true;break;}
   if(!exists)return;
   SharedPreferences p=getSharedPreferences("widgets",0);
   long now=SystemClock.elapsedRealtime(),last=p.getLong("tapTime"+id,-1L);
   boolean doubleTap=PendingWidget.selected(this,id)==k&&last>=0&&now>=last&&now-last<=DOUBLE_TAP_MS&&p.getInt("tapKind"+id,-1)==k;
   if(k==PendingWidget.SUMAS&&doubleTap){
    p.edit().remove("tapTime"+id).remove("tapKind"+id).apply();
    startActivity(new Intent(this,SumsActivity.class));
   }else if(doubleTap){
    p.edit().remove("tapTime"+id).remove("tapKind"+id).apply();
    startActivity(new Intent(this,k==PendingWidget.NOTES?NoteEditorActivity.class:EntryActivity.class).putExtra("kind",k).putExtra("voice",true));
   }else{
    PendingWidget.selectTab(this,id,k,now);
   }
  }finally{finish();overridePendingTransition(0,0);}
 }
}

