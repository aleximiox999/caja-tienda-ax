/* AMPHX · Módulo independiente: productos pendientes con código y fotos */
let pendienteSeleccionado = null;
let pendientesDB = null;
let lectorPend = null;
let abriendoLectorPend = false;
let sesionPend=0, filaRapidaPend=null, guardadoEnCurso=null, procesandoFotosPend=false, cerrandoPend=false, historialPend=false;
let grabandoPend = false;
let fotosNuevas = [];
let editorPendActual = null;
let moduloRecortePend = null;
const $p = id => document.getElementById(id);
const BUCKET = 'fotos-productos-amphx';
const TABLA = 'productos_pendientes_amphx';
const maxFotos = 4;

function avisoPend(texto, error=false){
 const el=$p('ampPendAviso');
 if(el){el.textContent=texto;el.dataset.error=String(error);}
}
function limpiarFotosNuevas(){
 for(const item of fotosNuevas) URL.revokeObjectURL(item.url);
 fotosNuevas=[];
 pintarFotosNuevas();
}
function pintarFotosNuevas(){
 const zona=$p('ampPendPreviews');if(!zona)return;
 zona.replaceChildren();
 for(const item of fotosNuevas){
  const card=document.createElement('div');card.className='amp-pend-foto-card';
  const img=document.createElement('img');img.src=item.url;img.alt='Fotografía nueva del producto';
  const botones=document.createElement('div');botones.className='amp-pend-foto-card-actions';
  const editar=document.createElement('button');editar.type='button';editar.textContent='✂ EDITAR FONDO';
  editar.onclick=()=>void editarFotoPend(item).catch(e=>avisoPend(e.message,true));
  const borrar=document.createElement('button');borrar.type='button';borrar.className='alt';borrar.textContent='🗑 ELIMINAR FOTO';
  borrar.onclick=()=>{
   if(grabandoPend)return;
   fotosNuevas=fotosNuevas.filter(f=>f!==item);
   URL.revokeObjectURL(item.url);pintarFotosNuevas();
  };
  const descargar=document.createElement('button');descargar.type='button';descargar.className='alt';descargar.textContent='⬇ GUARDAR EN CELULAR';
  descargar.onclick=async()=>{
   descargar.disabled=true;
   try{await descargarFotoPend(item.blob,nombreArchivoPend(item.mode||'original'));}
   catch(e){avisoPend('No se pudo descargar la foto: '+(e?.message||e),true);}
   finally{descargar.disabled=false;}
  };
  botones.append(editar,descargar,borrar);card.append(img,botones);zona.append(card);
 }
 const cuenta=$p('ampPendCuentaFotos');if(cuenta)cuenta.textContent=((filaRapidaPend?.fotos?.length||0)+fotosNuevas.length) ? ((filaRapidaPend?.fotos?.length||0)+fotosNuevas.length)+' de '+maxFotos+' fotos' : '';
}

