package com.devteria.identity_service.configuration;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import com.devteria.identity_service.dto.response.ApiResponse;
import com.devteria.identity_service.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JwtAuthenticationEntryPoint
        implements AuthenticationEntryPoint { ///  Xử lý và cấu hình phản hồi API khi token không hợp lệ hoặc không có token.
    @Override
    public void commence(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException,
                    ServletException { ///  Đây là nơi Spring Security sẽ nhảy vào khi phát hiện lỗi xác thực.
        ErrorCode errorCode = ErrorCode.UN_AUTHENTICATED;
        response.setStatus(errorCode.getStatusCode().value()); // / thiết lập status code phản hồi trong api
        response.setContentType(MediaType.APPLICATION_JSON_VALUE); // / thiết lập định dạng json cho phản hồi trong api

        ApiResponse<?> apiResponse = ApiResponse.builder()
                .code(errorCode.getCode())
                .message(errorCode.getMessage())
                .build(); /// tạo ra 1 api response

        ObjectMapper objectMapper = new ObjectMapper();
        response.getWriter().write(objectMapper.writeValueAsString(apiResponse)); // / ghi ra json

        response.flushBuffer(); // / gửi ra dữ liệu ngay
    }
}
