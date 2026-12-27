package com.campusplan.service;

import com.campusplan.exception.ConflictException;
import com.campusplan.exception.DataAccessException;
import com.campusplan.model.Course;
import com.campusplan.model.Semester;
import com.campusplan.repo.DataRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 课程业务：增删改查、冲突检测、按周查询与排序。
 */
public class ScheduleService {
    private final List<Course> courses;
    private final DataRepository repository;

    public ScheduleService(List<Course> courses,
                           DataRepository repository) {
        this.courses = new ArrayList<>(courses);//依赖注入仓库
        this.repository = repository;
    }

    /**
     * 添加课程：先检查编号唯一，再检查时间冲突，最后保存。
     * 保存失败时回滚内存中的新增，保证内存和文件一致。
     */
    public void addCourse(Course course) throws ConflictException,
            DataAccessException {
        for (Course old : courses) {
            if (old.getCourseId().equals(course.getCourseId())) {
                throw new ConflictException(
                        "课程编号已存在：" + course.getCourseId());
            }
            if (timeConflict(old, course)) {
                throw new ConflictException(
                        "与《" + old.getName() + "》时间冲突："
                                + old.getSlot());
            }
        }
        courses.add(course);
        try {
            repository.saveCourses(courses);
        } catch (DataAccessException e) {
            courses.remove(course);//回滚呐
            throw e;
        }
    }

    /**
     * 修改课程：冲突检测时排除自身，避免“只改教室、不改时间”被误判。
     */
    public void updateCourse(Course course) throws ConflictException,
            DataAccessException {
        int index = indexOf(course.getCourseId());
        if (index < 0) {//先找
            throw new IllegalArgumentException(
                    "课程不存在：" + course.getCourseId());
        }
        for (int i = 0; i < courses.size(); i++) {
            if (i == index) {
                continue;//跳过自己
            }
            Course old = courses.get(i);
            if (old.getCourseId().equals(course.getCourseId())) {
                throw new ConflictException(
                        "课程编号已存在：" + course.getCourseId());
            }
            if (timeConflict(old, course)) {
                throw new ConflictException(
                        "与《" + old.getName() + "》时间冲突："
                                + old.getSlot());
            }
        }
        Course backup = courses.set(index, course);
        try {
            repository.saveCourses(courses);
        } catch (DataAccessException e) {
            courses.set(index, backup);
            throw e;
        }
    }

    public void deleteCourse(String courseId) throws DataAccessException {
        int index = indexOf(courseId);
        if (index < 0) {
            throw new IllegalArgumentException("课程不存在：" + courseId);
        }
        Course removed = courses.remove(index);
        try {
            repository.saveCourses(courses);
        } catch (DataAccessException e) {
            courses.add(index, removed);
            throw e;
        }
    }

    /**
     * 某周的课表：过滤出该周要上的课，再按 Course.compareTo 排序。
     */
    public List<Course> getWeekSchedule(int week) {
        if (week < 1 || week > Semester.TOTAL_WEEKS) {
            throw new IllegalArgumentException(
                    "周次必须在 1-" + Semester.TOTAL_WEEKS + " 之间：" + week);
        }
        List<Course> result = new ArrayList<>();
        for (Course course : courses) {
            if (course.matchesWeek(week)) {
                result.add(course);
            }
        }
        Collections.sort(result);
        return result;
    }

    /**
     * 返回副本，防止界面直接修改内部集合。
     */
    public List<Course> getAllCourses() {
        return new ArrayList<>(courses);
    }

    public Course findCourse(String courseId) {
        int index = indexOf(courseId);
        return index < 0 ? null : courses.get(index);
    }

    /**
     * 某周的课时总数（用于统计面板）。
     */
    public int totalPeriods(int week) {
        int total = 0;
        for (Course course : getWeekSchedule(week)) {
            total += course.getSlot().getPeriodCount();
        }
        return total;
    }

    private int indexOf(String courseId) {
        for (int i = 0; i < courses.size(); i++) {
            if (courses.get(i).getCourseId().equals(courseId)) {
                return i;
            }
        }
        return -1;
    }

    private boolean timeConflict(Course a, Course b) {
        return a.getSlot().overlaps(b.getSlot()) && weeksOverlap(a, b);
    }

    /**
     * 两门课是否存在共同的上课周。
     * 只比较周区间会误判单双周；只比较单双周会漏掉周次不重叠。
     */
    private boolean weeksOverlap(Course a, Course b) {
        int from = Math.max(a.getStartWeek(), b.getStartWeek());
        int to = Math.min(a.getEndWeek(), b.getEndWeek());
        for (int week = from; week <= to; week++) {
            if (a.getWeekType().matches(week)
                    && b.getWeekType().matches(week)) {
                return true;
            }
        }
        return false;
    }
}
