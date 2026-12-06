package com.alkoran.mawaqit;

import android.content.Context;

import org.json.JSONObject;

/** Al-Muyassar, shipped inside the app, read on demand. */
public final class Tafsir {

    private static JSONObject ayat;

    private Tafsir() {}

    public static synchronized String muyassar(Context c, String ayahKey) {
        if (ayat == null) {
            try {
                JSONObject root = new JSONObject(ContentUi.read(c, "content/tafsir-muyassar.json"));
                ayat = root.optJSONObject("ayat");
            } catch (Exception e) {
                ayat = new JSONObject();
            }
        }
        return ayat == null ? "" : ayat.optString(ayahKey, "");
    }

    public static boolean ready() {
        return ayat != null;
    }
}
