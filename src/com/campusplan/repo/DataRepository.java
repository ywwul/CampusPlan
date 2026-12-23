package com.campusplan.repo;

import com.campusplan.model.Course;
import com.campusplan.model.Task;
import com.campusplan.exception.DataAccessException;
import java.util.List;

/** 分开声明读写课程和任务的方法，调用时可以直接看出数据类型。 */
public interface DataRepository {
    List<Course> loadCourses() throws DataAccessException;
    void saveCourses(List<Course> courses) throws DataAccessException;

    List<Task> loadTasks() throws DataAccessException;
    void saveTasks(List<Task> tasks) throws DataAccessException;
}
