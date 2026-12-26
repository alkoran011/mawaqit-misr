package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * «من نحن»: كلام صاحب التطبيق كما كتبه بالحرف، بلا ادعاءات وبلا ذكر لأي جهة.
 * لينك الصفحة فاضي لحد ما يوصل: الزرار مش بيظهر خالص بدل ما يبقى زرار ميت.
 */
public final class AboutScreen {

    /** لينك صفحتها. سيبها فاضية لحد ما يوصل من صاحب التطبيق. */
    public static final String PAGE_URL = "https://www.facebook.com/share/1F1VZhpEzM/";

    /** لينك تحميل التطبيق: ظاهر جوه التطبيق وبيتشارك بيه، فالمستخدم يقدر يوصّله لغيره. */
    public static final String DOWNLOAD_URL =
            "https://github.com/alkoran011/mawaqit-misr/releases/latest/download/mawaqit-latest.apk";

    /** نسخة الويب اللي بتفتح من أي متصفح من غير تثبيت. */
    public static final String WEB_URL = "https://alkoran011.github.io/mawaqit-misr/";

    /** صفحة الخصوصية المنشورة: نفس اللي على الموقع، مفتوحة من جوه التطبيق. */
    public static final String PRIVACY_URL = "https://alkoran011.github.io/mawaqit-misr/privacy.html";

