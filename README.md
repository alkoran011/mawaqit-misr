# مواقيت الصلاة — Mawaqit Misr

An offline Android app and web page for prayer times in Egypt, computed on the
device with the Egyptian General Authority of Survey method (Fajr 19.5°, Isha 17.5°).

- `app/` — Android app, Java, no third-party libraries. It declares the INTERNET
  permission only for the optional recitation audio and the community posts section;
  prayer times, the mushaf and adhkar are read from files inside the APK and work offline.
- `docs/` — the web version (installable PWA), published with GitHub Pages: prayer times,
  qibla, the full 604-page mushaf and adhkar, all computed/read on the device and cached
  by a service worker so they work offline after the first visit. The web version has no
  adhan audio (browsers on iOS do not allow it); the phone app is where the adhan plays.
- `.github/workflows/build.yml` — builds the APK on GitHub Actions and attaches it to a release.

The times are verified against the Aladhan API (method 5) for Cairo, Alexandria
and Aswan; every value is within one minute.

## Notifications and widget (v1.1)

- One alarm per prayer, scheduled three days ahead with `AlarmManager`; exact when
  the system allows exact alarms, otherwise the closest inexact time.
- The notification permission is asked when the user switches alerts on, not at
  first launch. Each prayer can be switched off separately.
- The alert uses the phone's own notification sound, vibration off. No recorded
  adhan ships with the app.
- A home-screen widget shows the next prayer and its time.
- Alarms are re-armed after a reboot, a clock change or a timezone change.
