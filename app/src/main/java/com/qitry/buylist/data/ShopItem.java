package com.qitry.buylist.data;

/** 清单里的一条要买的东西 */
public class ShopItem {

    public long id;
    public long listId;
    public String name;
    /** 自由文本，支持「2 斤」「1 箱」「看着买」等 */
    public String quantity;
    public String note;
    public String status;
    public String statusReason;
    public long createdAt;
    public long updatedAt;
}