    /** نص المشاركة: اسم التطبيق، واللينكين. */
    /** بيفتح لينك في متصفح الجهاز، ولو مفيش متصفح بيقول للمستخدم بصراحة. */
    static void openInBrowser(Activity a, String url) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            a.startActivity(i);
        } catch (Exception e) {
            android.widget.Toast.makeText(a, "مش قادر أفتح المتصفح من هنا",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    static String shareText() {
        return "مواقيتي — مواقيت الصلاة والقبلة والمصحف والأذكار، من غير إعلانات وبيشتغل من غير إنترنت.\n"
                + "تحميل للأندرويد: " + DOWNLOAD_URL + "\n"
                + "نسخة الويب: " + WEB_URL;
    }



    static final String T_FREE =
            "مواقيتي تطبيق مجاني بالكامل. من غير إعلانات، ومن غير اشتراكات، ومن غير حساب تسجّل بيه. "
            + "عملناه عشان يكون عون لك على صلاتك وذكرك وتلاوتك في يومك.";

    static final String T_SADAQAH =
            "التطبيق صدقة جارية على روح زوجتي حسناء عزت سعد عبدالعزيز عوض، رحمها الله. "
            + "نسأل الله أن يجعله في ميزان حسناتها، وأن ينفع به من يقرأ أو يذكر أو يدعو.";

    static final String T_DUA =
            "ولو وصلك من التطبيق خير، فادع لها بدعوة صادقة.";

    static final String T_PAGE =
            "ولو حبيت تشاركنا الأجر، تفضل بزيارة صفحتها وادع لها هناك.";

    static final String T_SOURCES =
            "كل محتوى التطبيق منقول من مصادره، ومصادر كل قسم مكتوبة بالتفصيل في شاشة المصادر، "
            + "والشرح اللي مع الأحاديث اسم مؤلفه ومصدره مكتوب معاه. "
            + "ولو لقيت خطأ، بلّغنا عليه وهنصلحه.";

    private AboutScreen() {}

    public static View create(final Activity a) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(header(a));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 24));

        body.addView(paragraph(a, T_FREE), Ui.cardLp(a, 10));
        body.addView(paragraph(a, T_SADAQAH), Ui.cardLp(a, 10));
        body.addView(paragraph(a, T_DUA), Ui.cardLp(a, 10));

        TextView osmCredit = Ui.text(a,
                "بيانات المساجد من © OpenStreetMap contributors، وقاعدة بيانات المساجد تحت ترخيص ODbL: "
                + "openstreetmap.org/copyright",
                11, Ui.MUTED, Ui.body(a));
        osmCredit.setLineSpacing(Ui.dp(a, 4), 1f);
        osmCredit.setPadding(Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 4), 0);
        body.addView(osmCredit);

        Button sources = new Button(a);
        sources.setText("المصادر والتراخيص");
        sources.setAllCaps(false);
        sources.setBackground(Ui.rounded(a, Ui.CARD, 18, Ui.BORDER, 1));
        sources.setTextColor(Ui.GOLD);
        sources.setOnClickListener(v -> showSources(a));
        body.addView(sources, Ui.cardLp(a, 10));

        // صفحة الخصوصية: مكتوب فيها بالظبط إيه اللي التطبيق بيبعته وإيه اللي ما بيبعتوش
        Button privacy = new Button(a);
        privacy.setText("سياسة الخصوصية");
        privacy.setAllCaps(false);
        privacy.setBackground(Ui.rounded(a, Ui.CARD, 18, Ui.BORDER, 1));
        privacy.setTextColor(Ui.GOLD);
        privacy.setContentDescription("سياسة الخصوصية");
        privacy.setOnClickListener(v -> openInBrowser(a, PRIVACY_URL));
        body.addView(privacy, Ui.cardLp(a, 8));

        if (!PAGE_URL.isEmpty()) {
            body.addView(paragraph(a, T_PAGE), Ui.cardLp(a, 8));
            Button open = new Button(a);
            open.setText("زيارة صفحتها");
            open.setAllCaps(false);
            open.setTextSize(15);
            open.setTextColor(Ui.BG);
            open.setBackground(Ui.rounded(a, Ui.GOLD, 14));
            open.setOnClickListener(v -> {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(PAGE_URL));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    a.startActivity(i);
                } catch (Exception e) {
                    android.widget.Toast.makeText(a, "مش قادر أفتح المتصفح من هنا",
                            android.widget.Toast.LENGTH_LONG).show();
                }
            });
            body.addView(open, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 10);
            lp.bottomMargin = Ui.dp(a, 10);
            open.setLayoutParams(lp);
        }

        body.addView(paragraph(a, T_SOURCES), Ui.cardLp(a, 10));

        // رقم النسخة والبناء ظاهرين، عشان أي حد يتأكد إن اللي عنده آخر نسخة
        LinearLayout ver = Ui.card(a, false);
        TextView vLine = Ui.text(a, versionLine(a), 15, Ui.GOLD, Ui.body(a));
        ver.addView(vLine);
        TextView vNote = Ui.text(a,
                "لو الرقم اللي عندك مش زي اللي في لينك التحديث، يبقى النسخة القديمة لسه متركبة.",
                12, Ui.MUTED, Ui.body(a));
        vNote.setLineSpacing(Ui.dp(a, 4), 1f);
        ver.addView(vNote);
        body.addView(ver, Ui.cardLp(a, 8));

        // مشاركة التطبيق: اللينك مكتوب على الشاشة (ينفع يتحدد ويتنسخ) وزرار بيبعته لأي حد
        LinearLayout shareCard = Ui.card(a, false);
        shareCard.addView(Ui.text(a, "شارك التطبيق", 16, Ui.TEXT, Ui.display(a)));
        TextView link = Ui.text(a, DOWNLOAD_URL, 11, Ui.MUTED, Ui.body(a));
        link.setTextDirection(View.TEXT_DIRECTION_LTR);
        link.setTextIsSelectable(true);
        link.setLineSpacing(Ui.dp(a, 4), 1f);
        link.setPadding(0, Ui.dp(a, 6), 0, 0);
        shareCard.addView(link);
        body.addView(shareCard, Ui.cardLp(a, 8));

        Button share = new Button(a);
        share.setText("مشاركة لينك التحميل");
        share.setAllCaps(false);
        share.setTextSize(15);
        share.setTextColor(Ui.BG);
        share.setBackground(Ui.rounded(a, Ui.GOLD, 14));
        share.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, shareText());
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                a.startActivity(Intent.createChooser(i, "شارك التطبيق"));
            } catch (Exception e) {
                android.widget.Toast.makeText(a, "مش قادر أفتح المشاركة من هنا",
                        android.widget.Toast.LENGTH_LONG).show();
            }
        });
        body.addView(share, Ui.cardLp(a, 10));

        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        s.addView(body);
        page.addView(s, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** أرقام عربية في أي نص. */
    static String arabicDigits(String s) {
        StringBuilder sb = new StringBuilder(s == null ? 0 : s.length());
        if (s == null) return "";
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(c >= '0' && c <= '9' ? (char) ('٠' + (c - '0')) : c);
        }
        return sb.toString();
    }

    /** «الإصدار ١.٨ (١٢١٢) — ٨ ديسمبر ٢٠٢٦، ٠٧:٣١»: النسخة اللي متركبة فعلًا على الجهاز. */
    static String versionLine(Activity a) {
        String name = "1.9.0";
        long code = 0;
        try {
            android.content.pm.PackageInfo pi = a.getPackageManager()
                    .getPackageInfo(a.getPackageName(), 0);
            if (pi.versionName != null) name = pi.versionName;
            code = android.os.Build.VERSION.SDK_INT >= 28
                    ? pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception ignored) { }
        String line = "الإصدار " + arabicDigits(name) + " (" + Mushaf.arabic((int) code) + ")";
        try {
            long ms = Long.parseLong(a.getString(R.string.build_stamp).trim());
            java.util.Calendar cc = java.util.Calendar.getInstance(
                    java.util.TimeZone.getTimeZone("Africa/Cairo"), new java.util.Locale("ar"));
            cc.setTimeInMillis(ms);
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat(
                    "d MMMM yyyy", new java.util.Locale("ar"));
            f.setTimeZone(java.util.TimeZone.getTimeZone("Africa/Cairo"));
            line += " — " + arabicDigits(f.format(new java.util.Date(ms)))
                    + "، " + PrayerCalc.clockOf(cc);
        } catch (Exception ignored) { }
        return line;
    }

    private static View paragraph(Activity a, String text) {
        LinearLayout card = Ui.card(a, false);
        TextView t = Ui.text(a, text, 16, Ui.TEXT, Ui.body(a));
        t.setLineSpacing(Ui.dp(a, 6), 1f);
        card.addView(t);
        return card;
    }

    /** المصادر كاملة في نافذة، لأن قسم القرآن بقى المصحف بس. */
    private static void showSources(final Activity a) {
        android.widget.ScrollView scroll = new android.widget.ScrollView(a);
        scroll.addView(ContentScreens.sourcesBody(a));
        new android.app.AlertDialog.Builder(a)
                .setTitle("المصادر والتراخيص")
                .setView(scroll)
                .setPositiveButton("تم", null)
                .show();
    }

    private static View header(final Activity a) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(android.view.Gravity.CENTER_VERTICAL);
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        Ui.rtl(box);

        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
        back.setOnClickListener(v -> {
            if (a instanceof MainActivity) ((MainActivity) a).goBack();
        });
        box.addView(back);

        TextView t = Ui.text(a, "من نحن", 20, Ui.TEXT, Ui.display(a));
        t.setPadding(Ui.dp(a, 8), 0, 0, 0);
        box.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return box;
    }
}
