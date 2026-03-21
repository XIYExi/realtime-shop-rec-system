import { useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { MainLayout } from '@/components/layout/MainLayout';
import { WaterfallGrid } from '@/components/rec/WaterfallGrid';
import { getMoreTopRatedRec } from '@/api/rec';
import { ChevronLeft, Star } from 'lucide-react';

export function TopRatedProductsPage() {
  const navigate = useNavigate();

  // 使用useCallback确保函数引用稳定，避免瀑布流组件重复初始化
  const fetchTopRatedProducts = useCallback(async (page: number, size: number) => {
    const maxItems = 100;
    // 如果已经超过或等于最大数量，则直接返回空数组
    if ((page - 1) * size >= maxItems) {
      return [];
    }

    console.log(`[TopRatedProductsPage] 获取好评商品: page=${page}, size=${size}`);
    const products = await getMoreTopRatedRec(page, size);
    console.log(`[TopRatedProductsPage] 获取到 ${products.length} 个商品`);
    
    // 如果加上这一页的数据超过了最大数量，截断多余的部分
    const currentTotal = (page - 1) * size;
    if (currentTotal + products.length > maxItems) {
      return products.slice(0, maxItems - currentTotal);
    }

    return products;
  }, []);

  return (
    <MainLayout>
      {/* Header */}
      <div className="bg-white border-b border-gray-200 sticky top-0 z-10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center py-4">
            <button
              onClick={() => navigate(-1)}
              className="flex items-center gap-2 text-gray-600 hover:text-gray-900 transition-colors mr-4"
            >
              <ChevronLeft className="w-5 h-5" />
              返回
            </button>
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-full bg-gradient-to-br from-yellow-400 to-orange-500 flex items-center justify-center">
                <Star className="w-5 h-5 text-white fill-current" />
              </div>
              <div>
                <h1 className="text-xl font-bold text-gray-900">好评商品</h1>
                <p className="text-sm text-gray-500">用户评分最高的精选商品</p>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Content */}
      <div className="flex-1">
        <WaterfallGrid 
          fetchFunction={fetchTopRatedProducts}
          className="h-full"
          initialPageSize={20}
        />
      </div>
    </MainLayout>
  );
}