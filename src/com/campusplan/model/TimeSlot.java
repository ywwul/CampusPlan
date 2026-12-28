package com.campusplan.model;

import java.io.Serializable;
import java.util.Objects; //导入Object工具类

/**
 * 时间段：星期几 + 从第几节到第几节。
 * 做成不可变值对象，避免外部直接改动内部状态。
 */
public class TimeSlot implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final int MIN_DAY = 1;
    public static final int MAX_DAY = 7;
    public static final int MIN_PERIOD = 1;
    public static final int MAX_PERIOD = 12; // 每天最多安排 12 节课

    private static final String[] DAY_LABELS =
            {"", "周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private final int dayOfWeek;
    private final int startPeriod;
    private final int endPeriod;

    public TimeSlot(int dayOfWeek, int startPeriod, int endPeriod) { //构造时先集中校验，否则构造
        validateDay(dayOfWeek);//校验星期是否合法
        validatePeriod(startPeriod, "开始节");
        validatePeriod(endPeriod, "结束节");
        if (startPeriod > endPeriod) {
            throw new IllegalArgumentException(
                    "开始节不能晚于结束节：" + startPeriod + "-" + endPeriod);
        }
        this.dayOfWeek = dayOfWeek;
        this.startPeriod = startPeriod;
        this.endPeriod = endPeriod;
    }

    /**
     * 两个时间段是否重叠。
     * 先比较星期；同一天再看节次区间是否相交。
     */
    public boolean overlaps(TimeSlot other) {//判断是否重叠
        if (other == null) {
            return false;
        }
        if (this.dayOfWeek != other.dayOfWeek) {
            return false;
        }
        return this.startPeriod <= other.endPeriod
                && other.startPeriod <= this.endPeriod;//区间检测
    }

    public int getDayOfWeek() {
        return dayOfWeek;
    }

    public int getStartPeriod() {
        return startPeriod;
    }

    public int getEndPeriod() {
        return endPeriod;
    }

    public String getDayLabel() {
        return DAY_LABELS[dayOfWeek];
    }

    public int getPeriodCount() {
        return endPeriod - startPeriod + 1;
    }//算节数

    private static void validateDay(int dayOfWeek) {
        if (dayOfWeek < MIN_DAY || dayOfWeek > MAX_DAY) {
            throw new IllegalArgumentException("星期必须在 1-7 之间：" + dayOfWeek);
        }
    }

    private static void validatePeriod(int period, String name) {
        if (period < MIN_PERIOD || period > MAX_PERIOD) {
            throw new IllegalArgumentException(
                    name + "必须在 1-" + MAX_PERIOD + " 之间：" + period);
        }
    }

    @Override
    public String toString() {
        return getDayLabel() + " " + startPeriod + "-" + endPeriod + "节";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TimeSlot)) {
            return false;
        }
        TimeSlot other = (TimeSlot) o;
        return dayOfWeek == other.dayOfWeek
                && startPeriod == other.startPeriod
                && endPeriod == other.endPeriod;
    }

    @Override
    public int hashCode() {
        return Objects.hash(dayOfWeek, startPeriod, endPeriod);
    }//返回一个hash值
}
