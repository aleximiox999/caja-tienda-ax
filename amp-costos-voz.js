import {normal,buscarContextual,frasesCatalogo} from './amp-costos-voz-busqueda.js?v=20270101-1';
import {grabarChirp,audioBase64} from './amp-costos-chirp-cliente.js?v=20270101-1';
/* TIENDA AMPHX - CONSULTAS DE COSTOS POR VOZ
   Solo lectura: usa los productos y la misma compra mas reciente que la ficha.
   No modifica inventario, costos ni precios. */
export function iniciarBuscadorVozAMPHX({obtenerProductos, obtenerUltimaCompra, obtenerStock, obtenerProveedor, obtenerProveedores, mostrarProducto, mostrarGrupo, consultarChirp}) {
  const barra=document.querySelector('#listado .amp-busqueda-registro');
  const envoltorio=barra?.closest('.busqueda-wrap');
  if(!barra||!envoltorio||document.getElementById('ampVozCostosBtn'))return;

  const style=document.createElement('style');
  style.id='amp-costos-voz-estilos';
  style.textContent=[
    '#listado .amp-busqueda-registro #ampVozCostosBtn{box-sizing:border-box;flex:0 0 44px!important;width:44px!important;min-width:44px!important;max-width:44px!important;height:44px!important;min-height:44px!important;padding:0!important;border:1px solid #777d86!important;border-radius:11px!important;background:linear-gradient(150deg,#3d4249,#101216 75%,#282d33)!important;color:#fff!important;-webkit-text-fill-color:#fff!important;display:flex!important;align-items:center!important;justify-content:center!important;box-shadow:inset 0 1px 1px #ffffff35!important}',
    '#listado .amp-busqueda-registro #ampVozCostosBtn svg{width:21px;height:21px;stroke:currentColor;fill:none;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}',
    '#listado .amp-busqueda-registro #ampVozCostosBtn[aria-pressed="true"]{border-color:#4e8cdb!important;background:#124780!important;box-shadow:0 0 0 2px #8ebdfd8a!important}',
    '#listado .amp-busqueda-registro #ampVozCostosBtn:focus-visible{outline:2px solid #84bbff!important;outline-offset:2px!important}',
    '#listado #ampVozCostosPanel{box-sizing:border-box;width:100%;max-width:100%;margin:7px 0 9px;padding:10px;border:1px solid #747b84;border-radius:11px;background:#171a1e;color:#fff;-webkit-text-fill-color:#fff;box-shadow:none}',
    '#listado #ampVozCostosPanel[hidden]{display:none!important}',
    '#listado #ampVozCostosTexto{font-size:13px;font-weight:650;line-height:1.45;overflow-wrap:anywhere;white-space:pre-line}',
    '#listado #ampVozCostosOpciones{display:grid;gap:5px;margin-top:7px}',
    '#listado #ampVozCostosOpciones:empty{display:none}',
    '#listado #ampVozCostosOpciones button,#listado #ampVozCostosRepetir{box-sizing:border-box;width:100%!important;min-height:36px!important;height:auto!important;padding:7px 9px!important;border:1px solid #6b727c!important;border-radius:8px!important;background:#2d3138!important;color:#fff!important;-webkit-text-fill-color:#fff!important;font:650 12px system-ui,Arial!important;text-align:left!important;white-space:normal!important}',
    '#listado #ampVozCostosRepetir{width:auto!important;min-height:30px!important;margin-top:7px!important;padding:5px 9px!important;font-size:11px!important}',
    '#listado #ampVozCostosRepetir[hidden]{display:none!important}'
  ].join('\n');
  document.head.append(style);

  const boton=document.createElement('button');
  boton.type='button';boton.id='ampVozCostosBtn';boton.title='CONSULTAR COSTOS POR VOZ';
  boton.setAttribute('aria-label','CONSULTAR COSTOS POR VOZ');
  boton.setAttribute('aria-pressed','false');
  boton.setAttribute('aria-controls','ampVozCostosPanel');
  boton.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true"><rect x="9" y="2" width="6" height="13" rx="3"></rect><path d="M5 10a7 7 0 0 0 14 0M12 17v5M8 22h8"></path></svg>';
  barra.append(boton);

  const panel=document.createElement('div');panel.id='ampVozCostosPanel';panel.hidden=true;
  const texto=document.createElement('div');texto.id='ampVozCostosTexto';
  texto.setAttribute('role','status');texto.setAttribute('aria-live','polite');
  const opciones=document.createElement('div');opciones.id='ampVozCostosOpciones';
  const repetir=document.createElement('button');repetir.type='button';repetir.id='ampVozCostosRepetir';
  repetir.textContent='🔊 REPETIR RESPUESTA';repetir.hidden=true;
  panel.append(texto,opciones,repetir);
  barra.insertAdjacentElement('afterend',panel);

  const motor=window.SpeechRecognition||window.webkitSpeechRecognition;
  const lector=typeof window.speechSynthesis!=='undefined'&&typeof window.SpeechSynthesisUtterance!=='undefined';
  let reconocimiento=null,escuchando=false,ultimoMensaje='',pendiente=null,turno=0,control=null,finalizar=null,ocupado=false,preferirNavegador=false,estadoChirpCache=null;
  const proveedores=p=>[...new Set([...(obtenerProveedores?.(p)||[]),obtenerProveedor(p)].filter(Boolean))];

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
  function ejecutar(x){
    limpiarOpciones();
    if(x.clase==='grupo'){
      const {g}=x;
      if(x.tipo!=='resumen'&&x.tipo!=='proveedor'){
        const lista=g.productos.slice().sort((a,b)=>String(a.detalles).localeCompare(String(b.detalles),'es'));
        mostrarGrupo?.(g.tipo,g.raw);
        return elegir(lista.map(p=>({clase:'producto',p,tipo:x.tipo})),g.raw);
      }
      mostrarGrupo?.(g.tipo,g.raw);
      return responder((g.tipo==='marca'?'Marca: ':'Proveedor: ')+g.raw+'. '+g.productos.length+' productos relacionados.');
    }
    responderProducto(x.p,x.tipo);
  }
  function elegir(listado,consulta){
    limpiarOpciones();pendiente=listado;
    responder((listado.length===1?'¿Te referís a este resultado?':'Encontré '+listado.length+' coincidencias. Elegí una.')+' · '+consulta,false);
    listado.slice(0,20).forEach((x,i)=>{
      const opc=document.createElement('button');opc.type='button';
      opc.textContent=(i+1)+'. '+(x.clase==='grupo'?x.g.tipo.toUpperCase()+': '+x.g.raw+' ('+x.g.productos.length+')':String(x.p.detalles||'')).toLocaleUpperCase('es');
      opc.addEventListener('click',()=>ejecutar(x));opciones.append(opc);
    });
    if(listado.length>20){const ayuda=document.createElement('div');ayuda.textContent='DECÍ UN NOMBRE MÁS ESPECÍFICO O USÁ EL BUSCADOR PARA VER EL RESTO.';opciones.append(ayuda);}
  }
  function procesar(frases,motorUsado){
    const limpias=frases.map(s=>String(s||'').trim()).filter(Boolean),primera=limpias[0]||'';
    if(!primera){responder('No recibí una frase. Volvé a tocar el micrófono.',false);return;}
    const dicho=normal(primera);
    if(pendiente){
      const numeros={primero:1,primera:1,segundo:2,segunda:2,tercero:3,tercera:3,cuarto:4,cuarta:4,quinto:5,quinta:5};
      const seleccion=dicho.replace(/\b(?:el|la|opcion|numero|producto)\b/g,' ').trim();
      const n=Number(seleccion.match(/^\d{1,2}$/)?.[0]||numeros[seleccion]);
      if(n>=1&&n<=Math.min(pendiente.length,20))return ejecutar(pendiente[n-1]);
    }
    const disponibles=obtenerProductos();
    if(!Array.isArray(disponibles)||!disponibles.length){limpiarOpciones();responder('Aún no hay fichas cargadas. Actualizá COSTOS.',false);return;}
    const match=buscarContextual(limpias,disponibles,proveedores);
    if(!match){limpiarOpciones();responder('ESCUCHÉ: «'+primera+'». No encontré coincidencias. Probá otro nombre o presentación.',false);return;}
    if(match.confirmar)return elegir(match.opciones,'ESCUCHÉ: «'+match.frase+'» · '+motorUsado);
    ejecutar(match);
    // La transcripción se muestra sin alterar la consulta ni lo que se dice en voz alta.
    texto.textContent='ESCUCHÉ: «'+match.frase+'» · '+motorUsado+'\n'+texto.textContent;
  }
  function marcar(activo){
    escuchando=activo;boton.setAttribute('aria-pressed',String(activo));
    boton.title=activo?'FINALIZAR DICTADO':'CONSULTAR COSTOS POR VOZ';
    boton.setAttribute('aria-label',boton.title);
  }
  function estado(mensaje){panel.hidden=false;texto.textContent=mensaje;repetir.hidden=true;}
  function terminar(id){if(id!==turno)return false;marcar(false);ocupado=false;finalizar=null;control=null;reconocimiento=null;return true;}
  function cancelar(){
    turno++;control?.abort();try{reconocimiento?.abort();}catch{}
    control=null;reconocimiento=null;finalizar=null;ocupado=false;marcar(false);
  }
  function navegador(id,{idioma='es-BO',adaptar=true}={}){
    if(!motor){terminar(id);responder('El reconocimiento de voz no está disponible en este navegador. Abrí COSTOS en Chrome.',false);return;}
    try{
      const r=new motor();reconocimiento=r;
      r.lang=idioma;r.continuous=false;r.interimResults=true;r.maxAlternatives=5;
      // El soporte de adaptación de voz depende de la versión del navegador.
      try{
        if(adaptar&&'phrases' in r&&typeof window.SpeechRecognitionPhrase==='function')
          r.phrases=frasesCatalogo(obtenerProductos(),proveedores).slice(0,100).map(s=>new window.SpeechRecognitionPhrase(s,4));
      }catch{}
      let procesado=false;
      r.onresult=e=>{
        if(id!==turno||procesado)return;
        const rs=Array.from(e.results);
        const parcial=rs.map(x=>x[0]?.transcript||'').join(' ').trim();
        if(rs.some(x=>!x.isFinal)){estado('ESCUCHANDO · NAVEGADOR: '+parcial);return;}
        const alternativas=Array.from({length:Math.min(5,Math.max(...rs.map(x=>x.length)))},(_,i)=>rs.map(x=>(x[i]||x[0])?.transcript||'').join(' ').trim());
        procesado=true;
        if(terminar(id))procesar(alternativas,'NAVEGADOR');
      };
      r.onerror=e=>{
        if(procesado||id!==turno)return;
        const err=e.error;
        if((err==='phrases-not-supported'&&adaptar)||(err==='language-not-supported'&&idioma==='es-BO')){
          procesado=true;
          // Reintenta solamente tras el fin del motor anterior.
          r.onend=()=>{if(id===turno)navegador(id,{idioma:err==='language-not-supported'?'es-US':idioma,adaptar:false});};
          estado('AJUSTANDO EL MOTOR DE RECONOCIMIENTO…');return;
        }
        if(!terminar(id))return;procesado=true;
        responder(err==='not-allowed'||err==='service-not-allowed'?'Permití el acceso al micrófono en los ajustes de Chrome.':err==='no-speech'?'No escuché ninguna frase. Volvé a tocar el micrófono.':err==='network'?'El reconocimiento del navegador necesita Internet.':'No se pudo reconocer la voz. Intentá otra vez.',false);
      };
      r.onend=()=>{if(!procesado&&terminar(id)){procesado=true;responder('No recibí una frase. Volvé a tocar el micrófono.',false);}};
      finalizar=()=>{try{r.stop();estado('PROCESANDO VOZ…');}catch{cancelar();}};
      marcar(true);estado('ESCUCHANDO · NAVEGADOR · DECÍ EL PRODUCTO O LA EMPRESA');
      try{r.start();}catch(e){if('phrases' in r){r.phrases=[];r.start();}else throw e;}
    }catch{if(terminar(id))responder('No se pudo iniciar el micrófono. Revisá los permisos de Chrome.',false);}
  }
  async function chirp(id){
    const c=new AbortController();control=c;
    try{
      marcar(true);
      const stop=await grabarChirp({
        signal:c.signal,
        alEstado:msg=>{if(id===turno)estado(msg);},
        alCancelar:()=>{},
        alError:()=>{if(terminar(id)){preferirNavegador=true;estadoChirpCache=null;responder('No se pudo grabar. Tocá el micrófono para probar el motor del navegador.',false);}},
        alAudio:async blob=>{
          if(id!==turno)return;marcar(false);estado('CHIRP 3 · INTERPRETANDO VOZ…');
          try{
            const r=await consultarChirp({accion:'transcribir',audio:await audioBase64(blob),pistas:frasesCatalogo(obtenerProductos(),proveedores).slice(0,80)});
            if(id!==turno)return;
            if(!r?.ok)throw new Error('Chirp no disponible');
            if(terminar(id))procesar(r.frases||[],'CHIRP 3');
          }catch{if(terminar(id)){preferirNavegador=true;estadoChirpCache=null;responder('Chirp 3 no respondió. Tocá el micrófono para repetir con el motor del navegador.',false);}}
        }
      });
      if(id===turno)finalizar=stop||null;
    }catch{if(terminar(id)){preferirNavegador=true;estadoChirpCache=null;responder('No se pudo iniciar Chirp 3. Verificá el permiso del micrófono y volvé a intentar.',false);}}
  }
  boton.addEventListener('click',async()=>{
    if(ocupado){if(escuchando&&finalizar){finalizar();finalizar=null;}else{cancelar();estado('DICTADO CANCELADO.');}return;}
    if(document.getElementById('listado')?.classList.contains('hidden'))return;
    if(lector)window.speechSynthesis.cancel();
    const id=++turno;ocupado=true;estado('PREPARANDO MICRÓFONO…');
    let listo=false;
    if(consultarChirp&&!preferirNavegador&&window.MediaRecorder&&navigator.mediaDevices?.getUserMedia){
      if(estadoChirpCache&&estadoChirpCache.until>Date.now())listo=estadoChirpCache.listo;
      else try{
        const r=await Promise.race([consultarChirp({accion:'estado'}),new Promise(resolve=>setTimeout(()=>resolve(null),1800))]);
        listo=r?.ok===true&&r?.disponible===true;
        if(r?.ok===true)estadoChirpCache={listo,until:Date.now()+(listo?120000:30000)};
      }catch{}
    }
    preferirNavegador=false;
    if(id!==turno)return;
    if(listo)void chirp(id);else navegador(id);
  });
  document.addEventListener('visibilitychange',()=>{if(document.hidden&&ocupado){cancelar();estado('DICTADO CANCELADO.');}});
}
