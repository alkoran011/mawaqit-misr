package com.alkoran.mawaqit;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * منشورات قسم التفاعل.
 *
 * المرحلة الحالية: التخزين على الجهاز نفسه (بدون سيرفر)، لأن قسم التفاعل محتاج
 * إعداد Firebase (Firestore) قبل ما المنشورات تتبادل بين الناس. الشاشة بتقول
 * ده بوضوح، ومفيش أي زرار بيدّعي إنه بينشر لحد.
 */
public final class PostsRepo {

    private static final String KEY = "posts_json";

    public static final class Post {
        public String id = "";
        public String text = "";
        public long time = 0;
        public boolean reported = false;

        JSONObject toJson() throws Exception {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("text", text);
            o.put("time", time);
            o.put("reported", reported);
            return o;
        }

        static Post from(JSONObject o) {
            Post p = new Post();
            p.id = o.optString("id");
            p.text = o.optString("text");
            p.time = o.optLong("time");
            p.reported = o.optBoolean("reported");
            return p;
        }
    }

    private PostsRepo() {}

    /** النشر بين الناس محتاج إعداد Firebase — لسه مش متفعّل. */
    public static boolean configured() {
        return false;
    }

    public static List<Post> all(Context c) {
        List<Post> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(PrayerScheduler.prefs(c).getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(Post.from(o));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    /** بيضيف منشور؛ بيرجع false لو النص اترفض من الفلتر. */
    public static boolean add(Context c, String text, long now) {
        if (!WordFilter.allowed(text)) return false;
        List<Post> list = all(c);
        Post p = new Post();
        p.id = "p" + now;
        p.text = text.trim();
        p.time = now;
        list.add(0, p);
        save(c, list);
        return true;
    }

    public static void report(Context c, String id) {
        List<Post> list = all(c);
        for (Post p : list) {
            if (p.id.equals(id)) p.reported = true;
        }
        save(c, list);
    }

    public static void remove(Context c, String id) {
        List<Post> list = all(c);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) {
                list.remove(i);
                break;
            }
        }
        save(c, list);
    }

    private static void save(Context c, List<Post> list) {
        JSONArray arr = new JSONArray();
        for (Post p : list) {
            try {
                arr.put(p.toJson());
            } catch (Exception ignored) {
            }
        }
        PrayerScheduler.prefs(c).edit().putString(KEY, arr.toString()).apply();
    }
}
