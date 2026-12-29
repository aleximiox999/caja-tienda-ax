package com.amphx.camera2;
import android.app.*;
import android.accounts.*;
import android.os.*;
import android.Manifest;
import android.content.*;
import android.graphics.*;
import android.hardware.camera2.*;
import android.hardware.camera2.params.*;
import android.media.*;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.Executors;
import android.net.Uri;
import android.provider.MediaStore.Images.Media;

public class MainActivity extends Activity {
 TextureView view;
 TextView info;
 Button shot,flash,compare,drive;
 CameraDevice camera;
 CameraCaptureSession session;
 ImageReader reader;
 CaptureRequest.Builder preview;
 Size size,live;
 CameraCharacteristics k;
 int mode,rotation,epoch,ev;
 boolean busy,active,opening,high;
 SharedPreferences prefs;
 Handler ui=new Handler(Looper.getMainLooper());
 java.util.concurrent.ExecutorService worker=Executors.newSingleThreadExecutor();
 Uri original;
 Bitmap before,after;
 boolean corrected;
 boolean standard,processing;
 String report="ABRIENDO LA CÁMARA";
 Uri pendingImport;
 Button resolution;
 void options(){
  String last=prefs.getString("dimensions","SIN FOTOS EN ESTA VERSIÓN");
  new AlertDialog.Builder(this).setTitle("RESOLUCIÓN · HONOR").setMessage(report+"\nÚLTIMO JPEG · "+last+
   "\n\n108 MP = 12000 × 9000. SI ANDROID LIMITA LA CÁMARA, TOMÁ LA FOTO EN CÁMARA HONOR → MÁS → ALTA RESOLUCIÓN. VOLVÉ Y ELEGÍ IMPORTAR JPEG. NO SE AMPLÍAN LOS PÍXELES.")
   .setPositiveButton("IMPORTAR JPEG",(d,i)->pick())
   .setNeutralButton(standard?"MÁXIMA":"NORMAL",(d,i)->{
    if(busy)return;standard=!standard;fallback=false;prefs.edit().putBoolean("standard",standard).apply();closeCamera();open();
   }).setNegativeButton("CERRAR",null).show();
 }
 void pick(){
  if(busy)return;
  Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/jpeg").addCategory(Intent.CATEGORY_OPENABLE)
   .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
  try{startActivityForResult(pick,108);}catch(ActivityNotFoundException e){status("NO HAY SELECTOR DE ARCHIVOS");}
 }
 void receive(Uri uri){
  if(uri==null||!"content".equals(uri.getScheme()))return;
  try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
  catch(SecurityException e){status("ELEGÍ EL JPEG LOCAL DESDE ARCHIVOS");return;}
  original=uri;review();
 }

