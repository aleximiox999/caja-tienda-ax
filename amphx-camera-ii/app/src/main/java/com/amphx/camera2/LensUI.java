package com.amphx.camera2;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

final class LensUI {
 static final int INK=0xff07090c,PANEL=0xff191d24,BLUE=0xff1969ed,MUTED=0xffabb4c2;
 static int px(Context c,int d){return Math.round(d*c.getResources().getDisplayMetrics().density);}
 static GradientDrawable shape(int fill,int edge,int radius){
  GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(radius);
  if(edge!=0)g.setStroke(1,edge);return g;
 }
 static void style(Button b,int color){
  b.setAllCaps(false);b.setTextSize(13);b.setGravity(Gravity.CENTER);
  b.setTextColor(Color.WHITE);b.setTypeface(Typeface.create("sans-serif-medium",0));b.setLetterSpacing(.06f);
  b.setMinWidth(0);b.setMinHeight(0);b.setMinimumWidth(0);b.setMinimumHeight(0);
  b.setElevation(0);b.setStateListAnimator(null);b.setPadding(0,0,0,0);
  b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x45ffffff),shape(color,0,500),shape(-1,0,500)));
 }
 static TextView text(Context c,String title,int size,int color){
  TextView t=new TextView(c);t.setText(title);t.setGravity(Gravity.CENTER);t.setTextSize(size);
  t.setTextColor(color);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setLetterSpacing(.05f);return t;
 }
 static void slot(LinearLayout bar,View button,int size){
  FrameLayout box=new FrameLayout(bar.getContext());
  bar.addView(box,new LinearLayout.LayoutParams(0,-1,1));
  int s=px(bar.getContext(),size);
  box.addView(button,new FrameLayout.LayoutParams(s,s,Gravity.CENTER));
 }
 static class Icon extends Button {
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path path=new Path();
  String key;
  Icon(Context context,String glyph,String description,Runnable action){
   super(context);key=glyph;setContentDescription(description);setOnClickListener(v->action.run());
   style(this,key.equals("shutter")?0x00000000:0xb31e232b);
   p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
  }
  void line(Canvas c,float... v){
   path.reset();path.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)path.lineTo(v[i],v[i+1]);c.drawPath(path,p);
  }
  @Override protected void onDraw(Canvas c){
   int checkpoint=c.save();float side=Math.min(getWidth(),getHeight());
   c.translate(getWidth()/2f,getHeight()/2f);
   float factor=side/(key.equals("shutter")?26f:44f);
   c.scale(factor,factor);c.translate(-12,-12);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setColor(isEnabled()?Color.WHITE:0xff6a7280);
   switch(key){
    case "back":line(c,14.5f,4,6.5f,12,14.5f,20);break;
    case "adjust":
     for(int i=0;i<3;i++){int y=5+7*i,x=i==1?16:8;line(c,3,y,x-2,y);line(c,x+2,y,21,y);c.drawCircle(x,y,2.2f,p);}break;
    case "compare":
     c.drawCircle(12,12,9,p);p.setStyle(Paint.Style.FILL);c.drawArc(3,3,21,21,90,180,true,p);break;
    case "shutter":
     p.setStrokeWidth(.9f);c.drawCircle(12,12,11.6f,p);p.setStyle(Paint.Style.FILL);c.drawCircle(12,12,isPressed()?8.3f:9.8f,p);break;
    case "rotate":
     c.drawArc(3.5f,4,20.5f,21,0,312,false,p);line(c,13,6.5f,18.5f,6.5f,18.5f,1);break;
    case "import":
     c.drawRoundRect(2,3,22,21,4,4,p);c.drawCircle(8,8.5f,1.7f,p);
     line(c,3,17,8,12.5f,11,15,16,10,21,15);break;
    case "lamp":
     p.setColor(0xffffcf69);line(c,5,3,19,3,19,7,16,11,16,21,8,21,8,11,5,7,5,3);line(c,5,7,19,7);c.drawCircle(12,14,1,p);break;
    case "off":case "flash":
     if(key.equals("flash"))p.setColor(0xffffcf69);
     line(c,14,2,4,14,11,14,10,22,20,10,13,10,14,2);
     if(key.equals("off")){p.setStrokeWidth(3.8f);p.setColor(PANEL);line(c,3,3,21,21);p.setColor(Color.WHITE);p.setStrokeWidth(1.6f);line(c,3,3,21,21);}break;
   }
   c.restoreToCount(checkpoint);
  }
 }
}
