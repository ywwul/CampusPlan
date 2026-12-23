package com.campusplan.service;

import com.campusplan.model.Course;
import com.campusplan.model.Task;
import com.campusplan.model.Exportable;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * CSV 导出：只依赖 Exportable 接口，不关心具体是课程还是任务。
 */
public final class CsvExporter {
    public static final String COURSE_HEADER =
            "编号,名称,教师,教室,星期,节次,起始周,结束周,周类型,学分";
    public static final String TASK_HEADER =
            "编号,标题,类型,课程编号,截止时间,优先级,完成状态";

    private CsvExporter() {
    }

    // 课程和任务都实现了 Exportable，可以放入统一的导出数组。
    public static void exportCourses(Path path, List<Course> courses) throws IOException {
        export(path, courses.toArray(new Exportable[0]), COURSE_HEADER);
    }

    public static void exportTasks(Path path, List<Task> tasks) throws IOException {
        export(path, tasks.toArray(new Exportable[0]), TASK_HEADER);
    }

    /**
     * 导出为 UTF-8（带 BOM）的 CSV，Excel / WPS 打开中文不乱码。
     */
    private static void export(Path path, Exportable[] rows,
                              String header) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        try (BufferedWriter out = Files.newBufferedWriter(
                path, StandardCharsets.UTF_8)) {
            out.write('\uFEFF');
            out.write(header);
            out.newLine();
            for (Exportable row : rows) {
                out.write(row.toCsv());
                out.newLine();
            }
        }
    }
}
