package org.justgram.messenger.helpers.profile;

import android.view.View;
import android.widget.LinearLayout;

import org.justgram.messenger.JustgramConfig;
import org.telegram.messenger.AndroidUtilities;

public class ProfileHelper {
    public static boolean useMaterialProfileActions() {
        return JustgramConfig.materialProfileActions;
    }

    public static boolean reduceMotion() {
        return false;
    }

    public static float expandedActionsOffset(
            int playProfileAnimation,
            float avatarAnimationProgress,
            float currentExpandAnimatorValue,
            boolean openAnimationInProgress
    ) {
        return 0f;
    }

    public static void applyMaterialActionsLayout(LinearLayout row, int width) {
        if (!useMaterialProfileActions()) return;
        java.util.ArrayList<View> actions = new java.util.ArrayList<>();
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child.getVisibility() != View.GONE) {
                actions.add(child);
            }
        }
        int gap = AndroidUtilities.dp(7f);
        int slots = Math.max(4, actions.size());
        int actionWidth = Math.min((width - gap * (slots - 1)) / slots, AndroidUtilities.dp(112f));
        for (int index = 0; index < actions.size(); index++) {
            View action = actions.get(index);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) action.getLayoutParams();
            lp.width = actionWidth;
            lp.height = LinearLayout.LayoutParams.WRAP_CONTENT;
            lp.weight = 0f;
            lp.rightMargin = index == actions.size() - 1 ? 0 : gap;
        }
    }
}
