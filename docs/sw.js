/* service worker: القشرة والبيانات بتتخزّن، فالمصحف والمواقيت بيشتغلوا أوفلاين
   بعد أول فتح. أي طلب تاني بيتمشي على الشبكة عادي. */
var CACHE = "mawaqit-v1";
var SHELL = [
  "./", "index.html", "app.js", "prayer.js", "mushaf.js",
  "manifest.webmanifest", "fonts/AmiriQuran.ttf", "fonts/amiri_bold.ttf",
  "icons/icon-192.png", "icons/icon-512.png", "icons/icon-180.png",
  "data/adhkar.json"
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

self.addEventListener("fetch", function (e) {
  var req = e.request;
  if (req.method !== "GET") return;
  e.respondWith(
    caches.match(req).then(function (hit) {
      if (hit) return hit;
      return fetch(req).then(function (res) {
        if (res && res.status === 200 && res.type !== "opaque") {
          var copy = res.clone();
          caches.open(CACHE).then(function (c) { c.put(req, copy); });
        }
        return res;
      }).catch(function () {
        return caches.match("index.html");
      });
    })
  );
});
