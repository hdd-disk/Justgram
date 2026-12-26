package org.justgram.messenger.helpers.theme;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import org.justgram.messenger.JustgramConfig;
import org.telegram.messenger.R;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SectionsScrollView;
import org.telegram.ui.Components.TranslateAlert3;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;
import java.util.List;

public class M3SectionsHelper {

    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();
    private static final RectF rect = new RectF();
    private static final float[] radii = new float[8];
    private static final Paint splitDividerPaint = new Paint();

    static {
        paint.setStyle(Paint.Style.FILL);
    }

    public static boolean isEnabled() {
        return JustgramConfig.m3SectionsStyle;
    }

    public static Paint getSplitDividerPaint(Theme.ResourcesProvider resourcesProvider) {
        if (!isEnabled()) return Theme.dividerPaint;
        splitDividerPaint.setColor(Theme.getColor(Theme.key_divider, resourcesProvider));
        return splitDividerPaint;
    }

    public static int shadowHeightDp(UItem nextItem, int stockDp) {
        if (!isEnabled()) return stockDp;
        return nextItem != null && isHeaderViewType(nextItem.viewType) ? 10 : 16;
    }

    public static boolean isHeaderViewType(int viewType) {
        return viewType == UniversalAdapter.VIEW_TYPE_HEADER
                || viewType == UniversalAdapter.VIEW_TYPE_BLACK_HEADER
                || viewType == UniversalAdapter.VIEW_TYPE_LARGE_HEADER
                || viewType == UniversalAdapter.VIEW_TYPE_ANIMATED_HEADER;
    }

    public static void markMerged(View view, boolean withPrev, boolean withNext) {
        if (!isEnabled()) return;
        view.setTag(R.id.inu_merge_with_prev, withPrev ? Boolean.TRUE : null);
        view.setTag(R.id.inu_merge_with_next, withNext ? Boolean.TRUE : null);
    }

    private static boolean isMergedWithPrev(View view) {
        return view != null && view.getTag(R.id.inu_merge_with_prev) == Boolean.TRUE;
    }

    private static boolean isMergedWithNext(View view) {
        return view != null && view.getTag(R.id.inu_merge_with_next) == Boolean.TRUE;
    }

    public static boolean isDetachedHeaderCell(View view) {
        return isEnabled() && (view instanceof HeaderCell || view instanceof TranslateAlert3.Header) && !isMergedWithPrev(view) && !isMergedWithNext(view);
    }

    private static float outerR() {
        return AndroidUtilities.dp(20f);
    }

    private static float innerR() {
        return AndroidUtilities.dp(4f);
    }

    private static float gap() {
        return AndroidUtilities.dp(2f);
    }

    private static float outerRForChild(View child) {
        if (child instanceof TextCheckCell && ((TextCheckCell) child).drawCheckRipple) return child.getHeight() / 2f;
        return outerR();
    }

    public static void drawSectionsBackgrounds(Canvas canvas, RecyclerListView listView) {
        if (!listView.hasSections()) return;
        int bgColor = Theme.getColor(Theme.key_windowBackgroundWhite, listView.resourcesProvider);
        for (int i = 0; i < listView.getChildCount(); i++) {
            View child = listView.getChildAt(i);
            if (child == null) continue;
            if (child.getVisibility() != View.VISIBLE || child.getAlpha() <= 0f) continue;
            if (!listView.isVisualSectionItem(child)) continue;
            float[] r = computeRadii(listView, child, i);
            rect.set(
                    child.getLeft(),
                    RecyclerListView.top(child),
                    child.getRight(),
                    RecyclerListView.bottom(child)
            );
            if (listView.ownSectionsBackground) {
                listView.drawSectionBackground.run(canvas, rect, r[0], r[1], child.getAlpha());
                continue;
            }
            setRadii(r[0], r[1]);
            path.rewind();
            path.addRoundRect(rect, radii, Path.Direction.CW);
            paint.setColor(multAlpha(bgColor, child.getAlpha()));
            canvas.drawPath(path, paint);
        }
    }

    public static void clipChild(Canvas canvas, View child, RecyclerListView listView) {
        if (child == null || !listView.hasSections() || !listView.isVisualSectionItem(child)) return;
        int index = listView.indexOfChild(child);
        float[] r = computeRadii(listView, child, index);
        rect.set(
                child.getX(),
                RecyclerListView.top(child),
                child.getX() + child.getWidth(),
                RecyclerListView.bottom(child)
        );
        setRadii(r[0], r[1]);
        path.rewind();
        path.addRoundRect(rect, radii, Path.Direction.CW);
        canvas.clipPath(path);
    }

