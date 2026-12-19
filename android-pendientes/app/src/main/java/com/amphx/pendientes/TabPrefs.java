package com.amphx.pendientes;
import android.content.*;
import android.graphics.Color;
import java.util.*;
final class TabPrefs {
 static final int NOTES=4;
 static final String[] NAMES={"REPONER","COMPRAS","HACER","TIENDA","NOTAS"};
 static int kind(int k){return k>=0&&k<5?k:0;}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("tab_options_"+LocalStore.owner(c),0);}
 static int[] order(Context c){
  int[] def={0,3,1,2,4},out=new int[5];boolean[] seen=new boolean[5];
  String[] s=prefs(c).getString("order","0,3,1,2,4").split(",");
  if(s.length!=5)return def;
  try{for(int i=0;i<5;i++){int n=Integer.parseInt(s[i]);if(n<0||n>=5||seen[n])return def;seen[n]=true;out[i]=n;}}catch(Exception e){return def;}return out;
 }
 static void move(Context c,int from,int to){if(from<0||to<0||from>=5||to>=5||from==to)return;
  int[] a=order(c);int n=a[from];if(from<to)System.arraycopy(a,from+1,a,from,to-from);else System.arraycopy(a,to,a,to+1,from-to);a[to]=n;
  prefs(c).edit().putString("order",a[0]+","+a[1]+","+a[2]+","+a[3]+","+a[4]).commit();PendingWidget.showLocalAll(c);
 }
 static boolean alpha(Context c,int k){return prefs(c).getBoolean("alpha"+kind(k),false);}
 static void setAlpha(Context c,int k,boolean b){prefs(c).edit().putBoolean("alpha"+kind(k),b).commit();PendingWidget.showLocalAll(c);}
 static boolean grid(Context c,int k){
  return k==NOTES?NoteStore.grid(c):prefs(c).getBoolean("grid"+kind(k),false);
 }
 static void toggleGrid(Context c,int k){
  boolean next=!grid(c,k);
  if(k==NOTES)NoteStore.setGrid(c,next);
  else prefs(c).edit().putBoolean("grid"+kind(k),next).apply();
  PendingWidget.showLocalAll(c);
 }
 static Integer color(Context c,int k){String key="color"+kind(k);return prefs(c).contains(key)?prefs(c).getInt(key,0):null;}
 static void color(Context c,int k,Integer color){SharedPreferences.Editor e=prefs(c).edit();String key="color"+kind(k);if(color==null)e.remove(key);else e.putInt(key,color);e.commit();PendingWidget.showLocalAll(c);}
 static int foreground(int bg){return Color.luminance(bg)<0.179?Color.WHITE:Color.BLACK;}
}
