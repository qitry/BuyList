package com.qitry.buylist.data;

/**
 * 状态常量。清单与物品使用不同的「进行中」名称（ACTIVE / PENDING），
 * 但 DONE / ABANDONED 语义一致，便于统一展示。
 */
public final class Status {

    public static final String ACTIVE = "ACTIVE";
    public static final String PENDING = "PENDING";
    public static final String DONE = "DONE";
    public static final String ABANDONED = "ABANDONED";

    private Status() {
    }

    public static boolean isDone(String status) {
        return DONE.equals(status);
    }

    public static boolean isAbandoned(String status) {
        return ABANDONED.equals(status);
    }

    /** 是否为清单的「进行中」状态 */
    public static boolean isActive(String status) {
        return ACTIVE.equals(status);
    }

    /** 是否为物品的「待购买」状态 */
    public static boolean isPending(String status) {
        return PENDING.equals(status);
    }

    /** 清单状态字符串是否合法 */
    public static boolean isValidListStatus(String status) {
        return ACTIVE.equals(status) || DONE.equals(status) || ABANDONED.equals(status);
    }

    /** 物品状态字符串是否合法 */
    public static boolean isValidItemStatus(String status) {
        return PENDING.equals(status) || DONE.equals(status) || ABANDONED.equals(status);
    }
}
