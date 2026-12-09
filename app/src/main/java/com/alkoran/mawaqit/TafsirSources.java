package com.alkoran.mawaqit;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/**
 * مصادر التفسير المعتمدة.
 *
 * كل نص بيتجيب من صاحبه وقت الطلب ومبيتكتبش بأيدينا، وكل رابط هنا اتفتح واتأكد إنه
 * بيرجّع صفحة التفسير فعلًا. التفاسير اللي مسموح تتعرض كنص جوه التطبيق هي اللي
 * مؤلفينها ماتوا قبل قرون (ملك عام): ابن كثير، الطبري، القرطبي، البغوي، الجلالين.
 *
 * الميسر والسعدي والوسيط لطنطاوي عليهم حقوق ناشر، فمش بيتعرضوا كنص جوه التطبيق،
 * بيفتحوا على موقعهم في المتصفح بس.
 */
public final class TafsirSources {

    public static final class Source {
        public final String key;
        public final String name;
        public final String author;
        public final int quranComId;   // 0 = مش على quran.com، النص بييجي من alquran.cloud
        public final String ksu;       // مجلد التفسير على موقع جامعة الملك سعود
        public final String site;
        public final String textSource; // اسم الموقع اللي النص بيتجيب منه فعلًا
        public final String slug;       // مسار التفسير على Quran.com، فاضي لو مش عليه

        Source(String key, String name, String author, int quranComId, String ksu, String site,
               String textSource, String slug) {
            this.key = key;
            this.name = name;
            this.author = author;
            this.quranComId = quranComId;
            this.ksu = ksu;
            this.site = site;
            this.textSource = textSource;
            this.slug = slug;
        }

        /** الصفحة اللي النص بيتجيب منها فعلًا، والزرار بيودي عليها. */
        public String textSourceUrl(int surah, int ayah) {
            if (slug == null || slug.isEmpty()) return ksuUrl(surah, ayah);
            return "https://quran.com/" + surah + "/" + ayah + "/tafsirs/" + slug;
        }

        /** صفحة التفسير للآية نفسها على موقع جامعة الملك سعود (رابط ثابت). */
        public String ksuUrl(int surah, int ayah) {
            return "https://quran.ksu.edu.sa/tafseer/" + ksu + "/sura" + surah + "-aya" + ayah + ".html";
        }

        /** مكان النص اللي بيتجيب منه التفسير. */
        public String apiUrl(int surah, int ayah) {
            if (quranComId > 0) {
                return "https://api.quran.com/api/v4/tafsirs/" + quranComId + "/by_ayah/"
                        + surah + ":" + ayah;
            }
            return "https://api.alquran.cloud/v1/ayah/" + surah + ":" + ayah + "/ar.jalalayn";
        }
    }

    public static final Source IBN_KATHIR = new Source("ibnkathir", "تفسير ابن كثير",
            "الحافظ ابن كثير (ت ٧٧٤هـ)", 14, "katheer", "https://tafsir.app/ibnkathir",
            "Quran.com", "ar-tafsir-ibn-kathir");
    public static final Source TABARI = new Source("tabari", "تفسير الطبري",
            "الإمام الطبري (ت ٣١٠هـ)", 15, "tabary", "https://tafsir.app/tabari",
            "Quran.com", "ar-tafsir-al-tabari");
    public static final Source QURTUBI = new Source("qurtubi", "تفسير القرطبي",
            "الإمام القرطبي (ت ٦٧١هـ)", 90, "qortoby", "https://tafsir.app/qurtubi",
            "Quran.com", "ar-tafseer-al-qurtubi");
    public static final Source BAGHAWI = new Source("baghawi", "تفسير البغوي",
            "الإمام البغوي (ت ٥١٦هـ)", 94, "baghawy", "https://tafsir.app/baghawi",
            "Quran.com", "ar-tafsir-al-baghawi");
    public static final Source JALALAYN = new Source("jalalayn", "تفسير الجلالين",
            "جلال الدين المحلي وجلال الدين السيوطي (ت ٩١١هـ)", 0, "jalalayn",
            "https://quran.ksu.edu.sa/", "alquran.cloud", "");

    public static final Source[] ALL = {IBN_KATHIR, TABARI, QURTUBI, BAGHAWI, JALALAYN};

    /** تفاسير عليها حقوق ناشر: بتفتح على موقعها بره التطبيق بس، ومش بتتعرض كنص. */
    public static String muyassarUrl(int surah, int ayah) {
        return "https://tafsir.app/muyassar/" + surah + "/" + ayah;
    }

    public static String saadiUrl(int surah, int ayah) {
        return "https://tafsir.app/saadi/" + surah + "/" + ayah;
    }

    /** أسماء المصادر اللي بتفتح بره، بالعربي، للعرض في الشاشة. */
    public static final String OUTSIDE_ONLY =
            "التفسير الميسر والسعدي والوسيط لطنطاوي عليهم حقوق ناشر، فبيفتحوا على موقعهم في المتصفح.";

    public static void openUrl(Context c, String url) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private TafsirSources() {}
}
