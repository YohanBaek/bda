(() => {
  'use strict';
  const url = new URL(location.href);
  // Bookmarked links from the former combined page still open the concentration tab.
  if (url.hash === '#levels' && url.searchParams.get('role') !== 'LEVELS') {
    url.searchParams.set('role', 'LEVELS');
    url.searchParams.delete('page');
    url.hash = '';
    location.replace(url.toString());
    return;
  }
  if (url.searchParams.has('saved') && window.parent !== window && document.body.dataset.embeddedDocument === 'true') {
    window.parent.postMessage({type: 'bda-collection-saved'}, location.origin);
  }
})();
