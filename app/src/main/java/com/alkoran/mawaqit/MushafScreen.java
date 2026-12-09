package com.alkoran.mawaqit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/** The reader: one mushaf page at a time, with a mark and a way back to the last page read. */
public final class MushafScreen {

    /** اللي بيبدأ التشغيل المتواصل من آية معيّنة. */
    interface StartPlay {
        void from(int surah, int ayah);
    }

    private MushafScreen() {}

    private static Typeface quranFont;

    private static Typeface quran(Activity a) {
        if (quranFont == null) {
            try {
                quranFont = Typeface.createFromAsset(a.getAssets(), "fonts/AmiriQuran.ttf");
            } catch (Exception e) {
                quranFont = Ui.body(a);
            }
        }
        return quranFont;
    }

    private static TextView chip(Activity a, String text, boolean accent) {
        TextView t = Ui.text(a, text, 12, accent ? Ui.GOLD : Ui.TEXT, Ui.body(a));
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.rounded(a, accent ? Ui.CARD_ALT : Ui.CARD, 30,
                accent ? Ui.GOLD_DEEP : Ui.BORDER, 1));
        t.setPadding(Ui.dp(a, 12), Ui.dp(a, 7), Ui.dp(a, 12), Ui.dp(a, 7));
        return t;
    }

    public static View create(final Activity a, final Runnable onBack) {
        Mushaf.load(a);
        final int[] current = {QuranReader.lastPage(a)};

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        // صفحة المصحف من غير أي نقش: الخلفية لون واحد بس عشان القراءة
        root.setBackgroundColor(Ui.BG);
        Ui.rtl(root);

        // ---- top bar
        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(top);
        top.setPadding(Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 4));

        TextView back = chip(a, "رجوع", false);
        back.setOnClickListener(v -> {
            Player.stopSequence();
            if (onBack != null) onBack.run();
        });
        top.addView(back);

        TextView title = Ui.text(a, "المصحف", 19, Ui.GOLD, Ui.display(a));
        title.setGravity(Gravity.CENTER);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView pageChip = chip(a, "", true);
        top.addView(pageChip);
        root.addView(top);

        // ---- شريط علوي زي المصحف: إستماع / التالي / السابق
        LinearLayout actions = new LinearLayout(a);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(actions);
        actions.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), Ui.dp(a, 4));
        final TextView listen = chip(a, "إستماع", true);
        final TextView next = chip(a, "التالي", false);
        final TextView prev = chip(a, "السابق", false);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        alp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
        actions.addView(listen, alp);
        actions.addView(next, alp);
        actions.addView(prev, alp);
        root.addView(actions);

        // ---- حجم الخط: أربع درجات صريحة، والاختيار بيتحفظ
        final float[] sizes = {1f, 1.16f, 1.34f, 1.55f};
        final String[] sizeLabels = {"صغير", "متوسط", "كبير", "كبير جدًا"};
        LinearLayout sizeRow = new LinearLayout(a);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        sizeRow.setGravity(Gravity.CENTER);
        sizeRow.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), Ui.dp(a, 4));
        final TextView[] sizeChips = new TextView[sizes.length];

        // ---- page
        final MushafView view = new MushafView(a);
        view.setZoom(PrayerScheduler.prefs(a).getFloat("mushaf_zoom", 1f));
        // شكل رقم الآية: وردة زي المطبوع (الافتراضي) أو قوسين — الاختيار بيتحفظ
        view.setParensMarks("parens".equals(
                PrayerScheduler.prefs(a).getString("mushaf_marks", "rosette")));

        final Runnable[] markSize = new Runnable[1];
        markSize[0] = () -> {
            for (int i = 0; i < sizeChips.length; i++) {
                boolean on = Math.abs(view.zoom() - sizes[i]) < 0.02f;
                sizeChips[i].setTextColor(on ? Ui.BG : Ui.TEXT);
                sizeChips[i].setBackground(Ui.rounded(a, on ? Ui.GOLD : Ui.CARD, 30,
                        on ? Ui.GOLD_DEEP : Ui.BORDER, 1));
            }
        };
        for (int i = 0; i < sizes.length; i++) {
            final float target = sizes[i];
            TextView b = chip(a, sizeLabels[i], false);
            b.setTextSize(11);
            b.setPadding(Ui.dp(a, 6), Ui.dp(a, 5), Ui.dp(a, 6), Ui.dp(a, 5));
            b.setOnClickListener(v -> {
                view.setZoom(target);
                PrayerScheduler.prefs(a).edit().putFloat("mushaf_zoom", target).apply();
                markSize[0].run();
            });
            sizeChips[i] = b;
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            slp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
            sizeRow.addView(b, slp);
        }
        root.addView(sizeRow);
        markSize[0].run();

        root.addView(view, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---- mark chip
        final TextView markChip = chip(a, "", true);
        LinearLayout markRow = new LinearLayout(a);
        markRow.setOrientation(LinearLayout.HORIZONTAL);
        markRow.setGravity(Gravity.CENTER);
        markRow.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 2));
        markRow.addView(markChip);
        root.addView(markRow);

        // ---- شريط حالة التلاوة
        final TextView playStatus = Ui.text(a, "", 12, Ui.GOLD_DEEP, Ui.body(a));
        playStatus.setGravity(Gravity.CENTER);
        playStatus.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 2));
        playStatus.setVisibility(View.GONE);
        root.addView(playStatus);

        // ---- bottom bar
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 10));

        final TextView index = chip(a, "الفهرس", false);
        final TextView zoomBtn = chip(a, "تكبير", false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
        final TextView marksBtn = chip(a, view.parensMarks() ? "الرقم: قوسين" : "الرقم: وردة", false);
        marksBtn.setOnClickListener(v -> {
            boolean on = !view.parensMarks();
            view.setParensMarks(on);
            PrayerScheduler.prefs(a).edit()
                    .putString("mushaf_marks", on ? "parens" : "rosette").apply();
            marksBtn.setText(on ? "الرقم: قوسين" : "الرقم: وردة");
        });
        bar.addView(index, lp);
        bar.addView(zoomBtn, lp);
        bar.addView(marksBtn, lp);
        root.addView(bar);

        final Runnable[] paint = new Runnable[1];
        // رقم الصفحة والجزء واسم السورة بيتحدّثوا من نفس بيانات الصفحة اللي بتترسم
        final Runnable[] header = new Runnable[1];
        header[0] = () -> {
            Mushaf.Page shown = Mushaf.page(a, current[0]);
            String surah = shown.surahNames == null ? "" : shown.surahNames.trim();
            int hizb = Mushaf.hizbOf(a, shown);
            pageChip.setText(Mushaf.arabic(current[0]) + "/" + Mushaf.arabic(Mushaf.PAGES)
                    + " • الجزء " + Mushaf.arabic(shown.juz)
                    + (hizb > 0 ? " • ح " + Mushaf.arabic(hizb) : "")
                    + (surah.isEmpty() ? "" : " • " + surah));
            String mark = QuranReader.markLabel(a);
            markRow.setVisibility(mark.isEmpty() ? View.GONE : View.VISIBLE);
            markChip.setText("العلامة: " + mark);
            view.setBookmark(QuranReader.mark(a));
            // في أول صفحة مفيش «السابق»، وفي آخر صفحة مفيش «التالي»
            prev.setAlpha(current[0] <= 1 ? 0.4f : 1f);
            next.setAlpha(current[0] >= Mushaf.PAGES ? 0.4f : 1f);
        };
        paint[0] = () -> {
            view.setPage(Mushaf.page(a, current[0]));
            header[0].run();
        };

        // مسار واحد للتقليب: السحب والزرارين بينادوا نفس الحاجة
        final java.util.function.IntConsumer[] go = new java.util.function.IntConsumer[1];
        go[0] = target -> {
            int t = Math.max(1, Math.min(Mushaf.PAGES, target));
            if (t == current[0]) return;
            current[0] = t;
            QuranReader.setLastPage(a, t);
            paint[0].run();
        };

        final StartPlay[] starter = new StartPlay[1];

        view.setListener(new MushafView.Listener() {
            @Override public void onAyah(String ayah) {
                openAyah(a, ayah, current[0], paint[0], starter[0]);
            }
            @Override public void onSwipe(boolean nextPage) {
                go[0].accept(nextPage ? current[0] + 1 : current[0] - 1);
            }
            @Override public void onPageChanged(int page) {
                // السحب المتصل عدّى حد الصفحة: نحدّث الرقم ونحفظ آخر صفحة من غير ما
                // نعيد ضبط الصفحة (لو عملنا كده السكرول هيرجع لأوله)
                current[0] = page;
                QuranReader.setLastPage(a, page);
                header[0].run();
            }
        });

        starter[0] = (surah, ayahNo) -> {
            int last = QuranReader.ayahCount(a, surah);
            if (last <= 0) return;
            playStatus.setVisibility(View.VISIBLE);
            playStatus.setText("بنبدأ من الآية " + Mushaf.arabic(ayahNo) + "…");
            Player.playSequence(a, surah, ayahNo, last, new Player.Sequence() {
                @Override public void onAyah(int s, int ay) {
                    a.runOnUiThread(() -> {
                        int page = Mushaf.pageOfAyah(a, s, ay);
                        if (page > 0 && page != current[0]) go[0].accept(page);
                        view.setPlaying(s + ":" + ay);
                        view.focusAyah(s + ":" + ay);
                        playStatus.setText("بيتقرا: " + QuranReader.surahName(a, s)
                                + " — آية " + Mushaf.arabic(ay) + " • " + Reciters.name(a));
                    });
                }

                @Override public void onPaused(String message) {
                    a.runOnUiThread(() -> playStatus.setText(message));
                }

                @Override public void onDone() {
                    a.runOnUiThread(() -> {
                        view.setPlaying(null);
                        playStatus.setText("خلصت السورة — اضغط على أي آية تبدأ منها تاني");
                    });
                }
            });
        };

        listen.setOnClickListener(v -> {
            Mushaf.Page shown = Mushaf.page(a, current[0]);
            for (Mushaf.Line ln : shown.lines) {
                for (Mushaf.Word w : ln.words) {
                    if (w.ayah == null) continue;
                    String[] k = w.ayah.split(":");
                    if (k.length == 2) {
                        starter[0].from(Integer.parseInt(k[0]), Integer.parseInt(k[1]));
                        return;
                    }
                }
            }
        });
        next.setOnClickListener(v -> go[0].accept(current[0] + 1));
        prev.setOnClickListener(v -> go[0].accept(current[0] - 1));
        index.setOnClickListener(v -> showIndex(a, current, paint[0]));
        zoomBtn.setOnClickListener(v -> {
            float z = view.zoom();
            float nextZ = sizes[0];
            for (int i = 0; i < sizes.length; i++) {
                if (sizes[i] > z + 0.01f) { nextZ = sizes[i]; break; }
            }
            view.setZoom(nextZ);
            PrayerScheduler.prefs(a).edit().putFloat("mushaf_zoom", nextZ).apply();
            markSize[0].run();
        });
        markChip.setOnClickListener(v -> {
            int p = QuranReader.markPage(a);
            if (p >= 1) {
                current[0] = p;
                QuranReader.setLastPage(a, p);
                paint[0].run();
            }
        });
        markChip.setOnLongClickListener(v -> {
            QuranReader.clearMark(a);
            paint[0].run();
            Toast.makeText(a, "تم حذف العلامة", Toast.LENGTH_SHORT).show();
            return true;
        });

        paint[0].run();
        return root;
    }

    /** Ayah actions: mark, tafsir, share. The page never goes away. */
    static void openAyahForTests(Activity a, String ayahKey, int page, Runnable refresh) {
        openAyah(a, ayahKey, page, refresh, null);
    }

    private static void openAyah(final Activity a, final String ayahKey, final int page,
                                 final Runnable refresh, final StartPlay play) {
        String[] parts = ayahKey.split(":");
        if (parts.length != 2) return;
        int surah = Integer.parseInt(parts[0]);
        int ayahNo = Integer.parseInt(parts[1]);
        String heading = QuranReader.surahName(a, surah) + " — الآية " + Mushaf.arabic(ayahNo);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 14), Ui.dp(a, 18), Ui.dp(a, 8));

        TextView head = Ui.text(a, heading, 15, Ui.GOLD, Ui.display(a));
        head.setGravity(Gravity.RIGHT);
        box.addView(head);

        TextView text = Ui.text(a, QuranReader.ayahTextForDisplay(a, ayahKey), 21, Ui.TEXT, quran(a));
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        text.setGravity(Gravity.RIGHT);
        text.setLineSpacing(Ui.dp(a, 10), 1f);
        text.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 6));
        box.addView(text);

        // التفسير ظاهر مع الآية على طول: اللي بيسمع بيشوف التفسير بدل ما يدوّر عليه
        LinearLayout tafCard = new LinearLayout(a);
        tafCard.setOrientation(LinearLayout.VERTICAL);
        tafCard.setBackground(Ui.rounded(a, Ui.CARD_ALT, 14, Ui.BORDER, 1));
        tafCard.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        TextView tafHead = Ui.text(a, "التفسير الميسر", 12, Ui.GOLD, Ui.display(a));
        tafHead.setGravity(Gravity.RIGHT);
        tafCard.addView(tafHead);
        final TextView tafBody = Ui.text(a, "", 14, Ui.TEXT, Ui.body(a));
        tafBody.setTextDirection(View.TEXT_DIRECTION_RTL);
        tafBody.setGravity(Gravity.RIGHT);
        tafBody.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 4f)), 1f);
        tafBody.setPadding(0, Ui.dp(a, 6), 0, 0);
        tafCard.addView(tafBody);
        TextView tafSrc = Ui.text(a,
                "المصدر: " + TafsirSources.MUYASSAR_IN_APP + " — " + TafsirSources.MUYASSAR_ORIGIN,
                10, Ui.MUTED, Ui.body(a));
        tafSrc.setGravity(Gravity.RIGHT);
        tafSrc.setPadding(0, Ui.dp(a, 8), 0, 0);
        tafCard.addView(tafSrc);
        LinearLayout.LayoutParams tflp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tflp.topMargin = Ui.dp(a, 10);
        box.addView(tafCard, tflp);

        final String tafLoaded = Tafsir.muyassar(a, ayahKey);
        if (tafLoaded != null && !tafLoaded.trim().isEmpty()) {
            tafBody.setText(tafLoaded);
        } else {
            tafBody.setText("بيتحمّل التفسير…");
            new Thread(() -> {
                final String again = Tafsir.muyassar(a, ayahKey);
                a.runOnUiThread(() -> tafBody.setText(again == null || again.trim().isEmpty()
                        ? "التفسير مش متاح للآية دي" : again));
            }).start();
        }

        final boolean marked = ayahKey.equals(QuranReader.mark(a));
        TextView markBtn = chip(a, marked ? "امسح العلامة من هنا" : "ضع العلامة هنا", true);
        markBtn.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(a, 8);
        box.addView(markBtn, mlp);

        TextView tafsirBtn = chip(a, "التفسير الميسر", false);
        tafsirBtn.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(a, 8);
        box.addView(tafsirBtn, tlp);

        TextView shareBtn = chip(a, "مشاركة", false);
        shareBtn.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 8);
        box.addView(shareBtn, slp);

        final TextView copyBtn = chip(a, "نسخ الآية", false);
        copyBtn.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(a, 8);
        box.addView(copyBtn, clp);

        final TextView playAyah = chip(a, "تشغيل الآية — " + Reciters.name(a), false);
        playAyah.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(a, 8);
        box.addView(playAyah, alp);

        final TextView playSurah = chip(a, "تشغيل السورة من أولها", false);
        playSurah.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = Ui.dp(a, 8);
        box.addView(playSurah, ulp);

        TextView playAll = chip(a, "تشغيل متواصل من هنا", true);
        playAll.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Ui.dp(a, 8);
        box.addView(playAll, plp);

        final TextView status = Ui.text(a, "", 12, Ui.MUTED, Ui.body(a));
        status.setPadding(0, Ui.dp(a, 6), 0, 0);
        box.addView(status);

        // أول تشغيل للصوت بينزّل الملف: حالة تحميل بنفس مكوّن الحالات الموحد
        final LinearLayout loading = Ui.loadingState(a, "بيتحمّل الصوت…",
                "أول مرة بس، وبعد كده بيشتغل من غير نت");
        loading.setVisibility(View.GONE);
        box.addView(loading, Ui.cardLp(a, 6));
        final java.util.function.Consumer<String> show = msg -> {
            boolean busy = msg != null && (msg.contains("بينزّل") || msg.contains("بيفتح"));
            loading.setVisibility(busy ? View.VISIBLE : View.GONE);
            status.setVisibility(busy ? View.GONE : View.VISIBLE);
            status.setText(busy ? "" : msg);
        };


        final AlertDialog dialog = new AlertDialog.Builder(a)
                .setView(box)
                .setNegativeButton("إغلاق", null)
                .setNeutralButton("إيقاف الصوت", (d, w) -> Player.stopSequence())
                .create();
        dialog.show();

        markBtn.setOnClickListener(v -> {
            if (marked) QuranReader.clearMark(a);
            else QuranReader.setMark(a, ayahKey, page);
            refresh.run();
            dialog.dismiss();
        });
        tafsirBtn.setOnClickListener(v -> {
            dialog.dismiss();
            showTafsir(a, ayahKey, heading);
        });
        copyBtn.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    a.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("آية",
                        QuranReader.ayahTextForDisplay(a, ayahKey) + "\n" + heading));
            }
            status.setText("الآية اتنسخت");
        });
        playAll.setOnClickListener(v -> {
            dialog.dismiss();
            if (play != null) play.from(surah, ayahNo);
        });
        playAyah.setOnClickListener(v -> {
            show.accept("بيفتح الصوت…");
            Player.playAyah(a, surah, ayahNo, msg -> a.runOnUiThread(() -> show.accept(msg)));
        });
        playSurah.setOnClickListener(v -> {
            show.accept("بيفتح السورة…");
            Player.playSurah(a, surah, msg -> a.runOnUiThread(() -> show.accept(msg)));
        });
        shareBtn.setOnClickListener(v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, QuranReader.ayahTextForDisplay(a, ayahKey)
                    + "\n\n" + heading);
            a.startActivity(Intent.createChooser(share, "مشاركة الآية"));
            dialog.dismiss();
        });
    }

    private static void showTafsir(final Activity a, final String ayahKey, final String heading) {
        final Toast loading = Toast.makeText(a, "بيفتح التفسير…", Toast.LENGTH_SHORT);
        loading.show();
        new Thread(() -> {
            final String body = Tafsir.muyassar(a, ayahKey);
            a.runOnUiThread(() -> {
                loading.cancel();
                ScrollView scroll = new ScrollView(a);
                LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(Ui.dp(a, 18), Ui.dp(a, 14), Ui.dp(a, 18), Ui.dp(a, 14));

                TextView head = Ui.text(a, "التفسير الميسر — " + heading, 14, Ui.GOLD, Ui.display(a));
                head.setGravity(Gravity.RIGHT);
                box.addView(head);

                TextView text = Ui.text(a, body.isEmpty() ? "لا يوجد تفسير محفوظ لهذه الآية." : body,
                        15, Ui.TEXT, Ui.body(a));
                text.setTextDirection(View.TEXT_DIRECTION_RTL);
                text.setGravity(Gravity.RIGHT);
                text.setLineSpacing(Ui.dp(a, 6), 1f);
                text.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 6));
                box.addView(text);

                TextView src = Ui.text(a, "المصدر: التفسير الميسر — مجمع الملك فهد لطباعة المصحف الشريف",
                        11, Ui.MUTED, Ui.body(a));
                src.setGravity(Gravity.RIGHT);
                src.setPadding(0, Ui.dp(a, 8), 0, 0);
                box.addView(src);

                scroll.addView(box);
                new AlertDialog.Builder(a).setView(scroll)
                        .setNegativeButton("إغلاق", null).show();
            });
        }).start();
    }

    private static void showIndex(final Activity a, final int[] current, final Runnable refresh) {
        final JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
        String[] labels = new String[surahs.length()];
        for (int i = 0; i < surahs.length(); i++) {
            JSONObject s = surahs.optJSONObject(i);
            int page = Mushaf.pageOfSurah(i + 1);
            labels[i] = (s == null ? "" : s.optString("name")) + "  —  صفحة " + Mushaf.arabic(page);
        }
        new AlertDialog.Builder(a)
                .setTitle("فهرس السور")
                .setItems(labels, (d, which) -> {
                    current[0] = Mushaf.pageOfSurah(which + 1);
                    QuranReader.setLastPage(a, current[0]);
                    refresh.run();
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }
}
