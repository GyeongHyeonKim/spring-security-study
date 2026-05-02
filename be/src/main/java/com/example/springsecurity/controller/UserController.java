package com.example.springsecurity.controller;

import com.example.springsecurity.domain.entity.User;
import com.example.springsecurity.domain.repository.UserRepository;
import com.example.springsecurity.dto.UserResponse;
import com.example.springsecurity.security.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    /**
     * 현재 인증된 사용자의 정보를 반환한다.
     *
     * @AuthenticationPrincipal 어노테이션은 SecurityContext에서
     * 현재 인증된 사용자의 Principal 객체를 자동으로 주입한다.
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @AuthenticationPrincipal CustomUserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(UserResponse.from(user));
    }
}