    private static float[] computeRadii(RecyclerListView listView, View child, int childIndex) {
        View prev = childIndex >= 0 ? visualSibling(listView, childIndex, false) : null;
        View next = childIndex >= 0 ? visualSibling(listView, childIndex, true) : null;
        if (prev != null && !listView.isVisualSectionItem(prev)) prev = null;
        if (next != null && !listView.isVisualSectionItem(next)) next = null;
        return m3Radii(child, prev, next);
    }

    private static View visualSibling(RecyclerListView listView, int fromIndex, boolean forward) {
        int step = forward ? 1 : -1;
        int i = fromIndex + step;
        while (i >= 0 && i < listView.getChildCount()) {
            View v = listView.getChildAt(i);
            if (v != null && v.getVisibility() == View.VISIBLE && v.getAlpha() > 0.01f) return v;
            i += step;
        }
        return null;
    }

    private static float[] sectionRadiiFor(RecyclerListView listView, View child) {
        if (!listView.hasSections() || !listView.isVisualSectionItem(child)) return null;
        int index = listView.indexOfChild(child);
        if (index < 0) return null;
        return computeRadii(listView, child, index);
    }

    private static float[] m3Radii(View child, View prev, View next) {
        float outer = outerRForChild(child);
        float inner = innerR();
        float tR;
        if (isMergedWithPrev(child) || isMergedWithNext(prev)) {
            tR = 0f;
        } else if (prev != null) {
            tR = inner;
        } else {
            tR = outer;
        }
        float bR;
        if (isMergedWithNext(child) || isMergedWithPrev(next)) {
            bR = 0f;
        } else if (next != null) {
            bR = inner;
        } else {
            bR = outer;
        }
        return new float[]{tR, bR};
    }

    public static void drawScrollSectionsBackgrounds(
            Canvas canvas,
            View content,
            List<View> rows,
            Theme.ResourcesProvider resourcesProvider
    ) {
        canvas.save();
        canvas.translate(content.getX(), content.getY());
        drawRowsBackgrounds(canvas, content, rows, resourcesProvider, true);
        canvas.restore();
    }

    public static void clipScrollSectionChild(Canvas canvas, View content, List<View> rows, View child) {
        clipRowsChild(canvas, content, rows, child, true);
    }

