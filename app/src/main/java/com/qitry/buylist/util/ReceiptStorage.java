package com.qitry.buylist.util;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/**
 * 付款截图存储：把 SAF 返回的 Uri 内容复制到应用私有目录。
 * 数据库只保存文件名，绝不拼接外部路径，避免路径遍历。
 */
public final class ReceiptStorage {

    private static final String DIR = "receipts";

    private ReceiptStorage() {
    }

    private static File dir(Context context) {
        File d = new File(context.getApplicationContext().getFilesDir(), DIR);
        if (!d.exists()) {
            //noinspection ResultOfMethodCallIgnored
            d.mkdirs();
        }
        return d;
    }

    /** 文件名固定由 UUID 生成，不含用户可控字符 */
    public static String newFileName() {
        return UUID.randomUUID().toString().replace("-", "") + ".img";
    }

    /**
     * 复制一份图片到私有目录，返回文件名；失败返回 null。
     * 必须在后台线程调用。
     */
    public static String copyFromUri(Context context, Uri uri) {
        String fileName = newFileName();
        File dest = new File(dir(context), fileName);
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) {
                return null;
            }
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            out.flush();
            return fileName;
        } catch (IOException | SecurityException e) {
            //noinspection ResultOfMethodCallIgnored
            dest.delete();
            return null;
        }
    }

    /** 根据数据库里存的文件名取得文件；做一次基本校验防止路径异常 */
    public static File getFile(Context context, String fileName) {
        if (fileName == null || fileName.contains("/") || fileName.contains("\\")
                || fileName.contains("..")) {
            return null;
        }
        File f = new File(dir(context), fileName);
        return f.isFile() ? f : null;
    }

    public static void delete(Context context, String fileName) {
        File f = getFile(context, fileName);
        if (f != null) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }
}
