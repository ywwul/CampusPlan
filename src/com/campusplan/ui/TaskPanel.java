package com.campusplan.ui;

import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import com.campusplan.exception.DataAccessException;
import com.campusplan.model.Course;
import com.campusplan.model.ExamTask;
import com.campusplan.model.HomeworkTask;
import com.campusplan.model.Task;
import com.campusplan.service.ScheduleService;
import com.campusplan.service.TaskService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * 任务管理页：作业 / 考试任务的增删、完成切换、排序和逾期高亮。
 */
public class TaskPanel extends JPanel {
    private static final String NO_COURSE = "（不指定课程）";

    private final TaskService taskService;
    private final ScheduleService scheduleService;
    private final JTextField titleField = new JTextField(12);
    private final JComboBox<String> typeCombo =
            new JComboBox<>(new String[]{"作业", "考试"});
    private final JComboBox<String> courseCombo = new JComboBox<>();
    private final JTextField deadlineField = new JTextField(12);
    private final JComboBox<String> priorityCombo =
            new JComboBox<>(new String[]{"3（高）", "2（中）", "1（低）"});
    private final JLabel extraLabel = new JLabel("预计时长(小时)：");
    private final JTextField extraField = new JTextField(6);
    private final JComboBox<String> sortCombo =
            new JComboBox<>(new String[]{"按截止时间", "按优先级"});
    private final JButton addButton = new JButton("添加任务");
    private final JButton completeButton = new JButton("切换完成");
    private final JButton deleteButton = new JButton("删除选中");
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Task> displayedTasks = new ArrayList<>();

