import { MainLayout } from '@/components/layout/MainLayout';
import { useAuth } from '@/context/AuthContext';
import { useRec } from '@/context/RecContext';
import { User, Settings, Zap, Sparkles, TrendingUp, Check } from 'lucide-react';
import { RecAlgorithm } from '@/types';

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
