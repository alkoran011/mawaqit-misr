package com.alkoran.mawaqit;

import java.util.ArrayList;
import java.util.List;

/**
 * حدود القراءة: المكان الوحيد اللي بيقرر أي كلمة وأي عنوان سورة بيدخل في النطاق.
 * الرسم (MushafView) والفحص (ReaderFullAuditTest) بيستخدموا نفس الدوال دي، عشان
 * اللي بيتفحص هو اللي بيترسم بالظبط.
 */
final class ReaderClip {

    /** النطاق: من (سورة، آية) لـ(سورة، آية). 0 = مفيش حدود. */
    final int fromSurah, fromAyah, toSurah, toAyah;

    private ReaderClip(int fromSurah, int fromAyah, int toSurah, int toAyah) {
        this.fromSurah = fromSurah;
        this.fromAyah = fromAyah;
        this.toSurah = toSurah;
        this.toAyah = toAyah;
    }

    static ReaderClip none() {
        return new ReaderClip(0, 0, 0, 0);
    }

    static ReaderClip of(int fromSurah, int fromAyah, int toSurah, int toAyah) {
        if (fromSurah <= 0 || toSurah <= 0) return none();
        return new ReaderClip(fromSurah, Math.max(0, fromAyah), toSurah, Math.max(0, toAyah));
    }

    boolean active() {
        return fromSurah > 0 && toSurah > 0;
    }

    /** هل الآية جوه النطاق؟ */
    boolean inScope(String ayah) {
        if (!active()) return true;
        if (ayah == null) return false;
        int c = ayah.indexOf(':');
        if (c <= 0) return false;
        int s, y;
        try {
            s = Integer.parseInt(ayah.substring(0, c).trim());
            y = Integer.parseInt(ayah.substring(c + 1).trim());
        } catch (NumberFormatException e) {
            return true;
        }
        boolean afterStart = s > fromSurah || (s == fromSurah && y >= fromAyah);
        boolean beforeEnd = s < toSurah || (s == toSurah && y <= toAyah);
        return afterStart && beforeEnd;
    }

    /** كلمات السطر اللي بتترسم فعلًا في النطاق، بالترتيب. */
    List<Mushaf.Word> keptWords(Mushaf.Line line) {
        List<Mushaf.Word> out = new ArrayList<>();
        if (line == null || line.words == null) return out;
        for (Mushaf.Word w : line.words) {
            if (inScope(w.ayah)) out.add(w);
        }
        return out;
    }

    /** عنوان/بسملة السورة بتاعة النطاق: بنسيبهم بس لو النطاق بيبدأ من أول السورة. */
    boolean keepHead() {
        return active() && fromAyah == 1 && toSurah == fromSurah;
    }

    /** فيه بعد السطر ده (في نفس الصفحة) كلمة داخلة في النطاق؟ */
    boolean headHasContent(Mushaf.Page page, int index) {
        if (page == null) return false;
        for (int i = index + 1; i < page.lines.size(); i++) {
            Mushaf.Line ln = page.lines.get(i);
            if (ln.title != null || ln.bismillah != null) continue;
            if (!keptWords(ln).isEmpty()) return true;
            return false;
        }
        return false;
    }
}
