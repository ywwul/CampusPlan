package com.campusplan;

import com.campusplan.repo.FileRepository;
import com.campusplan.service.ReminderService;
import com.campusplan.service.ScheduleService;
import com.campusplan.service.TaskService;
import com.campusplan.ui.MainFrame;
import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import javax.swing.SwingUtilities;

/**
 * 验证主窗口能被创建、四个页签能装好；在没有桌面环境时自动跳过。
 */
public class MainFrameSmokeTest {
    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("SKIP: 当前环境没有桌面，跳过 MainFrame 测试");
            return;
        }
        Path tempDir = Files.createTempDirectory("campusplan-frame-");
        ScheduleService schedule = new ScheduleService(new ArrayList<>(),
                new FileRepository(tempDir.resolve("courses.dat")));
        TaskService tasks = new TaskService(new ArrayList<>(),
                new FileRepository(tempDir.resolve("tasks.dat")));
        final Throwable[] error = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                MainFrame frame = new MainFrame(schedule, tasks);
                frame.setReminderService(new ReminderService(tasks, frame));
                frame.dispose();
            } catch (Throwable t) {
                error[0] = t;
            }
        });
        if (error[0] != null) {
            throw new AssertionError("MainFrame 创建失败", error[0]);
        }
        System.out.println("MAINFRAME SMOKE PASSED (未显示窗口)");
    }
}