/* Edición opcional de fotos: nunca modifica inventario, precios ni fotos persistentes. */
function prepararEditorPend(){
 let d=$p('ampPendFotoEditor');
 if(d)return d;
 const css=document.createElement('style');
 css.textContent=
 '#ampPendFotoEditor{box-sizing:border-box;width:min(96vw,540px);max-height:94dvh;overflow:auto;border:1px solid #606060;border-radius:16px;padding:12px;background:linear-gradient(145deg,#202020,#090909);color:#fff;box-shadow:0 15px 55px #0009}'+
 '#ampPendFotoEditor::backdrop{background:#000c}'+
 '#ampPendFotoEditor img{display:block;max-width:100%;width:100%;height:min(48dvh,450px);object-fit:contain;background-color:#fff;background-image:linear-gradient(45deg,#ddd 25%,transparent 25%),linear-gradient(-45deg,#ddd 25%,transparent 25%),linear-gradient(45deg,transparent 75%,#ddd 75%),linear-gradient(-45deg,transparent 75%,#ddd 75%);background-size:22px 22px;background-position:0 0,0 11px,11px -11px,-11px 0;border-radius:11px;border:1px solid #777}'+
 '#ampPendFotoEditor h3{margin:0 0 7px;color:white;font-size:15px;line-height:1.2}'+
 '#ampPendFotoEditor p{font-size:11px;color:#f0f0f0;line-height:1.3;margin:6px 0 0}'+
 '#ampPendEditorEstado:empty{display:none}'+
 '#ampPendFotoEditor .amp-foto-editor-actions{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:6px;margin-top:9px}'+
 '#ampPendFotoEditor .amp-foto-editor-actions button{width:100%;min-width:0;min-height:40px;padding:7px 4px;white-space:normal;color:white;border:1px solid #555;background:#191919;border-radius:9px;font-size:11px;line-height:1.2}'+
 '#ampPendFotoEditor #ampPendEditorRecortar,#ampPendFotoEditor #ampPendEditorBlanco{font-size:10.5px;letter-spacing:-.1px;white-space:nowrap}'+
 '#ampPendFotoEditor button:disabled{opacity:.55}'+
 '#ampPendPreviews .amp-pend-foto-card{min-width:0;max-width:100%;border:1px solid #555;border-radius:12px;padding:8px;background:#171717}'+
 '#ampPendPreviews .amp-pend-foto-card img{display:block;width:100%;height:185px;object-fit:contain;background-color:#fff;background-image:linear-gradient(45deg,#ddd 25%,transparent 25%),linear-gradient(-45deg,#ddd 25%,transparent 25%),linear-gradient(45deg,transparent 75%,#ddd 75%),linear-gradient(-45deg,transparent 75%,#ddd 75%);background-size:20px 20px;background-position:0 0,0 10px,10px -10px,-10px 0;border-radius:8px}'+
 '#ampPendPreviews .amp-pend-foto-card-actions{display:flex;gap:6px;margin-top:7px;flex-wrap:wrap}'+
 '#ampPendPreviews .amp-pend-foto-card-actions button{flex:1 1 110px;min-width:0;min-height:40px;font-size:12px;padding:8px 6px;white-space:normal}';
 document.head.append(css);
 d=document.createElement('dialog');
 d.id='ampPendFotoEditor';
 d.setAttribute('aria-label','Editar fotografía del producto');
 d.innerHTML='<h3>EDITAR FOTOGRAFÍA</h3>'+

  '<img id="ampPendEditorVista" alt="Vista previa de la fotografía, antes de guardarla">'+
  '<p id="ampPendEditorEstado" role="status" aria-live="polite"></p>'+ 
  '<div class="amp-foto-editor-actions">'+
  '<button type="button" id="ampPendEditorRecortar">✂ FONDO TRANSPARENTE</button>'+
  '<button type="button" id="ampPendEditorBlanco">□ FONDO BLANCO</button>'+
  '<button type="button" id="ampPendEditorOriginal">VER ORIGINAL</button>'+ 
  '<button type="button" id="ampPendEditorRetoque">🧽 BORRAR / RECUPERAR CON ZOOM</button>'+
  '<button type="button" id="ampPendEditorDescargar">⬇ GUARDAR EN CELULAR</button>'+
  '<button type="button" id="ampPendEditorGuardar">GUARDAR ESTA FOTO EN LA FICHA</button>'+
  '<button type="button" id="ampPendEditorCancelar">CANCELAR</button>'+
  '</div>';
 document.body.append(d);
 $p('ampPendEditorRecortar').onclick=()=>void recortarFondoPend('transparente');
 $p('ampPendEditorBlanco').onclick=()=>void recortarFondoPend('blanco');
 $p('ampPendEditorRetoque').onclick=()=>void retocarFondoManualPend();
 $p('ampPendEditorDescargar').onclick=async()=>{
  const ed=editorPendActual;if(!ed||ed.trabajando)return;
  const boton=$p('ampPendEditorDescargar');boton.disabled=true;
  try{
   await descargarFotoPend(ed.blob,nombreArchivoPend(ed.mode||'original'));
   $p('ampPendEditorEstado').textContent='Descarga solicitada. En Android, buscá la imagen en Descargas o en la Galería.';
  }catch(e){$p('ampPendEditorEstado').textContent='No se pudo descargar la foto: '+(e?.message||e);}
  finally{if(editorPendActual===ed)boton.disabled=false;}
 };
 $p('ampPendEditorOriginal').onclick=()=>{
  const ed=editorPendActual;if(!ed||ed.trabajando)return;
  cambiarPreviaEditorPend(ed,ed.item.originalBlob||ed.item.blob,'original');
  $p('ampPendEditorEstado').textContent='Foto original seleccionada. Podés guardarla sin recorte.';
 };
 $p('ampPendEditorGuardar').onclick=()=>finalizarEditorPend(true);
 $p('ampPendEditorCancelar').onclick=()=>finalizarEditorPend(false);
 d.addEventListener('cancel',e=>{e.preventDefault();finalizarEditorPend(false);});
 return d;
}
function cambiarPreviaEditorPend(ed,blob,mode){
 if(ed.previewUrl)URL.revokeObjectURL(ed.previewUrl);
 ed.previewUrl=URL.createObjectURL(blob);
 ed.blob=blob;
 ed.mode=mode||ed.mode||'original';
 $p('ampPendEditorVista').src=ed.previewUrl;
 const retocar=$p('ampPendEditorRetoque');
 if(retocar)retocar.disabled=!ed.recorteTransparente||ed.trabajando;
}
function finalizarEditorPend(guardar){
 const ed=editorPendActual;
 if(!ed||ed.trabajando)return;
 editorPendActual=null;
 if(guardar&&ed.blob!==ed.item.blob){
  URL.revokeObjectURL(ed.item.url);
  ed.item.blob=ed.blob;
  ed.item.url=URL.createObjectURL(ed.blob);
 }
 if(guardar)ed.item.mode=ed.mode;
 if(ed.previewUrl)URL.revokeObjectURL(ed.previewUrl);
 $p('ampPendFotoEditor').close();
 pintarFotosNuevas();
 ed.resolve(guardar);
}
function editarFotoPend(item){
 if(editorPendActual)return Promise.reject(new Error('Terminá de editar la fotografía anterior.'));
 prepararEditorPend();
 return new Promise(resolve=>{
  const ed={item,blob:item.blob,mode:item.mode||'original',previewUrl:null,trabajando:false,resolve,recorteTransparente:item.mode==='transparente'?item.blob:null,blanco:null};
  editorPendActual=ed;
  cambiarPreviaEditorPend(ed,item.blob,item.mode||'original');
  $p('ampPendEditorEstado').textContent='';
  for(const id of ['ampPendEditorRecortar','ampPendEditorBlanco','ampPendEditorOriginal','ampPendEditorDescargar','ampPendEditorGuardar','ampPendEditorCancelar'])$p(id).disabled=false;
  $p('ampPendEditorRetoque').disabled=!ed.recorteTransparente;
  $p('ampPendFotoEditor').showModal();
 });
}
/* Retoque manual: usa la foto original para recuperar bordes eliminados por la IA. */
async function retocarFondoManualPend(){
 const ed=editorPendActual;
 if(!ed||ed.trabajando)return;
 if(!ed.recorteTransparente){
  $p('ampPendEditorEstado').textContent='Primero elegí FONDO TRANSPARENTE o FONDO BLANCO; después tocá BORRAR / RECUPERAR.';
  return;
 }
 ed.trabajando=true;
 const botones=['ampPendEditorRecortar','ampPendEditorBlanco','ampPendEditorOriginal','ampPendEditorRetoque','ampPendEditorDescargar','ampPendEditorGuardar','ampPendEditorCancelar'];
 for(const id of botones)$p(id).disabled=true;
 try{
  const modulo=await import('./amp-retoque.js?v=20261130-retoque-1');
  const resultado=await modulo.retocarImagenPend(ed.recorteTransparente,ed.item.originalBlob||ed.item.blob);
  if(editorPendActual!==ed||!resultado)return;
  ed.recorteTransparente=await reducirFoto(resultado);
  ed.blanco=null;
  if(ed.mode==='blanco'){
   ed.blanco=await fondoBlancoPend(ed.recorteTransparente);
   cambiarPreviaEditorPend(ed,ed.blanco,'blanco');
  }else{
   cambiarPreviaEditorPend(ed,ed.recorteTransparente,'transparente');
  }
  $p('ampPendEditorEstado').textContent='Retoque aplicado. Revisá la foto y tocá GUARDAR ESTA FOTO EN LA FICHA. También podés descargarla.';
 }catch(error){
  if(editorPendActual===ed)$p('ampPendEditorEstado').textContent='No se pudo aplicar el retoque: '+(error?.message||String(error));
 }finally{
  if(editorPendActual===ed){
   ed.trabajando=false;
   for(const id of botones)$p(id).disabled=false;
   $p('ampPendEditorRetoque').disabled=!ed.recorteTransparente;
  }
 }
}

