package com.example.springsecurity.security.oauth2;

import com.example.springsecurity.domain.entity.AuthProvider;

import java.util.Map;

/**
 * 프로바이더 이름에 따라 적절한 OAuth2UserInfo 구현체를 반환하는 팩토리.
 *
 * 새로운 소셜 로그인 프로바이더를 추가할 때는:
 * 1. AuthProvider enum에 값 추가
 * 2. 새로운 OAuth2UserInfo 서브클래스 생성
 * 3. 이 팩토리에 case 추가
 */
public class OAuth2UserInfoFactory {

    public static OAuth2UserInfo getOAuth2UserInfo(String registrationId,
                                                     Map<String, Object> attributes) {
        AuthProvider provider = AuthProvider.valueOf(registrationId.toUpperCase());

        return switch (provider) {
            case GOOGLE -> new GoogleOAuth2UserInfo(attributes);
            case KAKAO -> new KakaoOAuth2UserInfo(attributes);
            case LOCAL -> throw new IllegalArgumentException("LOCAL provider does not support OAuth2");
        };
    }
}
