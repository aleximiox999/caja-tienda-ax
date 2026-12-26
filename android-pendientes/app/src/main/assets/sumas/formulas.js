/* AMPHX: arithmetic only; never executes user input as JavaScript. */
(function(root){
'use strict';
const MAX_R=500, MAX_C=52;
function colName(c){let s='';for(c++;c>0;c=Math.floor((c-1)/26))s=String.fromCharCode(65+(c-1)%26)+s;return s}
function colNumber(s){return [...s.toUpperCase()].reduce((n,c)=>n*26+c.charCodeAt(0)-64,0)-1}
function address(ref){
 const m=/^(\$?)([A-Z]{1,2})(\$?)([1-9]\d*)$/i.exec(ref);
 if(!m)throw Error('#REF!');const c=colNumber(m[2]),r=Number(m[4])-1;
 if(c>=MAX_C||r>=MAX_R)throw Error('#REF!');
 return {r,c,ac:!!m[1],ar:!!m[3]};
}
function key(r,c){return colName(c)+(r+1)}
function shift(formula,dr,dc){
 if(!formula.startsWith('='))return formula;
 return formula.replace(/\$?[A-Z]{1,2}\$?[1-9]\d*\b/gi,s=>{try{const a=address(s),r=a.r+(a.ar?0:dr),c=a.c+(a.ac?0:dc);
 return r<0||c<0||r>=MAX_R||c>=MAX_C?'#REF!':(a.ac?'$':'')+colName(c)+(a.ar?'$':'')+(r+1)}catch(e){return '#REF!'}});
}
function num(x){if(x===''||x==null)return 0;if(typeof x==='number'&&Number.isFinite(x))return x;
 let s=String(x).trim();if(/^[+-]?(?:\d+(?:[.,]\d*)?|[.,]\d+)$/.test(s)){const n=Number(s.replace(',','.'));if(Number.isFinite(n))return n}throw Error('#VALOR!')}
function evaluator(cells){
 const memo=new Map(),visiting=new Set();
 function calc(k){if(memo.has(k))return memo.get(k);if(visiting.has(k))throw Error('#CIRC!');
 let raw=String(cells[k]??'');if(!raw.startsWith('=')||raw.trim()==='=')return raw;
 if(raw.length>3000)throw Error('#ERROR!');visiting.add(k);
 try{let value=parse(raw.slice(1),calc);if(!Number.isFinite(value))throw Error('#NUM!');memo.set(k,value);return value}finally{visiting.delete(k)}
 }
 function display(k){try{const a=calc(k);return typeof a==='number'?String(Number(a.toPrecision(14))):a}catch(e){return /^#/.test(e.message)?e.message:'#ERROR!'}}
 return {calc,display};
}
function parse(input,calc){
 const re=/\s*(#REF!|\$?[A-Z]{1,2}\$?[1-9]\d*\b|[A-ZÁÉÍÓÚ_]+|(?:\d+(?:\.\d*)?|\.\d+)(?:E[+-]?\d+)?|[+\-*/^%():;,])/iy;
 let t=[],pos=0;while(pos<input.length){if(!input.slice(pos).trim())break;re.lastIndex=pos;let m=re.exec(input);if(!m)throw Error('#ERROR!');t.push(m[1].toUpperCase());pos=re.lastIndex}
 let i=0,peek=()=>t[i],eat=s=>peek()===s?(i++,true):false,need=s=>{if(!eat(s))throw Error('#ERROR!')};
 let isref=s=>typeof s==='string'&&/^\$?[A-Z]{1,2}\$?[1-9]\d*$/.test(s);
 function expr(){let v=term();while(peek()==='+'||peek()==='-'){let op=t[i++],n=term();v=op==='+'?v+n:v-n}return v}
 function term(){let v=unary();while(peek()==='*'||peek()==='/'){let op=t[i++],n=unary();if(op==='/'&&n===0)throw Error('#DIV/0!');v=op==='*'?v*n:v/n}return v}
 function unary(){if(eat('+'))return unary();if(eat('-'))return -unary();return power()}
 function power(){let v=primary();while(eat('%'))v/=100;if(eat('^'))v=Math.pow(v,unary());return v}
 function value(ref){let a=address(ref);return calc(key(a.r,a.c))}
 function primary(){
  if(eat('(')){let v=expr();need(')');return v}
  let s=t[i++];if(s==='#REF!')throw Error('#REF!');
  if(isref(s))return num(value(s));
  if(s&&/^\d|^\./.test(s))return Number(s);
  if(s&&/^[A-ZÁÉÍÓÚ_]+$/.test(s)){
   need('(');let vals=[];
   if(!eat(')')){do{
    if(isref(peek())&&t[i+1]===':'){
     let a=address(t[i++]);i++;let b=address(t[i++]);for(let r=Math.min(a.r,b.r);r<=Math.max(a.r,b.r);r++)for(let c=Math.min(a.c,b.c);c<=Math.max(a.c,b.c);c++){let v=calc(key(r,c));if(v!==''&&(typeof v==='number'||/^[+-]?(?:\d+(?:[.,]\d*)?|[.,]\d+)$/.test(String(v))))vals.push(num(v))}
    }else vals.push(expr());
   }while(eat(';')||eat(','));need(')')}
   switch(s){case 'SUMA':case 'SUM':return vals.reduce((a,b)=>a+b,0);case 'PROMEDIO':case 'AVERAGE':if(!vals.length)throw Error('#DIV/0!');return vals.reduce((a,b)=>a+b,0)/vals.length;case 'MIN':return vals.length?Math.min(...vals):0;case 'MAX':return vals.length?Math.max(...vals):0;case 'REDONDEAR':case 'ROUND':if(vals.length!==2||!Number.isInteger(vals[1])||Math.abs(vals[1])>14)throw Error('#VALOR!');{let p=10**vals[1];return Math.sign(vals[0])*Math.round(Math.abs(vals[0])*p+1e-10)/p;}default:throw Error('#NOMBRE?')}
  }
  throw Error('#ERROR!')
 }
 let out=expr();if(i!==t.length)throw Error('#ERROR!');return out
}
const api={MAX_R,MAX_C,colName,colNumber,key,address,shift,evaluator};
if(typeof module!=='undefined')module.exports=api;else root.AmphxFormula=api;
})(typeof window==='undefined'?globalThis:window);