    public static void setupOwnSections(View item, ViewGroup container) {
        if (!isEnabled()) return;
        item.setTag(RecyclerListView.TAG_NOT_SECTION);
        container.setTag(R.id.inu_own_sections, Boolean.TRUE);
        int inset = AndroidUtilities.dp(12f);
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child instanceof HeaderCell) styleHeaderCell((HeaderCell) child);
            if (child instanceof TextInfoPrivacyCell) {
                TextInfoPrivacyCell privacyCell = (TextInfoPrivacyCell) child;
                TextView textView = privacyCell.getTextView();
                if (textView != null && textView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams textLp = (ViewGroup.MarginLayoutParams) textView.getLayoutParams();
                    textLp.leftMargin += inset;
                    textLp.rightMargin += inset;
                }
            }
            if (!SectionsScrollView.isSectionView(child)) continue;
            if (!(child.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) continue;
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) child.getLayoutParams();
            lp.leftMargin = inset;
            lp.rightMargin = inset;
        }
    }

    public static void drawOwnSectionsBackgrounds(Canvas canvas, ViewGroup container) {
        if (container.getTag(R.id.inu_own_sections) != Boolean.TRUE) return;
        drawRowsBackgrounds(canvas, container, getVisibleChildren(container), null, false);
    }

    public static void clipOwnSectionChild(Canvas canvas, ViewGroup container, View child) {
        if (container.getTag(R.id.inu_own_sections) != Boolean.TRUE) return;
        clipRowsChild(canvas, container, getVisibleChildren(container), child, false);
    }

    private static List<View> getVisibleChildren(ViewGroup container) {
        ArrayList<View> result = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE) result.add(child);
        }
        return result;
    }

    private static void drawRowsBackgrounds(
            Canvas canvas,
            View content,
            List<View> rows,
            Theme.ResourcesProvider resourcesProvider,
            boolean fullWidth
    ) {
        int bgColor = Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider);
        for (int i = 0; i < rows.size(); i++) {
            if (!SectionsScrollView.isSectionView(rows.get(i))) continue;
            path.rewind();
            addRowPath(path, content, rows, i, fullWidth);
            paint.setColor(multAlpha(bgColor, getAlphaInContent(rows.get(i), content) * content.getAlpha()));
            canvas.drawPath(path, paint);
        }
    }

    private static void clipRowsChild(Canvas canvas, View content, List<View> rows, View child, boolean fullWidth) {
        path.rewind();
        for (int i = 0; i < rows.size(); i++) {
            if (isInsideOf(rows.get(i), child, content)) addRowPath(path, content, rows, i, fullWidth);
        }
        if (!path.isEmpty()) canvas.clipPath(path);
    }

    private static void addRowPath(Path target, View content, List<View> rows, int index, boolean fullWidth) {
        View row = rows.get(index);
        float x = 0f;
        float y = 0f;
        View v = row;
        while (v != null && v != content) {
            x += v.getX();
            y += v.getY();
            if (v.getParent() instanceof View) {
                v = (View) v.getParent();
            } else {
                v = null;
            }
        }
        boolean isSection = SectionsScrollView.isSectionView(row);
        if (fullWidth && isSection) {
            rect.set(content.getPaddingLeft(), y, content.getWidth() - content.getPaddingRight(), y + row.getHeight());
        } else {
            rect.set(x, y, x + row.getWidth(), y + row.getHeight());
        }
        if (row.getParent() != content && row.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) row.getLayoutParams();
            rect.top -= lp.topMargin;
            rect.bottom += lp.bottomMargin;
        }
        if (!isSection) {
            target.addRect(rect, Path.Direction.CW);
            return;
        }
        float alpha = getAlphaInContent(row, content);
        View prev = getNeighbour(rows, content, index - 1, alpha);
        View next = getNeighbour(rows, content, index + 1, alpha);
        float[] r = m3Radii(row, prev, next);
        if (prev != null && r[0] > 0f) rect.top += gap() / 2f;
        if (next != null && r[1] > 0f) rect.bottom -= gap() / 2f;
        setRadii(r[0], r[1]);
        target.addRoundRect(rect, radii, Path.Direction.CW);
    }

    private static View getNeighbour(List<View> rows, View content, int i, float alpha) {
        if (i < 0 || i >= rows.size()) return null;
        View candidate = rows.get(i);
        if (candidate == null) return null;
        if (!SectionsScrollView.isSectionView(candidate)) return null;
        if (Math.abs(getAlphaInContent(candidate, content) - alpha) > 0.1f) return null;
        return candidate;
    }

    private static float getAlphaInContent(View view, View content) {
        float alpha = 1f;
        View v = view;
        while (v != null && v != content) {
            alpha *= v.getAlpha();
            if (v.getParent() instanceof View) {
                v = (View) v.getParent();
            } else {
                v = null;
            }
        }
        return alpha;
    }

    private static boolean isInsideOf(View view, View ancestor, View content) {
        View v = view;
        while (v != null && v != content) {
            if (v == ancestor) return true;
            if (v.getParent() instanceof View) {
                v = (View) v.getParent();
            } else {
                v = null;
            }
        }
        return false;
    }

    public static Drawable makeClipBackground(RecyclerListView listView, View child) {
        final float[] r = sectionRadiiFor(listView, child);
        if (r == null) return null;
        final float tR = r[0], bR = r[1];
        final int bgColor = Theme.getColor(Theme.key_windowBackgroundWhite, listView.resourcesProvider);
        final int cw = child.getWidth();
        final int ch = child.getHeight();
        final float[] radiiArr = new float[]{tR, tR, tR, tR, bR, bR, bR, bR};
        return new Drawable() {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Path clipPath = new Path();
            private final RectF tmp = new RectF();

            @Override
            public void draw(@NonNull Canvas canvas) {
                if (listView.ownSectionsBackground) {
                    canvas.save();
                    canvas.translate(-child.getX(), -child.getY());
                    tmp.set(child.getX(), child.getY(), child.getX() + cw, child.getY() + ch);
                    listView.drawSectionBackground.run(canvas, tmp, tR, bR, paint.getAlpha() / 255f);
                    canvas.restore();
                    return;
                }
                canvas.save();
                tmp.set(0f, 0f, cw, ch);
                clipPath.rewind();
                clipPath.addRoundRect(tmp, radiiArr, Path.Direction.CW);
                canvas.clipPath(clipPath);
                paint.setColor(ColorUtils.setAlphaComponent(bgColor, paint.getAlpha()));
                canvas.drawRect(tmp, paint);
                canvas.restore();
            }

            @Override
            public void setAlpha(int alpha) {
                paint.setAlpha(alpha);
            }

            @Override
            public void setColorFilter(ColorFilter cf) {
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSPARENT;
            }
        };
    }

    public static void applyScrimClip(Canvas canvas, View child) {
        if (!(child.getParent() instanceof RecyclerListView)) return;
        RecyclerListView listView = (RecyclerListView) child.getParent();
        if (!listView.hasSections() || !listView.isVisualSectionItem(child)) return;
        rect.set(0f, 0f, child.getWidth(), child.getHeight());
        path.rewind();
        if (isEnabled()) {
            float[] r = sectionRadiiFor(listView, child);
            if (r == null) return;
            setRadii(r[0], r[1]);
            path.addRoundRect(rect, radii, Path.Direction.CW);
        } else {
            int position = listView.getChildAdapterPosition(child);
            View prevView = position != RecyclerView.NO_POSITION ? listView.findViewByPosition(position - 1) : null;
            View nextView = position != RecyclerView.NO_POSITION ? listView.findViewByPosition(position + 1) : null;
            boolean prev = prevView != null && listView.isVisualSectionItem(prevView);
            boolean next = nextView != null && listView.isVisualSectionItem(nextView);
            if (prev && next) return;
            if (!prev && !next) {
                path.addRoundRect(rect, listView.sectionRadius, listView.sectionRadius, Path.Direction.CW);
            } else if (!prev) {
                path.addRoundRect(rect, listView.sectionRadiusTop, Path.Direction.CW);
            } else {
                path.addRoundRect(rect, listView.sectionRadiusBottom, Path.Direction.CW);
            }
        }
        canvas.clipPath(path);
    }

    public static void augmentItemOffsets(Rect outRect, RecyclerView listView, View view) {
        int adapterPosition = listView.getChildAdapterPosition(view);
        boolean disappearing = adapterPosition == RecyclerView.NO_POSITION;
        int position = disappearing ? listView.getChildLayoutPosition(view) : adapterPosition;
        int itemCount = listView.getAdapter() != null ? listView.getAdapter().getItemCount() : 0;
        boolean isLast = !disappearing && position == itemCount - 1;
        if (position >= 0 && !isLast && !isMergedWithNext(view)) {
            outRect.bottom += gap();
        }
    }

    public static void applySettingCellIcon(
            View iconLayout,
            ImageView iconView,
            int topColor,
            int bottomColor,
            SettingsActivity.SettingCell.Background cellBackground
    ) {
        if (!isEnabled()) return;

        resizeSquare(iconLayout, 36);
        resizeSquare(iconView, 22);
        int[] colors = computeIconColors(topColor, bottomColor);
        iconView.setColorFilter(colors[1]);
        cellBackground.inu_monetColor = colors[0];
    }

    private static void resizeSquare(View view, int dp) {
        int size = AndroidUtilities.dp(dp);
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) return;
        if (lp.width != size) {
            lp.width = size;
            lp.height = size;
            view.setLayoutParams(lp);
        }
    }

    public static void applyTextCellColorfulIcon(
            ImageView iconView,
            int topColor,
            int bottomColor,
            SettingsActivity.SettingCell.Background cellBackground
    ) {
        if (!isEnabled()) return;
        iconView.setTranslationX(0f);
        int[] colors = computeIconColors(topColor, bottomColor);
        iconView.setColorFilter(colors[1]);
        cellBackground.inu_monetColor = colors[0];
    }

    private static int[] computeIconColors(int topColor, int bottomColor) {
        int flat = ColorUtils.blendARGB(topColor, bottomColor, 0.5f);
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(flat, hsl);
        hsl[1] = Math.max(0.55f, Math.min(1f, hsl[1]));
        hsl[2] = 0.82f;
        int bg = ColorUtils.HSLToColor(hsl);
        hsl[2] = 0.32f;
        return new int[]{bg, ColorUtils.HSLToColor(hsl)};
    }

    public static void styleHeaderCell(HeaderCell cell) {
        if (!isEnabled()) return;
        cell.setBackgroundColor(0);
        cell.setBottomMargin(4);
        TextView tv = cell.getTextView();
        if (tv == null) return;
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
    }

    public static void styleScrollHeaderCell(HeaderCell cell) {
        if (!isEnabled() || cell.getTextView() == null) return;
        android.view.ViewParent parent = cell.getParent();
        while (parent != null && !(parent instanceof SectionsScrollView)) parent = parent.getParent();
        if (parent == null) return;
        styleHeaderCell(cell);
        cell.setHeight(40);
        ViewGroup.LayoutParams rawLp = cell.getTextView().getLayoutParams();
        if (rawLp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) rawLp;
            lp.leftMargin = AndroidUtilities.dp(8f);
            lp.rightMargin = AndroidUtilities.dp(8f);
        }
    }

    public static void styleTranslateHeader(TranslateAlert3.Header header, Theme.ResourcesProvider resourcesProvider) {
        if (!isEnabled()) return;
        header.setPadding(header.getPaddingLeft(), AndroidUtilities.dp(17f), header.getPaddingRight(), header.getPaddingBottom());
        int color = Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader, resourcesProvider);
        for (TextView tv : new TextView[]{header.text1View, header.text2View, header.text3View}) {
            tv.setTypeface(AndroidUtilities.bold());
            tv.setTextColor(color);
        }
    }

    private static void setRadii(float top, float bottom) {
        radii[0] = top; radii[1] = top; radii[2] = top; radii[3] = top;
        radii[4] = bottom; radii[5] = bottom; radii[6] = bottom; radii[7] = bottom;
    }

    private static int multAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, (int) (((color >>> 24) & 0xFF) * alpha)));
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
