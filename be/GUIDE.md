# Spring Security Backend Guide

## 프로젝트 개요

Spring Security를 학습하기 위한 백엔드 프로젝트입니다.
OAuth2 소셜 로그인(Google, Kakao)과 이메일/비밀번호 로컬 로그인을 모두 지원합니다.

### 기술 스택

| 영역 | 기술 |
|------|------|
| Framework | Spring Boot 4.0.6, Java 21, Spring Security 7.x |
| Auth | OAuth2 Client (Google, Kakao), 로컬 로그인 (ID/PW), JWT (jjwt 0.12.6) |
| DB | H2 (in-memory), Spring Data JPA |
| Token Store | Redis, Spring Data Redis |
| Config | spring.config.import로 `.env` 파일 로딩 |

---

## 구현 완료 목록

### Phase 0: 프로젝트 기반 구성
- [x] `build.gradle` - 의존성 (Security, OAuth2, JPA, Redis, JWT, H2, Lombok, Jackson)
- [x] `User.java` - 사용자 JPA Entity (id, email, password, name, profileImageUrl, provider, providerId, role)
- [x] `Role.java` - 역할 enum (ROLE_USER, ROLE_ADMIN)
- [x] `AuthProvider.java` - 인증 프로바이더 enum (GOOGLE, KAKAO, LOCAL)
- [x] `UserRepository.java` - JPA Repository (findByEmail, findByProviderAndProviderId)
- [x] `application.yaml` - H2, Redis, OAuth2, JWT 설정 (`.env`에서 시크릿 로딩)
- [x] `.env` - Google/Kakao OAuth2 클라이언트 ID/Secret, JWT Secret

### Phase 1: 기본 Spring Security
- [x] `SecurityConfig.java` - SecurityFilterChain 설정
  - CSRF 비활성화 (Stateless JWT)
  - 세션 정책: STATELESS
  - URL 패턴별 접근 제어 (requestMatchers)
  - CORS 설정 (React localhost:3000)
  - OAuth2 로그인 설정 통합
  - JWT 필터 등록
  - PasswordEncoder (BCryptPasswordEncoder) 빈
  - AuthenticationManager 빈
- [x] `HomeController.java` - 공개 엔드포인트

### Phase 2: Custom UserDetails + 권한 관리
- [x] `CustomUserPrincipal.java` - UserDetails + OAuth2User 동시 구현
  - User 엔티티 -> Principal 변환 팩토리 메서드
  - GrantedAuthority 매핑
  - password 필드 포함 (로컬 로그인 지원)
- [x] `CustomUserDetailsService.java` - UserDetailsService 구현 (로컬 로그인용)
- [x] `UserController.java` - `GET /api/user/me` (@AuthenticationPrincipal 사용)
- [x] `AdminController.java` - `GET /api/admin/users` (@PreAuthorize 사용)
- [x] `UserResponse.java` - 응답 DTO (Java Record)

### Phase 3: JWT 인프라
- [x] `JwtProperties.java` - @ConfigurationProperties로 JWT 설정 바인딩
- [x] `JwtTokenProvider.java` - JWT 생성/검증/파싱 (HS512, jjwt 라이브러리)
- [x] `JwtAuthenticationFilter.java` - OncePerRequestFilter로 매 요청 JWT 검사
  - Redis 토큰 존재 확인 (로그아웃된 토큰 거부)
- [x] `JwtAuthenticationEntryPoint.java` - 401 JSON 응답 (SPA 대응)

### Phase 4: OAuth2 소셜 로그인
- [x] `OAuth2UserInfo.java` - 프로바이더별 사용자 정보 추상화
- [x] `GoogleOAuth2UserInfo.java` - Google 속성 매핑
- [x] `KakaoOAuth2UserInfo.java` - Kakao 중첩 구조 매핑
- [x] `OAuth2UserInfoFactory.java` - 팩토리 패턴으로 프로바이더별 분기
- [x] `CustomOAuth2UserService.java` - DefaultOAuth2UserService 확장 (신규 가입/기존 업데이트)
- [x] `OAuth2AuthenticationSuccessHandler.java` - 인증 성공 후 JWT 발급 + Redis 저장 + accessToken만 프론트엔드로 리다이렉트
- [x] `OAuth2AuthenticationFailureHandler.java` - 인증 실패 시 프론트엔드로 에러 전달
- [x] `HttpCookieOAuth2AuthorizationRequestRepository.java` - 세션 대신 쿠키로 OAuth2 요청 저장

### Phase 5: Redis 토큰 저장소 + RTR
- [x] `RedisConfig.java` - RedisTemplate<String, String> 빈 (StringSerializer)
- [x] `TokenService.java` - Redis 토큰 CRUD (key: accessToken, value: refreshToken)
- [x] refreshToken은 서버(Redis)에만 보관, 클라이언트에 전달하지 않음
- [x] RTR(Refresh Token Rotation): refresh 시 accessToken + refreshToken 모두 새로 발급

