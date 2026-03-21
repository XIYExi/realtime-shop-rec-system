import { createContext, useContext, useState, useEffect, ReactNode } from 'react';
import { RecAlgorithm, RecPreference } from '@/types';

const REC_PREFERENCES: RecPreference[] = [
  {
    algorithm: 'stream',
    description: '实时流推荐 - 基于您的实时行为动态调整推荐结果',
  },
  {
    algorithm: 'content',
    description: '内容推荐 - 基于商品内容相似度为您推荐相关商品',
  },
  {
    algorithm: 'hot',
    description: '热门推荐 - 基于全站热度为您推荐最受欢迎的商品',
  },
];

interface RecContextType {
  preference: RecAlgorithm;
  setPreference: (algo: RecAlgorithm) => void;
  preferences: RecPreference[];
  getPreferenceDescription: (algo: RecAlgorithm) => string;
}

const RecContext = createContext<RecContextType | undefined>(undefined);

const STORAGE_KEY = 'rec_preference';

export function RecProvider({ children }: { children: ReactNode }) {
  const [preference, setPreferenceState] = useState<RecAlgorithm>('stream');

  // 初始化时从 localStorage 读取偏好设置
  useEffect(() => {
    const stored = localStorage.getItem(STORAGE_KEY);
    if (stored && ['stream', 'content', 'hot'].includes(stored)) {
      setPreferenceState(stored as RecAlgorithm);
    }
  }, []);

  const setPreference = (algo: RecAlgorithm) => {
    setPreferenceState(algo);
    localStorage.setItem(STORAGE_KEY, algo);
  };

  const getPreferenceDescription = (algo: RecAlgorithm): string => {
    return REC_PREFERENCES.find((p) => p.algorithm === algo)?.description || '';
  };

  return (
    <RecContext.Provider
      value={{
        preference,
        setPreference,
        preferences: REC_PREFERENCES,
        getPreferenceDescription,
      }}
    >
      {children}
    </RecContext.Provider>
  );
}

export function useRec() {
  const context = useContext(RecContext);
  if (context === undefined) {
    throw new Error('useRec must be used within a RecProvider');
  }
  return context;
}
