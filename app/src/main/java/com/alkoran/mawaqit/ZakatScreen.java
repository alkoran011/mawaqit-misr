package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.SharedPreferences;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Zakat calculator: everything offline, the last calculation kept. */
public final class ZakatScreen {

    private ZakatScreen() {}

    private static SharedPreferences p(Activity a) {
        return PrayerScheduler.prefs(a);
    }

    private static double num(String s) {
        if (s == null) return 0;
        StringBuilder sb = new StringBuilder();
        for (char ch : s.trim().toCharArray()) {
            if (ch >= '٠' && ch <= '٩') sb.append((char) ('0' + (ch - '٠')));
            else if (ch >= '۰' && ch <= '۹') sb.append((char) ('0' + (ch - '۰')));
            else sb.append(ch);
        }
        String t = sb.toString().replace(",", "").replace("٬", "").replace(" ", "");
        if (t.isEmpty() || t.equals(".")) return 0;
        try {
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String money(double v) {
        if (v == Math.rint(v)) return Ui.arabicDigits(String.format(Locale.US, "%,.0f", v));
        return Ui.arabicDigits(String.format(Locale.US, "%,.2f", v));
    }

    private static EditText field(Activity a, String hint, String value) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(15);
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.MUTED);
        e.setTypeface(Ui.numbers(a));
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setBackground(Ui.rounded(a, Ui.CARD_ALT, 12, Ui.BORDER, 1));
        e.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        e.setGravity(Gravity.RIGHT);
        e.setTextDirection(View.TEXT_DIRECTION_RTL);
        return e;
    }

