package com.example.springsecurity.config;

import com.example.springsecurity.domain.entity.AuthProvider;
import com.example.springsecurity.domain.entity.Role;
import com.example.springsecurity.domain.entity.User;
import com.example.springsecurity.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 애플리케이션 시작 시 테스트 데이터를 생성한다.
 *
 * CommandLineRunner는 Spring Boot 애플리케이션이 시작된 후 실행되는 인터페이스이다.
 * 학습 목적으로 ADMIN 권한을 가진 테스트 사용자를 미리 생성한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            User admin = User.builder()
                    .email("admin@example.com")
                    .password(passwordEncoder.encode("admin1234"))
                    .name("Admin User")
                    .provider(AuthProvider.LOCAL)
                    .role(Role.ROLE_ADMIN)
                    .build();
            userRepository.save(admin);

            log.info("Test admin user created: admin@example.com / admin1234");
        }
    }
}
