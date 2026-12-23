package com.campusplan.exception;

/**
 * 课程编号重复或上课时间冲突时抛出。
 */
public class ConflictException extends Exception {
    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(message);
    }
}
