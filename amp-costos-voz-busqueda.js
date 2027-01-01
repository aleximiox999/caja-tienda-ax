/* AMPHX: búsqueda contextual de solo lectura, compartida por los motores de voz. */
export function normal(v) {
  return String(v??'').normalize('NFD').replace(/[\u0300-\u036f]/g,'')
    .toLowerCase().replace(/(\d),(\d)/g,'$1.$2').replace(/[^a-z0-9.]+/g,' ')
    .replace(/\.(?!\d)|(?<!\d)\./g,' ').trim().replace(/\s+/g,' ');
}
const numeros={cero:0,un:1,uno:1,una:1,dos:2,tres:3,cuatro:4,cinco:5,seis:6,siete:7,ocho:8,nueve:9,diez:10,once:11,doce:12,trece:13,catorce:14,quince:15,dieciseis:16,diecisiete:17,dieciocho:18,diecinueve:19,veinte:20,veinticinco:25,treinta:30,cuarenta:40,cincuenta:50,sesenta:60,setenta:70,ochenta:80,noventa:90,cien:100,ciento:100,doscientos:200,trescientos:300,cuatrocientos:400,quinientos:500,seiscientos:600,setecientos:700,ochocientos:800,novecientos:900,mil:1000};
const unidad=/^(?:l|lt|lts|litro|litros|ml|mililitro|mililitros|cc|kg|kilo|kilos|kilogramo|kilogramos|g|gr|grs|gramo|gramos)$/;
const omit=new Set(['de','del','la','el','los','las','un','una','por','y','a','en','con']);
export function canon(v){
  let t=normal(v).replace(/\b(?:a de ese|a de es|a de s|a des|a d e s|a es|adez|adhes|ades)\b/g,'ades')
    .replace(/\bcoca\s*cola\b/g,'cocacola')
    .replace(/\bcentimetros? cubicos?\b/g,'cc').replace(/\bm l\b/g,'ml')
    .replace(/\b(\d+(?:\.\d+)?)\s*(lts?|litros?|ml|mililitros?|cc|kg|kilos?|kilogramos?|grs?|gramos?|g)\b/g,'$1 $2')
    .replace(/\bmedio litro\b/g,'500 ml').replace(/\blitro y medio\b/g,'1.5 l')
    .replace(/\b(\w+) litros? y medio\b/g,(_,n)=>((numeros[n]??Number(n))+0.5)+' l');
  const a=t.split(' '), out=[];
  for(let i=0;i<a.length;i++){
    let s=a[i];
    if(Object.hasOwn(numeros,s)&&!['un','una'].includes(s)) {
      let n=numeros[s];
      if(n>=100&&n<1000&&Object.hasOwn(numeros,a[i+1])&&numeros[a[i+1]]<100)n+=numeros[a[++i]];
      if(n>=20&&n<100&&a[i+1]==='y'&&numeros[a[i+2]]>0&&numeros[a[i+2]]<10){n+=numeros[a[i+2]];i+=2;}
      s=String(n);
    }else if(['un','una'].includes(s)&&unidad.test(a[i+1]||''))s='1';
    if(/^\d+(?:\.\d+)?$/.test(s)&&unidad.test(a[i+1]||'')){
      const u=a[++i],num=Number(s);
      if(/^(l|lt|lts|litro|litros)$/.test(u))out.push(String(Math.round(num*1000))+'ml');
      else if(/^(ml|mililitro|mililitros|cc)$/.test(u))out.push(String(num)+'ml');
      else if(/^(kg|kilo|kilos|kilogramo|kilogramos)$/.test(u))out.push(String(Math.round(num*1000))+'g');
      else out.push(String(num)+'g');
    }else if(s&&!omit.has(s))out.push(s);
  }
  return out.join(' ');
}
export function interpretar(frase){
  let t=normal(frase).replace(/\b(?:a de ese|a de es|a de s|a des|a d e s|a es|adez|adhes|ades)\b/g,'ades');
  const comandos=[
    ['margen',/\b(porcentaje(?: de (?:utilidad|ganancia))?|porcentual|margen(?: de ganancia)?|porciento|por ciento|rentabilidad)\b/g],
    ['stock',/\b(stock|existencias?|inventario|quedan|disponibles?|cantidad en tienda|cuantas unidades|cantidad)\b/g],
    ['compra',/\b(precio de compra|costo de compra|costo total|costo unitario|cuanto me costo|cuanto costo comprar|cuanto pague|costos?|coste|compra)\b/g],
    ['venta',/\b(precio de venta|precio en tienda|precio al publico|cuanto vale|cuanto cuesta|a cuanto vendo|a cuanto vendemos|vale|cuesta|vendo|vender|precio|venta)\b/g],
    ['utilidad',/\b(utilidad(?: total)?|ganancias?(?: total)?|beneficio|gano|ganamos)\b/g],
    ['proveedor',/\b(proveedor(?:es)?|distribuidor(?:a|es|as)?|suministra|empresa(?:s)?)\b/g]
  ];
  let tipo='resumen', grupo=null;
  const prov=/(?:^|\b)(?:proveedor(?:es)?|empresa(?:s)?|distribuidor(?:a|es|as)?)\b/.test(t);
  const marca=/\bmarca\b/.test(t);
  if(marca){grupo='marca';t=t.replace(/\bmarca\b/g,' ');}
  if(prov)grupo='proveedor';
  for(const [k,rx] of comandos){if(t.match(rx)&&tipo==='resumen')tipo=k;t=t.replace(rx,' ');}
  t=t.replace(/\b(encuentra|encuentrame|encontra|encontrame|busca|buscame|buscar|busco|muestra|mostrame|mostrar|dime|decime|dame|quiero|quisiera|saber|necesito|consulta|consultar|indicame|cual|cuales|cuanto|cuanta|cuantos|cuantas|que|es|son|tiene|tienen|hay|me|el|la|los|las|de|del|por|favor|producto|productos|ficha|fichas|como|se|esta|tengo|tienes|tenemos|dar|decir|su|mi|ese|esa|al)\b/g,' ').replace(/\s+/g,' ').trim();
  // Eliminar palabras de cortesía sin perder "un litro", "litro y medio" ni unidades.
  const normalAzucar=/\b(?:con azucar|normal|regular|original)\b/.test(t)&&/\b(?:coca\s*cola|cocacola)\b/.test(t);
  if(normalAzucar)t=t.replace(/\b(?:con azucar|normal|regular|original)\b/g,' ');
  const nombre=canon(t);
  return {nombre,tipo,grupo,normalAzucar};
}
function distancia(a,b){
  let prev=Array.from({length:b.length+1},(_,i)=>i), pp=null;
  for(let i=1;i<=a.length;i++){
    const row=[i];for(let j=1;j<=b.length;j++){
      row[j]=Math.min(row[j-1]+1,prev[j]+1,prev[j-1]+(a[i-1]===b[j-1]?0:1));
      if(i>1&&j>1&&a[i-1]===b[j-2]&&a[i-2]===b[j-1])row[j]=Math.min(row[j],pp[j-2]+1);
    }pp=prev;prev=row;
  }return prev[b.length];
}
function fonetica(s){return s.replace(/h/g,'').replace(/qu|k/g,'c').replace(/c(?=[ei])/g,'s').replace(/z/g,'s').replace(/v/g,'b').replace(/ll/g,'y').replace(/(.)\1+/g,'$1');}
function token(a,b){
  if(a===b)return 10;
  // Una cantidad nunca puede confundirse con otra.
  if(/\d/.test(a)||/\d/.test(b))return 0;
  if(a.length<3||b.length<3)return 0;
  if(a.length>=4&&b.startsWith(a))return 8;
  if(a.length>=4&&fonetica(a)===fonetica(b))return 7;
  const max=Math.max(a.length,b.length),d=distancia(a,b);
  if(max>=4&&d===1)return 6;
  if(max>=7&&d===2)return 5;
  return 0;
}
function puntuar(q,n){
  if(!n)return 0;
  if(q===n)return 100;
  const a=q.split(' '),b=n.split(' ');
  if(q.replaceAll(' ','').length>=5&&!/\d/.test(q)&&q.replaceAll(' ','')===n.replaceAll(' ',''))return 96;
  const usados=new Set();let total=0;
  for(const x of a){
    let mejor=0,idx=-1;
    for(let i=0;i<b.length;i++){if(usados.has(i))continue;const s=token(x,b[i]);if(s>mejor){mejor=s;idx=i;}}
    if(!mejor)return 0;
    usados.add(idx);total+=mejor;
  }
  return Math.min(94,Math.round(total/a.length*8.8+Math.min(5,a.length)-Math.min(5,Math.max(0,b.length-a.length))));
}
export function buscarContextual(frases,productos,proveedores=()=>[]) {
  const activos=productos.filter(p=>p&&p.activo!==false);
  const indice=activos.map(p=>({p,nombre:canon(p.detalles),marca:canon(p.marca),proveedores:proveedores(p).filter(Boolean)}));
  const grupos=new Map();
  for(const x of indice){
    for(const [tipo,raws] of [['marca',[x.p.marca]],['proveedor',x.proveedores]]){
      for(const raw of raws){const nombre=canon(raw);if(!nombre)continue;const key=tipo+':'+normal(raw);if(!grupos.has(key))grupos.set(key,{tipo,nombre,raw,productos:[]});if(!grupos.get(key).productos.some(p=>p.id===x.p.id))grupos.get(key).productos.push(x.p);}
    }
  }
  const candidatos=[];
  for(const [pos,frase] of [...new Set(frases.filter(Boolean))].slice(0,5).entries()){
    const i=interpretar(frase),q=i.nombre;if(q.length<2)continue;
    const tamano=q.match(/\b(grande|grandes|mediano|mediana|chico|chica|pequeno|pequena)\b/)?.[1];
    const baseNombre=tamano?q.replace(/\b(grande|grandes|mediano|mediana|chico|chica|pequeno|pequena)\b/g,' ').trim().replace(/\s+/g,' '):q;
    const porTamano=[];
    for(const x of indice){
      if(i.normalAzucar&&/\b(?:sin azucar|zero|light)\b/.test(x.nombre))continue;
      const code=String(x.p.codigo_barras??'').replace(/\s/g,'');
      let s=code&&q.replaceAll(' ','')===code?108:Math.max(puntuar(q,x.nombre),puntuar(q,[x.marca,x.nombre].filter(Boolean).join(' '))-3);
      if(s>0)candidatos.push({clase:'producto',p:x.p,s:s-pos*4,base:s,frase,...i});
      else if(tamano&&baseNombre.length>=3){
        const n=Math.max(puntuar(baseNombre,x.nombre),puntuar(baseNombre,[x.marca,x.nombre].filter(Boolean).join(' '))-3);
        const medida=x.nombre.match(/\b(\d+(?:\.\d+)?)(ml|g)\b/);
        if(n>=70&&medida)porTamano.push({x,n,medida:Number(medida[1]),unidad:medida[2]});
      }
    }
    if(tamano){
      // "Grande" es relativo al catálogo, no una unidad exacta: siempre pedir confirmación.
      for(const unidad of ['ml','g']){
        const lista=porTamano.filter(x=>x.unidad===unidad).sort((a,b)=>a.medida-b.medida);
        if(!lista.length)continue;
        const posDeseada=/^grand/.test(tamano)?lista.length-1:/^med/.test(tamano)?(lista.length-1)/2:0;
        lista.forEach((item,j)=>{
          const s=85-Math.min(12,Math.abs(j-posDeseada)*3);
          candidatos.push({clase:'producto',p:item.x.p,s:s-pos*4,base:s,frase,...i});
        });
      }
    }
    for(const g of grupos.values()){
      let s=puntuar(q,g.nombre);if(!s)continue;
      if(i.grupo===g.tipo)s+=12;
      else if(i.tipo!=='resumen')s-=12;
      else s+=2;
      candidatos.push({clase:'grupo',g,s:s-pos*4,base:s,frase,...i});
    }
  }
  candidatos.sort((a,b)=>b.s-a.s);
  const mejor=candidatos[0];if(!mejor||mejor.s<45)return null;
  // No convertir un reconocimiento dudoso en respuesta financiera sin selección.
  const seen=new Set(),opciones=[];
  for(const x of candidatos){
    if(x.s<Math.max(45,mejor.s-13))continue;
    const key=x.clase==='producto'?'p:'+x.p.id:'g:'+x.g.tipo+':'+normal(x.g.raw);
    if(seen.has(key))continue;seen.add(key);opciones.push(x);
  }
  // Una mención exacta de empresa/marca abre su grupo, sin obligar a elegir cada ficha.
  if(mejor.clase==='grupo'&&mejor.base>=100&&mejor.tipo==='resumen'&&opciones.filter(x=>x.clase==='grupo'&&x.base>=100).length===1)
    return {...mejor,opciones:[mejor],confirmar:false};
  if(mejor.clase==='grupo'&&mejor.base>=100&&mejor.grupo===mejor.g.tipo&&opciones.filter(x=>x.clase==='grupo'&&x.base>=100).length===1)
    return {...mejor,opciones:[mejor],confirmar:false};
  return {...mejor,opciones,confirmar:opciones.length!==1||mejor.base<87};
}
export function frasesCatalogo(productos,proveedores=()=>[]){
  const out=new Set(['utilidad','margen','precio de compra','precio de venta','inventario','proveedor','empresa','marca','primer producto','segundo producto']);
  // Priorizar empresas y marcas antes de los nombres de miles de fichas.
  const activos=productos.filter(p=>p&&p.activo!==false);
  for(const p of activos)for(const v of [p.marca,...proveedores(p)])if(v)out.add(String(v).trim());
  for(const p of activos)if(p.detalles)out.add(String(p.detalles).trim());
  return [...out].filter(s=>s.length>=2&&s.length<=100);
}
