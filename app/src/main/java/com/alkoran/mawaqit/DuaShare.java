package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * كارت مشاركة الدعاء: صورة فيها نص الدعاء ومرجعه، بتترسم بنفس بيانات التطبيق
 * (content/duas.json) من غير أي نص جديد، وبتتشارك من كاش التطبيق.
 *
 * ودعاء اليوم: اختيار واحد ثابت طول اليوم وبيدور كل يوم على أدعية الملف بالترتيب.
 */
public final class DuaShare {

    public static final int CARD_W = 1080;
    public static final int MIN_H = 900;

    static final int TEXT_TOP = 300;

    private static final int BG = 0xFFF6EFDD;
    private static final int INK = 0xFF221C12;
    private static final int GOLD = 0xFFB8952F;
    private static final int MUTED = 0xFF7A6A4A;

    private DuaShare() {}

    /** دعاء واحد جاهز للعرض والمشاركة. */
    public static final class Pick {
        public final String title;
        public final String text;
        public final String reference;
        public final int index;
        public final int total;

        Pick(String title, String text, String reference, int index, int total) {
            this.title = title;
            this.text = text;
            this.reference = reference;
            this.index = index;
            this.total = total;
        }
    }

    /** كل الأدعية في الملف بالترتيب: [{title, text, reference}]. */
    static List<Pick> all(Context c) {
        List<Pick> out = new ArrayList<>();
        JSONArray cats = ContentUi.array(ContentUi.duas(c), "categories");
        for (int i = 0; i < cats.length(); i++) {
            JSONObject cat = cats.optJSONObject(i);
            if (cat == null) continue;
            String title = cat.optString("title");
            JSONArray items = ContentUi.array(cat, "items");
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                if (it == null) continue;
                String text = it.optString("text");
                if (text == null || text.trim().isEmpty()) continue;
                out.add(new Pick(title, text, it.optString("reference"), out.size(), -1));
            }
        }
        return out;
    }

    /** فهرس دعاء اليوم لعدد أيام ثابت: نفس اليوم = نفس الدعاء، وكل يوم دعاء جديد. */
    static int indexForDay(long epochDay, int total) {
        if (total <= 0) return 0;
        return (int) Math.floorMod(epochDay, (long) total);
    }

    /**
     * دورة دعاء اليوم: نص واحد لكل دعاء، يعني النصوص المكرّرة بين الأبواب بتتحسب مرة.
     * (الأبواب نفسها سايبة التكرار زي ما هو لأنه نشر موضوعي.)
     */
    static List<Pick> cycle(Context c) {
        List<Pick> unique = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Pick p : all(c)) {
            if (seen.add(p.text)) unique.add(p);
        }
        return unique;
    }

    /** دعاء اليوم الحالي (بيتغيّر مع اليوم على الجهاز). */
    public static Pick ofDay(Context c) {
        return ofDay(c, LocalDate.now().toEpochDay());
    }

    public static Pick ofDay(Context c, long epochDay) {
        List<Pick> all = cycle(c);
        if (all.isEmpty()) return new Pick("", "", "", 0, 0);
        int i = indexForDay(epochDay, all.size());
        Pick p = all.get(i);
        return new Pick(p.title, p.text, p.reference, i, all.size());
    }

    /** ارتفاع الكارت لدعاء معيّن (للاختبارات: الكارت بيطول مع النص، مش ارتفاع ثابت). */
    public static int heightFor(Context c, String text) {
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(quran(c));
        tp.setTextSize(52);
        String body = Ui.arabicDigits(text == null ? "" : text);
        StaticLayout layout = StaticLayout.Builder
                .obtain(body, 0, body.length(), tp, CARD_W - 220)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(22f, 1f)
                .setIncludePad(false)
                .build();
        return Math.max(MIN_H, TEXT_TOP + layout.getHeight() + 300);
    }

    /** الصورة نفسها: ورقة كريمية، إطار ذهبي، الدعاء في النص، والمرجع تحته. */
    public static Bitmap card(Context c, String title, String text, String reference) {
        // نقيس النص الأول عشان الكارت يطول ويقصر مع الدعاء، من غير فراغ كبير
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(quran(c));
        tp.setColor(INK);
        tp.setTextSize(52);
        String body = Ui.arabicDigits(text == null ? "" : text);
        StaticLayout layout = StaticLayout.Builder
                .obtain(body, 0, body.length(), tp, CARD_W - 220)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(22f, 1f)
                .setIncludePad(false)
                .build();

        int height = Math.max(MIN_H, TEXT_TOP + layout.getHeight() + 300);

        Bitmap bmp = Bitmap.createBitmap(CARD_W, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(BG);

        Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
        frame.setStyle(Paint.Style.STROKE);
        frame.setStrokeWidth(4f);
        frame.setColor(GOLD);
        canvas.drawRoundRect(new RectF(36, 36, CARD_W - 36, height - 36), 28, 28, frame);
        frame.setStrokeWidth(1.5f);
        frame.setColor(0x66B8952F);
        canvas.drawRoundRect(new RectF(52, 52, CARD_W - 52, height - 52), 22, 22, frame);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(body(c));

        float y = 150;
        if (title != null && !title.isEmpty()) {
            p.setColor(MUTED);
            p.setTextSize(34);
            canvas.drawText(title, CARD_W / 2f, y, p);
        }
        p.setColor(GOLD);
        p.setTextSize(30);
        canvas.drawText("دعاء", CARD_W / 2f, y + 52, p);

        canvas.save();
        canvas.translate(110, TEXT_TOP);
        layout.draw(canvas);
        canvas.restore();

        // المرجع تحت، وفي الآخر اسم التطبيق
        p.setColor(GOLD);
        p.setTextSize(32);
        String ref = Ui.arabicDigits(reference == null ? "" : reference);
        canvas.drawText(ref, CARD_W / 2f, height - 190, p);

        p.setColor(MUTED);
        p.setTextSize(28);
        canvas.drawText("مواقيتي", CARD_W / 2f, height - 110, p);
        return bmp;
    }

    /** يكتب الصورة في الكاش ويرجّع رابط المحتوى بتاعها. */
    public static Uri writeCard(Context c, Bitmap bmp, String name) throws Exception {
        File f = new File(CardProvider.dir(c), name);
        FileOutputStream out = new FileOutputStream(f);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        return CardProvider.uriFor(name);
    }

    /** مشاركة الكارت كصورة، ولو حصلت مشكلة بنرجع للمشاركة النصية. */
    public static void share(Activity a, String title, String text, String reference) {
        String ref = Ui.arabicDigits(reference == null ? "" : reference);
        try {
            Bitmap bmp = card(a, title, text, reference);
            Uri uri = writeCard(a, bmp, "dua-" + System.currentTimeMillis() + ".png");
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("image/png");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "مشاركة الدعاء"));
        } catch (Exception e) {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text + "\n\n" + ref + "\n\n— من تطبيق مواقيتي");
            a.startActivity(Intent.createChooser(i, "مشاركة الدعاء"));
        }
    }

    private static Typeface body(Context c) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "fonts/amiri_bold.ttf");
        } catch (Exception e) {
            return Typeface.DEFAULT_BOLD;
        }
    }

    private static Typeface quran(Context c) {
        try {
            return Typeface.createFromAsset(c.getAssets(), "fonts/AmiriQuran.ttf");
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }

    /** لون الخلفية (للاختبارات). */
    static int bgColor() { return BG; }

    /** لون الحبر (للاختبارات). */
    static int inkColor() { return INK; }

    static int colorOf(int c) { return Color.argb(0, 0, 0, 0) | c; }
}
