package com.campusplan.exception;

/**
 * 读写 .dat 数据文件失败时抛出，对上层隐藏具体的 IO 细节。
 */
public class DataAccessException extends Exception {
    private static final long serialVersionUID = 1L;

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
