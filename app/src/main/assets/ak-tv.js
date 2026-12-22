/*
 * AnimeKompi — D-pad / remote navigation for Android TV & STB.
 *
 * The native activity forwards DPAD_UP / DOWN / LEFT / RIGHT to __akNav(dir),
 * OK / ENTER to __akClick(), and page scrolling while in pointer mode to __akScroll(dy).
 * Focus is moved geometrically (spatial navigation) between visible, focusable elements.
 */
(function () {
  'use strict';

  if (window.__akTvInstalled) {
    if (window.__akTvSetup) window.__akTvSetup();
    return;
  }
  window.__akTvInstalled = true;

  var FOCUSABLE = [
    'a[href]',
    'button',
    'input:not([type="hidden"])',
    'select',
    'textarea',
    'summary',
    '[tabindex]',
    '[role="button"]',
    '[role="link"]',
    '[contenteditable="true"]',
    'video[controls]',
    'audio[controls]'
  ].join(',');

  var lastFocused = null;

  /**
   * Some ad scripts (e.g. the gfanaxr / apiguinee click-under) inject a nearly
   * transparent full-screen layer: <div style="position:fixed;inset:0;opacity:.01">
   * <a href="...">. Those anchors span the whole viewport and would swallow the
   * focus ring and every OK press, so they must never be navigation candidates.
   */
  function isClickUnderOverlay(el) {
    var vw = window.innerWidth;
    var vh = window.innerHeight;
    var node = el;
    for (var depth = 0; node && node.nodeType === 1 && node !== document.body && node !== document.documentElement && depth < 6; depth++, node = node.parentElement) {
      var cs;
      try {
        cs = window.getComputedStyle(node);
      } catch (e) {
        return false;
      }
      if (!cs || (cs.position !== 'fixed' && cs.position !== 'absolute')) continue;
      var r = node.getBoundingClientRect();
      var coversViewport = r.width >= vw * 0.9 && r.height >= vh * 0.9;
      if (!coversViewport) continue;
      var opacity = cs.opacity === '' ? 1 : parseFloat(cs.opacity);
      if (opacity < 0.05 || cs.visibility === 'hidden' || cs.pointerEvents === 'none') return true;
    }
    return false;
  }

  function isUsable(el) {
    if (!el || el.nodeType !== 1) return false;
    if (el.disabled) return false;
    if (el.getAttribute('aria-hidden') === 'true') return false;
    if (el.classList && el.classList.contains('skip-link')) return false;
    if (el.hasAttribute('tabindex') && el.tabIndex < 0 && el.tagName !== 'VIDEO' && el.tagName !== 'AUDIO') return false;
    if (el.closest && el.closest('[hidden], [inert], dialog:not([open])')) return false;

    var cs;
    try {
      cs = window.getComputedStyle(el);
    } catch (e) {
      return false;
    }
    if (!cs || cs.display === 'none' || cs.visibility === 'hidden' || parseFloat(cs.opacity) === 0) return false;

    var r = el.getBoundingClientRect();
    if (r.width < 4 || r.height < 4) return false;

    // Fixed elements parked off-screen (skip links, hidden banners) are not reachable.
    if (cs.position === 'fixed' && (r.bottom <= 0 || r.top >= window.innerHeight || r.right <= 0 || r.left >= window.innerWidth)) {
      return false;
    }

    // A single interactive element covering ~the whole viewport is an ad overlay / click-under, not a control.
    if (r.width >= window.innerWidth * 0.9 && r.height >= window.innerHeight * 0.9) return false;
    if (isClickUnderOverlay(el)) return false;
    return true;
  }

  function clearFocusMarks(except) {
    var marked = document.querySelectorAll('.ak-focus');
    for (var i = 0; i < marked.length; i++) {
      if (marked[i] !== except) marked[i].classList.remove('ak-focus');
    }
  }

  function markFocus(el) {
    clearFocusMarks(el);
    if (el && el.classList) el.classList.add('ak-focus');
  }

  function focusElement(el, scroll) {
    if (!el) return false;
    try {
      el.focus({ preventScroll: true });
    } catch (e) {
      try { el.focus(); } catch (e2) { /* ignore */ }
    }
    // focus() is silently ignored for elements outside a modal <dialog>, etc.
    if (document.activeElement !== el) {
      var active = document.activeElement;
      if (active && active !== document.body) markFocus(active);
      return false;
    }
    markFocus(el);
    lastFocused = el;
    if (scroll !== false) {
      try {
        el.scrollIntoView({ block: 'center', inline: 'nearest', behavior: 'auto' });
      } catch (e) {
        try { el.scrollIntoView(); } catch (e2) { /* ignore */ }
      }
    }
    return true;
  }

  function openDialog() {
    return document.querySelector('dialog[open]');
  }

  function visibleCandidates() {
    // While a modal (ad popup, trailer) is open, only its own controls are reachable.
    var scope = openDialog() || document;
    var nodes = scope.querySelectorAll(FOCUSABLE);
    var out = [];
    for (var i = 0; i < nodes.length; i++) {
      if (isUsable(nodes[i])) out.push(nodes[i]);
    }
    return out;
  }

  function pickInitial(cands) {
    var scope = openDialog() || document;
    var preferred = scope.querySelector('.hero a[href], #main-content a[href], main a[href]');
    if (preferred && isUsable(preferred)) return preferred;
    // Second try: the first real link in the main column.
    for (var i = 0; i < cands.length; i++) {
      if (cands[i].closest && cands[i].closest('#main-content, main')) return cands[i];
    }
    return cands[0];
  }

  function currentElement() {
    var active = document.activeElement;
    if (active && active !== document.body && active !== document.documentElement && isUsable(active)) return active;
    if (lastFocused && document.contains(lastFocused) && isUsable(lastFocused)) return lastFocused;
    return null;
  }

  /**
   * Move focus one step in a direction using a simple geometric score:
   * primary distance + 2.5 * secondary distance, with an overlap bonus.
   */
  window.__akNav = function (dir) {
    var cands = visibleCandidates();
    if (!cands.length) return false;

    var current = currentElement();
    if (!current) {
      return focusElement(pickInitial(cands));
    }

    var cr = current.getBoundingClientRect();
    var cx = cr.left + cr.width / 2;
    var cy = cr.top + cr.height / 2;
    var best = null;
    var bestScore = Infinity;

    for (var i = 0; i < cands.length; i++) {
      var el = cands[i];
      if (el === current || current.contains(el) || el.contains(current)) continue;

      var r = el.getBoundingClientRect();
      var x = r.left + r.width / 2;
      var y = r.top + r.height / 2;
      var dx = x - cx;
      var dy = y - cy;
      var primary;
      var secondary;

      if (dir === 'left') { primary = -dx; secondary = Math.abs(dy); }
      else if (dir === 'right') { primary = dx; secondary = Math.abs(dy); }
      else if (dir === 'up') { primary = -dy; secondary = Math.abs(dx); }
      else { primary = dy; secondary = Math.abs(dx); }

      if (primary <= 4) continue;

      var overlap;
      if (dir === 'left' || dir === 'right') {
        overlap = Math.max(0, Math.min(cr.bottom, r.bottom) - Math.max(cr.top, r.top));
      } else {
        overlap = Math.max(0, Math.min(cr.right, r.right) - Math.max(cr.left, r.left));
      }
      if (overlap > 0) secondary = Math.max(0, secondary - overlap / 2);

      var score = primary + secondary * 2.5;
      if (score < bestScore) {
        bestScore = score;
        best = el;
      }
    }

    if (!best) return false;
    return focusElement(best);
  };

  window.__akClick = function () {
    var el = currentElement();
    if (!el) {
      var cands = visibleCandidates();
      if (cands.length) focusElement(pickInitial(cands));
      return false;
    }
    // Text fields: focus/click so the system keyboard can open on TV.
    if (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA') {
      try { el.focus(); } catch (e) { /* ignore */ }
      try { el.click(); } catch (e) { /* ignore */ }
      return true;
    }
    try { el.click(); } catch (e) { /* ignore */ }
    return true;
  };

  window.__akRecenter = function () {
    var el = currentElement();
    if (el) {
      markFocus(el);
      return true;
    }
    var cands = visibleCandidates();
    if (cands.length) focusElement(pickInitial(cands));
    return true;
  };

  window.__akScroll = function (dy) {
    window.scrollBy(0, dy);
    return true;
  };

  window.__akTvSetup = function () {
    document.documentElement.classList.add('ak-tv');
    // After a SPA re-render, re-mark the element that still has DOM focus (if any).
    window.setTimeout(function () {
      var active = document.activeElement;
      if (active && active !== document.body && isUsable(active)) {
        markFocus(active);
      }
    }, 80);
  };

  document.addEventListener('focusin', function (event) {
    var el = event.target;
    if (el && el.nodeType === 1 && el !== document.body && el !== document.documentElement) {
      lastFocused = el;
      if (document.documentElement.classList.contains('ak-tv')) markFocus(el);
    }
  }, true);

  // A real mouse / air-mouse click should not leave the keyboard ring behind.
  document.addEventListener('mousedown', function () {
    clearFocusMarks(null);
  }, true);

  window.__akTvSetup();
})();
