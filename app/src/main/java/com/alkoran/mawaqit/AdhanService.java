package com.alkoran.mawaqit;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/**
 * بيشغّل الأذان بنفسه بدل ما يسيب صوت التنبيه للنظام.
 *
 * ليه؟ لأن صوت قناة الإشعارات بيتقفل عند النظام أول مرة تتخلق القناة وبعدها مبيتغيّرش،
 * وكمان ناس كتير بتلاقي صوت التنبيه قصير أو مكتوم على أجهزة معيّنة. هنا إحنا اللي
 * بنفتح الملف ونشغّله على مسار المنبه، والأذان بيكمّل لآخره، وفيه زرار «إيقاف».
 */
public class AdhanService extends Service {

    public static final String ACTION_START = "com.alkoran.mawaqit.action.ADHAN_START";
    public static final String ACTION_STOP = "com.alkoran.mawaqit.action.ADHAN_STOP";
    public static final String EXTRA_INDEX = "prayer";
    public static final String EXTRA_PRE = "pre";
    public static final String EXTRA_PRE_MIN = "pre_min";
    public static final String EXTRA_PREVIEW = "preview";
    public static final int NOTIF_ID = 600;
    /** سقف أمان: لو الملف أطول من كده بنقف، عشان الخدمة ما تفضلش شغالة بالغلط. */
    private static final long MAX_MS = 10 * 60 * 1000L;

    private static volatile boolean running = false;

    private MediaPlayer player;
    private PowerManager.WakeLock wake;
    private AudioManager audio;
    private Object focusRequest;
    private int prayerIndex = -1;
    private boolean preview = false;

    /** true لما الأذان يبقى شغّال دلوقتي — بتتقرأ من الاختبارات ومن شاشة الفحص. */
    public static boolean isRunning() {
        return running;
    }

    /**
     * بيطلب من النظام يشغّل الخدمة. بيرجع false لو النظام رفض (مثلاً أندرويد ١٢+ وهو في الخلفية
     * والمنبه مش دقيق)، وساعتها صاحب النداء لازم ينشر إشعار عادي بالصوت.
     */
    public static boolean start(Context ctx, int index, boolean pre, int preMin, boolean preview) {
        Intent i = new Intent(ctx, AdhanService.class)
                .setAction(ACTION_START)
                .putExtra(EXTRA_INDEX, index)
                .putExtra(EXTRA_PRE, pre)
                .putExtra(EXTRA_PRE_MIN, preMin)
                .putExtra(EXTRA_PREVIEW, preview);
        try {
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i);
            else ctx.startService(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void stop(Context ctx) {
        try {
            ctx.startService(new Intent(ctx, AdhanService.class).setAction(ACTION_STOP));
        } catch (Exception ignored) {
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        prayerIndex = intent == null ? -1 : intent.getIntExtra(EXTRA_INDEX, -1);
        preview = intent != null && intent.getBooleanExtra(EXTRA_PREVIEW, false);
        boolean pre = intent != null && intent.getBooleanExtra(EXTRA_PRE, false);
        int preMin = intent == null ? 0 : intent.getIntExtra(EXTRA_PRE_MIN, 0);

        // الخدمة لازم تبقى في المقدمة في أول ثانية، وإلا النظام بيقفلها
        Notification note = buildNotification(pre, preMin);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, note, ServiceInfo.MEDIA_PLAYBACK);
            } else {
                startForeground(NOTIF_ID, note);
            }
        } catch (Exception e) {
            // النظام رفض يشغّل الخدمة في المقدمة: منسيبش المستخدم ساكت، بننشر الإشعار بصوته
            running = false;
            PrayerScheduler.noteAdhan(this, "service-refused");
            if (!preview) PrayerScheduler.showNow(this, Math.max(0, prayerIndex), pre, preMin);
            stopSelf();
            return START_NOT_STICKY;
        }
        running = true;
        PrayerScheduler.noteAdhan(this, "playing");

        Uri sound = PrayerScheduler.soundUriFor(this);
        if (sound == null) {
            // المستخدم اختار «بدون صوت»: بنسيب الإشعار من غير صوت زي ما طلب
            running = false;
            stopSelf();
            if (!preview) PrayerScheduler.showNow(this, Math.max(0, prayerIndex), pre, preMin);
            return START_NOT_STICKY;
        }
        if (!play(sound, pre, preMin)) {
            // الصوت مشتغلش: بننشر إشعار بالصوت العادي عشان مايفضلش ساكت
            running = false;
            PrayerScheduler.noteAdhan(this, "player-failed");
            stopSelf();
            if (!preview) PrayerScheduler.showNow(this, Math.max(0, prayerIndex), pre, preMin);
            return START_NOT_STICKY;
        }
        return START_NOT_STICKY;
    }

    private Notification buildNotification(boolean pre, int preMin) {
        int index = Math.max(0, Math.min(5, prayerIndex));
        return PrayerScheduler.adhanNotification(this, index, pre, preMin, preview);
    }

    private boolean play(Uri sound, boolean pre, int preMin) {
        try {
            acquireWake();
            acquireFocus();
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setDataSource(this, sound);
            player.setOnCompletionListener(mp -> stopSelf());
            player.setOnErrorListener((mp, what, extra) -> {
                fallback(pre, preMin);
                return true;
            });
            player.prepare();
            player.start();
            if (player.getDuration() > MAX_MS) {
                // مفيش ملف أذان أطول من عشر دقايق، بس لو حصل بنقف في الوقت المحدد
                new android.os.Handler(getMainLooper()).postDelayed(this::stopSelf, MAX_MS);
            }
            return true;
        } catch (Exception e) {
            releasePlayer();
            return false;
        }
    }

    private void fallback(boolean pre, int preMin) {
        running = false;
        if (!preview) PrayerScheduler.showNow(this, Math.max(0, prayerIndex), pre, preMin);
        stopSelf();
    }

    private void acquireWake() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm == null) return;
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mawaqit:adhan");
            wake.setReferenceCounted(false);
            wake.acquire(MAX_MS + 60000L);
        } catch (Exception ignored) {
        }
    }

    private void acquireFocus() {
        try {
            audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (audio == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                AudioFocusRequest req = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setWillPauseWhenDucked(false)
                        .build();
                focusRequest = req;
                audio.requestAudioFocus(req);
            } else {
                audio.requestAudioFocus(null, AudioManager.STREAM_ALARM,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
            }
        } catch (Exception ignored) {
        }
    }

    private void releaseFocus() {
        try {
            if (audio == null) return;
            if (Build.VERSION.SDK_INT >= 26 && focusRequest instanceof AudioFocusRequest) {
                audio.abandonAudioFocusRequest((AudioFocusRequest) focusRequest);
            } else {
                audio.abandonAudioFocus(null);
            }
        } catch (Exception ignored) {
        }
        focusRequest = null;
        audio = null;
    }

    private void releasePlayer() {
        try {
            if (player != null) {
                if (player.isPlaying()) player.stop();
                player.release();
            }
        } catch (Exception ignored) {
        }
        player = null;
    }

    @Override
    public void onDestroy() {
        running = false;
        releasePlayer();
        releaseFocus();
        try {
            if (wake != null && wake.isHeld()) wake.release();
        } catch (Exception ignored) {
        }
        wake = null;
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIF_ID);
        } catch (Exception ignored) {
        }
        super.onDestroy();
    }

    /** أنواع الخدمة في المقدمة من أندرويد ١٠ بتحتاج النوع في startForeground. */
    private static final class ServiceInfo {
        static final int MEDIA_PLAYBACK = 2;
    }
}
