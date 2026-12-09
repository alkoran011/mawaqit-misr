package com.alkoran.mawaqit;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * نص التفسير: بيتجيب من المصدر نفسه مرة واحدة، بيتحفظ على جهاز المستخدم، وبعد كده
 * بيتقرأ من الحفظ حتى لو النت قطع.
 */
public final class TafsirText {

    /** للاختبارات: بديل عن الشبكة، عشان الاختبار ما يعتمدش على النت. */
    interface Loader {
        String load(TafsirSources.Source source, int surah, int ayah) throws Exception;
    }

    private static Loader testLoader;

    private TafsirText() {}

    static void setLoaderForTests(Loader l) {
        testLoader = l;
    }

    static void clearLoaderForTests() {
        testLoader = null;
    }

    static File cacheFile(Context c, TafsirSources.Source s, int surah, int ayah) {
        File dir = new File(c.getFilesDir(), "tafsir-cache");
        return new File(dir, s.key + "-" + surah + "-" + ayah + ".txt");
    }

    /** النص المحفوظ على الجهاز، أو "" لو مش محفوظ. */
    static String cached(Context c, TafsirSources.Source s, int surah, int ayah) {
        try {
            File f = cacheFile(c, s, surah, ayah);
            if (!f.isFile() || f.length() == 0) return "";
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            try {
                int off = 0;
                while (off < buf.length) {
                    int n = in.read(buf, off, buf.length - off);
                    if (n < 0) break;
                    off += n;
                }
            } finally {
                in.close();
            }
            return new String(buf, StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            return "";
        }
    }

    /** بيجرّب المحفوظ الأول، ولو مفيش بيجيب من المصدر ويحفظه. بيرمي استثناء لو النت قطع. */
    static String load(Context c, TafsirSources.Source s, int surah, int ayah) throws Exception {
        String have = cached(c, s, surah, ayah);
        if (!have.isEmpty()) return have;
        if (testLoader != null) {
            return keep(c, s, surah, ayah, strip(testLoader.load(s, surah, ayah)));
        }
        // الاختبارات ما بتنزلش من الشبكة: النص المحفوظ بس، ولو مفيش بيظهر للمستخدم
        // إن التفسير مش متاح دلوقتي بدل ما الاختبار يعتمد على النت.
        if (MainActivity.TESTING) throw new IllegalStateException("no network in tests");
        String text = fetch(s, surah, ayah);
        return keep(c, s, surah, ayah, strip(text));
    }

    private static String keep(Context c, TafsirSources.Source s, int surah, int ayah, String text) {
        if (text == null || text.trim().isEmpty()) throw new IllegalStateException("empty tafsir");
        save(c, s, surah, ayah, text);
        return text;
    }

    static void save(Context c, TafsirSources.Source s, int surah, int ayah, String text) {
        try {
            File f = cacheFile(c, s, surah, ayah);
            File dir = f.getParentFile();
            if (dir != null && !dir.isDirectory() && !dir.mkdirs()) return;
            FileOutputStream out = new FileOutputStream(f);
            try {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            } finally {
                out.close();
            }
        } catch (Exception ignored) {
            // الحفظ مش شرط: النص بيتعرض حتى لو الحفظ فشل
        }
    }

    static String fetch(TafsirSources.Source s, int surah, int ayah) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(s.apiUrl(surah, ayah)).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("Accept", "application/json");
        try {
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code);
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            try {
                byte[] chunk = new byte[8192];
                int n;
                while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
            } finally {
                in.close();
            }
            String body = new String(buf.toByteArray(), StandardCharsets.UTF_8);
            JSONObject root = new JSONObject(body);
            if (s.quranComId > 0) {
                return root.getJSONObject("tafsir").optString("text", "");
            }
            return root.getJSONObject("data").optString("text", "");
        } finally {
            conn.disconnect();
        }
    }

    /** تنظيف نص الويب: الفقرات بتفضل فقرات، والوسوم والكود بيتشالوا. */
    static String strip(String raw) {
        if (raw == null) return "";
        String s = raw;
        s = s.replaceAll("(?i)<\\s*br\\s*/?>", "\n");
        s = s.replaceAll("(?i)</\\s*p\\s*>", "\n\n");
        s = s.replaceAll("<[^>]*>", "");
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&rsquo;", "’").replace("&ldquo;", "«").replace("&rdquo;", "»");
        s = s.replace("\r", "");
        s = s.replaceAll("[ \\t]+", " ");
        s = s.replaceAll("\\n[ \\t]+", "\n");
        s = s.replaceAll("\\n{3,}", "\n\n");
        return s.trim();
    }
}
