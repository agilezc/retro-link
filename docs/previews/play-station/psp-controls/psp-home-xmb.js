/* Home XMB: horizontal categories with a vertical, icon-led child axis. */
(()=>{
 let child=0,lastCategory=-1;
 const gameIcon=new URL('psp-controls/AO.png',location.href).href;
 if(!features.includes('游戏')){features.push('游戏');icons.push(gameIcon);routes.push('games');}
 if(!features.includes('短信')){features.push('短信');icons.push(new URL('psp-controls/FW.png',location.href).href);routes.push('sms');}
 function openPlayGames(){pop('Xperia PLAY','<p>打开本机 Xperia PLAY 游戏中心。</p><p>网页仅演示跳转；手机启动入口尚待实机核对。</p>');}

 function items(){
  const defs=[
   [{name:'晴天',sub:'周杰伦',icon:'cover',active:'cover',run:()=>go('music')},{name:'曲目信息',sub:'查看正在播放的音乐',icon:'EX',run:()=>{go('music');showTrackInfo();}}],
   [{name:'今天的日程',sub:'查看同步安排',icon:'BZ',active:'DB',run:()=>go('agenda')},{name:'新增日程',sub:'写入新的日程',icon:'AK',run:()=>{go('agenda');createAgenda();}}],
   [{name:'打开速记',sub:'文字与录音',icon:'BJ',active:'BR',run:()=>go('note')},{name:'开始录音',sub:'记录语音笔记',icon:'CB',active:'DD',run:()=>{go('note');if(!recording)toggleRecording();}}],
   [{name:'打开相机',sub:backup?'自动备份已开启':'首次使用先开启备份',icon:'AL',active:'BW',run:()=>{go('photos');if(backup)cameraPreview();}},{name:'照片自动备份',sub:backup?'已开启':'未开启',icon:'BW',run:()=>go('photos')}],
   [{name:'连接手机',sub:'选择与配对',icon:'CG',active:'DI',run:choosePeer},{name:'主题',sub:themeName,icon:'BX',active:'CZ',run:themePreview},{name:'更多设置',sub:'备份、按键音与实验功能',icon:'AJ',run:()=>go('settings')}],
   [{name:'主手机状态',sub:'Nothing Phone (3a)',icon:'BX',active:'CZ',run:()=>go('phone-status')},{name:'音乐遥控',sub:'控制主手机播放',icon:'AM',run:()=>go('music')},{name:'找手机',sub:finding?'停止响铃':'让主手机响铃',icon:'CB',active:'DD',run:()=>{go('phone-status');finding=!finding;render();}}]
  ];defs.push([{name:'Xperia PLAY',sub:'本机游戏中心',icon:'xperia-play',run:openPlayGames}]);defs.push([{name:'收件箱',sub:'查看与回复短信',icon:'FW',active:'GE',run:()=>openSmsPreview()},{name:'新建短信',sub:'通过主手机发送',icon:'AK',run:()=>smsCompose(false)}]);return defs[idx];
 }
 const previousSony=sony;
 sony=function(){
  if(page!=='home')return previousSony();
  if(lastCategory!==idx){lastCategory=idx;child=0;}
  const list=items();child=Math.min(child,list.length-1);
  const order=[(idx+features.length-1)%features.length,...Array.from({length:Math.min(5,features.length-1)},(_,i)=>(idx+i)%features.length)];
  const categories='<div class="xmb-categories psp-home-categories">'+order.map(i=>'<button class="xmb-category '+(i===idx?'chosen':'')+'" onclick="selectCategory('+i+')"><img src="'+(/^(data:|https?:|file:)/.test(icons[i])?icons[i]:A+icons[i])+'" alt=""><span>'+features[i]+'</span></button>').join('')+'</div>';
  const start=Math.max(0,Math.min(child-1,list.length-3));
  const rows='<div class="psp-home-children" aria-label="'+features[idx]+'子项目">'+list.slice(start,start+3).map((x,k)=>{const i=start+k;return '<button class="psp-home-child '+(i===child?'is-current':'')+'" data-child="'+i+'" aria-current="'+(i===child?'true':'false')+'" onclick="pspHomeActivate('+i+')" onfocus="pspHomeSelect('+i+')" onmouseenter="pspHomeSelect('+i+')"><span class="psp-home-child-glyph"><img class="'+(x.icon==='cover'?'is-cover':'')+'" src="psp-controls/'+(i===child?x.active||x.icon:x.icon)+'.png" data-normal="'+x.icon+'" data-active="'+(x.active||x.icon)+'" alt=""></span><span class="psp-home-child-copy">'+x.name+'<small>'+x.sub+'</small></span></button>';}).join('')+'</div>';
  let original=previousSony();const match=original.match(/<section class="content">[\s\S]*?<\/section>/);if(!match)return original;
  original=original.replace(match[0],'<section class="content psp-home-content">'+categories+rows+'</section>');
  return original.replace('← → 切换分类　↓ 选择项目　Enter 打开','← → 分类　↑ ↓ 子项目　Enter 打开');
 };
 window.pspHomeSelect=function(i){child=i;document.querySelectorAll('.psp-home-child').forEach(b=>{const current=Number(b.dataset.child)===i;b.classList.toggle('is-current',current);b.setAttribute('aria-current',current?'true':'false');const im=b.querySelector('.psp-home-child-glyph img');const src='psp-controls/'+im.dataset[current?'active':'normal']+'.png';if(im.getAttribute('src')!==src)im.src=src;});};
 window.pspHomeActivate=function(i){child=i;items()[i].run();};
 document.addEventListener('keydown',e=>{
  if(mode!=='sony'||page!=='home'||modal||!['ArrowLeft','ArrowRight','ArrowUp','ArrowDown','Enter'].includes(e.key))return;
  e.preventDefault();e.stopImmediatePropagation();
  if(e.key==='ArrowLeft'||e.key==='ArrowRight'){idx=(idx+(e.key==='ArrowLeft'?-1:1)+features.length)%features.length;child=0;render();return;}
  if(e.key==='Enter'){window.pspHomeActivate(child);return;}
  child=Math.max(0,Math.min(items().length-1,child+(e.key==='ArrowDown'?1:-1)));render();document.querySelector('.psp-home-child[data-child="'+child+'"]')?.focus();
 },true);
 render();
})();
