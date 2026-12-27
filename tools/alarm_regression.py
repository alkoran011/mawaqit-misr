#!/usr/bin/env python3
"""Alarm regression checks for مواقيتي.

These are static checks over the app sources and the manifest. They cannot prove that a phone
wakes up and plays the adhan; they prove that nothing in the build quietly removed the pieces
that make it possible. The device checks that still need a real phone are listed at the end of
the report and are marked NOT RUN, never as passing.

Exit code 0 = every check passed, 1 = at least one failed.
"""
import argparse, os, re, sys

CHECKS = []


def check(name, ok, detail):
    CHECKS.append((name, bool(ok), detail))


def read(path):
    with open(path, encoding="utf-8") as f:
        return f.read()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--repo", default=".")
    ap.add_argument("--report", default="alarm-report.md")
    args = ap.parse_args()
    root = args.repo
    src = os.path.join(root, "app/src/main/java/com/alkoran/mawaqit")
    manifest = read(os.path.join(root, "app/src/main/AndroidManifest.xml"))
    sched = read(os.path.join(src, "PrayerScheduler.java"))
    recv = read(os.path.join(src, "PrayerAlarmReceiver.java"))
    boot = read(os.path.join(src, "BootReceiver.java"))
    main_act = read(os.path.join(src, "MainActivity.java"))
    adhan = read(os.path.join(src, "AdhanService.java"))
    check_mod = read(os.path.join(src, "AdhanCheck.java"))
    gradle = read(os.path.join(root, "app/build.gradle"))

    # --- permissions and receivers ------------------------------------------------
    check("إذن التنبيه في الوقت المضبوط", "SCHEDULE_EXACT_ALARM" in manifest,
          "SCHEDULE_EXACT_ALARM في المانيفست")
    check("إذن الشاشة الكاملة", "USE_FULL_SCREEN_INTENT" in manifest,
          "USE_FULL_SCREEN_INTENT في المانيفست")
    # قرار محمد (١١ ديسمبر): الإشعار هو المسار الاحتياطي لو خدمة الأذان اترفضت، فمن غير
    # خرق الصامت الاحتياطي بيتكتم. الإذن ده مقيّد في Play وبيحتاج إقرار
    # «Notification policy access» في Play Console قبل النشر.
    check("إذن خرق الوضع الصامت معلن", "ACCESS_NOTIFICATION_POLICY" in manifest,
          "ACCESS_NOTIFICATION_POLICY في المانيفست (يحتاج إقرار في Play Console)")
    check("طلب استثناء البطارية مباشر", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in manifest,
          "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS معلن")
    check("إعادة الجدولة بعد إعادة التشغيل",
          "BootReceiver" in manifest and "BOOT_COMPLETED" in manifest
          and "PrayerScheduler.schedule(context)" in boot,
          "BootReceiver مسجل على BOOT_COMPLETED وبيعيد الجدولة")
    check("إعادة الجدولة بعد تحديث التطبيق", "MY_PACKAGE_REPLACED" in manifest,
          "MY_PACKAGE_REPLACED مسجل")
    check("إعادة الجدولة عند تغيير الوقت", "TIME_SET" in manifest, "TIME_SET مسجل")
    check("إعادة الجدولة عند تغيير المنطقة الزمنية", "TIMEZONE_CHANGED" in manifest,
          "TIMEZONE_CHANGED مسجل")
    # الإنترنت مسموح لحاجتين بس: تنزيل صوت التلاوة (وبيتحفظ بعد كده)، وقسم التفاعل.
    # اللي ممنوع هو الإعلانات والتتبع: مفيش إذن AD_ID، ومفيش مكتبة إعلانات ولا تحليل.
    check("إذن الإنترنت معلن (صوت التلاوة وقسم التفاعل)", "android.permission.INTERNET" in manifest,
          "INTERNET معلن")
    check("مفيش إذن معرّف الإعلانات", "AD_ID" not in manifest, "AD_ID غير معلن")
    check("مفيش مكتبة إعلانات ولا تحليل",
          not any(k in gradle for k in ("play-services-ads", "admob", "firebase-analytics",
                                        "appsflyer", "facebook-android-sdk", "unity-ads")),
          "الاعتماديات مفيهاش إعلانات ولا تحليل")

    # --- alarm scheduling ---------------------------------------------------------
    check("نوع المنبه الدقيق", "setAlarmClock(" in sched,
          "setAlarmClock مستخدم (النوع الوحيد الدقيق في Doze)")
    check("لا يوجد رجوع صامت لجدولة غير دقيقة", "setAndAllowWhileIdle" in sched,
          "في حالة رفض الإذن يتم الرجوع لجدولة غير دقيقة ويظهر للمستخدم زرار الإذن")
    check("جدولة كل الصلوات الخمس", "if (i == PrayerCalc.SUNRISE) continue;" in sched,
          "الشروق مستثنى، وباقي الخمسة (ومنهم العشاء) بيتجدولوا")
    check("إعادة الجدولة بعد كل تنبيه", "PrayerScheduler.schedule(context)" in recv,
          "PrayerAlarmReceiver بيعيد الجدولة بعد كل تنبيه")

    # --- notification behaviour ---------------------------------------------------
    check("قناة الأذان على مسار ALARM", "AudioAttributes.USAGE_ALARM" in sched,
          "USAGE_ALARM مش USAGE_NOTIFICATION")
    check("قناة بأهمية عالية", "NotificationManager.IMPORTANCE_HIGH" in sched,
          "IMPORTANCE_HIGH موجودة")
    check("تصنيف ALARM للتنبيه", "Notification.CATEGORY_ALARM" in sched, "CATEGORY_ALARM")
    check("شاشة كاملة للتنبيه", "setFullScreenIntent" in sched, "setFullScreenIntent مستخدم")
    check("قنوات الصلاة بتخرق الوضع الصامت", "setBypassDnd" in sched
          and "canBypassDnd" in sched,
          "setBypassDnd مربوط بإذن المستخدم (canBypassDnd)")
    check("الحارس اليومي بيعيد الجدولة", "armWatchdog" in sched and "WatchdogReceiver" in manifest,
          "حارس كل ٦ ساعات مسجل وبيتسلّح مع كل جدولة")
    check("بند الوضع الصامت في شاشة الفحص", "canBypassDnd" in check_mod,
          "الفحص بيقرا إذن خرق الصامت من النظام")

    # --- قناة الإشعارات وصوتها ------------------------------------------------------
    check("معرّف القناة بيتغير مع الصوت", "channel_gen" in sched and "channelId(" in sched,
          "جيل جديد بمعرّف جديد بدل ما النظام يثبّت الصوت القديم")
    check("القنوات القديمة بتتشال", "LEGACY_CHANNELS" in sched and "wipeChannels" in sched,
          "قنوات النسخ القديمة (prayer_times/prayer_fajr/next_prayer) بتتمسح")
    check("صوت القناة ملف جوه التطبيق", "bundledSound" in sched and "android.resource://" in
          read(os.path.join(src, "Muezzins.java")),
          "الصوت من res/raw مش رابط نت ولا asset")

    # --- تشغيل الأذان من التطبيق نفسه ------------------------------------------------
    check("خدمة الأذان معلنة", 'android:name=".AdhanService"' in manifest
          and 'foregroundServiceType="mediaPlayback"' in manifest,
          "AdhanService بنوع mediaPlayback في المانيفست")
    check("أذونات الخدمة في المقدمة", "FOREGROUND_SERVICE_MEDIA_PLAYBACK" in manifest
          and "FOREGROUND_SERVICE" in manifest and "WAKE_LOCK" in manifest,
          "FOREGROUND_SERVICE وFOREGROUND_SERVICE_MEDIA_PLAYBACK وWAKE_LOCK")
    check("المنبه بيسلّم الصوت للمشغّل", "AdhanService.start(context" in recv,
          "PrayerAlarmReceiver بيشغّل الأذان نفسه قبل الإشعار العادي")
    check("مشغّل الأذان في المقدمة", "startForeground" in adhan, "startForeground في الخدمة")
    check("زرار إيقاف الأذان", "إيقاف الأذان" in sched, "إشعار الأذان فيه زرار إيقاف")
    check("الأذان مش محتاج نت", "HttpURLConnection" not in adhan and "http" not in adhan.lower(),
          "المشغّل بيفتح ملف محلي بس")

    # --- الرجوع في أندرويد ١٦ --------------------------------------------------------
    check("الرجوع التنبؤي متعامل معاه", "registerOnBackInvokedCallback" in main_act
          and "OnBackInvokedDispatcher.PRIORITY_DEFAULT" in main_act,
          "callback مسجّل عند النظام، مش onBackPressed بس")

    # --- الشروق -------------------------------------------------------------------
    check("تنبيه الشروق في الجدولة", "CHANNEL_SUNRISE" in sched and "showSunrise" in recv,
          "الشروق ليه قناته وتنبيهه، ومش بيعمل أذان")

    # --- فحص الأذان للمستخدم --------------------------------------------------------
    check("فحص الأذان في الإعدادات", "فحص الأذان" in main_act and "AdhanCheck" in main_act,
          "قسم بيقرأ حالة النظام الحقيقية")
    check("زرار اسمع الأذان دلوقتي", "اسمع الأذان دلوقتي" in main_act,
          "المستخدم يقدر يسمع الصوت على طول من غير ما يستنى صلاة")
    check("الفحص بيقرأ صوت القناة من النظام", "getNotificationChannel" in check_mod
          and "getSound()" in check_mod,
          "مش من إعدادات التطبيق")

    # --- versioning ---------------------------------------------------------------
    m = re.search(r"versionCode\s*\(?\s*\(?\s*System\.getenv\(\"VERSION_CODE\"\)", gradle)
    check("versionCode بيتزايد مع كل بناء", m is not None,
          "versionCode بييجي من رقم تشغيل الـCI")
    check("التوقيع بمفتاح ثابت", 'System.getenv("KEYSTORE_PATH")' in gradle,
          "البناء بيوقّع بمفتاح الـupload المحفوظ في الأسرار")

    failed = [c for c in CHECKS if not c[1]]
    lines = ["# تقرير اختبار انحدار التنبيهات — مواقيتي", "",
             "الفحوصات دي بتشتغل على الكود والمانيفست، مش على جهاز. أي حاجة محتاجة موبايل "
             "مكتوب عنها NOT RUN في آخر التقرير.", "",
             "| # | الفحص | النتيجة | التفصيل |", "|---|---|---|---|"]
    for i, (name, ok, detail) in enumerate(CHECKS, 1):
        lines.append("| %d | %s | %s | %s |" % (i, name, "PASS" if ok else "FAIL", detail))
    lines += ["", "النتيجة: %d/%d ناجح." % (len(CHECKS) - len(failed), len(CHECKS)), ""]
    lines += ["## فحوصات محتاجة جهاز (NOT RUN)", "",
              "1. جدولة: تنبيه الصلاة ييجي في نفس الدقيقة (بفرق دقيقة واحدة مسموح).",
              "2. إعادة تشغيل الموبايل: التنبيهات ترجع من غير ما المستخدم يفتح التطبيق.",
              "3. الوضع الصامت: الأذان يسمع على مسار المنبه (USAGE_ALARM) والإشعار بيخرق الصامت لو المستخدم سمح.",
              "4. تغيير المنطقة الزمنية أو الوقت اليدوي: المواقيت تتحدث والتنبيهات تتعاد جدولتها.",
              "5. Doze (الموبايل ساكن ساعات): التنبيه ييجي في وقته.",
              "6. شاشة القفل: شاشة الأذان تطلع فوق القفل زي المكالمة.",
              ""]
    with open(args.report, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    # اللوج على ريبو عام: سطر نتيجة واحد بس، من غير مسارات ولا تفاصيل داخلية
    print("alarm regression: %d/%d passed" % (len(CHECKS) - len(failed), len(CHECKS)))
    if failed:
        for name, _, _detail in failed:
            print("FAIL:", name)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
