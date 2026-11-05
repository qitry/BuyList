package com.qitry.buylist.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据访问层。所有 SQL 均使用参数化查询（selectionArgs），不拼接用户输入，避免 SQL 注入。
 * 读写都在调用方线程执行，调用方需自行放到后台线程。
 */
public class Repository {

    private final DbHelper helper;

    public Repository(Context context) {
        this.helper = new DbHelper(context.getApplicationContext());
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    // ------------------------------------------------------------------
    // 清单
    // ------------------------------------------------------------------

    /** 新增清单，返回带 id 的对象 */
    public ShopList insertList(String title, String note) {
        long t = now();
        ContentValues v = new ContentValues();
        v.put(DbHelper.C_TITLE, title);
        v.put(DbHelper.C_NOTE, note == null ? "" : note);
        v.put(DbHelper.C_STATUS, Status.ACTIVE);
        v.put(DbHelper.C_STATUS_REASON, "");
        v.put(DbHelper.C_CREATED_AT, t);
        v.put(DbHelper.C_UPDATED_AT, t);
        SQLiteDatabase db = helper.getWritableDatabase();
        long id = db.insert(DbHelper.T_LISTS, null, v);
        ShopList list = new ShopList();
        list.id = id;
        list.title = title;
        list.note = note == null ? "" : note;
        list.status = Status.ACTIVE;
        list.statusReason = "";
        list.createdAt = t;
        list.updatedAt = t;
        return list;
    }

    public void updateList(long id, String title, String note) {
        ContentValues v = new ContentValues();
        v.put(DbHelper.C_TITLE, title);
        v.put(DbHelper.C_NOTE, note == null ? "" : note);
        v.put(DbHelper.C_UPDATED_AT, now());
        helper.getWritableDatabase().update(DbHelper.T_LISTS, v,
                DbHelper.C_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void updateListStatus(long id, String status, String reason) {
        if (!Status.isValidListStatus(status)) {
            throw new IllegalArgumentException("非法清单状态: " + status);
        }
        ContentValues v = new ContentValues();
        v.put(DbHelper.C_STATUS, status);
        v.put(DbHelper.C_STATUS_REASON, reason == null ? "" : reason);
        v.put(DbHelper.C_UPDATED_AT, now());
        helper.getWritableDatabase().update(DbHelper.T_LISTS, v,
                DbHelper.C_ID + "=?", new String[]{String.valueOf(id)});
    }

    /** 删除清单，返回需要一并删除的截图文件名列表 */
    public List<String> deleteList(long id) {
        List<String> files = getReceiptFileNames(id);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(DbHelper.T_LISTS, DbHelper.C_ID + "=?", new String[]{String.valueOf(id)});
        return files;
    }

    public ShopList getList(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(DbHelper.T_LISTS, null,
                DbHelper.C_ID + "=?", new String[]{String.valueOf(id)},
                null, null, null)) {
            if (c.moveToFirst()) {
                return readList(c);
            }
        }
        return null;
    }

    /**
     * 按状态筛选清单列表。status 为 null 或 "ALL" 时返回全部。
     * 附带统计：物品总数、已完成数、截图数。
     */
    public List<ShopList> getLists(String filter) {
        String selection = null;
        String[] args = null;
        if (filter != null && Status.isValidListStatus(filter)) {
            selection = "L." + DbHelper.C_STATUS + "=?";
            args = new String[]{filter};
        }
        String sql = "SELECT L.*, "
                + "(SELECT COUNT(*) FROM " + DbHelper.T_ITEMS + " I WHERE I." + DbHelper.C_LIST_ID + "=L." + DbHelper.C_ID + ") AS item_count, "
                + "(SELECT COUNT(*) FROM " + DbHelper.T_ITEMS + " I WHERE I." + DbHelper.C_LIST_ID + "=L." + DbHelper.C_ID
                + " AND I." + DbHelper.C_STATUS + "='" + Status.DONE + "') AS done_count, "
                + "(SELECT COUNT(*) FROM " + DbHelper.T_RECEIPTS + " R WHERE R." + DbHelper.C_LIST_ID + "=L." + DbHelper.C_ID + ") AS receipt_count "
                + "FROM " + DbHelper.T_LISTS + " L "
                + (selection == null ? "" : "WHERE " + selection + " ")
                + "ORDER BY L." + DbHelper.C_UPDATED_AT + " DESC";

        List<ShopList> result = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                ShopList l = readList(c);
                l.itemCount = c.getInt(c.getColumnIndexOrThrow("item_count"));
                l.doneCount = c.getInt(c.getColumnIndexOrThrow("done_count"));
                l.receiptCount = c.getInt(c.getColumnIndexOrThrow("receipt_count"));
                result.add(l);
            }
        }
        return result;
    }

