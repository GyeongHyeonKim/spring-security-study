package com.example.springsecurity.config;

import com.example.springsecurity.security.jwt.JwtAuthenticationEntryPoint;
import com.example.springsecurity.security.jwt.JwtAuthenticationFilter;
import com.example.springsecurity.security.oauth2.CustomOAuth2UserService;
import com.example.springsecurity.security.oauth2.HttpCookieOAuth2AuthorizationRequestRepository;
import com.example.springsecurity.security.oauth2.OAuth2AuthenticationFailureHandler;
import com.example.springsecurity.security.oauth2.OAuth2AuthenticationSuccessHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final CustomOAuth2UserService customOAuth2UserService;
    private final OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;
    private final OAuth2AuthenticationFailureHandler oAuth2AuthenticationFailureHandler;
    private final HttpCookieOAuth2AuthorizationRequestRepository cookieAuthorizationRequestRepository;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CORS 설정 - React 개발 서버(localhost:3000)에서의 요청 허용
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // CSRF 비활성화 - JWT 기반 stateless API이므로 CSRF 방어 불필요
            .csrf(csrf -> csrf.disable())

            // 세션 관리 - Stateless (JWT 사용)
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // H2 콘솔 iframe 허용
            .headers(headers ->
                headers.frameOptions(frame -> frame.sameOrigin())
            )

            // 인증 실패 시 401 JSON 응답 반환 (SPA 대응)
            .exceptionHandling(exception ->
                exception.authenticationEntryPoint(jwtAuthenticationEntryPoint)
            )

            // URL 기반 접근 제어
            .authorizeHttpRequests(auth -> auth
                // 공개 엔드포인트
                .requestMatchers("/", "/api/auth/**", "/h2-console/**").permitAll()
                // OAuth2 관련 엔드포인트
                .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                // 관리자 전용 엔드포인트
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // 나머지는 인증 필요
                .anyRequest().authenticated()
            )

            // OAuth2 소셜 로그인 설정
            .oauth2Login(oauth2 -> oauth2
                // 인증 요청을 쿠키에 저장 (세션 대신)
                .authorizationEndpoint(authorization ->
                    authorization.authorizationRequestRepository(cookieAuthorizationRequestRepository)
                )
                // OAuth2 로그인 성공 후 사용자 정보 처리
                .userInfoEndpoint(userInfo ->
                    userInfo.userService(customOAuth2UserService)
                )
                // 인증 성공/실패 핸들러
                .successHandler(oAuth2AuthenticationSuccessHandler)
                .failureHandler(oAuth2AuthenticationFailureHandler)
            )

            // JWT 필터를 UsernamePasswordAuthenticationFilter 앞에 등록
            .addFilterBefore(jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigins));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
