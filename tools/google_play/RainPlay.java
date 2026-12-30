// The Google_Play module's Java side: Google's Play Billing, Play Games
// Services and in-app review libraries, called for the program, which calls
// this through JNI (OS_Android's call_java).
//
// Each method the program calls takes bytes and gives bytes, or null. A request
// starts with the number of the call it's for, then its arguments. What it's
// answered with comes later, on the activity's thread, and is kept until the
// program takes it by that number (take): a byte 1 then the value, or 0, then
// which Failure it is (a byte), Google's code for it and what it said. What
// happens unasked, a purchase made or finished elsewhere, is queued as an event
// (nextEvent), a byte its kind, then its value.
//
// Values are as modules/Google_Play/Google_Play.rain reads them: a struct's
// fields in turn, numbers big-endian, a text its length (4 bytes) and its
// UTF-8, a list its count (4 bytes) and its items, a time in nanoseconds.
//
// Built with Google's libraries by tools/google_play/google_play.rain.

package com.onelivesleft.rain;

import android.app.Activity;
import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.games.AnnotatedData;
import com.google.android.gms.games.GamesClientStatusCodes;
import com.google.android.gms.games.LeaderboardsClient;
import com.google.android.gms.games.PlayGames;
import com.google.android.gms.games.PlayGamesSdk;
import com.google.android.gms.games.Player;
import com.google.android.gms.games.SnapshotsClient;
import com.google.android.gms.games.achievement.Achievement;
import com.google.android.gms.games.achievement.AchievementBuffer;
import com.google.android.gms.games.leaderboard.LeaderboardScore;
import com.google.android.gms.games.leaderboard.LeaderboardVariant;
import com.google.android.gms.games.snapshot.Snapshot;
import com.google.android.gms.games.snapshot.SnapshotMetadata;
import com.google.android.gms.games.snapshot.SnapshotMetadataBuffer;
import com.google.android.gms.games.snapshot.SnapshotMetadataChange;
import com.google.android.gms.tasks.Task;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public final class RainPlay {
    // Google_Play.rain's Failure_Kind.
    static final int FAILED = 0;
    static final int CANCELLED = 1;
    static final int NOT_SIGNED_IN = 2;
    static final int NETWORK = 3;
    static final int UNAVAILABLE = 4;
    static final int NOT_FOUND = 5;
    static final int ALREADY_OWNED = 6;
    static final int NOT_OWNED = 7;
    static final int MISCONFIGURED = 8;
    static final int GONE = 9;

    // Google_Play.rain's Event, by its variants' places.
    static final int PURCHASED = 0;
    static final int PURCHASE_PENDING = 1;

    static final int SCREEN_REQUEST = 7301;

    static final Handler ui = new Handler(Looper.getMainLooper());

    // The answers come and not yet taken, and the calls still waiting for one
    // (both under the lock of `answers`, as are the events).
    static final HashMap<Integer, byte[]> answers = new HashMap<Integer, byte[]>();
    static final HashSet<Integer> asked = new HashSet<Integer>();
    static final ArrayDeque<byte[]> events = new ArrayDeque<byte[]>();

    // The rest is the activity's thread's alone.
    static boolean started;
    static boolean games;
    static BillingClient billing;
    static boolean connecting;
    static final ArrayList<Billed> waiting = new ArrayList<Billed>();
    static final HashMap<String, ProductDetails> products = new HashMap<String, ProductDetails>();
    // Each purchase the program's been told of, by its token: the state it was in.
    static final HashMap<String, Integer> told = new HashMap<String, Integer>();
    static int buying;

    ////////////////////////////////
    // What runs before the activity: Play Games signs the player in as the
    // first activity starts, so it must be ready by then. Only for a program
    // that gave the game's id (Google_Play(APP_ID: "...")).

    public static final class Start extends ContentProvider implements Application.ActivityLifecycleCallbacks {
        @Override
        public boolean onCreate() {
            Context context = getContext().getApplicationContext();
            try {
                Bundle data = context.getPackageManager().getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA).metaData;
                String id = data == null ? null : data.getString("com.google.android.gms.games.APP_ID");
                if (id != null && !id.isEmpty()) {
                    PlayGamesSdk.initialize(context);
                    games = true;
                }
            }
            catch (Exception e) {
                android.util.Log.e("Google_Play", "Play Games didn't start", e);
            }
            ((Application) context).registerActivityLifecycleCallbacks(this);
            return true;
        }

        // (a purchase made elsewhere, in the Play Store say, or finished being
        // paid for, is found as the app comes back)
        @Override
        public void onActivityResumed(Activity a) {
            if (started) {
                lookForPurchases();
            }
        }

        @Override public void onActivityCreated(Activity a, Bundle saved) { }
        @Override public void onActivityStarted(Activity a) { }
        @Override public void onActivityPaused(Activity a) { }
        @Override public void onActivityStopped(Activity a) { }
        @Override public void onActivitySaveInstanceState(Activity a, Bundle saved) { }
        @Override public void onActivityDestroyed(Activity a) { }

        @Override public Cursor query(Uri uri, String[] columns, String where, String[] with, String order) { return null; }
        @Override public String getType(Uri uri) { return null; }
        @Override public Uri insert(Uri uri, ContentValues values) { return null; }
        @Override public int delete(Uri uri, String where, String[] with) { return 0; }
        @Override public int update(Uri uri, ContentValues values, String where, String[] with) { return 0; }
    }

    ////////////////////////////////
    // Values, as Google_Play.rain reads them

    static final class Out {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final DataOutputStream to = new DataOutputStream(bytes);

        Out(int first) {
            u8(first);
        }

        // (a ByteArrayOutputStream's writes never fail)
        Out u8(int v) {
            bytes.write(v);
            return this;
        }

        Out i32(int v) {
            try { to.writeInt(v); } catch (IOException e) { }
            return this;
        }

        Out i64(long v) {
            try { to.writeLong(v); } catch (IOException e) { }
            return this;
        }

        Out data(byte[] v) {
            i32(v.length);
            bytes.write(v, 0, v.length);
            return this;
        }

        Out text(String s) {
            return data(s == null ? new byte[0] : s.getBytes(StandardCharsets.UTF_8));
        }

        Out flag(boolean v) {
            return u8(v ? 1 : 0);
        }

        // (Java's milliseconds, rain's nanoseconds)
        Out time(long milliseconds) {
            return i64(milliseconds * 1000000L);
        }

        byte[] done() {
            return bytes.toByteArray();
        }
    }

    static byte[] data(ByteBuffer in) {
        byte[] b = new byte[in.getInt()];
        in.get(b);
        return b;
    }

    static String text(ByteBuffer in) {
        return new String(data(in), StandardCharsets.UTF_8);
    }

    static Out good() {
        return new Out(1);
    }

    // An answer that's only that it was done.
    static byte[] done() {
        return good().flag(true).done();
    }

    static byte[] failure(int kind, int code, String said) {
        return new Out(0).u8(kind).i32(code).text(said).done();
    }

    ////////////////////////////////
    // Calls and their answers

    interface Work {
        void run(Activity a, ByteBuffer in, int call) throws Exception;
    }

    // A call's work done on the activity's thread, which Google's libraries
    // want for what they show.
    static byte[] ask(byte[] request, final Work work) {
        final ByteBuffer in = ByteBuffer.wrap(request);
        final int call = in.getInt();
        // (0: a call the program wants no answer to)
        if (call != 0) {
            synchronized (answers) {
                asked.add(call);
            }
        }
        ui.post(new Runnable() {
            @Override
            public void run() {
                Activity a = RainActivity.current;
                if (a == null) {
                    answer(call, failure(UNAVAILABLE, 0, "the app's activity has ended"));
                    return;
                }
                try {
                    work.run(a, in, call);
                }
                catch (Exception e) {
                    answer(call, failed(e));
                }
            }
        });
        return null;
    }

    static void answer(int call, byte[] value) {
        if (call == 0) {
            if (value[0] == 0) {
                ByteBuffer in = ByteBuffer.wrap(value, 6, value.length - 6);
                android.util.Log.w("Google_Play", text(in));
            }
            return;
        }
        synchronized (answers) {
            if (asked.remove(call)) {
                answers.put(call, value);
            }
        }
        RainActivity.wakeProgram();
    }

    static void event(byte[] value) {
        synchronized (answers) {
            events.add(value);
        }
        RainActivity.wakeProgram();
    }

    // The answer to a call, once: null while it's still to come.
    public static byte[] take(byte[] request) {
        int call = ByteBuffer.wrap(request).getInt();
        synchronized (answers) {
            byte[] a = answers.remove(call);
            if (a == null && !asked.contains(call)) {
                return failure(GONE, 0, "this call's result was taken already");
            }
            return a;
        }
    }

    public static byte[] nextEvent(byte[] request) {
        synchronized (answers) {
            return events.poll();
        }
    }

    public static byte[] start(byte[] request) {
        final Activity a = RainActivity.current;
        if (a == null) {
            return null;
        }
        final Context context = a.getApplicationContext();
        ui.post(new Runnable() {
            @Override
            public void run() {
                started = true;
                told.clear();
                if (billing == null) {
                    billing = BillingClient.newBuilder(context)
                        .setListener(new PurchasesUpdatedListener() {
                            @Override
                            public void onPurchasesUpdated(BillingResult r, List<Purchase> list) {
                                bought(r, list);
                            }
                        })
                        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans().build())
                        .enableAutoServiceReconnection()
                        .build();
                }
                lookForPurchases();
            }
        });
        return new byte[] {1};
    }

    public static byte[] stop(byte[] request) {
        synchronized (answers) {
            asked.clear();
            answers.clear();
            events.clear();
        }
        ui.post(new Runnable() {
            @Override
            public void run() {
                started = false;
                buying = 0;
                waiting.clear();
                if (billing != null) {
                    billing.endConnection();
                    billing = null;
                    connecting = false;
                }
            }
        });
        return null;
    }

    ////////////////////////////////
    // Google's failures, as the module names them

    static byte[] failed(Exception e) {
        int code = 0;
        int kind = FAILED;
        if (e instanceof ApiException) {
            code = ((ApiException) e).getStatusCode();
            switch (code) {
                case CommonStatusCodes.CANCELED:
                    kind = CANCELLED;
                    break;
                case CommonStatusCodes.SIGN_IN_REQUIRED:
                case CommonStatusCodes.INVALID_ACCOUNT:
                    kind = NOT_SIGNED_IN;
                    break;
                case CommonStatusCodes.NETWORK_ERROR:
                case CommonStatusCodes.TIMEOUT:
                case GamesClientStatusCodes.NETWORK_ERROR_NO_DATA:
                case GamesClientStatusCodes.NETWORK_ERROR_OPERATION_FAILED:
                    kind = NETWORK;
                    break;
                case CommonStatusCodes.API_NOT_CONNECTED:
                    kind = UNAVAILABLE;
                    break;
                case CommonStatusCodes.DEVELOPER_ERROR:
                case GamesClientStatusCodes.APP_MISCONFIGURED:
                case GamesClientStatusCodes.GAME_NOT_FOUND:
                case GamesClientStatusCodes.LICENSE_CHECK_FAILED:
                    kind = MISCONFIGURED;
                    break;
                case GamesClientStatusCodes.ACHIEVEMENT_UNKNOWN:
                case GamesClientStatusCodes.SNAPSHOT_NOT_FOUND:
                    kind = NOT_FOUND;
                    break;
            }
        }
        String said = e.getMessage();
        return failure(kind, code, said == null ? e.toString() : said);
    }

    static byte[] failed(BillingResult r) {
        int kind = FAILED;
        switch (r.getResponseCode()) {
            case BillingClient.BillingResponseCode.USER_CANCELED:
                kind = CANCELLED;
                break;
            case BillingClient.BillingResponseCode.NETWORK_ERROR:
                kind = NETWORK;
                break;
            case BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE:
            case BillingClient.BillingResponseCode.SERVICE_DISCONNECTED:
            case BillingClient.BillingResponseCode.BILLING_UNAVAILABLE:
            case BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED:
                kind = UNAVAILABLE;
                break;
            case BillingClient.BillingResponseCode.ITEM_UNAVAILABLE:
                kind = NOT_FOUND;
                break;
            case BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED:
                kind = ALREADY_OWNED;
                break;
            case BillingClient.BillingResponseCode.ITEM_NOT_OWNED:
                kind = NOT_OWNED;
                break;
            case BillingClient.BillingResponseCode.DEVELOPER_ERROR:
                kind = MISCONFIGURED;
                break;
        }
        return failure(kind, r.getResponseCode(), r.getDebugMessage());
    }

    static boolean ok(BillingResult r) {
        return r.getResponseCode() == BillingClient.BillingResponseCode.OK;
    }

    ////////////////////////////////
    // Purchases

    // Work for the Play Store's billing service, once it's connected.
    static abstract class Billed {
        final int call;

        Billed(int call) {
            this.call = call;
        }

        abstract void run();
    }

    static void billed(Billed work) {
        if (billing == null) {
            answer(work.call, failure(UNAVAILABLE, 0, "Google_Play has stopped"));
            return;
        }
        if (billing.isReady()) {
            work.run();
            return;
        }
        waiting.add(work);
        if (connecting) {
            return;
        }
        connecting = true;
        billing.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(final BillingResult r) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        connecting = false;
                        ArrayList<Billed> all = new ArrayList<Billed>(waiting);
                        waiting.clear();
                        for (Billed b : all) {
                            if (ok(r) && billing != null) {
                                b.run();
                            }
                            else {
                                answer(b.call, failed(r));
                            }
                        }
                    }
                });
            }

            @Override
            public void onBillingServiceDisconnected() {
            }
        });
    }

    static String kind(int k) {
        return k == 1 ? BillingClient.ProductType.SUBS : BillingClient.ProductType.INAPP;
    }

    static void write(Out o, Purchase p) {
        o.text(p.getPurchaseToken());
        o.i32(p.getProducts().size());
        for (String id : p.getProducts()) {
            o.text(id);
        }
        o.u8(p.getPurchaseState() == Purchase.PurchaseState.PURCHASED ? 1 : p.getPurchaseState() == Purchase.PurchaseState.PENDING ? 2 : 0);
        o.flag(p.isAcknowledged());
        o.flag(p.isAutoRenewing());
        o.i64(p.getQuantity());
        o.text(p.getOrderId());
        o.time(p.getPurchaseTime());
        o.text(p.getOriginalJson());
        o.text(p.getSignature());
    }

    static byte[] list(List<Purchase> all) {
        Out o = good();
        o.i32(all.size());
        for (Purchase p : all) {
            write(o, p);
        }
        return o.done();
    }

    // The program told of each purchase that's paid for but not finished
    // (acknowledged or consumed), or waiting to be paid for: once each, until
    // it changes.
    static void tell(List<Purchase> list) {
        for (Purchase p : list) {
            int state = p.getPurchaseState();
            Integer before = told.get(p.getPurchaseToken());
            boolean paid = state == Purchase.PurchaseState.PURCHASED;
            if (before != null && before == state || paid && p.isAcknowledged() || state == Purchase.PurchaseState.UNSPECIFIED_STATE) {
                continue;
            }
            told.put(p.getPurchaseToken(), state);
            Out o = new Out(paid ? PURCHASED : PURCHASE_PENDING);
            write(o, p);
            event(o.done());
        }
    }

    static void lookForPurchases() {
        for (int k = 0; k < 2; k += 1) {
            final int wanted = k;
            billed(new Billed(0) {
                @Override
                void run() {
                    billing.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(kind(wanted)).build(), (r, all) -> ui.post(() -> {
                        if (ok(r) && started) {
                            tell(all);
                        }
                    }));
                }
            });
        }
    }

    // The Play Store's purchase sheet has gone, or a purchase changed.
    static void bought(final BillingResult r, final List<Purchase> list) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                List<Purchase> all = list == null ? new ArrayList<Purchase>() : list;
                if (ok(r)) {
                    tell(all);
                }
                if (buying != 0) {
                    answer(buying, ok(r) ? list(all) : failed(r));
                    buying = 0;
                }
            }
        });
    }

    static void write(Out o, String text, long micros, String currency, String period, int cycles, int repeats) {
        o.text(text).i64(micros).text(currency).text(period).i32(cycles).u8(repeats);
    }

    static void write(Out o, ProductDetails d) {
        boolean subscription = d.getProductType().equals(BillingClient.ProductType.SUBS);
        o.text(d.getProductId()).u8(subscription ? 1 : 0).text(d.getName()).text(d.getTitle()).text(d.getDescription());
        List<ProductDetails.OneTimePurchaseOfferDetails> once = d.getOneTimePurchaseOfferDetailsList();
        List<ProductDetails.SubscriptionOfferDetails> plans = d.getSubscriptionOfferDetails();
        if (subscription && plans != null) {
            o.i32(plans.size());
            for (ProductDetails.SubscriptionOfferDetails s : plans) {
                o.text(s.getOfferToken()).text(s.getOfferId()).text(s.getBasePlanId());
                List<ProductDetails.PricingPhase> phases = s.getPricingPhases().getPricingPhaseList();
                o.i32(phases.size());
                for (ProductDetails.PricingPhase p : phases) {
                    write(o, p.getFormattedPrice(), p.getPriceAmountMicros(), p.getPriceCurrencyCode(), p.getBillingPeriod(), p.getBillingCycleCount(), p.getRecurrenceMode());
                }
            }
        }
        else if (!subscription && once != null) {
            o.i32(once.size());
            for (ProductDetails.OneTimePurchaseOfferDetails s : once) {
                o.text(s.getOfferToken()).text(s.getOfferId()).text(s.getPurchaseOptionId());
                o.i32(1);
                write(o, s.getFormattedPrice(), s.getPriceAmountMicros(), s.getPriceCurrencyCode(), "", 1, 3);
            }
        }
        else {
            o.i32(0);
        }
    }

    public static byte[] products(byte[] request) {
        return ask(request, (a, in, call) -> {
            final String type = kind(in.get());
            final ArrayList<QueryProductDetailsParams.Product> wanted = new ArrayList<QueryProductDetailsParams.Product>();
            for (int n = in.getInt(); n > 0; n -= 1) {
                wanted.add(QueryProductDetailsParams.Product.newBuilder().setProductId(text(in)).setProductType(type).build());
            }
            if (wanted.isEmpty()) {
                answer(call, good().i32(0).done());
                return;
            }
            billed(new Billed(call) {
                @Override
                void run() {
                    billing.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(wanted).build(), (r, found) -> ui.post(() -> {
                        if (!ok(r)) {
                            answer(call, failed(r));
                            return;
                        }
                        Out o = good();
                        List<ProductDetails> all = found.getProductDetailsList();
                        o.i32(all.size());
                        for (ProductDetails d : all) {
                            products.put(d.getProductId(), d);
                            write(o, d);
                        }
                        answer(call, o.done());
                    }));
                }
            });
        });
    }

    public static byte[] buy(byte[] request) {
        return ask(request, (a, in, call) -> {
            final String id = text(in);
            final String offer = text(in);
            final String account = text(in);
            billed(new Billed(call) {
                @Override
                void run() {
                    ProductDetails d = products.get(id);
                    Activity now = RainActivity.current;
                    if (d == null || now == null) {
                        answer(call, failure(d == null ? NOT_FOUND : UNAVAILABLE, 0, d == null ? "products hasn't given " + id : "the app's activity has ended"));
                        return;
                    }
                    BillingFlowParams.ProductDetailsParams.Builder one = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d);
                    if (!offer.isEmpty()) {
                        one.setOfferToken(offer);
                    }
                    ArrayList<BillingFlowParams.ProductDetailsParams> list = new ArrayList<BillingFlowParams.ProductDetailsParams>();
                    list.add(one.build());
                    BillingFlowParams.Builder flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(list);
                    if (!account.isEmpty()) {
                        flow.setObfuscatedAccountId(account);
                    }
                    if (buying != 0) {
                        answer(buying, failure(CANCELLED, 0, "another purchase was begun"));
                    }
                    buying = call;
                    BillingResult r = billing.launchBillingFlow(now, flow.build());
                    if (!ok(r) && buying == call) {
                        buying = 0;
                        answer(call, failed(r));
                    }
                }
            });
        });
    }

    public static byte[] owned(byte[] request) {
        return ask(request, (a, in, call) -> {
            final String type = kind(in.get());
            billed(new Billed(call) {
                @Override
                void run() {
                    billing.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build(), (r, all) -> answer(call, ok(r) ? list(all) : failed(r)));
                }
            });
        });
    }

    public static byte[] acknowledge(byte[] request) {
        return ask(request, (a, in, call) -> {
            final String token = text(in);
            billed(new Billed(call) {
                @Override
                void run() {
                    billing.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build(), r -> answer(call, ok(r) ? done() : failed(r)));
                }
            });
        });
    }

    public static byte[] consume(byte[] request) {
        return ask(request, (a, in, call) -> {
            final String token = text(in);
            billed(new Billed(call) {
                @Override
                void run() {
                    billing.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(token).build(), (r, t) -> answer(call, ok(r) ? done() : failed(r)));
                }
            });
        });
    }

    ////////////////////////////////
    // Play Games

    interface Shown<T> {
        byte[] of(T value) throws Exception;
    }

    static <T> void when(int call, Task<T> task, Shown<T> shown) {
        task.addOnCompleteListener(t -> {
            byte[] value;
            try {
                if (t.isSuccessful()) {
                    value = shown.of(t.getResult());
                }
                else {
                    Exception e = t.getException();
                    value = e == null ? failure(CANCELLED, 0, "cancelled") : failed(e);
                }
            }
            catch (Exception e) {
                value = failed(e);
            }
            answer(call, value);
        });
    }

    static byte[] askGames(byte[] request, Work work) {
        return ask(request, (a, in, call) -> {
            if (!games) {
                answer(call, failure(MISCONFIGURED, 0, "the program gives no game's id: #import Google_Play(APP_ID: \"...\")"));
                return;
            }
            work.run(a, in, call);
        });
    }

    static <T> T value(AnnotatedData<T> data) throws Exception {
        T v = data.get();
        if (v == null) {
            throw new Exception("Play Games gave nothing");
        }
        return v;
    }

    public static byte[] signedIn(byte[] request) {
        return askGames(request, (a, in, call) -> when(call, PlayGames.getGamesSignInClient(a).isAuthenticated(), r -> good().flag(r.isAuthenticated()).done()));
    }

    public static byte[] signIn(byte[] request) {
        return askGames(request, (a, in, call) -> when(call, PlayGames.getGamesSignInClient(a).signIn(), r -> good().flag(r.isAuthenticated()).done()));
    }

    public static byte[] serverCode(byte[] request) {
        return askGames(request, (a, in, call) -> when(call, PlayGames.getGamesSignInClient(a).requestServerSideAccess(text(in), in.get() != 0), code -> good().text(code).done()));
    }

    public static byte[] player(byte[] request) {
        return askGames(request, (a, in, call) -> when(call, PlayGames.getPlayersClient(a).getCurrentPlayer(), (Player p) -> good().text(p.getPlayerId()).text(p.getDisplayName()).done()));
    }

    // (these four go to Play Games' own store, which sends them on when it
    // can, offline too: the answer's only that they were given it)
    public static byte[] unlock(byte[] request) {
        return askGames(request, (a, in, call) -> {
            PlayGames.getAchievementsClient(a).unlock(text(in));
            answer(call, done());
        });
    }

    public static byte[] reveal(byte[] request) {
        return askGames(request, (a, in, call) -> {
            PlayGames.getAchievementsClient(a).reveal(text(in));
            answer(call, done());
        });
    }

    public static byte[] steps(byte[] request) {
        return askGames(request, (a, in, call) -> {
            String id = text(in);
            int count = in.getInt();
            if (in.get() != 0) {
                PlayGames.getAchievementsClient(a).increment(id, count);
            }
            else {
                PlayGames.getAchievementsClient(a).setSteps(id, count);
            }
            answer(call, done());
        });
    }

    public static byte[] submitScore(byte[] request) {
        return askGames(request, (a, in, call) -> {
            String board = text(in);
            long score = in.getLong();
            String tag = text(in);
            if (tag.isEmpty()) {
                PlayGames.getLeaderboardsClient(a).submitScore(board, score);
            }
            else {
                PlayGames.getLeaderboardsClient(a).submitScore(board, score, tag);
            }
            answer(call, done());
        });
    }

    public static byte[] achievements(byte[] request) {
        return askGames(request, (a, in, call) -> when(call, PlayGames.getAchievementsClient(a).load(in.get() != 0), data -> {
            AchievementBuffer all = value(data);
            try {
                Out o = good().i32(all.getCount());
                for (Achievement x : all) {
                    boolean counted = x.getType() == Achievement.TYPE_INCREMENTAL;
                    o.text(x.getAchievementId()).text(x.getName()).text(x.getDescription());
                    o.u8(x.getState());
                    o.i64(counted ? x.getCurrentSteps() : 0).i64(counted ? x.getTotalSteps() : 0).i64(x.getXpValue());
                }
                return o.done();
            }
            finally {
                all.release();
            }
        }));
    }

    static byte[] shown(Intent i) throws Exception {
        Activity a = RainActivity.current;
        if (a == null) {
            return failure(UNAVAILABLE, 0, "the app's activity has ended");
        }
        a.startActivityForResult(i, SCREEN_REQUEST);
        return done();
    }

    public static byte[] showAchievements(byte[] request) {
        return askGames(request, (a, in, call) -> when(call, PlayGames.getAchievementsClient(a).getAchievementsIntent(), RainPlay::shown));
    }

    public static byte[] showLeaderboard(byte[] request) {
        return askGames(request, (a, in, call) -> {
            LeaderboardsClient boards = PlayGames.getLeaderboardsClient(a);
            String board = text(in);
            when(call, board.isEmpty() ? boards.getAllLeaderboardsIntent() : boards.getLeaderboardIntent(board), RainPlay::shown);
        });
    }

    public static byte[] scores(byte[] request) {
        return askGames(request, (a, in, call) -> {
            LeaderboardsClient boards = PlayGames.getLeaderboardsClient(a);
            String board = text(in);
            int span = in.get();
            int who = in.get() != 0 ? LeaderboardVariant.COLLECTION_FRIENDS : LeaderboardVariant.COLLECTION_PUBLIC;
            int count = in.getInt();
            boolean around = in.get() != 0;
            when(call, around ? boards.loadPlayerCenteredScores(board, span, who, count) : boards.loadTopScores(board, span, who, count), data -> {
                LeaderboardsClient.LeaderboardScores all = value(data);
                try {
                    Out o = good().i32(all.getScores().getCount());
                    for (LeaderboardScore s : all.getScores()) {
                        Player p = s.getScoreHolder();
                        o.i64(s.getRank()).text(s.getDisplayRank()).i64(s.getRawScore()).text(s.getDisplayScore());
                        o.text(p == null ? "" : p.getPlayerId()).text(s.getScoreHolderDisplayName()).text(s.getScoreTag()).time(s.getTimestampMillis());
                    }
                    return o.done();
                }
                finally {
                    all.release();
                }
            });
        });
    }

    ////////////////////////////////
    // Saved games

    // Google_Play.rain's Keep, as SnapshotsClient's RESOLUTION_POLICY_, from 1.
    static int policy(ByteBuffer in) {
        return in.get() + 1;
    }

    public static byte[] save(byte[] request) {
        return askGames(request, (a, in, call) -> {
            final SnapshotsClient saves = PlayGames.getSnapshotsClient(a);
            String name = text(in);
            final byte[] contents = data(in);
            final SnapshotMetadataChange change = new SnapshotMetadataChange.Builder().setDescription(text(in)).setPlayedTimeMillis(in.getLong() / 1000000L).setProgressValue(in.getLong()).build();
            Task<SnapshotMetadata> saved = saves.open(name, true, policy(in)).onSuccessTask(opened -> {
                Snapshot s = opened.getData();
                if (s == null || !s.getSnapshotContents().writeBytes(contents)) {
                    throw new IOException("the saved game couldn't be written");
                }
                return saves.commitAndClose(s, change);
            });
            when(call, saved, m -> done());
        });
    }

    public static byte[] load(byte[] request) {
        return askGames(request, (a, in, call) -> {
            final SnapshotsClient saves = PlayGames.getSnapshotsClient(a);
            when(call, saves.open(text(in), false, policy(in)), opened -> {
                Snapshot s = opened.getData();
                if (s == null) {
                    throw new IOException("the saved game couldn't be read");
                }
                byte[] contents = s.getSnapshotContents().readFully();
                saves.discardAndClose(s);
                return good().data(contents).done();
            });
        });
    }

    static void write(Out o, SnapshotMetadata m) {
        o.text(m.getUniqueName()).text(m.getDescription()).time(m.getLastModifiedTimestamp()).time(Math.max(0, m.getPlayedTime())).i64(Math.max(0, m.getProgressValue())).text(m.getDeviceName());
    }

    public static byte[] savedGames(byte[] request) {
        return askGames(request, (a, in, call) -> when(call, PlayGames.getSnapshotsClient(a).load(in.get() != 0), data -> {
            SnapshotMetadataBuffer all = value(data);
            try {
                Out o = good().i32(all.getCount());
                for (SnapshotMetadata m : all) {
                    write(o, m);
                }
                return o.done();
            }
            finally {
                all.release();
            }
        }));
    }

    public static byte[] deleteSave(byte[] request) {
        return askGames(request, (a, in, call) -> {
            final SnapshotsClient saves = PlayGames.getSnapshotsClient(a);
            Task<String> gone = saves.open(text(in), false, SnapshotsClient.RESOLUTION_POLICY_MOST_RECENTLY_MODIFIED).onSuccessTask(opened -> {
                Snapshot s = opened.getData();
                if (s == null) {
                    throw new IOException("the saved game couldn't be opened");
                }
                SnapshotMetadata m = s.getMetadata().freeze();
                return saves.discardAndClose(s).onSuccessTask(closed -> saves.delete(m));
            });
            when(call, gone, id -> done());
        });
    }

    ////////////////////////////////
    // A rating

    public static byte[] review(byte[] request) {
        return ask(request, (a, in, call) -> {
            final ReviewManager m = ReviewManagerFactory.create(a);
            when(call, m.requestReviewFlow().onSuccessTask(info -> m.launchReviewFlow(a, info)), v -> done());
        });
    }

    private RainPlay() {
    }
}
