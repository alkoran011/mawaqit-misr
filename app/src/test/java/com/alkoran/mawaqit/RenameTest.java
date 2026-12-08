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

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void theVisibleNameIsMasabihiEverywhere() {
        Activity a = activity();
        assertEquals("اسم اللابل تحت الأيقونة", "مصابيحي", a.getString(R.string.app_name));
        assertTrue("جملة «عن التطبيق» لسه بالاسم القديم", AboutScreen.T_FREE.startsWith("مصابيحي"));
        assertTrue("جملة الاسم مش موجودة", AboutScreen.T_NAME.contains("مصابيحي"));
        assertTrue("الآية مش مذكورة", AboutScreen.T_NAME.contains("بِمَصَٰبِيحَ"));
        assertTrue("مرجع الآية مش مذكور", AboutScreen.T_NAME.contains("فصلت"));
        assertFalse("لسه فيه الاسم القديم", AboutScreen.T_FREE.contains("مواقيتي"));
    }
}