async function fondoBlancoPend(transparente){
 let bitmap=null,img=null,url=null;
 try{
  if('createImageBitmap' in window)bitmap=await createImageBitmap(transparente);
  else{url=URL.createObjectURL(transparente);img=new Image();img.src=url;await img.decode();}
  const w=bitmap?.width||img?.naturalWidth,h=bitmap?.height||img?.naturalHeight;
  if(!w||!h)throw new Error('El recorte no generó una imagen válida.');
  const escala=Math.min(1,1400/Math.max(w,h));
  const canvas=document.createElement('canvas');
  canvas.width=Math.round(w*escala);canvas.height=Math.round(h*escala);
  const ctx=canvas.getContext('2d');if(!ctx)throw new Error('No se pudo generar el fondo blanco.');
  ctx.fillStyle='#ffffff';ctx.fillRect(0,0,canvas.width,canvas.height);
  ctx.drawImage(bitmap||img,0,0,canvas.width,canvas.height);
  const webp=await new Promise(resolve=>canvas.toBlob(resolve,'image/webp',.88));
  if(!webp)throw new Error('No se pudo terminar la edición.');
  return reducirFoto(webp);
 }finally{bitmap?.close?.();if(url)URL.revokeObjectURL(url);}
}
/* Archivo PNG para la galería: conserva la transparencia incluso si la ficha almacena WebP. */
async function convertirAPngPend(blob){
 let bitmap=null,img=null,uri=null;
 try{
  if('createImageBitmap' in window)bitmap=await createImageBitmap(blob);
  else{
   uri=URL.createObjectURL(blob);img=new Image();img.src=uri;await img.decode();
  }
  const width=bitmap?.width||img?.naturalWidth;
  const height=bitmap?.height||img?.naturalHeight;
  if(!width||!height)throw new Error('No se pudo preparar la descarga.');
  const canvas=document.createElement('canvas');
  canvas.width=width;canvas.height=height;
  const ctx=canvas.getContext('2d');if(!ctx)throw new Error('No se pudo abrir la imagen.');
  ctx.clearRect(0,0,width,height);
  ctx.drawImage(bitmap||img,0,0,width,height);
  const png=await new Promise(resolve=>canvas.toBlob(resolve,'image/png'));
  if(!png)throw new Error('No se pudo convertir la imagen a PNG.');
  return png;
 }finally{bitmap?.close?.();if(uri)URL.revokeObjectURL(uri);}
}
function nombreArchivoPend(modo){
 const referencia=$p('ampPendReferencia')?.value||'PRODUCTO';
 const limpio=referencia.normalize('NFD').replace(/[\u0300-\u036f]/g,'').replace(/[^a-zA-Z0-9]+/g,'-').replace(/^-|-$/g,'').slice(0,60)||'PRODUCTO';
 return 'AMPHX-'+limpio+'-'+modo+'.png';
}
async function descargarFotoPend(blob,nombre){
 const png=blob.type==='image/png'?blob:await convertirAPngPend(blob);
 const url=URL.createObjectURL(png);
 const enlace=document.createElement('a');enlace.href=url;enlace.download=nombre||'AMPHX-PRODUCTO.png';
 enlace.style.display='none';document.body.append(enlace);enlace.click();enlace.remove();
 setTimeout(()=>URL.revokeObjectURL(url),30000);
}
async function recortarFondoPend(modo='transparente'){
 const ed=editorPendActual;if(!ed||ed.trabajando)return;
 ed.trabajando=true;
 const botones=['ampPendEditorRecortar','ampPendEditorBlanco','ampPendEditorOriginal','ampPendEditorRetoque','ampPendEditorDescargar','ampPendEditorGuardar','ampPendEditorCancelar'];
 for(const id of botones)$p(id).disabled=true;
 $p('ampPendEditorEstado').textContent='Recortando con IA… La primera vez puede necesitar Internet.';
 try{
  if(!ed.recorteTransparente){
   if(!moduloRecortePend)moduloRecortePend=import('https://esm.sh/@imgly/background-removal@1.7.0?bundle').catch(e=>{moduloRecortePend=null;throw e;});
   const modulo=await moduloRecortePend;
   const quitar=modulo.removeBackground||modulo.default;
   if(typeof quitar!=='function')throw new Error('La herramienta de recorte no está disponible.');
   // Aplicar siempre sobre la fotografía original, no sobre una foto ya editada.
   const recorte=await quitar(ed.item.originalBlob||ed.item.blob,{output:{format:'image/png'}});
   // El almacenamiento tiene límite de 2 MB: WebP mantiene alfa sin superar ese límite.
   ed.recorteTransparente=await reducirFoto(recorte);
  }
  if(editorPendActual!==ed)return;
  if(modo==='blanco'){
   if(!ed.blanco)ed.blanco=await fondoBlancoPend(ed.recorteTransparente);
   cambiarPreviaEditorPend(ed,ed.blanco,'blanco');
   $p('ampPendEditorEstado').textContent='Fondo blanco listo. Podés descargarlo o guardarlo en la ficha.';
  }else{
   cambiarPreviaEditorPend(ed,ed.recorteTransparente,'transparente');
   $p('ampPendEditorEstado').textContent='Fondo transparente listo. Los cuadros grises indican transparencia; al descargar se guarda como PNG.';
  }
 }catch(error){
  if(editorPendActual===ed)$p('ampPendEditorEstado').textContent='No se pudo quitar el fondo ('+(error?.message||'error de conexión o memoria')+'). Podés conservar la original.';
 }finally{
  if(editorPendActual===ed){
   ed.trabajando=false;
   for(const id of botones)$p(id).disabled=false;
    $p('ampPendEditorRetoque').disabled=!ed.recorteTransparente;
  }
 }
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
 if(procesandoFotosPend)return;
 procesandoFotosPend=true;
 try{
  for(const file of [...(files||[])]){
   if((filaRapidaPend?.fotos?.length||0)+fotosNuevas.length>=maxFotos){avisoPend('Máximo cuatro fotografías por producto.',true);break;}
   try{
    const blob=await reducirFoto(file);
    fotosNuevas.push({originalBlob:blob,blob,url:URL.createObjectURL(blob),mode:'original'});
   }catch(error){avisoPend('Fotografía no añadida: '+error.message,true);}
  }
  pintarFotosNuevas();
 }finally{procesandoFotosPend=false;}
 if($p('ampPendCodigo').value.trim()&&$p('ampPendReferencia').value.trim())await guardarPendiente();
}
function controlesLectorPend(activo){
 $p('ampPendEscanear').classList.toggle('hidden',activo);
 if(!activo){$p('ampPendLinterna').classList.add('hidden');$p('ampPendLinterna').setAttribute('aria-pressed','false');}
}
async function detenerPend(){
 ++sesionPend;
 const lector=lectorPend;lectorPend=null;
 if(lector){try{await lector.stop();}catch(_){}try{lector.clear();}catch(_){}}
 const z=$p('ampPendLector');if(z)z.replaceChildren();
 controlesLectorPend(false);
}
function expandirUPCEPend(c){
 if(!/^[01]\d{7}$/.test(c))return '';
 const n=c[0],d=c.slice(1,7),v=c[7],u=d[5];
 if('012'.includes(u))return n+d.slice(0,2)+u+'0000'+d.slice(2,5)+v;
 if(u==='3')return n+d.slice(0,3)+'00000'+d.slice(3,5)+v;
 if(u==='4')return n+d.slice(0,4)+'00000'+d[4]+v;
 return n+d.slice(0,5)+'0000'+u+v;
}
function lecturaCamaraPend(c,resultado){
 const f=String(resultado?.result?.format?.formatName||'').toLowerCase().replace(/[^a-z0-9]/g,'');
 if(c.length<4||c.length>80||/[\r\n]/.test(c))return false;
 if(f==='upce')return codigoEANValido(expandirUPCEPend(c));
 if(f==='ean13')return /^\d{13}$/.test(c)&&codigoEANValido(c);
 if(f==='ean8')return /^\d{8}$/.test(c)&&codigoEANValido(c);
 if(f==='upca')return /^\d{12}$/.test(c)&&codigoEANValido(c);
 if(f==='itf'&&/^\d{14}$/.test(c))return codigoEANValido(c);
 if(f==='qrcode'||f==='data_matrix'||f==='datamatrix'||f==='aztec'||f==='pdf417')return false;
 if(!f&&/^(?:\d{8}|\d{12,14})$/.test(c))return codigoEANValido(c)||codigoEANValido(expandirUPCEPend(c));
 return !/^0+$/.test(c);
}
function confirmarLecturasPend(){
 let ultima='',cuenta=0,anterior=0;
 return (c,res,t=Date.now())=>{
  if(!lecturaCamaraPend(c,res)){ultima='';cuenta=0;anterior=0;return false;}
  if(c!==ultima||t-anterior>1500){ultima=c;cuenta=1;}
  else cuenta++;
  anterior=t;return cuenta>=3;
 };
}
async function prepararBibliotecaPend(){
 if(typeof window.Html5Qrcode==='function')return;
 for(const src of ['https://cdn.jsdelivr.net/npm/html5-qrcode@2.3.8/html5-qrcode.min.js','https://cdnjs.cloudflare.com/ajax/libs/html5-qrcode/2.3.8/html5-qrcode.min.js']){
  try{await new Promise((ok,no)=>{const s=document.createElement('script');s.src=src;s.onload=ok;s.onerror=no;document.head.append(s);});if(typeof window.Html5Qrcode==='function')return;}catch(e){}
 }
 throw new Error('No se cargó el lector; escribí el código manualmente.');
}
async function iniciarLectorPend(){
 if(lectorPend||abriendoLectorPend||grabandoPend||cerrandoPend)return;
 const sesion=++sesionPend;
 abriendoLectorPend=true;controlesLectorPend(true);
 avisoPend('Apuntá la cámara al código de barras.');
 let lector=null;
 try{
  if(!window.isSecureContext||!navigator.mediaDevices?.getUserMedia)throw new Error('Abrí la página en HTTPS y autorizá la cámara.');
  await prepararBibliotecaPend();
  if(sesion!==sesionPend)return;
  const formatos=window.Html5QrcodeSupportedFormats;
  const config={verbose:false};
  if(formatos)config.formatsToSupport=['EAN_13','EAN_8','UPC_A','UPC_E','CODE_128','CODE_39','ITF','CODABAR'].map(x=>formatos[x]).filter(x=>x!==undefined);
  lector=new window.Html5Qrcode('ampPendLector',config);lectorPend=lector;
  let capturado=false;const confirmar=confirmarLecturasPend();
  await lector.start({facingMode:'environment'},{
   fps:15,videoConstraints:{facingMode:{ideal:'environment'},width:{ideal:1920},height:{ideal:1080},frameRate:{ideal:30}}
  },(texto,resultado)=>{
   if(capturado||sesion!==sesionPend)return;
   const codigo=String(texto||'').trim();
   if(!confirmar(codigo,resultado))return;
   capturado=true;
   $p('ampPendCodigo').value=codigo;
   void detenerPend();
   avisoPend('Verificá el número y escribí el nombre. Enter para guardar.');
   $p('ampPendReferencia').focus({preventScroll:true});
  },()=>{});
  if(sesion!==sesionPend){try{await lector.stop()}catch(e){}return;}
  let caps={};try{caps=lector.getRunningTrackCapabilities()||{};}catch(e){}
  if(Array.isArray(caps.focusMode)&&caps.focusMode.includes('continuous')){
   try{await lector.applyVideoConstraints({advanced:[{focusMode:'continuous'}]});}catch(e){}
  }
  if(sesion!==sesionPend)return;
  if(caps.torch){
   const b=$p('ampPendLinterna');b.classList.remove('hidden');
   b.onclick=async()=>{if(lectorPend!==lector)return;const prender=b.getAttribute('aria-pressed')!=='true';try{await lector.applyVideoConstraints({advanced:[{torch:prender}]});b.setAttribute('aria-pressed',String(prender));}catch(e){avisoPend('La linterna no está disponible.',true);}};
  }
 }catch(error){
  if(sesion===sesionPend){avisoPend('No se pudo abrir el lector: '+(error?.message||error)+'. Podés escribir el código.',true);await detenerPend();}
 }finally{abriendoLectorPend=false;if(!lectorPend)controlesLectorPend(false);}
}
function codigoEANValido(c){
 if(!/^(?:\d{8}|\d{12,14})$/.test(c)||/^0+$/.test(c))return false;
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
function tieneDatosPend(){
 return Boolean($p('ampPendCodigo').value.trim()||$p('ampPendReferencia').value.trim()||fotosNuevas.length||filaRapidaPend);
}
function reiniciarRapidoPend(){
 filaRapidaPend=null;$p('ampPendCodigo').readOnly=false;
 $p('ampPendCodigo').value='';$p('ampPendReferencia').value='';
 $p('ampPendEscanear').textContent='Escanear código';limpiarFotosNuevas();
}
async function guardarPendiente(){
 if(guardadoEnCurso)return guardadoEnCurso;
 guardadoEnCurso=(async()=>{
  const codigo=$p('ampPendCodigo').value.trim();
  const referencia=$p('ampPendReferencia').value.trim().toLocaleUpperCase('es');
  if(!tieneDatosPend())return true;
  if(codigo.length<4||codigo.length>80||!referencia||referencia.length>180){
   avisoPend('Completá el código y el nombre para guardar.',true);return false;
  }
  if(!filaRapidaPend&&/^(?:\d{8}|\d{12,14})$/.test(codigo)&&!codigoEANValido(codigo)&&!codigoEANValido(expandirUPCEPend(codigo))){
   avisoPend('El dígito de control no coincide. Revisá el código antes de guardar.',true);return false;
  }
  grabandoPend=true;
  const campos=['ampPendCodigo','ampPendReferencia','ampPendEscanear','ampPendTomarFoto','ampPendElegirFoto'];
  for(const id of campos)$p(id).disabled=true;
  try{
   await detenerPend();
   avisoPend('Guardando…');
   if(!filaRapidaPend){
    await verificarCodigo(codigo);
    const {data,error}=await pendientesDB.from(TABLA).insert({codigo_barras:codigo,nombre_referencia:referencia}).select('id,codigo_barras,nombre_referencia,fotos,estado').single();
    if(error||!data)throw error||new Error('No se confirmó el registro.');
    filaRapidaPend=data;
    $p('ampPendCodigo').readOnly=true;
   }else if(filaRapidaPend.nombre_referencia!==referencia){
    const {data,error}=await pendientesDB.from(TABLA).update({nombre_referencia:referencia,actualizado_en:new Date().toISOString()}).eq('id',filaRapidaPend.id).eq('estado','pendiente').select('id,codigo_barras,nombre_referencia,fotos,estado').single();
    if(error||!data)throw error||new Error('No se confirmó el nombre.');
    filaRapidaPend=data;
   }
   if(fotosNuevas.length){
    const existentes=filaRapidaPend.fotos||[];
    for(const archivo of fotosNuevas){
     if(!archivo.ruta)archivo.ruta=(await subirFotosDePendiente(filaRapidaPend,[archivo]))[0];
    }
    const rutas=[...existentes,...fotosNuevas.map(x=>x.ruta)];
    if(rutas.length>maxFotos)throw new Error('Máximo cuatro fotos.');
    const {data,error}=await pendientesDB.from(TABLA).update({fotos:rutas,actualizado_en:new Date().toISOString()}).eq('id',filaRapidaPend.id).eq('estado','pendiente').select('id,codigo_barras,nombre_referencia,fotos,estado').single();
    if(error||!data)throw error||new Error('No se confirmó la fotografía.');
    filaRapidaPend=data;limpiarFotosNuevas();
   }
   $p('ampPendReferencia').value=referencia;
   $p('ampPendEscanear').textContent='Otro código';
   avisoPend('Pendiente guardado.');
   await cargarPendientes();
   return true;
  }catch(err){avisoPend('No se pudo completar el guardado: '+(err?.message||err)+'. Los datos siguen en pantalla; volvé a intentar.',true);return false;}
  finally{grabandoPend=false;for(const id of campos)$p(id).disabled=false;}
 })();
 try{return await guardadoEnCurso;}finally{guardadoEnCurso=null;}
}
async function cerrarRapidoPend(esRetroceso=false){
 if(cerrandoPend)return;
 cerrandoPend=true;
 try{
  if(procesandoFotosPend||editorPendActual){avisoPend('Esperá a terminar la fotografía.',true);if(esRetroceso){history.pushState({...history.state,ampPendientes:true},'');historialPend=true;}return;}
  if(tieneDatosPend()&&!await guardarPendiente()){
   if(esRetroceso){history.pushState({...history.state,ampPendientes:true},'');historialPend=true;}
   return;
  }
  await detenerPend();reiniciarRapidoPend();
  $p('ampPendientesPanel').classList.add('hidden');
  $p('ampPendientesAbrir').setAttribute('aria-expanded','false');
  document.body.style.overflow='';
  const estaba=historialPend;historialPend=false;
  if(estaba&&!esRetroceso&&history.state?.ampPendientes)history.back();
 }finally{cerrandoPend=false;}
}
/* Acciones de fotos ya guardadas. Conservan el registro hasta confirmar cada cambio. */
function verFotoGrandePend(src,descripcion){
 const dialog=document.createElement('dialog');
 dialog.setAttribute('aria-label','Fotografía ampliada del producto');
 dialog.style.cssText='box-sizing:border-box;width:min(96vw,780px);max-height:95dvh;padding:12px;border:1px solid #666;border-radius:14px;background:#111;color:white;box-shadow:0 18px 65px #000a';
 const img=document.createElement('img');
 img.alt=descripcion||'Fotografía ampliada';img.src=src;
 img.style.cssText='display:block;width:100%;height:auto;max-height:82dvh;object-fit:contain;background:#202020;border-radius:9px';
 const cerrar=document.createElement('button');
 cerrar.type='button';cerrar.textContent='CERRAR';
 cerrar.style.cssText='display:block;margin:10px 0 0 auto;padding:10px 22px;border:1px solid #777;border-radius:9px;background:#292929;color:white;font:inherit';
 cerrar.onclick=()=>dialog.close();
 dialog.append(img,cerrar);document.body.append(dialog);
 dialog.addEventListener('close',()=>dialog.remove(),{once:true});
 dialog.addEventListener('click',e=>{if(e.target===dialog)dialog.close();});
 dialog.showModal();
}
async function sustituirFotoGuardadaPend(fila,path,archivo){
 // Primero subir la nueva imagen; luego enlazarla al pendiente y por último borrar la anterior.
 const nuevaRuta=(await subirFotosDePendiente(fila,[{blob:archivo}]))[0];
 const rutas=[...(fila.fotos||[])],indice=rutas.indexOf(path);
 if(indice<0){
  await pendientesDB.storage.from(BUCKET).remove([nuevaRuta]);
  throw new Error('La foto cambió mientras se editaba. Volvé a abrir el pendiente.');
 }
 rutas[indice]=nuevaRuta;
 const {data,error}=await pendientesDB.from(TABLA)
  .update({fotos:rutas,actualizado_en:new Date().toISOString()})
  .eq('id',fila.id).eq('estado','pendiente').select('id').single();
 if(error||!data){
  await pendientesDB.storage.from(BUCKET).remove([nuevaRuta]);
  throw new Error('No se pudo reemplazar la foto: '+(error?.message||'registro no disponible'));
 }
 const {error:limpieza}=await pendientesDB.storage.from(BUCKET).remove([path]);
 avisoPend(limpieza?'Foto reemplazada; no se pudo borrar el archivo anterior.':'Fotografía reemplazada correctamente.',!!limpieza);
 await cargarPendientes();
}
async function editarFotoGuardadaPend(fila,path,archivoOriginal){
 let archivo=archivoOriginal;
 if(!archivo){
  const {data,error}=await pendientesDB.storage.from(BUCKET).download(path);
  if(error||!data)throw new Error('No se pudo abrir la foto guardada: '+(error?.message||'imagen no disponible'));
  archivo=data;
 }
 const item={originalBlob:archivo,blob:archivo,url:URL.createObjectURL(archivo)};
 try{
  const confirmada=await editarFotoPend(item);
  if(confirmada)await sustituirFotoGuardadaPend(fila,path,item.blob);
 }finally{URL.revokeObjectURL(item.url);}
}
async function eliminarFotoGuardadaPend(fila,path){
 if(!window.confirm('¿Eliminar esta fotografía del producto «'+fila.nombre_referencia+'»? Se conservará el pendiente y su código.'))return;
 const rutas=(fila.fotos||[]).filter(p=>p!==path);
 const {data,error}=await pendientesDB.from(TABLA)
  .update({fotos:rutas,actualizado_en:new Date().toISOString()})
  .eq('id',fila.id).eq('estado','pendiente').select('id').single();
 if(error||!data)throw new Error('No se pudo eliminar la fotografía: '+(error?.message||'registro no disponible'));
 const {error:limpieza}=await pendientesDB.storage.from(BUCKET).remove([path]);
 avisoPend(limpieza?'Foto quitada del pendiente; quedó un archivo pendiente de limpieza.':'Fotografía eliminada; el producto pendiente se conserva.',!!limpieza);
 await cargarPendientes();
}
async function eliminarPendienteCompletoPend(fila){
 const confirmar=window.confirm('¿Eliminar TODO el pendiente «'+fila.nombre_referencia+'» y sus fotos? También se quitará el código de esta lista. Esta acción no se puede deshacer.');
 if(!confirmar)return;
 const {data,error}=await pendientesDB.from(TABLA).delete().eq('id',fila.id).eq('estado','pendiente').select('id').single();
 if(error||!data)throw new Error('No se pudo eliminar el producto pendiente: '+(error?.message||'registro no disponible'));
 if(pendienteSeleccionado?.id===fila.id)pendienteSeleccionado=null;
 const rutas=fila.fotos||[];
 const {error:limpieza}=rutas.length?await pendientesDB.storage.from(BUCKET).remove(rutas):{error:null};
 avisoPend(limpieza?'Pendiente eliminado. Algunas fotos requieren limpieza del almacenamiento.':'Producto pendiente eliminado por completo.',!!limpieza);
 await cargarPendientes();
}
async function fotosFirmadas(contenedor,fila){
 for(const path of (fila.fotos||[]).slice(0,maxFotos)){
  const cont=document.createElement('div');cont.className='amp-pend-foto-card';
  cont.style.cssText='min-width:0;border:1px solid #555;border-radius:12px;padding:8px;background:#171717';
  const img=document.createElement('img');
  img.alt='Foto de '+fila.nombre_referencia+'. Tocá para ampliar.';img.loading='lazy';
  img.tabIndex=0;img.setAttribute('role','button');img.setAttribute('aria-label','Ampliar fotografía de '+fila.nombre_referencia);
  img.style.cssText='display:block;width:100%;max-height:220px;object-fit:contain;cursor:zoom-in;background:#272727;border-radius:9px';
  const acciones=document.createElement('div');acciones.style.cssText='display:flex;flex-wrap:wrap;gap:6px;margin-top:8px';
  const boton=(texto,accion)=>{
   const b=document.createElement('button');b.type='button';b.textContent=texto;b.className='alt';
   b.style.cssText='flex:1 1 105px;min-width:0;min-height:40px;white-space:normal';
   b.onclick=async()=>{
    b.disabled=true;
    try{await accion();}catch(e){avisoPend(e?.message||String(e),true);}
    finally{b.disabled=false;}
   };
   acciones.append(b);return b;
  };
  img.onclick=()=>{if(img.src)verFotoGrandePend(img.src,img.alt);};
  img.onkeydown=e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();img.click();}};
  boton('🔍 AMPLIAR',async()=>{if(img.src)verFotoGrandePend(img.src,img.alt);});
  boton('✂ EDITAR FOTO',()=>editarFotoGuardadaPend(fila,path));
  const reemplazar=document.createElement('input');
  reemplazar.type='file';reemplazar.accept='image/*';reemplazar.style.display='none';
  reemplazar.setAttribute('aria-label','Elegir nueva fotografía de '+fila.nombre_referencia);
  boton('↻ REEMPLAZAR',async()=>reemplazar.click());
  reemplazar.onchange=async()=>{
   const archivo=reemplazar.files?.[0];if(!archivo)return;
   try{
    const reducida=await reducirFoto(archivo);
    await editarFotoGuardadaPend(fila,path,reducida);
   }catch(e){avisoPend('No se pudo reemplazar la fotografía: '+(e?.message||e),true);}
   finally{reemplazar.value='';}
  };
  boton('⬇ GUARDAR EN CELULAR',async()=>{
   const {data,error}=await pendientesDB.storage.from(BUCKET).download(path);
   if(error||!data)throw new Error(error?.message||'Foto no disponible');
   await descargarFotoPend(data,'AMPHX-PRODUCTO-'+path.split('/').pop().replace(/\.[^.]+$/,'')+'.png');
  });
  boton('🗑 ELIMINAR FOTO',()=>eliminarFotoGuardadaPend(fila,path));
  cont.append(img,acciones,reemplazar);contenedor.append(cont);
  const {data,error}=await pendientesDB.storage.from(BUCKET).createSignedUrl(path,600);
  if(!error&&data?.signedUrl)img.src=data.signedUrl;
  else{img.alt='No se pudo cargar la foto';avisoPend('No se pudo obtener la fotografía guardada: '+(error?.message||''),true);}
 }
}
async function agregarFotoAFila(fila,files){
 if(!files?.length)return;
 try{
  const existentes=fila.fotos||[],capacidad=Math.max(0,maxFotos-existentes.length);
  if(!capacidad){avisoPend('Ese producto ya tiene cuatro fotos.',true);return;}
  const list=[];
  for(const file of [...files].slice(0,capacidad)){
   const blob=await reducirFoto(file);
   const item={originalBlob:blob,blob,url:URL.createObjectURL(blob)};
   try{
    if(await editarFotoPend(item))list.push({blob:item.blob});
   }finally{URL.revokeObjectURL(item.url);}
  }
  if(!list.length)return;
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
  void fotosFirmadas(fotos,fila);
  const crear=document.createElement('button');crear.type='button';crear.textContent='CREAR FICHA CON ESTE CÓDIGO';
  crear.onclick=async()=>{
   if(tieneDatosPend()&&!await guardarPendiente())return;
   await cerrarRapidoPend();
   if(!$p('ampPendientesPanel').classList.contains('hidden'))return;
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
  const eliminar=document.createElement('button');eliminar.type='button';eliminar.className='alt';
  eliminar.textContent='🗑 ELIMINAR PENDIENTE COMPLETO';
  eliminar.setAttribute('aria-label','Eliminar todo el producto pendiente '+fila.nombre_referencia);
  eliminar.style.cssText='display:block;margin-top:10px;width:100%;min-height:44px;border:1px solid #955;background:#251619;color:#fff;border-radius:9px';
  eliminar.onclick=async()=>{
   eliminar.disabled=true;
   try{await eliminarPendienteCompletoPend(fila);}catch(e){avisoPend(e?.message||String(e),true);}
   finally{eliminar.disabled=false;}
  };
  card.append(eliminar);
  lista.append(card);
 }
}
/* Editor compartido: fichas de COSTOS y productos pendientes usan las mismas herramientas. */
export async function editarFotoParaFichaAmphx(file){
 if(!file||!file.type?.startsWith('image/'))throw new Error('Elegí una fotografía válida.');
 const original=await reducirFoto(file);
 const item={originalBlob:original,blob:original,url:URL.createObjectURL(original),mode:'original'};
 try{
  const guardada=await editarFotoPend(item);
  if(!guardada)return null;
  return {blob:item.blob,modo:item.mode};
 }finally{
  URL.revokeObjectURL(item.url);
 }
}
export function iniciarPendientesAmphx(db){
 pendientesDB=db;
 const panel=$p('ampPendientesPanel'),boton=$p('ampPendientesAbrir');
 if(!panel||!boton)return;
 boton.onclick=()=>{
  if(!panel.classList.contains('hidden')){void cerrarRapidoPend();return;}
  panel.classList.remove('hidden');boton.setAttribute('aria-expanded','true');
  document.body.style.overflow='hidden';panel.scrollTop=0;
  if(!history.state?.ampPendientes){history.pushState({...history.state,ampPendientes:true},'');historialPend=true;}
  void iniciarLectorPend();void cargarPendientes();
 };
 $p('ampPendEscanear').onclick=async()=>{
  if(procesandoFotosPend||editorPendActual)return;
  if(filaRapidaPend){if(!await guardarPendiente())return;reiniciarRapidoPend();}
  await iniciarLectorPend();
 };
 $p('ampPendDetener').onclick=()=>void cerrarRapidoPend();
 $p('ampPendCodigo').onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();$p('ampPendReferencia').focus();}};
 $p('ampPendReferencia').onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();void guardarPendiente();}};
 $p('ampPendFotoCamara').onchange=async e=>{const files=[...e.target.files];e.target.value='';await agregarFotosArchivos(files);};
 $p('ampPendFotoGaleria').onchange=async e=>{const files=[...e.target.files];e.target.value='';await agregarFotosArchivos(files);};
 $p('ampPendTomarFoto').onclick=()=>{void detenerPend();$p('ampPendFotoCamara').click();};
 $p('ampPendElegirFoto').onclick=()=>{void detenerPend();$p('ampPendFotoGaleria').click();};
 document.addEventListener('visibilitychange',()=>{if(document.hidden)void detenerPend();});
 const zona=$p('ampPendientesZona');if(zona) new MutationObserver(()=>{if(zona.classList.contains('hidden')&&!panel.classList.contains('hidden')){void detenerPend();panel.classList.add('hidden');document.body.style.overflow='';historialPend=false;}}).observe(zona,{attributes:true,attributeFilter:['class']});
 window.addEventListener('popstate',()=>{if(!panel.classList.contains('hidden')){historialPend=false;void cerrarRapidoPend(true);}});
 document.addEventListener('keydown',e=>{if(e.key==='Escape'&&!panel.classList.contains('hidden')&&!editorPendActual){e.preventDefault();void cerrarRapidoPend();}});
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
