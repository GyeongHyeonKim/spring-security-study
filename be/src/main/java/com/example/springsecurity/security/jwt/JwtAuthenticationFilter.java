package com.example.springsecurity.security.jwt;

import com.example.springsecurity.domain.entity.User;
import com.example.springsecurity.domain.repository.UserRepository;
import com.example.springsecurity.security.CustomUserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 모든 HTTP 요청에서 JWT 토큰을 검사하는 필터.
 *
 * Spring Security의 필터 체인에 등록되어,
 * UsernamePasswordAuthenticationFilter보다 먼저 실행된다.
 *
 * 동작 흐름:
 * 1. Authorization 헤더에서 Bearer 토큰 추출
 * 2. JwtTokenProvider로 토큰 유효성 검증
 * 3. 토큰에서 사용자 ID 추출 -> DB에서 사용자 조회
 * 4. CustomUserPrincipal 생성 -> SecurityContext에 인증 정보 설정
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final TokenService tokenService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {

        String token = resolveToken(request);

        if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
            // Redis에 토큰이 존재하는지 확인 (로그아웃된 토큰 거부)
            if (!tokenService.isTokenStored(token)) {
                log.debug("Token not found in Redis - possibly logged out");
                filterChain.doFilter(request, response);
                return;
            }

            Long userId = jwtTokenProvider.getUserIdFromToken(token);

            User user = userRepository.findById(userId).orElse(null);
            if (user != null) {
                CustomUserPrincipal principal = CustomUserPrincipal.from(user);

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                principal, null, principal.getAuthorities());
                authentication.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request));

                // SecurityContext에 인증 정보를 설정하면,
                // 이후 @AuthenticationPrincipal 등으로 접근할 수 있다.
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Authorization 헤더에서 "Bearer " 접두사를 제거하고 토큰을 추출한다.
     */
    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
