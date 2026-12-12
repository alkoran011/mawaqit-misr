/* المصحف في الويب: بيقرا نفس ملف تخطيط الصفحات اللي في تطبيق أندرويد
   (content/quran-pages.txt) — ٦٠٤ صفحة، كل سطر زي ما هو، وفاصل اسم السورة
   بعرض عمود الآيات زي النسخة الجديدة. قراءة بس، من غير أي نص مكتوب هنا. */
var Mushaf = (function () {
  'use strict';

  var pages = null;          // { pageNo: [ {kind, title, bismillah, words[]}, ... ] }
  var surahPages = null;     // { surahNo: pageNo }
  var surahNames = null;     // [ "الفاتحة", ... ] بالترتيب
  var loading = null;
  var current = 1;

  function ar(s) {
    return String(s).replace(/[0-9]/g, function (d) { return "٠١٢٣٤٥٦٧٨٩"[+d]; });
  }

  function parse(raw) {
    pages = {};
    surahPages = {};
    surahNames = [];
    var lines = raw.split("\n");
    var cur = null;
    for (var i = 0; i < lines.length; i++) {
      var row = lines[i];
      if (!row) continue;
      if (row.charAt(0) === "#") {
        var h = row.split("\t");
        if (h.length >= 3 && h[0] === "#surah") {
          var s = parseInt(h[1], 10), p = parseInt(h[2], 10);
          if (!isNaN(s) && !isNaN(p)) surahPages[s] = p;
        }
        continue;
      }
      var f = row.split("\t");
      if (f.length < 4) continue;
      var pageNo = parseInt(f[0], 10), kind = f[2], payload = f[3];
      if (isNaN(pageNo)) continue;
      if (!pages[pageNo]) { pages[pageNo] = []; cur = pages[pageNo]; }
      cur = pages[pageNo];
      if (kind === "T") {
        cur.push({ kind: "T", title: payload });
        if (surahNames.indexOf(payload) < 0) surahNames.push(payload);
      } else if (kind === "B") {
        cur.push({ kind: "B", bismillah: payload });
      } else if (kind === "W") {
        var toks = payload.split("\u0001").map(function (tok) {
          var t = tok.split("\u0002");
          var w = t[0] || "";
          return { text: w, ayah: w.charAt(0) === "\u06DD" };
        }).filter(function (w) { return w.text.length > 0; });
        cur.push({ kind: "W", tokens: toks });
      }
    }
  }

  function load(cb) {
    if (pages) { cb(); return; }
    if (loading) { loading.push(cb); return; }
    loading = [cb];
    fetch("data/quran-pages.txt").then(function (r) { return r.text(); }).then(function (raw) {
      parse(raw);
      var q = loading; loading = null;
      q.forEach(function (f) { f(); });
    }).catch(function () {
      var box = document.getElementById("mushaf");
      if (box) box.innerHTML = '<p class="mline">تعذّر تحميل المصحف — افتح الصفحة مرة تانية وأنت متصل.</p>';
    });
  }

  function render(page) {
    current = Math.max(1, Math.min(604, parseInt(page, 10) || 1));
    try { localStorage.setItem("mawaqit.page", String(current)); } catch (e) {}
    var box = document.getElementById("mushaf");
    var rows = pages[current];
    box.innerHTML = "";
    if (!rows) { box.innerHTML = '<p class="mline">الصفحة مش موجودة</p>'; return; }
    rows.forEach(function (row) {
      if (row.kind === "T") {
        var frame = document.createElement("div");
        frame.className = "mframe";
        var d1 = document.createElement("span"); d1.className = "dm"; d1.textContent = "◆";
        var nm = document.createElement("span"); nm.className = "nm";
        nm.textContent = /^سورة/.test(row.title) ? row.title : "سورة " + row.title;
        var d2 = document.createElement("span"); d2.className = "dm"; d2.textContent = "◆";
        frame.appendChild(d1); frame.appendChild(nm); frame.appendChild(d2);
        box.appendChild(frame);
      } else if (row.kind === "B") {
        var b = document.createElement("p");
        b.className = "mline b";
        b.textContent = row.bismillah;
        box.appendChild(b);
      } else {
        var p = document.createElement("p");
        p.className = "mline";
        /* كل كلمة وعلامة آيتها في وحدة واحدة ما تتكسرش: العلامة عمرها ما تقف لوحدها في سطر */
        var grp = null;
        row.tokens.forEach(function (tok, i) {
          if (tok.ayah) {
            var mark = ayahEl(tok.text.slice(1));
            if (grp) {
              grp.appendChild(document.createTextNode("\u00a0"));
              grp.appendChild(mark);
            } else {
              grp = document.createElement("span");
              grp.className = "w";
              grp.appendChild(mark);
              p.appendChild(grp);
            }
          } else {
            if (i) p.appendChild(document.createTextNode(" "));
            grp = document.createElement("span");
            grp.className = "w";
            grp.textContent = tok.text;
            p.appendChild(grp);
          }
        });
        box.appendChild(p);
      }
    });
    fitLines(box);
    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(function () { fitLines(box); });
    }
    var foot = document.createElement("div");
    foot.className = "mfoot";
    foot.textContent = "الصفحة " + ar(current);
    box.appendChild(foot);
    var lbl = document.getElementById("page-label");
    if (lbl) lbl.textContent = "صفحة " + ar(current) + " من ٦٠٤";
    fillSurahSelect();
    syncSurahSelect();
  }

  /* القائمة اللي فوق تعكس السورة اللي الصفحة الحالية جواها:
     آخر سورة بدايتها قبل الصفحة أو عليها. */
  function syncSurahSelect() {
    var sel = document.getElementById("surah");
    if (!sel || !surahPages) return;
    var best = null;
    Object.keys(surahPages).forEach(function (s) {
      var pg = surahPages[s];
      if (pg <= current && (best === null || pg > surahPages[best])) best = s;
    });
    var idx = 0;
    for (var i = 0; i < sel.options.length; i++) {
      if (sel.options[i].getAttribute("data-surah") === String(best)) { idx = i; break; }
    }
    sel.selectedIndex = idx;
  }

  /* كل سطر من ملف الصفحة لازم يطلع سطر واحد بعرض العمود زي التطبيق:
     بنقيس أطول سطر في الصفحة ونصغّر الخط لحد ما يدخل، وبعد كده الضبط على الطرفين
     بيوزّع الكلمات على العرض من غير ما سطر يتكسّر لجزيرتين. */
  function ayahEl(numText) {
    var mark = document.createElement("span");
    mark.className = "ay";
    var svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.setAttribute("viewBox", "0 0 40 40");
    svg.setAttribute("aria-hidden", "true");
    var use = document.createElementNS("http://www.w3.org/2000/svg", "use");
    use.setAttribute("href", "#rosette");
    use.setAttributeNS("http://www.w3.org/1999/xlink", "xlink:href", "#rosette");  // سفاري القديم
    svg.appendChild(use);
    var num = document.createElement("b");
    num.textContent = numText;
    mark.appendChild(svg); mark.appendChild(num);
    return mark;
  }

  function fitLines(box) {
    var ps = box.querySelectorAll(".mline");
    if (!ps.length) return;
    for (var z = 0; z < ps.length; z++) ps[z].style.fontSize = "";  // ارجع للمقاس الأصلي قبل أي قياس
    var cs = window.getComputedStyle(box);
    var inner = box.clientWidth - parseFloat(cs.paddingLeft) - parseFloat(cs.paddingRight);
    if (!(inner > 0)) return;
    var first = window.getComputedStyle(ps[0]);
    var base = parseFloat(first.fontSize) || 20;
    var meas = document.createElement("span");
    meas.style.cssText = "position:absolute;left:-9999px;top:0;visibility:hidden;white-space:pre;";
    meas.style.fontSize = base + "px";
    meas.style.fontFamily = first.fontFamily;
    meas.style.fontWeight = first.fontWeight;
    box.appendChild(meas);
    var maxW = 0;
    for (var i = 0; i < ps.length; i++) {
      meas.innerHTML = ps[i].innerHTML;
      var mw = meas.getBoundingClientRect().width;
      if (mw > maxW) maxW = mw;
    }
    box.removeChild(meas);
    var size = (maxW > inner && maxW > 0) ? base * (inner - 1) / maxW : base;
    size = Math.max(10, Math.min(24, size));
    var apply = function (sz) {
      for (var j = 0; j < ps.length; j++) ps[j].style.fontSize = sz.toFixed(2) + "px";
    };
    apply(size);
    /* شبكة أمان: لو أي سطر لسه طالع في أكتر من سطر واحد نصغّر شوية (بنقيس عدد السطور بالطول) */
    for (var k = 0; k < 10; k++) {
      var wrapped = false;
      for (var q = 0; q < ps.length; q++) {
        var lh = parseFloat(window.getComputedStyle(ps[q]).lineHeight) || 1;
        if (ps[q].getBoundingClientRect().height > lh * 1.4) { wrapped = true; break; }
      }
      if (!wrapped) break;
      size *= 0.97;
      apply(size);
    }
  }



  function fillSurahSelect() {
    var sel = document.getElementById("surah");
    if (!sel || sel.options.length) return;
    var o0 = document.createElement("option");
    o0.value = ""; o0.textContent = "اختار سورة"; o0.setAttribute("data-surah", "");
    sel.appendChild(o0);
    Object.keys(surahPages).sort(function (a, b) { return a - b; }).forEach(function (s) {
      var o = document.createElement("option");
      o.value = String(surahPages[s]);
      o.setAttribute("data-surah", s);
      o.textContent = "سورة " + (surahNames[parseInt(s, 10) - 1] || s);
      sel.appendChild(o);
    });
  }

  function open(page) {
    load(function () { render(page); });
  }

  function bind() {
    var prev = document.getElementById("prev"), next = document.getElementById("next");
    var sel = document.getElementById("surah"), first = document.getElementById("jump-first");
    if (prev) prev.addEventListener("click", function () { render(current - 1); });
    if (next) next.addEventListener("click", function () { render(current + 1); });
    if (first) first.addEventListener("click", function () { render(1); });
    if (sel) sel.addEventListener("change", function () {
      if (sel.value) render(sel.value);
    });
  }

  var rt = null;
  window.addEventListener("resize", function () {
    if (rt) clearTimeout(rt);
    rt = setTimeout(function () {
      if (pages) render(current);
    }, 250);
  });

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", bind);
  else bind();

  return { open: open, render: render, page: function () { return current; } };
})();
