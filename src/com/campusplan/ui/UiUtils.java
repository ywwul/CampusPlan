package com.campusplan.ui;

import java.awt.Component;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.TableColumnModel;

/**
 * 界面通用小工具：错误弹窗、表格样式、提醒时间文案。
 */
public final class UiUtils {
    private UiUtils() {
    }

    public static void showError(Component parent, String title, Exception e) {
        String message = e.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = e.getClass().getSimpleName();
        }
        JOptionPane.showMessageDialog(parent, message, title,
                JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title,
                JOptionPane.INFORMATION_MESSAGE);
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setCellSelectionEnabled(false);
        table.getTableHeader().setReorderingAllowed(false);
    }

    public static void setColumnWidths(JTable table, int... widths) {
        TableColumnModel columns = table.getColumnModel();
        for (int i = 0; i < widths.length && i < columns.getColumnCount(); i++) {
            columns.getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    public static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    /**
     * 把剩余分钟数转成适合弹窗的文案。
     */
    public static String describeRemaining(long minutes) {
        if (minutes < 0) {
            return "已逾期 " + formatDuration(-minutes);
        }
        return "还剩 " + formatDuration(minutes);
    }

    private static String formatDuration(long totalMinutes) {
        if (totalMinutes < 1) {
            return "不到 1 分钟";
        }
        long days = totalMinutes / (24 * 60);
        long hours = (totalMinutes % (24 * 60)) / 60;
        long minutes = totalMinutes % 60;
        StringBuilder text = new StringBuilder();
        if (days > 0) {
            text.append(days).append(" 天 ");
        }
        if (hours > 0) {
            text.append(hours).append(" 小时 ");
        }
        if (minutes > 0 || text.length() == 0) {
            text.append(minutes).append(" 分钟");
        }
        return text.toString().trim();
    }
}
