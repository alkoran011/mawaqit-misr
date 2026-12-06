# مواقيت الصلاة — Mawaqit Misr

An offline Android app and web page for prayer times in Egypt, computed on the
device with the Egyptian General Authority of Survey method (Fajr 19.5°, Isha 17.5°).

- `app/` — Android app, Java, no third-party libraries, no INTERNET permission.
- `docs/` — the web version, published with GitHub Pages.
- `.github/workflows/build.yml` — builds the APK on GitHub Actions and attaches it to a release.

The times are verified against the Aladhan API (method 5) for Cairo, Alexandria
and Aswan; every value is within one minute.
