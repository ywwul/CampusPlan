package com.campusplan;

import com.campusplan.exception.DataAccessException;
import com.campusplan.model.Course;
import com.campusplan.model.Task;
import com.campusplan.repo.FileRepository;
import com.campusplan.service.ReminderService;
import com.campusplan.service.ScheduleService;
import com.campusplan.service.TaskService;
import com.campusplan.ui.MainFrame;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * 程序入口：加载本地数据、创建服务与主窗口、启动提醒线程。
 */
public class Main {
    public static final Path DATA_DIR = Path.of("data");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                launch();
            }
        });
    }

    private static void launch() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 系统外观不可用时使用 Swing 默认外观
        }

        Path coursesFile = DATA_DIR.resolve("courses.dat");
        Path tasksFile = DATA_DIR.resolve("tasks.dat");
        FileRepository courseRepository = new FileRepository(coursesFile);
        FileRepository taskRepository = new FileRepository(tasksFile);

        List<Course> courses = new ArrayList<>();
        List<Task> tasks = new ArrayList<>();
        // 分开读取，某一份文件损坏时，另一份仍可正常加载。
        try {
            courses = courseRepository.loadCourses();
        } catch (DataAccessException e) {
            backupAndWarn(coursesFile, "课程", e);
        }
        try {
            tasks = taskRepository.loadTasks();
        } catch (DataAccessException e) {
            backupAndWarn(tasksFile, "任务", e);
        }

        ScheduleService scheduleService = new ScheduleService(courses, courseRepository);
        TaskService taskService = new TaskService(tasks, taskRepository);

        MainFrame frame = new MainFrame(scheduleService, taskService);
        ReminderService reminderService = new ReminderService(taskService, frame);
        frame.setReminderService(reminderService);
        frame.setVisible(true);
        frame.startReminder();
    }

    /**
     * 读取失败时把原数据文件备份为 .bak，再以空数据启动，避免下次保存直接覆盖损坏文件。
     */
    private static void backupAndWarn(Path file, String label, DataAccessException e) {
        Path backup = file.resolveSibling(file.getFileName().toString() + ".bak");
        String backupMessage = "";
        if (Files.exists(file)) {
            try {
                Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
                backupMessage = "\n原文件已备份为：" + backup.toAbsolutePath();
            } catch (IOException ex) {
                backupMessage = "\n原文件备份失败：" + ex.getMessage();
            }
        }
        JOptionPane.showMessageDialog(null,
                label + "数据读取失败，将以空数据启动。"
                        + "\n" + e.getMessage() + backupMessage,
                "数据读取失败", JOptionPane.ERROR_MESSAGE);
    }
}
