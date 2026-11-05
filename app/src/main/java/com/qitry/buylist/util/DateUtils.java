package com.qitry.buylist.util;

import java.text.SimpleDateFormat;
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
}
