package com.campusplan.model;

import java.time.LocalDateTime;

/**
 * 考试类任务，额外记录考试地点。
 */
public class ExamTask extends Task {
    private static final long serialVersionUID = 1L;

    private String location;

    public ExamTask(String title, String courseId, LocalDateTime deadline,
                    int priority, String location) {
        super(title, courseId, deadline, priority);
        setLocation(location);
    }

    @Override
    public String getTypeLabel() {
        return "考试";
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location == null ? "" : location.trim();
    }
}
