/* AMPHX COSTOS · Google Speech-to-Text V2 · servicio de solo lectura.
 * No registra audio ni transcripciones. Credenciales exclusivamente en Edge Function Secrets.
 * Reutiliza el mismo permiso de administrador que COSTOS.
 */
const allowedOrigins=new Set(['https://aleximiox999.github.io']);
const scope='https://www.googleapis.com/auth/cloud-platform';
type Cuenta={client_email:string;private_key:string;project_id:string};
let tokenCache:{value:string;until:number;email:string}|null=null;
const lastByUser=new Map<string,number>();
const b64url=(bytes:Uint8Array)=>btoa(String.fromCharCode(...bytes)).replace(/=/g,'').replace(/\+/g,'-').replace(/\//g,'_');
const str64=(s:string)=>b64url(new TextEncoder().encode(s));
function cuenta():Cuenta|null{
  try{
    const c=JSON.parse(Deno.env.get('AMPHX_GOOGLE_SPEECH_SERVICE_ACCOUNT')||'null');
    if(!c||typeof c.client_email!=='string'||typeof c.private_key!=='string'||typeof c.project_id!=='string'||!/^[a-z0-9][a-z0-9-]{3,62}$/.test(c.project_id))return null;
    return c;
  }catch{return null;}
}
async function tokenGoogle(c:Cuenta){
  if(tokenCache&&tokenCache.email===c.client_email&&tokenCache.until>Date.now()+60000)return tokenCache.value;
  const buf=Uint8Array.from(atob(c.private_key.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g,'')),x=>x.charCodeAt(0));
  const key=await crypto.subtle.importKey('pkcs8',buf,{name:'RSASSA-PKCS1-v1_5',hash:'SHA-256'},false,['sign']);
  const iat=Math.floor(Date.now()/1000);
  const msg=str64(JSON.stringify({alg:'RS256',typ:'JWT'}))+'.'+str64(JSON.stringify({iss:c.client_email,scope,aud:'https://oauth2.googleapis.com/token',iat,exp:iat+3600}));
  const sig=await crypto.subtle.sign('RSASSA-PKCS1-v1_5',key,new TextEncoder().encode(msg));
  const r=await fetch('https://oauth2.googleapis.com/token',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:new URLSearchParams({grant_type:'urn:ietf:params:oauth:grant-type:jwt-bearer',assertion:msg+'.'+b64url(new Uint8Array(sig))}),signal:AbortSignal.timeout(8000)});
  if(!r.ok)throw new Error('token');
  const j=await r.json();
  if(typeof j.access_token!=='string')throw new Error('token');
  tokenCache={value:j.access_token,until:Date.now()+Number(j.expires_in||3600)*1000,email:c.client_email};
  return tokenCache.value;
}
Deno.serve(async req=>{
  const origin=req.headers.get('Origin')||'';
  const headers={'Content-Type':'application/json','Cache-Control':'no-store','Vary':'Origin',
    'Access-Control-Allow-Origin':allowedOrigins.has(origin)?origin:'https://aleximiox999.github.io',
    'Access-Control-Allow-Headers':'authorization, x-client-info, apikey, content-type',
    'Access-Control-Allow-Methods':'POST, OPTIONS'};
  const reply=(body:unknown,status=200)=>new Response(JSON.stringify(body),{status,headers});
  if(req.method==='OPTIONS')return new Response(null,{status:204,headers});
  if(req.method!=='POST')return reply({ok:false},405);
  if(origin&&!allowedOrigins.has(origin))return reply({ok:false},403);
  try{
    const bearer=req.headers.get('Authorization')||'';
    if(!/^Bearer [\w.-]+$/.test(bearer))return reply({ok:false},401);
    const url=Deno.env.get('SUPABASE_URL')!;
    let apiKey=Deno.env.get('SUPABASE_ANON_KEY')||'';
    if(!apiKey){try{apiKey=JSON.parse(Deno.env.get('SUPABASE_PUBLISHABLE_KEYS')||'{}').default||'';}catch{}}
    const authHeaders={'Authorization':bearer,'apikey':apiKey,'Content-Type':'application/json'};
    const user=await fetch(url+'/auth/v1/user',{headers:authHeaders,signal:AbortSignal.timeout(5000)});
    if(!user.ok)return reply({ok:false},401);
    const u=await user.json();
    if(!u.id)return reply({ok:false},401);
    const admin=await fetch(url+'/rest/v1/rpc/soy_administrador',{method:'POST',headers:authHeaders,body:'{}',signal:AbortSignal.timeout(5000)});
    if(!admin.ok||await admin.json()!==true)return reply({ok:false},403);
    // Limit the body even when Content-Length isn't present.
    if(Number(req.headers.get('Content-Length')||0)>450000)return reply({ok:false},413);
    const reader=req.body?.getReader();if(!reader)return reply({ok:false},400);
    const chunks:Uint8Array[]=[];let size=0;
    for(;;){const {done,value}=await reader.read();if(done)break;size+=value.length;if(size>450000){await reader.cancel();return reply({ok:false},413);}chunks.push(value);}
    const buffer=new Uint8Array(size);let offset=0;for(const ch of chunks){buffer.set(ch,offset);offset+=ch.length;}
    let body;try{body=JSON.parse(new TextDecoder().decode(buffer));}catch{return reply({ok:false},400);}
    const c=cuenta();
    if(body.accion==='estado')return reply({ok:true,disponible:!!c,motor:'chirp_3'});
    if(body.accion!=='transcribir'||!c)return reply({ok:false,disponible:!!c},503);
    if(typeof body.audio!=='string'||body.audio.length<100||body.audio.length>400000||!/^[-A-Za-z0-9+/]+={0,2}$/.test(body.audio))return reply({ok:false},400);
    const now=Date.now();for(const [id,t] of lastByUser)if(now-t>60000)lastByUser.delete(id);
    if(now-(lastByUser.get(u.id)||0)<1500)return reply({ok:false},429);
    lastByUser.set(u.id,now);
    const pistas=Array.isArray(body.pistas)?[...new Set(body.pistas.filter((v:unknown)=>typeof v==='string'&&v.length>=2&&v.length<=100))].slice(0,80):[];
    const config:Record<string,unknown>={autoDecodingConfig:{},languageCodes:['es-US'],model:'chirp_3'};
    if(pistas.length)config.adaptation={phraseSets:[{inlinePhraseSet:{phrases:pistas.map(value=>({value}))}}]};
    const token=await tokenGoogle(c);
    const endpoint='https://us-speech.googleapis.com/v2/projects/'+encodeURIComponent(c.project_id)+'/locations/us/recognizers/_:recognize';
    const r=await fetch(endpoint,{method:'POST',headers:{Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify({config,content:body.audio}),signal:AbortSignal.timeout(25000)});
    if(!r.ok){if(r.status===401)tokenCache=null;return reply({ok:false,error:'GOOGLE_NO_DISPONIBLE'},502);}
    const j=await r.json(),resultados=Array.isArray(j.results)?j.results:[];
    const frases=Array.from({length:Math.min(5,Math.max(0,...resultados.map(x=>x.alternatives?.length||0)))},(_,i)=>resultados.map(x=>(x.alternatives?.[i]||x.alternatives?.[0])?.transcript||'').join(' ').trim()).filter(Boolean);
    return reply({ok:true,motor:'chirp_3',frases:[...new Set(frases)]});
  }catch{return reply({ok:false,error:'SERVICIO_NO_DISPONIBLE'},503);}
});
