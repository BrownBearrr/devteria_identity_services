package com.devteria.identity_service.exception;

public class AppException extends RuntimeException { // /  Tạo 1 exception riêng
    private ErrorCode errorCode;

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(ErrorCode errorCode) {
        this.errorCode = errorCode;
    }

    public AppException(ErrorCode errorCode) { // / Khởi tạo 1 exception với errorCode được truyền
        /// Gọi constructor của RuntimeException để truyền thông điệp lỗi
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
