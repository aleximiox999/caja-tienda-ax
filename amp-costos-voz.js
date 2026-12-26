/* TIENDA AMPHX - CONSULTAS DE COSTOS POR VOZ
   Solo lectura: usa los productos y la misma compra mas reciente que la ficha.
   No modifica inventario, costos ni precios. */
export function iniciarBuscadorVozAMPHX({obtenerProductos, buscarProductos, obtenerUltimaCompra, obtenerStock, obtenerProveedor, mostrarProducto}) {
  const barra=document.querySelector('#listado .busqueda-wrap');
  if(!barra)return;

  const style=document.createElement('style');
  style.id='amp-costos-voz-estilos';
  style.textContent=[
    '#listado .busqueda-wrap #ampVozCostosBtn{box-sizing:border-box;position:absolute!important;top:0!important;right:0!important;z-index:22!important;flex:0 0 44px!important;width:44px!important;min-width:44px!important;max-width:44px!important;height:44px!important;min-height:44px!important;padding:0!important;border:1px solid #777d86!important;border-radius:11px!important;background:linear-gradient(150deg,#3d4249,#101216 75%,#282d33)!important;color:#fff!important;-webkit-text-fill-color:#fff!important;display:flex!important;align-items:center!important;justify-content:center!important;box-shadow:inset 0 1px 1px #ffffff35!important}',
    '#listado .busqueda-wrap #ampVozCostosBtn svg{width:21px;height:21px;stroke:currentColor;fill:none;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}',
    '#listado .busqueda-wrap #ampVozCostosBtn[aria-pressed="true"]{border-color:#4e8cdb!important;background:#124780!important;box-shadow:0 0 0 2px #8ebdfd8a!important}',
    '#listado .busqueda-wrap #ampVozCostosBtn:focus-visible{outline:2px solid #84bbff!important;outline-offset:2px!important}',
    '#listado .busqueda-wrap #buscar{padding-right:58px!important}',
    '#listado #ampVozCostosPanel{box-sizing:border-box;width:100%;max-width:100%;margin:7px 0 9px;padding:10px;border:1px solid #747b84;border-radius:11px;background:#171a1e;color:#fff;-webkit-text-fill-color:#fff;box-shadow:none}',
    '#listado #ampVozCostosPanel[hidden]{display:none!important}',
    '#listado #ampVozCostosTexto{font-size:13px;font-weight:650;line-height:1.45;overflow-wrap:anywhere;white-space:normal}',
    '#listado #ampVozCostosOpciones{display:grid;gap:5px;margin-top:7px}',
    '#listado #ampVozCostosOpciones:empty{display:none}',
    '#listado #ampVozCostosOpciones button,#listado #ampVozCostosRepetir{box-sizing:border-box;width:100%!important;min-height:36px!important;height:auto!important;padding:7px 9px!important;border:1px solid #6b727c!important;border-radius:8px!important;background:#2d3138!important;color:#fff!important;-webkit-text-fill-color:#fff!important;font:650 12px system-ui,Arial!important;text-align:left!important;white-space:normal!important}',
    '#listado #ampVozCostosRepetir{width:auto!important;min-height:30px!important;margin-top:7px!important;padding:5px 9px!important;font-size:11px!important}',
    '#listado #ampVozCostosRepetir[hidden]{display:none!important}'
  ].join('\n');
  document.head.append(style);

  const boton=document.getElementById('ampVozCostosBtn')||document.createElement('button');
  boton.type='button';boton.id='ampVozCostosBtn';boton.title='CONSULTAR COSTOS POR VOZ';
  boton.setAttribute('aria-label','CONSULTAR COSTOS POR VOZ');
  boton.setAttribute('aria-pressed','false');
  boton.setAttribute('aria-controls','ampVozCostosPanel');
  boton.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="9" y="2" width="6" height="13" rx="3"></rect><path d="M5 10a7 7 0 0 0 14 0M12 17v5M8 22h8"></path></svg>';
  if(!boton.isConnected)barra.insertBefore(boton,barra.querySelector('#sugerencias'));

  const panel=document.createElement('div');panel.id='ampVozCostosPanel';panel.hidden=true;
  const texto=document.createElement('div');texto.id='ampVozCostosTexto';
  texto.setAttribute('role','status');texto.setAttribute('aria-live','polite');
  const opciones=document.createElement('div');opciones.id='ampVozCostosOpciones';
  const repetir=document.createElement('button');repetir.type='button';repetir.id='ampVozCostosRepetir';
  repetir.textContent='🔊 REPETIR RESPUESTA';repetir.hidden=true;
  panel.append(texto,opciones,repetir);
  (barra.querySelector('#sugerencias')||boton).insertAdjacentElement('afterend',panel);

  const motor=window.SpeechRecognition||window.webkitSpeechRecognition;
  const lector=typeof window.speechSynthesis!=='undefined'&&typeof window.SpeechSynthesisUtterance!=='undefined';
  let reconocimiento=null,escuchando=false,ultimoMensaje='',pendiente=null,fallo=false,resultado=false,parado=false;

  function normal(v) {return String(v??'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLocaleLowerCase('es').replace(/[^a-z0-9]+/g,' ').trim().replace(/\s+/g,' ');}
  function decir(mensaje){
    if(!lector)return;
    try {
      window.speechSynthesis.cancel();
      const u=new SpeechSynthesisUtterance(mensaje);
      u.lang='es-BO';u.rate=.97;u.pitch=1;u.volume=1;
      const voces=window.speechSynthesis.getVoices();
      u.voice=voces.find(v=>v.lang?.toLowerCase()==='es-bo')||voces.find(v=>v.lang?.toLowerCase().startsWith('es-'))||null;
      window.speechSynthesis.speak(u);
    }catch(e){console.warn('AMPHX voz: no se pudo reproducir la respuesta',e);}
  }
  function responder(mensaje,hablar=true){
    ultimoMensaje=mensaje;panel.hidden=false;texto.textContent=mensaje;
    repetir.hidden=!lector||!hablar;
    if(hablar)decir(mensaje);
  }
  repetir.addEventListener('click',()=>{if(ultimoMensaje)decir(ultimoMensaje);});
  function limpiarOpciones(){opciones.replaceChildren();pendiente=null;}
  function formato(n,max=2){return Number(n).toLocaleString('es-BO',{minimumFractionDigits:2,maximumFractionDigits:max});}
  function datos(p){
    const comp=obtenerUltimaCompra(p);
    const vent=Number(p.precio_venta);
    const cantidad=Number(comp?.unidades),total=Number(comp?.precio_compra);
    const compraValida=!!comp&&comp.precio_compra!=null&&comp.unidades!=null&&
      Number.isFinite(cantidad)&&cantidad>0&&Number.isFinite(total)&&total>=0;
    const costo=compraValida?Number((total/cantidad).toFixed(4)):null;
    const calculable=compraValida&&Number.isFinite(vent)&&vent>0;
    return {comp,venta:vent,costo,cantidad,compraTotal:total,calculable,
      utilidad:calculable?Number((vent-costo).toFixed(4)):null,
      margen:calculable?Number(((vent-costo)/vent*100).toFixed(2)):null,
      unidad:p.unidad_medida==='kg'?'kilo':'unidad'};
  }
  function interpretar(frase){
    let t=normal(frase).replace(/\ba de ese\b/g,'ades');
    const porcentaje=/\b(porcentaje|porcentual|margen|porciento|por ciento|rentabilidad)\b/.test(t);
    const stock=/\b(stock|existencias?|inventario|quedan|disponibles?|cantidad en tienda)\b/.test(t);
    const prov=/\b(proveedor|distribuidor|suministra)\b/.test(t);
    const compra=/\b(precio de compra|costo de compra|costo total|costo unitario|cuanto me costo|cuanto costo comprar)\b/.test(t);
    const venta=/\b(precio de venta|precio en tienda|precio al publico|cuanto vale|cuanto cuesta|a cuanto vendo|a cuanto vendemos)\b/.test(t);
    const utilidad=/\b(utilidad|ganancia|beneficio|gano|ganamos)\b/.test(t);
    const tipo=porcentaje?'margen':stock?'stock':prov?'proveedor':compra?'compra':venta?'venta':utilidad?'utilidad':'resumen';
    const nombre=t
      .replace(/\b(precio de compra|costo de compra|costo total|costo unitario|precio de venta|precio en tienda|precio al publico|por ciento|cantidad en tienda|cuanto me costo|cuanto costo comprar|cuanto vale|cuanto cuesta|a cuanto vendo|a cuanto vendemos)\b/g,' ')
      .replace(/\b(encuentra|encuentrame|encontra|encontrame|busca|buscame|buscar|buscame|busco|muestra|mostrame|mostrar|dime|decime|dame|quiero|quisiera|saber|necesito|consulta|consultar|cual|cuanto|cuanta|cuantos|cuantas|que|es|son|tiene|tienen|hay|me|el|la|los|las|de|del|por|favor|y|un|una|producto|productos|ficha|fichas|el|stock|existencias|existencia|inventario|quedan|disponibles|disponible|proveedor|distribuidor|suministra|porcentaje|porcentual|margen|rentabilidad|utilidad|ganancia|beneficio|gano|ganamos|precio|costo|venta|compra|total|unitario|unidades|unidad)\b/g,' ')
      .replace(/\s+/g,' ').trim();
    return {nombre,tipo};
  }
  function verFicha(p){
    try{mostrarProducto(p);}catch(e){console.warn('AMPHX voz: no se pudo enfocar la ficha',e);}
  }
  function responderProducto(p,tipo){
    limpiarOpciones();
    verFicha(p);
    const d=datos(p),nombre=String(p.detalles||'').trim();
    const monto=n=>formato(n,2)+' bolivianos';
    let respuesta='';
    if(tipo==='stock'){
      const cantidad=Number(obtenerStock(p));
      respuesta=Number.isFinite(cantidad)?'De '+nombre+' hay '+cantidad.toLocaleString('es-BO',{maximumFractionDigits:3})+' '+(p.unidad_medida==='kg'?'kilos':'unidades')+' en existencias.':
        'No puedo calcular las existencias de '+nombre+' en este momento.';
    }else if(tipo==='proveedor'){
      const proveedor=String(d.comp?.proveedor||obtenerProveedor(p)||'').trim();
      respuesta=proveedor?'El proveedor registrado de '+nombre+' es '+proveedor+'.':'No hay proveedor registrado para '+nombre+'.';
    }else if(tipo==='venta'){
      respuesta=Number.isFinite(d.venta)&&d.venta>0?'El precio de venta de '+nombre+' es '+monto(d.venta)+' por '+d.unidad+'.':'El precio de venta de '+nombre+' todavía está pendiente.';
    }else if(tipo==='compra'){
      respuesta=d.costo!==null?'El costo unitario de '+nombre+' es '+formato(d.costo,4)+' bolivianos por '+d.unidad+'.':'No hay una compra válida registrada para calcular el costo de '+nombre+'.';
    }else if(!d.calculable){
      respuesta='Todavía no puedo calcular la utilidad ni el margen de '+nombre+'. Revisá el precio de venta y la compra registrada.';
    }else if(tipo==='margen'){
      respuesta='El margen de ganancia de '+nombre+' es '+formato(d.margen,2)+' por ciento. La utilidad es '+monto(d.utilidad)+' por '+d.unidad+'.';
    }else if(tipo==='utilidad'){
      respuesta='La utilidad de '+nombre+' es '+monto(d.utilidad)+' por '+d.unidad+'. El margen es '+formato(d.margen,2)+' por ciento.';
    }else{
      respuesta=nombre+'. Precio de venta: '+monto(d.venta)+' por '+d.unidad+'. Utilidad: '+monto(d.utilidad)+' y margen: '+formato(d.margen,2)+' por ciento.';
    }
    responder(respuesta);
  }
  function elegir(listado,tipo,consulta){
    limpiarOpciones();
    pendiente={listado,tipo};
    const total=listado.length;
    responder('Encontré '+total+' productos que coinciden con '+consulta+'. Elegí uno de la lista para consultar su '+(tipo==='margen'?'margen':tipo==='stock'?'inventario':tipo==='proveedor'?'proveedor':'información')+'.');
    listado.slice(0,12).forEach((p,i)=>{
      const opc=document.createElement('button');opc.type='button';
      opc.textContent=(i+1)+'. '+String(p.detalles||'').toLocaleUpperCase('es');
      opc.addEventListener('click',()=>responderProducto(p,tipo));
      opciones.append(opc);
    });
    if(total>12){
      const ayuda=document.createElement('div');ayuda.textContent='DECÍ EL NOMBRE MÁS COMPLETO PARA AFINAR LA BÚSQUEDA.';
      ayuda.style.fontSize='11px';opciones.append(ayuda);
    }
  }
  function procesar(frase){
    const transcripcion=normal(frase);
    if(pendiente){
      const numeros={primero:1,primera:1,segundo:2,segunda:2,tercero:3,tercera:3,cuarto:4,cuarta:4,quinto:5,quinta:5};
      const opcionDicha=transcripcion.replace(/\b(?:el|la|opcion|numero|producto)\b/g,' ').trim();
      const n=Number(transcripcion.match(/\b(?:numero|opcion)\s*(\d{1,2})\b/)?.[1]||opcionDicha.match(/^\d{1,2}$/)?.[0]||numeros[opcionDicha]);
      if(n>=1&&n<=Math.min(pendiente.listado.length,12))return responderProducto(pendiente.listado[n-1],pendiente.tipo);
    }
    const {nombre,tipo}=interpretar(frase);
    if(nombre.length<2){limpiarOpciones();responder('Decime el nombre del producto y qué querés consultar. Por ejemplo: Ades, porcentaje de utilidad.');return;}
    const disponibles=obtenerProductos();
    if(!Array.isArray(disponibles)||disponibles.length===0){limpiarOpciones();responder('Aún no hay fichas cargadas. Revisá la conexión y tocá actualizar COSTOS.');return;}
    const resultados=buscarProductos(nombre).filter(p=>p&&p.activo!==false);
    if(!resultados.length){limpiarOpciones();responder('No encontré '+nombre+' en las fichas de COSTOS. Probá con otro nombre o presentación.');return;}
    const exactos=resultados.filter(p=>normal(p.detalles)===nombre);
    if(exactos.length===1)return responderProducto(exactos[0],tipo);
    if(resultados.length===1)return responderProducto(resultados[0],tipo);
    elegir(resultados,tipo,nombre);
  }
  function marcar(activo){
    escuchando=activo;boton.setAttribute('aria-pressed',String(activo));
    boton.title=activo?'DETENER ESCUCHA':'CONSULTAR COSTOS POR VOZ';
    boton.setAttribute('aria-label',boton.title);
  }
  boton.addEventListener('click',()=>{
    if(escuchando){parado=true;reconocimiento?.stop();marcar(false);responder('ESCUCHA DETENIDA.',false);return;}
    if(!motor){limpiarOpciones();responder('El reconocimiento de voz no está disponible en este navegador. Abrí COSTOS directamente en Google Chrome y permití el micrófono.',false);return;}
    if(document.getElementById('listado')?.classList.contains('hidden'))return;
    try{
      if(lector)window.speechSynthesis.cancel();
      const r=new motor();reconocimiento=r;
      r.lang='es-BO';r.continuous=false;r.interimResults=false;r.maxAlternatives=1;
      fallo=false;resultado=false;parado=false;
      r.onresult=e=>{const dicho=Array.from(e.results).map(x=>x[0]?.transcript||'').join(' ').trim();if(!dicho)return;resultado=true;marcar(false);procesar(dicho);};
      r.onerror=e=>{
        fallo=true;marcar(false);
        const err=e?.error;
        const mensaje=err==='not-allowed'||err==='service-not-allowed'?'No tengo permiso para usar el micrófono. Permitilo en los ajustes de Chrome para esta página.':
          err==='no-speech'?'No escuché ninguna frase. Tocá el micrófono e intentá otra vez.':
          err==='audio-capture'?'No se pudo acceder al micrófono del celular.':
          err==='network'?'El servicio de reconocimiento de voz necesita conexión a Internet en este navegador.':
          'No se pudo reconocer la voz. Probá de nuevo o escribí el nombre en el buscador.';
        responder(mensaje,false);
      };
      r.onend=()=>{marcar(false);if(!resultado&&!fallo&&!parado)responder('No recibí ninguna frase. Tocá el micrófono e intentá nuevamente.',false);};
      r.start();
      marcar(true);panel.hidden=false;texto.textContent=pendiente?'ESCUCHANDO… PODÉS DECIR PRIMERO, SEGUNDO O EL NOMBRE DEL PRODUCTO.':'ESCUCHANDO… DECÍ, POR EJEMPLO: ADES, PORCENTAJE DE UTILIDAD.';repetir.hidden=true;
    }catch(e){marcar(false);responder('No se pudo iniciar el micrófono. Abrí COSTOS en Chrome y verificá los permisos.',false);}
  });
  document.addEventListener('visibilitychange',()=>{
    if(document.hidden&&escuchando){parado=true;reconocimiento?.stop();marcar(false);}
  });
}
