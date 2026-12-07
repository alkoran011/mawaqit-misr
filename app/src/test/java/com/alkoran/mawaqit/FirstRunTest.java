package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlertDialog;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

/** أول تشغيل: بيسأل مرة واحدة بس على صوت الأذان، والاختيار بيتحفظ. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class FirstRunTest {

    private Activity activity() {
        return Robolectric.buildActivity(Activity.class).setup().get();
    }

    @Test
    public void theFirstRunAsksOnceAboutTheAdhanSound() {
        Activity a = activity();
        assertTrue("لسه ما اتسألش", !FirstRun.asked(a));

        FirstRun.showSoundChoiceIfFirstRun(a);
        assertTrue("السؤال ما اتسجلش", FirstRun.asked(a));

        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("شاشة اختيار الصوت مش ظهرت", d);
        ShadowAlertDialog sad = Shadows.shadowOf(d);
        assertEquals("عنوان الشاشة", "صوت الأذان", sad.getTitle().toString());
        assertEquals("عدد الاختيارات", 3, sad.getItems().length);
    }

    @Test
    public void theChoiceIsSavedAndTheQuestionDoesNotComeBack() {
        Activity a = activity();
        FirstRun.showSoundChoiceIfFirstRun(a);
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(d);
        Shadows.shadowOf(d).clickOnItem(2);
        assertEquals(FirstRun.CHOICE_SILENT, PrayerScheduler.soundName(a));

        int shown = ShadowAlertDialog.getShownDialogs().size();
        FirstRun.showSoundChoiceIfFirstRun(a);
        assertEquals("السؤال رجع تاني", shown, ShadowAlertDialog.getShownDialogs().size());
    }

    @Test
    public void theBundledAdhanIsTheDefaultBeforeTheQuestion() {
        Activity a = activity();
        assertEquals(PrayerScheduler.BUNDLED_SOUND_NAME, PrayerScheduler.soundName(a));
        assertTrue(PrayerScheduler.usingBundledSound(a));
    }
}
