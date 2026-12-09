(() => {
  function organizationCode(type, number) {
    return /^[SB]$/.test(type) && /^[0-9]{3}$/.test(number) ? type + number : '';
  }
  if (typeof module !== 'undefined') module.exports = {organizationCode};
  if (typeof document === 'undefined') return;
  for (const form of document.querySelectorAll('.document-form')) {
    const type = form.querySelector('[data-organization-type]');
    const number = form.querySelector('[data-organization-number]');
    const preview = form.querySelector('[data-organization-code-preview]');
    if (!type || !number || !preview) continue;
    const update = () => { preview.value = organizationCode(type.value, number.value) || type.value + '___'; };
    type.addEventListener('change', update); number.addEventListener('input', update); update();
  }
})();
