package com.example.springsecurity.security;

import com.example.springsecurity.domain.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

/**
 * Spring Security의 UserDetails와 OAuth2User를 동시에 구현하는 커스텀 Principal.
 *
 * - UserDetails: Spring Security 내부에서 인증된 사용자를 표현
 * - OAuth2User: OAuth2 로그인 시 소셜 프로바이더로부터 받은 사용자 정보를 표현
 *
 * 두 인터페이스를 하나의 클래스에서 구현함으로써,
 * 일반 인증과 OAuth2 인증 모두에서 동일한 Principal 타입을 사용할 수 있다.
 */
@Getter
public class CustomUserPrincipal implements UserDetails, OAuth2User {

    private final Long id;
    private final String email;
    private final String password;
    private final String name;
    private final Collection<? extends GrantedAuthority> authorities;
    private Map<String, Object> attributes;

    public CustomUserPrincipal(Long id, String email, String password, String name,
                                Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.name = name;
        this.authorities = authorities;
    }

    /**
     * User 엔티티로부터 CustomUserPrincipal을 생성하는 팩토리 메서드.
     * Role enum 값(예: ROLE_USER)을 GrantedAuthority로 변환한다.
     */
    public static CustomUserPrincipal from(User user) {
        return new CustomUserPrincipal(
            user.getId(),
            user.getEmail(),
            user.getPassword() != null ? user.getPassword() : "",
            user.getName(),
            Collections.singletonList(new SimpleGrantedAuthority(user.getRole().name()))
        );
    }

    /**
     * OAuth2 로그인 시 프로바이더로부터 받은 속성(attributes)을 설정한다.
     * OAuth2User 인터페이스의 getAttributes()에서 반환된다.
     */
    public void setAttributes(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    // === UserDetails 구현 ===

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    // === OAuth2User 구현 ===

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }
}
