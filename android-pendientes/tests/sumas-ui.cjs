const { chromium }=require('playwright');
const assert=require('node:assert/strict');
const path=require('path');
(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--no-sandbox']});
 try{
 const p=await browser.newPage({viewport:{width:412,height:850},isMobile:true,hasTouch:true});let errors=[];
 p.on('pageerror',e=>errors.push(e.message));p.on('dialog',d=>d.accept());
 await p.addInitScript(()=>{let bytes='[]';window.AmphxSheets={load:()=>bytes,save:s=>{bytes=s;window.__saved=s;return true},initial:()=>'',close:()=>{}}});
 await p.goto('file://'+path.resolve(__dirname,'../app/src/main/assets/sumas/index.html'));
 await p.locator('#new').click();await p.locator('#title').fill('ventas y depósito');assert.equal(await p.locator('#title').inputValue(),'VENTAS Y DEPÓSITO');
 const cell=(r,c)=>p.locator('td[data-r="'+r+'"][data-c="'+c+'"]');
 const entry=p.locator('#entry');
 async function put(r,c,v){await cell(r,c).click();await entry.fill(v);await p.locator('#commit').click()}
 await cell(0,1).click();
 await p.evaluate(()=>{const e=document.getElementById('entry');e.value='mil bolivianos adelanto a empleado';e.dispatchEvent(new InputEvent('input',{bubbles:true,isComposing:true,inputType:'insertCompositionText'}))});
 assert.equal(await entry.inputValue(),'MIL BOLIVIANOS ADELANTO A EMPLEADO');
 assert.equal(await cell(0,1).locator('.val').innerText(),'MIL BOLIVIANOS ADELANTO A EMPLEADO');
 assert.equal(await p.evaluate(()=>JSON.parse(window.__saved)[0].cells.B1),'MIL BOLIVIANOS ADELANTO A EMPLEADO');
 await p.evaluate(()=>{const e=document.getElementById('title');e.value='ejemplo';e.dispatchEvent(new InputEvent('input',{bubbles:true,isComposing:true,inputType:'insertCompositionText'}))});
 assert.equal(await p.locator('#title').inputValue(),'EJEMPLO');
 assert.equal(await p.evaluate(()=>JSON.parse(window.__saved)[0].title),'EJEMPLO');
 await p.locator('#title').fill('ventas y depósito');
 await put(1,2,'revisión');assert.equal(await cell(1,2).locator('.val').innerText(),'REVISIÓN');
 await cell(1,4).click();await entry.fill('=suma(2;3)');assert.equal(await entry.inputValue(),'=SUMA(2;3)');await p.locator('#commit').click();assert.equal(await cell(1,4).locator('.val').innerText(),'5');
 await put(0,1,'venta diaria y depósito');assert.equal(await cell(0,1).locator('.val').innerText(),'VENTA DIARIA Y DEPÓSITO');await put(0,2,'5000');await put(0,3,'500');await cell(0,4).click();await entry.fill('=');
 assert.equal(await cell(0,4).locator('.val').innerText(),'=');
 assert.equal(await cell(0,4).evaluate(el=>el.classList.contains('error')),false);
 await entry.fill('=C1-');
 assert.equal(await cell(0,4).locator('.val').innerText(),'=C1-');
 await entry.fill('=C1-D1');await p.locator('#commit').click();
 assert.equal(await cell(0,4).locator('.val').innerText(),'4500');
 await put(0,3,'700');assert.equal(await cell(0,4).locator('.val').innerText(),'4300');
 // Simulate a two-finger pinch; confirm only the sheet scales and zoom persists.
 const toolbarBefore=await p.locator('#formula').boundingBox();
 await p.evaluate(()=>{
  const el=document.getElementById('sheet');
  const b=el.getBoundingClientRect();
  const t=(id,x,y)=>new Touch({identifier:id,target:el,clientX:b.left+x,clientY:b.top+y});
  const fire=(name,touches)=>el.dispatchEvent(new TouchEvent(name,{touches,targetTouches:touches,changedTouches:touches,bubbles:true,cancelable:true}));
  fire('touchstart',[t(1,60,100),t(2,260,100)]);
  fire('touchmove',[t(1,100,100),t(2,220,100)]);
  fire('touchend',[]);
 });
 assert.equal(await p.locator('#zoomValue').innerText(),'60%');
 assert.equal(await p.locator('#table').evaluate(el=>el.style.zoom),'0.6');
 assert.equal((await p.locator('#formula').boundingBox()).height,toolbarBefore.height);
 await p.locator('#back').click();await p.locator('.card').click();
 assert.equal(await p.locator('#zoomValue').innerText(),'60%');assert.equal(await p.locator('#title').inputValue(),'VENTAS Y DEPÓSITO');assert.equal(await cell(0,1).locator('.val').innerText(),'VENTA DIARIA Y DEPÓSITO');
 assert.equal(await cell(0,4).locator('.val').innerText(),'4300');
 assert.deepEqual(errors,[]);
 console.log('SUMAS UI: mayúsculas de títulos y detalles, igualdad, cálculo, pellizco y persistencia: OK');
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exit(1)})
