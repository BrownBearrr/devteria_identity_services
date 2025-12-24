package com.devteria.identity_service.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.devteria.identity_service.dto.request.UserCreationRequest;
import com.devteria.identity_service.dto.request.UserUpdateRequest;
import com.devteria.identity_service.dto.response.UserResponse;
import com.devteria.identity_service.entity.User;
import com.devteria.identity_service.enums.Role;
import com.devteria.identity_service.exception.AppException;
import com.devteria.identity_service.exception.ErrorCode;
import com.devteria.identity_service.mapper.UserMapper;
import com.devteria.identity_service.repository.RoleRepository;
import com.devteria.identity_service.repository.UserRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserService {
    UserRepository userRepository;
    UserMapper userMapper;
    PasswordEncoder passwordEncoder;
    RoleRepository roleRepository;

    public UserResponse createUser(UserCreationRequest request) { // /  nhận request từ controller
        log.info("Service :  Create user");

        if (userRepository.existsByUsername(request.getUsername()))
            throw new AppException(
                    ErrorCode.USER_EXISTED); // / bắt lỗi để throw ra AppException và truyền vào 1 object errorCode

        User user = userMapper.toUser(request); /// sử dụng userMapper để tạo ra 1 user từ request
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10); /// hàm mã hóa password
        user.setPassword(passwordEncoder.encode(request.getPassword())); /// mã hóa

        // tự động gắn roles cho user
        List<String> rolesString = new ArrayList<>();
        rolesString.add(Role.USER.name());
        var roles = roleRepository.findAllById(rolesString);
        user.setRoles((new HashSet<>(roles)));

        try { /// xừ lý concurrent request và user Repository sẽ thao tác với database
            user = userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            throw new AppException(ErrorCode.USER_EXISTED);
        }

        return userMapper.toUserResponse(user); // /  trả về 1 user -> userResponse
    }

    //    @PreAuthorize("hasAuthority('APPROVE_POST')")  // phải có prefix ROLE_ mới sử dụng được hasRole còn lại sử
    // dụng hasAuthority
    @PreAuthorize("hasRole('ADMIN')") // /  Annotation có chức năng kiểm tra quyền trước khi thực hiện method
    public List<UserResponse> getUsers() {
        log.info("In method get Users");
        return userRepository.findAll().stream().map(userMapper::toUserResponse).toList();
    }

    @PostAuthorize("returnObject.username == authentication.name") ///  Annotation có chức năng kiểm tra quyền sau khi thựchiện method và quyết định xem có trả về response không
    public UserResponse getUser(String id) {
        log.info("In method get Users by ID");
        return userMapper.toUserResponse(
                userRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.USER_NOTFOUND)));
    }

    public UserResponse getMyInfo() {
        var context = SecurityContextHolder.getContext(); // / Chứa các thông tin của đối tượng xác thực sau khi xử lý token
        String name = context.getAuthentication().getName(); // / ánh xạ đến subject trong token

        User user = userRepository.findByUsername(name).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        return userMapper.toUserResponse(user);
    }

    public UserResponse updateUser(String userId, UserUpdateRequest request) {
        User user = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        userMapper.updateUser(user, request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        var roles = roleRepository.findAllById(request.getRoles());
        user.setRoles((new HashSet<>(roles)));

        return userMapper.toUserResponse(userRepository.save(user));
    }

    public void deleteUser(String userId) {
        userRepository.deleteById(userId);
    }
}
