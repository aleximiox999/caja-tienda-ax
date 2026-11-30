/* AMPHX · Módulo independiente: productos pendientes con código y fotos */
let pendienteSeleccionado = null;
let pendientesDB = null;
let lectorPend = null;
let abriendoLectorPend = false;
let grabandoPend = false;
let fotosNuevas = [];
const $p = id => document.getElementById(id);
const BUCKET = 'fotos-productos-amphx';
const TABLA = 'productos_pendientes_amphx';
const maxFotos = 4;

function avisoPend(texto, error=false){
 const el=$p('ampPendAviso');
 if(el){el.textContent=texto;el.style.color=error?'#ffd5d5':'#f7f5ef';}
}
function limpiarFotosNuevas(){
 for(const item of fotosNuevas) URL.revokeObjectURL(item.url);
 fotosNuevas=[];
 pintarFotosNuevas();
}
function pintarFotosNuevas(){
 const zona=$p('ampPendPreviews'); if(!zona)return;
 zona.replaceChildren();
 for(const [indice,item] of fotosNuevas.entries()){
  const envoltura=document.createElement('div');envoltura.className='amp-pend-foto-editable';
  const img=document.createElement('img');img.src=item.url;img.alt='Fotografía '+(indice+1)+' del producto';
  const quitar=document.createElement('button');quitar.type='button';quitar.className='alt amp-pend-eliminar-foto';
  quitar.textContent='🗑️ ELIMINAR FOTO';quitar.setAttribute('aria-label','Eliminar fotografía '+(indice+1)+' sin guardar');
  quitar.disabled=grabandoPend;
  quitar.onclick=()=>{
   if(grabandoPend)return;
   const eliminada=fotosNuevas.splice(indice,1)[0];
   if(eliminada)URL.revokeObjectURL(eliminada.url);
   pintarFotosNuevas();
   avisoPend('Fotografía eliminada de la selección. No se modificó ningún producto guardado.');
  };
  envoltura.append(img,quitar);zona.append(envoltura);
 }
 const cuenta=$p('ampPendCuentaFotos');if(cuenta)cuenta.textContent=fotosNuevas.length+' de '+maxFotos+' fotos seleccionadas';
}
async function reducirFoto(file){
 if(!file.type.startsWith('image/'))throw new Error('Seleccioná una imagen.');
 let bitmap=null,src=null,uri=null;
 try{
  if('createImageBitmap' in window) bitmap=await createImageBitmap(file);
  else{
   uri=URL.createObjectURL(file);
   src=new Image();src.src=uri;await src.decode();
  }
  const ancho=bitmap?.width||src?.naturalWidth,alto=bitmap?.height||src?.naturalHeight;
  if(!ancho||!alto)throw new Error('No se pudo leer esta fotografía.');
  const escala=Math.min(1,1400/Math.max(ancho,alto));
  const canvas=document.createElement('canvas');canvas.width=Math.max(1,Math.round(ancho*escala));canvas.height=Math.max(1,Math.round(alto*escala));
  const ctx=canvas.getContext('2d');if(!ctx)throw new Error('No se pudo preparar la fotografía.');
  ctx.drawImage(bitmap||src,0,0,canvas.width,canvas.height);
  let calidad=.82,blob;
  do{
   blob=await new Promise(resolve=>canvas.toBlob(resolve,'image/webp',calidad));
   calidad-=.13;
  }while(blob&&blob.size>1850000&&calidad>.3);
  if(!blob||blob.size>2000000)throw new Error('La fotografía es demasiado grande.');
  return blob;
 }finally{
  bitmap?.close?.();
  if(uri)URL.revokeObjectURL(uri);
 }
}
async function agregarFotosArchivos(files){
 const lista=[...files||[]];
 for(const file of lista){
  if(fotosNuevas.length>=maxFotos){avisoPend('Máximo cuatro fotografías por producto.',true);break;}
  try{
   const blob=await reducirFoto(file);
   fotosNuevas.push({blob,url:URL.createObjectURL(blob)});
  }catch(error){avisoPend('Fotografía no añadida: '+error.message,true);}
 }
 pintarFotosNuevas();
}
async function detenerPend(){
 const lector=lectorPend;lectorPend=null;
 if(lector){try{await lector.stop();}catch(_){}try{lector.clear();}catch(_){}}
 const z=$p('ampPendLector');if(z)z.replaceChildren();
}
async function iniciarLectorPend(){
 if(lectorPend||abriendoLectorPend||grabandoPend)return;
 abriendoLectorPend=true;
 avisoPend('Solicitando permiso para usar la cámara del lector independiente…');
 try{
  if(!window.isSecureContext||!navigator.mediaDevices?.getUserMedia)throw new Error('Abrí la página en HTTPS y autorizá la cámara.');
  if(typeof window.Html5Qrcode!=='function')throw new Error('No se cargó el lector; escribí el código manualmente.');
  const lector=new window.Html5Qrcode('ampPendLector',{verbose:false});lectorPend=lector;
  let capturado=false;
  await lector.start({facingMode:'environment'},{
   fps:14,videoConstraints:{facingMode:'environment',width:{ideal:1920},height:{ideal:1080}},
   qrbox:(w,h)=>({width:Math.min(340,Math.floor(w*.85)),height:Math.min(155,Math.floor(h*.5))})
  },codigo=>{
   if(capturado)return;
   capturado=true;
   $p('ampPendCodigo').value=String(codigo).trim();
   avisoPend('Código leído. Escribí una referencia y tomá las fotografías.');
   void detenerPend();
  },()=>{});
 }catch(error){
  avisoPend('No se pudo abrir el lector: '+(error?.message||error)+'. Podés escribir el código.',true);
  await detenerPend();
 }finally{abriendoLectorPend=false;}
}
function codigoEANValido(c){
 if(!/^(?:\\d{8}|\\d{12,14})$/.test(c)||/^0+$/.test(c))return false;
 let suma=0;
 for(let i=c.length-2,j=0;i>=0;i--,j++)suma+=Number(c[i])*(j%2?1:3);
 return (10-suma%10)%10===Number(c.at(-1));
}
function versionesMismoCodigo(codigo){
 if(!codigoEANValido(codigo))return [codigo];
 const canon=codigo.padStart(14,'0');
 return [...new Set([codigo,canon,...[8,12,13,14].map(n=>canon.slice(-n)).filter(x=>codigoEANValido(x)&&x.padStart(14,'0')===canon)])];
}
async function verificarCodigo(codigo){
 const codigos=versionesMismoCodigo(codigo);
 const prod=await pendientesDB.from('productos').select('id,detalles,codigo_barras').in('codigo_barras',codigos).limit(1);
 if(prod.error)throw prod.error;
 if(prod.data?.length)throw new Error('El código ya pertenece a la ficha «'+prod.data[0].detalles+'». No se guardó duplicado.');
 const pend=await pendientesDB.from(TABLA).select('id,nombre_referencia,estado').in('codigo_barras',codigos).limit(1);
 if(pend.error)throw pend.error;
 if(pend.data?.length)throw new Error('Este código ya está guardado en pendientes como «'+pend.data[0].nombre_referencia+'».');
}
async function subirFotosDePendiente(fila,archivos){
 const ruta='9'+String(fila.id).padStart(12,'0');
 const nuevas=[];
 for(const archivo of archivos){
  const nombre=(crypto.randomUUID?.()||Date.now()+'-'+Math.random().toString(36).slice(2))+'.webp';
  const path=ruta+'/'+nombre;
  const {error}=await pendientesDB.storage.from(BUCKET).upload(path,archivo.blob,{contentType:'image/webp',upsert:false,cacheControl:'3600'});
  if(error)throw new Error('Falló la carga de una foto: '+error.message);
  nuevas.push(path);
 }
 return nuevas;
}
async function guardarPendiente(){
 if(grabandoPend)return;
 const codigo=$p('ampPendCodigo').value.trim();
 const referencia=$p('ampPendReferencia').value.trim().toLocaleUpperCase('es');
 if(codigo.length<4||codigo.length>80||!referencia||referencia.length>180){
  avisoPend('Ingresá un código de 4 a 80 caracteres y un nombre o referencia (máximo 180).',true);return;
 }
 grabandoPend=true;$p('ampPendGuardar').disabled=true;
 try{
  await detenerPend();
  await verificarCodigo(codigo);
  const {data,error}=await pendientesDB.from(TABLA).insert({codigo_barras:codigo,nombre_referencia:referencia}).select('id,codigo_barras,nombre_referencia,fotos,estado').single();
  if(error)throw error;
  let fotoError='';
  if(fotosNuevas.length){
   const subidas=[];
   for(const archivo of fotosNuevas){
    try{subidas.push(...await subirFotosDePendiente(data,[archivo]));}
    catch(err){fotoError=err.message;break;}
   }
   if(subidas.length){
    const {error:actualizacion}=await pendientesDB.from(TABLA).update({fotos:subidas,actualizado_en:new Date().toISOString()}).eq('id',data.id);
    if(actualizacion)fotoError+=' No se pudo enlazar las fotos: '+actualizacion.message;
   }
  }
  $p('ampPendCodigo').value='';$p('ampPendReferencia').value='';
  limpiarFotosNuevas();
  avisoPend(fotoError?'Referencia y código guardados. Atención: '+fotoError:'Producto pendiente guardado con su referencia, código y fotos.',!!fotoError);
  await cargarPendientes();
 }catch(err){avisoPend('No se pudo guardar: '+(err?.message||err),true);}
 finally{grabandoPend=false;$p('ampPendGuardar').disabled=false;}
}
async function fotosFirmadas(contenedor,paths){
 for(const path of paths.slice(0,maxFotos)){
  const img=document.createElement('img');img.alt='Foto del producto pendiente';img.loading='lazy';
  contenedor.append(img);
  const {data,error}=await pendientesDB.storage.from(BUCKET).createSignedUrl(path,600);
  if(!error&&data?.signedUrl)img.src=data.signedUrl;
 }
}
async function agregarFotoAFila(fila,files){
 if(!files?.length)return;
 try{
  const existentes=fila.fotos||[],capacidad=Math.max(0,maxFotos-existentes.length);
  if(!capacidad){avisoPend('Ese producto ya tiene cuatro fotos.',true);return;}
  const list=[];
  for(const file of [...files].slice(0,capacidad))list.push({blob:await reducirFoto(file)});
  const rutas=await subirFotosDePendiente(fila,list);
  const {error}=await pendientesDB.from(TABLA).update({fotos:[...existentes,...rutas],actualizado_en:new Date().toISOString()}).eq('id',fila.id);
  if(error)throw error;
  avisoPend('Fotografías añadidas al producto pendiente.');await cargarPendientes();
 }catch(err){avisoPend('No se pudo añadir la foto: '+(err?.message||err),true);}
}
async function cargarPendientes(){
 const lista=$p('ampPendLista');if(!lista)return;
 lista.replaceChildren();
 const {data,error}=await pendientesDB.from(TABLA).select('id,codigo_barras,nombre_referencia,fotos,creado_en,estado').eq('estado','pendiente').order('creado_en',{ascending:false}).limit(100);
 if(error){avisoPend('No se pudo consultar la lista de pendientes: '+error.message,true);return;}
 $p('ampPendTotal').textContent='Pendientes: '+data.length+(data.length===100?' (primeros 100)':'');
 if(!data.length){const vacio=document.createElement('p');vacio.className='muted';vacio.textContent='Todavía no hay productos pendientes.';lista.append(vacio);return;}
 for(const fila of data){
  const card=document.createElement('div');card.className='amp-pend-item';
  const titulo=document.createElement('strong');titulo.textContent=fila.nombre_referencia;card.append(titulo);
  const codigo=document.createElement('small');codigo.textContent='Código: '+fila.codigo_barras;card.append(codigo);
  const fotos=document.createElement('div');fotos.className='amp-pend-fotos';card.append(fotos);
  void fotosFirmadas(fotos,fila.fotos||[]);
  const crear=document.createElement('button');crear.type='button';crear.textContent='CREAR FICHA CON ESTE CÓDIGO';
  crear.onclick=()=>{
   pendienteSeleccionado=fila;
   const form=$p('productoForm');if(!form){avisoPend('No está disponible el formulario de registro.',true);return;}
   form.elements.detalles.value=fila.nombre_referencia;
   form.elements.codigo_barras.value=fila.codigo_barras;
   form.elements.detalles.dispatchEvent(new Event('input',{bubbles:true}));
   avisoPend('Datos transferidos al formulario de COSTOS. Completá los precios y la compra. Las fotos se enlazarán al guardar.');
   $p('app').scrollIntoView({behavior:'smooth',block:'start'});
   form.elements.detalles.focus({preventScroll:true});
  };
  card.append(crear);
  if((fila.fotos||[]).length<maxFotos){
   const agregar=document.createElement('button');agregar.type='button';agregar.className='alt';agregar.textContent='AÑADIR FOTO';
   const input=document.createElement('input');input.type='file';input.accept='image/*';input.multiple=true;input.setAttribute('aria-label','Añadir fotografías');
   agregar.onclick=()=>input.click();
   input.onchange=async()=>{await agregarFotoAFila(fila,input.files);input.value='';};
   card.append(agregar,input);
  }
  lista.append(card);
 }
}
export function iniciarPendientesAmphx(db){
 pendientesDB=db;
 const panel=$p('ampPendientesPanel'),boton=$p('ampPendientesAbrir');
 if(!panel||!boton)return;
 boton.onclick=async()=>{
  const abrir=panel.classList.contains('hidden');
  panel.classList.toggle('hidden',!abrir);
  boton.setAttribute('aria-expanded',String(abrir));
  if(abrir)await cargarPendientes();else await detenerPend();
 };
 $p('ampPendEscanear').onclick=()=>void iniciarLectorPend();
 $p('ampPendDetener').onclick=()=>void detenerPend();
 $p('ampPendGuardar').onclick=()=>void guardarPendiente();
 $p('ampPendVolver').onclick=async()=>{
  if(grabandoPend)return;
  await detenerPend();
  $p('ampPendCodigo').value='';
  $p('ampPendReferencia').value='';
  limpiarFotosNuevas();
  $p('ampPendFotoCamara').value='';
  $p('ampPendFotoGaleria').value='';
  panel.classList.add('hidden');
  boton.setAttribute('aria-expanded','false');
  avisoPend('Se descartaron los datos sin guardar.');
  boton.focus();
 };
 $p('ampPendFotoCamara').onchange=async e=>{await agregarFotosArchivos(e.target.files);e.target.value='';};
 $p('ampPendFotoGaleria').onchange=async e=>{await agregarFotosArchivos(e.target.files);e.target.value='';};
 $p('ampPendTomarFoto').onclick=()=>$p('ampPendFotoCamara').click();
 $p('ampPendElegirFoto').onclick=()=>$p('ampPendFotoGaleria').click();
 document.addEventListener('visibilitychange',()=>{if(document.hidden)void detenerPend();});
 pintarFotosNuevas();
}
export async function finalizarPendienteAmphx(db,idProducto,codigoCreado){
 const fila=pendienteSeleccionado;
 if(!fila)return '';
 if(String(fila.codigo_barras)!==String(codigoCreado||''))return 'El código fue modificado: el pendiente se conserva sin enlazar.';
 pendienteSeleccionado=null;
 const avisos=[];
 try{
  if(fila.fotos?.length){
   const {error}=await db.from('productos').update({foto_path:fila.fotos[0]}).eq('id',idProducto);
   if(error)avisos.push('No se enlazó la foto principal: '+error.message);
  }
  const {error}=await db.from(TABLA).update({estado:'registrado',producto_id:idProducto,actualizado_en:new Date().toISOString()}).eq('id',fila.id).eq('estado','pendiente');
  if(error)avisos.push('El pendiente no pudo marcarse como registrado: '+error.message);
  else if($p('ampPendientesPanel')&&!$p('ampPendientesPanel').classList.contains('hidden'))void cargarPendientes();
 }catch(error){avisos.push(error?.message||String(error));}
 return avisos.length?'Aviso sobre el pendiente: '+avisos.join('; '):'Código y fotografías del pendiente asociados a la ficha.';
}
