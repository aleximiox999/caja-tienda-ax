package com.amphx.camera2;
final class Resolution {
 static boolean full(int w,int h){return Math.max(w,h)==12000&&Math.min(w,h)==9000;}
 static String describe(int w,int h){
  long pixels=(long)w*h;
  return w+" × "+h+" · "+(pixels/1000000L)+" MP";
 }
}
