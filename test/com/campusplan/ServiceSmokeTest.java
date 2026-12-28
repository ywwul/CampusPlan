package com.campusplan;

import com.campusplan.exception.ConflictException;
import com.campusplan.model.Course;
import com.campusplan.model.ExamTask;
import com.campusplan.model.HomeworkTask;
import com.campusplan.model.Task;
import com.campusplan.model.TimeSlot;
import com.campusplan.model.WeekType;
import com.campusplan.repo.FileRepository;
import com.campusplan.service.CsvExporter;
import com.campusplan.service.DemoDataService;
import com.campusplan.service.ReminderService;
import com.campusplan.service.ScheduleService;
import com.campusplan.service.TaskService;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * 不依赖 JUnit 的服务层冒烟测试。
 * 运行方式（在 CampusPlan 目录下）：
 *   javac -encoding UTF-8 -d out <src 下所有 .java>
 *   javac -encoding UTF-8 -cp out -d test-out test\com\campusplan\ServiceSmokeTest.java
 *   java -cp "out;test-out" com.campusplan.ServiceSmokeTest
 */
public class ServiceSmokeTest {
    private interface Action {
        void run() throws Exception;
    }

    private static int passed;

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("campusplan-smoke-");
        try {
            testTimeAndValidation();
            testScheduleService(tempDir);
            testTaskService(tempDir);
            testCsvExport(tempDir);
            testDemoData(tempDir);
            testReminderService(tempDir);
            System.out.println("ALL TESTS PASSED: " + passed + " checks");
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private static void testTimeAndValidation() throws Exception {
        check(new TimeSlot(1, 1, 12).getPeriodCount() == 12, "全天应有 12 节");
        expectThrows(IllegalArgumentException.class,
                () -> new TimeSlot(1, 0, 1), "不能从第 0 节开始");
        expectThrows(IllegalArgumentException.class,
                () -> new TimeSlot(1, 12, 13), "不能排到第 13 节");
        check(WeekType.ALL.matches(2) && WeekType.ODD.matches(3)
                && !WeekType.ODD.matches(4) && WeekType.EVEN.matches(4),
                "WeekType.matches");
        check(new TimeSlot(1, 1, 2).overlaps(new TimeSlot(1, 2, 3)),
                "相邻节次应视为重叠");
        check(!new TimeSlot(1, 1, 2).overlaps(new TimeSlot(1, 3, 4)),
                "1-2 与 3-4 不应重叠");
        check(!new TimeSlot(1, 1, 2).overlaps(new TimeSlot(2, 1, 2)),
                "不同星期不应重叠");
        expectThrows(IllegalArgumentException.class,
                () -> new TimeSlot(8, 1, 2), "星期越界");
        expectThrows(IllegalArgumentException.class,
                () -> new TimeSlot(1, 4, 2), "开始节晚于结束节");
        expectThrows(IllegalArgumentException.class,
                () -> new Course("", "x", "", "", new TimeSlot(1, 1, 2),
                        1, 16, WeekType.ALL, 2.0), "空课程编号");
        expectThrows(IllegalArgumentException.class,
                () -> new Course("C1", "x", "", "", new TimeSlot(1, 1, 2),
                        10, 3, WeekType.ALL, 2.0), "起始周晚于结束周");
    }

    private static void testScheduleService(Path tempDir) throws Exception {
        FileRepository repository =
                new FileRepository(tempDir.resolve("courses.dat"));
        ScheduleService service = new ScheduleService(new ArrayList<>(), repository);

        service.addCourse(course("C001", "高等数学", 1, 1, 2, 1, 16,
                WeekType.ODD));
        service.addCourse(course("C002", "大学英语", 1, 1, 2, 1, 16,
                WeekType.EVEN));
        service.addCourse(course("C003", "数据结构", 2, 3, 4, 1, 16,
                WeekType.ALL));
        service.addCourse(course("C004", "体育", 3, 1, 2, 1, 8,
                WeekType.ALL));
        service.addCourse(course("C005", "形势与政策", 1, 1, 2, 17, 20,
                WeekType.ALL));

        expectThrows(ConflictException.class,
                () -> service.addCourse(course("C001", "重复编号", 4, 1, 2,
                        1, 16, WeekType.ALL)), "重复课程编号");
        expectThrows(ConflictException.class,
                () -> service.addCourse(course("C099", "操作系统", 1, 1, 2,
                        1, 16, WeekType.ALL)), "全周课程应与单/双周课程冲突");

        // 单周和双周同时间不冲突；周次不重叠也不冲突，以上已通过添加成功验证。
        List<Course> week1 = service.getWeekSchedule(1);
        check(containsCourse(week1, "C001") && !containsCourse(week1, "C002")
                        && containsCourse(week1, "C004")
                        && !containsCourse(week1, "C005"),
                "第 1 周过滤结果");
        List<Course> week2 = service.getWeekSchedule(2);
        check(containsCourse(week2, "C002") && !containsCourse(week2, "C001"),
                "第 2 周过滤结果");
        check(!containsCourse(service.getWeekSchedule(9), "C004"),
                "第 9 周不应出现第 1-8 周的体育");
        check(containsCourse(service.getWeekSchedule(18), "C005"),
                "第 18 周应显示形势与政策");
        check(week1.get(0).getSlot().getDayOfWeek()
                        <= week1.get(week1.size() - 1).getSlot().getDayOfWeek(),
                "周课表应按星期排序");

        // 修改教室不影响冲突；修改成冲突时间应被拦截
        Course changed = course("C001", "高等数学", 1, 1, 2, 1, 16,
                WeekType.ODD);
        changed.setTeacher("张老师");
        changed.setClassroom("A101");
        service.updateCourse(changed);
        check("张老师".equals(service.findCourse("C001").getTeacher()),
                "修改课程成功");
        expectThrows(ConflictException.class,
                () -> service.updateCourse(course("C004", "体育", 1, 1, 2,
                        1, 16, WeekType.ALL)), "修改后与已有课程冲突");

        // 重新从文件加载，课程数量和内容应保持一致
        ScheduleService reloaded = new ScheduleService(
                repository.loadCourses(), repository);
        check(reloaded.getAllCourses().size() == 5, "课程持久化数量");
        check(reloaded.findCourse("C001") != null
                        && "张老师".equals(reloaded.findCourse("C001").getTeacher()),
                "课程持久化内容");

        // 第 12 节也要参与冲突检测、课时统计和文件保存。
        int before = service.totalPeriods(1);
        service.addCourse(course("N001", "晚课", 5, 10, 12, 1, 1, WeekType.ALL));
        check(service.totalPeriods(1) == before + 3, "第 10-12 节增加 3 课时");
        expectThrows(ConflictException.class,
                () -> service.addCourse(course("N002", "重叠课程", 5, 12, 12,
                        1, 1, WeekType.ALL)), "第 12 节重叠");
        ScheduleService saved = new ScheduleService(repository.loadCourses(), repository);
        check(saved.findCourse("N001").getSlot().getEndPeriod() == 12,
                "重读后保留第 12 节");
    }

    private static void testTaskService(Path tempDir) throws Exception {
        FileRepository repository =
                new FileRepository(tempDir.resolve("tasks.dat"));
        TaskService service = new TaskService(new ArrayList<>(), repository);
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);

        Task overdue = new HomeworkTask("数据结构实验", "C003",
                now.minusHours(2), 3, 3);
        Task soon = new HomeworkTask("高数第3章习题", "C001",
                now.plusMinutes(50), 2, 2);
        Task later = new ExamTask("数据结构期末考试", "C003",
                now.plusDays(2), 3, "A305");
        Task far = new HomeworkTask("英语作文", "C002",
                now.plusDays(4), 1, 1);
        service.addTask(overdue);
        service.addTask(soon);
        service.addTask(later);
        service.addTask(far);

        check("T001".equals(overdue.getTaskId())
                        && "T004".equals(far.getTaskId()),
                "任务编号自动生成");
        check(service.getTaskCount() == 4, "任务总数");
        check(service.countOverdue() == 1, "逾期任务数");
        check("已逾期".equals(overdue.deadlineState()), "逾期状态文字");
        check("1小时内".equals(soon.deadlineState()), "1 小时内状态文字");

        List<Task> sorted = service.getSortedTasks();
        check(sorted.get(0).getTaskId().equals("T001")
                        && sorted.get(1).getTaskId().equals("T002")
                        && sorted.get(2).getTaskId().equals("T003")
                        && sorted.get(3).getTaskId().equals("T004"),
                "按截止时间排序");
        List<Task> byPriority = service.getSortedTasksByPriority();
        check(byPriority.get(0).getTaskId().equals("T001")
                        && byPriority.get(1).getTaskId().equals("T003")
                        && byPriority.get(2).getTaskId().equals("T002")
                        && byPriority.get(3).getTaskId().equals("T004"),
                "按优先级排序");

        check(service.getUnfinishedTasks().size() == 4, "未完成任务数");
        check(Math.abs(service.completionRate()) < 0.0001, "初始完成率");
        service.completeTask("T002", true);
        check(service.getCompletedCount() == 1, "完成任务数");
        check(Math.abs(service.completionRate() - 0.25) < 0.0001,
                "完成率 25%");
        check(service.getUnfinishedTasks().size() == 3, "完成后未完成列表");
        expectThrows(IllegalArgumentException.class,
                () -> service.completeTask("T999", true), "不存在的任务");

        TaskService reloaded = new TaskService(repository.loadTasks(), repository);
        check(reloaded.getTaskCount() == 4, "任务持久化数量");
        check(reloaded.getCompletedCount() == 1, "任务完成状态持久化");
    }

