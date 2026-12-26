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

  const numerosHablados={un:1,una:1,uno:1,dos:2,tres:3,cuatro:4,cinco:5,seis:6,siete:7,ocho:8,nueve:9,diez:10,medio:.5,media:.5,mil:1000};
  const omitir=new Set('encuentra encuentrame encontra encontrame busca buscame buscar busco mostrar mostrame muestra dime decime dame quiero quisiera necesito saber consulta consultar indicame cual cuales cuanto cuantos cuanta cuantas que es son tiene tienen hay me el la los las de del por favor y un una uno producto productos ficha fichas stock existencias existencia inventario quedan disponible disponibles proveedor proveedores distribuidor suministra porcentaje porcentual margen rentabilidad utilidad ganancia ganancias beneficio gano ganamos precio costo costos venta compra total unitario unidad unidades cuanto vale cuesta cuestan valen como se esta tengo tienes tenemos dar decir su mi ese esa al en a'.split(' '));
  function canon(s){
    let t=normal(s);
    t=t.replace(/\b(a de ese|a de es|a de s|a d e s|a des|a es|adez|adhes)\b/g,'ades');
    t=t.replace(/\b(?:un |uno )?litro y medio\b/g,'1.5 litros');
    t=t.replace(/\b(centimetros cubicos|centimetro cubico)\b/g,'cc');
    const nums='\\d+(?:[.,]\\d+)?|un|una|uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|medio|media|mil';
    const u='mililitros?|ml|m l|cc|litros?|lts?|l';
    t=t.replace(new RegExp('\\b('+nums+')\\s*('+u+')\\b','g'),(raw,n,unidad)=>{
      const numero=Object.hasOwn(numerosHablados,n)?numerosHablados[n]:Number(n.replace(',','.'));
      if(!Number.isFinite(numero))return raw;
      const esMl=/^(?:mililitro|ml|m l|cc)/.test(unidad);
      return String(Math.round(numero*(esMl?1:1000)))+'ml';
    });
    t=t.replace(/\b(litro|litros)\b/g,'1000ml');
    return t.replace(/\s+/g,' ').trim();
  }
  function interpretar(frase){
    const t=canon(frase);
    const tipo=/\b(porcentaje|porcentual|margen|porciento|por ciento|rentabilidad)\b/.test(t)?'margen':
      /\b(stock|existencias?|inventario|quedan|disponibles?)\b/.test(t)?'stock':
      /\b(proveedor|proveedores|distribuidor|suministra)\b/.test(t)?'proveedor':
      /\b(costo|costos|coste|compra|cuanto pague)\b/.test(t)?'compra':
      /\b(precio|vale|cuesta|vender|vendo|venta)\b/.test(t)?'venta':
      /\b(utilidad|ganancia|ganancias|beneficio|gano|ganamos)\b/.test(t)?'utilidad':'resumen';
    const palabras=t.split(' ').filter(x=>x&&!omitir.has(x));
    const grande=palabras.some(x=>['grande','grandes'].includes(x));
    const pequeno=palabras.some(x=>['pequeno','pequena','chico','chica'].includes(x));
    const tokens=palabras.filter(x=>!['grande','grandes','pequeno','pequena','chico','chica'].includes(x));
    return {nombre:tokens.join(' '),tokens,grande,pequeno,tipo};
  }
  function distancia(a,b,limite){
    if(Math.abs(a.length-b.length)>limite)return limite+1;
    let antes=Array.from({length:b.length+1},(_,j)=>j);
    for(let i=1;i<=a.length;i++){
      const ahora=[i];let minimo=i;
      for(let j=1;j<=b.length;j++){
        const n=Math.min(antes[j]+1,ahora[j-1]+1,antes[j-1]+(a[i-1]===b[j-1]?0:1));
        ahora[j]=n;minimo=Math.min(minimo,n);
      }
      if(minimo>limite)return limite+1;
      antes=ahora;
    }
    return antes[b.length];
  }
  function puntosToken(token,lista){
    if(lista.includes(token))return 40;
    if(/^\d+ml$/.test(token))return -1; // La capacidad explícita no puede confundirse con otra.
    if(token.length>=3&&lista.some(w=>w.startsWith(token)||(w.length>=3&&token.startsWith(w))))return 28;
    if(token.length>=4&&lista.some(w=>w.includes(token)||(w.length>=4&&token.includes(w))))return 20;
    if(token.length>=4&&lista.some(w=>distancia(w,token,token.length>=7?2:1)<=(token.length>=7?2:1)))return 15;
    return -1;
  }
  function buscarPorVoz(consulta,catalogo){
    if(!consulta.tokens.length)return [];
    const coincidencias=[];
    for(const p of catalogo){
      if(!p||p.activo===false)continue;
      const nombre=canon(p.detalles),partes=nombre.split(' ');
      let puntos=0;
      for(const t of consulta.tokens){
        const n=puntosToken(t,partes);
        if(n<0){puntos=-1;break;}
        puntos+=n;
      }
      if(puntos<0)continue;
      if(nombre===consulta.nombre)puntos+=160;
      else if(nombre.startsWith(consulta.nombre+' '))puntos+=70;
      else if(consulta.nombre.length>4&&nombre.includes(consulta.nombre))puntos+=35;
      puntos-=Math.max(0,partes.length-consulta.tokens.length)*2;
      const medida=Number((nombre.match(/\b(\d+)ml\b/)||[])[1])||null;
      if(consulta.grande&&medida)puntos+=Math.min(medida/150,30);
      if(consulta.pequeno&&medida)puntos+=Math.min(15000/Math.max(medida,100),30);
      coincidencias.push({p,puntos,nombre});
    }
    return coincidencias.sort((a,b)=>b.puntos-a.puntos||a.nombre.localeCompare(b.nombre,'es'));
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
    listado.slice(0,6).forEach((p,i)=>{
      const opc=document.createElement('button');opc.type='button';
      opc.textContent=(i+1)+'. '+String(p.detalles||'').toLocaleUpperCase('es');
      opc.addEventListener('click',()=>responderProducto(p,tipo));
      opciones.append(opc);
    });
    if(total>6){
      const ayuda=document.createElement('div');ayuda.textContent='DECÍ EL NOMBRE MÁS COMPLETO PARA AFINAR LA BÚSQUEDA.';
      ayuda.style.fontSize='11px';opciones.append(ayuda);
    }
  }

  function procesar(frase,alternativas=[]){
    const dicho=normal(frase);
    if(pendiente){
      const ordinales={primero:1,primera:1,segundo:2,segunda:2,tercero:3,tercera:3,cuarto:4,cuarta:4,quinto:5,quinta:5,sexto:6,sexta:6};
      const limpio=dicho.replace(/\b(?:el|la|opcion|numero|producto)\b/g,' ').trim();
      const n=Number(dicho.match(/\b(?:numero|opcion)\s*(\d{1,2})\b/)?.[1]||limpio.match(/^\d{1,2}$/)?.[0]||ordinales[limpio]);
      if(n>=1&&n<=Math.min(pendiente.listado.length,6))return responderProducto(pendiente.listado[n-1],pendiente.tipo);
    }
    const catalogo=obtenerProductos();
    if(!Array.isArray(catalogo)||!catalogo.length){limpiarOpciones();responder('Todavía no se cargaron las fichas de COSTOS.');return;}
    let mejor=null;
    for(const frasePosible of [frase,...alternativas].filter(Boolean).slice(0,5)){
      const consulta=interpretar(frasePosible),resultados=buscarPorVoz(consulta,catalogo);
      if(!resultados.length)continue;
      if(!mejor||resultados[0].puntos>mejor.resultados[0].puntos)mejor={consulta,resultados};
    }
    if(!mejor){
      limpiarOpciones();const q=interpretar(frase).nombre;
      responder(q?'No encontré una presentación que coincida con '+q+'. Probá indicando la marca y el tamaño.':'Decime el nombre del producto. Por ejemplo: Ades manzana un litro, costo.');return;
    }
    const {consulta,resultados}=mejor;
    if(resultados.length===1)return responderProducto(resultados[0].p,consulta.tipo);
    const exactos=resultados.filter(x=>x.nombre===consulta.nombre);
    if(exactos.length===1)return responderProducto(exactos[0].p,consulta.tipo);
    if(consulta.tokens.length>=2&&resultados[0].puntos-resultados[1].puntos>=32)
      return responderProducto(resultados[0].p,consulta.tipo);
    elegir(resultados.slice(0,6).map(x=>x.p),consulta.tipo,consulta.nombre);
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
      r.lang='es-BO';r.continuous=false;r.interimResults=false;r.maxAlternatives=5;
      fallo=false;resultado=false;parado=false;
      r.onresult=e=>{const opciones=Array.from(e.results?.[0]||[]).map(x=>x?.transcript||'').filter(Boolean);const dicho=opciones[0]?.trim();if(!dicho)return;resultado=true;marcar(false);procesar(dicho,opciones.slice(1));};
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
      marcar(true);panel.hidden=false;texto.textContent=pendiente?'ESCUCHANDO… PODÉS DECIR PRIMERO, SEGUNDO O EL NOMBRE DEL PRODUCTO.':'ESCUCHANDO… DECÍ, POR EJEMPLO: ADES MANZANA UN LITRO, COSTO.';repetir.hidden=true;
    }catch(e){marcar(false);responder('No se pudo iniciar el micrófono. Abrí COSTOS en Chrome y verificá los permisos.',false);}
  });
  document.addEventListener('visibilitychange',()=>{
    if(document.hidden&&escuchando){parado=true;reconocimiento?.stop();marcar(false);}
  });
}
