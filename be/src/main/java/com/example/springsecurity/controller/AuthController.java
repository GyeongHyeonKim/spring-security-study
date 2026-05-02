package com.example.springsecurity.controller;

import com.example.springsecurity.config.JwtProperties;
import com.example.springsecurity.domain.entity.AuthProvider;
import com.example.springsecurity.domain.entity.Role;
import com.example.springsecurity.domain.entity.User;
import com.example.springsecurity.domain.repository.UserRepository;
import com.example.springsecurity.dto.LoginRequest;
import com.example.springsecurity.dto.SignupRequest;
import com.example.springsecurity.dto.TokenRequest;
import com.example.springsecurity.dto.TokenResponse;
import com.example.springsecurity.dto.UserResponse;
import com.example.springsecurity.security.CustomUserPrincipal;
import com.example.springsecurity.security.jwt.JwtTokenProvider;
import com.example.springsecurity.security.jwt.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final JwtProperties jwtProperties;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    /**
     * 회원가입.
     * 이메일, 비밀번호, 이름을 받아 LOCAL 사용자를 생성한다.
     */
    @PostMapping("/signup")
    public ResponseEntity<UserResponse> signup(@RequestBody SignupRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .name(request.name())
                .provider(AuthProvider.LOCAL)
                .role(Role.ROLE_USER)
                .build();
        userRepository.save(user);

        log.info("New local user registered: {}", user.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(user));
    }

    /**
     * 로그인.
     * AuthenticationManager를 통해 비밀번호를 검증하고 JWT를 발급한다.
     */
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();

        String accessToken = jwtTokenProvider.createAccessToken(principal);
        String refreshToken = jwtTokenProvider.createRefreshToken(principal);

        tokenService.saveTokens(accessToken, refreshToken,
                jwtProperties.getRefreshTokenExpirationMs());

        log.info("Local login success - user: {}", principal.getEmail());
        return ResponseEntity.ok(TokenResponse.of(accessToken));
    }

    /**
     * Access Token을 갱신한다.
     * refreshToken은 클라이언트에 전달하지 않고 서버(Redis)에서만 관리한다.
     *
     * 흐름:
     * 1. 요청에서 accessToken을 받는다
     * 2. Redis에서 accessToken으로 저장된 refreshToken을 조회한다
     * 3. refreshToken이 유효한지 검증한다
     * 4. 새로운 토큰 쌍을 발급하고, 기존 토큰은 삭제한다
     * 5. 새 accessToken만 클라이언트에 반환한다
     */
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refreshToken(@RequestBody TokenRequest request) {
        String storedRefreshToken = tokenService.getRefreshToken(request.accessToken());

        if (storedRefreshToken == null) {
            return ResponseEntity.status(401).build();
        }

        if (!jwtTokenProvider.validateToken(storedRefreshToken)) {
            tokenService.deleteToken(request.accessToken());
            return ResponseEntity.status(401).build();
        }

        Long userId = jwtTokenProvider.getUserIdFromToken(storedRefreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        CustomUserPrincipal principal = CustomUserPrincipal.from(user);

        String newAccessToken = jwtTokenProvider.createAccessToken(principal);
        String newRefreshToken = jwtTokenProvider.createRefreshToken(principal);

        // 기존 토큰 삭제 후 새 토큰 저장
        tokenService.deleteToken(request.accessToken());
        tokenService.saveTokens(newAccessToken, newRefreshToken,
                jwtProperties.getRefreshTokenExpirationMs());

        log.info("Token refreshed for user: {}", user.getEmail());

        return ResponseEntity.ok(TokenResponse.of(newAccessToken));
    }

    /**
     * 로그아웃 처리.
     * Redis에서 토큰을 삭제하여 즉시 무효화한다.
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@RequestBody TokenRequest request) {
        tokenService.deleteToken(request.accessToken());
        log.info("User logged out, token invalidated");
        return ResponseEntity.ok(Map.of("message", "Successfully logged out"));
    }
}
