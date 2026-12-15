/* مواقيتي — ويب آب: المواقيت والقبلة والأذكار.
   كل الحساب على الجهاز، مفيش أي طلب شبكة غير تحميل الملفات الثابتة.
   المواقيت بتتحسب بدالة PrayerCalc نفسها اللي في تطبيق أندرويد. */
(function () {
  'use strict';

  var CITIES = [
    ["القاهرة", 30.0444, 31.2357], ["الجيزة", 30.0131, 31.2089], ["الإسكندرية", 31.2001, 29.9187],
    ["المنصورة", 31.0409, 31.3785], ["طنطا", 30.7865, 31.0004], ["الزقازيق", 30.5877, 31.5020],
    ["بنها", 30.4667, 31.1833], ["شبين الكوم", 30.5503, 31.0099], ["دمنهور", 31.0341, 30.4682],
    ["كفر الشيخ", 31.1107, 30.9388], ["دمياط", 31.4165, 31.8133], ["بورسعيد", 31.2653, 32.3019],
    ["الإسماعيلية", 30.5965, 32.2715], ["السويس", 29.9668, 32.5498], ["الفيوم", 29.3084, 30.8428],
    ["بني سويف", 29.0661, 31.0994], ["المنيا", 28.1099, 30.7503], ["أسيوط", 27.1809, 31.1837],
    ["سوهاج", 26.5569, 31.6948], ["قنا", 26.1551, 32.7160], ["الأقصر", 25.6872, 32.6396],
    ["أسوان", 24.0889, 32.8998], ["الغردقة", 27.2579, 33.8116], ["شرم الشيخ", 27.9158, 34.3300],
    ["مرسى مطروح", 31.3543, 27.2373], ["العريش", 31.1316, 33.7984], ["الخارجة", 25.4514, 30.5464],
    ["ميت غمر", 30.7167, 31.2500]
  ];
  var NAMES = ["الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"];
  var store = {
    get: function (k, d) { try { var v = localStorage.getItem("mawaqit." + k); return v === null ? d : v; } catch (e) { return d; } },
    set: function (k, v) { try { localStorage.setItem("mawaqit." + k, v); } catch (e) {} }
  };
  var place = { name: store.get("city", "القاهرة"), lat: 30.0444, lon: 31.2357 };
  (function initPlace() {
    var saved = store.get("lat", null), savedLon = store.get("lon", null);
    if (saved !== null && savedLon !== null) {
      place.lat = parseFloat(saved); place.lon = parseFloat(savedLon);
      place.name = store.get("city", place.name);
      return;
    }
    for (var i = 0; i < CITIES.length; i++) {
      if (CITIES[i][0] === place.name) { place.lat = CITIES[i][1]; place.lon = CITIES[i][2]; return; }
    }
  })();

  function $(id) { return document.getElementById(id); }
  /* الأرقام عربية هندية زي التطبيق في كل حاجة، ما عدا عدّاد الصلاة القادمة */
  function ar(s) {
    return String(s).replace(/[0-9]/g, function (d) { return "٠١٢٣٤٥٦٧٨٩"[+d]; });
  }
  function pad(n) { return n < 10 ? "0" + n : "" + n; }
  function clock(mins) {
    var m = Math.round(((mins % 1440) + 1440) % 1440);
    var h = Math.floor(m / 60), mm = m % 60;
    var h12 = h % 12; if (h12 === 0) h12 = 12;
    return ar(h12 + ":" + pad(mm) + (h < 12 ? " ص" : " م"));
  }
  function tzHours(d) { return -d.getTimezoneOffset() / 60; }

  /* ---------- المواقيت ---------- */
  function todayTimes(now) {
    var d = now || new Date();
    return PrayerCalc.times(d.getFullYear(), d.getMonth() + 1, d.getDate(),
      place.lat, place.lon, tzHours(d), 0);
  }

  function nextPrayer(now) {
    var d = now || new Date();
    var t = todayTimes(d);
    var midnight = new Date(d.getFullYear(), d.getMonth(), d.getDate(), 0, 0, 0, 0).getTime();
    var i;
    for (i = 0; i < 6; i++) {
      if (i === PrayerCalc.SUNRISE) continue;
      var at = midnight + Math.round(t[i] * 60000);
      if (at > d.getTime()) return { index: i, at: at };
    }
    var tomorrow = new Date(midnight + 86400000);
    var t2 = PrayerCalc.times(tomorrow.getFullYear(), tomorrow.getMonth() + 1, tomorrow.getDate(),
      place.lat, place.lon, tzHours(tomorrow), 0);
    return { index: PrayerCalc.FAJR, at: midnight + 86400000 + Math.round(t2[PrayerCalc.FAJR] * 60000) };
  }

  function leftText(ms) {
    var mins = Math.max(0, Math.floor(ms / 60000));
    var h = Math.floor(mins / 60), m = mins % 60;
    if (h <= 0) return "باقي " + ar(m) + " د";
    if (m === 0) return "باقي " + ar(h) + " س";
    return "باقي " + ar(h) + " س " + ar(m) + " د";
  }

  function renderTimes() {
    var now = new Date();
    var t = todayTimes(now);
    var np = nextPrayer(now);
    var box = $("times");
    box.innerHTML = "";
    /* بعد العشاء الصلاة الجاية هي فجر بكرة، ومفيش خلية في جدول النهاردة تخصها —
       فما بنعلّمش على أي خلية، والكارت بيقول «(غدًا)» زي التطبيق بالظبط. */
    var midnight = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
    var tomorrowNext = np.at >= midnight + 86400000;
    for (var i = 0; i < 6; i++) {
      var el = document.createElement("div");
      el.className = "t" + (i === np.index && !tomorrowNext ? " on" : "");
      el.innerHTML = '<div class="n">' + NAMES[i] + '</div><div class="c">' + clock(t[i]) + '</div>';
      box.appendChild(el);
    }
    $("next-name").textContent = NAMES[np.index] + (tomorrowNext ? " (غدًا)" : "");
    var nd = new Date(np.at);
    /* نفس تنسيق الجدول بالظبط: clock() بتقرّب الدقايق، فلازم نمرر الدقايق بالثواني
       كسر عشري — قبل كده كنا بنمرر دقايق صحيحة (بدون ثواني) فالكارت كان بيقص
       الدقيقة بينما الشبكة بتقرّب، فيختلفوا دقيقة على أي وقت ثوانيه ٣٠ أو أكتر. */
    $("next-time").textContent = clock(nd.getHours() * 60 + nd.getMinutes() + nd.getSeconds() / 60);
    $("next-left").textContent = leftText(np.at - now.getTime());
    var off = tzHours(now);
    $("tz-note").textContent = "الحساب: الهيئة المصرية العامة للمساحة (الفجر ١٩٫٥°، العشاء ١٧٫٥°) • "
      + place.name + " • توقيت جهازك " + ar((off >= 0 ? "+" : "") + off) + " س";
    renderDate(now);
  }

  /* التاريخ الهجري بتقويم أم القرى زي التطبيق (HijrahDate)، والميلادي جنبه */
  function renderDate(now) {
    var el = $("date-line");
    if (!el) return;
    var g, h;
    try {
      g = new Intl.DateTimeFormat("ar-EG", { weekday: "long", day: "numeric", month: "long", year: "numeric" }).format(now);
    } catch (e) {
      g = "";
    }
    try {
      h = new Intl.DateTimeFormat("ar-SA-u-ca-islamic-umalqura",
        { day: "numeric", month: "long", year: "numeric" }).format(now);
    } catch (e) {
      h = "";
    }
    el.textContent = h ? (g ? h + " — " + g : h) : g;
  }

  function fillCities() {
    var sel = $("city");
    sel.innerHTML = "";
    CITIES.forEach(function (c) {
      var o = document.createElement("option");
      o.value = c[0]; o.textContent = c[0];
      if (c[0] === place.name) o.selected = true;
      sel.appendChild(o);
    });
  }

  /* ---------- القبلة ---------- */
  var bearing = 0, heading = null, compassOn = false;

  function drawCompass() {
    var cv = $("compass"), ctx = cv.getContext("2d");
    var w = cv.width, h = cv.height, cx = w / 2, cy = h / 2, r = Math.min(w, h) / 2 - 8;
    var az = heading === null ? 0 : heading;
    ctx.clearRect(0, 0, w, h);
    ctx.fillStyle = "#FBF6E9"; ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.fill();
    ctx.strokeStyle = "#E6DCC6"; ctx.lineWidth = 2; ctx.stroke();
    /* التدرّج والجهات بيتلفّوا مع الهاتف: فوق = الناحية اللي الموبايل متّجه ناحيتها */
    for (var a = 0; a < 360; a += 15) {
      var rad = (a - az) * Math.PI / 180, len = (a % 90 === 0) ? 14 : 7;
      ctx.strokeStyle = a % 90 === 0 ? "#B8892B" : "#D9CFB6";
      ctx.lineWidth = a % 90 === 0 ? 2 : 1;
      ctx.beginPath();
      ctx.moveTo(cx + Math.sin(rad) * (r - 4), cy - Math.cos(rad) * (r - 4));
      ctx.lineTo(cx + Math.sin(rad) * (r - 4 - len), cy - Math.cos(rad) * (r - 4 - len));
      ctx.stroke();
    }
    /* الجهات الأربع بنفس ترتيب التطبيق: ٠ شمال (فوق) ١ شرق (يمين) ٢ جنوب (تحت) ٣ غرب (شمال) */
    var card = ["شمال", "شرق", "جنوب", "غرب"];
    ctx.textAlign = "center"; ctx.textBaseline = "middle";
    for (var i = 0; i < 4; i++) {
      var ca = (i * 90 - az) * Math.PI / 180;
      ctx.font = (i === 0 ? "bold 13px " : "13px ") + "Segoe UI, Tahoma, sans-serif";
      ctx.fillStyle = i === 0 ? "#B8892B" : "#6B6B6B";
      ctx.fillText(card[i], cx + Math.sin(ca) * (r - 24), cy - Math.cos(ca) * (r - 24));
    }
    var qa = (bearing - az) * Math.PI / 180;
    ctx.strokeStyle = "#2E7D4F"; ctx.lineWidth = 5; ctx.lineCap = "round";
    ctx.beginPath(); ctx.moveTo(cx, cy);
    ctx.lineTo(cx + Math.sin(qa) * (r - 30), cy - Math.cos(qa) * (r - 30));
    ctx.stroke();
    ctx.fillStyle = "#B8892B";
    ctx.beginPath(); ctx.arc(cx + Math.sin(qa) * (r - 22), cy - Math.cos(qa) * (r - 22), 7, 0, Math.PI * 2); ctx.fill();
    ctx.fillStyle = "#1A1A1A"; ctx.font = "bold 15px Segoe UI, Tahoma, sans-serif";
    ctx.textAlign = "center"; ctx.textBaseline = "middle";
    /* الاسم جنب رأس السهم مش فوقه: إزاحة عمودية على اتجاه القبلة */
    ctx.fillText("الكعبة",
      cx + Math.sin(qa) * (r - 52) + Math.cos(qa) * 26,
      cy - Math.cos(qa) * (r - 52) + Math.sin(qa) * 26);
  }

  function renderQibla() {
    bearing = PrayerCalc.qibla(place.lat, place.lon);
    var km = PrayerCalc.distanceKm(place.lat, place.lon, 21.4225, 39.8262);
    var txt = "اتجاه القبلة من " + place.name + ": "
      + ar(bearing.toFixed(1)).replace(".", "٫") + "° من الشمال الحقيقي";
    if (heading !== null) {
      var diff = ((bearing - heading) % 360 + 360) % 360;
      txt += " • بوصلة الجهاز: " + ar(Math.round(heading)) + "° • لف الموبايل " +
        ar((diff > 180 ? "-" : "+") + Math.round(diff > 180 ? 360 - diff : diff)) + "°";
    }
    $("qmeta").textContent = txt;
    $("qmeta").textContent += " • المسافة إلى مكة " + ar(Math.round(km)) + " كم";
    drawCompass();
  }

  function enableCompass() {
    if (typeof DeviceOrientationEvent === "undefined") {
      $("qnote").textContent = "المتصفح ده مابيدعمش حسّاس الاتجاه — الزاوية فوق كافية.";
      return;
    }
    var start = function () {
      window.addEventListener("deviceorientationabsolute", onOrient, true);
      window.addEventListener("deviceorientation", onOrient, true);
      compassOn = true;
      $("compass-on").classList.add("hidden");
      $("qnote").textContent = "لو البوصلة بتلف غلط، قرّب الموبايل من حاجة معدنية مرة واحدة أو حرّكه على شكل ٨.";
    };
    if (typeof DeviceOrientationEvent.requestPermission === "function") {
      DeviceOrientationEvent.requestPermission().then(function (state) {
        if (state === "granted") start();
        else $("qnote").textContent = "المتصفح رفض إذن البوصلة — الزاوية الرقمية فوق هي المرجع.";
      }).catch(function () {
        $("qnote").textContent = "مفيش إذن بوصلة — الزاوية الرقمية فوق هي المرجع.";
      });
    } else {
      start();
    }
  }

  function onOrient(e) {
    var h = null;
    if (typeof e.webkitCompassHeading === "number") h = e.webkitCompassHeading;
    else if (typeof e.alpha === "number") h = 360 - e.alpha;
    if (h === null) return;
    heading = h;
    renderQibla();
  }

  /* ---------- الأذكار ---------- */
  var adhkar = null;

  function loadAdhkar() {
    if (adhkar) { renderAdhkar(); return; }
    fetch("data/adhkar.json").then(function (r) { return r.json(); }).then(function (d) {
      adhkar = d;
      var sel = $("adhkar-cat");
      sel.innerHTML = "";
      (d.sections || []).forEach(function (s, i) {
        var o = document.createElement("option");
        o.value = String(i); o.textContent = s.title || s.id;
        sel.appendChild(o);
      });
      renderAdhkar();
    }).catch(function () {
      $("adhkar").innerHTML = '<div class="card">تعذّر تحميل الأذكار — جرّب تفتح الصفحة مرة تانية وأنت متصل.</div>';
    });
  }

  function renderAdhkar() {
    if (!adhkar) return;
    var idx = parseInt($("adhkar-cat").value || "0", 10) || 0;
    var sec = (adhkar.sections || [])[idx];
    var box = $("adhkar");
    box.innerHTML = "";
    if (!sec) return;
    (sec.items || []).forEach(function (it) {
      var card = document.createElement("div");
      card.className = "card dhikr";
      var txt = document.createElement("div");
      txt.className = "txt"; txt.textContent = it.text || "";
      card.appendChild(txt);
      if (it.reference) {
        var ref = document.createElement("div");
        ref.className = "ref"; ref.textContent = it.reference;
        card.appendChild(ref);
      }
      if (it.count && it.count > 1) {
        var c = document.createElement("div");
        c.className = "cnt"; c.textContent = "التكرار: " + ar(it.count);
        card.appendChild(c);
      }
      box.appendChild(card);
    });
  }

  /* ---------- التنقل ---------- */
  function showTab(name) {
    ["times", "qibla", "mushaf", "adhkar"].forEach(function (t) {
      $("s-" + t).classList.toggle("on", t === name);
    });
    Array.prototype.forEach.call(document.querySelectorAll("nav button"), function (b) {
      b.classList.toggle("on", b.getAttribute("data-tab") === name);
    });
    if (name === "qibla") renderQibla();
    if (name === "adhkar") loadAdhkar();
    if (name === "mushaf") Mushaf.open(store.get("page", "1"));
    store.set("tab", name);
  }

  /* ---------- التشغيل ---------- */
  function init() {
    fillCities();
    $("city").addEventListener("change", function (e) {
      var n = e.target.value;
      for (var i = 0; i < CITIES.length; i++) {
        if (CITIES[i][0] === n) {
          place = { name: n, lat: CITIES[i][1], lon: CITIES[i][2] };
          store.set("city", n); store.set("lat", String(place.lat)); store.set("lon", String(place.lon));
        }
      }
      renderTimes(); renderQibla();
    });
    $("locate").addEventListener("click", function () {
      if (!navigator.geolocation) { $("tz-note").textContent = "المتصفح مابيدعمش تحديد الموقع."; return; }
      navigator.geolocation.getCurrentPosition(function (p) {
        place = { name: "موقعي", lat: p.coords.latitude, lon: p.coords.longitude };
        store.set("city", "موقعي");
        store.set("lat", String(place.lat)); store.set("lon", String(place.lon));
        renderTimes(); renderQibla();
      }, function () {
        $("tz-note").textContent = "تعذّر تحديد الموقع — بنستخدم المدينة المختارة.";
      }, { timeout: 8000 });
    });
    $("compass-on").addEventListener("click", enableCompass);
    $("adhkar-cat").addEventListener("change", renderAdhkar);
    Array.prototype.forEach.call(document.querySelectorAll("nav button"), function (b) {
      b.addEventListener("click", function () { showTab(b.getAttribute("data-tab")); });
    });

    renderTimes();
    setInterval(renderTimes, 1000);
    showTab(store.get("tab", "times"));

    if ("serviceWorker" in navigator) {
      /* الـservice worker بيحدّث نفسه: نسأل عن نسخة جديدة كل فتح، ولو النسخة الجديدة مسكت
         الصفحة بنعمل reload مرة واحدة — عشان محدش يفضل شغال على كود قديم من الكاش. */
      var hadController = !!navigator.serviceWorker.controller;
      var reloaded = false;
      navigator.serviceWorker.addEventListener("controllerchange", function () {
        if (!hadController || reloaded) return;
        reloaded = true;
        location.reload();
      });
      var nudge = function (w) { try { w.postMessage({ type: "skip" }); } catch (e) {} };
      navigator.serviceWorker.register("sw.js").then(function (reg) {
        if (!reg) return;
        if (reg.waiting) nudge(reg.waiting);
        reg.addEventListener("updatefound", function () {
          var w = reg.installing;
          if (!w) return;
          w.addEventListener("statechange", function () {
            if (w.state === "installed" && navigator.serviceWorker.controller) nudge(w);
          });
        });
        if (reg.update) reg.update();
      }).catch(function () {});
    }
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", init);
  else init();
})();
