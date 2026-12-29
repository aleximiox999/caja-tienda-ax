package com.amphx.camera2;
import android.graphics.*;
final class Document {
 Bitmap result;
 String warning;
 boolean crop;
 static int gray(int c){return ((c>>16&255)+2*(c>>8&255)+(c&255))/4;}
 static int boost(int c,int scale){return Math.min(255,(c&255)*scale/256);}
 Document(Bitmap src){
  int w=src.getWidth(),h=src.getHeight();
  int step=Math.max(1,Math.min(w,h)/300);
  int[] corners=new int[4],best={Integer.MIN_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE};
  int count=0,n=0,glare=0;long energy=0;
  for(int y=step;y<h-step;y+=step)for(int x=step;x<w-step;x+=step){
   int v=gray(src.getPixel(x,y));n++;
   if(v>=254)glare++;
   int lap=4*v-gray(src.getPixel(x-1,y))-gray(src.getPixel(x+1,y))-gray(src.getPixel(x,y-1))-gray(src.getPixel(x,y+1));
   energy+=lap*lap;
   if(v<155)continue;
   count++;
   for(int j=0;j<4;j++){
    int score=(j==0||j==3?-x:x)+(j<2?-y:y);
    if(score>best[j]){best[j]=score;corners[j]=y*w+x;}
   }
  }
  warning=energy/Math.max(n,1)<65?"POSIBLE DESENFOQUE · REVISÁ EL TEXTO":glare>n/3?"REVISÁ LOS REFLEJOS":"TOCÁ PARA AMPLIAR";
  float[] p=new float[8];boolean ok=count>n*.28&&count<n*.94;double area=0;
  for(int i=0;i<4;i++){
   int x=corners[i]%w,y=corners[i]/w;
   if(x<3*step||y<3*step||x>w-3*step||y>h-3*step)ok=false;
   p[i*2]=x+((i==0||i==3)?-2:2)*step;p[i*2+1]=y+(i<2?-2:2)*step;
  }
  for(int i=0;i<8;i+=2)area+=p[i]*p[(i+3)%8]-p[i+1]*p[(i+2)%8];
  int a=Math.round((p[2]-p[0]+p[4]-p[6])/2),b=Math.round((p[5]-p[3]+p[7]-p[1])/2);
  Matrix m=new Matrix();
  crop=ok&&a>w*.35&&b>h*.35&&count*2.0*w*h/n>area*.67&&area>w*h*.55&&m.setPolyToPoly(p,0,new float[]{0,0,a,0,a,b,0,b},0,4);
  if(crop){result=Bitmap.createBitmap(a,b,Bitmap.Config.ARGB_8888);new Canvas(result).drawBitmap(src,m,new Paint(Paint.FILTER_BITMAP_FLAG));w=a;h=b;}
  else result=src.copy(Bitmap.Config.ARGB_8888,true);
  Bitmap small=Bitmap.createScaledBitmap(result,64,64,true);
  int[] row=new int[w];
  for(int y=0;y<h;y++){
   result.getPixels(row,0,w,0,y,w,1);
   float fy=y*63f/h;int j=(int)fy;fy-=j;
   for(int i=0;i<63;i++){
    float left=(1-fy)*gray(small.getPixel(i,j))+fy*gray(small.getPixel(i,j+1));
    float right=(1-fy)*gray(small.getPixel(i+1,j))+fy*gray(small.getPixel(i+1,j+1));
    for(int x=i*w/63;x<(i+1)*w/63;x++){
     int c=row[x],s=(int)Math.max(256,Math.min(410,61000/Math.max(1,left+(right-left)*(x*63f/w-i))));
     row[x]=0xff000000|(boost(c>>16,s)<<16)|(boost(c>>8,s)<<8)|boost(c,s);
    }
   }
   result.setPixels(row,0,w,0,y,w,1);
  }
 }
}
