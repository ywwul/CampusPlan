package com.campusplan.model;

/**
 * 能导出为一行 CSV 的对象。
 * 课程和任务都实现它，CsvExporter 只依赖这个接口。
 */
public interface Exportable {
    String toCsv();
}
