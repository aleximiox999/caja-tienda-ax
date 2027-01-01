/* AMPHX: grabación breve, con liberación del micrófono incluso si se cancela. */
export async function grabarChirp({alEstado,alAudio,alError,alCancelar,signal}){
  const mime=['audio/webm;codecs=opus','audio/ogg;codecs=opus','audio/mp4'].find(t=>MediaRecorder.isTypeSupported(t));
  if(!mime)throw new Error('Formato de audio no compatible');
  const stream=await navigator.mediaDevices.getUserMedia({audio:{channelCount:1,echoCancellation:true,noiseSuppression:true,autoGainControl:true}});
  if(signal.aborted){stream.getTracks().forEach(t=>t.stop());return;}
  let recorder,ctx,timer,limite,terminado=false,cancelado=false;
  const chunks=[];
  function liberar(){
    clearInterval(timer);clearTimeout(limite);
    stream.getTracks().forEach(t=>t.stop());
    if(ctx)void ctx.close().catch(()=>{});
    signal.removeEventListener('abort',cancelar);
  }
  function fin(cancelar=false){
    if(terminado)return;terminado=true;cancelado=cancelar;
    if(recorder?.state==='recording')recorder.stop();
    liberar();
  }
  function cancelar(){fin(true);}
  signal.addEventListener('abort',cancelar,{once:true});
  try{
    recorder=new MediaRecorder(stream,{mimeType:mime,audioBitsPerSecond:64000});
    recorder.ondataavailable=e=>{if(e.data.size)chunks.push(e.data);};
    recorder.onerror=()=>{fin(true);alError(new Error('No se pudo grabar el audio'));};
    recorder.onstop=()=>{
      liberar();
      if(cancelado||signal.aborted){alCancelar();return;}
      const blob=new Blob(chunks,{type:recorder.mimeType||mime});
      if(!blob.size){alError(new Error('No recibí audio'));return;}
      void alAudio(blob);
    };
    recorder.start();
    alEstado('ESCUCHANDO · CHIRP 3 · TOCÁ EL MICRÓFONO PARA FINALIZAR');
    limite=setTimeout(()=>fin(),12000);
    const Audio=window.AudioContext||window.webkitAudioContext;
    if(Audio){
      try{
        ctx=new Audio();await ctx.resume();
        if(terminado)return;
        const analyser=ctx.createAnalyser();analyser.fftSize=1024;
        ctx.createMediaStreamSource(stream).connect(analyser);
        const data=new Float32Array(analyser.fftSize),inicio=performance.now();
        let ultimaVoz=inicio,hablo=false;
        timer=setInterval(()=>{
          analyser.getFloatTimeDomainData(data);
          const rms=Math.sqrt(data.reduce((s,x)=>s+x*x,0)/data.length),ahora=performance.now();
          if(rms>.018){hablo=true;ultimaVoz=ahora;}
          if(hablo&&ahora-ultimaVoz>1500&&ahora-inicio>2200)fin();
        },100);
      }catch{/* El límite y el botón siguen funcionando. */}
    }
    return ()=>fin();
  }catch(e){fin(true);throw e;}
}
export async function audioBase64(blob){
  const bytes=new Uint8Array(await blob.arrayBuffer());
  let raw='';for(let i=0;i<bytes.length;i+=8192)raw+=String.fromCharCode(...bytes.subarray(i,i+8192));
  return btoa(raw);
}
