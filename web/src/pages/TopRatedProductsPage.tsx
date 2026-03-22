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
      <div className="bg-white/80 backdrop-blur-md border-b border-gray-100 sticky top-14 z-40">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center py-6">
            <button
              onClick={() => navigate(-1)}
              className="flex items-center gap-1 text-gray-900 hover:opacity-70 transition-opacity mr-6"
            >
              <ChevronLeft className="w-5 h-5" />
              <span className="font-medium">返回</span>
            </button>
            <div className="flex items-center gap-3">
              <div>
                <h1 className="text-3xl font-semibold text-gray-900 tracking-tight">好评商品</h1>
                <p className="text-sm text-gray-500 mt-1">用户评分最高的精选商品</p>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Content */}
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 w-full">
        <WaterfallGrid 
          fetchFunction={fetchTopRatedProducts}
          initialPageSize={20}
        />
      </div>
    </MainLayout>
  );
}