package it.belloworld.mercurygram.push;

import android.os.SystemClock;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.PushListenerController;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;

import static org.telegram.messenger.PushListenerController.PUSH_TYPE_FIREBASE;
import org.unifiedpush.android.connector.UnifiedPush;

import java.util.List;

/**
 * UnifiedPush-backed push provider plus the Simple Push (token_type=4)
 * registration helpers. Selected by ApplicationLoaderImpl.onCreatePushProvider,
 * replacing the no-op Google provider of the FOSS build.
 */
public final class UnifiedPushListenerServiceProvider implements PushListenerController.IPushListenerServiceProvider {
    public static final UnifiedPushListenerServiceProvider INSTANCE = new UnifiedPushListenerServiceProvider();

    private UnifiedPushListenerServiceProvider() {}

    @Override
    public boolean hasServices() {
        return false;
    }

    @Override
    public String getLogTitle() {
        return "UnifiedPush";
    }

    @Override
    public void onRequestPushToken() {
        String currentPushString = SharedConfig.pushString;
        if (!TextUtils.isEmpty(currentPushString)) {
            if (BuildVars.DEBUG_PRIVATE_VERSION && BuildVars.LOGS_ENABLED) {
                FileLog.d("UnifiedPush endpoint = " + currentPushString);
            }
        } else {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.d("No UnifiedPush string found");
            }
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                SharedConfig.pushStringGetTimeStart = SystemClock.elapsedRealtime();
                SharedConfig.saveConfig();
                if (UnifiedPush.getAckDistributor(ApplicationLoader.applicationContext) == null) {
                    // The embedded FCM distributor is our own package, so it is always in
                    // this list. Picking it silently would route push metadata through
                    // Google without the user ever asking, so it is only ever selected
                    // explicitly in the settings. Once it is selected, leave it alone: its
                    // acknowledgement needs a Play Services round trip, and falling back to
                    // another distributor meanwhile would undo the user's explicit choice.
                    String ownPackage = ApplicationLoader.applicationContext.getPackageName();
                    if (SharedConfig.mgEmbeddedFcmChosen
                            && MgEmbeddedFcmDistributor.isAvailable(ApplicationLoader.applicationContext)) {
                        // Writing back a choice the user already made through the warning dialog,
                        // not an auto-pick: the connector clears the saved distributor whenever it
                        // drops the registration, and nothing else puts it back.
                        UnifiedPush.saveDistributor(ApplicationLoader.applicationContext, ownPackage);
                    } else if (!ownPackage.equals(UnifiedPush.getSavedDistributor(ApplicationLoader.applicationContext))) {
                        List<String> distributors = UnifiedPush.getDistributors(ApplicationLoader.applicationContext);
                        for (String distributor : distributors) {
                            if (!ownPackage.equals(distributor)) {
                                UnifiedPush.saveDistributor(ApplicationLoader.applicationContext, distributor);
                                break;
                            }
                        }
                    }
                }
                UnifiedPushReceiver.log("register -> " + UnifiedPush.getSavedDistributor(ApplicationLoader.applicationContext));
                UnifiedPush.register(
                        ApplicationLoader.applicationContext,
                        "default",
                        "Mercurygram WebPush",
                        null
                );
                Utilities.globalQueue.postRunnable(
                        UnifiedPushListenerServiceProvider::checkAckTimeout, ACK_TIMEOUT_MS);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        });
    }

    /**
     * A distributor answers register() with either an endpoint or a failure, and both paths log
     * and reschedule. Silence is the third outcome and the only one nothing used to notice.
     */
    private static void checkAckTimeout() {
        if (SharedConfig.disableUnifiedPush
                || UnifiedPush.getAckDistributor(ApplicationLoader.applicationContext) != null) {
            return;
        }
        UnifiedPushReceiver.log("no answer from "
                + UnifiedPush.getSavedDistributor(ApplicationLoader.applicationContext)
                + " after " + ACK_TIMEOUT_MS / 1000 + "s");
        notifyStateChanged();
        // Throttled like every other retry, so this cannot turn into a register() every 30 s:
        // the backoff passes the first time or two and then holds the attempts off.
        ensureRegistered();
    }

    private static void notifyStateChanged() {
        AndroidUtilities.runOnUIThread(() -> {
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (UserConfig.getInstance(a).isClientActivated()) {
                    NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.notificationsSettingsUpdated);
                }
            }
        });
    }

    /**
     * An endpoint arrived, so the next failure starts counting from the short delay again
     * instead of inheriting whatever the previous outage grew the backoff to.
     */
    public static void resetRegistrationBackoff() {
        retryDelayMs = RETRY_MIN_MS;
        lastEnsureMs = -RETRY_MIN_MS;
    }

    /**
     * Re-asserts the registration whenever it is not in a healthy state. The connector drops
     * the saved distributor and the token on every UNREGISTERED (the user deleting the app
     * inside the distributor, a distributor logout, or the connector itself when the saved
     * distributor is momentarily not resolvable) and on every REGISTRATION_FAILED, and nothing
     * else registers again before the next cold start: every NEW_ENDPOINT the distributor
     * sends afterwards carries a token the connector no longer knows and is dropped. Called
     * from MessagesController.getDifference(), the same spot upstream uses to re-assert the
     * push token on reconnect and foreground, so a failed registration is retried as the
     * specification asks (directly after INTERNAL_ERROR, once the network is back after
     * NETWORK) without a listener of its own. Also called from the push watchdog alarm, which
     * is what retries while the app is never opened. Throttled with a growing delay because
     * getDifference() runs per account and on every reconnect.
     */
    public static void ensureRegistered() {
        if (SharedConfig.disableUnifiedPush) {
            return;
        }
        if (UnifiedPush.getAckDistributor(ApplicationLoader.applicationContext) != null
                && !TextUtils.isEmpty(SharedConfig.pushString)) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastEnsureMs < retryDelayMs) {
            return;
        }
        lastEnsureMs = now;
        retryDelayMs = Math.min(retryDelayMs * 2, RETRY_MAX_MS);
        if (INSTANCE.hasServices()) {
            UnifiedPushReceiver.log("retry registration (next in " + retryDelayMs / 1000 + "s)");
            INSTANCE.onRequestPushToken();
        }
    }

    /**
     * Tears down everything the "Disable UnifiedPush" toggle owns: the distributor
     * subscription and both server-side token registrations. Idempotent, so the settings
     * toggle, the ntfy fallback dialog and a repeated call all end in the same state.
     */
    public static void applyDisabled() {
        // Same sentinel ApplicationLoader.initPushServices() writes on its no-push branch, so
        // a live apply and the next cold start agree on the status string.
        SharedConfig.pushStringStatus = "__NO_GOOGLE_PLAY_SERVICES__";
        UnifiedPushReceiver.log("disabled by the user");
        SharedConfig.setMgEmbeddedFcmChosen(false);
        dropCurrentRegistration();
        // unregister() leaves the saved distributor in place, so without this the toggle keeps
        // the app tied to it and the next endpoint announcement finds a distributor it was
        // supposed to have left.
        UnifiedPush.forceRemoveDistributor(ApplicationLoader.applicationContext);
        PushListenerController.sendRegistrationToServer(PushListenerController.PUSH_TYPE_WEB, null);
    }

    /**
     * Moves the subscription to another distributor. The connector's saveDistributor() only
     * stores the new package name, so without the teardown below the old distributor keeps the
     * subscription forever (the app stays listed in it) and Telegram keeps pushing to an
     * endpoint nobody listens to any more.
     */
    public static void switchDistributor(String distributor) {
        // Only a distributor that already answered with an endpoint is left alone: the startup
        // auto-pick saves one without waiting for the answer, so comparing against the saved
        // package alone would turn re-picking a silently dead distributor into a no-op, with no
        // way to retry a failed registration from the settings.
        if (distributor.equals(UnifiedPush.getAckDistributor(ApplicationLoader.applicationContext))) {
            return;
        }
        UnifiedPushReceiver.log("switch -> " + distributor);
        subscribe(distributor);
    }

    /**
     * Asks the distributor in use for a fresh endpoint after something the endpoint is built
     * from changed (the gateway URL, the built-in distributor's VAPID key). The old endpoint
     * has to go first: Telegram would otherwise keep pushing to it, and the FCM endpoint check
     * no longer recognises it once the gateway moved.
     */
    public static void reregisterCurrent() {
        String distributor = UnifiedPush.getSavedDistributor(ApplicationLoader.applicationContext);
        if (distributor == null) {
            return;
        }
        UnifiedPushReceiver.log("re-register -> " + distributor);
        subscribe(distributor);
    }

    /**
     * Drops whatever subscription is live and takes a fresh one from the given distributor.
     * unregister() clears the saved distributor once its last instance goes, so the package has
     * to be written back before registering - otherwise register() has nobody to ask and the
     * app looks like it lost its distributor.
     */
    private static void subscribe(String distributor) {
        dropCurrentRegistration();
        UnifiedPush.saveDistributor(ApplicationLoader.applicationContext, distributor);
        SharedConfig.setMgEmbeddedFcmChosen(
                MgEmbeddedFcmDistributor.isSelf(ApplicationLoader.applicationContext, distributor));
        SharedConfig.setUnifiedPushEndpointUrl("");
        UnifiedPush.register(
                ApplicationLoader.applicationContext,
                "default",
                "Mercurygram WebPush",
                null
        );
    }

    /** Unsubscribes from the current distributor and revokes both server-side tokens. */
    private static void dropCurrentRegistration() {
        UnifiedPush.unregister(ApplicationLoader.applicationContext, "default");
        // Before anything else clears SharedConfig.pushString.
        revokeServerTokens();
    }

    /**
     * Revokes both server-side tokens and clears the local copies. Also what the receiver
     * runs when the distributor drops us: PushListenerController.sendRegistrationToServer(type,
     * null) only nulls the native regId, so without this Telegram would keep pushing to the
     * dead endpoint and ensureRegistered() would keep seeing a token that no longer works.
     */
    public static void revokeServerTokens() {
        unregisterWebPush();
        unregisterSimplePush();
    }

    @Override
    public int getPushType() {
        return PUSH_TYPE_FIREBASE;
    }
}
