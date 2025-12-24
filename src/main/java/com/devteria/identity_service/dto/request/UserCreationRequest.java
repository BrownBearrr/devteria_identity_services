package com.devteria.identity_service.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Size;

import com.devteria.identity_service.validator.DobConstraint;

import lombok.*;
import lombok.experimental.FieldDefaults;

/// @Getter ///  Anotation của lombok -> tự động genarate method getter
/// @Setter ///  Anotation của lombok -> tự động genarate method setter
@Data ///  Tự tạo ra các method getter , setter , toString , equals , hashcode , constructor tham s
@NoArgsConstructor ///  Tự tạo ra constructor không có tham số nào
@AllArgsConstructor ///  Tự tạo ra 1 constructor với một tham số cho mỗi field
@Builder /// cung cấp các constructor linh hoạt
@FieldDefaults(level = AccessLevel.PRIVATE) // /  thiết lập access modifier mặc định
public class UserCreationRequest {
    @Size(
            min = 4,
            message = "USERNAME_INVALID") // / Validation - nếu lỗi sẽ truyền đi 1 MethodArgumentNotValidException với
    // message là USERNAME_INVALID
    String username;

    @Size(min = 6, message = "PASSWORD_INVALID") // /  Validation
    String password;

    String fisrtname;

    @DobConstraint(min = 18, message = "INVALID_DOB")
    LocalDate dob;
}
