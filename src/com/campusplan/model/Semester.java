package com.campusplan.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * 学期配置与当前周计算。
 * 如果学校校历不同，只需要修改 START_DATE。
 */
public final class Semester {
    public static final int TOTAL_WEEKS = 20;
    public static final LocalDate START_DATE = LocalDate.of(2026, 9, 7);

    private Semester() {
    }

    /**
     * 按“开学的这一周算第 1 周”计算今天属于第几周。
     * 超出 1-20 的范围时做截断，保证界面和校验不会越界。
     */
    public static int currentWeek() {
        long weeks = ChronoUnit.WEEKS.between(START_DATE, LocalDate.now()) + 1;
        if (weeks < 1) {
            return 1;
        }
        if (weeks > TOTAL_WEEKS) {
            return TOTAL_WEEKS;
        }
        return (int) weeks;
    }
}
