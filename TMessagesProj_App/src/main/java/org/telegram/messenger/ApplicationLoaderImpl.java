package org.telegram.messenger;

public class ApplicationLoaderImpl extends ApplicationLoader {
    @Override
    protected PushListenerController.IPushListenerServiceProvider onCreatePushProvider() {
        return it.belloworld.mercurygram.push.UnifiedPushListenerServiceProvider.INSTANCE;
    }

    @Override
    protected boolean isStandalone() {
        return true;
    }

    @Override
    protected String onGetApplicationId() {
        return BuildVars.PACKAGE_ORIGINAL;
    }
}
