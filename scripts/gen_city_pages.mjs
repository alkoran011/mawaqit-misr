#!/usr/bin/env node
/**
 * يولّد صفحة HTML ثابتة لكل مدينة في قائمة التطبيق + sitemap.xml + robots.txt.
 * الهدف: جوجل يقدر يفهرس مواقيت الصلاة لكل مدينة كنص HTML، بدل صفحة واحدة
 * كل حاجة فيها بتحسب بالجافاسكريبت.
 *
 * المصدر الوحيد للأرقام: docs/prayer.js — نفس الدالة اللي التطبيق بيستخدمها.
 * المصدر الوحيد لإحداثيات المدن: قائمة CITIES في docs/app.js.
 *
 * الاستخدام:  node scripts/gen_city_pages.mjs
 * بيكتب:      docs/c/<slug>/index.html  ·  docs/sitemap.xml  ·  docs/robots.txt
 * ملاحظة:     مابيلمسش docs/index.html ولا أي ملف موجود.
 */
import { createRequire } from 'node:module';
import { readFileSync, writeFileSync, mkdirSync, existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = join(dirname(fileURLToPath(import.meta.url)), '..');
const DOCS = join(ROOT, 'docs');
const SITE = 'https://alkoran011.github.io/mawaqit-misr';
const TZ = 2; // القاهرة UTC+2

const require = createRequire(import.meta.url);
const P = require(join(DOCS, 'prayer.js'));

// الإحداثيات من CITIES في docs/app.js — مش من تقديري.
const APP = readFileSync(join(DOCS, 'app.js'), 'utf8');
const block = APP.slice(APP.indexOf('var CITIES = ['), APP.indexOf('var NAMES ='));
const CITIES = [...block.matchAll(/\["([^"]+)",\s*([\d.]+),\s*([\d.]+)\]/g)]
  .map(([, name, lat, lon]) => ({ name, lat: +lat, lon: +lon }));

if (CITIES.length < 20) {
  console.error('FAIL: لقيت ' + CITIES.length + ' مدينة بس في app.js — متوقع ٢٨. وقفت.');
  process.exit(1);
}

const SLUG = {
  'القاهرة': 'cairo', 'الجيزة': 'giza', 'الإسكندرية': 'alexandria', 'المنصورة': 'mansoura',
  'طنطا': 'tanta', 'الزقازيق': 'zagazig', 'بنها': 'banha', 'شبين الكوم': 'shebin-el-kom',
  'دمنهور': 'damanhour', 'كفر الشيخ': 'kafr-el-sheikh', 'دمياط': 'damietta', 'بورسعيد': 'port-said',
  'الإسماعيلية': 'ismailia', 'السويس': 'suez', 'الفيوم': 'fayoum', 'بني سويف': 'beni-suef',
  'المنيا': 'minya', 'أسيوط': 'assiut', 'سوهاج': 'sohag', 'قنا': 'qena', 'الأقصر': 'luxor',
  'أسوان': 'aswan', 'الغردقة': 'hurghada', 'شرم الشيخ': 'sharm-el-sheikh',
  'مرسى مطروح': 'marsa-matrouh', 'العريش': 'arish', 'الخارجة': 'kharga', 'ميت غمر': 'mit-ghamr'
};

const LABELS = ['الفجر', 'الشروق', 'الظهر', 'العصر', 'المغرب', 'العشاء'];
const AR_MONTH = ['يناير', 'فبراير', 'مارس', 'أبريل', 'مايو', 'يونيو', 'يوليو', 'أغسطس', 'سبتمبر', 'أكتوبر', 'نوفمبر', 'ديسمبر'];
const AR_DAY = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت'];

const now = new Date(Date.now() + TZ * 3600 * 1000);
const y = now.getUTCFullYear(), m = now.getUTCMonth() + 1, d = now.getUTCDate();
const dateAr = `${AR_DAY[now.getUTCDay()]} ${d} ${AR_MONTH[m - 1]} ${y}`;

function timesFor(c) {
  const t = P.times(y, m, d, c.lat, c.lon, TZ);
  return [0, 1, 2, 3, 4, 5].map(i => P.hhmm(t[i]));
}
const toMin = s => { const [h, mi] = s.split(':').map(Number); return h * 60 + mi; };
const fastLen = t => { const v = toMin(t[4]) - toMin(t[0]); return `${Math.floor(v / 60)}:${String(v % 60).padStart(2, '0')}`; };

function page(c) {
  const t = timesFor(c);
  const slug = SLUG[c.name];
  if (!slug) { console.error('FAIL: مفيش slug لـ' + c.name); process.exit(1); }
  const rows = LABELS.map((l, i) => `<tr><th>${l}</th><td>${t[i]}</td></tr>`).join('');
  return `<!doctype html>
<html dir="rtl" lang="ar">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>مواقيت الصلاة في ${c.name} اليوم ${dateAr} — مواقيتي</title>
<meta name="description" content="مواقيت الصلاة اليوم في ${c.name}: الفجر ${t[0]} · الشروق ${t[1]} · الظهر ${t[2]} · العصر ${t[3]} · المغرب ${t[4]} · العشاء ${t[5]}. مدة الصيام ${fastLen(t)}، بحساب الهيئة المصرية العامة للمساحة.">
<link rel="canonical" href="${SITE}/c/${slug}/">
<meta property="og:title" content="مواقيت الصلاة في ${c.name} اليوم">
<meta property="og:type" content="website">
<style>
body{margin:0;padding:24px 16px 64px;background:#F6F1E4;color:#1A1A1A;font-family:"Segoe UI","Noto Naskh Arabic",Tahoma,Arial,sans-serif;line-height:1.7}
main{max-width:560px;margin:0 auto}
h1{font-size:24px;color:#B8892B;margin:0 0 4px}
.date{color:#6B6B6B;font-size:14px;margin-bottom:20px}
table{width:100%;border-collapse:collapse;background:#fff;border:1px solid #E6DCC6;border-radius:14px;overflow:hidden}
th,td{padding:12px 16px;border-bottom:1px solid #F0E8D6;text-align:right;font-size:18px}
th{color:#B8892B;font-weight:600;width:45%}
tr:last-child th,tr:last-child td{border-bottom:0}
td{font-variant-numeric:tabular-nums;direction:ltr;text-align:left;font-weight:700}
.fast{margin:16px 0;padding:12px 16px;background:#fff;border:1px solid #E6DCC6;border-radius:14px;font-size:16px}
a.btn{display:block;text-align:center;margin-top:24px;padding:14px;background:#B8892B;color:#fff;text-decoration:none;border-radius:14px;font-weight:700}
p.note{font-size:14px;color:#6B6B6B;margin-top:20px}
nav{margin-top:24px;font-size:14px}
nav a{color:#B8892B;text-decoration:none;margin-inline-end:10px;display:inline-block}
</style>
</head>
<body>
<main>
<h1>مواقيت الصلاة في ${c.name}</h1>
<div class="date">${dateAr}</div>
<table>
<tr><th>الصلاة</th><td>الوقت</td></tr>
${rows}
</table>
<div class="fast">مدة الصيام من الفجر للمغرب: <b>${fastLen(t)}</b></div>
<a class="btn" href="${SITE}/">افتح التطبيق — مواقيت الصلاة والقبلة والمصحف</a>
<p class="note">المواقيت محسوبة بزوايا الهيئة المصرية العامة للمساحة: الفجر 19.5 درجة والعشاء 17.5 درجة، ومذهب الشافعي في العصر.</p>
<nav>مدن تانية: ${CITIES.filter(x => x.name !== c.name).slice(0, 12).map(x => `<a href="${SITE}/c/${SLUG[x.name]}/">${x.name}</a>`).join('')}</nav>
</main>
</body>
</html>
`;
}

let written = 0;
for (const c of CITIES) {
  const dir = join(DOCS, 'c', SLUG[c.name]);
  mkdirSync(dir, { recursive: true });
  writeFileSync(join(dir, 'index.html'), page(c), 'utf8');
  written++;
}

// صفحة فهرس المدن — نقطة دخول للزائر وللزحف
writeFileSync(join(DOCS, 'c', 'index.html'), `<!doctype html>
<html dir="rtl" lang="ar">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>مواقيت الصلاة في مدن مصر — مواقيتي</title>
<meta name="description" content="مواقيت الصلاة اليوم في ${CITIES.length} مدينة مصرية: القاهرة والإسكندرية والجيزة والمنصورة وأسيوط وأسوان وغيرها، بحساب الهيئة المصرية العامة للمساحة.">
<link rel="canonical" href="${SITE}/c/">
<style>
body{margin:0;padding:24px 16px 64px;background:#F6F1E4;color:#1A1A1A;font-family:"Segoe UI","Noto Naskh Arabic",Tahoma,Arial,sans-serif;line-height:1.8}
main{max-width:560px;margin:0 auto}
h1{font-size:24px;color:#B8892B;margin:0 0 4px}
.date{color:#6B6B6B;font-size:14px;margin-bottom:20px}
ul{list-style:none;padding:0;margin:0;display:grid;grid-template-columns:1fr 1fr;gap:10px}
li a{display:block;padding:12px;background:#fff;border:1px solid #E6DCC6;border-radius:12px;color:#1A1A1A;text-decoration:none;font-weight:600;text-align:center}
a.btn{display:block;text-align:center;margin-top:24px;padding:14px;background:#B8892B;color:#fff;text-decoration:none;border-radius:14px;font-weight:700}
</style>
</head>
<body><main>
<h1>مواقيت الصلاة في مدن مصر</h1>
<div class="date">${dateAr}</div>
<ul>${CITIES.map(c => `<li><a href="${SITE}/c/${SLUG[c.name]}/">${c.name}</a></li>`).join('')}</ul>
<a class="btn" href="${SITE}/">افتح التطبيق — مواقيت الصلاة والقبلة والمصحف</a>
</main></body></html>
`, 'utf8');

const urls = [`${SITE}/`, ...CITIES.map(c => `${SITE}/c/${SLUG[c.name]}/`)];
writeFileSync(join(DOCS, 'sitemap.xml'),
  `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n` +
  urls.map(u => `  <url><loc>${u}</loc><lastmod>${y}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')}</lastmod><changefreq>daily</changefreq></url>`).join('\n') +
  `\n</urlset>\n`, 'utf8');

// robots.txt مش بيتولّد: بيترجع بس من جذر الدومين، والموقع ده على /mawaqit-misr/.
// الـsitemap لازم يتسجل يدوي في Search Console.

console.log(`OK: ${written} صفحة مدينة + sitemap (${urls.length} لينك) — ${dateAr}`);
