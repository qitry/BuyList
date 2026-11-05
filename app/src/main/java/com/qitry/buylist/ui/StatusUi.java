package com.qitry.buylist.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.qitry.buylist.R;
import com.qitry.buylist.data.Status;

/** 统一管理状态徽章的文字、背景色，避免各 Activity 重复判断 */
public final class StatusUi {

    private StatusUi() {
    }

    public static void apply(Context context, TextView badge, String status, boolean isList) {
        int label;
        int bg;
        int fg;
        if (Status.isDone(status)) {
            label = R.string.status_done;
            bg = R.color.status_done_bg;
            fg = R.color.status_done;
        } else if (Status.isAbandoned(status)) {
            label = R.string.status_abandoned;
            bg = R.color.status_abandoned_bg;
            fg = R.color.status_abandoned;
        } else {
            label = isList ? R.string.status_active : R.string.status_pending;
            bg = R.color.status_active_bg;
            fg = R.color.status_active;
        }
        badge.setText(label);
        GradientDrawable d = new GradientDrawable();
        d.setColor(ContextCompat.getColor(context, bg));
        d.setCornerRadius(999f);
        badge.setBackground(d);
        badge.setTextColor(ContextCompat.getColor(context, fg));
        badge.setVisibility(View.VISIBLE);
    }

    /** 非完成/放弃状态的名字变为淡一些，突出「已办结」的视觉 */
    public static float nameAlpha(String status) {
        return Status.isAbandoned(status) ? 0.55f : 1f;
    }

    public static int strikeThrough(String status) {
        return Status.isAbandoned(status) ? 3 : 0;
    }

    public static int tagTextColor(Context context) {
        return ContextCompat.getColor(context, R.color.text_secondary);
    }

    public static int transparent() {
        return Color.TRANSPARENT;
    }
}
