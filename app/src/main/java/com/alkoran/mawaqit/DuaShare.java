package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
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
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * كارت مشاركة الدعاء: صورة فيها نص الدعاء ومرجعه، بتترسم بنفس بيانات التطبيق
 * (content/duas.json) من غير أي نص جديد، وبتتشارك من كاش التطبيق.
 *
 * ودعاء اليوم: اختيار واحد ثابت طول اليوم وبيدور كل يوم على النصوص الفريدة
 * (النص المكرر بين بابين بيتحسب مرة واحدة في الدورة، وبيفضل زي ما هو جوه الأبواب).
 */
public final class DuaShare {

    public static final int CARD_W = 1080;
    public static final int MIN_H = 900;
    /** أقصى طول للكارت: أطول من كده بيتقسم على كارتين. */
    public static final int MAX_H = 6000;

    static final int TEXT_TOP = 250;
    static final int PAD_X = 110;
    static final int[] SIZES = {52, 46, 40, 34, 28};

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

    /** كل الأدعية في الملف بالترتيب (بالتكرار اللي جوه الأبواب). */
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
                // الكارت بيعرض الإسناد بس (كتاب + رقم)؛ الشرح يفضل في شاشة الدعاء
                String source = it.optString("source");
                if (source.trim().isEmpty()) source = it.optString("reference");
                out.add(new Pick(title, text, source, out.size(), -1));
            }
        }
        return out;
    }

    /** دورة دعاء اليوم: نص واحد لكل دعاء، من غير تكرار. */
    static List<Pick> cycle(Context c) {
        List<Pick> unique = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Pick p : all(c)) {
            if (seen.add(p.text)) unique.add(p);
        }
        return unique;
    }

    /** فهرس دعاء اليوم لعدد أيام ثابت: نفس اليوم = نفس الدعاء، وكل يوم دعاء جديد. */
    static int indexForDay(long epochDay, int total) {
        if (total <= 0) return 0;
        return (int) Math.floorMod(epochDay, (long) total);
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

    // ------------------------------------------------------------------ رسم

    private static TextPaint paint(Context c, int size, int color) {
        TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setTypeface(quran(c));
        tp.setColor(color);
        tp.setTextSize(size);
        return tp;
    }

    private static StaticLayout layout(String s, TextPaint tp, float spacing) {
        String body = s == null ? "" : s;
        return StaticLayout.Builder
                .obtain(body, 0, body.length(), tp, CARD_W - 2 * PAD_X)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(spacing, 1f)
                .setIncludePad(false)
                .build();
    }

    /** ارتفاع الكارت لدعاء ومرجع معيّن عند خط معيّن. */
    static int heightFor(Context c, String text, String reference, int size) {
        StaticLayout bodyLayout = layout(Ui.arabicDigits(text), paint(c, size, INK), 22f);
        StaticLayout refLayout = layout(Ui.arabicDigits(reference), paint(c, 32, GOLD), 12f);
        int refTop = TEXT_TOP + bodyLayout.getHeight() + 70;
        int footer = refTop + refLayout.getHeight() + 90;
        return Math.max(MIN_H, footer + 60);
    }

    /** الصورة نفسها. المرجع بيلتف على كذا سطر جوه الإطار، والنص بيتصغّر لو الكارت طويل. */
    static Bitmap render(Context c, String title, String text, String reference, int size) {
        StaticLayout bodyLayout = layout(Ui.arabicDigits(text), paint(c, size, INK), 22f);
        StaticLayout refLayout = layout(Ui.arabicDigits(reference), paint(c, 32, GOLD), 12f);

        int refTop = TEXT_TOP + bodyLayout.getHeight() + 70;
        int height = Math.max(MIN_H, refTop + refLayout.getHeight() + 90 + 60);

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

        if (title != null && !title.isEmpty()) {
            p.setColor(MUTED);
            p.setTextSize(34);
            canvas.drawText(Ui.arabicDigits(title), CARD_W / 2f, 150, p);
        }

        canvas.save();
        canvas.translate(PAD_X, TEXT_TOP);
        bodyLayout.draw(canvas);
        canvas.restore();

        canvas.save();
        canvas.translate(PAD_X, refTop);
        refLayout.draw(canvas);
        canvas.restore();

        p.setColor(MUTED);
        p.setTextSize(28);
        canvas.drawText("مواقيتي", CARD_W / 2f, height - 60, p);
        return bmp;
    }

    /** كارت واحد؛ لو النص أطول من الحد بيرجع أول جزء. */
    public static Bitmap card(Context c, String title, String text, String reference) {
        for (int size : SIZES) {
            if (heightFor(c, text, reference, size) <= MAX_H) {
                return render(c, title, text, reference, size);
            }
        }
        return render(c, title, text, reference, SIZES[SIZES.length - 1]);
    }

    /**
     * الكروت اللي هتتشارك: كارت واحد لو النص دخل في الحد (بعد تصغير الخط لو محتاج)،
     * وكذا كارت مقسومين على الكلمات لو حتى أصغر خط لسه فوق الحد. المرجع بييجي في آخر كارت.
     */
    public static List<Bitmap> cards(Context c, String title, String text, String reference) {
        for (int size : SIZES) {
            if (heightFor(c, text, reference, size) <= MAX_H) {
                return Collections.singletonList(render(c, title, text, reference, size));
            }
        }
        List<Bitmap> out = new ArrayList<>();
        split(c, title, text, reference, SIZES[SIZES.length - 1], out, 0);
        return out;
    }

    /** يقسم النص نصين عند أقرب مسافة في النص، ويفضل يقسم لحد ما كل كارت يدخل في الحد. */
    private static void split(Context c, String title, String text, String reference,
                              int size, List<Bitmap> out, int depth) {
        String body = text == null ? "" : text;
        if (heightFor(c, body, reference, size) <= MAX_H || depth >= 6) {
            out.add(render(c, title, body, reference, size));
            return;
        }
        int mid = body.length() / 2;
        int cut = body.lastIndexOf(' ', mid);
        if (cut < body.length() / 4) cut = body.indexOf(' ', mid);
        if (cut <= 0 || cut >= body.length() - 1) {
            out.add(render(c, title, body, reference, size));
            return;
        }
        split(c, title, body.substring(0, cut), "", size, out, depth + 1);
        split(c, title, body.substring(cut + 1), reference, size, out, depth + 1);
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
            List<Bitmap> bitmaps = cards(a, title, text, reference);
            ArrayList<Uri> uris = new ArrayList<>();
            long stamp = System.currentTimeMillis();
            for (int i = 0; i < bitmaps.size(); i++) {
                uris.add(writeCard(a, bitmaps.get(i),
                        "dua-" + stamp + "-" + i + ".png"));
            }
            Intent i;
            if (uris.size() == 1) {
                i = new Intent(Intent.ACTION_SEND);
                i.putExtra(Intent.EXTRA_STREAM, uris.get(0));
            } else {
                i = new Intent(Intent.ACTION_SEND_MULTIPLE);
                i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
            }
            i.setType("image/png");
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

    static int bgColor() { return BG; }

    static int inkColor() { return INK; }
}
