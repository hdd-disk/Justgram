package it.belloworld.mercurygram.push;

import org.telegram.messenger.PushListenerController;

/**
 * Minimal no-op UnifiedPush provider.
 *
 * The full UnifiedPush integration depends on classes/fields that are not present in
 * this tree, so keep a compilable stub that behaves like the FOSS Google provider.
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
    }

    @Override
    public int getPushType() {
        return PushListenerController.PUSH_TYPE_FIREBASE;
    }

    public static void resetRegistrationBackoff() {
    }

    public static void ensureRegistered() {
    }

    public static void applyDisabled() {
    }

    public static void switchDistributor(String distributor) {
    }

    public static void reregisterCurrent() {
    }

    public static void revokeServerTokens() {
    }
}
