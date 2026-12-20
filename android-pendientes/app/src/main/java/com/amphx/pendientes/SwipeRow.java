package com.amphx.pendientes;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

/** The two actions are painted only in the space uncovered by a horizontal drag. */
final class SwipeRow extends FrameLayout {
 private final View face;
 private final IntConsumer move;
 private final int folder,slop;
 private final float scale;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private float startX,startY,offset;
 private boolean dragging,rejected,armed;
 SwipeRow(Context c,View card,int folder,IntConsumer action){
  super(c);this.folder=folder;face=card;move=action;
  scale=getResources().getDisplayMetrics().density;
  slop=ViewConfiguration.get(c).getScaledTouchSlop();
  addView(card,new FrameLayout.LayoutParams(-1,-2));
  setClipChildren(true);
 }
 @Override public boolean onInterceptTouchEvent(MotionEvent e){
  if(folder==2)return false;
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    startX=e.getX();startY=e.getY();dragging=false;rejected=false;armed=false;
    face.animate().cancel();face.setTranslationX(0);offset=0;invalidate();break;
   case MotionEvent.ACTION_POINTER_DOWN:rejected=true;break;
   case MotionEvent.ACTION_MOVE:
    float x=Math.abs(e.getX()-startX),y=Math.abs(e.getY()-startY);
    if(y>slop&&y>=x)rejected=true;
    if(!rejected&&x>slop&&x>1.5f*y){
     dragging=true;getParent().requestDisallowInterceptTouchEvent(true);drag(e.getX());return true;
    }
    break;
   default:break;
  }
  return false;
 }
 void drag(float x){
  offset=Math.max(-getWidth(),Math.min(getWidth(),x-startX));face.setTranslationX(offset);
  boolean ready=RowState.swipe(offset,getWidth(),scale,folder)>=0;
  if(ready&&!armed)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
  armed=ready;invalidate();
 }
 @Override public boolean onTouchEvent(MotionEvent e){
  if(!dragging)return super.onTouchEvent(e);
  int a=e.getActionMasked();
  if(a==MotionEvent.ACTION_MOVE){drag(e.getX());return true;}
  if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL||a==MotionEvent.ACTION_POINTER_DOWN){
   int target=a==MotionEvent.ACTION_UP?RowState.swipe(e.getX()-startX,getWidth(),scale,folder):-1;
   dragging=false;getParent().requestDisallowInterceptTouchEvent(false);
   if(target>=0){offset=0;face.setTranslationX(0);invalidate();move.accept(target);}
   else face.animate().translationX(0).setDuration(140).setUpdateListener(v->{offset=face.getTranslationX();invalidate();}).start();
  }
  return true;
 }
 @Override public boolean performClick(){return super.performClick();}
 @Override protected void dispatchDraw(Canvas c){
  if(Math.abs(offset)>.5f){
   boolean right=offset>0;
   float w=getWidth(),h=getHeight(),d=scale;
   c.save();c.clipRect(right?0:w+offset,0,right?offset:w,h);
   paint.setStyle(Paint.Style.FILL);paint.setColor(right?(armed?0xffa8292c:0xffc33e40):(armed?0xff11563f:0xff227757));
   c.drawRoundRect(0,0,w,h,13*d,13*d,paint);
   float center=right?Math.min(57*d,w*.31f):w-Math.min(57*d,w*.31f);
   c.translate(center,h*.5f-9*d);c.scale(d,d);
   paint.setColor(Color.WHITE);paint.setStrokeWidth(1.85f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);paint.setStyle(Paint.Style.STROKE);
   if(right){
    c.drawRoundRect(-7,-5,7,10,2,2,paint);c.drawLine(-10,-8,10,-8,paint);c.drawLine(-3,-11,3,-11,paint);
    c.drawLine(-2.5f,-1,-2.5f,6,paint);c.drawLine(2.5f,-1,2.5f,6,paint);
   }else{
    c.drawRoundRect(-10,-10,10,-6,1,1,paint);c.drawRoundRect(-8,-6,8,10,1,1,paint);
    int dir=folder==0?1:-1;
    c.drawLine(0,2-dir*4,0,2+dir*4,paint);c.drawLine(-3,2+dir,0,2+dir*4,paint);c.drawLine(3,2+dir,0,2+dir*4,paint);
   }
   paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.DEFAULT_BOLD);
   String label=right?"ELIMINAR":folder==0?"ARCHIVAR":"DESARCHIVAR";
   paint.setTextSize(11);float cap=Math.min(100,w*.58f/d);if(paint.measureText(label)>cap)paint.setTextSize(11*cap/paint.measureText(label));
   c.drawText(label,0,27,paint);c.restore();
  }
  super.dispatchDraw(c);
 }
}
