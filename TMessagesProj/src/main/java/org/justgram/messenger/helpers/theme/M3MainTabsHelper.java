package org.justgram.messenger.helpers.theme;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.view.View;
import android.widget.FrameLayout;

import org.justgram.messenger.JustgramConfig;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.MainTabsLayout;

import me.vkryl.android.AnimatorUtils;

public class M3MainTabsHelper {
    public static final int BAR_HEIGHT = 64;
    public static final int COMPACT_BAR_HEIGHT = 48;
    public static final float VERTICAL_PADDING = 6f;
    public static final float INDICATOR_WIDTH = 56f;
    public static final float INDICATOR_HEIGHT = 32f;
    public static final float ICON_SIZE = 24f;
    public static final float ICON_LABEL_SPACE = 4f;
    public static final float LABEL_HEIGHT = 16f;
    public static final float LABEL_TOP_MARGIN = VERTICAL_PADDING + INDICATOR_HEIGHT + ICON_LABEL_SPACE;
    public static final float BADGE_SIZE = 16f;
    public static final float BADGE_HORIZONTAL_OFFSET = 12f;
    public static final float BADGE_VERTICAL_OFFSET = 14f;
    public static final float BADGE_CENTER_X_OFFSET = ICON_SIZE / 2f - (BADGE_HORIZONTAL_OFFSET - BADGE_SIZE / 2f);
    public static final int SCRIM_RADIUS = 16;
    public static final int DIVIDER_HEIGHT_PX = 1;

    private static final float INDICATOR_ALPHA = 0.2f;
    private static final float INDICATOR_APPEAR_SCALE_X = 0.92f;
    private static final float SCRIM_INSET = 4f;
    private static final float RIPPLE_ALPHA = 0.1f;
    private static final int TAB_SCRIM_RADIUS = 28;

    public static boolean isEnabled() {
        return JustgramConfig.m3BottomTabs;
    }

    public static int getMainTabsHeight() {
        return isEnabled() ? BAR_HEIGHT : DialogsActivity.MAIN_TABS_HEIGHT;
    }

    public static int getMainTabsMargin() {
        return isEnabled() ? 0 : DialogsActivity.MAIN_TABS_MARGIN;
    }

    public static int getMainTabsHeightWithMargins() {
        return getMainTabsHeight() + getMainTabsMargin() * 2;
    }

    public static int getMainTabsBottomOffset(int navigationBarHeight) {
        return isEnabled() ? 0 : navigationBarHeight + AndroidUtilities.dp(getMainTabsMargin());
    }

    public static int getMainTabsBlurHeight(int navigationBarHeight) {
        return AndroidUtilities.dp(getMainTabsHeight()) + (isEnabled() ? navigationBarHeight : 0);
    }

    public static int getBarHeight() {
        return BAR_HEIGHT;
    }

    private static float indicatorCenterY() {
        if (JustgramConfig.hideTabsSubtitles) {
            return BAR_HEIGHT / 2f;
        }
        return VERTICAL_PADDING + INDICATOR_HEIGHT / 2f;
    }

    public static float getIconTopMargin() {
        return indicatorCenterY() - ICON_SIZE / 2f;
    }

    public static float getBadgeCenterY() {
        return getIconTopMargin() + (BADGE_VERTICAL_OFFSET - BADGE_SIZE / 2f);
    }

    private static final RectF indicatorRect = new RectF();

    public static void drawIndicator(Canvas canvas, Paint paint, float viewWidth, int color, float selectedFactor) {
        final float alpha = AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(selectedFactor);
        final float width = AndroidUtilities.dpf2(INDICATOR_WIDTH);
        final float height = AndroidUtilities.dpf2(INDICATOR_HEIGHT);
        final float cx = viewWidth / 2f;
        final float cy = AndroidUtilities.dpf2(indicatorCenterY());
        indicatorRect.set(cx - width / 2f, cy - height / 2f, cx + width / 2f, cy + height / 2f);
        paint.setColor(Theme.multAlpha(color, INDICATOR_ALPHA * alpha));
        canvas.save();
        canvas.scale(AndroidUtilities.lerp(INDICATOR_APPEAR_SCALE_X, 1f, selectedFactor), 1f, cx, cy);
        canvas.drawRoundRect(indicatorRect, height / 2f, height / 2f, paint);
        canvas.restore();
    }

