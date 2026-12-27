package com.campusplan.model;

import com.campusplan.util.CsvUtil;//转义
import java.io.Serializable; //导入 Serializable 接口
import java.util.Locale; //导入 Locale 类

/**
 * 课程实体：保存一门课的名称、教师、教室、时间段、周次与单双周。
 */
public class Course implements Comparable<Course>, Exportable, Serializable { //支持自然排序，可转成csv，可序列化
    private static final long serialVersionUID = 1L;//序列化版本号

    private String courseId; //编号
    private String name; //课程名
    private String teacher;
    private String classroom;
    private TimeSlot slot;
    private int startWeek;
    private int endWeek;
    private WeekType weekType; //周类型 单/双/全
    private double credit; //学分

    public Course(String courseId, String name, String teacher, String classroom,
                  TimeSlot slot, int startWeek, int endWeek, WeekType weekType,
                  double credit) {
        setCourseId(courseId);
        setName(name);
        setTeacher(teacher);
        setClassroom(classroom);
        setSlot(slot);
        setWeeks(startWeek, endWeek);
        setWeekType(weekType);
        setCredit(credit);
    }

    /**
     * 第 week 周是否需要上这门课。
     */
    public boolean matchesWeek(int week) {
        return week >= startWeek && week <= endWeek && weekType.matches(week);
    }

    public String getWeekRangeLabel() {
        String range = startWeek + "-" + endWeek + "周";
        return weekType == WeekType.ALL ? range : range + "（" + weekType.getLabel() + "）";
    }//1-16周 或者是 1-16周（单/双）

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        if (courseId == null || courseId.trim().isEmpty()) {
            throw new IllegalArgumentException("课程编号不能为空");
        }
        this.courseId = courseId.trim();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) { //null || 去掉首位空白字符为空
            throw new IllegalArgumentException("课程名称不能为空");
        }
        this.name = name.trim();
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher == null ? "" : teacher.trim();
    }

    public String getClassroom() {
        return classroom;
    }

    public void setClassroom(String classroom) {
        this.classroom = classroom == null ? "" : classroom.trim();
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public void setSlot(TimeSlot slot) {
        if (slot == null) {
            throw new IllegalArgumentException("上课时间段不能为空");
        }
        this.slot = slot;
    }

    public int getStartWeek() {
        return startWeek;
    }

    public int getEndWeek() {
        return endWeek;
    }

    /**
     * 设置周次区间，并要求 1 <= startWeek <= endWeek <= 20。
     */
    public void setWeeks(int startWeek, int endWeek) {//依旧检查+设置
        if (startWeek < 1 || startWeek > Semester.TOTAL_WEEKS) {
            throw new IllegalArgumentException(
                    "起始周必须在 1-" + Semester.TOTAL_WEEKS + " 之间：" + startWeek);
        }
        if (endWeek < 1 || endWeek > Semester.TOTAL_WEEKS) {
            throw new IllegalArgumentException(
                    "结束周必须在 1-" + Semester.TOTAL_WEEKS + " 之间：" + endWeek);
        }
        if (startWeek > endWeek) {
            throw new IllegalArgumentException(
                    "起始周不能晚于结束周：" + startWeek + "-" + endWeek);
        }
        this.startWeek = startWeek;
        this.endWeek = endWeek;
    }

    public WeekType getWeekType() {
        return weekType;
    }

    public void setWeekType(WeekType weekType) {
        if (weekType == null) {
            throw new IllegalArgumentException("周类型不能为空");
        }
        this.weekType = weekType;
    }

    public double getCredit() {
        return credit;
    }

    public void setCredit(double credit) {
        if (credit < 0) {
            throw new IllegalArgumentException("学分不能为负数：" + credit);
        }
        this.credit = credit;
    }

    /**
     * 课程的自然顺序：星期 -> 开始节 -> 课程名。
     */
    @Override
    public int compareTo(Course other) {
        int r = Integer.compare(this.slot.getDayOfWeek(), //x<y返回-1 balabala..
                other.slot.getDayOfWeek());
        if (r != 0) {
            return r;
        }
        r = Integer.compare(this.slot.getStartPeriod(),
                other.slot.getStartPeriod());
        if (r != 0) {
            return r;
        }
        return this.name.compareTo(other.name);
    }

    @Override
    public String toCsv() { //导出为CSV行
        return CsvUtil.escape(courseId) + ","
                + CsvUtil.escape(name) + ","
                + CsvUtil.escape(teacher) + ","
                + CsvUtil.escape(classroom) + ","
                + CsvUtil.escape(slot.getDayLabel()) + ","
                + slot.getStartPeriod() + "-" + slot.getEndPeriod() + ","
                + startWeek + ","
                + endWeek + ","
                + CsvUtil.escape(weekType.getLabel()) + ","
                + String.format(Locale.ROOT, "%.1f", credit);
    }

    @Override
    public String toString() {
        return courseId + " " + name;
    } //编号 名称 用于周课表
}
