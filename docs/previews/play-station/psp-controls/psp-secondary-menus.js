/* PSP sub-menu icon vocabulary. Sources and adapted semantics in secondary-menu-icons.json. */
(()=>{
 const root=document.getElementById('screen');let scheduled=false;
 const assets='psp-controls/';
 function image(normal,active,cls){const im=document.createElement('img');im.src=assets+normal+'.png';im.alt='';im.className=cls;im.dataset.pspNormal=normal;im.dataset.pspActive=active||normal;return im;}
 function rowPair(text){
  if(/蓝牙|连接|配对|Xperia|Nothing Phone/.test(text))return ['CG','DI'];
  if(/日程|安排|项目讨论|整理素材|明日/.test(text))return ['BZ','DB'];
  if(/消息|通知|微信/.test(text))return ['FW','GE'];
  if(/ChatGPT|AI|转交/.test(text))return ['AP','AP'];
  if(/主题/.test(text))return ['BX','CZ'];
  if(/照片|相机|备份/.test(text))return ['AL','BW'];
  if(/按键音|声音|录音/.test(text))return ['CB','DD'];
  if(/实验/.test(text))return ['AJ','AJ'];
  if(/Nothing|Play Station/.test(text))return ['BX','CZ'];
  return ['BJ','BR'];
 }
 function setCurrent(container,button){
  container.querySelectorAll(':scope > button').forEach(b=>{
   const on=b===button;b.classList.toggle('psp-current-item',on);const im=b.querySelector('.psp-secondary-icon,.firmware-row-icon');
   if(im?.dataset.pspNormal){const next=assets+im.dataset[on?'pspActive':'pspNormal']+'.png';if(im.getAttribute('src')!==next)im.src=next;}
  });
 }
 function decorate(){
  if(root.classList.contains('host'))return;
  root.querySelectorAll('.row,.agenda-created').forEach(b=>{
   if(b.dataset.pspSecondary)return;b.dataset.pspSecondary='true';const pair=rowPair(b.textContent);
   let im=b.querySelector('.firmware-row-icon');if(!im){im=image(...pair,'psp-secondary-icon');b.prepend(im);}else{im.dataset.pspNormal=pair[0];im.dataset.pspActive=pair[1];}
   b.classList.add('psp-secondary-row');b.addEventListener('focus',()=>setCurrent(b.parentElement,b));b.addEventListener('pointerenter',()=>setCurrent(b.parentElement,b));
  });
  root.querySelectorAll('.ps-option-sheet>button').forEach(b=>{
   if(b.dataset.pspSecondary)return;b.dataset.pspSecondary='true';const text=b.textContent.trim();
   const name=/试听|播放控制/.test(text)?'play':/曲目信息/.test(text)?'EX':/删除|返回/.test(text)?'tex_circle':/相机/.test(text)?'AL':/备份/.test(text)?'BW':'tex_cross';
   b.prepend(image(name,name,'psp-menu-action-icon'));b.classList.add('psp-secondary-option');b.addEventListener('focus',()=>setCurrent(b.parentElement,b));b.addEventListener('pointerenter',()=>setCurrent(b.parentElement,b));
  });
  root.querySelectorAll('.content,.dialog,.ps-option-sheet,.agenda-new-list').forEach(c=>{const bs=[...c.children].filter(b=>b.matches('button.psp-secondary-row,button.psp-secondary-option'));if(bs.length&&!bs.some(b=>b.classList.contains('psp-current-item')))setCurrent(c,bs.find(b=>!b.disabled)||bs[0]);});
  const title=root.querySelector('.content>h1');if(title&&!title.dataset.pspPageIcon){title.dataset.pspPageIcon='true';const t=title.textContent;const pair=/日程/.test(t)?['BZ','DB']:/速记/.test(t)?['BJ','BR']:/照片/.test(t)?['AL','BW']:/设置|实验/.test(t)?['AJ','AJ']:/状态/.test(t)?['BX','CZ']:/消息/.test(t)?['FW','GE']:['AP','AP'];title.prepend(image(...pair,'psp-function-icon'));title.classList.add('psp-function-heading');}
 }
 const observer=new MutationObserver(records=>{if(!records.some(r=>[...r.addedNodes].some(n=>n.nodeType===1&&!n.matches?.('.psp-secondary-icon,.psp-menu-action-icon,.psp-function-icon,.psp-original-ink,.psp-text-bitmap,.psp-input-ink,.psp-input-caret'))))return;if(!scheduled){scheduled=true;requestAnimationFrame(()=>{scheduled=false;observer.disconnect();decorate();observe();});}});
 function observe(){observer.observe(root,{childList:true,subtree:true});}decorate();observe();
})();
