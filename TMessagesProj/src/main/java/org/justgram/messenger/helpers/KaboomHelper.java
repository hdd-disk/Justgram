package org.justgram.messenger.helpers;

import android.app.ActivityManager;
import android.content.Context;

import org.telegram.messenger.FileLog;

public class KaboomHelper {

    /**
     * Destroys all application data. This kills the process and cannot be undone.
     */
    public static void kaboom(Context context) {
        try {
            ((ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE)).clearApplicationUserData();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
