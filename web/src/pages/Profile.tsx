import { MainLayout } from '@/components/layout/MainLayout';
import { useAuth } from '@/context/AuthContext';
import { useRec } from '@/context/RecContext';
import { triggerComputeAll, triggerComputeALS, triggerComputeContent, sparkHealth } from '@/api/rec';
import { User, Settings, Zap, Sparkles, TrendingUp, Check, Cpu, Play, Activity } from 'lucide-react';
import { RecAlgorithm } from '@/types';
import { useState, useEffect } from 'react';

const ALGORITHM_ICONS: Record<RecAlgorithm, React.ReactNode> = {
  stream: <Zap className="w-5 h-5" />,
  content: <Sparkles className="w-5 h-5" />,
  hot: <TrendingUp className="w-5 h-5" />,
};

const ALGORITHM_TITLES: Record<RecAlgorithm, string> = {
  stream: '实时流推荐',
  content: '内容推荐',
  hot: '热门推荐',
};

export function Profile() {
  const { user } = useAuth();
  const { preference, setPreference, preferences, getPreferenceDescription } = useRec();
  const [sparkStatus, setSparkStatus] = useState<string>('checking');
  const [computing, setComputing] = useState(false);
  const [computeResult, setComputeResult] = useState<any>(null);

  // 检查Spark服务状态
  useEffect(() => {
    checkSparkHealth();
  }, []);

  const checkSparkHealth = async () => {
    try {
      await sparkHealth();
      setSparkStatus('online');
    } catch {
      setSparkStatus('offline');
    }
  };

  const handleCompute = async (type: 'all' | 'als' | 'content') => {
    setComputing(true);
    setComputeResult(null);
    try {
      let result;
      switch (type) {
        case 'all':
          result = await triggerComputeAll();
          break;
        case 'als':
          result = await triggerComputeALS();
          break;
        case 'content':
          result = await triggerComputeContent();
          break;
      }
      setComputeResult(result);
    } catch (error: any) {
      setComputeResult({ success: false, message: error.message || '计算失败' });
    } finally {
      setComputing(false);
    }
  };

  return (
    <MainLayout>
      <div className="min-h-screen bg-gray-50 py-8">
        <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8">
          {/* Header */}
          <div className="mb-8">
            <h1 className="text-3xl font-bold text-gray-900">个人中心</h1>
            <p className="mt-2 text-gray-600">管理您的账户和推荐偏好设置</p>
          </div>

          <div className="grid md:grid-cols-3 gap-6">
            {/* User Info Card */}
            <div className="md:col-span-1">
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">
                <div className="flex flex-col items-center">
                  <div className="w-20 h-20 rounded-full bg-gradient-to-br from-blue-500 to-purple-500 flex items-center justify-center mb-4">
                    <User className="w-10 h-10 text-white" />
                  </div>
                  <h2 className="text-xl font-semibold text-gray-900">
                    {user?.username}
                  </h2>
                  <p className="text-sm text-gray-500 mt-1">用户 ID: {user?.userId}</p>
                </div>

                <div className="mt-6 pt-6 border-t border-gray-100">
                  <div className="flex items-center justify-between text-sm">
                    <span className="text-gray-500">当前算法</span>
                    <span className="font-medium text-gray-900">
                      {ALGORITHM_TITLES[preference]}
                    </span>
                  </div>
                </div>
              </div>
            </div>

            {/* Settings */}
            <div className="md:col-span-2 space-y-6">
              {/* Algorithm Preference */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">
                <div className="flex items-center gap-3 mb-6">
                  <div className="p-2 rounded-lg bg-blue-50">
                    <Settings className="w-5 h-5 text-blue-600" />
                  </div>
                  <div>
                    <h3 className="text-lg font-semibold text-gray-900">
                      推荐算法偏好
                    </h3>
                    <p className="text-sm text-gray-500">
                      选择您偏好的推荐算法，系统将优先使用该算法为您推荐商品
                    </p>
                  </div>
                </div>

                <div className="space-y-3">
                  {preferences.map((pref) => (
                    <button
                      key={pref.algorithm}
                      onClick={() => setPreference(pref.algorithm)}
                      className={`w-full p-4 rounded-xl border-2 transition-all text-left ${
                        preference === pref.algorithm
                          ? 'border-blue-500 bg-blue-50/50'
                          : 'border-gray-100 hover:border-gray-200'
                      }`}
                    >
                      <div className="flex items-start gap-4">
                        <div
                          className={`p-2 rounded-lg ${
                            preference === pref.algorithm
                              ? 'bg-blue-500 text-white'
                              : 'bg-gray-100 text-gray-600'
                          }`}
                        >
                          {ALGORITHM_ICONS[pref.algorithm]}
                        </div>
                        <div className="flex-1">
                          <div className="flex items-center justify-between">
                            <h4 className="font-medium text-gray-900">
                              {ALGORITHM_TITLES[pref.algorithm]}
                            </h4>
                            {preference === pref.algorithm && (
                              <Check className="w-5 h-5 text-blue-500" />
                            )}
                          </div>
                          <p className="text-sm text-gray-500 mt-1">
                            {pref.description}
                          </p>
                        </div>
                      </div>
                    </button>
                  ))}
                </div>
              </div>

              {/* Algorithm Info */}
              <div className="bg-gradient-to-br from-blue-50 to-purple-50 rounded-2xl border border-blue-100 p-6">
                <h4 className="font-medium text-gray-900 mb-2">当前算法说明</h4>
                <p className="text-sm text-gray-600">
                  {getPreferenceDescription(preference)}
                </p>
                <div className="mt-4 p-3 bg-white/50 rounded-lg">
                  <p className="text-xs text-gray-500">
                    提示：首页始终显示实时流推荐作为主推荐区域，您选择的偏好算法将影响其他推荐场景的排序优先级。
                  </p>
                </div>
              </div>

              {/* Spark Admin Panel - Only for admin users */}
              {user?.role === 'admin' && (
                <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">
                  <div className="flex items-center gap-3 mb-6">
                    <div className="p-2 rounded-lg bg-purple-50">
                      <Cpu className="w-5 h-5 text-purple-600" />
                    </div>
                    <div className="flex-1">
                      <h3 className="text-lg font-semibold text-gray-900">
                        Spark 推荐计算管理
                      </h3>
                      <p className="text-sm text-gray-500">
                        触发离线推荐算法计算，更新推荐数据
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <Activity className={`w-4 h-4 ${sparkStatus === 'online' ? 'text-green-500' : 'text-red-500'}`} />
                      <span className={`text-xs ${sparkStatus === 'online' ? 'text-green-600' : 'text-red-600'}`}>
                        {sparkStatus === 'online' ? '服务在线' : sparkStatus === 'checking' ? '检查中...' : '服务离线'}
                      </span>
                    </div>
                  </div>

                  <div className="grid grid-cols-3 gap-3 mb-4">
                    <button
                      onClick={() => handleCompute('all')}
                      disabled={computing || sparkStatus !== 'online'}
                      className="flex items-center justify-center gap-2 p-3 bg-gradient-to-r from-blue-500 to-purple-500 text-white rounded-xl font-medium hover:opacity-90 disabled:opacity-50 disabled:cursor-not-allowed transition-opacity"
                    >
                      <Play className="w-4 h-4" />
                      {computing ? '计算中...' : '完整计算'}
                    </button>
                    <button
                      onClick={() => handleCompute('als')}
                      disabled={computing || sparkStatus !== 'online'}
                      className="flex items-center justify-center gap-2 p-3 bg-blue-500 text-white rounded-xl font-medium hover:bg-blue-600 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
                    >
                      <Zap className="w-4 h-4" />
                      {computing ? '计算中...' : 'ALS计算'}
                    </button>
                    <button
                      onClick={() => handleCompute('content')}
                      disabled={computing || sparkStatus !== 'online'}
                      className="flex items-center justify-center gap-2 p-3 bg-purple-500 text-white rounded-xl font-medium hover:bg-purple-600 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
                    >
                      <Sparkles className="w-4 h-4" />
                      {computing ? '计算中...' : '内容计算'}
                    </button>
                  </div>

                  {computeResult && (
                    <div className={`p-4 rounded-xl ${computeResult.success ? 'bg-green-50 border border-green-100' : 'bg-red-50 border border-red-100'}`}>
                      <div className="flex items-center gap-2 mb-2">
                        {computeResult.success ? (
                          <Check className="w-5 h-5 text-green-500" />
                        ) : (
                          <span className="text-red-500">✕</span>
                        )}
                        <span className={`font-medium ${computeResult.success ? 'text-green-700' : 'text-red-700'}`}>
                          {computeResult.message}
                        </span>
                      </div>
                      {computeResult.success && (
                        <div className="text-sm text-gray-600 space-y-1">
                          {computeResult.userRecCount !== undefined && computeResult.userRecCount > 0 && (
                            <p>用户推荐: {computeResult.userRecCount} 条</p>
                          )}
                          {computeResult.productRecCount !== undefined && computeResult.productRecCount > 0 && (
                            <p>商品相似度: {computeResult.productRecCount} 条</p>
                          )}
                          {computeResult.contentRecCount !== undefined && computeResult.contentRecCount > 0 && (
                            <p>内容推荐: {computeResult.contentRecCount} 条</p>
                          )}
                          <p>耗时: {computeResult.costTime}ms</p>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              )}

              {/* Stats */}
              <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6">
                <h3 className="text-lg font-semibold text-gray-900 mb-4">推荐统计</h3>
                <div className="grid grid-cols-3 gap-4">
                  <div className="text-center p-4 bg-gray-50 rounded-xl">
                    <div className="text-2xl font-bold text-gray-900">实时</div>
                    <div className="text-xs text-gray-500 mt-1">Spark Streaming</div>
                  </div>
                  <div className="text-center p-4 bg-gray-50 rounded-xl">
                    <div className="text-2xl font-bold text-gray-900">内容</div>
                    <div className="text-xs text-gray-500 mt-1">TF-IDF 相似度</div>
                  </div>
                  <div className="text-center p-4 bg-gray-50 rounded-xl">
                    <div className="text-2xl font-bold text-gray-900">热门</div>
                    <div className="text-xs text-gray-500 mt-1">综合热度</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </MainLayout>
  );
}
