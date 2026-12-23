package com.campusplan.model;

import java.time.LocalDateTime;

/**
 * 作业类任务，额外记录预计完成时长。
 */
public class HomeworkTask extends Task {
    private static final long serialVersionUID = 1L;

    private int estimatedHours;

    public HomeworkTask(String title, String courseId, LocalDateTime deadline,
                        int priority, int estimatedHours) {
        super(title, courseId, deadline, priority);
        setEstimatedHours(estimatedHours);
    }

    @Override
    public String getTypeLabel() {
        return "作业";
    }

    public int getEstimatedHours() {
        return estimatedHours;
    }

    public void setEstimatedHours(int estimatedHours) {
        if (estimatedHours < 0 || estimatedHours > 99) {
            throw new IllegalArgumentException(
                    "预计完成时长必须在 0-99 小时之间：" + estimatedHours);
        }
        this.estimatedHours = estimatedHours;
    }
}
