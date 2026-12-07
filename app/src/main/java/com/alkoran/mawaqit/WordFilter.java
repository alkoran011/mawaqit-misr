package com.alkoran.mawaqit;

import java.util.ArrayList;
import java.util.List;

/**
 * فلتر كلمات أولي قبل أي نشر في قسم التفاعل: بيمنع السباب الواضح، واللينكات،
 * وأرقام الموبايل، والتكرار المزعج، والنص الطويل أوي أو الفاضي.
 *
 * ده فلتر أول، مش مراجعة كاملة: النص اللي بيعدّي منه لسه محتاج زرار «إبلاغ»
 * ومراجعة لو صاحب الحساب فعّل الموافقة قبل النشر.
 */
public final class WordFilter {

    /** أقصى طول للمنشور أو الرد. */
    public static final int MAX_LENGTH = 500;

    /** كلمات ممنوعة (جذور شائعة في السباب العربي والإنجليزي). */
    private static final String[] BANNED = {
            "كلب", "كلاب", "حمار", "غبي", "أهبل", "اهبل", "خول", "شرموط", "قحب",
            "زبالة", "حقير", "تافه", "لعنة", "يلعن", "قذر", "وسخ",
            "fuck", "shit", "bitch", "asshole", "bastard", "idiot", "stupid"
    };

    private WordFilter() {}

    /** النص مسموح ينشر؟ لو لأ، reason بيقول السبب بالعربي. */
    public static String reasonToReject(String text) {
        if (text == null) return "مفيش نص";
        String t = text.trim();
        if (t.length() < 2) return "النص قصير أوي";
        if (t.length() > MAX_LENGTH) return "النص أطول من " + Mushaf.arabic(MAX_LENGTH) + " حرف";
        if (hasLink(t)) return "اللينكات ممنوعة";
        if (hasPhone(t)) return "أرقام الموبايل ممنوعة";
        if (hasShouting(t)) return "فيه تكرار حروف زيادة";
        String low = t.toLowerCase();
        for (String word : BANNED) {
            if (low.contains(word.toLowerCase())) return "فيه كلمة ممنوعة";
        }
        return "";
    }

    public static boolean allowed(String text) {
        return reasonToReject(text).isEmpty();
    }

    private static boolean hasLink(String t) {
        String low = t.toLowerCase();
        return low.contains("http://") || low.contains("https://") || low.contains("www.")
                || low.contains(".com") || low.contains(".net") || low.contains("t.me/");
    }

    private static boolean hasPhone(String t) {
        int run = 0;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= '0' && c <= '9') {
                run++;
                if (run >= 9) return true;
            } else if (c == '٠' || c == '١' || c == '٢' || c == '٣' || c == '٤'
                    || c == '٥' || c == '٦' || c == '٧' || c == '٨' || c == '٩') {
                run++;
                if (run >= 9) return true;
            } else if (c == ' ' || c == '-' || c == '+') {
                // المسافات والشرطات بين أرقام الموبايل ما بتقطعش الرقم
                continue;
            } else {
                run = 0;
            }
        }
        return false;
    }

    private static boolean hasShouting(String t) {
        int run = 1;
        for (int i = 1; i < t.length(); i++) {
            if (t.charAt(i) == t.charAt(i - 1)) {
                run++;
                if (run >= 9) return true;
            } else {
                run = 1;
            }
        }
        return false;
    }

    /** الكلمات الممنوعة (للاختبار وللعرض في شاشة «عن التطبيق» لو احتاجنا). */
    public static List<String> bannedWords() {
        List<String> out = new ArrayList<>();
        for (String w : BANNED) out.add(w);
        return out;
    }
}
