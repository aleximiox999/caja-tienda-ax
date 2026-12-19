package com.amphx.pendientes;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.io.*;

final class Creative {
 final NoteEditorActivity a;
 final EditText body;
 final LinearLayout media;
 final ArrayList<String> items=new ArrayList<>();
 final ArrayList<Integer> widths=new ArrayList<>();
 boolean pin;
 Bitmap sheet;
 int start,end;
 String[] words={"CASA MODERNA HOGAR","CASA CAMPO CABAÑA","CASA BLANCA","CASA PLAYA","TIENDA NEGOCIO","CARRITO COMPRAS","BOLSA FRUTA MERCADO","CAMIÓN ENTREGA","PERRO MASCOTA","GATO MASCOTA","CORAZÓN AMOR","REGALO","FOCO IDEA LUZ","LIBRETA NOTAS","FLORES GIRASOL","CAFÉ TAZA"};
 String[] emojis={"🏠","🏡","🏘️","🏖️","🏪","🛒","🛍️","🚚","🐶","🐱","❤️","🎁","💡","📝","🌻","☕","✅","📌","💰","🕒","📞","🔑","✨","⭐","🎂","🥤","🍎","🚗","😊","👍","🔥","⚠️"};
 int dp(int n){return a.dp(n);}
 android.graphics.drawable.GradientDrawable tile(int bg,int edge){
  android.graphics.drawable.GradientDrawable d=a.background(bg,dp(13));
  d.setStroke(Math.max(1,dp(1)),edge);return d;
 }
 void place(LinearLayout row,View view,String label,Runnable op){
  android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
  states.addState(new int[]{android.R.attr.state_pressed},tile(0xFFBCE7FC,0xFF70C4EE));
  states.addState(new int[]{android.R.attr.state_activated},tile(0xFFD6EFFF,0xFF94CDE9));
  states.addState(new int[]{},tile(0xFFFCFDFE,0xFFDCE5EC));
  view.setBackgroundTintList(null);view.setStateListAnimator(null);view.setElevation(0);
  view.setBackground(states);view.setContentDescription(label);view.setTooltipText(label);
  view.setFocusable(true);view.setOnClickListener(v->op.run());
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);
  lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(view,lp);
 }
 Button tool(LinearLayout row,String text,String label,Runnable op){
  Button b=new Button(a);b.setAllCaps(false);b.setText(text);b.setTextColor(0xFF283D4B);
  b.setSingleLine(true);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);
  b.setMinimumWidth(0);b.setMinWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
  place(row,b,label,op);b.setPadding(dp(2),0,dp(2),0);
  b.setAutoSizeTextTypeUniformWithConfiguration(10,20,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
  return b;
 }
 Button button(LinearLayout row,String s,Runnable action){return tool(row,s,s,action);}
 LinearLayout bar(LinearLayout parent){
  LinearLayout row=new LinearLayout(a);row.setBaselineAligned(false);
  parent.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
 }
 Creative(NoteEditorActivity a,LinearLayout box){
  this.a=a;body=a.body;media=new LinearLayout(a);media.setOrientation(LinearLayout.VERTICAL);a.paper.addView(media);
  load();draw();
  LinearLayout tools=bar(box);
  Button pinned=tool(tools,"📌","Fijar nota",()->{});
  updatePin(pinned);
  pinned.setOnClickListener(v->{pin=!pin;updatePin(pinned);a.changed();});
  tool(tools,"😊","Emojis",()->search(false));
  ImageView bulb=new ImageView(a);
  // The illuminated bulb is cell 12 of the same sheet used by the sticker picker.
  bulb.setImageBitmap(bitmap("s12"));bulb.setScaleType(ImageView.ScaleType.FIT_CENTER);
  place(tools,bulb,"Stickers",()->search(true));bulb.setPadding(dp(3),dp(9),dp(3),dp(9));
  tool(tools,"🖼️","Galería",()->{try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),603);}catch(Exception e){a.status.setText("No hay galería disponible");}});
  tool(tools,"📋","Pegar",()->{android.content.ClipboardManager cm=a.getSystemService(android.content.ClipboardManager.class);ClipData data=cm.getPrimaryClip();if(data==null||data.getItemCount()==0)return;ClipData.Item i=data.getItemAt(0);Uri uri=i.getUri();if(uri!=null&&"content".equals(uri.getScheme()))photo(uri);else insert(i.coerceToText(a).toString());});
  tool(tools,"🎨","Color de la nota",()->a.choose(602));
  tool(tools,"☷","Viñetas y numeración",this::lists);
  LinearLayout styles=bar(box);
  tool(styles,"🖍️","Resaltar",()->format(new BackgroundColorSpan(0xffffdc70)));
  tool(styles,"✒️","Color del texto",()->{range();a.choose(604);});
  tool(styles,"Tₓ","Quitar formato",()->format(null));
  tool(styles,"N","Negrita",()->format(new StyleSpan(Typeface.BOLD))).setTypeface(Typeface.DEFAULT,Typeface.BOLD);
  tool(styles,"K","Cursiva",()->format(new StyleSpan(Typeface.ITALIC))).setTypeface(Typeface.SERIF,Typeface.ITALIC);
  tool(styles,"A+","Agrandar texto",()->format(new RelativeSizeSpan(1.45f)));
  tool(styles,"A−","Reducir texto",()->format(new RelativeSizeSpan(.8f)));
  body.addTextChangedListener(new TextWatcher(){
   int newline=-1;
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){
    newline=count==1&&s.charAt(start)=='\n'?start:-1;
   }
   public void afterTextChanged(Editable e){
    if(newline<0)return;
    int pos=newline;newline=-1;
    NoteLists.Change change=NoteLists.enter(e.toString(),pos);
    if(change==null||e.length()+change.text.length()-(change.to-change.from)>2000)return;
    e.replace(change.from,change.to,change.text);
    body.setSelection(Math.min(e.length(),change.from+change.text.length()));
   }
  });
 }
 void updatePin(Button b){
  b.setActivated(pin);b.setContentDescription(pin?"Soltar nota":"Fijar nota");b.setTooltipText(b.getContentDescription());
 }
 void lists(){
  int l=Math.max(0,Math.min(body.getSelectionStart(),body.getSelectionEnd()));
  int r=Math.max(l,Math.max(body.getSelectionStart(),body.getSelectionEnd()));
  new AlertDialog.Builder(a).setTitle("Viñetas y numeración")
   .setItems(NoteLists.CHOICES,(d,i)->listStyle(l,r,i))
   .setNeutralButton("Quitar viñetas",(d,i)->listStyle(l,r,-1))
   .setNegativeButton("Cancelar",null).show();
 }
 void listStyle(int l,int r,int type){
  Editable e=body.getText();
  ArrayList<NoteLists.Change> edits=NoteLists.select(e.toString(),l,r,type);
  int total=e.length(),cursor=r;
  for(NoteLists.Change c:edits){
   total+=c.text.length()-(c.to-c.from);
   cursor+=c.text.length()-Math.min(c.to-c.from,r-c.from);
  }
  if(total>2000){a.status.setText("Máximo 2000 caracteres");return;}
  body.beginBatchEdit();
  try{
   for(int i=edits.size()-1;i>=0;i--){
    NoteLists.Change c=edits.get(i);
    if(c.to>c.from)e.delete(c.from,c.to);
   }
   int offset=0;
   for(NoteLists.Change c:edits){
    if(!c.text.isEmpty())e.insert(c.from+offset,c.text);
    offset+=c.text.length()-(c.to-c.from);
   }
   body.requestFocus();body.setSelection(Math.max(0,Math.min(cursor,e.length())));
  }finally{body.endBatchEdit();}
  body.post(()->a.getSystemService(android.view.inputmethod.InputMethodManager.class).showSoftInput(body,0));
 }
 void range(){start=Math.max(0,Math.min(body.getSelectionStart(),body.getSelectionEnd()));end=Math.max(start,Math.max(body.getSelectionStart(),body.getSelectionEnd()));if(start==end){start=0;end=body.length();}}
 void format(Object span){range();apply(span);}
 void apply(Object span){Editable e=body.getText();if(end>e.length()||end<=start){a.status.setText("Primero escribe o selecciona el texto");return;}
  for(CharacterStyle s:e.getSpans(start,end,CharacterStyle.class))if(supported(s)&&(span==null||s.getClass()==span.getClass()&&(!(s instanceof StyleSpan)||((StyleSpan)s).getStyle()==((StyleSpan)span).getStyle()))){
   int l=e.getSpanStart(s),r=e.getSpanEnd(s);e.removeSpan(s);
   if(l<start)e.setSpan(s,l,start,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);if(r>end)e.setSpan(decode(code(s),value(s)),end,r,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  }
  if(span!=null)e.setSpan(span,start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);a.changed();
 }
 boolean supported(Object s){return s instanceof StyleSpan||s instanceof RelativeSizeSpan||s instanceof ForegroundColorSpan||s instanceof BackgroundColorSpan;}
 int code(Object s){return s instanceof StyleSpan?0:s instanceof RelativeSizeSpan?1:s instanceof ForegroundColorSpan?2:3;}
 int value(Object s){switch(code(s)){case 0:return ((StyleSpan)s).getStyle();case 1:return Math.round(((RelativeSizeSpan)s).getSizeChange()*100);case 2:return ((ForegroundColorSpan)s).getForegroundColor();default:return ((BackgroundColorSpan)s).getBackgroundColor();}}
 Object decode(int t,int v){switch(t){case 0:return new StyleSpan(v);case 1:return new RelativeSizeSpan(v/100f);case 2:return new ForegroundColorSpan(v);default:return new BackgroundColorSpan(v);}}
 void insert(String s){body.requestFocus();int x=Math.max(0,body.getSelectionStart()),y=Math.max(0,body.getSelectionEnd());body.getText().replace(Math.min(x,y),Math.max(x,y),s);}
 String key(String s){return java.text.Normalizer.normalize(s.toUpperCase(Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","");}
 void search(boolean sticker){
  LinearLayout root=new LinearLayout(a);root.setOrientation(LinearLayout.VERTICAL);EditText q=new EditText(a);q.setHint("Buscar, por ejemplo CASA");root.addView(q);GridLayout g=new GridLayout(a);g.setColumnCount(4);ScrollView scroll=new ScrollView(a);scroll.addView(g);root.addView(scroll,new LinearLayout.LayoutParams(-1,dp(305)));
  AlertDialog dlg=new AlertDialog.Builder(a).setTitle(sticker?"STICKERS":"EMOJIS").setView(root).setNegativeButton("CERRAR",null).create();
  Runnable render=()->{g.removeAllViews();for(int n=0;n<(sticker?16:emojis.length);n++){
   final int i=n;String word=i<16?words[i]:new String[]{"HECHO LISTO","CHINCHETA FIJAR","DINERO","RELOJ HORA","TELÉFONO","LLAVE","BRILLO","ESTRELLA","TORTA CUMPLEAÑOS","BEBIDA","MANZANA","AUTO","FELIZ CARA","BIEN","FUEGO","ALERTA"}[i-16];
   if(!key(word).contains(key(q.getText().toString().trim())))continue;
   View v;if(sticker){ImageView iv=new ImageView(a);iv.setImageBitmap(bitmap("s"+i));v=iv;}else{TextView tv=new TextView(a);tv.setText(emojis[i]);tv.setTextSize(29);tv.setGravity(Gravity.CENTER);v=tv;}
   v.setContentDescription(word);v.setPadding(5,5,5,5);GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);lp.width=0;lp.height=dp(70);g.addView(v,lp);
   v.setOnClickListener(x->{if(sticker)add("s"+i);else insert(emojis[i]);dlg.dismiss();});
  }};
  q.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){render.run();}public void afterTextChanged(Editable e){}});
  render.run();dlg.show();
 }
 Bitmap bitmap(String ref){if(!ref.startsWith("s"))return BitmapFactory.decodeFile(new File(a.getFilesDir(),ref).getPath());
  if(sheet==null)sheet=BitmapFactory.decodeResource(a.getResources(),R.drawable.stickers);
  int i=Integer.parseInt(ref.substring(1)),w=sheet.getWidth()/4,h=sheet.getHeight()/4;return Bitmap.createBitmap(sheet,i%4*w,i/4*h,w,h);}
 void photo(Uri uri){try{if(!"content".equals(uri.getScheme()))throw new IOException();
  Bitmap bm=ImageDecoder.decodeBitmap(ImageDecoder.createSource(a.getContentResolver(),uri),(d,info,src)->{android.util.Size size=info.getSize();d.setTargetSampleSize(Math.max(1,(Math.max(size.getWidth(),size.getHeight())+767)/768));d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});
  String name="img-"+UUID.randomUUID()+".jpg";try(FileOutputStream out=a.openFileOutput(name,0)){if(!bm.compress(Bitmap.CompressFormat.JPEG,87,out))throw new IOException();}add(name);
 }catch(Exception e){a.status.setText("No se pudo abrir la imagen");}}
 void add(String ref){if(items.size()>=10){a.status.setText("Máximo 10 imágenes por nota");return;}items.add(ref);widths.add(140);draw();a.changed();}
 void draw(){media.removeAllViews();for(int n=0;n<items.size();n++){final int i=n;ImageView image=new ImageView(a);image.setImageBitmap(bitmap(items.get(i)));image.setScaleType(ImageView.ScaleType.FIT_CENTER);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(widths.get(i)));media.addView(image,lp);
  LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER);media.addView(row);
  button(row,"−",()->resize(i,-32,image));button(row,"+",()->resize(i,32,image));button(row,"QUITAR",()->{items.remove(i);widths.remove(i);draw();a.changed();});
 }}
 void resize(int i,int delta,ImageView image){widths.set(i,Math.min(320,Math.max(48,widths.get(i)+delta)));ViewGroup.LayoutParams lp=image.getLayoutParams();lp.height=dp(widths.get(i));image.setLayoutParams(lp);a.changed();}
 void save()throws Exception{
  JSONArray spans=new JSONArray();Editable e=body.getText();int offset=0;while(offset<e.length()&&e.charAt(offset)<=32)offset++;
  for(CharacterStyle s:e.getSpans(0,e.length(),CharacterStyle.class))if(supported(s))spans.put(new JSONArray().put(code(s)).put(value(s)).put(Math.max(0,e.getSpanStart(s)-offset)).put(e.getSpanEnd(s)-offset));
  JSONObject obj=new JSONObject().put("spans",spans).put("text",e.toString().trim()).put("items",new JSONArray(items)).put("sizes",new JSONArray(widths));
  if(!TabPrefs.prefs(a).edit().putBoolean("pin"+a.id,pin).putString("art"+a.id,obj.toString()).commit())throw new IOException();
 }
 void load(){if(a.id==null)return;SharedPreferences p=TabPrefs.prefs(a);pin=p.getBoolean("pin"+a.id,false);
  try{JSONObject obj=new JSONObject(p.getString("art"+a.id,"{}"));JSONArray refs=obj.getJSONArray("items"),sizes=obj.getJSONArray("sizes");
   for(int i=0;i<refs.length();i++){items.add(refs.getString(i));widths.add(sizes.getInt(i));}
   Editable e=body.getText();if(!obj.optString("text").equals(e.toString()))return;JSONArray arr=obj.getJSONArray("spans");for(int i=0;i<arr.length();i++){JSONArray s=arr.getJSONArray(i);int x=s.getInt(2),y=Math.min(e.length(),s.getInt(3));if(y>x)e.setSpan(decode(s.getInt(0),s.getInt(1)),x,y,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}
  }catch(JSONException ignored){}
 }
}
