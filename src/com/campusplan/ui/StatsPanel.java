package com.campusplan.ui;

import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import com.campusplan.model.Semester;
import com.campusplan.service.ScheduleService;
import com.campusplan.service.TaskService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * 统计页：本周课时、课程数、任务完成率、逾期数。
 */
public class StatsPanel extends JPanel {
    private final ScheduleService scheduleService;
    private final TaskService taskService;
    private final JLabel weekValue = new JLabel("--");
    private final JLabel courseCountValue = new JLabel("--");
    private final JLabel periodsValue = new JLabel("--");
    private final JLabel taskCountValue = new JLabel("--");
    private final JLabel completedValue = new JLabel("--");
    private final JLabel rateValue = new JLabel("--");
    private final JLabel overdueValue = new JLabel("--");

    public StatsPanel(ScheduleService scheduleService, TaskService taskService) {
        this.scheduleService = scheduleService;
        this.taskService = taskService;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel grid = new JPanel(new GridLayout(0, 2, 18, 18));
        grid.setBorder(BorderFactory.createTitledBorder("学习概览"));
        addRow(grid, "当前周次：", weekValue);
        addRow(grid, "课程总数：", courseCountValue);
        addRow(grid, "本周课时：", periodsValue);
        addRow(grid, "任务总数：", taskCountValue);
        addRow(grid, "已完成任务：", completedValue);
        addRow(grid, "任务完成率：", rateValue);
        addRow(grid, "已逾期任务：", overdueValue);
        JPanel content = new JPanel(new BorderLayout());
        content.add(grid, BorderLayout.NORTH);
        JLabel tip = new JLabel(
                "提示：课程、任务发生变更后，切换到本页会自动刷新以上的统计。");
        tip.setForeground(new Color(105, 115, 125));
        tip.setBorder(BorderFactory.createEmptyBorder(16, 10, 0, 0));
        tip.setVerticalAlignment(SwingConstants.TOP);
        content.add(tip, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton refreshButton = new JButton("刷新统计");
        refreshButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refresh();
            }
        });
        bottom.add(refreshButton);
        bottom.add(new JLabel("切换到此页时会自动刷新；统计基于本地数据。"));
        add(bottom, BorderLayout.SOUTH);

        refresh();
    }

    private void addRow(JPanel grid, String label, JLabel value) {
        JLabel nameLabel = new JLabel(label);
        value.setFont(value.getFont().deriveFont(Font.BOLD, 16f));
        grid.add(nameLabel);
        grid.add(value);
    }

    public void refresh() {
        int week = Semester.currentWeek();
        weekValue.setText("第 " + week + " 周（共 " + Semester.TOTAL_WEEKS + " 周）");
        courseCountValue.setText(scheduleService.getAllCourses().size() + " 门");
        periodsValue.setText(scheduleService.totalPeriods(week) + " 节");
        taskCountValue.setText(taskService.getTaskCount() + " 项");
        completedValue.setText(taskService.getCompletedCount() + " 项");
        rateValue.setText(String.format(Locale.ROOT, "%.1f%%",
                taskService.completionRate() * 100));
        overdueValue.setText(taskService.countOverdue() + " 项");
    }
}
