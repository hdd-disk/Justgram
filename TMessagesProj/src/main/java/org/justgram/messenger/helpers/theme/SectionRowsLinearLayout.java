package org.justgram.messenger.helpers.theme;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;

public class SectionRowsLinearLayout extends LinearLayout {
    public SectionRowsLinearLayout(Context context) {
        super(context);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        M3SectionsHelper.drawOwnSectionsBackgrounds(canvas, this);
        super.dispatchDraw(canvas);
    }

    @Override
    public boolean drawChild(Canvas canvas, View child, long drawingTime) {
        canvas.save();
        M3SectionsHelper.clipOwnSectionChild(canvas, this, child);
        boolean r = super.drawChild(canvas, child, drawingTime);
        canvas.restore();
        return r;
    }
}
