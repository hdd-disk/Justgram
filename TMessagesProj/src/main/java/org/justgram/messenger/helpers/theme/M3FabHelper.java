package org.justgram.messenger.helpers.theme;

import android.graphics.drawable.Drawable;
import android.view.ViewOutlineProvider;

import org.justgram.messenger.JustgramConfig;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.utils.ViewOutlineProviderImpl;
import org.telegram.ui.ActionBar.Theme;

public class M3FabHelper {
    // MD3 standard FAB is 16dp on 56dp; scaled proportionally to TG's 48dp FABs.
    private static final float RADIUS_DP = 14f;

    public static ViewOutlineProvider outlineProvider() {
        if (JustgramConfig.material3Fabs) {
            return ViewOutlineProviderImpl.boundsWithPaddingRoundRect(0, AndroidUtilities.dpf2(RADIUS_DP));
        } else {
            return ViewOutlineProviderImpl.BOUNDS_OVAL;
        }
    }

    public static Drawable makeSelectorBackground(int sizeDp, int accent, int pressed) {
        if (JustgramConfig.material3Fabs) {
            return Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(RADIUS_DP), accent, pressed);
        } else {
            return Theme.createSimpleSelectorCircleDrawable(AndroidUtilities.dp((float) sizeDp), accent, pressed);
        }
    }
}
