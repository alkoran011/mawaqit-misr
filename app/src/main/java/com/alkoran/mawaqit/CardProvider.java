package com.alkoran.mawaqit;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * بيشارك صورة الدعاء من غير أي صلاحية تخزين: الصورة بتتكتب في كاش التطبيق،
 * والتطبيقات التانية بتقراها من هنا بإذن مؤقت للقراءة بس.
 */
public final class CardProvider extends ContentProvider {

    public static final String AUTHORITY = "com.alkoran.mawaqit.cards";

    static File dir(Context c) {
        File d = new File(c.getCacheDir(), "cards");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** رابط محتوى لملف في مجلد الكاش، بعد ما الملف يتكتب. */
    public static Uri uriFor(String name) {
        return Uri.parse("content://" + AUTHORITY + "/" + name);
    }

    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        Context c = getContext();
        if (c == null || uri.getLastPathSegment() == null) throw new FileNotFoundException();
        File f = new File(dir(c), uri.getLastPathSegment());
        if (!f.exists()) throw new FileNotFoundException(f.getAbsolutePath());
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) { return "image/png"; }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                  String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }

    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }

    @Override public int update(Uri uri, ContentValues values, String selection,
                                String[] selectionArgs) { return 0; }
}