 Button btn(String label,Runnable r){
  Button b=new Button(this);b.setText(label);b.setTextSize(13);b.setTextColor(Color.WHITE);
  b.setMinWidth(0);b.setMinimumWidth(0);b.setBackgroundColor(0x99202b37);b.setOnClickListener(v->r.run());return b;
 }
 void add(LinearLayout l,View v,float weight){l.addView(v,new LinearLayout.LayoutParams(0,dp(54),weight));}
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 public void onCreate(Bundle state){
  super.onCreate(state);
  prefs=getSharedPreferences("app",0);
  standard=prefs.getBoolean("standard",false);ev=prefs.getInt("ev",0);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});
  LinearLayout top=new LinearLayout(this);root.addView(top);
  add(top,btn("←",this::finish),1);
  drive=btn("DRIVE",this::driveMenu);add(top,drive,3);
  add(top,btn("⚙",this::settings),1);
  FrameLayout frame=new FrameLayout(this);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  view=new TextureView(this);frame.addView(view);
  compare=btn("◐",this::review);compare.setTextSize(24);compare.setContentDescription("COMPARAR ÚLTIMA FOTO");
  frame.addView(compare,new FrameLayout.LayoutParams(dp(50),dp(50),Gravity.END|Gravity.CENTER_VERTICAL));
  info=new TextView(this);info.setGravity(17);info.setPadding(4,12,4,12);root.addView(info);
  resolution=btn("RESOLUCIÓN · IMPORTAR JPEG",this::options);
  root.addView(resolution,new LinearLayout.LayoutParams(-1,dp(44)));
  LinearLayout bottom=new LinearLayout(this);root.addView(bottom);
  flash=btn("FLASH · NO",()->{mode=(mode+1)%3;flash.setText(new String[]{"FLASH · NO","DESTELLO","LUZ FIJA"}[mode]);repeat();});
  add(bottom,flash,1);shot=btn("◉  CAPTURAR",this::capture);shot.setBackgroundColor(0xff135c93);add(bottom,shot,1.4f);shot.setEnabled(false);
  setContentView(root);
  view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
   public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h){open();}
   public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h){fit();}
   public boolean onSurfaceTextureDestroyed(SurfaceTexture t){closeCamera();return true;}
   public void onSurfaceTextureUpdated(SurfaceTexture t){}
  });
  if(checkSelfPermission(Manifest.permission.CAMERA)!=0)requestPermissions(new String[]{Manifest.permission.CAMERA},1);
  String last=prefs.getString("last",null);
  if(last!=null)original=Uri.parse(last);
 }
 void status(String t){runOnUiThread(()->info.setText(t));}
 protected void onResume(){super.onResume();active=true;open();refresh();Sync.schedule(this);
  if(pendingImport!=null){Uri u=pendingImport;pendingImport=null;receive(u);}}
 protected void onPause(){active=false;closeCamera();super.onPause();}
 protected void onDestroy(){worker.shutdown();super.onDestroy();}
 public void onRequestPermissionsResult(int r,String[] p,int[] g){if(g.length>0&&g[0]==0)open();else status("ACTIVÁ EL PERMISO DE CÁMARA EN AJUSTES");}
 static final String[] modes={"DESACTIVADA","AUTOMÁTICA","INTENSA"};
 void shadows(){
  new AlertDialog.Builder(this).setTitle("CORRECCIÓN DE SOMBRAS")
   .setSingleChoiceItems(modes,prefs.getInt("shadows",1),(dialog,level)->{
    prefs.edit().putInt("shadows",level).apply();dialog.dismiss();
    status("SOMBRAS · "+modes[level]+" · TOCÁ ◐ PARA REVISAR");
   }).setNegativeButton("CERRAR",null).show();
 }
 void settings(){
  new AlertDialog.Builder(this).setTitle("CONFIGURACIÓN").setItems(new String[]{"EXPOSICIÓN NORMAL","REDUCIR BRILLO","DRIVE · VINCULAR Y VER COLA","REVISAR ÚLTIMA FOTO","SOMBRAS · "+modes[prefs.getInt("shadows",1)]},(d,i)->{
   if(i==4)shadows();else if(i==2)driveMenu();else if(i==3)review();else{ev=-i;prefs.edit().putInt("ev",ev).apply();repeat();}
  }).show();
 }
 long area(Size s){return (long)s.getWidth()*s.getHeight();}
 Size largest(StreamConfigurationMap m){
  Size best=null;if(m!=null)for(Size[] a:new Size[][]{m.getOutputSizes(ImageFormat.JPEG),m.getHighResolutionOutputSizes(ImageFormat.JPEG)})
   if(a!=null)for(Size s:a)if(best==null||area(s)>area(best))best=s;
  return best;
 }
 boolean fallback;
 void open(){
  if(!active||opening||camera!=null||!view.isAvailable()||checkSelfPermission(Manifest.permission.CAMERA)!=0)return;
  opening=true;int key=++epoch;
  try{
   CameraManager m=getSystemService(CameraManager.class);String id=null;size=null;high=false;StringBuilder details=new StringBuilder();
   for(String c:m.getCameraIdList()){
    CameraCharacteristics x=m.getCameraCharacteristics(c);
    if(!Objects.equals(x.get(CameraCharacteristics.LENS_FACING),CameraCharacteristics.LENS_FACING_BACK))continue;
    Size s=largest(x.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP));boolean max=false;
    Size normal=s;
    if(standard||fallback){
     Size safe=null;
     for(Size z:x.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP).getOutputSizes(ImageFormat.JPEG))
      if(area(z)<=16000000&&(safe==null||area(z)>area(safe)))safe=z;
     if(safe!=null)s=safe;
    }
    details.append("CÁMARA ").append(c).append(" · ").append(normal);
    if(Build.VERSION.SDK_INT>=31){
     Size u=largest(x.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION));
     if(u!=null)details.append(" · MÁX. SENSOR ").append(u);
     if(!fallback&&!standard&&u!=null&&(s==null||area(u)>area(s))){max=true;s=u;}
    }
    details.append("\n");
    if(s!=null&&(size==null||area(s)>area(size))){k=x;size=s;id=c;high=max;}
   }
   if(id==null)throw new IOException("SIN CÁMARA TRASERA");
   report=details.toString()+"SELECCIÓN · "+size+(fallback?" · COMPATIBILIDAD":standard?" · NORMAL":" · MÁXIMA");
   rotation=k.get(CameraCharacteristics.SENSOR_ORIENTATION);
   Size[] sizes=k.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP).getOutputSizes(SurfaceTexture.class);
   live=Collections.min(Arrays.asList(sizes),Comparator.comparingDouble(s->Math.abs(s.getWidth()-1280)+4000*Math.abs((double)s.getWidth()/s.getHeight()-(double)size.getWidth()/size.getHeight())));
   fit();flash.setEnabled(Boolean.TRUE.equals(k.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)));
   reader=ImageReader.newInstance(size.getWidth(),size.getHeight(),ImageFormat.JPEG,1);
   reader.setOnImageAvailableListener(r->{
    if(key!=epoch)return;
    try(Image im=r.acquireNextImage()){
     if(im==null)return;
     java.nio.ByteBuffer buf=im.getPlanes()[0].getBuffer();byte[] bytes=new byte[buf.remaining()];buf.get(bytes);
     processing=true;worker.execute(()->save(bytes));
    }catch(Exception e){done(e.toString());}
   },ui);
   m.openCamera(id,new CameraDevice.StateCallback(){
    public void onOpened(CameraDevice c){if(key!=epoch){c.close();return;}camera=c;start(key);}
    public void onDisconnected(CameraDevice c){c.close();if(key==epoch)closeCamera();}
    public void onError(CameraDevice c,int e){onDisconnected(c);status("ERROR DE CÁMARA "+e);}
   },ui);
  }catch(Exception e){fail(e.toString());}
 }
 void fit(){
  if(live==null||view.getHeight()==0)return;
  float ratio=(rotation%180==0?(float)live.getWidth()/live.getHeight():(float)live.getHeight()/live.getWidth())*view.getHeight()/view.getWidth();
  Matrix m=new Matrix();m.setScale(Math.min(1,ratio),Math.min(1,1/ratio),view.getWidth()/2f,view.getHeight()/2f);view.setTransform(m);
 }
 void fail(String msg){closeCamera();if(!standard&&!fallback&&size!=null&&(high||area(size)>16000000)){fallback=true;open();}else status(msg);}
 Surface surface;
 void start(int key){
  try{
   SurfaceTexture t=view.getSurfaceTexture();t.setDefaultBufferSize(live.getWidth(),live.getHeight());surface=new Surface(t);
   preview=camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);preview.addTarget(surface);
   CameraCaptureSession.StateCallback callback=new CameraCaptureSession.StateCallback(){
    public void onConfigured(CameraCaptureSession s){if(key!=epoch){s.close();return;}session=s;repeat();shot.setEnabled(!busy);
      resolution.setText(Resolution.full(size.getWidth(),size.getHeight())?"108 MP · OPCIONES":"RESOLUCIÓN · IMPORTAR JPEG");
      if(!busy)status("CAPTURA · "+Resolution.describe(size.getWidth(),size.getHeight()));}
    public void onConfigureFailed(CameraCaptureSession s){if(key==epoch)fail("RESOLUCIÓN NO COMPATIBLE");}
   };
   if(high&&Build.VERSION.SDK_INT>=31){
    OutputConfiguration jpeg=new OutputConfiguration(reader.getSurface());
    jpeg.addSensorPixelModeUsed(CameraMetadata.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION);
    OutputConfiguration finder=new OutputConfiguration(surface);
    finder.addSensorPixelModeUsed(CameraMetadata.SENSOR_PIXEL_MODE_DEFAULT);
    camera.createCaptureSession(new SessionConfiguration(SessionConfiguration.SESSION_REGULAR,
      Arrays.asList(finder,jpeg),getMainExecutor(),callback));
   }else camera.createCaptureSession(Arrays.asList(surface,reader.getSurface()),callback,ui);
  }catch(Exception e){fail(e.toString());}
 }
 void configure(CaptureRequest.Builder b,boolean photo){
  for(int f:k.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES))if(f==4)b.set(CaptureRequest.CONTROL_AF_MODE,f);
  b.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,k.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE).clamp(ev));
  b.set(CaptureRequest.FLASH_MODE,mode==2?CaptureRequest.FLASH_MODE_TORCH:CaptureRequest.FLASH_MODE_OFF);
  if(photo&&mode==1)b.set(CaptureRequest.CONTROL_AE_MODE,CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH);
 }
 void repeat(){try{if(session!=null){configure(preview,false);session.setRepeatingRequest(preview.build(),null,ui);}}catch(Exception e){status(e.toString());}}
 void capture(){
  if(session==null||busy)return;busy=true;shot.setEnabled(false);status("CAPTURANDO…");
  try{
   CaptureRequest.Builder b=camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
   b.addTarget(reader.getSurface());configure(b,true);
   if(high&&Build.VERSION.SDK_INT>=31)b.set(CaptureRequest.SENSOR_PIXEL_MODE,CameraMetadata.SENSOR_PIXEL_MODE_MAXIMUM_RESOLUTION);
   b.set(CaptureRequest.JPEG_QUALITY,(byte)100);b.set(CaptureRequest.JPEG_ORIENTATION,rotation);
   session.capture(b.build(),new CameraCaptureSession.CaptureCallback(){
    public void onCaptureFailed(CameraCaptureSession s,CaptureRequest r,CaptureFailure f){if(session==s){done("REPETÍ LA FOTO");if(high||area(size)>16000000)fail("REPETÍ LA FOTO");}}
   },ui);
  }catch(Exception e){done(e.toString());if(high||area(size)>16000000)fail("REPETÍ LA FOTO");}
 }
 void closeCamera(){
  epoch++;opening=false;shot.setEnabled(false);
  if(session!=null){session.close();session=null;}
  if(camera!=null){camera.close();camera=null;}
  if(reader!=null){reader.close();reader=null;}
  if(surface!=null){surface.release();surface=null;}
  busy=processing;
 }
 Uri write(byte[] data,Bitmap bitmap,String name)throws Exception{
  ContentValues cv=new ContentValues();cv.put(Media.DISPLAY_NAME,name);cv.put(Media.MIME_TYPE,"image/jpeg");cv.put(Media.RELATIVE_PATH,"Pictures/AMPHX");cv.put(Media.IS_PENDING,1);
  ContentResolver cr=getContentResolver();Uri u=cr.insert(Media.EXTERNAL_CONTENT_URI,cv);
  if(u==null)throw new IOException("SIN ESPACIO");
  try{
   try(OutputStream o=cr.openOutputStream(u)){if(data!=null)o.write(data);else if(!bitmap.compress(Bitmap.CompressFormat.JPEG,100,o))throw new IOException();}
   cv.clear();cv.put(Media.IS_PENDING,0);if(cr.update(u,cv,null,null)!=1)throw new IOException();return u;
  }catch(Exception e){cr.delete(u,null,null);throw e;}
 }
 void save(byte[] bytes){
  try{
   Uri u=write(bytes,null,"AMPHX_"+System.currentTimeMillis()+".jpg");
   BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
   prefs.edit().putString("last",u.toString()).putString("dimensions",Resolution.describe(o.outWidth,o.outHeight)).apply();
   runOnUiThread(()->{original=u;before=after=null;done("ORIGINAL · "+o.outWidth+" × "+o.outHeight+" · "+Math.round(o.outWidth*(double)o.outHeight/1e6)+" MP");if(active)review();});
  }catch(Exception e){done(e.toString());}
 }
 void done(String t){runOnUiThread(()->{processing=false;busy=false;shot.setEnabled(session!=null);status(t);});}
 void review(){
  if(original==null||busy){status("PRIMERO CAPTURÁ UNA FOTO");return;}
  before=after=null;processing=busy=true;shot.setEnabled(false);Uri u=original;
  status("PROCESANDO LUZ Y EMPRESA…");
  worker.execute(()->{
   try{
    BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
    try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,bounds);}
    if(!"image/jpeg".equals(bounds.outMimeType)||bounds.outWidth<32||bounds.outHeight<32)throw new IOException();
    String dimensions=Resolution.describe(bounds.outWidth,bounds.outHeight);
    prefs.edit().putString("last",u.toString()).putString("dimensions",dimensions).apply();
    Bitmap src=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(d,i,s)->{
     d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
     Size z=i.getSize();double factor=Math.min(1,Math.sqrt(Math.min(12000000,Runtime.getRuntime().maxMemory()/28)/((double)area(z))));
     d.setTargetSize((int)(factor*z.getWidth()),(int)(factor*z.getHeight()));
    });
    int level=prefs.getInt("shadows",1);
    Document doc=new Document(src,level);
    Supplier supplier;
    try{supplier=InvoiceReader.read(doc,prefs);}
    catch(Exception|OutOfMemoryError err){supplier=new Supplier(Collections.emptyList(),prefs.getAll());supplier.source="OCR NO DISPONIBLE";}
    final Supplier guess=supplier;

    runOnUiThread(()->{done("JPEG · "+dimensions);if(active&&!isFinishing()){before=src;after=doc.result;showPhoto(doc,dimensions,guess);}});
   }catch(Exception|OutOfMemoryError e){done("NO SE PUDO LEER LA IMAGEN · ELEGÍ UN JPEG");}
  });
 }
 void showPhoto(Document doc,String dimensions,Supplier guess){
  Dialog d=new Dialog(this,android.R.style.Theme_Material_NoActionBar);
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(0,dp(32),0,dp(32));
  TextView label=new TextView(this);label.setGravity(17);box.addView(label);
  FrameLayout frame=new FrameLayout(this);box.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  ImageView photo=new ImageView(this);photo.setScaleType(ImageView.ScaleType.FIT_CENTER);frame.addView(photo);
  corrected=true;
  Runnable render=()->{
   Bitmap b=corrected?after:before;photo.setImageBitmap(b);
   label.setText((corrected?(doc.crop?"RECIBO · ":"REVISÁ LOS BORDES · ")+Resolution.describe(b.getWidth(),b.getHeight()):"ORIGINAL · "+dimensions)+"\n"+doc.warning);
  };
  render.run();
  photo.setOnTouchListener(new View.OnTouchListener(){
   float x,y;
   public boolean onTouch(View v,MotionEvent e){
    if(e.getAction()==0){x=e.getRawX();y=e.getRawY();}
    if(e.getAction()==2&&v.getScaleX()>1){v.setTranslationX(v.getTranslationX()+e.getRawX()-x);v.setTranslationY(v.getTranslationY()+e.getRawY()-y);x=e.getRawX();y=e.getRawY();}
    if(e.getAction()==1&&e.getEventTime()-e.getDownTime()<180){
     float s=v.getScaleX()==1?3:1;v.setPivotX(e.getX());v.setPivotY(e.getY());v.setScaleX(s);v.setScaleY(s);v.setTranslationX(0);v.setTranslationY(0);
    }return true;
   }
  });
  Button toggle=btn("◐",()->{corrected=!corrected;photo.setScaleX(1);photo.setScaleY(1);photo.setTranslationX(0);photo.setTranslationY(0);render.run();});toggle.setTextSize(25);toggle.setContentDescription("ALTERNAR ORIGINAL Y CORREGIDA");
  frame.addView(toggle,new FrameLayout.LayoutParams(dp(52),dp(52),Gravity.CENTER_VERTICAL|Gravity.END));
  Button turn=btn("↻",()->{
   if(!corrected)return;
   try{after=InvoiceReader.rotate(after,90);photo.setScaleX(1);photo.setScaleY(1);photo.setTranslationX(0);photo.setTranslationY(0);render.run();}
   catch(OutOfMemoryError e){label.setText("MEMORIA INSUFICIENTE PARA GIRAR");}
  });turn.setTextSize(24);turn.setContentDescription("GIRAR RECIBO");
  frame.addView(turn,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.END|Gravity.BOTTOM));
  EditText supplier=new EditText(this);supplier.setHint("EMPRESA O DISTRIBUIDORA");supplier.setSingleLine(true);
  supplier.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.AllCaps(),new android.text.InputFilter.LengthFilter(90)});
  supplier.setText(guess.name);supplier.setSelectAllOnFocus(true);supplier.setGravity(17);box.addView(supplier);
  if(!guess.nit.isEmpty())supplier.setOnLongClickListener(v->{
   String text=supplier.getText().toString().trim().toUpperCase(Locale.ROOT);
   if(text.isEmpty())return false;
   prefs.edit().putString("issuer."+guess.nit,text).apply();
   Toast.makeText(this,"EMPRESA RECORDADA · "+guess.nit,Toast.LENGTH_SHORT).show();return true;
  });
  LinearLayout row=new LinearLayout(this);box.addView(row);
  add(row,btn("VOLVER",d::dismiss),1);
  add(row,btn("SUBIR A DRIVE ↑",()->{
    String name=supplier.getText().toString().trim().toUpperCase(Locale.ROOT).replace('/','-');
    if(name.isEmpty()){supplier.setError("INDICÁ LA EMPRESA");supplier.requestFocus();return;}
    Uri u=original;Bitmap copy=corrected?after:null;
    Runnable queue=()->{
     d.dismiss();processing=busy=true;shot.setEnabled(false);
     worker.execute(()->{
      try{
       Uri send=copy==null?u:write(null,copy,"AMPHX_RECIBO_"+System.currentTimeMillis()+".jpg");
       if(!prefs.edit().putString("q"+send,name).commit())throw new IOException("SIN ESPACIO");
       Sync.schedule(this);done("EN COLA · "+name);runOnUiThread(this::refresh);
      }catch(Exception e){done(e.toString());}
     });
    };
    queue.run();
  }),2);
  box.setFocusableInTouchMode(true);box.requestFocus();
  d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  d.setOnDismissListener(v->{before=after=null;});d.setContentView(box);d.show();
 }
 void refresh(){
  int count=0;for(String key:prefs.getAll().keySet())if(key.startsWith("q"))count++;
  drive.setText((prefs.contains("account")?"DRIVE":"VINCULAR DRIVE")+" · "+count+" PEND.");
 }
 void driveMenu(){
  refresh();
  StringBuilder msg=new StringBuilder(prefs.getString("account","SIN VINCULAR")+"\n"+prefs.getString("state",""));
  for(String k:prefs.getAll().keySet())if(k.startsWith("q"))msg.append("\n"+prefs.getString(k,"")+" · "+Uri.parse(k.substring(1)).getLastPathSegment()+" PENDIENTE");
  new AlertDialog.Builder(this).setTitle("GOOGLE DRIVE").setMessage(msg).setPositiveButton("VINCULAR",(d,i)->{
   startActivityForResult(AccountManager.newChooseAccountIntent(null,null,new String[]{"com.google"},null,null,null,null),8);
  }).setNeutralButton("REINTENTAR",(d,i)->Sync.schedule(this)).setNegativeButton("CERRAR",null).show();
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==108){if(result==RESULT_OK&&data!=null)pendingImport=data.getData();return;}
  if(code!=8||result!=RESULT_OK||data==null)return;
  String name=data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);if(name==null)return;
  if(!name.equals(prefs.getString("account",name))){status("USÁ LA CUENTA YA VINCULADA");return;}
  AccountManager.get(this).getAuthToken(new Account(name,"com.google"),Sync.SCOPE,null,this,f->{
   try{
    if(f.getResult().getString(AccountManager.KEY_AUTHTOKEN)==null)throw new IOException();
    prefs.edit().putString("account",name).putString("state","AUTORIZADA").apply();refresh();Sync.schedule(this);
   }catch(Exception e){status("GOOGLE NO AUTORIZÓ EL ACCESO · "+e.getMessage());}
  },ui);
 }
}
