/* service worker: القشرة والبيانات بتتخزّن، فالمصحف والمواقيت بيشتغلوا أوفلاين
   بعد أول فتح. أي طلب تاني بيتمشي على الشبكة عادي. */
var CACHE = "mawaqit-v12";
var SHELL = [
  "./", "index.html", "app.js", "prayer.js", "mushaf.js", "stats.js",
  "manifest.webmanifest", "fonts/AmiriQuran.ttf", "fonts/amiri_bold.ttf",
  "icons/icon-192.png", "icons/icon-512.png", "icons/icon-180.png",
  "data/adhkar.json", "data/quran-pages.txt"
];

self.addEventListener("install", function (e) {
  e.waitUntil(caches.open(CACHE).then(function (c) {
    return c.addAll(SHELL).catch(function () {});
  }).then(function () { return self.skipWaiting(); }));
});

self.addEventListener("activate", function (e) {
  e.waitUntil(caches.keys().then(function (keys) {
    return Promise.all(keys.filter(function (k) { return k !== CACHE; })
      .map(function (k) { return caches.delete(k); }));
  }).then(function () { return self.clients.claim(); }));
});

/* لو نسخة جديدة استنت في الدور، الصفحة بتقولها تاخد الدور فورًا (بدل ما تفضل مستنية
   لحد ما كل التابات تتقفل، وده اللي كان بيخلّي حد يفضل على كود قديم). */
self.addEventListener("message", function (e) {
  if (e.data && e.data.type === "skip") self.skipWaiting();
});

self.addEventListener("fetch", function (e) {
  var req = e.request;
  if (req.method !== "GET") return;
  var url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  var isPage = req.mode === "navigate" || /\.html$/.test(url.pathname) || url.pathname.slice(-1) === "/";
  if (isPage) {
    // الصفحة: الشبكة الأول (عشان التحديثات توصل)، والكاش لو مفيش نت
    e.respondWith(fetch(req).then(function (res) {
      var copy = res.clone();
      caches.open(CACHE).then(function (c) { c.put(req, copy); });
      return res;
    }).catch(function () {
      return caches.match(req).then(function (hit) { return hit || caches.match("index.html"); });
    }));
    return;
  }
  // الكود (js) والمانيفست: الشبكة الأول، والكاش لو مفيش نت — عشان محدش يعلق على نسخة قديمة
  if (/\.(?:js|webmanifest)$/i.test(url.pathname)) {
    e.respondWith(fetch(req).then(function (res) {
      if (res && res.status === 200) {
        var copy = res.clone();
        caches.open(CACHE).then(function (c) { c.put(req, copy); });
      }
      return res;
    }).catch(function () { return caches.match(req); }));
    return;
  }
  // البيانات والخطوط والأيقونات: الكاش الأول (كبيرة ومابتتغيرش)
  e.respondWith(caches.match(req).then(function (hit) {
    if (hit) return hit;
    return fetch(req).then(function (res) {
      if (res && res.status === 200) {
        var copy = res.clone();
        caches.open(CACHE).then(function (c) { c.put(req, copy); });
      }
      return res;
    });
  }));
});
