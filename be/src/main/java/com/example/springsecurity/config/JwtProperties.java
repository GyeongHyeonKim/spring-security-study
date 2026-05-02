package com.example.springsecurity.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * application.yaml의 app.jwt 속성을 바인딩하는 설정 클래스.
 *
 * @ConfigurationProperties는 외부 설정 파일의 값을 자바 객체에 매핑한다.
 * 이를 통해 JWT 관련 설정을 타입 안전하게 관리할 수 있다.
 */
@Component
@ConfigurationProperties(prefix = "app.jwt")
@Getter
@Setter
public class JwtProperties {

    private String secret;
    private long accessTokenExpirationMs;
    private long refreshTokenExpirationMs;
}
