package com.devteria.identity_service.configuration;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig { // /  Đây là class kiểm tra tất cả các api được gửi lên trước khi đến controller

    private static final String[] PUBLIC_ENDPOINTS = {
        "/users", "/auth/token", "/auth/introspect", "auth/logout", "auth/refresh"
    };

    @Autowired
    private CustomJwtDecoder customJwtDecoder;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception { // / Giải mã và kiểm tra các token được truy cập api như thế nào ở đây

        httpSecurity.authorizeHttpRequests(request -> /// Cấu hình các api
                request.requestMatchers(HttpMethod.POST, PUBLIC_ENDPOINTS)
                        .permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll() // Cho phép preflight CORS request
                        //  .requestMatchers(HttpMethod.GET , "/users").hasAnyAuthority("ROLE_ADMIN") có thể dùng hasRole(Role.ADMIN.name())
                        .anyRequest()
                        .authenticated()
        );

        httpSecurity.oauth2ResourceServer(
                oauth2 -> ///  Giải mã token được gửi lên và kiểm tra
                oauth2
                        .jwt(jwtConfigurer -> jwtConfigurer
                                .decoder(customJwtDecoder)
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())
                        )
                        .authenticationEntryPoint(
                                new JwtAuthenticationEntryPoint()
                        ) ///  Bắt lỗi các lỗi khi xác thực token thất bại
                );

        httpSecurity.csrf(AbstractHttpConfigurer::disable); // /  vô hiệu hóa bảo vệ CSRF
        httpSecurity.cors(Customizer.withDefaults()); // / áp dụng cors

        return httpSecurity.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() { // / cấu hình cors
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*")); // hoặc "*"
        configuration.setAllowedMethods(List.of("*"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() { ///  config cho scope trong api trả về để biết lấy quyền từ scope , nếu không spring sẽ không biết gán quyền từ đâu (khi config thì mặc định spring sẽ tự động thêm ROLE_ )
        JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        //        jwtGrantedAuthoritiesConverter.setAuthorityPrefix("ROLE_");  /// Do đã gắn ROLE_ từ lúc gửi nên lúc
        // nhận cần gắn nữa
        jwtGrantedAuthoritiesConverter.setAuthorityPrefix("");
        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter);
        return jwtAuthenticationConverter;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}
