package com.qitry.buylist.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "buylist.db";
    private static final int DB_VERSION = 1;

    public static final String T_LISTS = "lists";
    public static final String T_ITEMS = "items";
    public static final String T_RECEIPTS = "receipts";

    public static final String C_ID = "id";
    public static final String C_LIST_ID = "list_id";
    public static final String C_TITLE = "title";
    public static final String C_NOTE = "note";
    public static final String C_STATUS = "status";
    public static final String C_STATUS_REASON = "status_reason";
    public static final String C_CREATED_AT = "created_at";
    public static final String C_UPDATED_AT = "updated_at";
    public static final String C_NAME = "name";
    public static final String C_QUANTITY = "quantity";
    public static final String C_FILE_NAME = "file_name";

    public DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_LISTS + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_TITLE + " TEXT NOT NULL, "
                + C_NOTE + " TEXT NOT NULL DEFAULT '', "
                + C_STATUS + " TEXT NOT NULL DEFAULT '" + Status.ACTIVE + "', "
                + C_STATUS_REASON + " TEXT NOT NULL DEFAULT '', "
                + C_CREATED_AT + " INTEGER NOT NULL, "
                + C_UPDATED_AT + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_ITEMS + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_LIST_ID + " INTEGER NOT NULL, "
                + C_NAME + " TEXT NOT NULL, "
                + C_QUANTITY + " TEXT NOT NULL DEFAULT '', "
                + C_NOTE + " TEXT NOT NULL DEFAULT '', "
                + C_STATUS + " TEXT NOT NULL DEFAULT '" + Status.PENDING + "', "
                + C_STATUS_REASON + " TEXT NOT NULL DEFAULT '', "
                + C_CREATED_AT + " INTEGER NOT NULL, "
                + C_UPDATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY (" + C_LIST_ID + ") REFERENCES " + T_LISTS + "(" + C_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE " + T_RECEIPTS + " ("
                + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + C_LIST_ID + " INTEGER NOT NULL, "
                + C_FILE_NAME + " TEXT NOT NULL, "
                + C_CREATED_AT + " INTEGER NOT NULL, "
                + "FOREIGN KEY (" + C_LIST_ID + ") REFERENCES " + T_LISTS + "(" + C_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX idx_items_list ON " + T_ITEMS + "(" + C_LIST_ID + ")");
        db.execSQL("CREATE INDEX idx_receipts_list ON " + T_RECEIPTS + "(" + C_LIST_ID + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 目前只有 v1，后续版本在此做迁移
    }
}
