"use strict";
// Her eşleşmenin kendi alanı var. Dosyalar tek tek ve parça parça taşınır.
(()=>{
  const native=window.VoxelAndroid;
  const autoAllowed=()=>native?.autoSyncAllowed?.()??(!native?.transport||native.transport()==="wifi");
  let automatic=false;
  const bytes=data=>Uint8Array.from(atob(data),c=>c.charCodeAt(0));
  const encode=buf=>{
    let result="";
    for(let i=0;i<buf.length;i+=24576)result+=btoa(String.fromCharCode(...buf.subarray(i,i+24576)));
    return result;
  };
  const callbacks=new Map();
  let serial=0,folderId,owner;
  window.voxelReply=(id,json)=>{
    callbacks.get(id)?.(json);
    callbacks.delete(id);
  };
  function checkOwner(){
    if(owner&&(!key||pairing!==owner||localStorage.getItem("voxelFolderKey")!==owner))
      throw Error("Eşleşme değişti. Eşitleme durduruldu.");
  }
  async function call(op,data={}){
    checkOwner();
    const raw=JSON.stringify({op,folderId,...data});
    const json=await new Promise(resolve=>{
      callbacks.set(++serial,resolve);
      native.request(serial,raw);
    });
    checkOwner();
    const result=JSON.parse(json);
    if(result.error)throw Error(result.error);
    return result;
  }
  async function transfer(route,data){
    if(automatic&&!autoAllowed())throw Error("Otomatik eşitleme Wi-Fi bekliyor.");
    checkOwner();
    const result=await api(route,data);
    checkOwner();
    return result;
  }
  let busy=false,summary="",next=0,lastVersion=null,checking=false;
  window.voxelTransferring=()=>busy;
  const paired=()=>native&&key&&pairing&&localStorage.getItem("voxelFolderKey")===pairing;
  const status=node("p");
  const label=text=>{summary=text;status.textContent=text};
  async function upload(file,name,base="",fromNative=false){
    const {id,chunk,offset:start=0}=await transfer("uploadStart",{name,size:file.size,base,hash:fromNative?file.hash:null,resume:fromNative});
    for(let offset=start;offset<file.size;){
      const data=fromNative?(await call("read",{name:file.name,offset,size:file.size})).data:
        encode(new Uint8Array(await file.slice(offset,offset+chunk).arrayBuffer()));
      if(!data)throw Error("Dosya aktarım sırasında değişti.");
      offset=(await transfer("uploadPart",{id,offset,data})).offset;
      label(name+" · %"+Math.floor(offset*100/file.size));
    }
    return (await transfer("uploadEnd",{id})).hash;
  }
  async function download(item,base="",toNative=false,saveAs=false){
    const {name,hash,size}=item,chunks=[];
    label("İndiriliyor · "+name);
    const start=toNative?(await call("start",{name,size,hash,saveAs})).offset:0;
    for(let offset=start;offset<size;){
      const {data}=await transfer("download",{name,hash,offset});
      if(!data)throw Error("Aktarım yarıda kaldı.");
      if(toNative)await call("part",{name,data,offset,saveAs});
      else chunks.push(bytes(data));
      offset+=data.length*3/4-(data.endsWith("==")?2:data.endsWith("=")?1:0);
      label(name+" · %"+Math.floor(offset*100/size));
    }
    if(toNative)await call("finish",{name,hash,base,saveAs});
    else{
      const a=node("a");a.href=URL.createObjectURL(new Blob(chunks,{type:"application/octet-stream"}));
      a.download=name.split("/").pop();a.click();
      setTimeout(()=>URL.revokeObjectURL(a.href),30000);
    }
    label((saveAs?"Kaydetme konumunu seç · ":"Aktarıldı · ")+name);
  }
  async function run(fn){
    if(busy){toast("Aktarım sürüyor. Bitince tekrar dene.");return}
    busy=true;
    try{await fn()}catch(err){label(err.message);if(dialog.open)toast(err.message)}
    finally{busy=false;owner=null;automatic=false}
  }
  async function acknowledge(item){
    if(!item.ticket)return;
    // Geçici kopyayı değil, klasöre kaydedilen son dosyayı cihazdan yeniden oku.
    const {name,ticket}=item;
    const verified=await call("verify",{name});
    if(verified.hash!==item.hash||verified.size!==item.size)throw Error("Telefondaki kopya doğrulanamadı.");
    const result=await transfer("receipt",{name,ticket,hash:verified.hash,size:verified.size});
    if(!result.ok)throw Error("Bilgisayar teslimi doğrulayamadı.");
  }
  async function sync(manual=false){
    if(!native||!key||!state||busy)return;
    if(manual!==true&&!autoAllowed()){label("Otomatik eşitleme Wi-Fi bekliyor.");return}
    if(localStorage.getItem("voxelFolderKey")!==pairing){label("Önce eşitleme klasörünü seç.");return}
    await run(async()=>{
      owner=pairing;
      automatic=manual!==true;
      const info=await call("status");
      if(!info.ready)throw Error("Önce eşitleme klasörünü seç.");
      native.connected?.();
      folderId=info.folderId;
      const {items,device}=await transfer("manifest");
      const slot="voxelSync-"+device+(folderId==="legacy"?"":"-"+folderId);
      const previous=new Map(JSON.parse(localStorage.getItem(slot)||"[]"));
      const remote=new Map(items.map(i=>[i.name,i]));
      const local=new Map((await call("index")).items.map(i=>[i.name,i]));
      // Follow an unambiguous same-folder rename on either side.
      for(const [name,hash] of previous){
        const a=local.get(name),b=remote.get(name);
        if(Boolean(a)===Boolean(b)||(a||b).hash!==hash)continue;
        const changed=a?remote:local,other=a?local:remote;
        const parent=p=>p.slice(0,p.lastIndexOf("/")+1);
        const candidates=[...changed.values()].filter(i=>i.hash===hash&&!previous.has(i.name)&&!other.has(i.name)&&parent(i.name)===parent(name));
        if(candidates.length!==1||[...previous.values()].filter(h=>h===hash).length!==1)continue;
        const next=candidates[0].name;
        if(a)await call("rename",{name,new:next,hash});
        else await transfer("renameSync",{name,new:next,hash});
        other.delete(name);other.set(next,candidates[0]);previous.delete(name);previous.set(next,hash);
      }
      let conflicts=0;
      const pending=items.filter(i=>i.ticket).map(i=>i.name);
      for(const name of new Set([...pending,...local.keys(),...remote.keys()])){
        const a=local.get(name),b=remote.get(name),base=previous.get(name);
        if(a&&b&&a.hash===b.hash){
          previous.set(name,a.hash);
          await acknowledge(b);
          continue;
        }
        if(!b||a&&b.hash===base){
          previous.set(name,await upload(a,name,b?.hash||"",true));
        }else{
          if(a&&a.hash!==base){
            const copy=name.replace(/(\.[^/.]+)?$/,match=>" (Telefon "+a.hash.slice(0,8)+")"+match);
            if(remote.get(copy)?.hash!==a.hash)await upload(a,copy,"",true);
            conflicts++;
          }
          await download(b,a?.hash||"",true);
          previous.set(name,b.hash);
          localStorage.setItem(slot,JSON.stringify([...previous]));
          await acknowledge(b);
        }
        localStorage.setItem(slot,JSON.stringify([...previous]));
      }
      localStorage.setItem(slot,JSON.stringify([...previous]));
      label("Eşitlendi · "+new Date().toLocaleTimeString("tr-TR")+(conflicts?" · "+conflicts+" ayrı kopya":""));
    });
  }
  window.syncNow=()=>{
    if(!key||!state)return;
    localStorage.setItem("voxelFolderKey",pairing);
    return sync();
  };
  if(native){
    // Normal durum yanıtı yeni bir gönderim içeriyorsa 12 saniyelik taramayı bekleme.
    window.voxelTransferState=version=>{
      if(!paired()||busy||!autoAllowed())return;
      version=version||"";
      const first=lastVersion===null,changed=version!==lastVersion;
      lastVersion=version;
      if(first||changed&&version){
        next=Date.now()+12000;
        return sync();
      }
    };
    window.voxelResume=()=>{lastVersion=null;next=0};
    window.voxelDisconnected=()=>{lastVersion=null;native.disconnected?.()};
    window.voxelBackground=async()=>{
      if(!paired()||busy||checking||!autoAllowed()||native.backgroundEnabled?.()===false)return;
      checking=true;
      try{
        if(!state){await refresh();return}
        const peer=pairing;
        const {version}=await api("pending");
        if(version&&paired()&&pairing===peer)await sync();
      }catch(err){label(err.message)}
      finally{checking=false}
    };
    setInterval(()=>{if(!document.hidden&&Date.now()>next&&paired()&&!busy&&autoAllowed()){
      next=Date.now()+12000;sync();
    }},2000);
  }
  async function show(){
    const parts=[status];
    status.textContent=summary;
    if(native){
      if(native.backgroundEnabled){
        const enabled=native.backgroundEnabled();
        parts.push(btn("Arka planda otomatik al · "+(enabled?"Açık":"Kapalı"),()=>{
          native.setBackground(!enabled);return show();
        }),node("p","Otomatik eşitleme yalnız sınırsız Wi-Fi ağında çalışır. Mobil veride yalnız elle başlattığın aktarımlar yapılır."));
      }
      parts.push(btn("Eşitleme klasörü seç",()=>busy?toast("Aktarım sürüyor."):call("choose"),"primary"),btn(autoAllowed()?"Şimdi eşitle":"Mobil veriyle eşitle",()=>sync(true)),
        node("p","Bu klasördeki dosyalar iki yönde kopyalanır. Silinenler diğer cihazdan geri gelir. Yalnızca Voxel’e ayırdığın klasörü seç."));
    }
    {
      const picker=node("input");picker.type="file";picker.multiple=true;picker.hidden=true;
      picker.onchange=()=>run(async()=>{
        for(const file of picker.files){
          await upload(file,file.name);
          label("PC’ye gönderildi · "+file.name);
        }
        picker.value="";
      });
      parts.push(picker,btn("Bilgisayara gönder",()=>picker.click(),"primary"));
    }
    parts.push(btn("Listeyi yenile",show));
    modal("Kablosuz aktarım",...parts);
    const {items}=await api("manifest");
    if(!status.isConnected)return;
    for(const item of items){
      body.append(btn("↓ "+item.name+" · "+Math.ceil(item.size/1024)+" KB",
        ()=>run(()=>download(item,"",!!native,!!native)),"entry"));
    }
  }
  on("wire",show);
})();
