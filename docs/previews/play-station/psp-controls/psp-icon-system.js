/* Central icon size hierarchy; thumbnail and typography images are excluded. */
(()=>{
 const root=document.getElementById('screen');let pending=false;
 const roles=[
  {id:'category',selector:'.xmb-category img:not(.psp-text-bitmap)',slot:[72,60],size:40,selected:48,on:'.chosen'},
  {id:'home-child',selector:'.psp-home-child-glyph img:not(.is-cover)',slot:[64,48],size:28,selected:32,on:'.is-current'},
  {id:'heading',selector:'.psp-function-icon',slot:[40,32],size:28},
  {id:'list',selector:'.psp-secondary-icon,.firmware-row-icon',slot:[68,48],size:28,selected:32,on:'.psp-current-item'},
  {id:'context',selector:'.psp-menu-action-icon',slot:[32,32],size:24}
 ];
 function style(im,role){
  const parent=im.parentElement;let frame=parent.classList.contains('psp-icon-frame')?parent:null;
  if(!frame){frame=document.createElement('span');frame.className='psp-icon-frame';im.before(frame);frame.appendChild(im);}
  frame.dataset.tier=role.id;frame.style.width=role.slot[0]+'px';frame.style.height=role.slot[1]+'px';
  const apply=()=>{if(!im.naturalWidth)return;const size=role.on&&im.closest(role.on)?role.selected:role.size;
   const ratio=Math.min(size/Math.max(im.naturalWidth,im.naturalHeight),1.5);
   im.style.setProperty('width',(im.naturalWidth*ratio)+'px','important');im.style.setProperty('height',(im.naturalHeight*ratio)+'px','important');im.style.setProperty('max-width','none','important');im.style.setProperty('max-height','none','important');im.style.setProperty('object-fit','contain','important');
  };apply();if(!im.dataset.iconScaleBound){im.dataset.iconScaleBound='true';im.addEventListener('load',()=>refresh());}
 }
 function refresh(){if(root.classList.contains('host'))return;for(const role of roles)root.querySelectorAll(role.selector).forEach(im=>style(im,role));}
 const observer=new MutationObserver(records=>{if(records.every(r=>r.type==='attributes'&&r.attributeName==='class'&&r.target.classList.contains('psp-icon-frame')))return;if(!pending){pending=true;requestAnimationFrame(()=>{pending=false;observer.disconnect();refresh();observe();});}});
 function observe(){observer.observe(root,{subtree:true,childList:true,attributes:true,attributeFilter:['src','class']});}
 window.PSP_ICON_SYSTEM={refresh};refresh();observe();
})();
