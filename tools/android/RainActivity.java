// An Android app's activity (TODO 94, 1617): Android's NativeActivity, which
// loads the program's library, with what only Java can do, for OS_Android:
// the keyboard on the screen (an InputConnection, which NativeActivity
// hasn't), the clipboard, the parts of the window the system's bars and the
// keyboard cover, a key's character by the keyboard's layout, the gamepads
// attached, and the permission to use the camera (RainCamera.java's cameras).
//
// What comes from Java is queued, a record each, for the program's main
// thread to take (nextInput), and the eventfd it gave (setWake) is written
// so its looper wakes. A record's first byte is its kind:
//   1 TEXT       UTF-8 text typed after it
//   2 KEY        a key's code (4 bytes, little-endian), then 1 down or 0 up
//                (the back key's too, from the activity's back callback)
//   3 INSETS     the covered edges, left, top, right, bottom (4 bytes each), in
//                pixels, then 1 if the keyboard on the screen is up, else 0 (4 bytes)
//   4 CLIPBOARD  the clipboard changed
//   5 SIZE       the window's width and height (4 bytes each), in pixels, when
//                they change: its decor view's (the surface's own size is its
//                buffers', which a Vulkan swap chain sets, not the window's)
//   6 PAD        a gamepad attached or gone: its device's id, its maker's USB
//                vendor id (4 bytes each), 1 attached or 0 gone, its name (UTF-8)
//
// The keyboard edits text of its own (a word being typed, its suggestion
// taken, a letter deleted): after each edit its text is compared with what
// the program has been given, and the difference given as Backspaces, then
// what's new, so the program shows each word as it's typed.
//
// Built by tools/android/build.rain into modules/OS_Android/java/classes.dex,
// which every APK carries.

package com.onelivesleft.rain;

import android.Manifest;
import android.app.NativeActivity;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.graphics.ImageDecoder;
import android.graphics.Insets;
import android.hardware.input.InputManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.InputType;
import android.view.InputDevice;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.CompletionInfo;
import android.view.inputmethod.CorrectionInfo;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.TextAttribute;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;

public class RainActivity extends NativeActivity {
    static final byte TEXT = 1;
    static final byte KEY = 2;
    static final byte INSETS = 3;
    static final byte CLIPBOARD = 4;
    static final byte SIZE = 5;
    static final byte PAD = 6;

    static volatile RainActivity current;
    static final ArrayDeque<byte[]> inputs = new ArrayDeque<byte[]>();
    static ParcelFileDescriptor wakeDescriptor;
    static FileOutputStream wake;
    static final byte[] ONE = {1, 0, 0, 0, 0, 0, 0, 0};
    static volatile long clipboardChanges;
    // When the clip last seen was copied (-1: none seen yet).
    static long clipStamp = -1;
    // The camera's permission asked for, and not yet answered.
    static final int CAMERA_REQUEST = 1;
    static final Object permission = new Object();
    static boolean asking;
    static int[] lastInsets = {-1, -1, -1, -1, -1};
    static int lastWidth = -1;
    static int lastHeight = -1;
    // What the program asked of the activity, so one Android makes again (a
    // change of configuration the manifest doesn't take: the font's scale,
    // the language, the wallpaper's colours) is as it was; and whether the
    // one that ended is being made again (the program goes on into the next),
    // not closed.
    static boolean fullscreenWanted;
    static boolean fullscreenSet;
    static volatile boolean captureBlocked;
    static int orientationWanted;
    static boolean orientationSet;
    static boolean keyboardWanted;
    static volatile boolean recreating;
    // The gamepads the program's been told of, by their devices' ids (the UI
    // thread's alone), and whether they're watched, once for the program.
    static final HashSet<Integer> pads = new HashSet<Integer>();
    static boolean watchingPads;

    Field field;
    ClipboardManager clipboard;

