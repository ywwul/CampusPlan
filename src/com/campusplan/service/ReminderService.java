package com.campusplan.service;

import com.campusplan.model.Task;
import java.util.HashSet;
import java.util.Set;

/**
 * 后台提醒线程：每 30 秒扫描未完成任务，按 24h / 1h / 逾期三个级别提醒。
 * 同一任务同一级别只提醒一次；提醒通过 ReminderListener 回调界面。
 */
public class ReminderService {
    private final TaskService taskService;
    private final ReminderListener listener;
    private static final int INTERVAL_MS = 30000;
    private final Set<String> fired = new HashSet<>();
    private Thread worker;

    public ReminderService(TaskService taskService, ReminderListener listener) {
        this.taskService = taskService;
        this.listener = listener;
    }

    // start 启动新线程，按钮和表格仍由界面线程处理。
    public synchronized void start() {
        if (worker != null) {
            return;
        }
        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                scanLoop();
            }
        }, "CampusPlan-Reminder");
        worker.start();
    }

    private void scanLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            long startTime = System.currentTimeMillis();
            check();
            // 扣除本轮扫描时间，让两次扫描的开始时间尽量相隔 30 秒。
            long elapsed = System.currentTimeMillis() - startTime;
            try {
                Thread.sleep(Math.max(0, INTERVAL_MS - elapsed));
            } catch (InterruptedException e) {
                // 关闭窗口时，interrupt 会唤醒休眠中的线程。
                return;
            }
        }
    }

    public synchronized void stop() {
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
    }

    // 同一任务的每个提醒级别只弹一次。扫描失败时保留后续扫描机会。
    private synchronized void check() {
        try {
            for (Task task : taskService.getUnfinishedTasks()) {
                long minutes = task.remainingMinutes();
                String level;
                if (task.isOverdue()) {
                    level = "overdue";
                } else if (minutes <= 60) {
                    level = "1h";
                } else if (minutes <= 24 * 60) {
                    level = "24h";
                } else {
                    continue;
                }
                // HashSet.add 只有在首次加入这个编号和级别时才返回 true。
                String key = task.getTaskId() + ":" + level;
                if (fired.add(key)) {
                    listener.onReminder(task, minutes);
                }
            }
        } catch (RuntimeException e) {
            System.err.println("提醒检查失败：" + e.getMessage());
        }
    }
}
