package com.alkoran.mawaqit;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * الخلفيات: تدرجات وألوان من هوية التطبيق بس، من غير أي صور ولا أشكال دينية.
 * اختيار خلفية بيحفظها ويطبّقها على كل الشاشات.
 */
public final class WallpapersScreen {

    private WallpapersScreen() {}

    public static View create(final Activity a) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 6));
        head.addView(Ui.text(a, "الخلفيات", 22, Ui.GOLD, Ui.display(a)));
        TextView sub = Ui.text(a, "تدرجات من ألوان التطبيق — من غير صور", 11, Ui.MUTED, Ui.body(a));
        sub.setPadding(0, Ui.dp(a, 4), 0, 0);
        head.addView(sub);
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 72));

        LinearLayout row = null;
        for (int i = 1; i < Ui.WALLPAPERS.length; i++) {
            if ((i - 1) % 2 == 0) {
                row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                Ui.rtl(row);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = Ui.dp(a, 10);
                body.addView(row, rlp);
            }
            final int index = i;
            int[] pair = Ui.WALLPAPERS[i];

            LinearLayout tile = new LinearLayout(a);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setPadding(Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8));
            tile.setBackground(Ui.rounded(a, Ui.CARD, 18,
                    Ui.wallpaper == i ? Ui.GOLD : Ui.BORDER, Ui.wallpaper == i ? 2 : 1));

            View preview = new View(a);
            preview.setBackground(new ThemeBg(pair[0], pair[1], true, Ui.GOLD_DEEP, 0.06f,
                    a.getResources().getDisplayMetrics().density * 64f));
            tile.addView(preview, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 96)));

            TextView name = Ui.text(a, Ui.WALLPAPER_NAMES[i - 1], 12,
                    Ui.wallpaper == i ? Ui.GOLD : Ui.TEXT, Ui.body(a));
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, Ui.dp(a, 8), 0, 0);
            tile.addView(name);

            tile.setOnClickListener(v -> {
                Ui.applyWallpaper(a, index);
                if (a instanceof MainActivity) ((MainActivity) a).recreate();
            });

            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tlp.setMarginStart((i - 1) % 2 == 0 ? 0 : Ui.dp(a, 10));
            row.addView(tile, tlp);
        }

        TextView note = Ui.text(a, "الخلفيات دي ألوان التطبيق نفسها، مفيش صور من النت ولا صور دينية",
                10, Ui.MUTED, Ui.body(a));
        note.setPadding(0, Ui.dp(a, 8), 0, 0);
        body.addView(note);

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }
}
