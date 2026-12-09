document.addEventListener('DOMContentLoaded', () => {
  const back = document.getElementById('go-back');
  if (back) back.addEventListener('click', () => history.back());
  document.querySelectorAll('.workspace-nav a,.account-panel a').forEach(a => {
    const notice = a.hasAttribute('data-notice-nav') && (location.pathname.startsWith('/notices') || location.pathname.startsWith('/admin/notices'));
    const exact = a.pathname === location.pathname && (!a.hash || a.hash === location.hash);
    const child = a.pathname !== '/' && !a.hash && location.pathname.startsWith(a.pathname + '/');
    if (notice || exact || child) { a.classList.add('active'); a.setAttribute('aria-current', 'page'); }
  });
  const sidebar=document.getElementById('workspace-sidebar'), toggle=document.getElementById('sidebar-toggle');
  if (!sidebar || !toggle) return;
  const backdrop=document.getElementById('sidebar-backdrop'), account=document.getElementById('account-menu');
  const mobile=matchMedia('(max-width:800px)');
  let desktopHidden=false, visible=false;
  try { desktopHidden=localStorage.getItem('bda.sidebar.hidden')==='true'; } catch {}
  const apply = show => {
    visible=show;
    document.body.classList.toggle('sidebar-hidden',!show);
    document.body.classList.toggle('sidebar-mobile-open',mobile.matches && show);
    sidebar.inert=!show;sidebar.setAttribute('aria-hidden',String(!show));
    backdrop.hidden=!(mobile.matches && show);
    toggle.setAttribute('aria-expanded',String(show));
    const label=show?'메뉴 숨기기':'메뉴 펼치기';toggle.setAttribute('aria-label',label);toggle.title=label;
    if (!show && account) account.open=false;
  };
  apply(mobile.matches?false:!desktopHidden);
  toggle.addEventListener('click',()=>{
    const show=!visible;
    if (!mobile.matches) { desktopHidden=!show;try{localStorage.setItem('bda.sidebar.hidden',String(desktopHidden));}catch{} }
    apply(show);
    if (show && mobile.matches) sidebar.querySelector('.sidebar-close').focus();
  });
  const close = () => {apply(false);toggle.focus();};
  backdrop.addEventListener('click',close);sidebar.querySelector('.sidebar-close').addEventListener('click',close);
  mobile.addEventListener('change',()=>apply(mobile.matches?false:!desktopHidden));
  document.querySelectorAll('[data-open-account-menu]').forEach(button=>button.addEventListener('click',()=>{
    if(!visible)apply(true);account.open=true;account.querySelector('a').focus();
  }));
  if (location.pathname.startsWith('/account/')) account.querySelector('summary').classList.add('is-active');
  document.addEventListener('click',e=>{if(account.open&&!account.contains(e.target)&&!e.target.closest('[data-open-account-menu]'))account.open=false;});
  document.addEventListener('keydown',e=>{
    if(e.key==='Escape'){
      if(account.open){account.open=false;account.querySelector('summary').focus();e.preventDefault();}
      else if(mobile.matches&&visible){close();e.preventDefault();}
    }
    if(e.key==='Tab'&&mobile.matches&&visible){
      const targets=[...sidebar.querySelectorAll('a,button,summary,input')].filter(el=>!el.disabled&&el.getClientRects().length);
      const first=targets[0],last=targets[targets.length-1];
      if(e.shiftKey&&document.activeElement===first){last.focus();e.preventDefault();}
      else if(!e.shiftKey&&document.activeElement===last){first.focus();e.preventDefault();}
    }
  });
});

document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('form[data-confirm]').forEach(form => form.addEventListener('submit', e => { if (!confirm(form.dataset.confirm)) e.preventDefault(); }));
  const search=document.getElementById('table-search');
  if(search)search.addEventListener('input',()=>{let visible=0;document.querySelectorAll('[data-search-row]').forEach(row=>{row.hidden=!row.textContent.toLowerCase().includes(search.value.toLowerCase());if(!row.hidden)visible++;});document.getElementById('no-matches').hidden=visible>0;});
  const today=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Seoul'}).format(new Date());
  const queue=[...document.querySelectorAll('dialog.notice-popup')];
  const next=()=>{const dialog=queue.shift();if(!dialog)return;const key='bda-notice-'+dialog.dataset.noticeKey;try{if(localStorage.getItem(key)===today){next();return;}}catch{}dialog.addEventListener('close',()=>{if(dialog.querySelector('.dismiss-today').checked)try{localStorage.setItem(key,today);}catch{}next();},{once:true});dialog.showModal();};
  next();
});
