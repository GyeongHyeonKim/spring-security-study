# React Frontend Guide

## 프로젝트 개요

Spring Security 백엔드와 연동하는 React SPA(Single Page Application)입니다.
OAuth2 소셜 로그인과 이메일/비밀번호 로컬 로그인을 모두 지원합니다.

### 기술 스택

| 영역 | 기술 |
|------|------|
| Framework | React 18, TypeScript |
| Build | Vite |
| HTTP | Axios (인터셉터로 JWT 자동 관리) |
| Routing | React Router v6 |
| 상태관리 | React Context API |

---

## 구현 완료 목록

### 인증 인프라
- [x] `axiosInstance.ts` - JWT 자동 첨부 + 만료 감지(JWT 디코딩) + 자동 토큰 갱신
- [x] `AuthContext.tsx` - 전역 인증 상태 관리 (user, login, logout)
- [x] `PrivateRoute.tsx` - 인증 필요 라우트 가드
- [x] `AdminRoute.tsx` - ROLE_ADMIN 라우트 가드
- [x] `Navbar.tsx` - 역할 기반 네비게이션 메뉴

### 페이지
- [x] `LoginPage.tsx` - 이메일/비밀번호 로그인 폼 + Google/Kakao 소셜 로그인 버튼
- [x] `SignupPage.tsx` - 회원가입 폼 (이름, 이메일, 비밀번호)
- [x] `OAuth2RedirectHandler.tsx` - OAuth2 콜백 후 accessToken 저장 처리
- [x] `DashboardPage.tsx` - 사용자 프로필 표시
- [x] `AdminPage.tsx` - 관리자 전용 사용자 목록

### 설정
- [x] `vite.config.ts` - 포트 3000 설정 (프록시 없음, 백엔드 직접 호출)
- [x] `App.css` - 전체 스타일링 (로그인 폼, 소셜 버튼, 테이블 등)

---

## 프로젝트 구조

```
fe/
├── vite.config.ts
├── package.json
└── src/
    ├── main.tsx                    # 엔트리포인트
    ├── App.tsx                     # 라우팅 설정
    ├── App.css                     # 전체 스타일
    ├── api/
    │   └── axiosInstance.ts        # JWT 관리 + 토큰 갱신 인터셉터
    ├── context/
    │   └── AuthContext.tsx          # 전역 인증 상태 (user, login, logout)
    ├── components/
    │   ├── PrivateRoute.tsx         # 인증 필요 라우트 가드
    │   ├── AdminRoute.tsx           # ROLE_ADMIN 라우트 가드
    │   └── Navbar.tsx               # 네비게이션 바
    └── pages/
        ├── LoginPage.tsx            # 로그인 (로컬 + 소셜)
        ├── SignupPage.tsx           # 회원가입
        ├── DashboardPage.tsx        # 사용자 대시보드
        ├── AdminPage.tsx            # 관리자 페이지
        └── OAuth2RedirectHandler.tsx # OAuth2 콜백 처리
```

---

## 인증 흐름

### 로컬 로그인

```
LoginPage: 이메일/비밀번호 입력 → "Login" 클릭
    → axiosInstance.post('/api/auth/login', { email, password })
    → 응답: { accessToken, tokenType }
    → AuthContext.login(accessToken)
        → localStorage에 accessToken 저장
        → fetchUser() → GET /api/user/me → user 상태 설정
    → /dashboard로 이동
```

### OAuth2 소셜 로그인

```
LoginPage: "Login with Google" 클릭
    → 브라우저가 http://localhost:8080/oauth2/authorization/google로 이동
    → Google 인증 → 백엔드 처리 → 프론트로 리다이렉트
    → http://localhost:3000/oauth2/redirect?accessToken=xxx
    → OAuth2RedirectHandler: URL에서 accessToken 추출
    → AuthContext.login(accessToken) → /dashboard로 이동
```

### 회원가입

```
SignupPage: 이름/이메일/비밀번호 입력 → "Sign Up" 클릭
    → axiosInstance.post('/api/auth/signup', { email, password, name })
    → 성공: /login 페이지로 이동
    → 409 응답: "This email is already registered" 에러 표시
```

### 토큰 갱신 (자동)

```
axiosInstance 요청 인터셉터:
    1. localStorage에서 accessToken 가져옴
    2. JWT 디코딩 → exp 클레임으로 만료 여부 판단
    3-a. 만료 안 됨 → Authorization: Bearer {token} 헤더 첨부 → 요청 진행
    3-b. 만료됨 → POST /api/auth/refresh { accessToken } 호출
        → 성공: 새 accessToken 저장 → 새 토큰으로 원래 요청 진행
        → 실패: localStorage 삭제 → /login 이동 (강제 로그아웃)

axiosInstance 응답 인터셉터:
    401 응답 수신 시 → refresh 재시도 (서버 측 토큰 무효화 등 대비)
        → 성공: 새 토큰으로 원래 요청 재시도
        → 실패: 강제 로그아웃
```

### 로그아웃

```
Navbar: "Logout" 클릭
    → AuthContext.logout()
        → POST /api/auth/logout { accessToken }
        → localStorage에서 accessToken 삭제
        → user 상태 null로 설정
    → /login으로 이동
```

---

## 라우트 구조

| 경로 | 컴포넌트 | 접근 제어 |
|------|---------|----------|
| `/` | LoginPage | 공개 |
| `/login` | LoginPage | 공개 |
| `/signup` | SignupPage | 공개 |
| `/oauth2/redirect` | OAuth2RedirectHandler | 공개 |
| `/dashboard` | DashboardPage | PrivateRoute (인증 필요) |
| `/admin` | AdminPage | AdminRoute (ROLE_ADMIN 필요) |

---

## 핵심 컴포넌트 역할

| 컴포넌트 | 역할 |
|---------|------|
| `axiosInstance` | 모든 API 호출의 중앙 관리. JWT 자동 첨부, 만료 감지(JWT 디코딩), 자동 갱신, 동시 요청 대응 |
| `AuthContext` | 전역 인증 상태. user 객체, login/logout 함수 제공. localStorage와 동기화 |
| `PrivateRoute` | 인증되지 않은 사용자를 /login으로 리다이렉트 |
| `AdminRoute` | ROLE_ADMIN이 아닌 사용자를 /dashboard로 리다이렉트 |
| `LoginPage` | 로컬 로그인 폼 + 소셜 로그인 버튼. 이미 인증된 경우 /dashboard로 리다이렉트 |
| `SignupPage` | 회원가입 폼. 가입 성공 시 /login으로 이동, 중복 이메일 에러 처리 |
| `OAuth2RedirectHandler` | 백엔드의 OAuth2 리다이렉트를 받아 accessToken 저장 후 /dashboard로 이동 |

---

## 토큰 보안 설계

- **accessToken만 클라이언트 보관** (localStorage)
- **refreshToken은 서버(Redis)에만 보관** — 탈취 위험 최소화
- **JWT 디코딩으로 만료 판단** — 불필요한 서버 왕복 방지
- **RTR(Refresh Token Rotation)** — refresh 시 refreshToken도 교체, 탈취된 토큰 재사용 불가
- **동시 요청 대응** — isRefreshing 플래그로 refresh 요청 중복 방지

---

## 실행 방법

```bash
cd fe
npm install    # 최초 1회
npm run dev
```
- 개발 서버: http://localhost:3000
- 백엔드(localhost:8080)가 먼저 실행되어 있어야 합니다
