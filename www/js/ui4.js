(function(){
if(window.__ui4)return;window.__ui4=1;
const q=s=>document.querySelector(s),A=()=>store.get('auth',null);
const sv=p=>`<svg viewBox="0 0 24 24">${p}</svg>`;
const IC={x:'<path d="M6 6l12 12M18 6L6 18"/>',pin:'<path d="M9 4h6l-1 6 3 3H7l3-3zM12 13v7"/>',mut:'<path d="M4 9v6h4l5 4V5L8 9zM17 9l4 6M21 9l-4 6"/>',arch:'<rect x="3.5" y="4.5" width="17" height="4" rx="1"/><path d="M5 8.5V18a1.5 1.5 0 0 0 1.5 1.5h11A1.5 1.5 0 0 0 19 18V8.5M10 12.5h4"/>',del:'<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/>',all:'<path d="M4 12l5 5L20 6"/>'};
const key=e=>(e.dataset.k?'c':'u')+e.dataset.id;
const rows=()=>[...document.querySelectorAll('#chats .ci[data-id]')];
const tst=t=>{if(typeof toast==='function')toast(t)};
let sel=new Set();
async function post(p,b){
 const a=A(),r=await fetch(PICKO_SERVER+p,{method:'POST',headers:{'Content-Type':'application/json',Authorization:'Bearer '+a.token},body:JSON.stringify(b)});
 if(!r.ok){const j=await r.json().catch(()=>({}));throw new Error(j.error||'خطا')}
}
function paint(){
 rows().forEach(e=>e.classList.toggle('sel',sel.has(key(e))));
 let b=q('#selbar2');
 if(!sel.size){if(b)b.remove();return}
 if(!b){b=document.createElement('div');b.id='selbar2';document.body.appendChild(b);b.onclick=e=>{const t=e.target.closest('[data-a]');if(t)act(t.dataset.a)}}
 if(b._n===sel.size)return;
 b._n=sel.size;
 b.innerHTML=`<button data-a="x">${sv(IC.x)}</button><b>${sel.size.toLocaleString('fa-IR')}</b>`+['all','pin','mut','arch','del'].map(a=>`<button data-a="${a}">${sv(IC[a])}</button>`).join('');
}
function act(a){
 const ks=[...sel],info=k=>[k[0]==='c'?1:0,+k.slice(1)];
 const fin=()=>{sel.clear();paint()};
 if(a==='x')return fin();
 if(a==='all'){rows().forEach(e=>sel.add(key(e)));return paint()}
 if(a==='pin'){
  const P=store.get('pin',[]),all=ks.every(k=>P.includes(k));
  store.set('pin',all?P.filter(k=>!ks.includes(k)):[...P.filter(k=>!ks.includes(k)),...ks]);
  tst(all?'سنجاق برداشته شد':'سنجاق شد');return fin();
 }
 if(a==='mut'||a==='arch'){
  const S=store.get(a,[]),all=ks.every(k=>S.includes(k));
  ks.forEach(k=>{if(S.includes(k)===all){const i=info(k);Chat.act(i[0],i[1],a)}});
  return fin();
 }
 if(a==='del'){
  const d=document.createElement('div');d.className='over';
  d.innerHTML=`<div class="glass"><h3>حذف ${ks.length.toLocaleString('fa-IR')} گفتگو</h3><button class="pb dg" id="d4y">حذف</button><button class="pb" id="d4n">انصراف</button></div>`;
  document.body.appendChild(d);
  q('#d4n').onclick=()=>d.remove();
  q('#d4y').onclick=async()=>{
   d.remove();
   try{for(const k of ks){const i=info(k);if(i[0])await post('/api/cleave',{id:i[1]});else await post('/api/dchat',{uid:i[1]})}tst('حذف شد')}catch(e){tst(e.message)}
   fin();Chat.render();
  };
 }
}
let lp=0,fired=false,st=[0,0];
document.addEventListener('pointerdown',e=>{
 const r=e.target.closest&&e.target.closest('#chats .ci[data-id]');
 clearTimeout(lp);fired=false;if(!r)return;
 st=[e.clientX,e.clientY];
 lp=setTimeout(()=>{fired=true;sel.add(key(r));paint();if(navigator.vibrate)navigator.vibrate(15)},450);
},true);
document.addEventListener('pointermove',e=>{if(Math.abs(e.clientX-st[0])+Math.abs(e.clientY-st[1])>12)clearTimeout(lp)},true);
['pointerup','pointercancel'].forEach(n=>document.addEventListener(n,()=>clearTimeout(lp),true));
document.addEventListener('click',e=>{
 const r=e.target.closest&&e.target.closest('#chats .ci[data-id]');if(!r)return;
 if(fired){fired=false;e.stopPropagation();e.preventDefault();return}
 if(sel.size){e.stopPropagation();e.preventDefault();const k=key(r);sel.has(k)?sel.delete(k):sel.add(k);paint()}
},true);
function pins(){
 const P=store.get('pin',[]),R0=rows();if(!R0.length)return;
 const par=R0[0].parentElement,R=R0.filter(e=>e.parentElement===par);
 R.forEach(e=>e.classList.toggle('pinned',P.includes(key(e))));
 const top=R.filter(e=>P.includes(key(e))).sort((a,b)=>P.indexOf(key(a))-P.indexOf(key(b)));
 const want=[...top,...R.filter(e=>!P.includes(key(e)))];
 if(want.some((e,i)=>e!==R[i]))want.forEach(e=>par.appendChild(e));
}
function ensureArch(){
 const m=q('#mset');if(!m||m.querySelector('#archcard'))return;
 const c=document.createElement('div');c.className='mc';c.id='archcard';
 const on=store.get('archhide',false);
 c.innerHTML=`<div class="mr"><span class="mi" style="background:#64748b">${sv(IC.arch)}</span><div class="mt"><b>پنهان کردن بایگانی</b><small>پوشه‌ی بایگانی توی لیست چت‌ها دیده نشه</small></div><button class="tg${on?' on':''}" id="archtg"></button></div>`;
 const last=m.lastElementChild;last?m.insertBefore(c,last):m.appendChild(c);
 q('#archtg').onclick=e=>{e.stopPropagation();const b=e.currentTarget,v=!b.classList.contains('on');b.classList.toggle('on',v);store.set('archhide',v);document.documentElement.dataset.ah=v?1:0};
}
let back=0,sc={},ms=null,msv=0,had=false;
document.addEventListener('click',e=>{if(e.target.closest&&e.target.closest('#spg .lb'))back=Date.now()},true);
document.addEventListener('scroll',e=>{
 const c=e.target;if(!c||!c.classList)return;
 if(c.classList.contains('spg')||c.classList.contains('spc')){
  const h=(c.closest('.spg')||c).querySelector('.sph b');
  if(h){const o=sc[h.textContent]||(sc[h.textContent]={});o[c.classList.contains('spg')?'g':'c']=c.scrollTop}
 }else if(c.querySelector&&c.querySelector('#mset')&&!q('#spg')){ms=c;msv=c.scrollTop}
},true);
const pb=window.PKBack;
window.PKBack=()=>{
 if(sel.size){sel.clear();paint();return true}
 if(q('#spg'))back=Date.now();
 else if(q('#chats.on')&&!q('#chatv')){const a=q('#chats .ci.arch[data-arch="0"]');if(a){a.click();return true}}
 return pb?pb():false;
};
function smooth(){
 const d=q('#spg'),has=!!d;
 if(d&&!d.dataset.s){
  d.dataset.s=1;
  const h=d.querySelector('.sph b'),o=h&&sc[h.textContent];
  if(Date.now()-back<600){
   d.classList.add('nob');
   if(o)requestAnimationFrame(()=>{d.scrollTop=o.g||0;const c=d.querySelector('.spc');if(c)c.scrollTop=o.c||0});
  }
  d.querySelectorAll('[data-a]').forEach(e=>{if(/تغییر پس‌زمینه/.test(e.textContent))e.style.display='none'});
 }
 if(had&&!has&&ms){const e=ms,v=msv;requestAnimationFrame(()=>requestAnimationFrame(()=>{e.scrollTop=v}))}
 had=has;
}
let pend=false;
function scan(){
 pend=false;pins();ensureArch();smooth();
 document.documentElement.dataset.ah=store.get('archhide',false)?1:0;
 if(sel.size)paint();
}
new MutationObserver(()=>{if(!pend){pend=true;requestAnimationFrame(scan)}}).observe(document.body,{childList:true,subtree:true});
scan();
})();