    private static TextView label(Activity a, String s) {
        TextView t = Ui.text(a, s, 12, Ui.MUTED, Ui.body(a));
        t.setGravity(Gravity.RIGHT);
        t.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 4));
        return t;
    }

    public static View create(final Activity a) {
        final SharedPreferences prefs = p(a);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);

        // ---- header
        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 16), Ui.dp(a, 6));
        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
        back.setOnClickListener(v -> {
            if (a instanceof MainActivity) ((MainActivity) a).goBack();
        });
        top.addView(back);
        TextView title = Ui.text(a, "حاسبة الزكاة", 21, Ui.GOLD, Ui.display(a));
        title.setPadding(Ui.dp(a, 8), 0, 0, 0);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(top);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 24));

        // ---- nisab
        LinearLayout nisabCard = Ui.card(a, false);
        nisabCard.addView(Ui.text(a, "النصاب", 15, Ui.GOLD, Ui.display(a)));
        TextView nisabNote = Ui.text(a, "النصاب حد أدنى للمال. اختَر بالأقل لمصلحة الفقير: ٨٥ جرام ذهب أو ٥٩٥ جرام فضة.",
                12, Ui.MUTED, Ui.body(a));
        nisabNote.setGravity(Gravity.RIGHT);
        nisabNote.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
        nisabCard.addView(nisabNote);

        final boolean[] byGold = {prefs.getBoolean("zk_nisab_gold", false)};
        LinearLayout choice = new LinearLayout(a);
        choice.setOrientation(LinearLayout.HORIZONTAL);
        final TextView goldBtn = Ui.text(a, "بالذهب ٨٥ جم", 13, Ui.TEXT, Ui.body(a));
        final TextView silverBtn = Ui.text(a, "بالفضة ٥٩٥ جم", 13, Ui.TEXT, Ui.body(a));
        for (TextView b : new TextView[]{goldBtn, silverBtn}) {
            b.setGravity(Gravity.CENTER);
            b.setPadding(Ui.dp(a, 10), Ui.dp(a, 9), Ui.dp(a, 10), Ui.dp(a, 9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
            choice.addView(b, lp);
        }
        nisabCard.addView(choice);
        body.addView(nisabCard, Ui.cardLp(a, 10));

        // ---- prices
        LinearLayout priceCard = Ui.card(a, false);
        priceCard.addView(Ui.text(a, "أسعار المعدن", 15, Ui.GOLD, Ui.display(a)));
        final String today = new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date());
        TextView priceNote = Ui.text(a, "إنت اللي تكتب السعر، والتاريخ المسجّل هو " + today
                + ". مفيش سعر ثابت محفوظ جوه التطبيق.", 12, Ui.MUTED, Ui.body(a));
        priceNote.setGravity(Gravity.RIGHT);
        priceNote.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
        priceCard.addView(priceNote);

        priceCard.addView(label(a, "سعر جرام الذهب عيار ٢٤ (بالجنيه)"));
        final EditText goldPrice = field(a, "مثال ٣٠٠٠", prefs.getString("zk_price_gold", ""));
        priceCard.addView(goldPrice);
        priceCard.addView(label(a, "سعر جرام الفضة (بالجنيه)"));
        final EditText silverPrice = field(a, "مثال ٣٥", prefs.getString("zk_price_silver", ""));
        priceCard.addView(silverPrice);
        body.addView(priceCard, Ui.cardLp(a, 10));

        // ---- assets
        LinearLayout money = Ui.card(a, false);
        money.addView(Ui.text(a, "اللي عندك", 15, Ui.GOLD, Ui.display(a)));

        money.addView(label(a, "نقد ومدخرات"));
        final EditText cash = field(a, "٠", prefs.getString("zk_cash", ""));
        money.addView(cash);

        money.addView(label(a, "ذهب (جرام)"));
        LinearLayout goldRow = new LinearLayout(a);
        goldRow.setOrientation(LinearLayout.HORIZONTAL);
        final EditText goldG = field(a, "٠", prefs.getString("zk_gold_g", ""));
        goldRow.addView(goldG, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2f));
        final int[] karat = {prefs.getInt("zk_karat", 21)};
        final TextView karatBtn = Ui.text(a, "", 14, Ui.GOLD, Ui.numbers(a));
        karatBtn.setGravity(Gravity.CENTER);
        karatBtn.setBackground(Ui.rounded(a, Ui.CARD_ALT, 12, Ui.BORDER, 1));
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        klp.setMargins(Ui.dp(a, 8), 0, 0, 0);
        goldRow.addView(karatBtn, klp);
        money.addView(goldRow);

        money.addView(label(a, "فضة (جرام)"));
        final EditText silverG = field(a, "٠", prefs.getString("zk_silver_g", ""));
        money.addView(silverG);

        money.addView(label(a, "أسهم وصناديق"));
        final EditText stocks = field(a, "٠", prefs.getString("zk_stocks", ""));
        money.addView(stocks);

        money.addView(label(a, "عروض تجارة (قيمة البضاعة)"));
        final EditText goods = field(a, "٠", prefs.getString("zk_goods", ""));
        money.addView(goods);

        money.addView(label(a, "فلوس ليك عند الناس"));
        final EditText receivables = field(a, "٠", prefs.getString("zk_recv", ""));
        money.addView(receivables);
        body.addView(money, Ui.cardLp(a, 10));

        // ---- hawl
        LinearLayout hawlCard = Ui.card(a, false);
        final boolean[] hawl = {prefs.getBoolean("zk_hawl", false)};
        final TextView hawlBox = Ui.text(a, "", 14, Ui.TEXT, Ui.body(a));
        hawlBox.setGravity(Gravity.RIGHT);
        hawlCard.addView(hawlBox);
        TextView hawlNote = Ui.text(a, "الزكاة بتحل بعد ما يمرّ على المال حول قمري وهو فوق النصاب.",
                12, Ui.MUTED, Ui.body(a));
        hawlNote.setGravity(Gravity.RIGHT);
        hawlNote.setPadding(0, Ui.dp(a, 6), 0, 0);
        hawlCard.addView(hawlNote);
        body.addView(hawlCard, Ui.cardLp(a, 10));

        // ---- result
        LinearLayout result = Ui.card(a, true);
        final TextView resultTitle = Ui.text(a, "", 16, Ui.GOLD, Ui.display(a));
        final TextView resultBody = Ui.text(a, "", 13, Ui.TEXT, Ui.body(a));
        resultBody.setGravity(Gravity.RIGHT);
        resultBody.setLineSpacing(Ui.dp(a, 4), 1f);
        resultBody.setPadding(0, Ui.dp(a, 8), 0, 0);
        result.addView(resultTitle);
        result.addView(resultBody);
        body.addView(result, Ui.cardLp(a, 10));

        TextView warn = Ui.text(a, "حاسبة تقديرية. لو المال كبير أو مختلط (تجارة، شركاء، ديون) راجع عالم أو محاسب.",
                11.5f, Ui.GOLD_DEEP, Ui.body(a));
        warn.setGravity(Gravity.RIGHT);
        warn.setPadding(Ui.dp(a, 4), 0, Ui.dp(a, 4), Ui.dp(a, 10));
        body.addView(warn);

        TextView calc = Ui.text(a, "احسب", 18, Ui.BG, Ui.display(a));
        calc.setGravity(Gravity.CENTER);
        calc.setBackground(Ui.rounded(a, Ui.GOLD, 22));
        body.addView(calc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54)));

        // ---- behaviour
        final Runnable[] paintNisab = new Runnable[1];
        paintNisab[0] = () -> {
            goldBtn.setBackground(Ui.rounded(a, byGold[0] ? Ui.CARD_ALT : Ui.CARD, 14,
                    byGold[0] ? Ui.GOLD_DEEP : Ui.BORDER, 1));
            goldBtn.setTextColor(byGold[0] ? Ui.GOLD : Ui.MUTED);
            silverBtn.setBackground(Ui.rounded(a, byGold[0] ? Ui.CARD : Ui.CARD_ALT, 14,
                    byGold[0] ? Ui.BORDER : Ui.GOLD_DEEP, 1));
            silverBtn.setTextColor(byGold[0] ? Ui.MUTED : Ui.GOLD);
        };
        final Runnable[] paintKarat = new Runnable[1];
        paintKarat[0] = () -> karatBtn.setText(Ui.arabicDigits("عيار " + karat[0]));
        final Runnable[] paintHawl = new Runnable[1];
        paintHawl[0] = () -> {
            hawlBox.setText(hawl[0] ? "☑ مرّ عليه حول" : "☐ هل مرّ عليه حول؟");
            hawlBox.setTextColor(hawl[0] ? Ui.GOLD : Ui.TEXT);
        };

        goldBtn.setOnClickListener(v -> { byGold[0] = true; prefs.edit().putBoolean("zk_nisab_gold", true).apply(); paintNisab[0].run(); });
        silverBtn.setOnClickListener(v -> { byGold[0] = false; prefs.edit().putBoolean("zk_nisab_gold", false).apply(); paintNisab[0].run(); });
        karatBtn.setOnClickListener(v -> {
            int[] all = {24, 22, 21, 18};
            int idx = 0;
            for (int i = 0; i < all.length; i++) if (all[i] == karat[0]) idx = i;
            karat[0] = all[(idx + 1) % all.length];
            prefs.edit().putInt("zk_karat", karat[0]).apply();
            paintKarat[0].run();
        });
        hawlBox.setOnClickListener(v -> {
            hawl[0] = !hawl[0];
            prefs.edit().putBoolean("zk_hawl", hawl[0]).apply();
            paintHawl[0].run();
        });

        final Runnable save = () -> prefs.edit()
                .putString("zk_cash", cash.getText().toString())
                .putString("zk_gold_g", goldG.getText().toString())
                .putString("zk_silver_g", silverG.getText().toString())
                .putString("zk_stocks", stocks.getText().toString())
                .putString("zk_goods", goods.getText().toString())
                .putString("zk_recv", receivables.getText().toString())
                .putString("zk_price_gold", goldPrice.getText().toString())
                .putString("zk_price_silver", silverPrice.getText().toString())
                .putString("zk_price_date", today)
                .apply();

        final Runnable[] calculate = new Runnable[1];
        calculate[0] = () -> {
            save.run();
            double goldGram = num(goldPrice.getText().toString());
            double silverGram = num(silverPrice.getText().toString());
            double goldV = Zakat.goldValue(num(goldG.getText().toString()), karat[0], goldGram);
            double silverV = Zakat.silverValue(num(silverG.getText().toString()), silverGram);
            double cashV = num(cash.getText().toString());
            double stocksV = num(stocks.getText().toString());
            double goodsV = num(goods.getText().toString());
            double recvV = num(receivables.getText().toString());
            double total = Zakat.total(cashV, goldV, silverV, stocksV, goodsV, recvV);
            double nisab = Zakat.nisab(byGold[0], goldGram, silverGram);
            double due = Zakat.due(total, nisab, hawl[0]);

            prefs.edit().putString("zk_last_total", money(total))
                    .putString("zk_last_due", money(due))
                    .putString("zk_last_nisab", money(nisab)).apply();

            StringBuilder sb = new StringBuilder();
            sb.append("النقد والمدخرات: ").append(money(cashV)).append('\n');
            sb.append("الذهب (").append(karat[0]).append(" عيار): ").append(money(goldV)).append('\n');
            sb.append("الفضة: ").append(money(silverV)).append('\n');
            sb.append("أسهم وصناديق: ").append(money(stocksV)).append('\n');
            sb.append("عروض تجارة: ").append(money(goodsV)).append('\n');
            sb.append("مستحقات ليك: ").append(money(recvV)).append('\n');
            sb.append("— المجموع: ").append(money(total)).append('\n');
            if (nisab <= 0) {
                sb.append("— النصاب: اكتب سعر المعدن الأول عشان أعرف أحسبه.");
            } else {
                sb.append("— النصاب (").append(byGold[0] ? "٨٥ جم ذهب" : "٥٩٥ جم فضة").append("): ")
                        .append(money(nisab)).append('\n');
                if (!Zakat.reachedNisab(total, nisab)) {
                    sb.append("— المال أقل من النصاب، فمفيش زكاة عليه دلوقتي.");
                } else if (!hawl[0]) {
                    sb.append("— المال وصل النصاب، بس لسه ما مرّش عليه حول. ");
                    sb.append("الزكاة = ").append(money(total)).append(" × ٢.٥٪ = ").append(money(total * Zakat.RATE));
                    sb.append(" (تتحل بعد الحول).");
                } else {
                    sb.append("— الزكاة = ").append(money(total)).append(" × ٢.٥٪ = ").append(money(due));
                }
            }
            sb.append("\n— السعر بتاريخ: ").append(today);
            resultTitle.setText(Ui.arabicDigits("الزكاة المستحقة: " + money(due)));
            resultBody.setText(Ui.arabicDigits(sb.toString()));
        };

        calc.setOnClickListener(v -> calculate[0].run());

        paintNisab[0].run();
        paintKarat[0].run();
        paintHawl[0].run();

        // show the last calculation straight away
        String lastDue = prefs.getString("zk_last_due", null);
        if (lastDue != null) {
            resultTitle.setText("الزكاة المستحقة: " + lastDue);
            resultBody.setText("آخر حساب محفوظ — المجموع " + prefs.getString("zk_last_total", "")
                    + " والنصاب " + prefs.getString("zk_last_nisab", "")
                    + "\nاضغط «احسب» لتحديثه بالأرقام الحالية.");
        }

        // ---- أصل القاعدة: النص اللي القاعدة الحسابية مبنية عليه، منقول حرفيًا
        LinearLayout srcCard = Ui.card(a, false);
        srcCard.addView(Ui.text(a, "أصل القاعدة", 15, Ui.GOLD, Ui.display(a)));
        try {
            final org.json.JSONObject zs = new org.json.JSONObject(
                    ContentUi.read(a, "content/zakat-source.json"));
            org.json.JSONArray qs = zs.optJSONArray("quotes");
            for (int i = 0; qs != null && i < qs.length(); i++) {
                org.json.JSONObject q = qs.optJSONObject(i);
                if (q == null) continue;
                TextView head = Ui.text(a, q.optString("head"), 12, Ui.GOLD_DEEP, Ui.body(a));
                head.setPadding(0, Ui.dp(a, 8), 0, 0);
                srcCard.addView(head);
                TextView quote = Ui.text(a, "«" + q.optString("text") + "»", 12, Ui.TEXT, Ui.body(a));
                quote.setGravity(Gravity.RIGHT);
                quote.setLineSpacing(Ui.dp(a, 3), 1f);
                quote.setPadding(0, Ui.dp(a, 2), 0, 0);
                srcCard.addView(quote);
            }
            TextView srcNote = Ui.text(a, zs.optString("note"), 11.5f, Ui.MUTED, Ui.body(a));
            srcNote.setGravity(Gravity.RIGHT);
            srcNote.setLineSpacing(Ui.dp(a, 3), 1f);
            srcNote.setPadding(0, Ui.dp(a, 10), 0, 0);
            srcCard.addView(srcNote);
            org.json.JSONObject src = zs.optJSONObject("source");
            if (src != null) {
                TextView line = Ui.text(a, src.optString("name") + " — " + src.optString("section")
                        + "\n" + src.optString("licence"), 11, Ui.MUTED, Ui.body(a));
                line.setGravity(Gravity.RIGHT);
                line.setLineSpacing(Ui.dp(a, 2), 1f);
                line.setPadding(0, Ui.dp(a, 10), 0, 0);
                srcCard.addView(line);
                final String url = src.optString("url");
                TextView open = Ui.text(a, "افتح المصدر", 12, Ui.GOLD, Ui.body(a));
                open.setGravity(Gravity.CENTER);
                open.setPadding(0, Ui.dp(a, 10), 0, 0);
                open.setOnClickListener(v -> {
                    try {
                        android.content.Intent it = new android.content.Intent(
                                android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url));
                        it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                        a.startActivity(it);
                    } catch (Exception e) {
                        android.widget.Toast.makeText(a, "مش قادر أفتح المتصفح من هنا",
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                });
                srcCard.addView(open);
            }
        } catch (Exception e) {
            srcCard.addView(Ui.text(a, "النص مش متاح", 12, Ui.MUTED, Ui.body(a)));
        }
        body.addView(srcCard, Ui.cardLp(a, 10));

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }
}
