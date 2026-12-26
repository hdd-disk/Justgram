package org.justgram.messenger.helpers.theme;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.justgram.messenger.JustgramConfig;
import org.justgram.messenger.helpers.MonetHelper;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedFloat;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.Easings;
import org.telegram.ui.Components.SeekBarView;
import org.telegram.ui.Components.SlideChooseView;

import java.util.WeakHashMap;

/**
 * Material 3 slider rendering (thick track, floating bar handle with a gap, stop indicator),
 * drawn in place of the stock thin-line + circle-thumb sliders.
 */
public class M3SliderHelper {
    private static final float TRACK_HEIGHT = 12f;
    private static final float OUTER_RADIUS = 6f;
    private static final float INNER_RADIUS = 1.5f;
    private static final float GAP = 4f;
    private static final float HANDLE_WIDTH = 3f;
    private static final float HANDLE_WIDTH_PRESSED = 1.5f;
    private static final float HANDLE_HEIGHT = 24f;
    private static final float TICK_RADIUS = 1.5f;
    private static final float DIM_ALPHA = 0.5f;
    private static final float MIN_TICK_SPACING = 16f;
    private static final int MAX_TICK_COUNT = 7;
    private static final float WAVE_LENGTH = 20f;
    private static final float WAVE_AMPLITUDE = 1.5f;
    private static final float WAVE_SPEED = 8f;
    private static final float WAVE_STROKE = 3f;
    private static final float WAVE_HANDLE_WIDTH = 5f;
    private static final float WAVE_HANDLE_HEIGHT = 17f;
    private static final long WAVE_IN_DELAY = 60L;
    private static final long WAVE_IN_DURATION = 800L;
    private static final long WAVE_OUT_DURATION = 550L;
    private static final CubicBezierInterpolator waveInInterpolator = new CubicBezierInterpolator(0.05, 0.7, 0.1, 1.0);
    private static final CubicBezierInterpolator waveOutInterpolator = new CubicBezierInterpolator(0.0, 0.0, 0.0, 1.0);

    private static final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path wavePath = new Path();
    private static final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF rect = new RectF();
    private static final Path path = new Path();
    private static final float[] radii = new float[8];