### Phase 6: 로컬 로그인 (이메일/비밀번호)
- [x] `AuthController.java` - signup, login, refresh, logout 엔드포인트
  - signup: 이메일 중복 체크 + BCrypt 암호화 + User 저장
  - login: AuthenticationManager로 인증 위임 → JWT 발급
  - refresh: accessToken만 받아서 Redis에서 refreshToken 조회 후 검증
  - logout: Redis에서 토큰 삭제
- [x] `SignupRequest.java`, `LoginRequest.java` - 요청 DTO
- [x] `TokenRequest.java` - accessToken만 포함 (refreshToken 제거)
- [x] `TokenResponse.java` - accessToken + tokenType만 반환 (refreshToken 제거)

### Phase 7: 에러 핸들링 + 초기 데이터
- [x] `GlobalExceptionHandler.java` - AccessDeniedException(403), BadCredentialsException(401), RuntimeException(500)
- [x] `DataInitializer.java` - 테스트 ADMIN 사용자 (admin@example.com / admin1234, LOCAL)

---

## 프로젝트 구조

```
be/
├── build.gradle
├── .env                                    # OAuth2, JWT 시크릿 (git 제외)
├── src/main/java/com/example/springsecurity/
│   ├── SpringSecurityApplication.java
│   ├── config/
│   │   ├── SecurityConfig.java             # 핵심! 모든 보안 설정
│   │   ├── RedisConfig.java
│   │   ├── JwtProperties.java
│   │   ├── GlobalExceptionHandler.java
│   │   └── DataInitializer.java
│   ├── domain/
│   │   ├── entity/
│   │   │   ├── User.java                   # password 필드 포함
│   │   │   ├── Role.java                   # ROLE_USER, ROLE_ADMIN
│   │   │   └── AuthProvider.java           # GOOGLE, KAKAO, LOCAL
│   │   └── repository/
│   │       └── UserRepository.java
│   ├── security/
│   │   ├── CustomUserPrincipal.java        # UserDetails + OAuth2User
│   │   ├── CustomUserDetailsService.java   # 로컬 로그인용 UserDetailsService
│   │   ├── jwt/
│   │   │   ├── JwtTokenProvider.java
│   │   │   ├── JwtAuthenticationFilter.java
│   │   │   ├── JwtAuthenticationEntryPoint.java
│   │   │   └── TokenService.java
│   │   └── oauth2/
│   │       ├── OAuth2UserInfo.java
│   │       ├── GoogleOAuth2UserInfo.java
│   │       ├── KakaoOAuth2UserInfo.java
│   │       ├── OAuth2UserInfoFactory.java
│   │       ├── CustomOAuth2UserService.java
│   │       ├── OAuth2AuthenticationSuccessHandler.java
│   │       ├── OAuth2AuthenticationFailureHandler.java
│   │       └── HttpCookieOAuth2AuthorizationRequestRepository.java
│   ├── controller/
│   │   ├── HomeController.java
│   │   ├── AuthController.java             # signup, login, refresh, logout
│   │   ├── UserController.java
│   │   └── AdminController.java
│   └── dto/
│       ├── SignupRequest.java
│       ├── LoginRequest.java
│       ├── TokenRequest.java               # accessToken만 포함
│       ├── TokenResponse.java              # accessToken + tokenType만 반환
│       └── UserResponse.java
└── src/main/resources/
    └── application.yaml
```

---

## 인증 흐름

### OAuth2 소셜 로그인

```
[사용자] → "Login with Google" 클릭
    → [백엔드] /oauth2/authorization/google
    → [Google] 인증 페이지 → 사용자 로그인
    → [Google] Authorization Code를 백엔드로 전달
    → [Spring Security]
        1. Code → Access Token 교환 (자동)
        2. Access Token으로 사용자 정보 요청 (자동)
        3. CustomOAuth2UserService.loadUser() → DB 저장/업데이트
    → [OAuth2AuthenticationSuccessHandler]
        1. JWT accessToken + refreshToken 생성
        2. Redis에 저장 (key: accessToken, value: refreshToken)
        3. React로 리다이렉트 (accessToken만 쿼리 파라미터로 전달)
    → [React] accessToken 저장 → /dashboard 이동
```

### 로컬 로그인 (이메일/비밀번호)

```
[사용자] → 이메일/비밀번호 입력 → "Login" 클릭
    → [React] POST /api/auth/login { email, password }
    → [AuthController]
        1. authenticationManager.authenticate() 호출
        2. CustomUserDetailsService.loadUserByUsername() → DB 조회
        3. DaoAuthenticationProvider가 BCrypt 비밀번호 비교
        4. 인증 성공 → JWT accessToken + refreshToken 생성
        5. Redis에 저장
        6. accessToken만 응답으로 반환
    → [React] accessToken 저장 → /dashboard 이동
```

### 토큰 갱신 (RTR 방식)

```
[React] accessToken 만료 감지 (JWT 디코딩으로 exp 체크)
    → POST /api/auth/refresh { accessToken }
    → [AuthController]
        1. Redis에서 refreshToken 조회 (key: accessToken)
        2. refreshToken JWT 검증
        3. 새 accessToken + 새 refreshToken 생성
        4. 기존 Redis 삭제 + 새 토큰 저장 (RTR)
        5. 새 accessToken만 응답으로 반환
    → [React] 새 accessToken으로 교체 → 원래 요청 재시도

refreshToken도 만료된 경우:
    → Redis에서 조회 실패 (TTL 만료) → 401 반환
    → [React] localStorage 삭제 → /login 이동 (강제 로그아웃)
```

