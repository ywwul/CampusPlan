package com.campusplan;

import com.campusplan.model.Course;
import com.campusplan.model.HomeworkTask;
import com.campusplan.model.Task;
import com.campusplan.model.TimeSlot;
import com.campusplan.model.WeekType;
import com.campusplan.repo.FileRepository;
import com.campusplan.service.ScheduleService;
import com.campusplan.service.TaskService;
import com.campusplan.ui.CoursePanel;
import com.campusplan.ui.SchedulePanel;
import com.campusplan.ui.StatsPanel;
import com.campusplan.ui.TaskPanel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * 在 headless 模式下只构造/刷新四个面板，验证界面初始化没有运行时异常。
 * 不创建 JFrame，因此不依赖桌面环境。
 */
public class UiPanelSmokeTest {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path tempDir = Files.createTempDirectory("campusplan-ui-");
        ScheduleService schedule = new ScheduleService(new ArrayList<>(),
                new FileRepository(tempDir.resolve("courses.dat")));
        TaskService tasks = new TaskService(new ArrayList<>(),
                new FileRepository(tempDir.resolve("tasks.dat")));

        schedule.addCourse(new Course("C001", "高等数学", "张老师", "A101",
                new TimeSlot(1, 1, 2), 1, 16, WeekType.ODD, 4.0));
        schedule.addCourse(new Course("C002", "大学英语", "李老师", "B202",
                new TimeSlot(1, 1, 2), 1, 16, WeekType.EVEN, 2.0));
        schedule.addCourse(new Course("N001", "晚课", "王老师", "C305",
                new TimeSlot(5, 10, 12), 1, 20, WeekType.ALL, 2.0));
        tasks.addTask(new HomeworkTask("高数作业", "C001",
                LocalDateTime.now().plusHours(2), 3, 2));

        new SchedulePanel(schedule).refresh();
        new CoursePanel(schedule).refresh();
        new TaskPanel(tasks, schedule).refresh();
        new StatsPanel(schedule, tasks).refresh();
        System.out.println("UI PANEL SMOKE PASSED");
    }
}
