package com.amphx.pendientes;
import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;

public final class ColorActivity extends Activity {
 int k;String id,owner,target;final float[] hsv={48f,0.45f,1f};TextView preview;Palette field;
 @Override public void onCreate(Bundle b){super.onCreate(b);
  target=getIntent().getStringExtra("target");k=TabPrefs.kind(getIntent().getIntExtra("kind",0));id=getIntent().getStringExtra("row");owner=getIntent().getStringExtra("owner");
  boolean direct="saved_note".equals(target);
  boolean picker="note".equals(target)||direct;
  if(direct){
   org.json.JSONObject row=NoteStore.find(this,id);
   if(row==null){finish();return;}
   getIntent().putExtra("color",NoteStore.color(row));
  }
  if(!Api.hasSession(this)||!LocalStore.owner(this).equals(owner)||(!"tab".equals(target)&&!picker&&LocalStore.find(this,k,id)==null)){finish();return;}
  Integer old=picker?Integer.valueOf(getIntent().getIntExtra("color",NoteStore.DEFAULT_COLOR)):"tab".equals(target)?TabPrefs.color(this,k):LocalStore.color(this,k,id);if(old!=null)Color.colorToHSV(old,hsv);
  LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);int p=dp(16);box.setPadding(p,p,p,p);
  TextView title=new TextView(this);title.setText("tab".equals(target)?"COLOR DE LA PESTAÑA":picker?"COLOR DE LA NOTA":"COLOR DE LA TAREA");title.setTextSize(18);box.addView(title);
  preview=new TextView(this);preview.setGravity(Gravity.CENTER);preview.setText("tab".equals(target)?TabPrefs.NAMES[k]:picker?"VISTA PREVIA":LocalStore.find(this,k,id).optString("producto"));preview.setPadding(p,p,p,p);box.addView(preview,new LinearLayout.LayoutParams(-1,-2));
  field=new Palette(this);box.addView(field,new LinearLayout.LayoutParams(-1,dp(220)));
  TextView hint=new TextView(this);hint.setText("TONO · desliza para elegir el color");box.addView(hint);
  SeekBar hue=new SeekBar(this);hue.setMax(359);hue.setProgress((int)hsv[0]);box.addView(hue);
  hue.setProgressDrawable(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{Color.RED,Color.YELLOW,Color.GREEN,Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED}));
  hue.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean user){hsv[0]=v;update();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  Button save=new Button(this);save.setText("APLICAR COLOR");box.addView(save);save.setOnClickListener(v->save(Color.HSVToColor(hsv)));
  Button reset=new Button(this);reset.setText("QUITAR COLOR");box.addView(reset);reset.setOnClickListener(v->save(null));
  Button close=new Button(this);close.setText("CANCELAR");box.addView(close);close.setOnClickListener(v->finish());
  ScrollView scroll=new ScrollView(this);scroll.addView(box);setContentView(scroll);update();
 }
 int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void update(){int color=Color.HSVToColor(hsv);preview.setBackgroundColor(color);preview.setTextColor(Color.luminance(color)<0.179?Color.WHITE:Color.BLACK);field.invalidate();}
 void save(Integer color){try{if(!LocalStore.owner(this).equals(owner))throw new IllegalStateException();if("tab".equals(target))TabPrefs.color(this,k,color);else if("saved_note".equals(target)){
   NoteStore.saveColor(this,owner,id,color==null?NoteStore.DEFAULT_COLOR:color.intValue());
   PendingWidget.refresh(this);
  }else if("note".equals(target))setResult(RESULT_OK,new android.content.Intent().putExtra("color",color==null?NoteStore.DEFAULT_COLOR:color.intValue()));else LocalStore.saveColor(this,k,id,color);PendingWidget.showLocalAll(this);finish();}catch(Exception e){Toast.makeText(this,"No se pudo guardar el color",Toast.LENGTH_SHORT).show();}}
 final class Palette extends View {
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  Palette(Context c){super(c);setContentDescription("Selecciona saturación y luminosidad");setClickable(true);}
  @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
   paint.setStyle(Paint.Style.FILL);paint.setShader(new LinearGradient(0,0,w,0,Color.WHITE,Color.HSVToColor(new float[]{hsv[0],1,1}),Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,paint);
   paint.setShader(new LinearGradient(0,0,0,h,0x00000000,Color.BLACK,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,paint);paint.setShader(null);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(3));paint.setColor(Color.BLACK);c.drawCircle(hsv[1]*w,(1-hsv[2])*h,dp(8),paint);paint.setStrokeWidth(dp(1.5f));paint.setColor(Color.WHITE);c.drawCircle(hsv[1]*w,(1-hsv[2])*h,dp(8),paint);paint.setStyle(Paint.Style.FILL);
  }
  @Override public boolean onTouchEvent(MotionEvent e){switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN: getParent().requestDisallowInterceptTouchEvent(true);
   case MotionEvent.ACTION_MOVE: case MotionEvent.ACTION_UP:
    hsv[1]=Math.max(0,Math.min(1,e.getX()/Math.max(1,getWidth())));hsv[2]=1-Math.max(0,Math.min(1,e.getY()/Math.max(1,getHeight())));update();
    if(e.getActionMasked()==MotionEvent.ACTION_UP){getParent().requestDisallowInterceptTouchEvent(false);performClick();}return true;
   case MotionEvent.ACTION_CANCEL:getParent().requestDisallowInterceptTouchEvent(false);return true;
   default:return super.onTouchEvent(e);
  }}
  @Override public boolean performClick(){super.performClick();return true;}
 }
}
