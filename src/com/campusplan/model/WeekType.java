package com.campusplan.model;

/**
 * 周类型：全周 / 单周 / 双周。
 * 用枚举而不是 boolean 或字符串，避免“单周/双周”判断写错。
 */
public enum WeekType {
    ALL("全周"),
    ODD("单周"),
    EVEN("双周");

    private final String label;

    WeekType(String label) {
        this.label = label;
    }

    /**
     * 第 week 周是否属于本类型。
     * 例：ODD 类型在第 1 周返回 true，在第 2 周返回 false。
     */
    public boolean matches(int week) {
        if (this == ALL) {
            return true;
        }
        if (this == ODD) {
            return week % 2 == 1;
        }
        return week % 2 == 0;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
