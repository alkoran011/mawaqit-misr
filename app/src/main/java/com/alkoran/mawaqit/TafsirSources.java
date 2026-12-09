package com.alkoran.mawaqit;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.util.Locale;

/**
 * مصادر التفسير الموثوقة: كل مصدر بلينك مباشر للآية نفسها.
 *
 * <p>كل لينك هنا اتفتح فعلًا في المتصفح على آية حقيقية (البقرة ٢٥٥) ورجّع صفحة التفسير،
 * واللي ما رجعش صفحة شغالة اتشال من القايمة. التفسير الميسر وحده شغال جوه التطبيق من غير نت،
 * والباقي بيفتح على موقع المصدر نفسه عشان النص يفضل بنصه من غير أي تعديل مننا.
 */
public final class TafsirSources {

    /** مصدر واحد: اسم على الأيقونة، اسم كامل، وسطر صغير، ولينك فيه خانة للسورة والآية. */
    public static final class Source {
        public final String id;
        public final String label;
        public final String name;
        public final String note;
        public final String url;

        Source(String id, String label, String name, String note, String url) {
            this.id = id;
            this.label = label;
            this.name = name;
            this.note = note;
            this.url = url;
        }

        /** لينك الآية: %1$d السورة و%2$d رقم الآية. */
        public String forAyah(int surah, int ayah) {
            return String.format(Locale.US, url, surah, ayah);
        }
    }

    /** الميسر داخل التطبيق (نفس نص مجمع الملك فهد)، والباقي على مواقع أصحابها. */
    public static final String MUYASSAR_IN_APP = "التفسير الميسر";
    public static final String MUYASSAR_ORIGIN =
            "مجمع الملك فهد لطباعة المصحف الشريف — https://qurancomplex.gov.sa";

    public static final Source[] ALL = {
            new Source("muyassar", "الميسر", "التفسير الميسر", "مجمع الملك فهد",
                    "https://tafsir.app/muyassar/%1$d/%2$d"),
            new Source("saadi", "السعدي", "تيسير الكريم الرحمن", "السعدي",
                    "https://tafsir.app/saadi/%1$d/%2$d"),
            new Source("ibnkathir", "ابن كثير", "تفسير القرآن العظيم", "ابن كثير",
                    "https://tafsir.app/ibnkathir/%1$d/%2$d"),
            new Source("tabari", "الطبري", "جامع البيان", "الطبري",
                    "https://tafsir.app/tabari/%1$d/%2$d"),
            new Source("qurtubi", "القرطبي", "الجامع لأحكام القرآن", "القرطبي",
                    "https://tafsir.app/qurtubi/%1$d/%2$d"),
            new Source("baghawi", "البغوي", "معالم التنزيل", "البغوي",
                    "https://tafsir.app/baghawi/%1$d/%2$d"),
            new Source("wasit", "الوسيط", "التفسير الوسيط", "طنطاوي",
                    "https://tafsir.app/wasit/%1$d/%2$d"),
            new Source("quran", "Quran.com", "التفسير الميسر على Quran.com", "quran.com",
                    "https://quran.com/%1$d/%2$d/tafsirs/ar-tafsir-muyassar"),
    };

    private TafsirSources() {}

    /** يفتح المصدر على الآية اللي المستخدم واقف عليها. */
    public static void open(Context c, Source s, int surah, int ayah) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(s.forAyah(surah, ayah)));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }
}
