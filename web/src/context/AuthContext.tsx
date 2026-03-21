import { createContext, useContext, useState, useEffect, ReactNode } from 'react';
import { UserInfo, LoginReq, LoginDTO } from '@/types';
import { login as loginApi } from '@/api/auth';

interface AuthContextType {
  user: UserInfo | null;
  isAuthenticated: boolean;
  login: (data: LoginReq) => Promise<void>;
  logout: () => void;
  loading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserInfo | null>(null);
  const [loading, setLoading] = useState(true);

  // 初始化时从 localStorage 读取用户信息
  useEffect(() => {
    const storedUser = localStorage.getItem('userInfo');
    const storedToken = localStorage.getItem('token');
    if (storedUser && storedToken) {
      try {
        setUser(JSON.parse(storedUser));
      } catch {
        localStorage.removeItem('userInfo');
        localStorage.removeItem('token');
      }
    }
    setLoading(false);
  }, []);

  const login = async (data: LoginReq) => {
    const res: LoginDTO = await loginApi(data);
    const userInfo: UserInfo = {
      userId: res.userId,
      username: res.username,
      token: res.token,
    };
    setUser(userInfo);
    localStorage.setItem('token', res.token);
    localStorage.setItem('userInfo', JSON.stringify(userInfo));
  };

  const logout = () => {
    setUser(null);
    localStorage.removeItem('token');
    localStorage.removeItem('userInfo');
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: !!user,
        login,
        logout,
        loading,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
