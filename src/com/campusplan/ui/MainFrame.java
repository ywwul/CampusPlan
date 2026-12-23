package com.campusplan.ui;

import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ChangeEvent;
import com.campusplan.exception.ConflictException;
import com.campusplan.exception.DataAccessException;
import com.campusplan.model.Task;
import com.campusplan.service.CsvExporter;
import com.campusplan.service.DemoDataService;
import com.campusplan.service.ReminderListener;
import com.campusplan.service.ReminderService;
import com.campusplan.service.ScheduleService;
import com.campusplan.service.TaskService;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/**
 * 主窗口：四个页签 + 菜单栏 + 状态栏，并实现提醒回调。
 */
public class MainFrame extends JFrame implements ReminderListener {
    private final ScheduleService scheduleService;
    private final TaskService taskService;
    private final SchedulePanel schedulePanel;
    private final CoursePanel coursePanel;
    private final TaskPanel taskPanel;
    private final StatsPanel statsPanel;
    private final JTabbedPane tabs;
    private final JLabel statusLabel = new JLabel("就绪");
    private ReminderService reminderService;

    public MainFrame(ScheduleService scheduleService, TaskService taskService) {
        super("CampusPlan - 课表与学习任务管理系统");
        this.scheduleService = scheduleService;
        this.taskService = taskService;

        schedulePanel = new SchedulePanel(scheduleService);
        coursePanel = new CoursePanel(scheduleService);
        taskPanel = new TaskPanel(taskService, scheduleService);
        statsPanel = new StatsPanel(scheduleService, taskService);

        tabs = new JTabbedPane();
        tabs.addTab("周课表", schedulePanel);
        tabs.addTab("课程管理", coursePanel);
        tabs.addTab("学习任务", taskPanel);
        tabs.addTab("统计", statsPanel);
        tabs.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                refreshSelectedPanel();
            }
        });

        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
        statusLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 10, 4, 10));
        add(statusLabel, BorderLayout.SOUTH);
        setJMenuBar(createMenuBar());

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeApplication();
            }
        });
        setMinimumSize(new Dimension(1000, 660));
        setSize(1120, 740);
        setLocationRelativeTo(null);
        statusLabel.setText("就绪 · 数据保存在 data/ 目录，CSV 导出到 exports/ 目录");
    }

    public void setReminderService(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    public void startReminder() {
        if (reminderService != null) {
            reminderService.start();
        }
    }

    private void refreshSelectedPanel() {
        Component selected = tabs.getSelectedComponent();
        if (selected == schedulePanel) {
            schedulePanel.refresh();
        } else if (selected == coursePanel) {
            coursePanel.refresh();
        } else if (selected == taskPanel) {
            taskPanel.refresh();
        } else if (selected == statsPanel) {
            statsPanel.refresh();
        }
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("文件");

        JMenuItem exportCourses = new JMenuItem("导出课程 CSV");
        exportCourses.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportCourses();
            }
        });
        fileMenu.add(exportCourses);

        JMenuItem exportTasks = new JMenuItem("导出任务 CSV");
        exportTasks.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                exportTasks();
            }
        });
        fileMenu.add(exportTasks);

        JMenuItem demoItem = new JMenuItem("载入演示数据");
        demoItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadDemoData();
            }
        });
        fileMenu.add(demoItem);

        fileMenu.addSeparator();
        JMenuItem exitItem = new JMenuItem("退出");
        exitItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                closeApplication();
            }
        });
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);

        JMenu helpMenu = new JMenu("帮助");
        JMenuItem about = new JMenuItem("关于 CampusPlan");
        about.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showAbout();
            }
        });
        helpMenu.add(about);
        menuBar.add(helpMenu);

        return menuBar;
    }

    private void exportCourses() {
        Path path = Path.of("exports", "courses.csv");
        try {
            CsvExporter.exportCourses(path, scheduleService.getAllCourses());
            statusLabel.setText("课程已导出：" + path.toAbsolutePath());
            UiUtils.showInfo(this, "导出成功",
                    "课程表已导出到：\n" + path.toAbsolutePath());
        } catch (IOException e) {
            UiUtils.showError(this, "导出课程失败", e);
        }
    }

    private void exportTasks() {
        Path path = Path.of("exports", "tasks.csv");
        try {
            CsvExporter.exportTasks(path, taskService.getSortedTasks());
            statusLabel.setText("任务已导出：" + path.toAbsolutePath());
            UiUtils.showInfo(this, "导出成功",
                    "任务列表已导出到：\n" + path.toAbsolutePath());
        } catch (IOException e) {
            UiUtils.showError(this, "导出任务失败", e);
        }
    }

    private void showAbout() {
        JOptionPane.showMessageDialog(this,
                "CampusPlan v1.0\n课表与学习任务管理系统\n\n"
                        + "Java + Swing 课程作品\n"
                        + "数据以本地文件形式保存，不依赖数据库和网络。",
                "关于 CampusPlan", JOptionPane.INFORMATION_MESSAGE);
    }

    private void loadDemoData() {
        int answer = JOptionPane.showConfirmDialog(this,
                "将补充缺失的示例课程；如果当前没有任务，"
                        + "还会加入 4 条示例任务。\n是否继续？",
                "载入演示数据", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            String message = new DemoDataService(scheduleService, taskService).load();
            schedulePanel.refresh();
            coursePanel.refresh();
            taskPanel.refresh();
            statsPanel.refresh();
            UiUtils.showInfo(this, "演示数据", message
                    + "\n\n临近截止的任务会在 30 秒内触发提醒弹窗。");
        } catch (ConflictException | DataAccessException
                 | IllegalArgumentException e) {
            UiUtils.showError(this, "载入演示数据失败", e);
        }
    }

    /**
     * 提醒线程回调：必须切回 EDT 才能操作 Swing 组件。
     */
    @Override
    public void onReminder(Task task, long minutesLeft) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                showReminder(task, minutesLeft);
            }
        });
    }

    private void showReminder(Task task, long minutesLeft) {
        if (!isDisplayable()) {
            return;
        }
        String message = task.getTitle() + "\n"
                + UiUtils.describeRemaining(minutesLeft) + "\n"
                + "截止时间：" + task.getDeadline().format(Task.DEADLINE_FORMAT);
        statusLabel.setText("提醒：" + task.getTitle() + " "
                + UiUtils.describeRemaining(minutesLeft));
        JOptionPane.showMessageDialog(this, message, "截止提醒",
                JOptionPane.WARNING_MESSAGE);
    }

    private void closeApplication() {
        if (reminderService != null) {
            reminderService.stop();
        }
        dispose();
        System.exit(0);
    }
}
