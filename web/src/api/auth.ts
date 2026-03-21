import { post } from './request';
import { LoginReq, LoginDTO } from '@/types';

// 用户登录
export function login(data: LoginReq): Promise<LoginDTO> {
  return post<LoginDTO>('/auth/login', data);
}

// 用户登出
export function logout(): Promise<null> {
  return post<null>('/auth/logout');
}
