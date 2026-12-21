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
        // سطر واحد بـ maxLines مش setSingleLine: الوضع التاني بيسيب النص مايترسمش
        // في بعض المقاسات (بان فاضي في صور الاختبار على شاشة ٣٦٠×٧٢٠)
        title.setMaxLines(1);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        root.addView(top);

        // شريحة الصفحة في صف لوحدها بعرض الشاشة: أرقام الصفحة والجزء والحزب والربع
        // واسم السورة كلهم في سطر واحد من غير ما يزنقوا عنوان الشاشة.
        final TextView pageChip = chip(a, "", true);
        pageChip.setMaxLines(1);
        LinearLayout chipRow = new LinearLayout(a);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER);
        chipRow.setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), Ui.dp(a, 4));
        chipRow.addView(pageChip);
        root.addView(chipRow);

        // الحدود المختارة: الجزء أو السورة اللي المستخدم فتحها من الفهرس
        final boolean scoped = QuranReader.hasScope(a);
        // الحدود بتتغيّر من جوه القراءة: «التالي» على آخر صفحة في الجزء بيفتح الجزء
        // اللي بعده على طول، و«السابق» بيرجع اللي قبله — من غير رجوع للفهرس.
        final int[] range = {scoped ? QuranReader.scopeFirst(a) : 1,
                scoped ? QuranReader.scopeLast(a) : Mushaf.PAGES};
        final String[] scopeName = {QuranReader.scopeLabel(a)};
        final String[] scopeKey = {QuranReader.scopeKey(a)};
        final TextView scopeChip = chip(a, "", true);
        if (scoped) {
            scopeChip.setText(scopeLine(scopeName[0], range[0], range[1]));
            LinearLayout scopeRow = new LinearLayout(a);
            scopeRow.setOrientation(LinearLayout.HORIZONTAL);
            scopeRow.setGravity(Gravity.CENTER);
            scopeRow.setPadding(0, 0, 0, Ui.dp(a, 4));
            scopeRow.addView(scopeChip);
            root.addView(scopeRow);
        }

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
        view.setPageRange(range[0], range[1]);
        // حدود الآيات: أول وآخر صفحة بيتقص منهم اللي برّه السورة/الجزء المختار
        if (scoped && QuranReader.hasAyahScope(a)) {
            view.setAyahScope(QuranReader.scopeFromSurah(a), QuranReader.scopeFromAyah(a),
                    QuranReader.scopeToSurah(a), QuranReader.scopeToAyah(a));
        }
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
            // الحزب والربع من أول آية ظاهرة على الشاشة، مش من أول آية في الصفحة:
            // الربع في المصحف بيبدأ في نص الصفحة، فرقمه لازم يتغيّر مع موضع القراءة.
            String posAyah = view.firstVisibleAyah();
            // قبل أول رسم مفيش سطر ظاهر، فبنرجع لبيانات الصفحة نفسها
            int hizb = posAyah == null ? Mushaf.hizbOf(a, shown) : Mushaf.hizbOfAyah(a, posAyah);
            int rub = posAyah == null ? Mushaf.rubOf(a, shown) : Mushaf.rubOfAyah(a, posAyah);
            int quarter = rub > 0 ? ((rub - 1) % 4) + 1 : 0;
            int juzNow = Mushaf.juzOfAyah(a, posAyah);
            if (juzNow <= 0) juzNow = shown.juz;
            pageChip.setText(Mushaf.arabic(current[0]) + "/" + Mushaf.arabic(Mushaf.PAGES)
                    + " • الجزء " + Mushaf.arabic(juzNow)
                    + (hizb > 0 ? " • ح " + Mushaf.arabic(hizb) : "")
                    + (quarter > 0 ? " • ر " + Mushaf.arabic(quarter) : "")
                    // في نطاق مختار بنعرض اسم السورة المختارة بس: أسماء السور التانية
                    // اللي على نفس الصفحة المطبوعة بتتناقض مع اللي معروض قدام المستخدم
                    + (scoped && !scopeName[0].isEmpty() ? " • " + scopeName[0]
                        : (surah.isEmpty() ? "" : " • " + surah)));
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
            // «التالي» بيفضل شغال على آخر صفحة في الجزء، لأنه بيكمّل للجزء اللي بعده
            next.setAlpha(current[0] < range[1] || canStep(scopeKey[0], 1) ? 1f : 0.35f);
            prev.setAlpha(current[0] > range[0] || canStep(scopeKey[0], -1) ? 1f : 0.35f);
        };

        // مسار واحد للتقليب: السحب والزرارين بينادوا نفس الحاجة
        final java.util.function.IntConsumer[] go = new java.util.function.IntConsumer[1];
        go[0] = target -> {
            int t = Math.max(range[0], Math.min(range[1], target));
            if (t == current[0]) {
                // واقف على حد النطاق: بنكمّل للجزء/السورة اللي بعده على طول
                int dir = target > range[1] ? 1 : (target < range[0] ? -1 : 0);
                if (dir == 0 || !scoped) return;
                int[] nxt = stepScope(a, scopeKey[0], dir);
                if (nxt == null) {
                    Toast.makeText(a, lastLimitMessage(scopeKey[0], dir),
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                QuranReader.setScope(a, nxt[0], nxt[1], nxt[2] == 1
                        ? juzLabel(nxt[3]) : surahLabel(a, nxt[3]), scopeKeyOf(scopeKey[0], nxt[3]));
                QuranHub.setAyahScope(a, scopeKeyOf(scopeKey[0], nxt[3]));
                range[0] = nxt[0];
                range[1] = nxt[1];
                scopeKey[0] = scopeKeyOf(scopeKey[0], nxt[3]);
                scopeName[0] = nxt[2] == 1 ? juzLabel(nxt[3]) : surahLabel(a, nxt[3]);
                if (scoped) scopeChip.setText(scopeLine(scopeName[0], range[0], range[1]));
                view.setPageRange(range[0], range[1]);
                view.setAyahScope(QuranReader.scopeFromSurah(a), QuranReader.scopeFromAyah(a),
                        QuranReader.scopeToSurah(a), QuranReader.scopeToAyah(a));
                current[0] = dir > 0 ? range[0] : range[1];
                QuranReader.setLastPage(a, current[0]);
                paint[0].run();
                return;
            }
            current[0] = t;
            QuranReader.setLastPage(a, t);
            paint[0].run();
        };

        /* التلاوة بتعدّي حدود العرض من غير ما نقفلها: الصوت بيكمل، والشاشة بتتنقّل
           للصفحة اللي بتتقرا حتى لو برّه الحدود المختارة. */
        final java.util.function.IntConsumer jump = target -> {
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
            @Override public void onPosition() {
                header[0].run();
            }
            @Override public void onSwipe(boolean nextPage) {
                go[0].accept(nextPage ? current[0] + 1 : current[0] - 1);
            }
            @Override public void onPageChanged(int page) {
                if (page < range[0] || page > range[1]) {
                    // الشبكة أمان: ما ينفعش نعرض صفحة برّه الحدود المختارة
                    current[0] = Math.max(range[0], Math.min(range[1], page));
                    QuranReader.setLastPage(a, current[0]);
                    view.setPage(Mushaf.page(a, current[0]));
                    header[0].run();
                    return;
                }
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
                        if (page > 0 && page != current[0]) jump.accept(page);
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
        LinearLayout tafCard = TafsirCard.build(a, surah, ayahNo, TafsirCard.defaultSource());
        LinearLayout.LayoutParams tflp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tflp.topMargin = Ui.dp(a, 10);
        box.addView(tafCard, tflp);

        final boolean marked = ayahKey.equals(QuranReader.mark(a));
        TextView markBtn = chip(a, marked ? "امسح العلامة من هنا" : "ضع العلامة هنا", true);
        markBtn.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(a, 8);
        box.addView(markBtn, mlp);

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


        // الشيت أطول من الشاشة (آية + تفسير + أزرار)، والشيت نفسه هو اللي بيتحرك
        // جوه الحوار، من غير أي ارتفاع ثابت ولا قص للنص.
        // الصندوق بيتلف في ScrollView بإيدينا: لو اتساب للحوار، المحتوى اللي تحت
        // الشاشة بيتقص ومش بيوصل له — ودي كانت شكوى محمد في سورة يوسف.
        ScrollView sheetScroll = new ScrollView(a);
        sheetScroll.setFillViewport(false);
        sheetScroll.setVerticalScrollBarEnabled(true);
        sheetScroll.setContentDescription("شيت الآية المتحرك");
        sheetScroll.addView(box, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(a)
                .setView(sheetScroll)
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

    private static void showIndex(final Activity a, final int[] current, final Runnable refresh) {
        final JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
        String[] labels = new String[surahs.length()];
        for (int i = 0; i < surahs.length(); i++) {
            JSONObject s = surahs.optJSONObject(i);
            int page = Mushaf.pageOfSurah(a, i + 1);
            labels[i] = (s == null ? "" : s.optString("name")) + "  —  صفحة " + Mushaf.arabic(page);
        }
        new AlertDialog.Builder(a)
                .setTitle("فهرس السور")
                .setItems(labels, (d, which) -> {
                    current[0] = Mushaf.pageOfSurah(a, which + 1);
                    QuranReader.setLastPage(a, current[0]);
                    refresh.run();
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    /** «محدَّد: الجزء ٨ — من صفحة ١٤١ لصفحة ١٦٠». */
    private static String scopeLine(String label, int lo, int hi) {
        return "محدَّد: " + label + " — من صفحة " + Mushaf.arabic(lo)
                + " لصفحة " + Mushaf.arabic(hi);
    }

    private static String juzLabel(int juz) {
        return "الجزء " + Mushaf.arabic(juz);
    }

    private static String surahLabel(Activity a, int surah) {
        return "سورة " + QuranReader.surahName(a, surah);
    }

    private static String scopeKeyOf(String key, int index) {
        return (key != null && key.startsWith("s:") ? "s:" : "j:") + index;
    }

    /** أول صفحة في الجزء، من بيانات المصحف نفسها. */
    private static int juzFirstPage(Activity a, int juz) {
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            Mushaf.Page pg = Mushaf.page(a, p);
            if (pg == null) continue;
            if (pg.juz == juz) return p;
            if (pg.juz > juz) break;
        }
        return 0;
    }

    /**
     * نطاق الجزء أو السورة اللي بعده (+1) أو اللي قبله (-1):
     * {أول صفحة, آخر صفحة, النوع (١ جزء و٢ سورة), الرقم}.
     * null يعني مفيش — أول المصحف أو آخره.
     */
    private static int[] stepScope(Activity a, String key, int dir) {
        if (key == null || key.length() < 3) return null;
        int index;
        try {
            index = Integer.parseInt(key.substring(2));
        } catch (NumberFormatException e) {
            return null;
        }
        int next = index + dir;
        if (key.startsWith("j:")) {
            if (next < 1 || next > 30) return null;
            int first = juzFirstPage(a, next);
            if (first <= 0) return null;
            int last = next >= 30 ? Mushaf.PAGES : juzFirstPage(a, next + 1) - 1;
            if (last < first) last = Mushaf.PAGES;
            return new int[]{first, last, 1, next};
        }
        if (key.startsWith("s:")) {
            if (next < 1 || next > 114) return null;
            int first = Mushaf.pageOfSurah(a, next);
            if (first <= 0) return null;
            int ayahs = QuranReader.ayahCount(a, next);
            int lastPage = ayahs > 0 ? Mushaf.pageOfAyah(a, next, ayahs) : 0;
            int last = lastPage > 0 ? Math.max(first, lastPage) : Mushaf.PAGES;
            return new int[]{first, last, 2, next};
        }
        return null;
    }

    /** فيه جزء/سورة بعد كده؟ حساب رخيص، من غير قراءة بيانات الصفحات. */
    private static boolean canStep(String key, int dir) {
        if (key == null || key.length() < 3) return false;
        int index;
        try {
            index = Integer.parseInt(key.substring(2));
        } catch (NumberFormatException e) {
            return false;
        }
        int next = index + dir;
        if (key.startsWith("j:")) return next >= 1 && next <= 30;
        if (key.startsWith("s:")) return next >= 1 && next <= 114;
        return false;
    }

    private static String lastLimitMessage(String key, int dir) {
        boolean surah = key != null && key.startsWith("s:");
        if (dir > 0) return surah ? "ده آخر سورة في المصحف" : "ده آخر جزء في المصحف";
        return surah ? "ده أول سورة في المصحف" : "ده أول جزء في المصحف";
    }
}
