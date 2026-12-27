package com.campusplan.repo;

import com.campusplan.model.Course;
import com.campusplan.model.Task;
import com.campusplan.exception.DataAccessException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 用 Java 对象序列化读写 .dat 文件。
 * 文件不存在时返回空列表；IO / 反序列化失败统一包装成 DataAccessException。
 */
public class FileRepository implements DataRepository {
    private final Path file;

    public FileRepository(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    @Override
    public List<Course> loadCourses() throws DataAccessException {//加载并检验类型
        List<Course> result = new ArrayList<>();
        // 逐个检查元素，避免把错误的文件当作课程数据使用。
        for (Object item : readList()) {
            if (!(item instanceof Course)) {
                throw new DataAccessException("文件中包含无效的课程数据：" + file);
            }
            result.add((Course) item);
        }
        return result;
    }

    @Override
    public void saveCourses(List<Course> data) throws DataAccessException {
        writeList(new ArrayList<>(data));
    }

    @Override
    public List<Task> loadTasks() throws DataAccessException {
        List<Task> result = new ArrayList<>();
        // 逐个检查元素，避免把错误的文件当作任务数据使用。
        for (Object item : readList()) {
            if (!(item instanceof Task)) {
                throw new DataAccessException("文件中包含无效的任务数据：" + file);
            }
            result.add((Task) item);
        }
        return result;
    }

    @Override
    public void saveTasks(List<Task> data) throws DataAccessException {
        writeList(new ArrayList<>(data));//防御性拷贝
    }

    // 问号表示文件中的元素类型还不确定，具体类型由上面的读取方法检查（Ai）反序列化读文件
    private List<?> readList() throws DataAccessException {
        if (Files.notExists(file)) {
            return new ArrayList<>();
        }
        try (ObjectInputStream in = new ObjectInputStream(
                Files.newInputStream(file))) {
            Object data = in.readObject();
            if (!(data instanceof List<?>)) {
                throw new DataAccessException("文件内容不是列表：" + file);
            }
            return (List<?>) data;
        } catch (IOException | ClassNotFoundException e) {
            throw new DataAccessException("读取失败：" + file, e);
        }
    }

    //序列化写文件
    private void writeList(List<?> data) throws DataAccessException {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (ObjectOutputStream out = new ObjectOutputStream(
                    Files.newOutputStream(file))) {
                out.writeObject(data);
            }
        } catch (IOException e) {
            throw new DataAccessException("保存失败：" + file, e);
        }
    }
}
