package com.devteria.identity_service.entity;

import java.time.LocalDate;
import java.util.Set;

import jakarta.persistence.*;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(
            name = "username",
            unique = true,
            columnDefinition = "VARCHAR(255) COLLATE utf8mb4_unicode_ci") // / xừ lý concurrent request
    String username;

    String password;
    String fisrtname;
    LocalDate dob;

    @ManyToMany /// Annotation kết nối 2table và tạo ra 1 table mới
    Set<Role> roles;
}
