package com.campusplan.ui;

import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ChangeEvent;
import com.campusplan.model.Course;
import com.campusplan.model.Semester;
import com.campusplan.model.TimeSlot;
import com.campusplan.service.ScheduleService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * 周课表页：选择周次后，以“节次 × 星期”的表格展示该周课程。
 */
public class SchedulePanel extends JPanel {
    private static final String[] WEEKDAYS =
            {"星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"};

    private final ScheduleService scheduleService;
    private final JSpinner weekSpinner;
    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel infoLabel;

    public SchedulePanel(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.add(new JLabel("查看周次："));
        weekSpinner = new JSpinner(new SpinnerNumberModel(
                Semester.currentWeek(), 1, Semester.TOTAL_WEEKS, 1));
        weekSpinner.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                refresh();
            }
        });
        top.add(weekSpinner);
        top.add(new JLabel("周（共 " + Semester.TOTAL_WEEKS + " 周）"));
        JButton currentWeekButton = new JButton("定位当前周");
        currentWeekButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                weekSpinner.setValue(Semester.currentWeek());
            }
        });
        top.add(currentWeekButton);
        infoLabel = new JLabel();
        top.add(infoLabel);
        add(top, BorderLayout.NORTH);

        Object[] columns = new Object[8];
        columns[0] = "节次";
        System.arraycopy(WEEKDAYS, 0, columns, 1, WEEKDAYS.length);
        model = new DefaultTableModel(columns, TimeSlot.MAX_PERIOD) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setRowHeight(40); // 每格显示课程和教室两行，窗口较小时可滚动
        table.setRowSelectionAllowed(false);
        table.setCellSelectionEnabled(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new ScheduleCellRenderer());
        UiUtils.setColumnWidths(table, 62, 122, 122, 122, 122, 122, 122, 122);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(Color.WHITE);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    /**
     * 重新读取指定周次的课程并按实际行数刷新课表网格。
     */
    public void refresh() {
        int week = (Integer) weekSpinner.getValue();
        List<Course> courses = scheduleService.getWeekSchedule(week);

        for (int row = 0; row < model.getRowCount(); row++) {
            model.setValueAt("第" + (row + 1) + "节", row, 0);
            for (int day = 1; day <= 7; day++) {
                model.setValueAt("", row, day);
            }
        }
        for (Course course : courses) {
            TimeSlot slot = course.getSlot();
            String cell = "<html><center><b>"
                    + UiUtils.escapeHtml(course.getName())
                    + "</b><br><small>"
                    + UiUtils.escapeHtml(course.getClassroom())
                    + "</small></center></html>";
            for (int period = slot.getStartPeriod();
                 period <= slot.getEndPeriod(); period++) {
                model.setValueAt(cell, period - 1, slot.getDayOfWeek());
            }
        }
        String suffix = week == Semester.currentWeek() ? "（本周）" : "";
        infoLabel.setText("第 " + week + " 周" + suffix
                + " · 共 " + courses.size() + " 门课 / "
                + scheduleService.totalPeriods(week) + " 节");
    }

    /**
     * 有课的格子用浅蓝色底，节次列用浅灰色底。
     */
    private static class ScheduleCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected,
                                                       boolean hasFocus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            String text = value == null ? "" : value.toString();
            if (column == 0) {
                label.setBackground(new Color(236, 242, 247));
                label.setForeground(new Color(70, 84, 96));
            } else if (!text.isEmpty()) {
                label.setBackground(new Color(214, 232, 247));
                label.setForeground(new Color(20, 60, 90));
            } else {
                label.setBackground(Color.WHITE);
                label.setForeground(new Color(130, 140, 150));
            }
            label.setOpaque(true);
            return label;
        }
    }
}
