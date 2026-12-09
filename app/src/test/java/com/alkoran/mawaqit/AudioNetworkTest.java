package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * مسار الاستماع الحقيقي: الروابط اللي التطبيق بيبنيها بترد فعلًا، والملف بينزل mp3.
 * الاختبار بيضرب السيرفر الحقيقي بنفس الكود اللي التطبيق بيستخدمه.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class AudioNetworkTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void ayahAudioUrlFromTheAppReallyDownloads() throws Exception {
        Activity a = activity();
        String lookupUrl = Reciters.ayahLookupUrl("7", 1, 1);
        assertTrue("رابط الواجهة مش https: " + lookupUrl, lookupUrl.startsWith("https://"));
        String relative = Player.lookup(a, lookupUrl, "url");
        assertNotNull("واجهة quran.com مش راجعة رابط صوت: " + lookupUrl, relative);
        String url = Reciters.absolute(relative);
        assertNotNull(url);
        assertTrue("رابط الصوت مش https: " + url, url.startsWith("https://"));
        File got = Player.download(url, new File(a.getCacheDir(), "probe-ayah.mp3"));
        assertNotNull("تنزيل الآية فشل: " + url, got);
        assertTrue("الملف صغير: " + got.length(), got.length() > 20000);
        assertTrue("مش ملف صوت: " + got.getName(), looksLikeAudio(got));
    }

    @Test
    public void surahAudioUrlFromTheAppReallyDownloads() throws Exception {
        Activity a = activity();
        String lookupUrl = Reciters.surahLookupUrl("7", 1);
        String url = Player.lookup(a, lookupUrl, "audio_url");
        assertNotNull("واجهة quran.com مش راجعة رابط سورة: " + lookupUrl, url);
        assertTrue("رابط السورة مش https: " + url, url.startsWith("https://"));
        File got = Player.download(url, new File(a.getCacheDir(), "probe-surah.mp3"));
        assertNotNull("تنزيل السورة فشل: " + url, got);
        assertTrue("ملف السورة صغير: " + got.length(), got.length() > 100000);
        assertTrue("مش ملف صوت: " + got.getName(), looksLikeAudio(got));
    }

    @Test
    public void theManifestAllowsInternetAndNetworkState() throws Exception {
        File f = new File("src/main/AndroidManifest.xml");
        if (!f.exists()) f = new File("app/src/main/AndroidManifest.xml");
        String xml = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        assertTrue("مفيش إذن INTERNET", xml.contains("android.permission.INTERNET"));
        assertTrue("مفيش إذن ACCESS_NETWORK_STATE",
                xml.contains("android.permission.ACCESS_NETWORK_STATE"));
        assertTrue("التطبيق بيفتح cleartext", !xml.contains("usesCleartextTraffic=\"true\""));
    }

    private static boolean looksLikeAudio(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        byte[] b = new byte[3];
        int n = in.read(b);
        in.close();
        if (n < 3) return false;
        if (b[0] == 'I' && b[1] == 'D' && b[2] == '3') return true;
        return (b[0] & 0xFF) == 0xFF && (b[1] & 0xE0) == 0xE0;
    }
}
