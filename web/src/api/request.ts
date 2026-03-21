import axios, { AxiosInstance, AxiosRequestConfig, AxiosResponse } from 'axios';
import { ApiResponse } from '@/types';

// 简单的通知函数，可以在后续替换为完整的通知系统
let notificationCallback: ((message: string, type: 'success' | 'error' | 'warning' | 'info') => void) | null = null;

export function setNotificationHandler(callback: (message: string, type: 'success' | 'error' | 'warning' | 'info') => void) {
  notificationCallback = callback;
}

// 创建 axios 实例
const request: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 响应拦截器
request.interceptors.response.use(
  (response: AxiosResponse<ApiResponse<unknown>>) => {
    const { data } = response;
    if (data.code !== 200) {
      // 业务错误
      const errorMsg = data.msg || '请求失败';
      if (notificationCallback) {
        notificationCallback(errorMsg, 'error');
      }
      if (data.code === 401) {
        // 未授权，清除 token 并跳转登录
        localStorage.removeItem('token');
        localStorage.removeItem('userInfo');
        window.location.href = '/login';
      }
      return Promise.reject(new Error(errorMsg));
    }
    return response;
  },
  (error) => {
    // HTTP 错误
    let errorMsg = '网络请求失败';
    if (error.response) {
      // 服务器响应了错误状态码
      switch (error.response.status) {
        case 401:
          localStorage.removeItem('token');
          localStorage.removeItem('userInfo');
          window.location.href = '/login';
          errorMsg = '登录已过期，请重新登录';
          break;
        case 403:
          errorMsg = '权限不足';
          break;
        case 404:
          errorMsg = '请求的资源不存在';
          break;
        case 500:
          errorMsg = '服务器内部错误';
          break;
        default:
          errorMsg = `请求失败 (${error.response.status})`;
      }
    } else if (error.request) {
      // 请求发出但没有收到响应
      errorMsg = '网络连接超时，请检查网络设置';
    }
    
    if (notificationCallback) {
      notificationCallback(errorMsg, 'error');
    }
    
    return Promise.reject(error);
  }
);

// 封装 GET 请求
export function get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return request.get<ApiResponse<T>>(url, config).then((res) => res.data.data);
}

// 封装 POST 请求
export function post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return request.post<ApiResponse<T>>(url, data, config).then((res) => res.data.data);
}

// 封装 PUT 请求
export function put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return request.put<ApiResponse<T>>(url, data, config).then((res) => res.data.data);
}

// 封装 DELETE 请求
export function del<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return request.delete<ApiResponse<T>>(url, config).then((res) => res.data.data);
}

export default request;
