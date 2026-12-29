package com.amphx.camera2;

import java.util.Arrays;

/** Local paper illumination from bright, nearly neutral samples, independent of Android. */
final class PaperLight {
    private final int width, height, cell, nx, ny;
    private final float[] gain;
    private final int[] histogram = new int[256];

    PaperLight(int width, int height) {
        this.width = width;
        this.height = height;
        cell = Math.max(12, Math.min(width,height)/72);
        nx = (width+cell-1)/cell;
        ny = (height+cell-1)/cell;
        gain = new float[nx*ny];
    }

    // A percentile rejects ink and isolated specular pixels. Ignore saturated colored marks.
    int blockHeight(){return cell;}
    void measureBlock(int[] block,int start,int rows) {
        for(int tile=0;tile<nx;tile++){
            int x0=tile*cell, end=Math.min(width,x0+cell), count=0;
            Arrays.fill(histogram,0);
            for(int y=0;y<rows;y+=2)for(int x=x0;x<end;x+=2){
                int c=block[y*width+x],r=c>>16&255,g=c>>8&255,b=c&255;
                int l=(r+2*g+b)/4;
                if(l<54 || Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))>45) continue;
                histogram[l]++;count++;
            }
            int target=(count*82+99)/100, val=0;
            while(val<255 && (target-=histogram[val])>0)val++;
            gain[start/cell*nx+tile]=count>0?val:0;
        }
    }
    private int idx(int x,int y){
        return Math.min(ny-1,Math.max(0,y))*nx+Math.min(nx-1,Math.max(0,x));
    }
    void prepare(boolean intense){
        float[] raw=gain.clone(), values=new float[9];
        for(int y=0;y<ny;y++)for(int x=0;x<nx;x++){
            int n=0;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)
                values[n++]=raw[idx(x+dx,y+dy)];
            Arrays.sort(values);
            float base=values[4];
            float paper=base==0?255:(base*2+Math.max(base-8,Math.min(base+8,raw[idx(x,y)])))/3;
            gain[idx(x,y)]=Math.max(0,Math.min(intense?1.65f:1.15f,(intense?245:237)/paper-1));
        }
    }
    static int scale(int c,int factor){return Math.min(255,((c&255)*factor+128)>>8);}
    void apply(int[] block,int start,int rows){
        for(int j=0;j<rows;j++){
            float gy=(start+j+.5f)/cell-.5f;
            int y=(int)Math.floor(gy);
            float fy=gy-y;
            int x=0;
            for(int i=-1;i<nx&&x<width;i++){
                float left=gain[idx(i,y)]*(1-fy)+gain[idx(i,y+1)]*fy;
                float right=gain[idx(i+1,y)]*(1-fy)+gain[idx(i+1,y+1)]*fy;
                int end=Math.min(width,(i+1)*cell+cell/2);
                for(;x<end;x++){
                    int pos=j*width+x,c=block[pos];
                    int l=((c>>16&255)+2*(c>>8&255)+(c&255))/4;
                    if(l<=27)continue;
                    float f=Math.min(1,Math.max(0,(x+.5f)/cell-.5f-i));
                    float extra=left+(right-left)*f;
                    int factor=256+Math.round(256*extra*Math.min(1,(l-27)/64f));
                    int r=scale(c>>16,factor),g=scale(c>>8,factor),b=scale(c,factor);
                    int white=(r+2*g+b)/4, chroma=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b));
                    // Neutralize warm paper casts gradually without whitening saturated stamps.
                    if(white>188 && chroma<50){
                        int mix=Math.min(220,Math.min((white-188)*5,(50-chroma)*10));
                        r+=(white-r)*mix/256;g+=(white-g)*mix/256;b+=(white-b)*mix/256;
                    }
                    block[pos]=0xff000000|r<<16|g<<8|b;
                }
            }
        }
    }
}