---

## API 엔드포인트

| Method | URL | 접근 권한 | 설명 |
|--------|-----|----------|------|
| GET | `/` | 공개 | 헬스 체크 |
| POST | `/api/auth/signup` | 공개 | 회원가입 (이메일/비밀번호) |
| POST | `/api/auth/login` | 공개 | 로컬 로그인 |
| POST | `/api/auth/refresh` | 공개 | 토큰 갱신 (accessToken만 전송) |
| POST | `/api/auth/logout` | 공개 | 로그아웃 (Redis 토큰 삭제) |
| GET | `/oauth2/authorization/google` | 공개 | Google 로그인 시작 |
| GET | `/oauth2/authorization/kakao` | 공개 | Kakao 로그인 시작 |
| GET | `/api/user/me` | 인증 필요 | 현재 사용자 정보 |
| GET | `/api/admin/users` | ROLE_ADMIN | 전체 사용자 목록 |

---

## 실행 방법

### 1. Redis 실행
```bash
docker run -d --name redis -p 6379:6379 redis:7
```

### 2. Google OAuth2 클라이언트 설정

1. [Google Cloud Console](https://console.cloud.google.com) 접속
2. 프로젝트 생성 또는 선택
3. **OAuth 동의 화면** 설정 (APIs & Services > OAuth consent screen)
   - User Type: 외부(External)
   - 앱 이름, 지원 이메일, 개발자 연락처 입력
   - 범위(Scopes): `email`, `profile`, `openid` 추가
   - 테스트 사용자에 본인 Gmail 추가 (게시 전까지 테스트 사용자만 로그인 가능)
4. **OAuth 2.0 클라이언트 ID 생성** (APIs & Services > Credentials)
   - 애플리케이션 유형: 웹 애플리케이션
   - 승인된 리디렉션 URI: `http://localhost:8080/login/oauth2/code/google`
5. 발급된 **Client ID**와 **Client Secret**을 `.env`에 설정

### 3. Kakao OAuth2 클라이언트 설정

1. [Kakao Developers](https://developers.kakao.com) 접속 및 로그인
2. **애플리케이션 생성** (내 애플리케이션 > 애플리케이션 추가하기)
3. **카카오 로그인 활성화** (앱 선택 > 카카오 로그인 > 활성화 설정: ON)
4. **Redirect URI 등록**: `http://localhost:8080/login/oauth2/code/kakao`
5. **동의항목 설정** (카카오 로그인 > 동의항목)
   - 닉네임: 필수 동의
   - 카카오계정(이메일): 선택 동의
6. **키 확인**
   - Client ID: 앱 설정 > 앱 키 > **REST API 키**
   - Client Secret: 카카오 로그인 > 보안 > Client Secret 생성 및 **활성화**
7. `.env`에 설정

### 4. `.env` 파일 설정

`be/.env` 파일을 생성하고 발급받은 키를 입력합니다. (`.gitignore`에 포함되어 git에 올라가지 않음)

```env
# Google OAuth2
GOOGLE_CLIENT_ID=your-google-client-id
GOOGLE_CLIENT_SECRET=your-google-client-secret

# Kakao OAuth2
KAKAO_CLIENT_ID=your-kakao-rest-api-key
KAKAO_CLIENT_SECRET=your-kakao-client-secret

# JWT (Base64 encoded, 512-bit minimum for HS512)
JWT_SECRET=your-base64-encoded-secret
```

### 5. 백엔드 실행
```bash
cd be
./gradlew bootRun
```
- 서버: http://localhost:8080
- H2 콘솔: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:securitydb`)
- 테스트 계정: admin@example.com / admin1234 (ROLE_ADMIN)

---

## 학습 포인트

| 주제 | 핵심 파일 | 배우는 것 |
|------|----------|----------|
| SecurityFilterChain | `SecurityConfig.java` | 필터 체인, URL 접근 제어, CORS |
| Custom Principal | `CustomUserPrincipal.java` | UserDetails, OAuth2User, GrantedAuthority |
| 권한 관리 | `AdminController.java` | @PreAuthorize, hasRole(), URL/Method 이중 보안 |
| JWT | `JwtTokenProvider.java`, `JwtAuthenticationFilter.java` | 토큰 생성/검증, 커스텀 필터 등록 |
| OAuth2 | `CustomOAuth2UserService.java`, `OAuth2AuthenticationSuccessHandler.java` | OAuth2 플로우, 프로바이더별 사용자 정보 파싱 |
| 로컬 로그인 | `CustomUserDetailsService.java`, `AuthController.java` | AuthenticationManager, PasswordEncoder, UserDetailsService |
| 토큰 관리 | `TokenService.java`, `AuthController.java` | Redis TTL, RTR, refreshToken 서버 보관 |
| SPA 연동 | 프론트엔드 참고 | 인터셉터, JWT 디코딩 만료 판단, 라우트 가드 |
