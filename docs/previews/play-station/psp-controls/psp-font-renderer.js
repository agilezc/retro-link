/* Original PSP bitmap glyph renderer; parsing provenance: font-study/README.md. */
(()=>{
 let bwData=null;const dynamic=new Map();const atlas=new Image(),cache=new Map();atlas.src='psp-controls/psp-glyphs.png?v=409';
 function glyph(c){
 const known=window.PSP_GLYPHS[c];if(known)return known;if(c==='\t'||c==='\n')return window.PSP_GLYPHS[' '];
 if(dynamic.has(c))return dynamic.get(c);if(!bwData)return null;
 let index=0,found=false;const code=c.codePointAt(0);for(const [lo,n] of window.PSP_BW_RANGES){if(code>=lo&&code<lo+n){index+=code-lo;found=true;break;}index+=n;}if(!found)return null;
 const canvas=document.createElement('canvas');canvas.width=16;canvas.height=18;const ctx=canvas.getContext('2d'),im=ctx.createImageData(16,18);
 for(let i=0;i<288;i++){const alpha=((bwData[index*36+(i>>3)]>>(7-(i%8)))&1)*255;im.data.set([255,255,255,alpha],i*4);}ctx.putImageData(im,0,0);
 const g=[0,0,16,18,0,15,16];g.image=canvas;dynamic.set(c,g);return g;
}
 function paint(text,requested,color,maxWidth=10000){
  const scale=requested/18,size=requested;
  const key=[text,scale,color,Math.round(maxWidth)].join('|');if(cache.has(key))return cache.get(key);
  const measure=document.createElement('canvas').getContext('2d');measure.font=size+'px Body';
  let lines=[[]],x=0,max=0;const fallback=[];
  for(const ch of text){
   const g=glyph(ch),advance=g?g[6]*scale:measure.measureText(ch).width;
   if(ch==='\n'||(maxWidth<10000&&x+advance>maxWidth&&x>0)){max=Math.max(max,x);lines.push([]);x=0;if(ch==='\n')continue;}
   lines[lines.length-1].push({ch,g,x:Math.round(x)});x+=advance;if(!g)fallback.push(ch);
  }
  max=Math.max(max,x);const width=Math.max(1,Math.ceil(max)),height=lines.length*size*1.4;
  const ratio=Math.max(4,Math.ceil(devicePixelRatio||1)*2);const c=document.createElement('canvas');
  c.width=width*ratio;c.height=Math.ceil(height)*ratio;const ctx=c.getContext('2d');ctx.scale(ratio,ratio);ctx.imageSmoothingEnabled=true;ctx.imageSmoothingQuality='high';
  lines.forEach((line,i)=>{for(const {g,x}of line){if(!g)continue;const [sx,sy,w,h,l,t]=g;ctx.drawImage(g.image||atlas,sx,sy,w,h,x+l*scale,Math.round(i*size*1.4)+(18-t)*scale,w*scale,h*scale);}});
  ctx.globalCompositeOperation='source-in';ctx.fillStyle=color;ctx.fillRect(0,0,c.width,c.height);
  ctx.globalCompositeOperation='source-over';ctx.font=size+'px Body';ctx.fillStyle=color;
  lines.forEach((line,i)=>{for(const {ch,g,x}of line)if(!g)ctx.fillText(ch,x,Math.round(i*size*1.4)+size);});
  const data={url:c.toDataURL(),width,height:Math.ceil(height),fallback};if(cache.size>600)cache.clear();cache.set(key,data);return data;
 }
 function makeInk(text,size,color,width){
  const data=paint(text,size,color,width),span=document.createElement('span');span.className='psp-original-ink';span.dataset.fallback=data.fallback.join('');
  const img=document.createElement('img');img.className='psp-text-bitmap';img.src=data.url;img.alt='';img.setAttribute('aria-hidden','true');img.style.width=data.width+'px';img.style.height=data.height+'px';
  const accessible=document.createElement('span');accessible.className='psp-original-text';accessible.textContent=text;span.append(img,accessible);return span;
 }
 function decorate(){
  const screen=document.querySelector('.screen:not(.host)');if(!screen||!atlas.naturalWidth)return;
  if(!screen.querySelector('header .psp-battery-icon')){const clock=screen.querySelector('header .clock');if(clock){const i=document.createElement('span');i.className='psp-battery-icon';i.setAttribute('role','img');i.setAttribute('aria-label','老机电池图标：电量示意');clock.after(i);}}
  const battery=screen.querySelector('.ps-battery');if(battery&&!battery.querySelector('.psp-battery-icon')){const i=document.createElement('span');i.className='psp-battery-icon large';i.setAttribute('role','img');i.setAttribute('aria-label','主手机电量76%，原型示意');battery.prepend(i);}
  normalizeControls(screen);
  const walker=document.createTreeWalker(screen,NodeFilter.SHOW_TEXT,{acceptNode(n){return !n.textContent.trim()||n.parentElement.closest('.psp-original-ink,.psp-input-ink,textarea,input,select,option,svg,script,style')?NodeFilter.FILTER_REJECT:NodeFilter.FILTER_ACCEPT;}});
  const nodes=[];while(walker.nextNode())nodes.push(walker.currentNode);
  for(const n of nodes){const p=n.parentElement,cs=getComputedStyle(p);const width=p.matches('p,.dialog h2')?p.clientWidth:10000;n.replaceWith(makeInk(n.textContent,parseFloat(cs.fontSize),cs.color,width));}
  decorateInputs(screen);
  screen.querySelectorAll('.xmb-category>img,.firmware-row-icon,.firmware-refresh>img,.ps-camera>img,.transport button>img,.ps-panel-controls button>img').forEach(img=>{
   const apply=()=>{if(!img.naturalWidth)return;const row=img.classList.contains('firmware-row-icon');img.style.setProperty('width',(row?68:img.naturalWidth)+'px','important');img.style.setProperty('height',(row?48:img.naturalHeight)+'px','important');if(row)img.style.setProperty('object-fit','none','important');img.style.setProperty('filter','drop-shadow(1px 2px 1.1px rgba(0,0,0,.52))','important');};apply();img.onload=apply;
  });
 }
 function normalizeControls(screen){
  screen.querySelectorAll('.transport .prev img').forEach(im=>{if(!im.src.endsWith('/prev.png'))im.src='psp-controls/prev.png';});
  screen.querySelectorAll('header .back').forEach(b=>{if(b.dataset.pspBack)return;b.dataset.pspBack='true';b.setAttribute('aria-label','返回');const im=document.createElement('img');im.src='psp-controls/tex_arrow_left.png';im.className='psp-control-icon';im.alt='';b.replaceChildren(im);});
  screen.querySelectorAll('.note-actions,.pager,.settings-pages,.ps-bottom').forEach(b=>b.classList.add('psp-actionbar'));
  const photo=screen.querySelector('.ps-camera .primary');if(photo){let bar=screen.querySelector('.psp-photo-actions');if(!bar){bar=document.createElement('div');bar.className='psp-actionbar psp-photo-actions';screen.querySelector('.content').appendChild(bar);}bar.appendChild(photo);}
  screen.querySelectorAll('.primary,.dialog .controls button').forEach(b=>{if(b.dataset.pspControl)return;b.dataset.pspControl='true';const cancel=/^(取消|关闭|返回)/.test(b.textContent.trim());const im=document.createElement('img');im.src='psp-controls/'+(cancel?'tex_circle.png':'tex_cross.png');im.className='psp-control-icon';im.alt='';b.prepend(im);b.classList.add('psp-labeled-control');});
 }
 function decorateInputs(screen){
  screen.querySelectorAll('textarea,input[type="text"],input[type="date"],input[type="time"],input:not([type])').forEach(input=>{
   if(input.dataset.pspInput)return;input.dataset.pspInput='true';
   const parent=input.parentElement;if(getComputedStyle(parent).position==='static')parent.style.position='relative';
   const layer=document.createElement('div');layer.className='psp-input-ink';layer.setAttribute('aria-hidden','true');parent.appendChild(layer);input.classList.add('psp-input-painted');
   function update(){if(!input.isConnected)return;const cs=getComputedStyle(input),x=input.offsetLeft,y=input.offsetTop,padL=parseFloat(cs.paddingLeft),padT=parseFloat(cs.paddingTop),width=input.clientWidth-padL-parseFloat(cs.paddingRight);const text=input.value||input.placeholder||' ';
    const data=paint(text,18,input.value?'#ffffff':'#bad1e7',input.tagName==='TEXTAREA'?width:10000);layer.style.cssText='left:'+(x+padL)+'px;top:'+(y+padT)+'px;width:'+width+'px;height:'+(input.clientHeight-padT-parseFloat(cs.paddingBottom))+'px;';
    const img=document.createElement('img');img.className='psp-text-bitmap';img.src=data.url;img.style.cssText='width:'+data.width+'px;height:'+data.height+'px;max-width:none;image-rendering:auto;transform:translate('+(-input.scrollLeft)+'px,'+(-input.scrollTop)+'px)';layer.replaceChildren(img);
    if(document.activeElement===input&&typeof input.selectionStart==='number'){
     let cx=0,cy=0;const ctx=document.createElement('canvas').getContext('2d');ctx.font='18px Body';for(const ch of input.value.slice(0,input.selectionStart)){const g=glyph(ch),a=g?g[6]:ctx.measureText(ch).width;if(ch==='\n'){cx=0;cy+=25.2;continue;}if(input.tagName==='TEXTAREA'&&cx+a>width&&cx>0){cx=0;cy+=25.2;}cx+=a;}
     const caret=document.createElement('i');caret.className='psp-input-caret';caret.style.left=Math.round(cx-input.scrollLeft)+'px';caret.style.top=Math.round(cy-input.scrollTop)+'px';layer.appendChild(caret);
    }
   }
   for(const event of ['input','scroll','focus','blur','select','keyup'])input.addEventListener(event,update);update();
  });
 }
 let scheduled=false;const root=document.getElementById('screen');
 const observer=new MutationObserver(records=>{if(!records.some(r=>r.type==='characterData'||[...r.addedNodes].some(n=>n.nodeType===3||n.nodeType===1&&!n.classList.contains('psp-original-ink')&&!n.classList.contains('psp-input-ink')&&!n.classList.contains('psp-text-bitmap')&&!n.classList.contains('psp-input-caret'))))return;if(!scheduled){scheduled=true;requestAnimationFrame(()=>{scheduled=false;observer.disconnect();decorate();observe();});}});
 function observe(){observer.observe(root,{subtree:true,childList:true,characterData:true});}
 fetch('psp-controls/psp-cn.bwfon').then(r=>r.arrayBuffer()).then(b=>{bwData=new Uint8Array(b);cache.clear();root.querySelectorAll('[data-psp-input]').forEach(i=>i.dispatchEvent(new Event('input')));}).catch(()=>{});
 atlas.onload=()=>{decorate();observe();};if(atlas.complete&&atlas.naturalWidth){decorate();observe();}
})();
