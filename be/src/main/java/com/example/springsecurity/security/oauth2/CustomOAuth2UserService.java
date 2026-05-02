package com.example.springsecurity.security.oauth2;

import com.example.springsecurity.domain.entity.AuthProvider;
import com.example.springsecurity.domain.entity.Role;
import com.example.springsecurity.domain.entity.User;
import com.example.springsecurity.domain.repository.UserRepository;
import com.example.springsecurity.security.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

/**
 * OAuth2 로그인 성공 후 사용자 정보를 처리하는 서비스.
 *
 * Spring Security의 OAuth2 로그인 흐름:
 * 1. 사용자가 소셜 로그인 버튼 클릭
 * 2. 프로바이더의 인증 페이지로 리다이렉트
 * 3. 사용자 동의 후 Authorization Code 발급
 * 4. Spring Security가 자동으로 Code -> Access Token 교환
 * 5. Access Token으로 사용자 정보 요청 (여기서 이 서비스가 호출됨)
 * 6. 이 서비스에서 사용자 정보를 로컬 DB에 저장/업데이트
 * 7. CustomUserPrincipal 반환 -> SecurityContext에 설정됨
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        // 프로바이더로부터 사용자 정보를 가져온다
        OAuth2User oAuth2User = super.loadUser(userRequest);

        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        OAuth2UserInfo userInfo = OAuth2UserInfoFactory.getOAuth2UserInfo(
                registrationId, oAuth2User.getAttributes());

        if (userInfo.getEmail() == null || userInfo.getEmail().isEmpty()) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        AuthProvider provider = AuthProvider.valueOf(registrationId.toUpperCase());

        // 기존 사용자인지 확인
        User user = userRepository.findByProviderAndProviderId(provider, userInfo.getId())
                .map(existingUser -> {
                    // 기존 사용자: 프로필 정보 업데이트
                    existingUser.updateProfile(userInfo.getName(), userInfo.getProfileImageUrl());
                    return userRepository.save(existingUser);
                })
                .orElseGet(() -> {
                    // 신규 사용자: ROLE_USER로 등록
                    log.info("New user registration: {} via {}", userInfo.getEmail(), provider);
                    User newUser = User.builder()
                            .email(userInfo.getEmail())
                            .name(userInfo.getName())
                            .profileImageUrl(userInfo.getProfileImageUrl())
                            .provider(provider)
                            .providerId(userInfo.getId())
                            .role(Role.ROLE_USER)
                            .build();
                    return userRepository.save(newUser);
                });

        CustomUserPrincipal principal = CustomUserPrincipal.from(user);
        principal.setAttributes(oAuth2User.getAttributes());

        return principal;
    }
}
