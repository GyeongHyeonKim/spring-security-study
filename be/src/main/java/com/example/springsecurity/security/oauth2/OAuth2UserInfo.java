package com.example.springsecurity.security.oauth2;

import java.util.Map;

/**
 * OAuth2 프로바이더별 사용자 정보를 추상화하는 클래스.
 *
 * 각 프로바이더(Google, Kakao)는 서로 다른 JSON 구조로 사용자 정보를 반환한다.
 * 이 추상 클래스를 통해 프로바이더별 차이를 캡슐화하고,
 * 상위 계층에서는 통일된 인터페이스로 사용자 정보에 접근할 수 있다.
 */
public abstract class OAuth2UserInfo {

    protected Map<String, Object> attributes;

    public OAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public abstract String getId();

    public abstract String getName();

    public abstract String getEmail();

    public abstract String getProfileImageUrl();
}
