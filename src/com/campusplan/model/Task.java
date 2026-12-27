package com.campusplan.model;

import com.campusplan.util.CsvUtil;
import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 学习任务的抽象父类：作业和考试共享标题、截止时间、优先级、完成状态等字段。
 */
public abstract class Task implements Exportable, Serializable {
    private static final long serialVersionUID = 1L;

    public static final int MIN_PRIORITY = 1;
    public static final int MAX_PRIORITY = 3;
    public static final DateTimeFormatter DEADLINE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");//截至时间格式

    private String taskId;
    private String title;
    private String courseId;
    private LocalDateTime deadline;
    private boolean done;
    private int priority;

    protected Task(String title, String courseId, LocalDateTime deadline,
                   int priority) {
        setTitle(title);
        setCourseId(courseId); //所属课程
        setDeadline(deadline);
        setPriority(priority);
        this.done = false;
    }

    /**
     * 子类必须给出任务类型标签：作业 / 考试。
     */
    public abstract String getTypeLabel();

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId == null ? null : taskId.trim();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("任务标题不能为空");
        }
        this.title = title.trim();
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId == null ? "" : courseId.trim();
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        if (deadline == null) {
            throw new IllegalArgumentException("截止时间不能为空");
        }
        this.deadline = deadline;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        if (priority < MIN_PRIORITY || priority > MAX_PRIORITY) {
            throw new IllegalArgumentException(
                    "优先级必须在 1-3 之间：" + priority);
        }
        this.priority = priority;
    }

    /**
     * 距离截止时间还有多少分钟；负值表示已经过期。
     */
    public long remainingMinutes() {
        return Duration.between(LocalDateTime.now(), deadline).toMinutes();
    }

    /**
     * 只有未完成且已过截止时间的任务才算逾期。
     */
    public boolean isOverdue() {
        return !done && remainingMinutes() < 0;
    }

    /**
     * 给界面着色与筛选使用的状态文字。
     */
    public String deadlineState() {
        if (isOverdue()) {
            return "已逾期";
        }
        long m = remainingMinutes();
        if (m <= 60) {
            return "1小时内";
        }
        if (m <= 24 * 60) {
            return "24小时内";
        }
        if (m <= 72 * 60) {
            return "72小时内";
        }
        return "正常";
    }

    @Override
    public String toCsv() {
        return CsvUtil.escape(taskId) + ","
                + CsvUtil.escape(title) + ","
                + CsvUtil.escape(getTypeLabel()) + ","
                + CsvUtil.escape(courseId) + ","
                + deadline.format(DEADLINE_FORMAT) + ","
                + priority + ","
                + (done ? "已完成" : "未完成");
    }

    @Override
    public String toString() {
        return title;
    }
}
