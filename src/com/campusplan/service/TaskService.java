package com.campusplan.service;

import com.campusplan.exception.DataAccessException;
import com.campusplan.model.Task;
import com.campusplan.repo.DataRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 学习任务业务：增删改、完成标记、排序、统计。
 * 读写方法加 synchronized，避免界面线程与提醒线程同时改集合。
 */
public class TaskService {
    private final List<Task> tasks;
    private final DataRepository repository;//持久化仓库

    public TaskService(List<Task> tasks, DataRepository repository) {//外部传入
        this.tasks = new ArrayList<>(tasks);//复制一份内存中的task
        this.repository = repository;
    }

    /**
     * 添加任务。任务编号为空时自动生成 T001、T002……
     */
    public synchronized void addTask(Task task) throws DataAccessException {
        if (task.getTaskId() == null || task.getTaskId().trim().isEmpty()) {
            task.setTaskId(nextTaskId());//编号为空自动生成
        }
        if (findTask(task.getTaskId()) != null) {
            throw new IllegalArgumentException(
                    "任务编号已存在：" + task.getTaskId());
        }
        tasks.add(task);
        try {
            repository.saveTasks(tasks);
        } catch (DataAccessException e) {
            tasks.remove(task);//失败则回滚
            throw e;
        }
    }

    /**
     * 设置完成状态。保存失败时回滚本次修改。
     */
    public synchronized void completeTask(String taskId, boolean done)
            throws DataAccessException {
        Task task = findTask(taskId);
        if (task == null) {
            throw new IllegalArgumentException("任务不存在：" + taskId);
        }
        boolean oldDone = task.isDone();
        task.setDone(done);
        try {
            repository.saveTasks(tasks);
        } catch (DataAccessException e) {
            task.setDone(oldDone);
            throw e;//回滚
        }
    }

    public synchronized void deleteTask(String taskId) throws DataAccessException {//删除任务
        int index = indexOf(taskId);
        if (index < 0) {
            throw new IllegalArgumentException("任务不存在：" + taskId);
        }
        Task removed = tasks.remove(index);
        try {
            repository.saveTasks(tasks);
        } catch (DataAccessException e) {
            tasks.add(index, removed);
            throw e;
        }
    }

    /**
     * 默认排序：截止时间升序；同一时间优先级高者在前。
     */
    public synchronized List<Task> getSortedTasks() {
        List<Task> result = new ArrayList<>(tasks);
        // compare 返回负数时，a 排在 b 前面。优先级越高越靠前，因此先比较 b。
        result.sort(new Comparator<Task>() {
            @Override
            public int compare(Task a, Task b) {
                int order = a.getDeadline().compareTo(b.getDeadline());
                if (order != 0) {
                    return order;
                }
                return Integer.compare(b.getPriority(), a.getPriority());
            }
        });
        return result;
    }

    /**
     * 按优先级排序：优先级高的在前，同一优先级按截止时间升序。
     */
    public synchronized List<Task> getSortedTasksByPriority() {
        List<Task> result = new ArrayList<>(tasks);
        // compare 返回负数时，a 排在 b 前面。优先级越高越靠前，因此先比较 b。
        result.sort(new Comparator<Task>() {
            @Override
            public int compare(Task a, Task b) {
                int order = Integer.compare(b.getPriority(), a.getPriority());
                if (order != 0) {
                    return order;
                }
                return a.getDeadline().compareTo(b.getDeadline());
            }
        });
        return result;
    }

    /**
     * 返回未完成任务副本，供提醒线程读取。
     */
    public synchronized List<Task> getUnfinishedTasks() {
        List<Task> result = new ArrayList<>();
        for (Task task : tasks) {
            if (!task.isDone()) {
                result.add(task);
            }
        }
        return result;
    }

    public synchronized List<Task> getTasks() {
        return new ArrayList<>(tasks);
    }

    public synchronized int getTaskCount() {
        return tasks.size();
    }

    public synchronized int getCompletedCount() {
        int count = 0;
        for (Task task : tasks) {
            if (task.isDone()) {
                count++;
            }
        }
        return count;
    }

    public synchronized double completionRate() {
        if (tasks.isEmpty()) {
            return 0.0;
        }
        return (double) getCompletedCount() / tasks.size();
    }

    public synchronized int countOverdue() {
        int count = 0;
        for (Task task : tasks) {
            if (task.isOverdue()) {
                count++;
            }
        }
        return count;
    }

    /**
     *  生成下一个编号
     * @return
     */
    private String nextTaskId() {
        int max = 0;
        for (Task task : tasks) {
            String id = task.getTaskId();
            if (id != null && id.startsWith("T")) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(1)));
                } catch (NumberFormatException ignored) {
                    // 手工录入的非 T+数字编号不参与递增
                }
            }
        }
        return String.format("T%03d", max + 1);
    }

    private int indexOf(String taskId) {
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getTaskId() != null
                    && tasks.get(i).getTaskId().equals(taskId)) {
                return i;
            }
        }
        return -1;
    }

    private Task findTask(String taskId) {
        int index = indexOf(taskId);
        return index < 0 ? null : tasks.get(index);
    }
}
