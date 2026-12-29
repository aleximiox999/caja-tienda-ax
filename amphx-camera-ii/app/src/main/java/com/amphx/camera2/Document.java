package com.amphx.camera2;
import android.graphics.*;
final class Document {
 Bitmap result;
 String warning;
 boolean crop;
 static int gray(int c){return ((c>>16&255)+2*(c>>8&255)+(c&255))/4;}
 static int boost(int c,int scale){return Math.min(255,(c&255)*scale/256);}
 Document(Bitmap src,int level){
  int w=src.getWidth(),h=src.getHeight();
  int step=Math.max(1,Math.min(w,h)/300);
  int n=0,glare=0;long energy=0;
  for(int y=step;y<h-step;y+=step)for(int x=step;x<w-step;x+=step){
   int v=gray(src.getPixel(x,y));n++;
   if(v>=254)glare++;
   int lap=4*v-gray(src.getPixel(x-1,y))-gray(src.getPixel(x+1,y))-gray(src.getPixel(x,y-1))-gray(src.getPixel(x,y+1));
   energy+=lap*lap;
  }
  warning=energy/Math.max(n,1)<65?"POSIBLE DESENFOQUE · REVISÁ EL TEXTO":glare>n/3?"REVISÁ LOS REFLEJOS":"TOCÁ PARA AMPLIAR";
  double factor=Math.min(1,520.0/Math.max(w,h));
  int sw=Math.max(1,(int)(w*factor)),sh=Math.max(1,(int)(h*factor));
  Bitmap mini=Bitmap.createScaledBitmap(src,sw,sh,true);
  int[] rgb=new int[sw*sh];mini.getPixels(rgb,0,sw,0,0,sw,sh);
  float[] p=PaperEdges.find(rgb,sw,sh,w,h);
  if(p!=null){
   int a=(PaperEdges.side(p,0,2)+PaperEdges.side(p,6,4))/2;
   int b=(PaperEdges.side(p,0,6)+PaperEdges.side(p,2,4))/2;
   Matrix m=new Matrix();
   crop=m.setPolyToPoly(p,0,new float[]{0,0,a,0,a,b,0,b},0,4);
   if(crop){
    result=Bitmap.createBitmap(a,b,Bitmap.Config.ARGB_8888);
    new Canvas(result).drawBitmap(src,m,new Paint(Paint.FILTER_BITMAP_FLAG));w=a;h=b;
   }
  }
  if(!crop)result=src.copy(Bitmap.Config.ARGB_8888,true);
  if(level==0)return;
  PaperLight light=new PaperLight(w,h);
  int rows=light.blockHeight();
  int[] pixels=new int[rows*w];
  for(int y=0;y<h;y+=rows){
   int countRows=Math.min(rows,h-y);
   result.getPixels(pixels,0,w,0,y,w,countRows);
   light.measureBlock(pixels,y,countRows);
  }
  light.prepare(level==2);
  for(int y=0;y<h;y+=rows){
   int countRows=Math.min(rows,h-y);
   result.getPixels(pixels,0,w,0,y,w,countRows);
   light.apply(pixels,y,countRows);
   result.setPixels(pixels,0,w,0,y,w,countRows);
  }
 }
}
