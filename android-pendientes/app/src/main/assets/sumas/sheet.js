(function(){
'use strict';
const F=window.AmphxFormula,$=id=>document.getElementById(id),make=(tag,text,cls)=>{let el=document.createElement(tag);if(text!==undefined)el.textContent=text;if(cls)el.className=cls;return el};
const bridge=window.AmphxSheets;
let books=[];try{books=JSON.parse(bridge.load());if(!Array.isArray(books))books=[]}catch(e){}
let book=null,selected={r:0,c:2},editing=false,drag=null,calendarDate=null,pinch=null,ignoreClickUntil=0;
const defaultHeaders=['FECHA','DETALLES','INGRESO (BS)','EGRESO (BS)','TOTAL (BS)'], colors=['#ffe9a8','#c8e8c2','#bee2f3','#f6cbd7','#d9c9f4'];
function save(){try{if(!bridge.save(JSON.stringify(books)))throw Error();$('status').textContent='Guardado en el dispositivo';$('status').classList.remove('error');return true}catch(e){$('status').textContent='No se pudo guardar. No cierres esta ficha.';$('status').classList.add('error');return false}}
function upper(v){return String(v??'').toLocaleUpperCase('es-BO')}
function plainUpper(v){return upper(v)}
function upperInput(input,convert){const before=input.value,after=convert(before);if(after!==before){let start=input.selectionStart,end=input.selectionEnd;input.value=after;if(start!==null&&end!==null)input.setSelectionRange(convert(before.slice(0,start)).length,convert(before.slice(0,end)).length)}return after}
function normalizeBook(b){b.title=upper(b.title);b.headers=b.headers.map(upper);for(const k of Object.keys(b.cells))b.cells[k]=plainUpper(b.cells[k])}
function name(b){return upper(b.title).trim()||'SIN TÍTULO'}
function create(){if(books.length>=500){alert('Máximo 500 fichas.');return}let b={id:String(Date.now())+'-'+Math.random().toString(36).slice(2),title:'NUEVA FICHA',color:colors[books.length%colors.length],headers:defaultHeaders.slice(),widths:[112,190,117,117,117],rows:12,zoom:100,cells:{}};books.unshift(b);save();open(b.id);$('title').select();$('title').focus()}
function home(){if(book&&!flush(true))return;book=null;closeCal();$('editor').classList.add('hidden');$('home').classList.remove('hidden');$('cards').replaceChildren();if(!books.length){$('cards').append(make('div','Tocá + FICHA para empezar','empty'));return}for(const b of books){let el=make('button',undefined,'card');el.style.background=b.color;el.append(make('strong',name(b)));let n=Object.values(b.cells).filter(x=>String(x).trim()).length;el.append(make('small',n?'Tocá para abrir la hoja':'Ficha vacía'));el.onclick=()=>open(b.id);$('cards').append(el)}}
function open(id){let b=books.find(b=>b.id===id);if(!b){home();return}book=b;normalizeBook(book);selected={r:0,c:2};editing=false;$('entry').blur();$('home').classList.add('hidden');$('editor').classList.remove('hidden');$('title').value=book.title;$('color').value=book.color;render();applyZoom(book.zoom||100);$('sheet').scrollTo(0,0);save()}
function currentKey(){return F.key(selected.r,selected.c)}
function setValue(k,v){v=plainUpper(v).trim();if(v){book.cells[k]=v}else delete book.cells[k]}
function flush(force=false){if(!book)return true;if(editing){editing=false;setValue(currentKey(),$('entry').value);let ok=save();refresh();return ok}return !force||save()}
function select(r,c,activate=true){if(!book)return;if(selected.r!==r||selected.c!==c){flush();selected={r,c};editing=false;showSelection();}if(c===0&&activate)openCal();else closeCal()}
function showSelection(){for(const el of $('table').querySelectorAll('.selected')){el.classList.remove('selected');el.querySelector('.handle')?.remove()}let td=cellElement(selected.r,selected.c);if(td){td.classList.add('selected');if(selected.c!==0){let h=make('div',undefined,'handle');h.setAttribute('role','button');h.setAttribute('aria-label','Arrastrar para rellenar fórmula');h.onpointerdown=startFill;td.append(h)}}$('address').textContent=currentKey();$('entry').disabled=selected.c===0;$('entry').value=book.cells[currentKey()]||'';$('entry').setAttribute('autocapitalize','characters');$('entry').placeholder=selected.c===1?'Escribir detalle':'Cantidad o = fórmula';$('commit').disabled=selected.c===0;}
function cellElement(r,c){return $('table').querySelector('td[data-r="'+r+'"][data-c="'+c+'"]')}
function showDraft(){
 const td=cellElement(selected.r,selected.c), raw=upper($('entry').value);
 if(td){td.querySelector('.val').textContent=raw;td.classList.remove('error');}
 if(raw.startsWith('=')){$('status').textContent='Escribiendo fórmula · ✓ para calcular';$('status').classList.remove('error')}
}
function onDraft(e){if(!book)return;editing=true;setValue(currentKey(),upperInput($('entry'),plainUpper));if(save())showDraft()}
function canInsertRef(r,c){return editing&&c>=2&&(selected.r!==r||selected.c!==c)&&$('entry').value.trim().startsWith('=')&&/[=+\-*/^(:,;]\s*$/.test($('entry').value)}
function insertRef(r,c){let input=$('entry'),start=input.selectionStart??input.value.length,end=input.selectionEnd??start,ref=F.key(r,c);input.setRangeText(ref,start,end,'end');input.focus();onDraft()}
function applyZoom(value,anchor=null){
 if(!book)return;
 let sheet=$('sheet'),table=$('table'),old=Number(book.zoom)||100,z=Math.max(45,Math.min(160,Math.round(value)));
 if(anchor){let lx=anchor.x-sheet.getBoundingClientRect().left,ly=anchor.y-sheet.getBoundingClientRect().top;let x=(sheet.scrollLeft+lx)*z/old-lx,y=(sheet.scrollTop+ly)*z/old-ly;table.style.zoom=z/100;sheet.scrollLeft=Math.max(0,x);sheet.scrollTop=Math.max(0,y)}
 else table.style.zoom=z/100;
 book.zoom=z;$('zoomRange').value=z;$('zoomValue').textContent=z+'%';
}
function zoomStep(n){if(book){const b=$('sheet').getBoundingClientRect();applyZoom((Number(book.zoom)||100)+n,{x:b.left+b.width/2,y:b.top+b.height/2});save();if(editing)showDraft()}}
function pinchDistance(t){return Math.hypot(t[0].clientX-t[1].clientX,t[0].clientY-t[1].clientY)}
function pinchCenter(t){return {x:(t[0].clientX+t[1].clientX)/2,y:(t[0].clientY+t[1].clientY)/2}}
$('sheet').addEventListener('touchstart',e=>{if(book&&e.touches.length===2){pinch={distance:pinchDistance(e.touches),zoom:Number(book.zoom)||100};ignoreClickUntil=Date.now()+500;e.preventDefault();if(drag)finishFill();}},{passive:false});
$('sheet').addEventListener('touchmove',e=>{if(book&&pinch&&e.touches.length===2){e.preventDefault();if(pinch.distance>0)applyZoom(pinch.zoom*pinchDistance(e.touches)/pinch.distance,pinchCenter(e.touches));ignoreClickUntil=Date.now()+500;}},{passive:false});
function endPinch(e){if(pinch&&e.touches.length<2){pinch=null;ignoreClickUntil=Date.now()+350;save();if(editing)showDraft()}}
$('sheet').addEventListener('touchend',endPinch);$('sheet').addEventListener('touchcancel',endPinch);
$('zoomOut').onclick=()=>zoomStep(-10);$('zoomIn').onclick=()=>zoomStep(10);
$('zoomRange').oninput=()=>{applyZoom(Number($('zoomRange').value));};$('zoomRange').onchange=()=>{save();if(editing)showDraft()};
function refresh(){if(!book)return;const ev=F.evaluator(book.cells);for(const el of $('table').querySelectorAll('td[data-r]')){let c=+el.dataset.c,k=F.key(+el.dataset.r,c),raw=book.cells[k]||'',v=ev.display(k);el.querySelector('.val').textContent=upper(v)|| (c===0?'—':'');el.classList.toggle('error',raw.startsWith('=')&&v.startsWith('#'));el.classList.toggle('numeric',c>=2);el.title=upper(v)}showSelection()}
function render(){const t=$('table');t.replaceChildren();const cols=make('colgroup');let small=make('col');small.style.width='33px';cols.append(small);for(let c=0;c<book.headers.length;c++){let col=make('col');col.style.width=(book.widths[c]||110)+'px';cols.append(col)}t.append(cols);
let thead=make('thead'),hr=make('tr');hr.append(make('th','', 'corner'));for(let c=0;c<book.headers.length;c++){let th=make('th',undefined,'head');th.style.width=(book.widths[c]||110)+'px';th.append(make('small',F.colName(c)),make('div',book.headers[c]));th.onclick=()=>select(selected.r,c,false);th.ondblclick=()=>rename(c);let resize=make('div',undefined,'resize');resize.onpointerdown=e=>resizeCol(e,c);th.append(resize);hr.append(th)}thead.append(hr);t.append(thead);
let tbody=make('tbody');for(let r=0;r<book.rows;r++){let tr=make('tr');tr.append(make('th',r+1,'rowhead'));for(let c=0;c<book.headers.length;c++){let td=make('td',undefined,c===0?'date':'');td.dataset.r=r;td.dataset.c=c;td.append(make('span',undefined,'val'));td.onpointerdown=e=>{if(canInsertRef(r,c))e.preventDefault()};td.onclick=()=>{if(Date.now()<ignoreClickUntil)return;if(canInsertRef(r,c)){insertRef(r,c);return}select(r,c)};td.ondblclick=()=>{if(Date.now()<ignoreClickUntil)return;if(c>0){select(r,c,false);$('entry').focus();$('entry').select()}};tr.append(td)}tbody.append(tr)}t.append(tbody);refresh()}
function resizeCol(e,c){e.preventDefault();e.stopPropagation();let h=e.currentTarget,start=e.clientX,w=book.widths[c]||110;h.setPointerCapture(e.pointerId);h.onpointermove=ev=>{let width=Math.max(c===1?110:84,Math.min(400,w+ev.clientX-start));book.widths[c]=Math.round(width);$('table').querySelectorAll('col')[c+1].style.width=width+'px';h.parentElement.style.width=width+'px'};h.onpointerup=()=>{h.onpointermove=null;h.onpointerup=null;save()};h.onpointercancel=h.onpointerup}
function rename(c=selected.c){if(c<2){alert('FECHA y DETALLES son columnas fijas.');return}let v=prompt('Nombre de encabezado',book.headers[c]);if(v!==null&&v.trim()){book.headers[c]=upper(v.trim()).slice(0,40);save();render()}}
function targetAt(x,y){let el=document.elementFromPoint(x,y)?.closest('td[data-r]');return el?{r:+el.dataset.r,c:+el.dataset.c}:null}
function preview(end){for(const el of $('table').querySelectorAll('.preview'))el.classList.remove('preview');if(!end)return;const start=drag.start;let vertical=Math.abs(end.r-start.r)>=Math.abs(end.c-start.c);
drag.end=vertical?{r:end.r,c:start.c}:{r:start.r,c:Math.max(2,end.c)};
for(let r=Math.min(start.r,drag.end.r);r<=Math.max(start.r,drag.end.r);r++)for(let c=Math.min(start.c,drag.end.c);c<=Math.max(start.c,drag.end.c);c++)cellElement(r,c)?.classList.add('preview')}
function startFill(e){if(selected.c<2)return;e.preventDefault();e.stopPropagation();flush();let raw=book.cells[currentKey()];if(!raw)return;let h=e.currentTarget; // flush may replace the handle; listen on stable table instead
const table=$('table');drag={start:{...selected},end:{...selected},raw,pid:e.pointerId};table.setPointerCapture(e.pointerId);
table.onpointermove=ev=>{let sheet=$('sheet'),box=sheet.getBoundingClientRect();if(ev.clientY>box.bottom-30)sheet.scrollTop+=26;if(ev.clientY<box.top+30)sheet.scrollTop-=26;if(ev.clientX>box.right-22)sheet.scrollLeft+=24;if(ev.clientX<box.left+22)sheet.scrollLeft-=24;preview(targetAt(ev.clientX,ev.clientY))};
table.onpointerup=ev=>{preview(targetAt(ev.clientX,ev.clientY));let {start,end,raw}=drag;for(let r=Math.min(start.r,end.r);r<=Math.max(start.r,end.r);r++)for(let c=Math.min(start.c,end.c);c<=Math.max(start.c,end.c);c++){if(r===start.r&&c===start.c)continue;setValue(F.key(r,c),F.shift(raw,r-start.r,c-start.c))}finishFill();save();refresh()};
table.onpointercancel=()=>{finishFill();refresh()}}
function finishFill(){const t=$('table');t.onpointermove=t.onpointerup=t.onpointercancel=null;drag=null;for(const x of t.querySelectorAll('.preview'))x.classList.remove('preview')}
function dateStr(d){return String(d.getDate()).padStart(2,'0')+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+d.getFullYear()}
function openCal(){let raw=book.cells[currentKey()],m=/^(\d\d)-(\d\d)-(\d{4})$/.exec(raw||'');let d=m?new Date(+m[3],+m[2]-1,+m[1]):new Date();calendarDate=new Date(d.getFullYear(),d.getMonth(),1);$('entry').blur();$('calendar').classList.remove('hidden');drawCal();let box=cellElement(selected.r,0).getBoundingClientRect(),cal=$('calendar');cal.style.left=Math.max(10,Math.min(box.left,innerWidth-cal.offsetWidth-10))+'px';cal.style.top=Math.max(10,Math.min(box.bottom+4,innerHeight-cal.offsetHeight-10))+'px'}
function closeCal(){$('calendar').classList.add('hidden')}
function pickDate(d){setValue(currentKey(),d?dateStr(d):'');save();refresh();closeCal()}
function drawCal(){const y=calendarDate.getFullYear(),m=calendarDate.getMonth();$('month').textContent=calendarDate.toLocaleDateString('es-BO',{month:'long',year:'numeric'});let days=$('days');days.replaceChildren();for(const x of ['L','M','X','J','V','S','D'])days.append(make('span',x));for(let i=0;i<(calendarDate.getDay()+6)%7;i++)days.append(make('span',''));let count=new Date(y,m+1,0).getDate();for(let i=1;i<=count;i++){const d=new Date(y,m,i),btn=make('button',i);if(dateStr(d)===dateStr(new Date()))btn.classList.add('today');if(dateStr(d)===book.cells[currentKey()])btn.classList.add('chosen');btn.onclick=()=>pickDate(d);days.append(btn)}}
function changeMonth(n){calendarDate=new Date(calendarDate.getFullYear(),calendarDate.getMonth()+n,1);drawCal()}
$('prevYear').onclick=()=>changeMonth(-12);$('nextYear').onclick=()=>changeMonth(12);$('prevMonth').onclick=()=>changeMonth(-1);$('nextMonth').onclick=()=>changeMonth(1);$('today').onclick=()=>pickDate(new Date());$('clearDate').onclick=()=>pickDate(null);$('closeCal').onclick=closeCal;
$('new').onclick=create;$('back').onclick=home;$('exit').onclick=()=>{if(bridge)bridge.close()};function saveTitle(){if(book){book.title=upperInput($('title'),upper);save()}}$('title').oninput=saveTitle;$('title').oncompositionend=saveTitle;$('title').onchange=saveTitle;$('title').onblur=saveTitle;$('color').oninput=()=>{book.color=$('color').value;save()};
$('entry').oninput=onDraft;$('entry').oncompositionend=onDraft;$('entry').onchange=onDraft;
$('entry').onblur=()=>flush();$('commit').onclick=()=>{flush();$('entry').blur()};$('entry').onkeydown=e=>{if(e.key==='Enter'){e.preventDefault();flush();select(Math.min(book.rows-1,selected.r+1),selected.c,false);$('entry').focus();$('entry').select()}};
$('addRow').onclick=()=>{flush();if(book.rows>=F.MAX_R)return;book.rows=Math.min(book.rows+10,F.MAX_R);save();render()};$('addCol').onclick=()=>{flush();if(book.headers.length>=F.MAX_C)return;let c=book.headers.length;book.headers.push('COLUMNA '+F.colName(c));book.widths.push(117);save();render()};$('rename').onclick=()=>rename();$('delete').onclick=()=>{if(confirm('¿Eliminar esta ficha y sus cálculos?')){let old=book,idx=books.indexOf(old);books.splice(idx,1);if(save()){book=null;home()}else books.splice(idx,0,old)}};
window.amphxBack=()=>{if(!$('calendar').classList.contains('hidden'))closeCal();else if(book)home();else if(bridge)bridge.close()};
for(const b of books)normalizeBook(b);if(books.length)save();
const initial=bridge?.initial()||'';if(initial==='__new__')create();else if(initial)open(initial);else home();
})();
