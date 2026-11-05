package com.qitry.buylist.data;

/** 一份购物清单 */
public class ShopList {

    public long id;
    public String title;
    public String note;
    public String status;
    public String statusReason;
    public long createdAt;
    public long updatedAt;

    /** 列表展示用的统计字段（不属于数据库列） */
    public int itemCount;
    public int doneCount;
    public int receiptCount;
}
