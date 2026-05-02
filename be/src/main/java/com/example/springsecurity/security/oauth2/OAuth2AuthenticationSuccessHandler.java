package com.example.springsecurity.security.oauth2;

import com.example.springsecurity.config.JwtProperties;
import com.example.springsecurity.security.CustomUserPrincipal;
import com.example.springsecurity.security.jwt.JwtTokenProvider;
import com.example.springsecurity.security.jwt.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * OAuth2 인증 성공 후 처리하는 핸들러.
 *
 * 동작 흐름:
 * 1. OAuth2 인증 성공 -> 이 핸들러 호출
 * 2. Authentication 객체에서 CustomUserPrincipal 추출
 * 3. JWT Access Token + Refresh Token 생성
 * 4. 프론트엔드(React)로 토큰을 쿼리 파라미터에 담아 리다이렉트
 *
 * 주의: 쿼리 파라미터로 토큰을 전달하는 것은 학습 목적이며,
 * 실제 프로덕션에서는 httpOnly 쿠키를 사용하는 것이 더 안전하다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenService tokenService;
    private final JwtProperties jwtProperties;
    private final HttpCookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;

    @Value("${app.cors.allowed-origins}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                         HttpServletResponse response,
                                         Authentication authentication) throws IOException {

        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();

        String accessToken = jwtTokenProvider.createAccessToken(principal);
        String refreshToken = jwtTokenProvider.createRefreshToken(principal);

        // Redis에 토큰 저장
        tokenService.saveTokens(accessToken, refreshToken,
                jwtProperties.getRefreshTokenExpirationMs());

        log.info("OAuth2 login success - user: {}, issuing JWT tokens", principal.getEmail());

        // 인증 요청 쿠키 정리
        authorizationRequestRepository.removeAuthorizationRequestCookies(request, response);

        // 프론트엔드로 accessToken만 전달 (refreshToken은 서버에만 보관)
        String targetUrl = UriComponentsBuilder.fromUriString(frontendUrl + "/oauth2/redirect")
                .queryParam("accessToken", accessToken)
                .build().toUriString();

        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
