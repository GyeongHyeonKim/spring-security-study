package com.example.springsecurity.controller;

import com.example.springsecurity.domain.repository.UserRepository;
import com.example.springsecurity.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;

    /**
     * 모든 사용자 목록을 반환한다. ROLE_ADMIN 권한이 필요하다.
     *
     * @PreAuthorize는 메서드 실행 전에 권한을 검사한다.
     * SecurityConfig의 URL 기반 제어와 함께 이중 보안을 제공한다.
     */
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        List<UserResponse> users = userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
        return ResponseEntity.ok(users);
    }
}
