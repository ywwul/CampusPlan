package com.campusplan.ui;

import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.event.ListSelectionEvent;
import com.campusplan.exception.ConflictException;
import com.campusplan.exception.DataAccessException;
import com.campusplan.model.Course;
import com.campusplan.model.TimeSlot;
import com.campusplan.model.WeekType;
import com.campusplan.service.ScheduleService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * 课程管理页：课程表单 + 列表，支持新增、修改、删除。
 */
public class CoursePanel extends JPanel {
    private static final String[] WEEKDAYS =
            {"星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"};

    private final ScheduleService scheduleService;
    private final JTextField idField = new JTextField(8);
    private final JTextField nameField = new JTextField(8);
    private final JTextField teacherField = new JTextField(8);
    private final JTextField classroomField = new JTextField(8);
    private final JComboBox<String> dayCombo = new JComboBox<>(WEEKDAYS);
    private final JTextField startPeriodField = new JTextField(5);
    private final JTextField endPeriodField = new JTextField(5);
    private final JTextField startWeekField = new JTextField(5);
    private final JTextField endWeekField = new JTextField(5);
    private final JComboBox<WeekType> weekTypeCombo =
            new JComboBox<>(WeekType.values());
    private final JTextField creditField = new JTextField(5);
    private final JButton addButton = new JButton("新增课程");
    private final JButton updateButton = new JButton("修改选中");
    private final JButton deleteButton = new JButton("删除选中");
    private final JButton clearButton = new JButton("清空表单");
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Course> displayedCourses = new ArrayList<>();
    private boolean editing;

