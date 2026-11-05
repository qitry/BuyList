package com.qitry.buylist.data;

/** 一张付款截图，数据库只存文件名，不存绝对路径 */
public class Receipt {

    public long id;
    public long listId;
    public String fileName;
    public long createdAt;
}
