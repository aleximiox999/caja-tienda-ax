package com.amphx.camera2;
import java.util.Arrays;

// Robust lines fitted to the outside of the page, not to individual bright corners.
final class PaperEdges {
 static double[] fit(int[] v, int span) {
  int best=0; double a=0,b=0,tol=Math.max(2,span*.012);
  int stride=Math.max(1,v.length/36);
  for(int i=0;i<v.length;i+=stride)if(v[i]>=0)
   for(int j=i+v.length/5;j<v.length;j+=stride)if(v[j]>=0){
    double slope=(v[j]-v[i])/(double)(j-i);
    if(Math.abs(slope)>.65)continue;
    double off=v[i]-slope*i;int hits=0;
    for(int k=0;k<v.length;k++)if(v[k]>=0&&Math.abs(v[k]-off-slope*k)<tol)hits++;
    if(hits>best){best=hits;a=slope;b=off;}
   }
  if(best<Math.max(8,v.length*.17))return null;
  double sx=0,sy=0,xx=0,xy=0;
  for(int k=0;k<v.length;k++)if(v[k]>=0&&Math.abs(v[k]-b-a*k)<tol){
   sx+=k;sy+=v[k];xx+=k*k;xy+=k*v[k];
  }
  a=(best*xy-sx*sy)/(best*xx-sx*sx);b=(sy-a*sx)/best;
  return new double[]{a,b};
 }
 static float[] find(int[] rgb,int w,int h,int fullW,int fullH){
  if(w<24||h<24)return null;
  int[] hist=new int[256],left=new int[h],right=new int[h],top=new int[w],bottom=new int[w];
  for(int c:rgb)hist[((c>>16&255)+2*(c>>8&255)+(c&255))/4]++;
  int q=w*h*4/5,l=0;
  while(l<255&&(q-=hist[l])>0)l++;
  int floor=Math.max(65,l*58/100);
  boolean[] paper=new boolean[w*h];
  for(int i=0;i<paper.length;i++){
   int c=rgb[i],r=c>>16&255,g=c>>8&255,b=c&255;
   paper[i]=(r+2*g+b)/4>=floor&&Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))<=38;
  }
  Arrays.fill(left,-1);Arrays.fill(right,-1);Arrays.fill(top,-1);Arrays.fill(bottom,-1);
  int count=0;
  for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){
   int i=y*w+x;
   if(!paper[i]||!paper[i-1]||!paper[i+1]||!paper[i-w]||!paper[i+w])continue;
   if(left[y]<0)left[y]=x;
   if(top[x]<0)top[x]=y;
   right[y]=x;bottom[x]=y;count++;
  }
  if(count<.12*w*h)return null;
  double[] L=fit(left,w),R=fit(right,w),T=fit(top,h),B=fit(bottom,h);
  if(L==null||R==null||T==null||B==null)return null;
  float[] p=new float[8];
  for(int i=0;i<4;i++){
   double[] side=i==0||i==3?L:R,edge=i<2?T:B;
   double x=(side[1]+edge[1]*side[0])/(1-edge[0]*side[0]),y=edge[1]+edge[0]*x;
   if(x<-.10*w||x>1.1*w||y<-.10*h||y>1.1*h)return null;
   p[2*i]=(float)(Math.max(0,Math.min(w,x+.5))*fullW/w);
   p[2*i+1]=(float)(Math.max(0,Math.min(h,y+.5))*fullH/h);
  }
  if(Math.min(p[2]-p[0],p[4]-p[6])<fullW*.2||Math.min(p[7]-p[1],p[5]-p[3])<fullH*.2)return null;
  double sum=0;
  for(int i=0;i<8;i+=2)sum+=p[i]*p[(i+3)%8]-p[i+1]*p[(i+2)%8];
  double frac=.5*sum/fullW/fullH;
  if(frac<.14||frac>.989||count<frac*w*h*.42)return null;
  return p;
 }
 static int side(float[] p,int i,int j){return (int)Math.round(Math.hypot(p[i]-p[j],p[i+1]-p[j+1]));}
}
