import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080';

const axiosInstance = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

/**
 * JWT의 payload를 디코딩하여 만료 여부를 확인한다.
 * JWT 구조: header.payload.signature (Base64 인코딩)
 */
function isTokenExpired(token: string): boolean {
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    return payload.exp * 1000 < Date.now();
  } catch {
    return true;
  }
}

/** refresh 요청 중복 방지 플래그 */
let isRefreshing = false;
let refreshPromise: Promise<string | null> | null = null;

async function refreshAccessToken(expiredToken: string): Promise<string | null> {
  try {
    const response = await axios.post(`${API_BASE_URL}/api/auth/refresh`, {
      accessToken: expiredToken,
    });
    const newToken = response.data.accessToken;
    localStorage.setItem('accessToken', newToken);
    return newToken;
  } catch {
    localStorage.removeItem('accessToken');
    window.location.href = '/login';
    return null;
  }
}

// 요청 인터셉터: 토큰 만료 시 미리 갱신 후 요청
axiosInstance.interceptors.request.use(
  async (config) => {
    const accessToken = localStorage.getItem('accessToken');

    if (accessToken) {
      if (isTokenExpired(accessToken)) {
        // 이미 refresh 중이면 기다림 (동시 요청 대응)
        if (!isRefreshing) {
          isRefreshing = true;
          refreshPromise = refreshAccessToken(accessToken);
        }
        const newToken = await refreshPromise;
        isRefreshing = false;
        refreshPromise = null;

        if (newToken) {
          config.headers.Authorization = `Bearer ${newToken}`;
        }
      } else {
        config.headers.Authorization = `Bearer ${accessToken}`;
      }
    }

    return config;
  },
  (error) => Promise.reject(error)
);

// 응답 인터셉터: 서버에서 401 반환 시 refresh 시도 (Redis에서 삭제된 경우 등 대비)
axiosInstance.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      const accessToken = localStorage.getItem('accessToken');
      if (accessToken) {
        const newToken = await refreshAccessToken(accessToken);
        if (newToken) {
          originalRequest.headers.Authorization = `Bearer ${newToken}`;
          return axiosInstance(originalRequest);
        }
      }
    }

    return Promise.reject(error);
  }
);

export default axiosInstance;
