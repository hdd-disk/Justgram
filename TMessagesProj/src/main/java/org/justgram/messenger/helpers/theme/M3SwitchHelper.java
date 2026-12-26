package org.justgram.messenger.helpers.theme;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * Material 3 styling for {@link org.telegram.ui.Components.Switch}, drawn in place of the stock
 * pill+thumb when material3Switches is on.
 */
public class M3SwitchHelper {
    private static final float TRACK_W = 52f;
    private static final float TRACK_H = 32f;
    private static final float TARGET_TRACK_W = 36f;
    private static final float FULL_TRACK_W = TRACK_W;
    private static final float RADIUS = 16f;
    private static final float THUMB_R_OFF = 8f;
    private static final float THUMB_R_ON = 12f;
    private static final float THUMB_CX_OFF = 16f;
    private static final float THUMB_CX_ON = 36f;
    private static final float ICON_SCALE = 0.7f;
    private static final float ICON_NUDGE_UP = 0.5f;
    private static final float CHECK_SCALE = 0.8f;
    private static final float CHECK_NUDGE_RIGHT = 0.5f;
    private static final float ICON_STROKE = 2f;
    private static final float CROSS_STROKE = 1.5f;

    private static final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF rectF = new RectF();
    private static final PorterDuffColorFilter whiteFilter = new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);

    static {
        strokePaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeWidth(AndroidUtilities.dpf2(ICON_STROKE));
    }

    public static void draw(
            int measuredWidth,
            int measuredHeight,
            float progress,
            boolean isChecked,
            int drawIconType,
            float iconProgress,
            Drawable iconDrawable,
            float iconVisibility,
            int trackColorKey,
            int trackCheckedColorKey,
            int thumbCheckedColorKey,
            Theme.ResourcesProvider resourcesProvider,
            Canvas canvas
    ) {
        final int offColor = Theme.getColor(trackColorKey, resourcesProvider);
        final int onColor = Theme.getColor(trackCheckedColorKey, resourcesProvider);
        final int thumbOnColor = Theme.getColor(thumbCheckedColorKey, resourcesProvider);

        final float frameWidthDp = measuredWidth / AndroidUtilities.density;
        float targetW = Math.max(TARGET_TRACK_W, Math.min(FULL_TRACK_W, frameWidthDp - 1f));
        final float scale = AndroidUtilities.dpf2(targetW) / TRACK_W;
        final float trackW = TRACK_W * scale;
        final float h = TRACK_H * scale;
        final float left = (measuredWidth - trackW) / 2f;
        final float top = (measuredHeight - h) / 2f;

        rectF.set(left, top, left + trackW, top + h);
        final float radius = RADIUS * scale;
        if (isChecked) {
            fillPaint.setColor(onColor);
            canvas.drawRoundRect(rectF, radius, radius, fillPaint);
        } else {
            final float sw = AndroidUtilities.dpf2(2f);
            strokePaint.setColor(offColor);
            strokePaint.setStrokeWidth(sw);
            rectF.inset(sw / 2f, sw / 2f);
            canvas.drawRoundRect(rectF, radius - sw / 2f, radius - sw / 2f, strokePaint);
        }

        final float cx = left + scale * (THUMB_CX_OFF + (THUMB_CX_ON - THUMB_CX_OFF) * progress);
        final float cy = top + h / 2f;
        final float rest = scale * (THUMB_R_OFF + (THUMB_R_ON - THUMB_R_OFF) * progress);
        thumbPaint.setColor(isChecked ? thumbOnColor : offColor);
        canvas.drawCircle(cx, cy, rest, thumbPaint);

        final int iconColor = isChecked ? onColor : Color.WHITE;
        if (iconDrawable != null) {
            if (iconDrawable.getColorFilter() != whiteFilter) iconDrawable.setColorFilter(whiteFilter);
            if (iconVisibility > 0f) {
                final boolean needScale = iconVisibility < 1f;
                if (needScale) {
                    canvas.save();
                    canvas.scale(iconVisibility, iconVisibility, cx, cy);
                }
                final int ix = Math.round(cx);
                final int iy = Math.round(cy - AndroidUtilities.dpf2(ICON_NUDGE_UP));
                final int hw = Math.round(iconDrawable.getIntrinsicWidth() * ICON_SCALE / 2f);
                final int hh = Math.round(iconDrawable.getIntrinsicHeight() * ICON_SCALE / 2f);
                iconDrawable.setBounds(ix - hw, iy - hh, ix + hw, iy + hh);
                iconDrawable.draw(canvas);
                if (needScale) canvas.restore();
            }
        } else if (drawIconType == 1) {
            drawCheckmark(canvas, Math.round(cx), Math.round(cy), isChecked, progress, iconColor);
        } else if (drawIconType == 2) {
            drawDot(canvas, Math.round(cx), Math.round(cy), iconProgress, iconColor);
        }
    }

    private static void drawCheckmark(Canvas canvas, int cx0, int cy0, boolean checked, float sizeProgress, int color) {
        final float shape = checked ? 1f : 0f;
        iconPaint.setColor(color);
        iconPaint.setAlpha(255);
        iconPaint.setStrokeWidth(AndroidUtilities.dpf2(CROSS_STROKE + (ICON_STROKE - CROSS_STROKE) * shape));
        final float s = CHECK_SCALE * (THUMB_R_OFF + (THUMB_R_ON - THUMB_R_OFF) * sizeProgress) / THUMB_R_ON;
        final float nudge = AndroidUtilities.dpf2(CHECK_NUDGE_RIGHT) * shape;
        final int tx = cx0 - (int) (AndroidUtilities.dp(10.8f) - AndroidUtilities.dp(1.3f) * shape);
        final int ty = cy0 - (int) (AndroidUtilities.dp(8.5f) - AndroidUtilities.dp(0.5f) * shape);

        final int startX2 = (int) AndroidUtilities.dpf2(4.6f) + tx;
        final int startY2 = (int) (AndroidUtilities.dpf2(9.5f) + ty);
        final int endX2 = startX2 + AndroidUtilities.dp(2f);
        final int endY2 = startY2 + AndroidUtilities.dp(2f);

        int startX = (int) AndroidUtilities.dpf2(7.5f) + tx;
        int startY = (int) (AndroidUtilities.dpf2(5.4f) + ty);
        int endX = startX + AndroidUtilities.dp(7f);
        int endY = startY + AndroidUtilities.dp(7f);

        startX = (int) (startX + (startX2 - startX) * shape);
        startY = (int) (startY + (startY2 - startY) * shape);
        endX = (int) (endX + (endX2 - endX) * shape);
        endY = (int) (endY + (endY2 - endY) * shape);
        canvas.drawLine(fx(cx0, startX, s, nudge), fy(cy0, startY, s), fx(cx0, endX, s, nudge), fy(cy0, endY, s), iconPaint);

        startX = (int) AndroidUtilities.dpf2(7.5f) + tx;
        startY = (int) AndroidUtilities.dpf2(12.5f) + ty;
        endX = startX + AndroidUtilities.dp(7f);
        endY = startY - AndroidUtilities.dp(7f);
        canvas.drawLine(fx(cx0, startX, s, nudge), fy(cy0, startY, s), fx(cx0, endX, s, nudge), fy(cy0, endY, s), iconPaint);
    }

    private static float fx(int cx, int x, float s, float nudge) {
        return cx + (x - cx) * s + nudge;
    }

    private static float fy(int cy, int y, float s) {
        return cy + (y - cy) * s;
    }

    private static void drawDot(Canvas canvas, int cx, int cy, float iconProgress, int color) {
        iconPaint.setColor(color);
        iconPaint.setAlpha((int) (255 * (1f - iconProgress)));
        iconPaint.setStrokeWidth(AndroidUtilities.dpf2(ICON_STROKE));
        canvas.drawLine(cx, cy, cx, cy - AndroidUtilities.dp(5f), iconPaint);
        canvas.save();
        canvas.rotate(-90 * iconProgress, cx, cy);
        canvas.drawLine(cx, cy, cx + AndroidUtilities.dp(4f), cy, iconPaint);
        canvas.restore();
    }
}
