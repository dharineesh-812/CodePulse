import axios from 'axios';

const coreApi = axios.create({
  baseURL: import.meta.env.VITE_CORE_API_URL || 'http://localhost:8082',
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

export function attachAccessToken(getToken) {
  return coreApi.interceptors.request.use((config) => {
    const token = getToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  });
}

export default coreApi;
