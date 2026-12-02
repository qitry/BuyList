package com.qitry.buylist.util;

import android.content.Context;

import com.qitry.buylist.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private DateUtils() {
    }

    /** 相对友好的时间：今天显示 HH:mm，其余显示 M月d日 */
    public static String format(long millis) {
        SimpleDateFormat time = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat day = new SimpleDateFormat("M月d日", Locale.getDefault());
        SimpleDateFormat sameDay = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        String today = sameDay.format(new Date());
        String target = sameDay.format(new Date(millis));
        return today.equals(target)
                ? time.format(new Date(millis))
                : day.format(new Date(millis));
    }

    /**
     * 新建清单的默认标题：2026年12月02日 周三 下午。
     * 时段划分：05–11 上午，12–13 中午，14–17 下午，其余晚上。
     */
    public static String defaultListTitle(Context context) {
        Calendar calendar = Calendar.getInstance();
        String date = new SimpleDateFormat("yyyy年MM月dd日", Locale.CHINA)
                .format(calendar.getTime());
        String[] weekdays = context.getResources().getStringArray(R.array.weekdays);
        String weekday = weekdays[calendar.get(Calendar.DAY_OF_WEEK) - 1];

        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int periodRes;
        if (hour >= 5 && hour < 12) {
            periodRes = R.string.period_morning;
        } else if (hour >= 12 && hour < 14) {
            periodRes = R.string.period_noon;
        } else if (hour >= 14 && hour < 18) {
            periodRes = R.string.period_afternoon;
        } else {
            periodRes = R.string.period_evening;
        }

        return context.getString(R.string.default_list_title,
                date, weekday, context.getString(periodRes));
    }
}
