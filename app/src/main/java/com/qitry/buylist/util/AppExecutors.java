package com.qitry.buylist.util;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 极简线程调度：一个后台线程池 + 主线程 Handler，避免引入额外依赖 */
public final class AppExecutors {

    private static final ExecutorService DISK = Executors.newFixedThreadPool(2);
    private static final ExecutorService IMAGE = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AppExecutors() {
    }

    public static void disk(Runnable r) {
        DISK.execute(r);
    }

    public static void image(Runnable r) {
        IMAGE.execute(r);
    }

    public static void main(Runnable r) {
        MAIN.post(r);
    }
}
