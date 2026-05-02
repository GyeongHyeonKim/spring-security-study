package com.example.springsecurity.security.jwt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Redis를 사용한 JWT 토큰 관리 서비스.
 *
 * 저장 구조: key = accessToken, value = refreshToken
 *
 * 왜 서버 측 토큰 저장이 필요한가?
 * - JWT는 자체적으로 유효성을 검증할 수 있지만, 한번 발급되면 만료 전까지 무효화할 수 없다.
 * - 로그아웃 시 토큰을 즉시 무효화하려면 서버 측 저장소가 필요하다.
 * - Redis는 TTL(Time To Live)을 지원하므로 토큰 만료 시 자동 삭제된다.
 *
 * 왜 accessToken을 key로 사용하는가?
 * - userId를 key로 사용하면 하나의 사용자가 하나의 세션만 가능
 * - accessToken을 key로 사용하면 여러 디바이스에서 동시 로그인 가능
 * - 특정 세션만 선택적으로 로그아웃 가능
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private final RedisTemplate<String, String> redisTemplate;

    /**
     * 토큰 쌍을 Redis에 저장한다.
     * TTL은 refreshToken의 만료 시간과 일치시킨다.
     */
    public void saveTokens(String accessToken, String refreshToken, long expirationMs) {
        redisTemplate.opsForValue().set(accessToken, refreshToken, expirationMs, TimeUnit.MILLISECONDS);
        log.debug("Tokens saved to Redis for access token: {}...", accessToken.substring(0, 20));
    }

    /**
     * accessToken으로 refreshToken을 조회한다.
     */
    public String getRefreshToken(String accessToken) {
        return redisTemplate.opsForValue().get(accessToken);
    }

    /**
     * 토큰을 Redis에서 삭제한다 (로그아웃).
     */
    public void deleteToken(String accessToken) {
        redisTemplate.delete(accessToken);
        log.debug("Token deleted from Redis: {}...", accessToken.substring(0, Math.min(20, accessToken.length())));
    }

    /**
     * accessToken이 Redis에 존재하는지 확인한다.
     * 로그아웃된 토큰은 Redis에서 삭제되므로, 존재하지 않으면 무효한 토큰이다.
     */
    public boolean isTokenStored(String accessToken) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(accessToken));
    }
}
