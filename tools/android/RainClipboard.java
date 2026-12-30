// The picture an Android app last put on the clipboard (TODO 94), as the
// clipboard wants one: a content URI, which whoever pastes it opens. Each is
// a PNG in the app's cache folder, clipboard/<number>.png, the ones before it
// deleted, given as content://<the app's package>.clipboard/<number>.png.
// The manifest rain writes declares it: not exported, so no one opens one but
// who pastes (Android grants them the URI as they take the clip) and the
// system's card that shows what's been copied (which RainActivity grants it).
//
// Built by tools/android/build.rain, with RainActivity.java.

package com.onelivesleft.rain;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

public class RainClipboard extends ContentProvider {
    static File folder(Context c) {
        return new File(c.getCacheDir(), "clipboard");
    }

    // A picture kept to be pasted, in place of the last: its URI.
    static Uri keep(Context c, Bitmap picture) throws IOException {
        File folder = folder(c);
        folder.mkdirs();
        // (a name of its own each time, so nothing that kept the last one's
        // picture by its URI shows that for this)
        File file = new File(folder, System.currentTimeMillis() + ".png");
        FileOutputStream out = new FileOutputStream(file);
        try {
            if (!picture.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw new IOException("the picture couldn't be made a PNG");
            }
        }
        finally {
            out.close();
        }
        File[] kept = folder.listFiles();
        if (kept != null) {
            for (File f : kept) {
                if (!f.equals(file)) {
                    f.delete();
                }
            }
        }
        return new Uri.Builder().scheme("content").authority(c.getPackageName() + ".clipboard").appendPath(file.getName()).build();
    }

    // The file a URI names: one of the folder's own, by its number, or null.
    File named(Uri uri) {
        String name = uri.getLastPathSegment();
        if (name == null || !name.matches("[0-9]+\\.png")) {
            return null;
        }
        File file = new File(folder(getContext()), name);
        return file.isFile() ? file : null;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return "image/png";
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = named(uri);
        if (file == null || !mode.equals("r")) {
            throw new FileNotFoundException(uri.toString());
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    // Its name and size, which some programs ask for before they open it.
    @Override
    public Cursor query(Uri uri, String[] columns, String selection, String[] arguments, String order) {
        File file = named(uri);
        if (columns == null) {
            columns = new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        }
        MatrixCursor found = new MatrixCursor(columns);
        if (file != null) {
            Object[] row = new Object[columns.length];
            for (int i = 0; i < columns.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) {
                    row[i] = file.getName();
                }
                else if (OpenableColumns.SIZE.equals(columns[i])) {
                    row[i] = file.length();
                }
            }
            found.addRow(row);
        }
        return found;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] arguments) {
        return 0;
    }

    @Override
    public int delete(Uri uri, String selection, String[] arguments) {
        return 0;
    }
}