    @Override
    protected void onCreate(Bundle saved) {
        // (no title bar: under the surface it's never seen, but its height is
        // added to what covers the window's top)
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(saved);
        // (made again, before anything's drawn in it)
        if (recreating && captureBlocked) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        // (the manifest's again, as NativeActivity sets its own over it: else
        // the keyboard comes up by itself where Android gives the field the
        // focus, as it does when the last input was a key's, not a touch)
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        field = new Field(this);
        addContentView(field, new ViewGroup.LayoutParams(1, 1));
        field.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                covered(insets);
                return insets;
            }
        });
        getWindow().getDecorView().addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                sized(right - left, bottom - top);
            }
        });
        clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.addPrimaryClipChangedListener(new ClipboardManager.OnPrimaryClipChangedListener() {
                @Override
                public void onPrimaryClipChanged() {
                    clipStamp = stampOf(clipboard);
                    clipboardChanged();
                }
            });
        }
        // (Android 16's back, for an app that targets it, as an APK does,
        // comes to a callback: given to the program as the back key, for it to
        // close or step back by, while Window leaves the input queue's back
        // key to Android; before 16 it's the input queue's key alone)
        if (Build.VERSION.SDK_INT >= 36) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, new OnBackInvokedCallback() {
                @Override
                public void onBackInvoked() {
                    press(KeyEvent.KEYCODE_BACK);
                }
            });
        }
        current = this;
        watchPads(getApplicationContext());
        // (made again: what the program asked of the one before)
        if (recreating) {
            recreating = false;
            if (fullscreenSet) {
                setFullscreen(fullscreenWanted);
            }
            if (orientationSet) {
                keepOrientation(orientationWanted);
            }
            if (keyboardWanted) {
                field.post(new Runnable() {
                    @Override
                    public void run() {
                        showKeyboard(true, true);
                    }
                });
            }
        }
    }

    @Override
    protected void onDestroy() {
        // (before NativeActivity's, which tells the program it's ended)
        if (isChangingConfigurations()) {
            recreating = true;
        }
        if (current == this) {
            current = null;
        }
        super.onDestroy();
    }

    static void clipboardChanged() {
        clipboardChanges++;
        post(new byte[] {CLIPBOARD});
    }

    // When what's on the clipboard was copied, or 0 (nothing, or the app isn't
    // in front). Asking tells the user nothing, as reading the clip does.
    static long stampOf(ClipboardManager m) {
        try {
            ClipDescription d = m.getPrimaryClipDescription();
            return d == null ? 0 : d.getTimestamp();
        }
        catch (Exception e) {
            return 0;
        }
    }

    // (Android tells an app of no change made while another was in front: what
    // was copied there is seen as this one comes back)
    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (!focused || clipboard == null) {
            return;
        }
        long stamp = stampOf(clipboard);
        boolean first = clipStamp == -1;
        if (stamp != clipStamp) {
            clipStamp = stamp;
            if (!first) {
                clipboardChanged();
            }
        }
    }

    ////////////////////////////////
    // Gamepads: those attached as the program starts, then each as it comes
    // and goes

    static void watchPads(Context context) {
        InputManager m = (InputManager) context.getSystemService(Context.INPUT_SERVICE);
        if (watchingPads || m == null) {
            return;
        }
        watchingPads = true;
        m.registerInputDeviceListener(new InputManager.InputDeviceListener() {
            @Override
            public void onInputDeviceAdded(int id) {
                padChanged(id);
            }

            @Override
            public void onInputDeviceChanged(int id) {
                padChanged(id);
            }

            @Override
            public void onInputDeviceRemoved(int id) {
                padGone(id);
            }
        }, null);
        for (int id : InputDevice.getDeviceIds()) {
            padChanged(id);
        }
    }

    // Whether a device is a gamepad: one with sticks, or with a gamepad's
    // buttons and not a keyboard's letters (a keyboard that says it has every
    // key there is has those buttons too).
    static boolean isPad(InputDevice d) {
        if (d == null || d.isVirtual()) {
            return false;
        }
        // (its letters asked for themselves: getKeyboardType may say it has
        // none till one's pressed)
        return d.supportsSource(InputDevice.SOURCE_JOYSTICK)
            || d.supportsSource(InputDevice.SOURCE_GAMEPAD) && !d.hasKeys(KeyEvent.KEYCODE_Q)[0];
    }

    static void padChanged(int id) {
        InputDevice d = InputDevice.getDevice(id);
        if (!isPad(d)) {
            padGone(id);
        }
        else if (pads.add(id)) {
            pad(id, d.getVendorId(), true, d.getName());
        }
    }

    static void padGone(int id) {
        if (pads.remove(id)) {
            pad(id, 0, false, "");
        }
    }

    static void pad(int id, int vendor, boolean attached, String name) {
        byte[] utf8 = name.getBytes(StandardCharsets.UTF_8);
        byte[] r = new byte[utf8.length + 10];
        r[0] = PAD;
        put(r, 1, id);
        put(r, 5, vendor);
        r[9] = (byte) (attached ? 1 : 0);
        System.arraycopy(utf8, 0, r, 10, utf8.length);
        post(r);
    }

    ////////////////////////////////
    // The camera's permission

    boolean mayUseCamera() {
        return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    // Whether the app may use the cameras: RainCamera's RUNNING, DENIED, or
    // OPENING while the user hasn't answered, waiting up to `milliseconds`
    // for them to. With `ask` they're asked, if it mayn't (Android asks them
    // twice at most, then refuses by itself). Called from a capture's thread:
    // the program's main thread goes on meanwhile, as Android says an app
    // whose input waits five seconds isn't responding.
    static int cameraAnswer(boolean ask, long milliseconds) {
        final RainActivity a = current;
        if (a != null && a.mayUseCamera()) {
            return RainCamera.RUNNING;
        }
        synchronized (permission) {
            // (asked already, and not answered: that question's)
            if (ask && !asking && a != null) {
                asking = true;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        a.requestPermissions(new String[] {Manifest.permission.CAMERA}, CAMERA_REQUEST);
                    }
                });
            }
            if (asking && milliseconds > 0) {
                try {
                    permission.wait(milliseconds);
                }
                catch (InterruptedException e) {
                }
            }
            if (asking) {
                return RainCamera.OPENING;
            }
        }
        return a != null && a.mayUseCamera() ? RainCamera.RUNNING : RainCamera.DENIED;
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == CAMERA_REQUEST) {
            synchronized (permission) {
                asking = false;
                permission.notifyAll();
            }
        }
    }

    // The cameras' class, which a thread of the program's own can't find by
    // its name (JNI's FindClass there looks through the system's classes).
    public static Class<?> cameras() {
        return RainCamera.class;
    }

    // A class of a module's own Java, by its whole name (Google_Play's
    // com.onelivesleft.rain.RainPlay): found here, by the app's own classes,
    // as JNI's FindClass looks through the system's.
    public static Class<?> classNamed(byte[] name) throws ClassNotFoundException {
        return Class.forName(new String(name, StandardCharsets.UTF_8));
    }

    // Whether the activity that ended is being made again, so the program
    // goes on into the next.
    public static boolean recreating() {
        return recreating;
    }

    // The activity's configuration as it is now (the NDK's AConfiguration
    // reads an asset manager the activity leaves behind when its
    // configuration changes, so it says what it was at the start): the
    // screen's density in dots an inch, or 0 with no activity; and whether a
    // keyboard is attached, 1 or 0, or -1 with no activity.
    public static int screenDensity() {
        RainActivity a = current;
        return a == null ? 0 : a.getResources().getConfiguration().densityDpi;
    }

    public static int keyboardAttached() {
        RainActivity a = current;
        if (a == null) {
            return -1;
        }
        Configuration c = a.getResources().getConfiguration();
        return c.keyboard == Configuration.KEYBOARD_QWERTY && c.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES ? 1 : 0;
    }

    // The edges the system's bars, the screen's cutout and the keyboard
    // cover, as a record, when they change.
    void covered(WindowInsets insets) {
        int left, top, right, bottom, keyboard;
        if (Build.VERSION.SDK_INT >= 30) {
            Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            left = i.left;
            top = i.top;
            right = i.right;
            bottom = i.bottom;
            keyboard = insets.isVisible(WindowInsets.Type.ime()) ? 1 : 0;
        }
        else {
            left = insets.getSystemWindowInsetLeft();
            top = insets.getSystemWindowInsetTop();
            right = insets.getSystemWindowInsetRight();
            bottom = insets.getSystemWindowInsetBottom();
            keyboard = 0;
        }
        synchronized (inputs) {
            if (left == lastInsets[0] && top == lastInsets[1] && right == lastInsets[2] && bottom == lastInsets[3] && keyboard == lastInsets[4]) {
                return;
            }
            lastInsets = new int[] {left, top, right, bottom, keyboard};
        }
        byte[] r = new byte[21];
        r[0] = INSETS;
        put(r, 1, left);
        put(r, 5, top);
        put(r, 9, right);
        put(r, 13, bottom);
        put(r, 17, keyboard);
        post(r);
    }

    // The window's size, as a record, when it changes.
    static void sized(int width, int height) {
        synchronized (inputs) {
            if (width == lastWidth && height == lastHeight) {
                return;
            }
            lastWidth = width;
            lastHeight = height;
        }
        byte[] r = new byte[9];
        r[0] = SIZE;
        put(r, 1, width);
        put(r, 5, height);
        post(r);
    }

    static void put(byte[] r, int at, int value) {
        r[at] = (byte) value;
        r[at + 1] = (byte) (value >> 8);
        r[at + 2] = (byte) (value >> 16);
        r[at + 3] = (byte) (value >> 24);
    }

    // A record for the program, and its looper woken.
    static void post(byte[] record) {
        synchronized (inputs) {
            inputs.add(record);
            wakeProgram();
        }
    }

    // The program's looper woken, where it's waiting (a module's own Java, with
    // something for it, calls this too).
    static void wakeProgram() {
        synchronized (inputs) {
            if (wake != null) {
                try {
                    wake.write(ONE);
                }
                catch (Exception e) {
                }
            }
        }
    }

    static void text(String s) {
        byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
        byte[] r = new byte[utf8.length + 1];
        r[0] = TEXT;
        System.arraycopy(utf8, 0, r, 1, utf8.length);
        post(r);
    }

    static void key(int code, boolean down) {
        byte[] r = new byte[6];
        r[0] = KEY;
        put(r, 1, code);
        r[5] = (byte) (down ? 1 : 0);
        post(r);
    }

    static void press(int code) {
        key(code, true);
        key(code, false);
    }

    ////////////////////////////////
    // What the program calls (OS_Android's, through JNI, on its main thread)

    // The eventfd written whenever there's a record.
    public static void setWake(int descriptor) {
        try {
            ParcelFileDescriptor d = ParcelFileDescriptor.fromFd(descriptor);
            synchronized (inputs) {
                wakeDescriptor = d;
                wake = new FileOutputStream(d.getFileDescriptor());
                if (!inputs.isEmpty()) {
                    wake.write(ONE);
                }
            }
        }
        catch (Exception e) {
        }
    }

    // The next record, or null.
    public static byte[] nextInput() {
        synchronized (inputs) {
            return inputs.poll();
        }
    }

    // The keyboard on the screen shown (its text begun again, with
    // `restart`), or hidden.
    public static void showKeyboard(final boolean on, final boolean restart) {
        keyboardWanted = on;
        final RainActivity a = current;
        if (a == null) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                InputMethodManager m = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (m == null) {
                    return;
                }
                if (on) {
                    a.field.requestFocus();
                    if (restart) {
                        a.field.connection = null;
                        m.restartInput(a.field);
                    }
                    m.showSoftInput(a.field, 0);
                }
                else {
                    m.hideSoftInputFromWindow(a.field.getWindowToken(), 0);
                }
            }
        });
    }

    // The status and navigation bars hidden (immersive: a swipe from an edge
    // shows them a moment), or shown again.
    public static void setFullscreen(final boolean on) {
        fullscreenWanted = on;
        fullscreenSet = true;
        final RainActivity a = current;
        if (a == null) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (Build.VERSION.SDK_INT >= 30) {
                    WindowInsetsController c = a.getWindow().getInsetsController();
                    if (c == null) {
                        return;
                    }
                    if (on) {
                        c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                        c.hide(WindowInsets.Type.systemBars());
                    }
                    else {
                        c.show(WindowInsets.Type.systemBars());
                    }
                }
                else {
                    View d = a.getWindow().getDecorView();
                    d.setSystemUiVisibility(on ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION : 0);
                }
            }
        });
    }

    // The window kept out of screenshots, recordings and the list of recent
    // apps, or not.
    public static void blockCapture(final boolean on) {
        captureBlocked = on;
        final RainActivity a = current;
        if (a == null) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (on) {
                    a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                }
                else {
                    a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
                }
            }
        });
    }

    // The activity's requested orientation (ActivityInfo's SCREEN_ORIENTATION_:
    // -1 any, 6 landscape either way up, 7 portrait either way up, 14 as it is).
    public static void keepOrientation(final int orientation) {
        orientationWanted = orientation;
        orientationSet = true;
        final RainActivity a = current;
        if (a == null) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                a.setRequestedOrientation(orientation);
            }
        });
    }

    // The character a key gives with these modifiers (META_ bits), by its
    // keyboard's layout, or 0.
    public static int characterOf(int device, int code, int meta) {
        try {
            int c = KeyCharacterMap.load(device).get(code, meta);
            return (c & KeyCharacterMap.COMBINING_ACCENT) != 0 ? 0 : c;
        }
        catch (Exception e) {
            return 0;
        }
    }

    public static boolean setClipboardText(byte[] utf8) {
        RainActivity a = current;
        if (a == null || a.clipboard == null) {
            return false;
        }
        try {
            a.clipboard.setPrimaryClip(ClipData.newPlainText("", new String(utf8, StandardCharsets.UTF_8)));
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }

    // Whether a clip's item is a picture: a URI whose type says so (its own,
    // else the clip's).
    static boolean isPicture(RainActivity a, ClipData clip, ClipData.Item item) {
        Uri uri = item.getUri();
        if (uri == null) {
            return false;
        }
        String type = a.getContentResolver().getType(uri);
        return type != null ? type.startsWith("image/") : clip.getDescription().hasMimeType("image/*");
    }

    // The clipboard's picture (the first there is): its width and height, then
    // its pixels (0xAARRGGBB), top row first. Null: none (or the app isn't in
    // front). It throws if there is one and it can't be read.
    public static int[] clipboardImage() throws Exception {
        RainActivity a = current;
        if (a == null || a.clipboard == null) {
            return null;
        }
        // (what it says it is first, as Android tells the user of a clip that's
        // read, "pasted from your clipboard", but not of this: text alone, say,
        // isn't read. A URI given as no more than that may be a picture's)
        ClipDescription said = a.clipboard.getPrimaryClipDescription();
        if (said == null || !(said.hasMimeType("image/*") || said.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST))) {
            return null;
        }
        ClipData clip = a.clipboard.getPrimaryClip();
        if (clip == null) {
            return null;
        }
        for (int i = 0; i < clip.getItemCount(); i++) {
            ClipData.Item item = clip.getItemAt(i);
            if (!isPicture(a, clip, item)) {
                continue;
            }
            // (in memory the CPU reads, its colours the screen's usual ones)
            Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(a.getContentResolver(), item.getUri()), new ImageDecoder.OnHeaderDecodedListener() {
                @Override
                public void onHeaderDecoded(ImageDecoder decoder, ImageDecoder.ImageInfo info, ImageDecoder.Source source) {
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
                }
            });
            int width = b.getWidth();
            int height = b.getHeight();
            int[] out = new int[2 + width * height];
            out[0] = width;
            out[1] = height;
            b.getPixels(out, 2, width, 0, 0, width, height);
            b.recycle();
            return out;
        }
        return null;
    }

    // A picture put on the clipboard, its pixels as clipboardImage's: a PNG
    // which RainClipboard gives whoever pastes it.
    public static boolean setClipboardImage(int width, int height, int[] pixels) {
        RainActivity a = current;
        if (a == null || a.clipboard == null) {
            return false;
        }
        try {
            Uri uri = RainClipboard.keep(a, Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888));
            // (who pastes is granted it as they take the clip, but not the
            // system's card that shows what's been copied)
            try {
                a.grantUriPermission("com.android.systemui", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            catch (Exception e) {
            }
            a.clipboard.setPrimaryClip(ClipData.newUri(a.getContentResolver(), "", uri));
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }

    // The clipboard's text as UTF-8, or null: none (or the app isn't in
    // front, when Android won't give it).
    public static byte[] clipboardText() {
        RainActivity a = current;
        if (a == null || a.clipboard == null) {
            return null;
        }
        try {
            ClipData clip = a.clipboard.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                return null;
            }
            // (a picture's URI isn't text)
            ClipData.Item item = clip.getItemAt(0);
            if (item.getText() == null && isPicture(a, clip, item)) {
                return null;
            }
            CharSequence t = item.coerceToText(a);
            if (t == null || t.length() == 0) {
                return null;
            }
            return t.toString().getBytes(StandardCharsets.UTF_8);
        }
        catch (Exception e) {
            return null;
        }
    }

    public static long clipboardChanges() {
        return clipboardChanges;
    }

    ////////////////////////////////
    // The view the keyboard types into: a pixel, never drawn

    // Its connection is kept, and with it the keyboard's text, as Android
    // asks for one again (whenever the window's focus settles), until the
    // program begins the text again (showKeyboard's restart).
    static class Field extends View {
        Connection connection;

        Field(Context c) {
            super(c);
            setFocusable(true);
            setFocusableInTouchMode(true);
        }

        @Override
        public boolean onCheckIsTextEditor() {
            return true;
        }

        @Override
        public InputConnection onCreateInputConnection(EditorInfo info) {
            if (connection == null) {
                connection = new Connection(this);
            }
            int caret = connection.getEditable().length();
            info.inputType = InputType.TYPE_CLASS_TEXT;
            info.imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_ACTION_DONE;
            info.initialSelStart = caret;
            info.initialSelEnd = caret;
            return connection;
        }
    }

    static class Connection extends BaseInputConnection {
        String given = "";     // the keyboard's text as the program has been given it
        int accent;            // a dead key's, for the letter after it, or 0

        Connection(View v) {
            super(v, true);
        }

        // The keyboard's text now, against what was given: Backspaces for
        // what's gone after their common start, then what's new.
        void given() {
            String now = getEditable().toString();
            int n = Math.min(now.length(), given.length());
            int same = 0;
            while (same < n && now.charAt(same) == given.charAt(same)) {
                same++;
            }
            if (same > 0 && same < now.length() && Character.isHighSurrogate(now.charAt(same - 1))) {
                same--;
            }
            int gone = given.codePointCount(same, given.length());
            for (int i = 0; i < gone; i++) {
                press(KeyEvent.KEYCODE_DEL);
            }
            if (same < now.length()) {
                text(now.substring(same));
            }
            given = now;
        }

        @Override
        public boolean commitText(CharSequence text, int cursor) {
            boolean r = super.commitText(text, cursor);
            given();
            return r;
        }

        @Override
        public boolean setComposingText(CharSequence text, int cursor) {
            boolean r = super.setComposingText(text, cursor);
            given();
            return r;
        }

        @Override
        public boolean setComposingRegion(int start, int end) {
            boolean r = super.setComposingRegion(start, end);
            given();
            return r;
        }

        @Override
        public boolean finishComposingText() {
            boolean r = super.finishComposingText();
            given();
            return r;
        }

        // (Android 14's: how Gboard takes a suggestion)
        @Override
        public boolean replaceText(int start, int end, CharSequence text, int cursor, TextAttribute attribute) {
            boolean r = super.replaceText(start, end, text, cursor, attribute);
            given();
            return r;
        }

        @Override
        public boolean commitCompletion(CompletionInfo completion) {
            boolean r = super.commitCompletion(completion);
            given();
            return r;
        }

        @Override
        public boolean commitCorrection(CorrectionInfo correction) {
            boolean r = super.commitCorrection(correction);
            given();
            return r;
        }

        @Override
        public boolean performContextMenuAction(int id) {
            boolean r = super.performContextMenuAction(id);
            given();
            return r;
        }

        // (whatever else changed the keyboard's text, as a batch of edits
        // ends)
        @Override
        public boolean endBatchEdit() {
            boolean r = super.endBatchEdit();
            given();
            return r;
        }

        @Override
        public boolean deleteSurroundingText(int before, int after) {
            // (with nothing of its own left before the caret, a Backspace
            // still deletes what the program has)
            if (getEditable().length() == 0 && before > 0) {
                for (int i = 0; i < before; i++) {
                    press(KeyEvent.KEYCODE_DEL);
                }
                return true;
            }
            boolean r = super.deleteSurroundingText(before, after);
            given();
            return r;
        }

        @Override
        public boolean deleteSurroundingTextInCodePoints(int before, int after) {
            if (getEditable().length() == 0 && before > 0) {
                for (int i = 0; i < before; i++) {
                    press(KeyEvent.KEYCODE_DEL);
                }
                return true;
            }
            boolean r = super.deleteSurroundingTextInCodePoints(before, after);
            given();
            return r;
        }

        // A key the keyboard sends as a key (Backspace, Enter, an arrow):
        // the program's, in order with the text. Backspace takes the last
        // character of the keyboard's own text too, as the program's does.
        @Override
        public boolean sendKeyEvent(KeyEvent e) {
            boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
            int code = e.getKeyCode();
            if (code == KeyEvent.KEYCODE_DEL && down) {
                int length = given.length();
                if (length > 0) {
                    int at = given.offsetByCodePoints(length, -1);
                    given = given.substring(0, at);
                    getEditable().replace(0, getEditable().length(), given);
                }
            }
            if (e.getAction() == KeyEvent.ACTION_MULTIPLE && code == KeyEvent.KEYCODE_UNKNOWN) {
                String s = e.getCharacters();
                if (s != null) {
                    text(s);
                }
                return true;
            }
            if (e.getAction() != KeyEvent.ACTION_DOWN && e.getAction() != KeyEvent.ACTION_UP) {
                return true;
            }
            key(code, down);
            int c = down && code != KeyEvent.KEYCODE_DEL && code != KeyEvent.KEYCODE_ENTER ? e.getUnicodeChar() : 0;
            // (a dead key, an accent on its own: the next letter takes it)
            if ((c & KeyCharacterMap.COMBINING_ACCENT) != 0) {
                accent = c & KeyCharacterMap.COMBINING_ACCENT_MASK;
                return true;
            }
            if (c != 0 && accent != 0) {
                int both = KeyCharacterMap.getDeadChar(accent, c);
                accent = 0;
                c = both != 0 ? both : c;
            }
            if (c != 0) {
                text(new String(Character.toChars(c)));
            }
            return true;
        }

        @Override
        public boolean performEditorAction(int action) {
            press(KeyEvent.KEYCODE_ENTER);
            return true;
        }
    }
}
