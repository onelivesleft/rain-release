// An Android app's cameras (TODO 111), by camera2, for OS_Android and the
// Camera module: which there are, the sizes and rates each gives, and up to
// SLOTS of them open, each read by a thread of the program's own, which
// attaches itself to Java to call this.
//
// A frame is given as the camera's YUV 4:2:0 (packed: the Y plane, then U,
// then V, each row right after the last), with how far it's to be turned
// clockwise to be the way up the screen is now: a phone's sensor is mounted
// on its side. The camera's callbacks come on a thread of each capture's.
//
// The user's asked for the permission the first time (`permission`, by
// RainActivity's cameraAnswer), before a camera's opened. The manifest rain
// writes declares it where the program uses Camera.
//
// Built by tools/android/build.rain, with RainActivity.java.

package com.onelivesleft.rain;

import android.content.Context;
import android.graphics.ImageFormat;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.util.Range;
import android.util.Size;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class RainCamera {
    static final int SLOTS = 4;
    // How a capture is: in the low byte, what it is, and above that the
    // system's code for it (a CameraDevice.StateCallback's error, or a
    // CameraAccessException's reason).
    static final int RUNNING = 0;
    static final int OPENING = 1;
    static final int ABSENT = 2;
    static final int IN_USE = 3;
    static final int DENIED = 4;
    static final int FAILED = 5;
    static final int LOST = 6;

    // How long a camera may take to open: the program's main thread may be
    // waiting, and Android says an app whose input waits five seconds isn't
    // responding.
    static final long OPEN_MILLISECONDS = 4000;

    static final RainCamera[] slots = new RainCamera[SLOTS];

    CameraDevice device;
    CameraCaptureSession session;
    ImageReader reader;
    HandlerThread thread;
    Handler handler;
    int state = OPENING;
    boolean closed;
    int waiting;           // frames come since the last taken
    long number;           // ...and since it opened
    int sensorTurn;
    int facing;
    byte[] packed = new byte[0];

    static CameraManager manager() {
        RainActivity a = RainActivity.current;
        return a == null ? null : (CameraManager) a.getSystemService(Context.CAMERA_SERVICE);
    }

    static int stateOf(CameraAccessException e) {
        int reason = e.getReason();
        int kind = FAILED;
        if (reason == CameraAccessException.CAMERA_IN_USE || reason == CameraAccessException.MAX_CAMERAS_IN_USE) {
            kind = IN_USE;
        }
        else if (reason == CameraAccessException.CAMERA_DISABLED) {
            kind = DENIED;
        }
        else if (reason == CameraAccessException.CAMERA_DISCONNECTED) {
            kind = ABSENT;
        }
        return kind | reason << 8;
    }

    ////////////////////////////////
    // Which there are

    // Each camera that gives pictures, a line each as UTF-8: its id, 0 front,
    // 1 back or 2 plugged in (LENS_FACING's values), and a name, its fields
    // apart by tabs. Null if Android can't say.
    public static byte[] devices() {
        CameraManager m = manager();
        if (m == null) {
            return null;
        }
        try {
            StringBuilder lines = new StringBuilder();
            int[] seen = new int[3];
            for (String id : m.getCameraIdList()) {
                CameraCharacteristics c = m.getCameraCharacteristics(id);
                Size[] sizes = sizesOf(c);
                if (sizes.length == 0) {
                    continue;
                }
                Integer f = c.get(CameraCharacteristics.LENS_FACING);
                int facing = f == null || f < 0 || f > 2 ? 2 : f;
                seen[facing]++;
                String name = facing == CameraCharacteristics.LENS_FACING_FRONT ? "Front Camera" : facing == CameraCharacteristics.LENS_FACING_BACK ? "Back Camera" : "External Camera";
                lines.append(id).append('\t').append(facing).append('\t').append(name);
                // (Android names none: several the same way are numbered)
                if (seen[facing] > 1) {
                    lines.append(' ').append(seen[facing]);
                }
                lines.append('\n');
            }
            return lines.toString().getBytes(StandardCharsets.UTF_8);
        }
        catch (Exception e) {
            return null;
        }
    }

    static Size[] sizesOf(CameraCharacteristics c) {
        StreamConfigurationMap map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        Size[] sizes = map == null ? null : map.getOutputSizes(ImageFormat.YUV_420_888);
        return sizes == null ? new Size[0] : sizes;
    }

    // The most frames a second a camera gives at a size.
    static double mostRate(CameraCharacteristics c, Size size) {
        StreamConfigurationMap map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
        long least = map == null ? 0 : map.getOutputMinFrameDuration(ImageFormat.YUV_420_888, size);
        return least > 0 ? 1e9 / least : 1000;
    }

    static Range<Integer>[] rangesOf(CameraCharacteristics c) {
        return c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
    }

    // The sizes and rates a camera gives, 12 bytes each: width, height (the
    // sensor's way up), and frames a second, each little-endian. Null if
    // there's no such camera.
    public static byte[] modes(byte[] id) {
        CameraManager m = manager();
        if (m == null) {
            return null;
        }
        try {
            CameraCharacteristics c = m.getCameraCharacteristics(new String(id, StandardCharsets.UTF_8));
            Size[] sizes = sizesOf(c);
            int[] rates = new int[0];
            Range<Integer>[] ranges = rangesOf(c);
            if (ranges != null) {
                for (Range<Integer> r : ranges) {
                    boolean had = false;
                    for (int rate : rates) {
                        had |= rate == r.getUpper();
                    }
                    if (!had) {
                        rates = Arrays.copyOf(rates, rates.length + 1);
                        rates[rates.length - 1] = r.getUpper();
                    }
                }
            }
            byte[] out = new byte[12 * sizes.length * (rates.length + 1)];
            int n = 0;
            for (Size s : sizes) {
                double most = mostRate(c, s);
                boolean any = false;
                for (int rate : rates) {
                    if (rate > most + 0.5) {
                        continue;
                    }
                    any = true;
                    n = mode(out, n, s, rate);
                }
                // (a size too big for any: at what it does give)
                if (!any) {
                    n = mode(out, n, s, Math.max(1, (int) Math.round(Math.min(most, 30))));
                }
            }
            return Arrays.copyOf(out, n);
        }
        catch (Exception e) {
            return null;
        }
    }

    static int mode(byte[] out, int at, Size s, int rate) {
        RainActivity.put(out, at, s.getWidth());
        RainActivity.put(out, at + 4, s.getHeight());
        RainActivity.put(out, at + 8, rate);
        return at + 12;
    }

    ////////////////////////////////
    // A capture, each called from its own thread

    // Whether the app may open a camera: RUNNING, DENIED, or OPENING while the
    // user hasn't answered (asked first, where `ask` isn't 0), waiting up to
    // `milliseconds` for them to.
    public static int permission(int ask, int milliseconds) {
        return RainActivity.cameraAnswer(ask != 0, milliseconds);
    }

    // A camera opened at one of its sizes and rates: its state, RUNNING or why
    // not (a slot it fails to open is let go).
    public static int open(int slot, byte[] id, int width, int height, int rate) {
        CameraManager m = manager();
        if (m == null) {
            return FAILED;
        }
        RainCamera camera = new RainCamera();
        close(slot);
        synchronized (slots) {
            slots[slot] = camera;
        }
        int state;
        try {
            state = camera.start(m, new String(id, StandardCharsets.UTF_8), width, height, rate);
        }
        catch (CameraAccessException e) {
            state = stateOf(e);
        }
        catch (SecurityException e) {
            state = DENIED;
        }
        catch (IllegalArgumentException e) {
            state = ABSENT;
        }
        catch (Exception e) {
            state = FAILED;
        }
        if (state != RUNNING) {
            close(slot);
        }
        return state;
    }

    int start(CameraManager m, String id, final int width, final int height, int rate) throws Exception {
        CameraCharacteristics c = m.getCameraCharacteristics(id);
        Integer turn = c.get(CameraCharacteristics.SENSOR_ORIENTATION);
        Integer f = c.get(CameraCharacteristics.LENS_FACING);
        sensorTurn = turn == null ? 0 : turn;
        facing = f == null ? CameraCharacteristics.LENS_FACING_EXTERNAL : f;

        // Of the rates up to the one asked for, the widest range, so it can
        // expose for longer where it's dim.
        Range<Integer> chosen = null;
        Range<Integer>[] ranges = rangesOf(c);
        if (ranges != null) {
            for (Range<Integer> r : ranges) {
                if (r.getUpper() == rate && (chosen == null || r.getLower() < chosen.getLower())) {
                    chosen = r;
                }
            }
        }
        // (focusing by itself, the way a still picture is: the quickest)
        int focus = -1;
        int[] focuses = c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
        if (focuses != null) {
            for (int mode : focuses) {
                if (mode == CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE || (mode == CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO && focus < 0)) {
                    focus = mode;
                }
            }
        }
        final Range<Integer> rates = chosen;
        final int focusing = focus;

        thread = new HandlerThread("rain camera");
        thread.start();
        handler = new Handler(thread.getLooper());
        reader = ImageReader.newInstance(width, height, ImageFormat.YUV_420_888, 3);
        reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() {
            @Override
            public void onImageAvailable(ImageReader r) {
                synchronized (RainCamera.this) {
                    waiting++;
                    number++;
                    RainCamera.this.notifyAll();
                }
            }
        }, handler);
        m.openCamera(id, new CameraDevice.StateCallback() {
            @Override
            public void onOpened(CameraDevice opened) {
                synchronized (RainCamera.this) {
                    if (closed) {
                        opened.close();
                        return;
                    }
                    device = opened;
                }
                try {
                    configure(opened, rates, focusing);
                }
                catch (CameraAccessException e) {
                    become(stateOf(e));
                }
                catch (Exception e) {
                    become(FAILED);
                }
            }

            @Override
            public void onDisconnected(CameraDevice gone) {
                gone.close();
                become(LOST);
            }

            @Override
            public void onError(CameraDevice failed, int error) {
                failed.close();
                int kind = FAILED;
                if (error == ERROR_CAMERA_IN_USE || error == ERROR_MAX_CAMERAS_IN_USE) {
                    kind = IN_USE;
                }
                else if (error == ERROR_CAMERA_DISABLED) {
                    kind = DENIED;
                }
                become(kind | error << 8);
            }
        }, handler);

        long until = SystemClock.elapsedRealtime() + OPEN_MILLISECONDS;
        synchronized (this) {
            while (state == OPENING) {
                long left = until - SystemClock.elapsedRealtime();
                if (left <= 0) {
                    return FAILED;
                }
                wait(left);
            }
            return state;
        }
    }

    // The camera open: its frames asked for, into the reader.
    void configure(CameraDevice opened, final Range<Integer> rates, final int focusing) throws CameraAccessException {
        final Surface surface = reader.getSurface();
        final CaptureRequest.Builder request = opened.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
        request.addTarget(surface);
        if (rates != null) {
            request.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, rates);
        }
        if (focusing >= 0) {
            request.set(CaptureRequest.CONTROL_AF_MODE, focusing);
        }
        opened.createCaptureSession(Arrays.asList(surface), new CameraCaptureSession.StateCallback() {
            @Override
            public void onConfigured(CameraCaptureSession made) {
                try {
                    synchronized (RainCamera.this) {
                        if (closed) {
                            return;
                        }
                        session = made;
                        made.setRepeatingRequest(request.build(), null, handler);
                    }
                    become(RUNNING);
                }
                catch (CameraAccessException e) {
                    become(stateOf(e));
                }
                catch (Exception e) {
                    become(FAILED);
                }
            }

            @Override
            public void onConfigureFailed(CameraCaptureSession failed) {
                become(FAILED);
            }
        }, handler);
    }

    // What it is now, unless it's over already (the first reason is kept).
    synchronized void become(int now) {
        if (state == OPENING || state == RUNNING) {
            state = now;
        }
        notifyAll();
    }

    static RainCamera at(int slot) {
        synchronized (slots) {
            return slots[slot];
        }
    }

    // How the capture is now.
    public static int state(int slot) {
        RainCamera camera = at(slot);
        if (camera == null) {
            return LOST;
        }
        synchronized (camera) {
            return camera.state;
        }
    }

    // The newest frame since the last, waiting up to `milliseconds` for one:
    // its width, height, the degrees clockwise it's to be turned (4 bytes
    // each, little-endian) and its number (8), then its Y, U and V. Null if
    // none came. The array is the capture's own, used again for the next.
    public static byte[] frame(int slot, int milliseconds) {
        RainCamera camera = at(slot);
        if (camera == null) {
            return null;
        }
        long number;
        synchronized (camera) {
            // (a wait of 0 is for ever, not none)
            if (camera.waiting == 0 && camera.state == RUNNING && milliseconds > 0) {
                try {
                    camera.wait(milliseconds);
                }
                catch (InterruptedException e) {
                }
            }
            if (camera.waiting == 0 || camera.state != RUNNING) {
                return null;
            }
            camera.waiting = 0;
            number = camera.number;
        }
        Image image = null;
        try {
            image = camera.reader.acquireLatestImage();
            return image == null ? null : camera.pack(image, number);
        }
        catch (Exception e) {
            // (a frame taken back as the camera went: its state says so)
            return null;
        }
        finally {
            if (image != null) {
                image.close();
            }
        }
    }

    static final int HEADER = 20;

    byte[] pack(Image image, long number) {
        int width = image.getWidth();
        int height = image.getHeight();
        int halfWidth = (width + 1) / 2;
        int halfHeight = (height + 1) / 2;
        int size = HEADER + width * height + 2 * halfWidth * halfHeight;
        if (packed.length != size) {
            packed = new byte[size];
        }
        RainActivity.put(packed, 0, width);
        RainActivity.put(packed, 4, height);
        RainActivity.put(packed, 8, turn());
        RainActivity.put(packed, 12, (int) number);
        RainActivity.put(packed, 16, (int) (number >> 32));
        Image.Plane[] planes = image.getPlanes();
        int at = plane(planes[0], width, height, HEADER);
        at = plane(planes[1], halfWidth, halfHeight, at);
        plane(planes[2], halfWidth, halfHeight, at);
        return packed;
    }

    byte[] row = new byte[0];

    // A plane's samples, from its own spacing to none, at `at`: where the
    // next goes. (U and V are often one plane's alternate bytes.)
    int plane(Image.Plane p, int width, int height, int at) {
        ByteBuffer from = p.getBuffer();
        int rowStride = p.getRowStride();
        int step = p.getPixelStride();
        int needed = (width - 1) * step + 1;
        if (row.length < needed) {
            row = new byte[needed];
        }
        for (int y = 0; y < height; y++) {
            from.position(y * rowStride);
            if (step == 1) {
                from.get(packed, at, width);
            }
            else {
                from.get(row, 0, needed);
                for (int x = 0; x < width; x++) {
                    packed[at + x] = row[x * step];
                }
            }
            at += width;
        }
        return at;
    }

    // How far clockwise a frame is to be turned to be the way up the screen
    // is now: the sensor's own mounting, less how the screen's turned (more,
    // for a camera that looks the other way). One plugged in isn't turned with
    // the screen.
    int turn() {
        if (facing == CameraCharacteristics.LENS_FACING_EXTERNAL) {
            return sensorTurn;
        }
        RainActivity a = RainActivity.current;
        int screen = a == null ? 0 : a.getWindowManager().getDefaultDisplay().getRotation() * 90;
        return facing == CameraCharacteristics.LENS_FACING_FRONT ? (sensorTurn + screen) % 360 : (sensorTurn - screen + 360) % 360;
    }

    // The capture's camera let go, and its thread ended.
    public static void close(int slot) {
        RainCamera camera;
        synchronized (slots) {
            camera = slots[slot];
            slots[slot] = null;
        }
        if (camera == null) {
            return;
        }
        synchronized (camera) {
            camera.closed = true;
        }
        try {
            if (camera.session != null) {
                camera.session.close();
            }
        }
        catch (Exception e) {
        }
        if (camera.device != null) {
            camera.device.close();
        }
        if (camera.reader != null) {
            camera.reader.close();
        }
        if (camera.thread != null) {
            camera.thread.quitSafely();
        }
    }
}