    private static ShopList readList(Cursor c) {
        ShopList l = new ShopList();
        l.id = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_ID));
        l.title = c.getString(c.getColumnIndexOrThrow(DbHelper.C_TITLE));
        l.note = c.getString(c.getColumnIndexOrThrow(DbHelper.C_NOTE));
        l.status = c.getString(c.getColumnIndexOrThrow(DbHelper.C_STATUS));
        l.statusReason = c.getString(c.getColumnIndexOrThrow(DbHelper.C_STATUS_REASON));
        l.createdAt = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_CREATED_AT));
        l.updatedAt = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_UPDATED_AT));
        return l;
    }

    // ------------------------------------------------------------------
    // 物品
    // ------------------------------------------------------------------

    public ShopItem insertItem(long listId, String name, String quantity, String note) {
        long t = now();
        ContentValues v = new ContentValues();
        v.put(DbHelper.C_LIST_ID, listId);
        v.put(DbHelper.C_NAME, name);
        v.put(DbHelper.C_QUANTITY, quantity == null ? "" : quantity);
        v.put(DbHelper.C_NOTE, note == null ? "" : note);
        v.put(DbHelper.C_STATUS, Status.PENDING);
        v.put(DbHelper.C_STATUS_REASON, "");
        v.put(DbHelper.C_CREATED_AT, t);
        v.put(DbHelper.C_UPDATED_AT, t);
        SQLiteDatabase db = helper.getWritableDatabase();
        long id = db.insert(DbHelper.T_ITEMS, null, v);
        ShopItem item = new ShopItem();
        item.id = id;
        item.listId = listId;
        item.name = name;
        item.quantity = quantity == null ? "" : quantity;
        item.note = note == null ? "" : note;
        item.status = Status.PENDING;
        item.statusReason = "";
        item.createdAt = t;
        item.updatedAt = t;
        return item;
    }

    public void updateItem(long id, String name, String quantity, String note) {
        ContentValues v = new ContentValues();
        v.put(DbHelper.C_NAME, name);
        v.put(DbHelper.C_QUANTITY, quantity == null ? "" : quantity);
        v.put(DbHelper.C_NOTE, note == null ? "" : note);
        v.put(DbHelper.C_UPDATED_AT, now());
        helper.getWritableDatabase().update(DbHelper.T_ITEMS, v,
                DbHelper.C_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void updateItemStatus(long id, String status, String reason) {
        if (!Status.isValidItemStatus(status)) {
            throw new IllegalArgumentException("非法物品状态: " + status);
        }
        ContentValues v = new ContentValues();
        v.put(DbHelper.C_STATUS, status);
        v.put(DbHelper.C_STATUS_REASON, reason == null ? "" : reason);
        v.put(DbHelper.C_UPDATED_AT, now());
        helper.getWritableDatabase().update(DbHelper.T_ITEMS, v,
                DbHelper.C_ID + "=?", new String[]{String.valueOf(id)});
    }

    public void deleteItem(long id) {
        helper.getWritableDatabase().delete(DbHelper.T_ITEMS,
                DbHelper.C_ID + "=?", new String[]{String.valueOf(id)});
    }

    public List<ShopItem> getItems(long listId) {
        List<ShopItem> result = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        // 待购买优先，然后已完成，已放弃沉底；同组按添加时间
        String order = "CASE " + DbHelper.C_STATUS
                + " WHEN '" + Status.PENDING + "' THEN 0"
                + " WHEN '" + Status.DONE + "' THEN 1"
                + " ELSE 2 END ASC, " + DbHelper.C_CREATED_AT + " ASC";
        try (Cursor c = db.query(DbHelper.T_ITEMS, null,
                DbHelper.C_LIST_ID + "=?", new String[]{String.valueOf(listId)},
                null, null, order)) {
            while (c.moveToNext()) {
                result.add(readItem(c));
            }
        }
        return result;
    }

    private static ShopItem readItem(Cursor c) {
        ShopItem i = new ShopItem();
        i.id = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_ID));
        i.listId = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_LIST_ID));
        i.name = c.getString(c.getColumnIndexOrThrow(DbHelper.C_NAME));
        i.quantity = c.getString(c.getColumnIndexOrThrow(DbHelper.C_QUANTITY));
        i.note = c.getString(c.getColumnIndexOrThrow(DbHelper.C_NOTE));
        i.status = c.getString(c.getColumnIndexOrThrow(DbHelper.C_STATUS));
        i.statusReason = c.getString(c.getColumnIndexOrThrow(DbHelper.C_STATUS_REASON));
        i.createdAt = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_CREATED_AT));
        i.updatedAt = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_UPDATED_AT));
        return i;
    }

    // ------------------------------------------------------------------
    // 付款截图
    // ------------------------------------------------------------------

    public void insertReceipt(long listId, String fileName) {
        ContentValues v = new ContentValues();
        v.put(DbHelper.C_LIST_ID, listId);
        v.put(DbHelper.C_FILE_NAME, fileName);
        v.put(DbHelper.C_CREATED_AT, now());
        helper.getWritableDatabase().insert(DbHelper.T_RECEIPTS, null, v);
    }

    public void insertReceipts(long listId, List<String> fileNames) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long t = now();
            for (String fileName : fileNames) {
                ContentValues v = new ContentValues();
                v.put(DbHelper.C_LIST_ID, listId);
                v.put(DbHelper.C_FILE_NAME, fileName);
                v.put(DbHelper.C_CREATED_AT, t);
                db.insert(DbHelper.T_RECEIPTS, null, v);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Receipt> getReceipts(long listId) {
        List<Receipt> result = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(DbHelper.T_RECEIPTS, null,
                DbHelper.C_LIST_ID + "=?", new String[]{String.valueOf(listId)},
                null, null, DbHelper.C_CREATED_AT + " ASC")) {
            while (c.moveToNext()) {
                Receipt r = new Receipt();
                r.id = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_ID));
                r.listId = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_LIST_ID));
                r.fileName = c.getString(c.getColumnIndexOrThrow(DbHelper.C_FILE_NAME));
                r.createdAt = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_CREATED_AT));
                result.add(r);
            }
        }
        return result;
    }

    public Receipt getReceipt(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(DbHelper.T_RECEIPTS, null,
                DbHelper.C_ID + "=?", new String[]{String.valueOf(id)},
                null, null, null)) {
            if (c.moveToFirst()) {
                Receipt r = new Receipt();
                r.id = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_ID));
                r.listId = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_LIST_ID));
                r.fileName = c.getString(c.getColumnIndexOrThrow(DbHelper.C_FILE_NAME));
                r.createdAt = c.getLong(c.getColumnIndexOrThrow(DbHelper.C_CREATED_AT));
                return r;
            }
        }
        return null;
    }

    /** 删除单张截图记录，返回其文件名以便调用方删除物理文件 */
    public String deleteReceipt(long id) {
        Receipt target = getReceipt(id);
        if (target != null) {
            helper.getWritableDatabase().delete(DbHelper.T_RECEIPTS,
                    DbHelper.C_ID + "=?", new String[]{String.valueOf(id)});
        }
        return target == null ? null : target.fileName;
    }

    private List<String> getReceiptFileNames(long listId) {
        List<String> files = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(DbHelper.T_RECEIPTS,
                new String[]{DbHelper.C_FILE_NAME},
                DbHelper.C_LIST_ID + "=?", new String[]{String.valueOf(listId)},
                null, null, null)) {
            while (c.moveToNext()) {
                files.add(c.getString(c.getColumnIndexOrThrow(DbHelper.C_FILE_NAME)));
            }
        }
        return files;
    }
}
