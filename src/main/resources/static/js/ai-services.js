(() => {
  const openModel = () => { document.querySelectorAll('.ai-details[id]').forEach(element => { if ('#' + element.id === window.location.hash) element.open = true; }); };
  openModel();window.addEventListener('hashchange', openModel);
  const panel = document.getElementById('ai-job-status');
  if (!panel || !['QUEUED', 'RUNNING'].includes(panel.dataset.state)) return;
  let failures = 0;
  async function poll() {
    try {
      const result = await fetch(panel.dataset.url, { headers: { Accept: 'application/json' }, cache: 'no-store', redirect: 'error' });
      if (!result.ok) throw new Error('status');
      const job = await result.json();
      panel.querySelector('[data-job-state]').textContent = job.state;
      panel.querySelector('[data-job-message]').textContent = job.message;
      if (!['QUEUED', 'RUNNING'].includes(job.state)) { window.location.reload(); return; }
      failures = 0;
    } catch (_) {
      if (++failures >= 5) { panel.querySelector('[data-job-message]').textContent = '상태를 확인할 수 없습니다. 새로고침하거나 다시 로그인하세요.'; return; }
    }
    setTimeout(poll, 1500);
  }
  setTimeout(poll, 1000);
  document.querySelectorAll('.ai-details').forEach(element => { if ('#' + element.id === window.location.hash) element.open = true; });
})();
