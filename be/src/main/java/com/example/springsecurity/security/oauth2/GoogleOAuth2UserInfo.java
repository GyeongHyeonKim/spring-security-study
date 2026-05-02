package com.example.springsecurity.security.oauth2;

import java.util.Map;

/**
 * Google OAuth2 사용자 정보 매핑.
 *
 * Google의 userinfo 응답 구조:
 * {
 *   "sub": "1234567890",
 *   "name": "홍길동",
 *   "email": "hong@gmail.com",
 *   "picture": "https://lh3.googleusercontent.com/..."
 * }
 */
public class GoogleOAuth2UserInfo extends OAuth2UserInfo {

    public GoogleOAuth2UserInfo(Map<String, Object> attributes) {
        super(attributes);
    }

    @Override
    public String getId() {
        return (String) attributes.get("sub");
    }

    @Override
    public String getName() {
        return (String) attributes.get("name");
    }

    @Override
    public String getEmail() {
        return (String) attributes.get("email");
    }

    @Override
    public String getProfileImageUrl() {
        return (String) attributes.get("picture");
    }
}