    private static void testCsvExport(Path tempDir) throws Exception {
        FileRepository courseRepo =
                new FileRepository(tempDir.resolve("csv-courses.dat"));
        ScheduleService schedule = new ScheduleService(new ArrayList<>(), courseRepo);
        schedule.addCourse(course("C001", "高等数学", 1, 1, 2, 1, 16,
                WeekType.ODD));

        FileRepository taskRepo =
                new FileRepository(tempDir.resolve("csv-tasks.dat"));
        TaskService tasks = new TaskService(new ArrayList<>(), taskRepo);
        tasks.addTask(new HomeworkTask("高数作业", "C001",
                LocalDateTime.of(2026, 12, 25, 22, 0), 3, 2));

        Path courseCsv = tempDir.resolve("exports").resolve("courses.csv");
        CsvExporter.exportCourses(courseCsv, schedule.getAllCourses());
        Path taskCsv = tempDir.resolve("exports").resolve("tasks.csv");
        CsvExporter.exportTasks(taskCsv, tasks.getSortedTasks());

        List<String> courseLines = Files.readAllLines(courseCsv, StandardCharsets.UTF_8);
        List<String> taskLines = Files.readAllLines(taskCsv, StandardCharsets.UTF_8);
        check(courseLines.size() == 2, "课程 CSV 行数");
        check(courseLines.get(0).startsWith("\uFEFF编号,名称"),
                "CSV 应有 UTF-8 BOM 和表头");
        check(courseLines.get(1).startsWith("C001,高等数学"),
                "课程 CSV 内容");
        check(taskLines.size() == 2 && taskLines.get(1).contains("T001"),
                "任务 CSV 内容");
    }