    public TaskPanel(TaskService taskService, ScheduleService scheduleService) {
        this.taskService = taskService;
        this.scheduleService = scheduleService;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(0, 4, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("任务信息"));
        addField(form, "标题：", titleField);
        addField(form, "类型：", typeCombo);
        addField(form, "所属课程：", courseCombo);
        addField(form, "截止时间：", deadlineField);
        addField(form, "优先级：", priorityCombo);
        addField(form, extraLabel, extraField);
        add(form, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{
                "编号", "标题", "类型", "课程", "截止时间", "优先级", "状态"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UiUtils.styleTable(table);
        UiUtils.setColumnWidths(table, 62, 180, 50, 110, 145, 55, 90);
        table.setDefaultRenderer(Object.class, new TaskCellRenderer());
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
                "任务列表（红=已逾期，橙=1小时内，黄=24小时内，蓝=72小时内）"));
        add(scrollPane, BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.add(addButton);
        controls.add(completeButton);
        controls.add(deleteButton);
        controls.add(new JLabel("排序："));
        controls.add(sortCombo);
        add(controls, BorderLayout.SOUTH);

        priorityCombo.setSelectedIndex(1);
        LocalDateTime defaultDeadline = LocalDateTime.now().plusDays(1)
                .withHour(22).withMinute(0).withSecond(0).withNano(0);
        deadlineField.setText(defaultDeadline.format(Task.DEADLINE_FORMAT));

        typeCombo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateExtraLabel();
            }
        });
        sortCombo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refresh();
            }
        });
        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleAdd();
            }
        });
        completeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleToggleDone();
            }
        });
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleDelete();
            }
        });
        deadlineField.setToolTipText("格式：yyyy-MM-dd HH:mm，例如 2026-12-25 23:59");
        extraField.setToolTipText("作业填预计时长；考试填考试地点");

        updateExtraLabel();
        refreshCourseCombo();
        refresh();
    }

    private void addField(JPanel panel, Component label, Component field) {
        panel.add(label);
        panel.add(field);
    }

    private void addField(JPanel panel, String label, Component field) {
        addField(panel, new JLabel(label), field);
    }

    /**
     * 重新读取任务列表。按当前排序方式刷新表格，并同步课程下拉框。
     */
    public void refresh() {
        refreshCourseCombo();
        if (sortCombo.getSelectedIndex() == 1) {
            displayedTasks = taskService.getSortedTasksByPriority();
        } else {
            displayedTasks = taskService.getSortedTasks();
        }
        tableModel.setRowCount(0);
        for (Task task : displayedTasks) {
            tableModel.addRow(new Object[]{
                    task.getTaskId(),
                    task.getTitle(),
                    task.getTypeLabel(),
                    courseName(task.getCourseId()),
                    task.getDeadline().format(Task.DEADLINE_FORMAT),
                    task.getPriority(),
                    task.isDone() ? "已完成" : task.deadlineState()
            });
        }
        table.clearSelection();
    }

    private void refreshCourseCombo() {
        Object selected = courseCombo.getSelectedItem();
        courseCombo.removeAllItems();
        courseCombo.addItem(NO_COURSE);
        for (Course course : scheduleService.getAllCourses()) {
            courseCombo.addItem(course.getCourseId());
        }
        if (selected != null) {
            for (int i = 0; i < courseCombo.getItemCount(); i++) {
                if (selected.equals(courseCombo.getItemAt(i))) {
                    courseCombo.setSelectedIndex(i);
                    return;
                }
            }
        } else if (courseCombo.getItemCount() > 1) {
            courseCombo.setSelectedIndex(1);
        }
    }

    private String courseName(String courseId) {
        if (courseId == null || courseId.trim().isEmpty()) {
            return "";
        }
        Course course = scheduleService.findCourse(courseId);
        return course == null ? courseId : course.getName();
    }

    private void updateExtraLabel() {
        boolean homework = "作业".equals(typeCombo.getSelectedItem());
        extraLabel.setText(homework ? "预计时长(小时)：" : "考试地点：");
        extraField.setText("");
    }

    private void handleAdd() {
        try {
            String title = titleField.getText();
            String courseId = selectedCourseId();
            LocalDateTime deadline = readDeadline();
            int priority = selectedPriority();
            String extraText = extraField.getText().trim();
            Task task;
            if ("作业".equals(typeCombo.getSelectedItem())) {
                int hours = extraText.isEmpty() ? 0
                        : parseInteger(extraText, "预计时长");
                task = new HomeworkTask(title, courseId, deadline,
                        priority, hours);
            } else {
                task = new ExamTask(title, courseId, deadline,
                        priority, extraText);
            }
            taskService.addTask(task);
            titleField.setText("");
            extraField.setText("");
            refresh();
            titleField.requestFocusInWindow();
        } catch (DataAccessException | IllegalArgumentException e) {
            UiUtils.showError(this, "添加任务失败", e);
        }
    }

    private void handleToggleDone() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= displayedTasks.size()) {
            UiUtils.showInfo(this, "切换完成", "请先选中一个任务");
            return;
        }
        Task task = displayedTasks.get(row);
        try {
            taskService.completeTask(task.getTaskId(), !task.isDone());
            refresh();
        } catch (DataAccessException | IllegalArgumentException e) {
            UiUtils.showError(this, "修改任务状态失败", e);
        }
    }

    private void handleDelete() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= displayedTasks.size()) {
            UiUtils.showInfo(this, "删除任务", "请先选中要删除的任务");
            return;
        }
        Task task = displayedTasks.get(row);
        int answer = JOptionPane.showConfirmDialog(this,
                "确定删除任务《" + task.getTitle() + "》吗？",
                "删除任务", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            taskService.deleteTask(task.getTaskId());
            refresh();
        } catch (DataAccessException | IllegalArgumentException e) {
            UiUtils.showError(this, "删除任务失败", e);
        }
    }

    private String selectedCourseId() {
        Object selected = courseCombo.getSelectedItem();
        if (selected == null || NO_COURSE.equals(selected)) {
            return "";
        }
        return selected.toString();
    }

    private int selectedPriority() {
        String text = String.valueOf(priorityCombo.getSelectedItem());
        return Integer.parseInt(text.substring(0, 1));
    }

    private LocalDateTime readDeadline() {
        String text = deadlineField.getText().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("截止时间不能为空");
        }
        try {
            return LocalDateTime.parse(text, Task.DEADLINE_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "截止时间格式应为 yyyy-MM-dd HH:mm，例如 2026-12-25 23:59");
        }
    }

    private int parseInteger(String text, String label) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + "必须是整数：" + text);
        }
    }

    /**
     * 按任务状态给整行着色：逾期红、1 小时内橙、24 小时内黄、72 小时内蓝。
     */
    private class TaskCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected,
                                                       boolean hasFocus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            if (isSelected) {
                label.setBackground(table.getSelectionBackground());
                label.setForeground(table.getSelectionForeground());
            } else if (row >= 0 && row < displayedTasks.size()) {
                Task task = displayedTasks.get(row);
                label.setBackground(backgroundFor(task));
                label.setForeground(foregroundFor(task));
            }
            if (column == 0 || column == 2 || column == 5) {
                label.setHorizontalAlignment(SwingConstants.CENTER);
            } else {
                label.setHorizontalAlignment(SwingConstants.LEFT);
            }
            label.setOpaque(true);
            return label;
        }
    }

    private Color backgroundFor(Task task) {
        if (task.isDone()) {
            return new Color(238, 238, 238);
        }
        if (task.isOverdue()) {
            return new Color(250, 219, 216);
        }
        long minutes = task.remainingMinutes();
        if (minutes <= 60) {
            return new Color(253, 235, 208);
        }
        if (minutes <= 24 * 60) {
            return new Color(252, 243, 207);
        }
        if (minutes <= 72 * 60) {
            return new Color(234, 242, 248);
        }
        return Color.WHITE;
    }

    private Color foregroundFor(Task task) {
        if (task.isDone()) {
            return new Color(120, 120, 120);
        }
        if (task.isOverdue()) {
            return new Color(123, 36, 28);
        }
        return new Color(31, 41, 51);
    }
}
