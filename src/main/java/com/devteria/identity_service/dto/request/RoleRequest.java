package com.devteria.identity_service.dto.request;

import java.util.Set;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data ///  Tự tạo ra các method getter , setter , toString , equals , hashcode , constructor tham s
@NoArgsConstructor ///  Tự tạo ra constructor không có tham số nào
@AllArgsConstructor ///  Tự tạo ra 1 constructor với một tham số cho mỗi field
@Builder /// cung cấp các constructor linh hoạt
@FieldDefaults(level = AccessLevel.PRIVATE) // /  thiết lập access modifier mặc định
public class RoleRequest {
    String name;
    String description;
    Set<String> permissions;
}
