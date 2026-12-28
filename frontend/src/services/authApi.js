import axios from 'axios';
import { getAccessToken, readCookie } from '../utils/authUtils';

const authApi = axios.create({
  baseURL: import.meta.env.VITE_AUTH_API_URL || 'http://localhost:8081',
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 10000,
});

authApi.interceptors.request.use((config) => {
  const token = getAccessToken();
  if (token && !config.skipAuthHeader) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  const method = (config.method || 'get').toLowerCase();
  if (method === 'post' && (config.url?.includes('/refresh') || config.url?.includes('/logout'))) {
    const xsrf = readCookie('XSRF-TOKEN');
    if (xsrf) {
      config.headers['X-XSRF-TOKEN'] = xsrf;
    }
  }
  return config;
});

let inFlightRefresh = null;

export function coordinateRefresh() {
  if (!inFlightRefresh) {
    inFlightRefresh = authApi
      .post('/api/auth/refresh', null, { skipAuthHeader: true })
      .then((res) => res.data)
      .finally(() => {
        inFlightRefresh = null;
      });
  }
  return inFlightRefresh;
}

export default authApi;
