package com.campusplan.service;

import com.campusplan.exception.ConflictException;
import com.campusplan.exception.DataAccessException;
import com.campusplan.model.Course;
import com.campusplan.model.ExamTask;
import com.campusplan.model.HomeworkTask;
import com.campusplan.model.TimeSlot;
import com.campusplan.model.WeekType;
import java.time.LocalDateTime;

/**
 * 可选功能：一键补充示例课程和示例任务，方便演示和测试。
 * 课程按编号去重；只有当前没有任务时才添加任务。
 */
public class DemoDataService {
    private final ScheduleService scheduleService;
    private final TaskService taskService;

    public DemoDataService(ScheduleService scheduleService,
                           TaskService taskService) {
        this.scheduleService = scheduleService;
        this.taskService = taskService;
    }

    public String load() throws ConflictException, DataAccessException {
        int addedCourses = 0;
        addedCourses += addCourseIfAbsent(new Course("C001", "高等数学",
                "张老师", "A101", new TimeSlot(1, 1, 2),
                1, 16, WeekType.ODD, 4.0));
        addedCourses += addCourseIfAbsent(new Course("C002", "大学英语",
                "李老师", "B202", new TimeSlot(1, 1, 2),
                1, 16, WeekType.EVEN, 2.0));
        addedCourses += addCourseIfAbsent(new Course("C003", "数据结构",
                "王老师", "A305", new TimeSlot(2, 3, 4),
                1, 16, WeekType.ALL, 3.0));
        addedCourses += addCourseIfAbsent(new Course("C004", "体育",
                "陈老师", "操场", new TimeSlot(3, 1, 2),
                1, 8, WeekType.ALL, 1.0));

        int addedTasks = 0;
        if (taskService.getTaskCount() == 0) {
            LocalDateTime now = LocalDateTime.now()
                    .withSecond(0).withNano(0);
            taskService.addTask(new HomeworkTask("数据结构实验", "C003",
                    now.minusHours(2), 3, 3));
            taskService.addTask(new HomeworkTask("高数第3章习题", "C001",
                    now.plusMinutes(50), 3, 2));
            LocalDateTime tomorrowEvening = now.plusDays(1)
                    .withHour(18).withMinute(0);
            taskService.addTask(new HomeworkTask("英语作文", "C002",
                    tomorrowEvening, 2, 2));
            LocalDateTime examDay = now.plusDays(4)
                    .withHour(9).withMinute(0);
            taskService.addTask(new ExamTask("数据结构期末考试", "C003",
                    examDay, 3, "A305"));
            addedTasks = 4;
        }
        return "已补充 " + addedCourses + " 门课程、" + addedTasks
                + " 条任务（已有数据不会重复添加）。";
    }

    private int addCourseIfAbsent(Course course)
            throws ConflictException, DataAccessException {
        if (scheduleService.findCourse(course.getCourseId()) != null) {
            return 0;
        }
        scheduleService.addCourse(course);
        return 1;
    }
}
