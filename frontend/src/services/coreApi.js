import axios from 'axios';
import { getAccessToken, setAccessToken, clearAccessToken } from '../utils/authUtils';
import { coordinateRefresh } from './authApi';

const coreApi = axios.create({
  baseURL: import.meta.env.VITE_CORE_API_URL || 'http://localhost:8082',
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

let onSessionExpiredCallback = null;
let onSessionRefreshedCallback = null;

export function configureCoreAuthCallbacks({ onRefreshed, onExpired }) {
  onSessionRefreshedCallback = onRefreshed || null;
  onSessionExpiredCallback = onExpired || null;
}

coreApi.interceptors.request.use((config) => {
  const token = getAccessToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

coreApi.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error?.config;
    const status = error?.response?.status;

    if (status === 401 && originalRequest && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        const refreshed = await coordinateRefresh();
        setAccessToken(refreshed.accessToken);
        if (onSessionRefreshedCallback) {
          onSessionRefreshedCallback(refreshed.accessToken, refreshed.user);
        }
        originalRequest.headers.Authorization = `Bearer ${refreshed.accessToken}`;
        return coreApi(originalRequest);
      } catch (refreshError) {
        clearAccessToken();
        if (onSessionExpiredCallback) {
          onSessionExpiredCallback();
        }
        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }
);

export default coreApi;
