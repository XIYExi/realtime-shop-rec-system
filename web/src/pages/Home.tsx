import { useEffect, useState, useCallback } from 'react';
import { MainLayout } from '@/components/layout/MainLayout';
import { RecSection } from '@/components/rec/RecSection';
import { WaterfallGrid } from '@/components/rec/WaterfallGrid';
import { MoreCard } from '@/components/product/MoreCard';
import { ProductDTO } from '@/types';
import { getStreamRec, getHotRec, getTopRatedRec, getProducts } from '@/api/rec';
import { useAuth } from '@/context/AuthContext';
import { useNotifications } from '@/context/NotificationContext';
import { setNotificationHandler } from '@/api/request';
import { Zap, TrendingUp, Sparkles, Star, Flame } from 'lucide-react';

export function Home() {
  const { user } = useAuth();
  const { addNotification } = useNotifications();
  const [streamProducts, setStreamProducts] = useState<ProductDTO[]>([]);
  const [hotProducts, setHotProducts] = useState<ProductDTO[]>([]);
  const [topRatedProducts, setTopRatedProducts] = useState<ProductDTO[]>([]);
  const [loading, setLoading] = useState(true);

  // 设置全局通知处理器
  useEffect(() => {
    setNotificationHandler((message, type) => {
      addNotification({
        type,
        message,
        duration: type === 'error' ? 5000 : 3000
      });
    });
  }, [addNotification]);

  useEffect(() => {
    const fetchData = async () => {
      setLoading(true);
      try {
        // 并行获取所有数据以提高性能
        const [streamData, hotData, topRatedData] = await Promise.all([
          user?.userId ? getStreamRec(user.userId) : Promise.resolve([]),
          getHotRec(),
          getTopRatedRec(1, 10)
        ]);

        setStreamProducts(streamData);
        setHotProducts(hotData);
        setTopRatedProducts(topRatedData);
      } catch (error) {
        console.error('Failed to fetch recommendations:', error);
      } finally {
        setLoading(false);
      }
    };

    fetchData();
  }, [user?.userId]);

  // 为瀑布流提供数据获取函数 - 使用useCallback确保函数引用稳定
  const fetchRecommendations = useCallback(async (page: number, size: number) => {
    console.log(`[Home] 获取推荐数据: page=${page}, size=${size}, userId=${user?.userId}`);
    if (user?.userId) {
      if (page === 1) {
        // 第一页取流推荐
        const streamProducts = await getStreamRec(user.userId);
        console.log(`[Home] 获取到 ${streamProducts.length} 个流推荐商品`);
        if (streamProducts.length >= size) {
           return streamProducts.slice(0, size);
        } else {
           return streamProducts;
        }
      } else {
        // 第二页及以后，拉取更多热门商品作为补充，实现无上限滚动
        const products = await getProducts(page, size); // 或者使用 getMoreHotRec
        console.log(`[Home] 获取到 ${products.length} 个补充推荐商品`);
        return products;
      }
    }
    // 未登录情况默认返回热门商品
    const products = await getProducts(page, size);
    console.log(`[Home] 获取到 ${products.length} 个热门商品`);
    return products;
  }, [user?.userId]);

  return (
    <MainLayout>
      {/* Hero Section */}
      <section className="relative bg-gradient-to-br from-gray-900 via-gray-800 to-gray-900 text-white overflow-hidden">
        <div className="absolute inset-0 bg-[url('https://images.unsplash.com/photo-1607082348824-0a96f2a4b9da?w=1920&q=80')] bg-cover bg-center opacity-10" />
        <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-24 md:py-32">
          <div className="max-w-2xl">
            <div className="inline-flex items-center gap-2 px-4 py-2 rounded-full bg-white/10 backdrop-blur-sm mb-6">
              <Sparkles className="w-4 h-4 text-yellow-400" />
              <span className="text-sm font-medium">AI 驱动的智能推荐</span>
            </div>
            <h1 className="text-4xl md:text-6xl font-bold mb-6 leading-tight">
              发现适合您的
              <span className="block bg-gradient-to-r from-blue-400 to-purple-400 bg-clip-text text-transparent">
                完美商品
              </span>
            </h1>
            <p className="text-lg md:text-xl text-gray-300 mb-8">
              基于 Spark 实时计算和机器学习算法，为您精准推荐最感兴趣的 Amazon 商品
            </p>
            <div className="flex flex-wrap gap-4">
              <div className="flex items-center gap-2 text-sm text-gray-400">
                <Zap className="w-5 h-5 text-yellow-400" />
                <span>实时流推荐</span>
              </div>
              <div className="flex items-center gap-2 text-sm text-gray-400">
                <TrendingUp className="w-5 h-5 text-green-400" />
                <span>智能算法</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 第一行：热门商品 */}
      <RecSection
        title="🔥 热门商品"
        description="全站最受欢迎的商品，基于总评论数排序"
        products={[...hotProducts.slice(0, 9), { 
          id: -1, 
          productId: 'more-hot', 
          productTitle: '查看更多热门商品', 
          productRating: 0, 
          totalReviews: 0, 
          purchasedLastMonth: 0, 
          discountedPrice: 0, 
          originalPrice: 0, 
          bestSeller: false, 
          sponsored: false, 
          hasCoupon: false, 
          productImageUrl: '', 
          productCategory: '', 
          discountPercentage: 0, 
          views: 0, 
          status: 1 
        }]}
        loading={loading}
        className="bg-white"
      />

      {/* 第二行：好评商品 */}
      <RecSection
        title="⭐ 好评商品"
        description="用户评分最高的商品推荐"
        products={[...topRatedProducts.slice(0, 9), { 
          id: -2, 
          productId: 'more-rated', 
          productTitle: '查看更多好评商品', 
          productRating: 0, 
          totalReviews: 0, 
          purchasedLastMonth: 0, 
          discountedPrice: 0, 
          originalPrice: 0, 
          bestSeller: false, 
          sponsored: false, 
          hasCoupon: false, 
          productImageUrl: '', 
          productCategory: '', 
          discountPercentage: 0, 
          views: 0, 
          status: 1 
        }]}
        loading={loading}
        className="bg-gray-50"
      />

      {/* 第三行：为我推荐 - 瀑布流 */}
      <section className="py-8 bg-white">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="mb-6">
            <h2 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
              <Zap className="w-6 h-6 text-blue-500" />
              为你推荐
            </h2>
            <p className="mt-1 text-sm text-gray-500">
              基于你的兴趣和行为，使用AI算法为你精心挑选的商品
            </p>
          </div>
          <WaterfallGrid 
            fetchFunction={fetchRecommendations}
            className="rounded-2xl border border-gray-200"
          />
        </div>
      </section>

      {/* Features Section */}
      <section className="py-16 bg-white">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="text-center mb-12">
            <h2 className="text-3xl font-bold text-gray-900 mb-4">推荐算法</h2>
            <p className="text-gray-600">多种算法协同工作，为您提供最佳推荐体验</p>
          </div>
          <div className="grid md:grid-cols-3 gap-8">
            <div className="p-6 rounded-2xl bg-gradient-to-br from-blue-50 to-blue-100/50 border border-blue-100">
              <div className="w-12 h-12 rounded-xl bg-blue-500 flex items-center justify-center mb-4">
                <Zap className="w-6 h-6 text-white" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900 mb-2">实时流推荐</h3>
              <p className="text-sm text-gray-600">
                Spark Streaming 消费 Kafka 用户行为数据，实时更新用户兴趣模型
              </p>
            </div>
            <div className="p-6 rounded-2xl bg-gradient-to-br from-purple-50 to-purple-100/50 border border-purple-100">
              <div className="w-12 h-12 rounded-xl bg-purple-500 flex items-center justify-center mb-4">
                <Sparkles className="w-6 h-6 text-white" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900 mb-2">内容推荐</h3>
              <p className="text-sm text-gray-600">
                基于商品 TF-IDF 特征计算内容相似度，推荐相关商品
              </p>
            </div>
            <div className="p-6 rounded-2xl bg-gradient-to-br from-orange-50 to-orange-100/50 border border-orange-100">
              <div className="w-12 h-12 rounded-xl bg-orange-500 flex items-center justify-center mb-4">
                <TrendingUp className="w-6 h-6 text-white" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900 mb-2">热门推荐</h3>
              <p className="text-sm text-gray-600">
                基于销量、评分、评论数综合计算热度，适合冷启动场景
              </p>
            </div>
          </div>
        </div>
      </section>
    </MainLayout>
  );
}
