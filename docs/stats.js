/* عدّاد مجهول للاستخدام: زيارات، فتحات، تثبيت.
   من غير كوكيز ومن غير أي بيانات شخصية: كل عدّاد طلب واحد لخدمة عدّ مجانية
   (abacus.jasoncameron.dev) وبيرجع رقم. لو النت واقف أو الخدمة وقعت،
   التطبيق بيكمل عادي — كل الطلبات fire-and-forget وما بتوقفش أي حاجة.
   ?nocount=1 في العنوان بيوقف العدّ (للفحص الداخلي). */
var Stats = (function () {
  'use strict';

  var NS = 'mawaqit-misr';
  var API = 'https://abacus.jasoncameron.dev/hit/' + NS + '/';
  var OPEN_GAP = 30 * 60 * 1000;   // فتح جديد لو رجع للتطبيق بعد نص ساعة
  var off = /[?&]nocount=1/.test(location.search);
  /* مصدر الزيارة: كود صغير بنحطه احنا في اللينك (?s=ig) — مفيش كوكيز ولا بيانات شخصية */
  var SRC = (function () {
    var m = /[?&]s=([a-z]{2,6})/i.exec(location.search);
    var v = m ? m[1].toLowerCase() : '';
    return /^(ig|fb|yt|tt|wa|tg|x)$/.test(v) ? v : 'direct';
  })();

  function hit(key) {
    if (off) return;
    try {
      if (navigator.onLine === false) return;
      fetch(API + key, { mode: 'cors', credentials: 'omit', cache: 'no-store', keepalive: true })
        .catch(function () {});
    } catch (e) {}
  }

  function mem(k, v) {
    try {
      if (v === undefined) return localStorage.getItem('mawaqit.' + k);
      localStorage.setItem('mawaqit.' + k, v);
    } catch (e) { return null; }
  }
  function ses(k, v) {
    try {
      if (v === undefined) return sessionStorage.getItem('mawaqit.' + k);
      sessionStorage.setItem('mawaqit.' + k, v);
    } catch (e) { return null; }
  }

  /* التطبيق متثبت؟ آيفون بيقولها navigator.standalone، وأندرويد وكروم بالـdisplay-mode */
  function installed() {
    try {
      if (window.navigator.standalone === true) return true;
      var mm = window.matchMedia;
      if (!mm) return false;
      return mm('(display-mode: standalone)').matches ||
             mm('(display-mode: fullscreen)').matches ||
             mm('(display-mode: minimal-ui)').matches;
    } catch (e) { return false; }
  }

  /* ضغطة على أي زرار تحميل/تثبيت/فتح لينك التطبيق: عدّاد واحد مجهول، من غير أي تفاصيل
     عن مين ولا من فين ولا أي زرار بالظبط — رقم واحد بس عشان نعرف إن الزرار بيتلمس. */
  function countCtaTap() {
    hit('cta_taps');
    hit('cta_' + SRC);
  }

  function wireCtas() {
    var sel = '#install, a[href$=".apk"], a[href*="play.google.com"], [data-cta]';
    document.addEventListener('click', function (e) {
      var t = e.target;
      while (t && t !== document) {
        if (t.matches && t.matches(sel)) { countCtaTap(); return; }
        t = t.parentNode;
      }
    }, true);
  }

  /* التثبيت بيتعدّ مرة واحدة لكل جهاز */
  function countInstall() {
    if (mem('installed')) return;
    mem('installed', String(Date.now()));
    hit('installs');
  }

  function openedNow() {
    var now = Date.now();
    var last = parseInt(ses('opened') || '0', 10) || 0;
    ses('opened', String(now));
    return !last || now - last > OPEN_GAP;
  }

  function start() {
    if (off) return;   /* ?nocount=1: ما بيكتبش حتى علامة الجلسة، فما بيأثرش على أي عدّ تاني */
    /* زيارة: مرة واحدة في كل جلسة */
    if (!ses('visited')) { ses('visited', '1'); hit('visits'); hit('src_' + SRC); }
    /* فتح */
    if (openedNow()) hit('opens');
    /* متثبت: فتح من التطبيق المتثبت + أول تثبيت على الجهاز */
    if (installed()) { hit('standalone_opens'); countInstall(); }

    /* أي ضغطة على زرار تحميل/تثبيت */
    wireCtas();

    /* رجع للتطبيق بعد ما سابه: فتح جديد */
    document.addEventListener('visibilitychange', function () {
      if (document.visibilityState !== 'visible') return;
      if (!openedNow()) return;
      hit('opens');
      if (installed()) { hit('standalone_opens'); countInstall(); }
    });

    /* التثبيت على أندرويد/كروم */
    window.addEventListener('beforeinstallprompt', function (e) {
      e.preventDefault();
      deferred = e;
      var b = document.getElementById('install');
      if (b) b.classList.remove('hidden');
    });
    window.addEventListener('appinstalled', function () {
      countInstall();
      var b = document.getElementById('install');
      if (b) b.classList.add('hidden');
    });

    var b = document.getElementById('install');
    if (b) b.addEventListener('click', function () {
      if (!deferred) { b.classList.add('hidden'); return; }
      deferred.prompt();
      deferred.userChoice.then(function () {
        deferred = null;
        b.classList.add('hidden');
      }).catch(function () { deferred = null; b.classList.add('hidden'); });
    });
  }

  var deferred = null;

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start);
  else start();

  return { installed: installed, isOff: function () { return off; } };
})();