    private static void testReminderService(Path tempDir) throws Exception {
        FileRepository repository =
                new FileRepository(tempDir.resolve("reminder-tasks.dat"));
        TaskService tasks = new TaskService(new ArrayList<>(), repository);
        tasks.addTask(new HomeworkTask("提醒测试", "C001",
                LocalDateTime.now().plusMinutes(50), 3, 1));

        AtomicInteger reminders = new AtomicInteger();
        CountDownLatch latch = new CountDownLatch(1);
        ReminderService reminder = new ReminderService(tasks, (task, minutes) -> {
            reminders.incrementAndGet();
            latch.countDown();
        });
        reminder.start();
        check(latch.await(5, TimeUnit.SECONDS), "提醒线程应在启动后触发");
        Thread.sleep(300);
        check(reminders.get() == 1, "首次提醒次数");

        // 再手动执行一次扫描：同一任务同一级别不应重复提醒
        Method checkMethod = ReminderService.class.getDeclaredMethod("check");
        checkMethod.setAccessible(true);
        checkMethod.invoke(reminder);
        Thread.sleep(200);
        check(reminders.get() == 1, "同一任务同一级别只提醒一次");
        reminder.stop();
    }

    private static void testDemoData(Path tempDir) throws Exception {
        ScheduleService schedule = new ScheduleService(new ArrayList<>(),
                new FileRepository(tempDir.resolve("demo-courses.dat")));
        TaskService tasks = new TaskService(new ArrayList<>(),
                new FileRepository(tempDir.resolve("demo-tasks.dat")));
        DemoDataService demo = new DemoDataService(schedule, tasks);
        String first = demo.load();
        check(schedule.getAllCourses().size() == 4, "演示课程数量");
        check(tasks.getTaskCount() == 4, "演示任务数量");
        String second = demo.load();
        check(schedule.getAllCourses().size() == 4
                        && tasks.getTaskCount() == 4,
                "演示数据重复载入不重复添加");
        System.out.println("INFO: " + first + " / " + second);
    }

    // ------------------------------------------------------------------
    private static Course course(String id, String name, int day, int startPeriod,
                                int endPeriod, int startWeek, int endWeek,
                                WeekType weekType) {
        return new Course(id, name, "测试老师", "A101",
                new TimeSlot(day, startPeriod, endPeriod),
                startWeek, endWeek, weekType, 2.0);
    }

    private static boolean containsCourse(List<Course> courses, String id) {
        return courses.stream().anyMatch(c -> c.getCourseId().equals(id));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
        passed++;
        System.out.println("PASS: " + message);
    }

    private static <T extends Throwable> void expectThrows(Class<T> type,
                                                           Action action,
                                                           String message)
            throws Exception {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                passed++;
                System.out.println("PASS: " + message + " (" + t.getMessage() + ")");
                return;
            }
            throw new AssertionError("FAILED: " + message
                    + " - 期望 " + type.getSimpleName() + "，实际 "
                    + t.getClass().getSimpleName(), t);
        }
        throw new AssertionError("FAILED: " + message + " - 没有抛出异常");
    }

    private static void deleteRecursively(Path dir) {
        try {
            if (Files.notExists(dir)) {
                return;
            }
            try (Stream<Path> paths = Files.walk(dir)) {
                paths.sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (IOException ignored) {
                                // 测试临时目录清理失败不影响测试结果
                            }
                        });
            }
        } catch (IOException ignored) {
            // 清理失败不影响测试结果
        }
    }
}
