package com.qitry.buylist.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import java.io.File;
import java.lang.ref.WeakReference;

/** 采样加载本地图片，避免把大图整张读进内存；带复用错位保护 */
public final class ImageLoader {

    private ImageLoader() {
    }

    public static void load(File file, ImageView target, int maxDim) {
        if (file == null || !file.isFile()) {
            target.setImageResource(android.R.drawable.ic_menu_report_image);
            target.setTag(null);
            return;
        }
        String key = file.getAbsolutePath() + "#" + maxDim;
        target.setTag(key);
        WeakReference<ImageView> ref = new WeakReference<>(target);
        AppExecutors.image(() -> {
            Bitmap bmp = decodeSampled(file, maxDim);
            AppExecutors.main(() -> {
                ImageView v = ref.get();
                if (v != null && key.equals(v.getTag())) {
                    if (bmp != null) {
                        v.setImageBitmap(bmp);
                    } else {
                        v.setImageResource(android.R.drawable.ic_menu_report_image);
                    }
                }
            });
        });
    }

    /** 同步解码，供全屏查看等场景使用；maxDim 传较大值 */
    public static Bitmap decodeSampled(File file, int maxDim) {
        if (file == null || !file.isFile()) {
            return null;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxDim);
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    private static int sampleSize(int w, int h, int maxDim) {
        int sample = 1;
        int longest = Math.max(w, h);
        while (longest / (sample * 2) >= maxDim) {
            sample *= 2;
        }
        return sample;
    }
}
