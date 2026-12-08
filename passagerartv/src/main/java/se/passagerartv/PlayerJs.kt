package se.passagerartv

/**
 * JavaScript som läggs in i varje sida. Det hittar sidans video och ger appen
 * enkla kommandon (spela/paus, hoppa, nästa, helskärm) som fungerar på både
 * SVT Play och YouTube eftersom de bara använder <video>-elementet.
 */
internal object PlayerJs {

    val INJECT = """
(function(){
  if (window.__ptv) return;
  function pick(){
    var vs = document.querySelectorAll('video'), best = null, bestScore = -1;
    for (var i = 0; i < vs.length; i++) {
      var v = vs[i], s = v.offsetWidth * v.offsetHeight;
      if (!v.paused && !v.ended) s += 1e9;
      if (s > bestScore) { bestScore = s; best = v; }
    }
    return best;
  }
  function report(){
    var v = pick();
    try {
      PTVNative.onState(!!(v && !v.paused && !v.ended), document.title || '',
        v ? (v.currentTime || 0) : 0, (v && isFinite(v.duration)) ? v.duration : 0);
    } catch (e) {}
  }
  ['play','playing','pause','ended','loadedmetadata','durationchange','seeked','emptied'].forEach(function(t){
    document.addEventListener(t, report, true);
  });
  function addStyle(){
    if (document.getElementById('__ptv_style')) return;
    var st = document.createElement('style');
    st.id = '__ptv_style';
    st.textContent =
      'html.__ptvc video.__ptvv{position:fixed!important;left:0!important;top:0!important;' +
      'width:100vw!important;height:100vh!important;max-width:none!important;max-height:none!important;' +
      'z-index:2147483647!important;background:#000!important;object-fit:contain!important;transform:none!important}' +
      'html.__ptvc,html.__ptvc body{overflow:hidden!important}';
    (document.head || document.documentElement).appendChild(st);
  }
  function cinemaOff(){
    document.documentElement.classList.remove('__ptvc');
    var o = document.querySelectorAll('video.__ptvv');
    for (var i = 0; i < o.length; i++) o[i].classList.remove('__ptvv');
  }
  function cinemaOn(v){
    addStyle(); cinemaOff();
    v.classList.add('__ptvv');
    document.documentElement.classList.add('__ptvc');
  }
  function visible(e){ var r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0; }
  function idOf(href){ var m = (href || '').match(/[?&]v=([^&#]+)/); return m ? m[1] : null; }
  window.__ptv = {
    report: report,
    toggle: function(){ var v = pick(); if (!v) return; if (v.paused || v.ended) v.play(); else v.pause(); },
    play: function(){ var v = pick(); if (v) v.play(); },
    pause: function(){ var v = pick(); if (v) v.pause(); },
    seek: function(s){ var v = pick(); if (v) v.currentTime = Math.max(0, (v.currentTime || 0) + s); },
    seekTo: function(s){ var v = pick(); if (v) v.currentTime = Math.max(0, s); },
    next: function(){
      var sels = ['.ytp-next-button', 'button.player-control-next-button', '[aria-label="Next video"]',
                  '[aria-label="Nästa video"]', '[aria-label="Nästa avsnitt"]', '[data-rt="next-episode"]'];
      for (var i = 0; i < sels.length; i++) {
        var b = document.querySelector(sels[i]);
        if (b && visible(b)) { b.click(); return; }
      }
      var els = document.querySelectorAll('button,a,[role=button]');
      for (var j = 0; j < els.length; j++) {
        var e = els[j];
        var t = ((e.getAttribute('aria-label') || '') + ' ' + (e.textContent || '')).trim();
        if (t.length < 40 && /nästa|next/i.test(t) && visible(e)) { e.click(); return; }
      }
      if (location.hostname.indexOf('youtube') >= 0) {
        var cur = idOf(location.href), as = document.querySelectorAll('a[href*="/watch?v="]');
        for (var k = 0; k < as.length; k++) {
          var id = idOf(as[k].href);
          if (id && id !== cur) { location.href = as[k].href; return; }
        }
      }
      var v = pick(); if (v) v.currentTime = (v.currentTime || 0) + 30;
    },
    fullscreen: function(){
      if (document.fullscreenElement || document.webkitFullscreenElement) {
        (document.exitFullscreen || document.webkitExitFullscreen).call(document); return;
      }
      if (document.documentElement.classList.contains('__ptvc')) { cinemaOff(); return; }
      var v = pick(); if (!v) return;
      var p = null;
      try { p = v.requestFullscreen ? v.requestFullscreen() : null; } catch (e) { p = null; }
      if (p && p.catch) p.catch(function(){ cinemaOn(v); }); else cinemaOn(v);
    }
  };
  report();
})();
""".trimIndent()

    fun call(command: String) = "$INJECT\n;try{window.__ptv && window.__ptv.$command;}catch(e){}"
}
