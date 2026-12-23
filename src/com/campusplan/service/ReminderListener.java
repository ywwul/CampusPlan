package com.campusplan.service;

import com.campusplan.model.Task;

/**
 * 提醒回调接口：业务层不依赖 Swing，界面层实现它。
 */
public interface ReminderListener {
    void onReminder(Task task, long minutesLeft);
}
