package com.qitry.buylist.util;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;

/** 让付款截图缩略图始终保持正方形，避免固定 dp 在不同屏宽下留白不均。 */
public class SquareFrameLayout extends FrameLayout {

    public SquareFrameLayout(Context context) {
        super(context);
    }

    public SquareFrameLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public SquareFrameLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, widthMeasureSpec);
        int size = getMeasuredWidth();
        setMeasuredDimension(size, size);
    }
}
