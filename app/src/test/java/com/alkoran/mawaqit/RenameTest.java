package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** اسم التطبيق الظاهر «مصابيحي» في كل مكان، والاسم القديم ما يفضلش في أي نص للمستخدم. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RenameTest {

    /** الآية كما هي حرفيًا في quran.json (فصلت ١٢). */
    static final String AYAH_PART = "وَزَيَّنَّا ٱلسَّمَآءَ ٱلدُّنْيَا بِمَصَـٰبِيحَ";

    @Test
    public void theVisibleNameIsMasabihiEverywhere() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals("اسم اللابل تحت الأيقونة", "مصابيحي", a.getString(R.string.app_name));
        assertTrue("جملة عن التطبيق لسه بالاسم القديم", AboutScreen.T_FREE.startsWith("مصابيحي"));
        assertTrue("سطر معنى الاسم مش موجود", AboutScreen.T_NAME.contains("مصابيحي"));
        assertTrue("الآية مش منقولة حرفيًا من quran.json", AboutScreen.T_NAME.contains(AYAH_PART));
        assertTrue("مرجع الآية مش مذكور", AboutScreen.T_NAME.contains("سورة فصلت"));
        assertFalse("لسه فيه الاسم القديم", AboutScreen.T_FREE.contains("مواقيتي"));
    }
}
