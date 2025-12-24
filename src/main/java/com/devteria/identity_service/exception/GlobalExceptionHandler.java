package com.devteria.identity_service.exception;

import java.util.Map;
import java.util.Objects;

import jakarta.validation.ConstraintViolation;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.devteria.identity_service.dto.response.ApiResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@ControllerAdvice ///  annotation để tự động bắt các exception
public class GlobalExceptionHandler {

    private static final String MIN_ATTRIBUTE = "min";

    @ExceptionHandler(value = AppException.class)
    ResponseEntity<ApiResponse> handLingAppException( AppException exception) { /// khi bắt được exception AppException sẽ trả về 1 object ApiResponse
        ErrorCode errorCode = exception.getErrorCode(); /// lấy ra errorCode được truyền trong exception
        ApiResponse apiResponse = new ApiResponse();

        apiResponse.setCode(errorCode.getCode()); /// set cho object trả về trong api
        apiResponse.setMessage(errorCode.getMessage()); /// set cho object trả về trong api
        return ResponseEntity.status(errorCode.getStatusCode()).body(apiResponse);
    }

    @ExceptionHandler(value = Exception.class)
    ResponseEntity<ApiResponse> handLingRuntimeException( RuntimeException exception) { /// khi bắt được những exception runtime sẽ trả về 1 object ApiResponse
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setCode(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode());
        apiResponse.setMessage(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage());
        return ResponseEntity.badRequest().body(apiResponse);
    }

    @ExceptionHandler(value = AccessDeniedException.class)
    ResponseEntity<ApiResponse> handingAccessDeniedException(AccessDeniedException exception) {
        ErrorCode errorCode = ErrorCode.UN_AUTHORIZED;
        return ResponseEntity.status(errorCode.getStatusCode())
                .body(ApiResponse.builder()
                        .code(errorCode.getCode())
                        .message(errorCode.getMessage())
                        .build());
    }

    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse> handLingMethodArgumentNotValidException(MethodArgumentNotValidException exception) { /// khi bắt được exception notvalid sẽ trả về 1 object ApiResponse
        String enumKey = exception.getFieldError().getDefaultMessage(); /// lấy ra message được truyền vào theo exception
        ErrorCode errorCode = ErrorCode.INVALID_KEY; /// luôn tham chiều đến enum ErrorCode.INVALID_KEY ban đầu tránh trường hợp k tìm thấy enum ErrorCode có cùng tên với message
        Map<String, Object> attributes = null;

        try {
            errorCode = ErrorCode.valueOf(enumKey); /// tham chiếu đến enum ErrorCode có cùng tên với message được truyền để lấy ra code và message

            var constraintViolation = exception
                    .getBindingResult()
                    .getAllErrors()
                    .getFirst()
                    .unwrap(ConstraintViolation .class); /// Trích xuất lỗi validate đầu tiên trong request -> trả về object chứa thông tin validation

            attributes = constraintViolation
                    .getConstraintDescriptor()
                    .getAttributes(); /// lấy ra các thuộc tính đã được truyền trong annotation
            log.info(attributes.toString());

        } catch (IllegalArgumentException e) {

        }
        ApiResponse apiResponse = new ApiResponse();
        apiResponse.setCode(errorCode.getCode());

        apiResponse.setMessage(
                Objects.nonNull(attributes)
                        ? mapAttribute(errorCode.getMessage(), attributes)
                        : errorCode.getMessage());

        return ResponseEntity.badRequest().body(apiResponse);
    }

    private String mapAttribute(String messsage, Map<String, Object> attributes) {
        String minValue = String.valueOf(attributes.get(MIN_ATTRIBUTE));

        return messsage.replace("{" + MIN_ATTRIBUTE + "}", minValue);
    }
}
