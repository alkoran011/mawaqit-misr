package com.alkoran.mawaqit;

import android.content.Context;
import android.media.MediaPlayer;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * تشغيل الصوت: آية واحدة أو سورة كاملة، من سيرفر quran.com المعروف.
 * أول تشغيل للآية بينزّلها ويحفظها، وبعد كده بتشتغل من غير إنترنت.
 */
public final class Player {

    public interface Status {
        void onStatus(String text);
    }

    private static MediaPlayer player;
    private static String currentLabel;

    /** رسايل الصوت: «مفيش نت» غير «السيرفر مش راد» غير «الصوت مشتغلش». */
    static final String NO_NET = "مفيش نت دلوقتي — التلاوة بتحتاج اتصال أول مرة";
    static final String SERVER_DOWN = "السيرفر مش راد دلوقتي — جرّب تاني";
    static final String NO_PLAY = "الصوت مشتغلش على الجهاز — جرّب تاني";

    /**
     * فيه نت فعلي؟ شبكة مفعّلة ومعاها INTERNET + VALIDATED.
     * من غير VALIDATED تبقى شبكة مفتوحة من غير إنترنت حقيقي (واي فاي فندق مثلًا).
     */
    static boolean online(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null
                    && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        } catch (Exception e) {
            return true; // من غير دليل ما نمنعش التشغيل
        }
    }

    private Player() {}

    public static synchronized void stop() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
        currentLabel = null;
    }

    public static synchronized boolean isPlaying() {
        try {
            return player != null && player.isPlaying();
        } catch (Exception e) {
            return false;
        }
    }

    public static String currentLabel() {
        return currentLabel;
    }

    /** يشغّل آية واحدة: بيجيب رابطها من الواجهة، بينزّلها مرة واحدة، وبيشغّلها من الملف. */
    public static void playAyah(final Context c, final int surah, final int ayah, final Status status) {
        final String reciter = Reciters.id(c);
        final String label = "آية " + surah + ":" + ayah;
        new Thread(() -> {
            File cached = cacheFile(c, reciter, surah, ayah);
            if (cached.exists() && cached.length() > 1024) {
                playFile(c, cached, label, status);
                return;
            }
            if (!online(c)) {
                post(status, NO_NET);
                return;
            }
            post(status, "بينزّل الآية…");
            String relative = lookup(c, Reciters.ayahLookupUrl(reciter, surah, ayah), "url");
            String url = Reciters.absolute(relative);
            if (url == null) {
                post(status, SERVER_DOWN);
                return;
            }
            File saved = download(url, cached);
            if (saved != null) {
                playFile(c, saved, label, status);
            } else {
                playUrl(c, url, label, status);
            }
        }, "ayah-audio").start();
    }

    /** يشغّل السورة كاملة من أولها. */
    public static void playSurah(final Context c, final int surah, final Status status) {
        final String reciter = Reciters.id(c);
        final String label = "سورة " + QuranReader.surahName(c, surah);
        new Thread(() -> {
            if (!online(c)) {
                post(status, NO_NET);
                return;
            }
            post(status, "بيفتح السورة…");
            post(status, "بينزّل السورة…");
            String url = lookup(c, Reciters.surahLookupUrl(reciter, surah), "audio_url");
            if (url == null) {
                post(status, SERVER_DOWN);
                return;
            }
            playUrl(c, url, label, status);
        }, "surah-audio").start();
    }

    // ------------------------------------------------------------------ داخلي

    private static void post(final Status s, final String text) {
        if (s != null) s.onStatus(text);
    }

    private static File cacheFile(Context c, String reciter, int surah, int ayah) {
        File dir = new File(c.getFilesDir(), "audio");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, reciter + "-" + surah + "-" + ayah + ".mp3");
    }

    /** بيقرا حقل واحد من رد الواجهة، بيرجع أول قيمة موجودة. */
    static String lookup(Context c, String url, String field) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("Accept", "application/json");
            if (conn.getResponseCode() != 200) return null;
            String body = read(conn.getInputStream());
            JSONObject o = new JSONObject(body);
            if (o.has(field)) return o.optString(field);
            JSONArray files = o.optJSONArray("audio_files");
            if (files != null && files.length() > 0) return files.optJSONObject(0).optString(field);
            JSONObject file = o.optJSONObject("audio_file");
            if (file != null) return file.optString(field);
            return null;
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String read(InputStream in) throws Exception {
        StringBuilder b = new StringBuilder();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.append(new String(buf, 0, n, "UTF-8"));
        return b.toString();
    }

    static File download(String url, File target) {
        HttpURLConnection conn = null;
        File tmp = new File(target.getAbsolutePath() + ".part");
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(30000);
            if (conn.getResponseCode() != 200) return null;
            FileOutputStream out = new FileOutputStream(tmp);
            InputStream in = conn.getInputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
            if (tmp.length() < 1024) { tmp.delete(); return null; }
            if (target.exists()) target.delete();
            return tmp.renameTo(target) ? target : tmp;
        } catch (Exception e) {
            tmp.delete();
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void playFile(final Context c, final File file, final String label, final Status status) {
        try {
            synchronized (Player.class) {
                stop();
                player = new MediaPlayer();
                player.setDataSource(file.getAbsolutePath());
                player.prepare();
                player.start();
                currentLabel = label;
            }
            post(status, "بيشتغل: " + label + " — أوفلاين");
        } catch (Exception e) {
            post(status, NO_PLAY);
        }
    }

    private static void playUrl(final Context c, final String url, final String label, final Status status) {
        try {
            synchronized (Player.class) {
                stop();
                player = new MediaPlayer();
                player.setDataSource(url);
                player.prepareAsync();
                player.setOnPreparedListener(mp -> {
                    mp.start();
                    post(status, "بيشتغل: " + label);
                });
                player.setOnErrorListener((mp, what, extra) -> {
                    post(status, NO_PLAY);
                    return true;
                });
                currentLabel = label;
            }
        } catch (Exception e) {
            post(status, NO_PLAY);
        }
    }

    // ------------------------------------------------------ تشغيل متواصل

    public interface Sequence {
        void onAyah(int surah, int ayah);
        void onPaused(String message);
        void onDone();
    }

    private static volatile boolean seqOn;

    /** رسالة الوقفة الهادية لما النت يقطع في نص التلاوة. */
    public static String pauseMessage(int surah, int ayah) {
        return "النت قطع — وقفنا عند الآية " + Mushaf.arabic(ayah)
                + ". اللي اتسمع محفوظ، ولما النت يرجع اضغط «كمّل من هنا».";
    }

    /** الآية اللي بعدها في السورة، أو -1 لو خلصت. */
    public static int nextAyah(int ayah, int lastAyah) {
        return ayah < lastAyah ? ayah + 1 : -1;
    }

    public static synchronized void stopSequence() {
        seqOn = false;
        stop();
    }

    public static boolean sequenceRunning() {
        return seqOn;
    }

    /** تشغيل متواصل آية ورا آية: الشاشة بتتعلّم بالآية اللي بتتقرا، والصفحة بتمشي معاها. */
    public static void playSequence(final Context c, final int surah, final int fromAyah,
                                    final int lastAyah, final Sequence cb) {
        stop();
        seqOn = true;
        final String reciter = Reciters.id(c);
        new Thread(() -> {
            if (!online(c)) {
                seqOn = false;
                if (cb != null) cb.onPaused(NO_NET);
                return;
            }
            int a = fromAyah;
            while (a >= 1 && a <= lastAyah && seqOn) {
                if (cb != null) cb.onAyah(surah, a);
                File cached = cacheFile(c, reciter, surah, a);
                if (!(cached.exists() && cached.length() > 1024)) {
                    String relative = lookup(c, Reciters.ayahLookupUrl(reciter, surah, a), "url");
                    String url = Reciters.absolute(relative);
                    File saved = url == null ? null : download(url, cached);
                    if (saved == null) {
                        if (seqOn && cb != null) cb.onPaused(pauseMessage(surah, a));
                        seqOn = false;
                        return;
                    }
                    cached = saved;
                }
                if (!seqOn) return;
                if (!playFileBlocking(cached)) {
                    if (seqOn && cb != null) cb.onPaused(pauseMessage(surah, a));
                    seqOn = false;
                    return;
                }
                a = nextAyah(a, lastAyah);
            }
            if (seqOn && cb != null) cb.onDone();
            seqOn = false;
        }, "ayah-sequence").start();
    }

    /** بيشغّل آية واحدة ويستنى تخلص. بيرجع false لو الملف مشتغلش. */
    private static boolean playFileBlocking(File file) {
        MediaPlayer mp = new MediaPlayer();
        final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        try {
            synchronized (Player.class) {
                stop();
                player = mp;
                mp.setDataSource(file.getAbsolutePath());
                mp.prepare();
                mp.setOnCompletionListener(m -> done.countDown());
                mp.setOnErrorListener((m, what, extra) -> {
                    done.countDown();
                    return true;
                });
                mp.start();
                currentLabel = file.getName();
            }
            done.await(15, java.util.concurrent.TimeUnit.MINUTES);
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            try { mp.release(); } catch (Exception ignored) { }
        }
    }
}