    static {
        wavePaint.setStyle(Paint.Style.STROKE);
        wavePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    private static class State {
        // parentless on purpose: entries must not reference their key or they never get collected
        final AnimatedFloat handleWidth = new AnimatedFloat(0f, (Runnable) null, 0L, 120L, CubicBezierInterpolator.DEFAULT);
        long lastUpdateTime = 0L;
        boolean wavy = false;
        boolean wavePlaying = false;
        boolean waveVisible = false;
        float waveFrom = 0f;
        float waveTo = 0f;
        long waveAnimStart = 0L;
        float wavePhase = 0f;
        long lastWaveFrameTime = 0L;
    }

    private static final WeakHashMap<View, State> states = new WeakHashMap<>();

    private static boolean enabled() {
        return JustgramConfig.material3Sliders;
    }

    private static State stateFor(View view) {
        State state = states.get(view);
        if (state == null) {
            state = new State();
            states.put(view, state);
        }
        return state;
    }

    private static int inactiveColor(int themed) {
        return resolveColor(themed, Theme.key_player_progressBackground, "monet_secondary_container_", "");
    }

    private static int bufferedColor(int themed) {
        return resolveColor(themed, Theme.key_player_progressCachedBackground, "monet_secondary_", "(a=25)");
    }

    private static int resolveColor(int themed, int key, String tokenPrefix, String modifiers) {
        Theme.ThemeInfo theme = Theme.getActiveTheme();
        if (theme == null) return themed;
        if (!theme.isMonet() || themed != Theme.getColor(key)) return themed;
        // isMonetNight() equivalent in this fork
        String token = tokenPrefix + (theme.isDark() ? "dark" : "light") + modifiers;
        int color = resolveMonetToken(token);
        return color == 0 ? themed : color;
    }

    private static int resolveMonetToken(String raw) {
        try {
            String working = raw.trim();
            int alphaPercent = 100;
            int paren = working.indexOf('(');
            if (paren > 0 && working.endsWith(")")) {
                String mods = working.substring(paren + 1, working.length() - 1);
                working = working.substring(0, paren).trim();
                for (String part : mods.split(",")) {
                    String[] kv = part.split("=");
                    if (kv.length != 2) continue;
                    if ("a".equals(kv[0].trim())) {
                        try {
                            alphaPercent = Math.max(0, Math.min(100, Integer.parseInt(kv[1].trim())));
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
            int color = resolveSemantic(working);
            if (color != 0 && alphaPercent != 100) {
                color = ColorUtils.setAlphaComponent(color, alphaPercent * 255 / 100);
            }
            return color;
        } catch (Exception e) {
            return 0;
        }
    }

    private static int resolveSemantic(String token) {
        try {
            switch (token) {
                case "monet_secondary_container_light":
                    return semanticColor(android.R.color.system_secondary_container_light, "a2_100");
                case "monet_secondary_container_dark":
                    return semanticColor(android.R.color.system_secondary_container_dark, "a2_700");
                case "monet_secondary_light":
                    return semanticColor(android.R.color.system_secondary_light, "a2_600");
                case "monet_secondary_dark":
                    return semanticColor(android.R.color.system_secondary_dark, "a2_200");
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private static int semanticColor(int resId, String fallback) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                return ApplicationLoader.applicationContext.getColor(resId);
            } catch (Exception ignored) {
            }
        }
        return MonetHelper.getColor(fallback, false);
    }

    /**
     * Turns view into a thin wavy playback slider.
     */
    public static void setWavyPlaying(SeekBarView view, boolean playing, boolean animated) {
        State state = stateFor(view);
        state.wavePlaying = playing;
        setWaveVisible(state, playing && !view.isDragging(), state.wavy && animated);
        state.wavy = true;
        state.lastWaveFrameTime = SystemClock.elapsedRealtime();
        view.invalidate();
    }

    private static void setWaveVisible(State state, boolean visible, boolean animated) {
        float target = visible ? 1f : 0f;
        if (!animated) {
            state.waveFrom = target;
            state.waveAnimStart = 0L;
        } else if (state.waveVisible != visible) {
            state.waveFrom = waveFraction(state);
            state.waveAnimStart = SystemClock.elapsedRealtime();
        }
        state.waveVisible = visible;
        state.waveTo = target;
    }

    private static float waveFraction(State state) {
        if (state.waveAnimStart == 0L) return state.waveTo;
        long elapsed = SystemClock.elapsedRealtime() - state.waveAnimStart;
        float t;
        if (state.waveVisible) {
            t = Math.min(1f, Math.max(0L, elapsed - WAVE_IN_DELAY) / (float) WAVE_IN_DURATION);
        } else {
            t = Math.min(1f, elapsed / (float) WAVE_OUT_DURATION);
        }
        if (t >= 1f) {
            state.waveAnimStart = 0L;
            return state.waveTo;
        }
        CubicBezierInterpolator interpolator = state.waveVisible ? waveInInterpolator : waveOutInterpolator;
        return AndroidUtilities.lerp(state.waveFrom, state.waveTo, interpolator.getInterpolation(t));
    }

    private static boolean drawWavy(SeekBarView view, Canvas canvas, State state, float left, float right, float cx, float cy) {
        setWaveVisible(state, state.wavePlaying && !view.isDragging(), true);
        float fraction = waveFraction(state);
        float waveLength = AndroidUtilities.dpf2(WAVE_LENGTH);
        float amplitude = AndroidUtilities.dpf2(WAVE_AMPLITUDE) * fraction;
        float stroke = AndroidUtilities.dpf2(WAVE_STROKE);

        long now = SystemClock.elapsedRealtime();
        boolean scrolling = state.waveVisible;
        if (scrolling) {
            state.wavePhase = (state.wavePhase + (now - state.lastWaveFrameTime) / 1000f * AndroidUtilities.dpf2(WAVE_SPEED)) % waveLength;
        }
        state.lastWaveFrameTime = now;

        wavePaint.setStrokeWidth(stroke);
        wavePaint.setColor(inactiveColor(view.getThemedColor(Theme.key_player_progressBackground)));
        if (right > cx) canvas.drawLine(cx, cy, right, cy, wavePaint);

        if (view.bufferedProgress > 0f) {
            float bufferedRight = Math.min(left + view.bufferedProgress * (right - left), right);
            if (bufferedRight > cx) {
                wavePaint.setColor(bufferedColor(view.getThemedColor(Theme.key_player_progressCachedBackground)));
                canvas.drawLine(cx, cy, bufferedRight, cy, wavePaint);
            }
        }

        int activeColor = view.outerPaint1.getColor();
        wavePaint.setColor(activeColor);
        if (cx > left) {
            float waveStart = left - state.wavePhase - waveLength / 2f;
            float half = waveLength / 2f;
            wavePath.rewind();
            wavePath.moveTo(waveStart, cy + amplitude);
            float x = waveStart;
            float sign = 1f;
            while (x < cx) {
                sign = -sign;
                float midX = x + half / 2f;
                wavePath.cubicTo(midX, cy - sign * amplitude, midX, cy + sign * amplitude, x + half, cy + sign * amplitude);
                x += half;
            }

            float clip = amplitude + stroke;
            canvas.save();
            canvas.clipRect(left, cy - clip, cx, cy + clip);
            canvas.drawPath(wavePath, wavePaint);
            canvas.restore();

            float startY = cy + (float) Math.cos((left - waveStart) / waveLength * 2 * Math.PI) * amplitude;
            canvas.drawPoint(left, startY, wavePaint);
        }

        drawHandle(canvas, cx, cy, AndroidUtilities.dpf2(WAVE_HANDLE_WIDTH), AndroidUtilities.dpf2(WAVE_HANDLE_HEIGHT), activeColor);

        return scrolling || state.waveAnimStart != 0L;
    }

    private static float handleWidth(View view, boolean dragging) {
        AnimatedFloat anim = stateFor(view).handleWidth;
        float width = anim.set(AndroidUtilities.dpf2(dragging ? HANDLE_WIDTH_PRESSED : HANDLE_WIDTH));
        if (anim.isInProgress()) view.invalidate();
        return width;
    }

    public static boolean drawSeekBar(SeekBarView view, Canvas canvas) {
        if (!enabled()) return false;
        if (view.isTwoSided()) return false;

        if (view.timestamps != null && !view.timestamps.isEmpty()) return false;

        int width = view.getMeasuredWidth();
        int span = width - view.selectorWidth;
        if (span <= 0) return true;

        float thumbX = view.thumbX;
        SeekBarView.SeekBarViewDelegate delegate = view.delegate;
        int stepsCount = 0;
        if (view.separatorsCount > 1) {
            stepsCount = view.separatorsCount;
            float step = span / (stepsCount - 1f);
            thumbX = view.animatedThumbX.set(Math.round(thumbX / step) * step);
        } else if (delegate != null && delegate.needVisuallyDivideSteps() && delegate.getStepsCount() > 1) {
            stepsCount = delegate.getStepsCount();
            float step = span / (stepsCount - 1f);
            thumbX = Math.round(thumbX / step) * step;
        }

        float cx = thumbX + view.selectorWidth / 2f;

        boolean invalidate = false;
        if (view.transitionProgress < 1f) {
            float fromCx = view.transitionThumbX + view.selectorWidth / 2f;
            cx = AndroidUtilities.lerp(fromCx, cx, Easings.easeOutQuad.getInterpolation(view.transitionProgress));

            State state = stateFor(view);
            long now = SystemClock.elapsedRealtime();
            long dt = now - state.lastUpdateTime;
            state.lastUpdateTime = now;

            if (dt > 18) dt = 16;
            view.transitionProgress = Math.min(1f, view.transitionProgress + dt / 225f);
            invalidate = true;
        }

        float cy = view.getMeasuredHeight() / 2f;
        float left = view.selectorWidth / 2f;
        float right = width - view.selectorWidth / 2f;

        State state = states.get(view);
        if (state != null && state.wavy) {
            if (drawWavy(view, canvas, state, left, right, cx, cy) || invalidate) view.postInvalidateOnAnimation();
            return true;
        }

        int activeColor = view.outerPaint1.getColor();
        int inactiveColor = inactiveColor(view.getThemedColor(Theme.key_player_progressBackground));
        float hw = handleWidth(view, view.isDragging()) / 2f;
        float gap = AndroidUtilities.dpf2(GAP);
        float outerR = AndroidUtilities.dpf2(OUTER_RADIUS);
        float innerR = AndroidUtilities.dpf2(INNER_RADIUS);

        float dimUntil = view.minProgress >= 0f ? left + view.minProgress * (right - left) : -Float.MAX_VALUE;
        float activeRight = cx - hw - gap;
        float inactiveLeft = cx + hw + gap;
        drawSpan(canvas, left, activeRight, cy, outerR, innerR, activeColor, dimUntil, Float.MAX_VALUE);
        drawSpan(canvas, inactiveLeft, right, cy, innerR, outerR, inactiveColor, -Float.MAX_VALUE, Float.MAX_VALUE);

        if (view.bufferedProgress > 0f) {
            float bufferedRight = left + view.bufferedProgress * (right - left);
            if (bufferedRight > inactiveLeft + 1f) {
                trackPaint.setColor(bufferedColor(view.getThemedColor(Theme.key_player_progressCachedBackground)));
                float endR = bufferedRight >= right - 1f ? outerR : innerR;
                drawRounded(canvas, inactiveLeft, Math.min(bufferedRight, right), cy, innerR, endR, trackPaint);
            }
        }

        int dots = tickCount(stepsCount - 1, right - left);
        if (dots > 0) {
            drawTicks(canvas, left, right, cy, cx, hw, dots, stepsCount - 1,
                    view.getThemedColor(Theme.key_windowBackgroundWhite), activeColor, dimUntil);
        } else {
            drawStopIndicator(canvas, right, cy, inactiveLeft, activeColor);
        }

        drawHandle(canvas, cx, cy, hw * 2f, view.getMeasuredHeight(), activeColor);

        if (invalidate) view.postInvalidateOnAnimation();

        return true;
    }

    public static boolean drawSlideChoose(SlideChooseView view, Canvas canvas) {
        if (!enabled()) return false;

        String[] options = view.optionsStr;
        if (options == null) return false;
        int count = options.length;
        if (count == 0) return true;

        float selectedAnimated = view.selectedIndexAnimatedHolder.set(view.getSelectedIndex());
        float movingAnimated = view.movingAnimatedHolder.set(view.moving ? 1f : 0f);
        float cy = view.getMeasuredHeight() / 2f + AndroidUtilities.dp(11f);
        int stride = view.lineSize + view.gapSize * 2 + view.circleSize;

        float handleW = AndroidUtilities.lerp(
                AndroidUtilities.dpf2(HANDLE_WIDTH),
                AndroidUtilities.dpf2(HANDLE_WIDTH_PRESSED),
                movingAnimated
        );
        float hw = handleW / 2f;
        float cx = centerX(view, 0, selectedAnimated);
        float outerR = AndroidUtilities.dpf2(OUTER_RADIUS);
        float innerR = AndroidUtilities.dpf2(INNER_RADIUS);
        float gap = AndroidUtilities.dpf2(GAP);
        float trackLeft = centerX(view, 0, 0f) - outerR;
        float trackRight = centerX(view, 0, count - 1f) + outerR;
        int activeColor = view.getThemedColor(Theme.key_player_progress);
        int inactiveColor = inactiveColor(view.getThemedColor(Theme.key_player_progressBackground));

        boolean minActive = view.minIndex != Integer.MIN_VALUE && view.minIndex >= 0;
        float dimUntil = minActive ? centerX(view, 0, view.minIndex) : -Float.MAX_VALUE;
        float dimFrom = view.dashedFrom != -1 ? centerX(view, 0, view.dashedFrom) : Float.MAX_VALUE;
        if (cx > centerX(view, 0, 0f) + 1f) {
            drawSpan(canvas, trackLeft, cx - hw - gap, cy, outerR, innerR, activeColor, dimUntil, dimFrom);
        }
        if (cx < centerX(view, 0, count - 1f) - 1f) {
            drawSpan(canvas, cx + hw + gap, trackRight, cy, innerR, outerR, inactiveColor, dimUntil, dimFrom);
        }

        float tickR = AndroidUtilities.dpf2(TICK_RADIUS);
        for (int a = 0; a < count; a++) {
            float x = centerX(view, 0, a);
            if (Math.abs(x - cx) < hw + gap + tickR) continue;

            int color = x < cx ? view.getThemedColor(Theme.key_windowBackgroundWhite) : activeColor;
            if ((minActive && a <= view.minIndex) || (view.dashedFrom != -1 && a >= view.dashedFrom)) {
                color = Theme.multAlpha(color, DIM_ALPHA);
            }

            tickPaint.setColor(color);
            canvas.drawCircle(x, cy, tickR, tickPaint);
        }

        drawHandle(canvas, cx, cy, handleW, view.getMeasuredHeight(), activeColor);

        for (int a = 0; a < count; a++) {
            float t = Math.max(0f, 1f - Math.abs(a - selectedAnimated));
            int size = view.optionsSizes[a];
            String text = options[a];
            view.textPaint.setColor(ColorUtils.blendARGB(
                    view.getThemedColor(Theme.key_windowBackgroundWhiteGrayText),
                    view.getThemedColor(Theme.key_windowBackgroundWhiteBlueText),
                    t
            ));

            android.graphics.drawable.Drawable[] leftDrawables = view.leftDrawables;
            if (leftDrawables != null) {
                canvas.save();

                if (a == 0) {
                    canvas.translate(AndroidUtilities.dp(12f), AndroidUtilities.dp(15.5f));
                } else if (a == count - 1) {
                    canvas.translate(
                            view.getMeasuredWidth() - size - AndroidUtilities.dp(22f) - AndroidUtilities.dp(10f),
                            AndroidUtilities.dp(28f) - AndroidUtilities.dp(12.5f)
                    );
                } else {
                    canvas.translate(
                            centerX(view, 0, a) - size / 2f - AndroidUtilities.dp(10f),
                            AndroidUtilities.dp(28f) - AndroidUtilities.dp(12.5f)
                    );
                }

                leftDrawables[a].setColorFilter(view.textPaint.getColor(), PorterDuff.Mode.MULTIPLY);
                leftDrawables[a].draw(canvas);
                canvas.restore();
                canvas.save();
                canvas.translate(
                        leftDrawables[a].getIntrinsicWidth() / 2f - AndroidUtilities.dp(a == 0 ? 3f : 2f),
                        0f
                );
            }
            if (a == 0) {
                canvas.drawText(text, AndroidUtilities.dp(22f), AndroidUtilities.dp(28f), view.textPaint);
            } else if (a == count - 1) {
                canvas.drawText(text, view.getMeasuredWidth() - size - AndroidUtilities.dp(22f), AndroidUtilities.dp(28f), view.textPaint);
            } else {
                canvas.drawText(text, centerX(view, 0, a) - size / 2f, AndroidUtilities.dp(28f), view.textPaint);
            }

            if (leftDrawables != null) canvas.restore();
        }

        return true;
    }

    private static float centerX(SlideChooseView view, int unused, float index) {
        int stride = view.lineSize + view.gapSize * 2 + view.circleSize;
        return view.sideSide + stride * index + view.circleSize / 2f;
    }

    public static boolean drawPlain(View view, Canvas canvas, float progress, boolean dragging, int steps, float sidePaddingDp) {
        if (!enabled()) return false;

        int width = view.getWidth();
        float pad = AndroidUtilities.dpf2(sidePaddingDp);
        if (width <= pad * 2) return true;

        float left = pad;
        float right = width - pad;
        float cy = view.getHeight() / 2f;
        float cx = left + (right - left) * Math.max(0f, Math.min(1f, progress));
        float hw = handleWidth(view, dragging) / 2f;
        float gap = AndroidUtilities.dpf2(GAP);
        float outerR = AndroidUtilities.dpf2(OUTER_RADIUS);
        float innerR = AndroidUtilities.dpf2(INNER_RADIUS);
        int activeColor = Theme.getColor(Theme.key_player_progress);
        int inactiveColor = inactiveColor(Theme.getColor(Theme.key_player_progressBackground));

        float inactiveLeft = cx + hw + gap;
        drawSpan(canvas, left, cx - hw - gap, cy, outerR, innerR, activeColor, -Float.MAX_VALUE, Float.MAX_VALUE);
        drawSpan(canvas, inactiveLeft, right, cy, innerR, outerR, inactiveColor, -Float.MAX_VALUE, Float.MAX_VALUE);

        int dots = tickCount(steps - 1, right - left);
        if (dots > 0) {
            drawTicks(canvas, left, right, cy, cx, hw, dots, steps - 1,
                    Theme.getColor(Theme.key_windowBackgroundWhite), activeColor, -Float.MAX_VALUE);
        } else {
            drawStopIndicator(canvas, right, cy, inactiveLeft, activeColor);
        }

        drawHandle(canvas, cx, cy, hw * 2f, view.getHeight(), activeColor);

        return true;
    }

    public static boolean drawPlain(View view, Canvas canvas, float progress, boolean dragging) {
        return drawPlain(view, canvas, progress, dragging, 0, 12f);
    }

    private static int tickCount(int intervals, float spanPx) {
        if (intervals < 1) return 0;

        float dotSpan = spanPx - 2 * AndroidUtilities.dpf2(OUTER_RADIUS);
        int maxBySpacing = (int) (dotSpan / AndroidUtilities.dpf2(MIN_TICK_SPACING)) + 1;
        int maxDots = Math.min(MAX_TICK_COUNT, Math.min(maxBySpacing, intervals + 1));
        if (maxDots < 3) return 0;

        for (int dots = maxDots; dots >= 3; dots--) {
            if (intervals % (dots - 1) == 0) return dots;
        }

        return 0;
    }

    public static boolean shouldVibrateAtTick(int stepIndex, int steps, float spanPx) {
        if (!enabled()) return true;

        int intervals = steps - 1;
        int dots = tickCount(intervals, spanPx);
        if (dots == 0 || stepIndex < 0 || stepIndex > intervals) return false;

        for (int j = 0; j < dots; j++) {
            int tickStep = j * intervals / (dots - 1);
            if (stepIndex == tickStep) return true;
        }
        return false;
    }

    private static void drawTicks(
            Canvas canvas,
            float left,
            float right,
            float cy,
            float cx,
            float hw,
            int dots,
            int intervals,
            int onActiveColor,
            int onInactiveColor,
            float dimUntilX
    ) {
        float tickR = AndroidUtilities.dpf2(TICK_RADIUS);
        float gap = AndroidUtilities.dpf2(GAP);

        float endInset = AndroidUtilities.dpf2(OUTER_RADIUS);
        float l = left + endInset;
        float r = right - endInset;
        for (int j = 0; j < dots; j++) {
            int tickStep = j * intervals / (dots - 1);
            float x = l + (r - l) * tickStep / intervals;
            if (Math.abs(x - cx) < hw + gap + tickR) continue;

            int color = x < cx ? onActiveColor : onInactiveColor;
            if (x < dimUntilX) color = Theme.multAlpha(color, DIM_ALPHA);
            tickPaint.setColor(color);
            canvas.drawCircle(x, cy, tickR, tickPaint);
        }
    }

    private static void drawStopIndicator(Canvas canvas, float right, float cy, float inactiveLeft, int color) {
        float tickR = AndroidUtilities.dpf2(TICK_RADIUS);
        float stopX = right - AndroidUtilities.dpf2(OUTER_RADIUS);
        if (stopX > inactiveLeft + tickR) {
            tickPaint.setColor(color);
            canvas.drawCircle(stopX, cy, tickR, tickPaint);
        }
    }

    private static void drawSpan(
            Canvas canvas,
            float l,
            float r,
            float cy,
            float radL,
            float radR,
            int color,
            float dimUntilX,
            float dimFromX
    ) {
        if (r - l < 1f) return;
        float p1 = Math.max(l, Math.min(r, dimUntilX));
        float p2 = Math.max(p1, Math.min(r, dimFromX));
        float a = l;

        float[] points = new float[]{p1, p2, r};
        for (float b : points) {
            if (b - a >= 0.5f) {
                boolean dimmed = b <= p1 + 0.01f || a >= p2 - 0.01f;
                trackPaint.setColor(dimmed ? Theme.multAlpha(color, DIM_ALPHA) : color);
                drawRounded(canvas, a, b, cy, a <= l + 0.5f ? radL : 0f, b >= r - 0.5f ? radR : 0f, trackPaint);
            }
            a = b;
        }
    }

    private static void drawRounded(Canvas canvas, float l, float r, float cy, float radL, float radR, Paint paint) {
        float half = AndroidUtilities.dpf2(TRACK_HEIGHT) / 2f;
        rect.set(l, cy - half, r, cy + half);

        if (radL == radR) {
            canvas.drawRoundRect(rect, radL, radL, paint);
            return;
        }

        radii[0] = radL; radii[1] = radL;
        radii[2] = radR; radii[3] = radR;
        radii[4] = radR; radii[5] = radR;
        radii[6] = radL; radii[7] = radL;
        path.rewind();
        path.addRoundRect(rect, radii, Path.Direction.CW);
        canvas.drawPath(path, paint);
    }

    private static void drawHandle(Canvas canvas, float cx, float cy, float width, float maxHeight, int color) {
        float h = Math.min(AndroidUtilities.dpf2(HANDLE_HEIGHT), maxHeight);
        float hw = width / 2f;
        rect.set(cx - hw, cy - h / 2f, cx + hw, cy + h / 2f);
        handlePaint.setColor(color);
        canvas.drawRoundRect(rect, hw, hw, handlePaint);
    }
}