    public static void applyTabsLayout(MainTabsLayout tabsView) {
        if (!isEnabled()) return;
        tabsView.inu_materialTabs = true;
        tabsView.setMaxWidth(0);
        tabsView.setPadding(0, 0, 0, 0);
    }

    private static class IndicatorMaskDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        @Override
        public void draw(Canvas canvas) {
            final float width = AndroidUtilities.dpf2(INDICATOR_WIDTH);
            final float height = AndroidUtilities.dpf2(INDICATOR_HEIGHT);
            final float cx = getBounds().centerX();
            final float cy = getBounds().top + AndroidUtilities.dpf2(indicatorCenterY());
            rect.set(cx - width / 2f, cy - height / 2f, cx + width / 2f, cy + height / 2f);
            canvas.drawRoundRect(rect, height / 2f, height / 2f, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    public static void applyTabRipple(View tab, int color) {
        if (!isEnabled()) return;
        tab.setForeground(new RippleDrawable(rippleColor(color), null, new IndicatorMaskDrawable()));
    }

    public static void updateTabRipple(View tab, int color) {
        if (tab.getForeground() instanceof RippleDrawable) {
            ((RippleDrawable) tab.getForeground()).setColor(rippleColor(color));
        }
    }

    private static ColorStateList rippleColor(int color) {
        return ColorStateList.valueOf(Theme.multAlpha(color, RIPPLE_ALPHA));
    }

    private static class TopDividerDrawable extends Drawable {
        private int dividerAlpha = 255;

        @Override
        public void draw(Canvas canvas) {
            if (dividerAlpha == 0 || BlurredBackgroundProviderImpl.checkBlurEnabled(null)) return;
            final float top = getBounds().top;
            final Paint paint = Theme.dividerPaint;
            final int paintAlpha = paint.getAlpha();
            paint.setAlpha(paintAlpha * dividerAlpha / 255);
            canvas.drawRect(getBounds().left, top, getBounds().right, top + DIVIDER_HEIGHT_PX, paint);
            paint.setAlpha(paintAlpha);
        }

        @Override
        public void setAlpha(int alpha) {
            if (dividerAlpha == alpha) return;
            dividerAlpha = alpha;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    public static void applyTabsWrapper(FrameLayout wrapper) {
        if (!isEnabled()) return;
        wrapper.setBackground(new TopDividerDrawable());
    }

    public static void setTabsDividerAlpha(FrameLayout wrapper, float alpha) {
        if (wrapper != null && wrapper.getBackground() instanceof TopDividerDrawable) {
            wrapper.getBackground().setAlpha((int) (alpha * 255));
        }
    }

    public static void applyTabsBackground(BlurredBackgroundDrawable background) {
        if (!isEnabled()) return;
        background.setRadius(0f);
        background.setPadding(0);
    }

    public static boolean applyTabsInsets(FrameLayout wrapper, MainTabsLayout tabsView, int left, int right, int bottom) {
        if (!isEnabled()) return false;
        wrapper.setPadding(left, DIVIDER_HEIGHT_PX, right, 0);
        tabsView.setPadding(0, 0, 0, bottom);
        final android.view.ViewGroup.LayoutParams lp = tabsView.getLayoutParams();
        final int height = AndroidUtilities.dp(BAR_HEIGHT) + bottom;
        if (lp.height != height) {
            lp.height = height;
            tabsView.setLayoutParams(lp);
        }
        return true;
    }

    public static Drawable createTabScrimBackground(View anchor, int color) {
        final float radius = isEnabled() ? SCRIM_RADIUS : TAB_SCRIM_RADIUS;
        final ShapeDrawable bg = Theme.createRoundRectDrawable(AndroidUtilities.dp(radius), color);
        bg.getPaint().setShadowLayer(AndroidUtilities.dpf2(6f), 0f, AndroidUtilities.dpf2(1f), Theme.multAlpha(0xFF000000, 0.15f));
        if (isEnabled()) {
            final int inset = AndroidUtilities.dp(SCRIM_INSET) * 2;
            bg.setIntrinsicWidth(anchor.getWidth() - inset);
            bg.setIntrinsicHeight(anchor.getHeight() - inset);
        }
        return bg;
    }
}
