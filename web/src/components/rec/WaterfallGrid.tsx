import { useState, useEffect, useRef, useCallback } from 'react';
import { ProductCard } from '@/components/product/ProductCard';
import { ProductCardSkeleton } from '@/components/product/ProductCardSkeleton';
import { ProductDTO } from '@/types';

interface WaterfallGridProps {
  fetchFunction: (page: number, size: number) => Promise<ProductDTO[]>;
  className?: string;
  initialPageSize?: number;
  loadMoreThreshold?: number; // Not heavily used anymore, replaced by IntersectionObserver margin
}

export function WaterfallGrid({
  fetchFunction,
  className = '',
  initialPageSize = 20,
}: WaterfallGridProps) {
  const [products, setProducts] = useState<ProductDTO[]>([]);
  const [loading, setLoading] = useState(false);
  const [hasMore, setHasMore] = useState(true);
  const [page, setPage] = useState(1);
  const [isLoadingMore, setIsLoadingMore] = useState(false);
  
  const observerTarget = useRef<HTMLDivElement>(null);
  const hasInitialized = useRef(false);
  const lastLoadTime = useRef(0);

  // 加载数据函数
  const loadData = useCallback(async (pageNum: number, append = false) => {
    const now = Date.now();
    if (loading || isLoadingMore) return;
    if (now - lastLoadTime.current < 500) return;
    
    lastLoadTime.current = now;
    const setLoadingState = append ? setIsLoadingMore : setLoading;
    setLoadingState(true);
    
    try {
      const newProducts = await fetchFunction(pageNum, initialPageSize);
      
      if (append) {
        setProducts(prev => {
          const existingIds = new Set(prev.map(p => p.productId));
          const uniqueNewProducts = newProducts.filter(p => !existingIds.has(p.productId));
          return [...prev, ...uniqueNewProducts];
        });
      } else {
        setProducts(newProducts);
      }
      
      const hasMoreData = newProducts.length > 0;
      setHasMore(hasMoreData);
      setPage(pageNum);
    } catch (error) {
      console.error('[WaterfallGrid] 加载数据失败:', error);
      setHasMore(false);
    } finally {
      setLoadingState(false);
    }
  }, [fetchFunction, initialPageSize, loading, isLoadingMore]);

  useEffect(() => {
    if (hasInitialized.current) return;
    hasInitialized.current = true;
    loadData(1, false);
  }, []);

  // 使用 IntersectionObserver 监听底部元素
  useEffect(() => {
    const target = observerTarget.current;
    if (!target) return;

    const observer = new IntersectionObserver(
      entries => {
        if (entries[0].isIntersecting && hasMore && !loading && !isLoadingMore && products.length > 0) {
          loadData(page + 1, true);
        }
      },
      { rootMargin: '400px' }
    );

    observer.observe(target);
    return () => observer.disconnect();
  }, [hasMore, loading, isLoadingMore, products.length, page, loadData]);

  // 骨架屏渲染逻辑
  const renderSkeletons = () => {
    if (!loading && !isLoadingMore) return null;
    
    const skeletonCount = products.length === 0 ? 10 : 5;
    return Array.from({ length: skeletonCount }).map((_, i) => (
      <ProductCardSkeleton key={`skeleton-${i}`} />
    ));
  };

  return (
    <div className={`w-full ${className}`}>
      <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
        {products.map((product, index) => (
          <ProductCard 
            key={product.id || `prod-${index}`} 
            product={product} 
            className="h-full" 
          />
        ))}
        {renderSkeletons()}
      </div>
      
      {/* 底部监听目标 */}
      <div ref={observerTarget} className="h-4 w-full mt-4" />
      
      {!hasMore && products.length > 0 && (
        <div className="py-8 text-center text-gray-500 w-full">
          已经到底啦，没有更多商品了~
        </div>
      )}
    </div>
  );
}