    public CoursePanel(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(0, 6, 8, 6));
        form.setBorder(BorderFactory.createTitledBorder("课程信息"));
        addField(form, "编号：", idField);
        addField(form, "名称：", nameField);
        addField(form, "教师：", teacherField);
        addField(form, "教室：", classroomField);
        addField(form, "星期：", dayCombo);
        addField(form, "周类型：", weekTypeCombo);
        String range = "（" + TimeSlot.MIN_PERIOD + "-" + TimeSlot.MAX_PERIOD + "）：";
        addField(form, "开始节" + range, startPeriodField);
        addField(form, "结束节" + range, endPeriodField);
        addField(form, "起始周：", startWeekField);
        addField(form, "结束周：", endWeekField);
        addField(form, "学分：", creditField);
        add(form, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new Object[]{
                "编号", "名称", "教师", "教室", "星期", "节次", "周次", "周类型", "学分"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        UiUtils.styleTable(table);
        UiUtils.setColumnWidths(table, 62, 130, 75, 75, 65, 55, 75, 60, 50);
        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (e.getValueIsAdjusting()) {
                    return;
                }
                int row = table.getSelectedRow();
                if (row >= 0 && row < displayedCourses.size()) {
                    loadForm(displayedCourses.get(row));
                    setEditing(true);
                }
            }
        });
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(java.awt.Color.WHITE);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
                "课程列表（选中一行后可修改 / 删除）"));
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);
        buttons.add(new JLabel("提示：修改时课程编号不可改，可用“清空表单”开始新增。"));
        add(buttons, BorderLayout.SOUTH);

        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleAdd();
            }
        });
        updateButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleUpdate();
            }
        });
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleDelete();
            }
        });
        clearButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                clearForm();
            }
        });

        clearForm();
        refresh();
    }

    private void addField(JPanel panel, String label, java.awt.Component field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    /**
     * 重新加载课程表（按星期、节次、课程名排序）。
     */
    public void refresh() {
        displayedCourses = scheduleService.getAllCourses();
        Collections.sort(displayedCourses);
        tableModel.setRowCount(0);
        for (Course course : displayedCourses) {
            tableModel.addRow(new Object[]{
                    course.getCourseId(),
                    course.getName(),
                    course.getTeacher(),
                    course.getClassroom(),
                    course.getSlot().getDayLabel(),
                    course.getSlot().getStartPeriod() + "-"
                            + course.getSlot().getEndPeriod(),
                    course.getStartWeek() + "-" + course.getEndWeek(),
                    course.getWeekType().getLabel(),
                    String.format(Locale.ROOT, "%.1f", course.getCredit())
            });
        }
        table.clearSelection();
    }

    private void handleAdd() {
        try {
            scheduleService.addCourse(readCourseFromForm());
            refresh();
            clearForm();
        } catch (ConflictException | DataAccessException
                 | IllegalArgumentException e) {
            UiUtils.showError(this, "添加课程失败", e);
        }
    }

    private void handleUpdate() {
        if (!editing) {
            UiUtils.showInfo(this, "修改课程", "请先在表格中选择要修改的课程");
            return;
        }
        try {
            scheduleService.updateCourse(readCourseFromForm());
            refresh();
            clearForm();
        } catch (ConflictException | DataAccessException
                 | IllegalArgumentException e) {
            UiUtils.showError(this, "修改课程失败", e);
        }
    }

    private void handleDelete() {
        if (!editing) {
            UiUtils.showInfo(this, "删除课程", "请先在表格中选择要删除的课程");
            return;
        }
        String name = nameField.getText().trim();
        int answer = JOptionPane.showConfirmDialog(this,
                "确定删除课程《" + name + "》吗？\n"
                        + "引用该课程的任务不会被删除。",
                "删除课程", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            scheduleService.deleteCourse(idField.getText().trim());
            refresh();
            clearForm();
        } catch (DataAccessException | IllegalArgumentException e) {
            UiUtils.showError(this, "删除课程失败", e);
        }
    }

    private Course readCourseFromForm() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String teacher = teacherField.getText().trim();
        String classroom = classroomField.getText().trim();
        int day = dayCombo.getSelectedIndex() + 1;
        int startPeriod = parseInt(startPeriodField, "开始节");
        int endPeriod = parseInt(endPeriodField, "结束节");
        int startWeek = parseInt(startWeekField, "起始周");
        int endWeek = parseInt(endWeekField, "结束周");
        WeekType weekType = (WeekType) weekTypeCombo.getSelectedItem();
        double credit = parseDouble(creditField, "学分");
        TimeSlot slot = new TimeSlot(day, startPeriod, endPeriod);
        return new Course(id, name, teacher, classroom, slot,
                startWeek, endWeek, weekType, credit);
    }

    private void loadForm(Course course) {
        idField.setText(course.getCourseId());
        nameField.setText(course.getName());
        teacherField.setText(course.getTeacher());
        classroomField.setText(course.getClassroom());
        dayCombo.setSelectedIndex(course.getSlot().getDayOfWeek() - 1);
        startPeriodField.setText(String.valueOf(course.getSlot().getStartPeriod()));
        endPeriodField.setText(String.valueOf(course.getSlot().getEndPeriod()));
        startWeekField.setText(String.valueOf(course.getStartWeek()));
        endWeekField.setText(String.valueOf(course.getEndWeek()));
        weekTypeCombo.setSelectedItem(course.getWeekType());
        creditField.setText(String.format(Locale.ROOT, "%.1f",
                course.getCredit()));
    }

    private void clearForm() {
        table.clearSelection();
        idField.setText("");
        nameField.setText("");
        teacherField.setText("");
        classroomField.setText("");
        dayCombo.setSelectedIndex(0);
        startPeriodField.setText("1");
        endPeriodField.setText("2");
        startWeekField.setText("1");
        endWeekField.setText("16");
        weekTypeCombo.setSelectedItem(WeekType.ALL);
        creditField.setText("2.0");
        setEditing(false);
    }

    private void setEditing(boolean editing) {
        this.editing = editing;
        idField.setEditable(!editing);
        addButton.setEnabled(!editing);
        updateButton.setEnabled(editing);
        deleteButton.setEnabled(editing);
    }

    private int parseInt(JTextField field, String label) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + "必须是整数：" + text);
        }
    }

    private double parseDouble(JTextField field, String label) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + "必须是数字：" + text);
        }
    }
}
