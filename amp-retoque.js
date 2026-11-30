/* AMPHX · Retoque manual de fondos: borrar y recuperar sobre la fotografía original. */
export async function retocarImagenPend(recortada, original){
 if(!recortada||!original)throw new Error('Necesitás una foto y un recorte para retocar.');
 const cargar=async blob=>{
  if(typeof createImageBitmap==='function')return await createImageBitmap(blob);
  const u=URL.createObjectURL(blob);
  try{const img=new Image();img.src=u;await img.decode();return img;}
  finally{URL.revokeObjectURL(u);}
 };
 const base=await cargar(recortada);
 let fuente;
 try{fuente=await cargar(original);}
 catch(err){base.close?.();throw err;}
 const lienzo=document.createElement('canvas');
 lienzo.width=base.width||base.naturalWidth;
 lienzo.height=base.height||base.naturalHeight;
 if(!lienzo.width||!lienzo.height){base.close?.();fuente.close?.();throw new Error('La imagen está vacía.');}
 const ctx=lienzo.getContext('2d',{willReadFrequently:true});
 if(!ctx){base.close?.();fuente.close?.();throw new Error('El navegador no permite dibujar esta foto.');}
 ctx.drawImage(base,0,0,lienzo.width,lienzo.height);
 const fuenteCanvas=document.createElement('canvas');
 fuenteCanvas.width=lienzo.width;fuenteCanvas.height=lienzo.height;
 fuenteCanvas.getContext('2d').drawImage(fuente,0,0,lienzo.width,lienzo.height);
 base.close?.();fuente.close?.();
 const estilo=document.createElement('style');
 estilo.textContent='#ampRetoqueFoto{box-sizing:border-box;width:min(96vw,720px);max-height:96dvh;overflow:auto;border:1px solid #666;border-radius:15px;padding:15px;background:linear-gradient(145deg,#222,#090909);color:white;box-shadow:0 16px 55px #000b}'+
 '#ampRetoqueFoto::backdrop{background:#000d}'+
 '#ampRetoqueFoto .amp-ret-actions{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:7px;margin:9px 0}'+
 '#ampRetoqueFoto button{min-width:0;min-height:44px;padding:8px 5px;font-size:12px;border:1px solid #666;border-radius:9px;color:#fff;background:#252525;white-space:normal}'+
 '#ampRetoqueFoto button[aria-pressed="true"]{background:#fff;color:#111;border-color:white}'+
 '#ampRetoqueFoto label{display:block;font-size:13px;color:#eee;margin:8px 0}'+
 '#ampRetoqueFoto input[type="range"]{display:block;width:100%;accent-color:white}'+
 '#ampRetoqueFoto #ampRetZona{width:100%;height:min(53dvh,480px);overflow:auto;overscroll-behavior:contain;border:1px solid #777;border-radius:10px;background-color:#eee;background-image:linear-gradient(45deg,#ccc 25%,transparent 25%),linear-gradient(-45deg,#ccc 25%,transparent 25%),linear-gradient(45deg,transparent 75%,#ccc 75%),linear-gradient(-45deg,transparent 75%,#ccc 75%);background-size:20px 20px;background-position:0 0,0 10px,10px -10px,-10px 0}'+
 '#ampRetoqueFoto canvas{display:block;max-width:none;touch-action:none;user-select:none;cursor:crosshair}'+
 '#ampRetoqueFoto p{font-size:13px;line-height:1.4;color:#eee;margin:8px 0}'+
 '#ampRetoqueFoto .amp-ret-final{display:flex;gap:8px;margin-top:10px}'+
 '#ampRetoqueFoto .amp-ret-final button{flex:1}';
 const dialog=document.createElement('dialog');
 dialog.id='ampRetoqueFoto';dialog.setAttribute('aria-label','Borrar o recuperar partes de la fotografía');
 dialog.innerHTML='<h3 style="margin:0 0 8px">RETocar bordes de la foto</h3>'+
  '<p><b>BORRAR</b> elimina el dedo u otros restos. <b>RECUPERAR</b> devuelve partes de la foto original, como una tapa blanca. <b>MOVER</b> permite desplazar la imagen ampliada.</p>'+
  '<div class="amp-ret-actions"><button id="ampRetBorrar" type="button">🧽 BORRAR</button><button id="ampRetRecuperar" type="button">↩ RECUPERAR</button><button id="ampRetMover" type="button">✋ MOVER</button></div>'+
  '<label>ZOOM <span id="ampRetZoomTexto">100 %</span><input id="ampRetZoom" type="range" min="1" max="5" step="0.25" value="1"></label>'+
  '<label>TAMAÑO DEL PINCEL <span id="ampRetTamTexto">28 px</span><input id="ampRetTam" type="range" min="6" max="140" step="2" value="28"></label>'+
  '<div id="ampRetZona"><canvas id="ampRetCanvas" aria-label="Área de retoque de imagen"></canvas></div>'+
  '<div class="amp-ret-actions"><button id="ampRetMenos" type="button">− ZOOM</button><button id="ampRetMas" type="button">+ ZOOM</button><button id="ampRetDeshacer" type="button">↶ DESHACER</button></div>'+
  '<p id="ampRetEstado" role="status">Seleccioná BORRAR o RECUPERAR y pasá el dedo sobre la parte que querés corregir.</p>'+
  '<div class="amp-ret-final"><button id="ampRetCancelar" type="button">CANCELAR</button><button id="ampRetAplicar" type="button">✓ APLICAR RETOQUE</button></div>';
 document.head.append(estilo);document.body.append(dialog);
 const el=id=>dialog.querySelector('#'+id);
 const pantalla=el('ampRetCanvas'),zona=el('ampRetZona'),estado=el('ampRetEstado');
 // Se pinta el mismo lienzo de trabajo en pantalla, evitando cambios de resolución al guardar.
 const pantallaCtx=pantalla.getContext('2d');
 pantalla.width=lienzo.width; pantalla.height=lienzo.height;
 const pintar=()=>{pantallaCtx.clearRect(0,0,pantalla.width,pantalla.height);pantallaCtx.drawImage(lienzo,0,0);};
 let modo='borrar',zoom=1,radio=28,arrastre=null,cerrado=false;
 const historial=[];
 const refrescarHerramienta=()=>{
  for(const x of ['borrar','recuperar','mover'])el('ampRet'+x[0].toUpperCase()+x.slice(1)).setAttribute('aria-pressed',String(modo===x));
  pantalla.style.cursor=modo==='mover'?'grab':'crosshair';
  estado.textContent=modo==='borrar'?'BORRAR: pasá el dedo sobre el resto que quieras quitar.':modo==='recuperar'?'RECUPERAR: pintá sobre la tapa o borde eliminado; se tomará de la foto original.':'MOVER: arrastrá la foto para llegar a otra zona.';
 };
 const ajustarZoom=valor=>{
  const anterior=zoom;zoom=Math.min(5,Math.max(1,Number(valor)||1));
  const mitadX=(zona.scrollLeft+zona.clientWidth/2)/anterior;
  const mitadY=(zona.scrollTop+zona.clientHeight/2)/anterior;
  const ancho=Math.min(zona.clientWidth-2,lienzo.width);
  pantalla.style.width=Math.round(ancho*zoom)+'px';
  pantalla.style.height=Math.round(ancho*lienzo.height/lienzo.width*zoom)+'px';
  el('ampRetZoom').value=String(zoom);
  el('ampRetZoomTexto').textContent=Math.round(zoom*100)+' %';
  // Conservar la zona visible al cambiar el zoom.
  zona.scrollLeft=mitadX*zoom-zona.clientWidth/2;
  zona.scrollTop=mitadY*zoom-zona.clientHeight/2;
 };
 const punto=e=>{
  const r=pantalla.getBoundingClientRect();
  return {x:(e.clientX-r.left)*lienzo.width/r.width,y:(e.clientY-r.top)*lienzo.height/r.height};
 };
 const sello=(x,y)=>{
  const radio=Number(el('ampRetTam').value)/2;
  ctx.save();
  ctx.beginPath();ctx.arc(x,y,radio,0,Math.PI*2);ctx.closePath();
  if(modo==='borrar'){
   ctx.globalCompositeOperation='destination-out';ctx.fillStyle='#000';ctx.fill();
  }else{
   ctx.clip();ctx.globalCompositeOperation='source-over';ctx.drawImage(fuenteCanvas,0,0);
  }
  ctx.restore();
 };
 const segmento=(a,b)=>{
  const distancia=Math.hypot(b.x-a.x,b.y-a.y);
  const n=Math.max(1,Math.ceil(distancia/Math.max(1,radio/5)));
  for(let i=1;i<=n;i++)sello(a.x+(b.x-a.x)*i/n,a.y+(b.y-a.y)*i/n);
  pintar();
 };
 const dejar=e=>{if(!arrastre||arrastre.id!==e.pointerId)return;arrastre=null;};
 pantalla.addEventListener('pointerdown',e=>{
  if(cerrado||arrastre)return;
  if(e.pointerType==='mouse'&&e.button!==0)return;
  e.preventDefault();
  pantalla.setPointerCapture(e.pointerId);
  if(modo==='mover'){
   arrastre={id:e.pointerId,x:e.clientX,y:e.clientY,left:zona.scrollLeft,top:zona.scrollTop,mover:true};
  }else{
   if(historial.length>=6)historial.shift();
   historial.push(ctx.getImageData(0,0,lienzo.width,lienzo.height));
   const p=punto(e);arrastre={id:e.pointerId,prev:p,mover:false};sello(p.x,p.y);pintar();
  }
 });
 pantalla.addEventListener('pointermove',e=>{
  if(!arrastre||arrastre.id!==e.pointerId)return;
  e.preventDefault();
  if(arrastre.mover){
   zona.scrollLeft=arrastre.left-(e.clientX-arrastre.x);
   zona.scrollTop=arrastre.top-(e.clientY-arrastre.y);
  }else{
   const p=punto(e);segmento(arrastre.prev,p);arrastre.prev=p;
  }
 });
 pantalla.addEventListener('pointerup',dejar);
 pantalla.addEventListener('pointercancel',dejar);
 for(const herramienta of ['Borrar','Recuperar','Mover'])el('ampRet'+herramienta).onclick=()=>{modo=herramienta.toLowerCase();refrescarHerramienta();};
 el('ampRetZoom').oninput=e=>ajustarZoom(e.target.value);
 el('ampRetMenos').onclick=()=>ajustarZoom(zoom-.5);
 el('ampRetMas').onclick=()=>ajustarZoom(zoom+.5);
 el('ampRetTam').oninput=e=>{radio=Number(e.target.value);el('ampRetTamTexto').textContent=radio+' px';};
 el('ampRetDeshacer').onclick=()=>{
  const anterior=historial.pop();
  if(!anterior){estado.textContent='No hay más trazos para deshacer.';return;}
  ctx.putImageData(anterior,0,0);pintar();estado.textContent='Último trazo deshecho.';
 };
 pintar();refrescarHerramienta();
 // Resuelve una sola vez y libera el diálogo sin modificar la ficha hasta confirmar.
 return await new Promise(resolve=>{
  const terminar=resultado=>{
   if(cerrado)return;cerrado=true;
   dialog.close();dialog.remove();estilo.remove();resolve(resultado);
  };
  el('ampRetCancelar').onclick=()=>terminar(null);
  dialog.addEventListener('cancel',e=>{e.preventDefault();terminar(null);});
  el('ampRetAplicar').onclick=async()=>{
   if(arrastre){estado.textContent='Soltá el dedo antes de aplicar el retoque.';return;}
   const boton=el('ampRetAplicar');boton.disabled=true;estado.textContent='Preparando la imagen corregida…';
   try{
    const blob=await new Promise(r=>lienzo.toBlob(r,'image/webp',.9));
    if(!blob)throw new Error('No se pudo guardar el retoque.');
    terminar(blob);
   }catch(err){estado.textContent='No se pudo aplicar: '+(err.message||err);boton.disabled=false;}
  };
  dialog.showModal();
  requestAnimationFrame(()=>ajustarZoom(1));
 });
}
