/*
 * AnimeKompi — thin JS bridge between the site and the Android WebView shell.
 * Keeps in-site navigation inside the app, hands external links to the browser,
 * and blocks pop-under windows from hijacking the WebView.
 */
(function () {
  'use strict';
  if (window.__akBridgeInstalled) return;
  window.__akBridgeInstalled = true;

  function bridge() {
    return (window.Android && typeof window.Android.openExternal === 'function') ? window.Android : null;
  }

  function openExternal(url) {
    try {
      if (!url) return false;
      var abs = new URL(String(url), location.href).href;
      if (!/^https?:/i.test(abs)) return false;
      var b = bridge();
      if (!b) return false;
      b.openExternal(abs);
      return true;
    } catch (e) {
      return false;
    }
  }

  // window.open(...) (ads, share dialogs, target=_blank helpers) goes to the system browser,
  // never to a second WebView window.
  try {
    window.open = function (url) {
      if (url) openExternal(url);
      return null;
    };
  } catch (e) { /* ignore */ }

  // target="_blank" and download links are handed to the browser instead of dead-ending.
  document.addEventListener('click', function (event) {
    var anchor = event.target && event.target.closest ? event.target.closest('a[href]') : null;
    if (!anchor) return;
    var href = anchor.getAttribute('href') || '';
    if (href.charAt(0) === '#') return;
    if (anchor.target === '_blank' || anchor.hasAttribute('download')) {
      var abs;
      try {
        abs = new URL(anchor.href, location.href).href;
      } catch (e) {
        return;
      }
      if (/^https?:/i.test(abs)) {
        event.preventDefault();
        event.stopPropagation();
        openExternal(abs);
      }
    }
  }, true);

  // Long-press context menu on posters is distracting on TV; text copy still works.
  document.addEventListener('contextmenu', function (event) {
    var t = event.target;
    if (t && t.closest && t.closest('img, picture, a')) event.preventDefault();
  });
})();
