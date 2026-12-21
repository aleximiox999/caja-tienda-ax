package com.amphx.pendientes;
import android.app.Activity;
import android.app.Instrumentation;
import android.appwidget.*;
import android.content.*;
import android.graphics.drawable.ColorDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import static org.junit.Assert.*;

/** Regression on Android itself: real AppWidgetHost, RemoteViews, PendingIntents and color picker. */
@RunWith(AndroidJUnit4.class)
public final class WidgetNavigationTest {
 private static final String OWNER="disposable-widget-test";
 private static final int[] SLOTS={R.id.reponer,R.id.tienda,R.id.compras,R.id.hacer,R.id.notas};
 private static final int[] ORDER={0,3,1,2,4};
 private static final int[] COLORS={0xffa2dfff,0xfff8c8dc,0xffb9e9bf,0xffffdd88,0xffd4c2ef};
 private final Instrumentation inst=InstrumentationRegistry.getInstrumentation();
 private Context c;
 private MainActivity activity;
 private AppWidgetHost host;
 private AppWidgetHostView view;
 private int widget;
 private void main(Runnable r){inst.runOnMainSync(r);}
 private void waitFor(String description,BooleanSupplier condition){
  long end=SystemClock.uptimeMillis()+8000;
  while(SystemClock.uptimeMillis()<end){
   AtomicBoolean ready=new AtomicBoolean();
   main(()->{try{ready.set(condition.getAsBoolean());}catch(RuntimeException ignored){}});
   if(ready.get())return;
   SystemClock.sleep(65);
  }
  main(()->{
   StringBuilder state=new StringBuilder("selected=").append(PendingWidget.selected(c,widget));
   for(int slot:SLOTS){TextView tab=view.findViewById(slot);state.append(" tab=").append(tab==null?"null":tab.getText());}
   for(boolean grid:new boolean[]{false,true}){
    AbsListView lv=list(grid);
    state.append(" grid=").append(grid).append(" vis=").append(lv==null?-1:lv.getVisibility());
    if(lv!=null){state.append(" count=").append(lv.getAdapter()==null?-1:lv.getAdapter().getCount()).append(" children=").append(lv.getChildCount());
      View item=lv.getChildCount()==0?null:lv.getChildAt(0);
      if(item!=null){TextView label=item.findViewById(R.id.itemtext);if(label==null)label=item.findViewById(R.id.note_title);
        TextView dot=item.findViewById(R.id.palette);View card=item.findViewById(R.id.note);if(card==null)card=item.findViewById(R.id.note_card);
        state.append(" label=").append(label==null?"null":label.getText()).append(" circle=").append(dot==null?"null":dot.getText());
        if(card!=null&&card.getBackground() instanceof ColorDrawable)state.append(" color=").append(Integer.toHexString(((ColorDrawable)card.getBackground()).getColor()));
      }
    }
   }
   android.util.Log.e("AMPHX_WIDGET_TEST","TIMEOUT "+description+" "+state);
  });
  fail("Timed out: "+description);
 }
 private int slot(int k){for(int i=0;i<ORDER.length;i++)if(ORDER[i]==k)return SLOTS[i];throw new AssertionError();}
 private String rowName(int k){return "PRUEBA PESTAÑA "+k;}
 private String rowId(int k){return "widgettest-"+k;}
 private AbsListView list(boolean grid){return view.findViewById(grid?R.id.note_grid:R.id.items);}
 private View row(boolean grid){
  AbsListView list=list(grid);
  if(list==null||list.getVisibility()!=View.VISIBLE||list.getAdapter()==null||list.getAdapter().getCount()!=1||list.getChildCount()==0)return null;
  return list.getChildAt(0);
 }
 private boolean shown(int k,boolean grid,int color){
  if(PendingWidget.selected(c,widget)!=k)return false;
  TextView tab=view.findViewById(slot(k));
  if(tab==null||!tab.getText().toString().equals("• "+TabPrefs.NAMES[k]))return false;
  View item=row(grid);
  if(item==null)return false;
  TextView title=item.findViewById(k==4?R.id.note_title:R.id.itemtext);
  TextView circle=item.findViewById(R.id.palette);
  View card=item.findViewById(k==4?R.id.note_card:R.id.note);
  return title!=null&&title.getText().toString().contains(rowName(k))&&circle!=null&&circle.getVisibility()==View.VISIBLE
    &&circle.getText().toString().equals("◉")&&card!=null&&card.getBackground() instanceof ColorDrawable
    &&((ColorDrawable)card.getBackground()).getColor()==color;
 }
 private void click(int id){main(()->{View target=view.findViewById(id);assertNotNull(target);assertTrue(target.performClick());});}
 private void choose(int k,boolean grid,int color){
  android.util.Log.d("AMPHX_WIDGET_TEST","choose tab="+k+" grid="+grid+" from="+PendingWidget.selected(c,widget));
  if(PendingWidget.selected(c,widget)!=k)click(slot(k));
  waitFor("tab "+k+" grid "+grid,()->shown(k,grid,color));
 }
 @Before public void setup() throws Exception{
  c=inst.getTargetContext();
  c.getSharedPreferences("auth",0).edit().putString("owner",OWNER).putString("data","INVALID_TEST_DATA_NO_NETWORK").commit();
  for(int k=0;k<4;k++){
   JSONObject task=new JSONObject().put("id",rowId(k)).put("producto",rowName(k)).put("cantidad",3)
      .put("creado_en","2026-01-01T12:00:00Z").put("fecha","2026-01-01");
   LocalStore.write(c,OWNER,"cache"+k,new JSONArray().put(task));
   LocalStore.prefs(c,OWNER).edit().putInt(LocalStore.colorKey(k,rowId(k)),COLORS[k]).commit();
  }
  JSONObject note=new JSONObject().put("id",rowId(4)).put("texto",rowName(4)+"\nNOTA").put("creada","2026-01-01T12:00:00Z").put("color_argb",COLORS[4]);
  LocalStore.write(c,OWNER,"notes_cache",new JSONArray().put(note));
  activity=(MainActivity)inst.startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  main(()->{
   host=new AppWidgetHost(activity,4510);host.deleteHost();host.startListening();
   widget=host.allocateAppWidgetId();
   AppWidgetManager manager=AppWidgetManager.getInstance(activity);
   assertTrue("Grant bind permission to the test host",manager.bindAppWidgetIdIfAllowed(widget,new ComponentName(c,PendingWidget.class)));
   view=host.createView(activity,widget,manager.getAppWidgetInfo(widget));
   activity.setContentView(view,new ViewGroup.LayoutParams(-1,-1));
   PendingWidget.showLocal(activity,widget);
  });
 }
 @After public void cleanup(){
  main(()->{if(host!=null){host.stopListening();host.deleteHost();}if(activity!=null)activity.finish();});
  if(c!=null){c.getSharedPreferences("auth",0).edit().clear().commit();LocalStore.prefs(c,OWNER).edit().clear().commit();}
 }
 @Test public void repeatNavigationAndChangeColorsInBothModes(){
  choose(0,false,COLORS[0]);
  // Repeated left/right navigation through every real tab; verify the corresponding row.
  int[] moves={3,1,2,4,2,1,3,0};
  for(int n=0;n<8;n++)for(int k:moves)choose(k,false,COLORS[k]);
  for(int k:ORDER){
   choose(k,false,COLORS[k]);
   Instrumentation.ActivityMonitor monitor=inst.addMonitor(ColorActivity.class.getName(),null,false);
   main(()->{
    View item=row(false);assertNotNull(item);
    View circle=item.findViewById(R.id.palette);assertNotNull(circle);assertTrue(circle.performClick());
   });
   Activity picked=monitor.waitForActivityWithTimeout(8000);
   inst.removeMonitor(monitor);
   assertTrue("Color circle opens ColorActivity in tab "+k,picked instanceof ColorActivity);
   int changed=0xff739aab+k*0x00030201;
   main(()->((ColorActivity)picked).save(changed));
   waitFor("chosen color applied "+k,()->shown(k,false,changed));
   COLORS[k]=changed;
   click(R.id.view_mode);
   waitFor("same color in grid "+k,()->shown(k,true,changed));
  }
  for(int n=0;n<8;n++)for(int k:moves)choose(k,true,COLORS[k]);
  for(int k:ORDER){choose(k,true,COLORS[k]);click(R.id.view_mode);waitFor("same color returned to list "+k,()->shown(k,false,COLORS[k]));}
  android.util.Log.i("AMPHX_WIDGET_TEST","PASS: 128 widget navigation transitions plus all five real color pickers and list/grid persistence");
 }
}
