/* Prayer times, Egyptian General Authority of Survey (Fajr 19.5, Isha 17.5).
   Everything runs in the browser; no network calls. */
var PrayerCalc = (function () {
  var FAJR = 0, SUNRISE = 1, DHUHR = 2, ASR = 3, MAGHRIB = 4, ISHA = 5;
  var FAJR_ANGLE = 19.5, ISHA_ANGLE = 17.5;

  function rad(d) { return d * Math.PI / 180; }
  function deg(r) { return r * 180 / Math.PI; }
  function mod(a, b) { return a - b * Math.floor(a / b); }

  function julianDay(y, m, d) {
    if (m <= 2) { y -= 1; m += 12; }
    var A = Math.floor(y / 100), B = 2 - A + Math.floor(A / 4);
    return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
  }

  function hourAngle(altitude, lat, decl) {
    var c = (Math.sin(rad(altitude)) - Math.sin(rad(lat)) * Math.sin(rad(decl))) /
            (Math.cos(rad(lat)) * Math.cos(rad(decl)));
    c = Math.max(-1, Math.min(1, c));
    return deg(Math.acos(c));
  }

  /* returns times in minutes after local midnight */
  function times(year, month, day, lat, lon, tzHours) {
    var jd = julianDay(year, month, day) - lon / 360.0;
    var t = (jd - 2451545.0) / 36525.0;

    var L0 = mod(280.46646 + t * (36000.76983 + t * 0.0003032), 360);
    var M = 357.52911 + t * (35999.05029 - 0.0001537 * t);
    var e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t);
    var C = Math.sin(rad(M)) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            Math.sin(rad(2 * M)) * (0.019993 - 0.000101 * t) +
            Math.sin(rad(3 * M)) * 0.000289;
    var trueLong = L0 + C;
    var omega = 125.04 - 1934.136 * t;
    var lambda = trueLong - 0.00569 - 0.00478 * Math.sin(rad(omega));
    var eps0 = 23 + (26 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60) / 60;
    var eps = eps0 + 0.00256 * Math.cos(rad(omega));
    var decl = deg(Math.asin(Math.sin(rad(eps)) * Math.sin(rad(lambda))));

    var y = Math.tan(rad(eps / 2));
    y = y * y;
    var eqTime = 4 * deg(y * Math.sin(2 * rad(L0)) -
                  2 * e * Math.sin(rad(M)) +
                  4 * e * y * Math.sin(rad(M)) * Math.cos(2 * rad(L0)) -
                  0.5 * y * y * Math.sin(4 * rad(L0)) -
                  1.25 * e * e * Math.sin(2 * rad(M)));

    var noonUT = 720 - 4 * lon - eqTime;
    var noonLocal = noonUT + tzHours * 60;
    var hAsr = deg(Math.atan(1 / (1 + Math.tan(rad(Math.abs(lat - decl))))));

    var out = [];
    out[FAJR]    = noonLocal - 4 * hourAngle(-FAJR_ANGLE, lat, decl);
    out[SUNRISE] = noonLocal - 4 * hourAngle(-0.833, lat, decl);
    out[DHUHR]   = noonLocal;
    out[ASR]     = noonLocal + 4 * hourAngle(hAsr, lat, decl);
    out[MAGHRIB] = noonLocal + 4 * hourAngle(-0.833, lat, decl);
    out[ISHA]    = noonLocal + 4 * hourAngle(-ISHA_ANGLE, lat, decl);
    return out;
  }

  function hhmm(minutes) {
    var total = Math.round(mod(minutes, 1440));
    if (total >= 1440) total -= 1440;
    var h = Math.floor(total / 60), m = total % 60;
    return (h < 10 ? '0' : '') + h + ':' + (m < 10 ? '0' : '') + m;
  }

  function qibla(lat, lon) {
    var kaabaLat = 21.4225, kaabaLon = 39.8262;
    var phi1 = rad(lat), phi2 = rad(kaabaLat), dLon = rad(kaabaLon - lon);
    var y = Math.sin(dLon) * Math.cos(phi2);
    var x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLon);
    return (deg(Math.atan2(y, x)) + 360) % 360;
  }

  function distanceKm(lat1, lon1, lat2, lon2) {
    var R = 6371;
    var dLat = rad(lat2 - lat1), dLon = rad(lon2 - lon1);
    var a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
    return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }

  return {
    times: times, hhmm: hhmm, qibla: qibla, distanceKm: distanceKm,
    FAJR: FAJR, SUNRISE: SUNRISE, DHUHR: DHUHR, ASR: ASR, MAGHRIB: MAGHRIB, ISHA: ISHA
  };
})();

if (typeof module !== 'undefined') module.exports = PrayerCalc;
