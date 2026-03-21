import { useState, useEffect, useRef, useCallback, useMemo } from 'react';
import { ProductCard } from '@/components/product/ProductCard';
import { ProductCardSkeleton } from '@/components/product/ProductCardSkeleton';
import { ProductDTO } from '@/types';

interface WaterfallGridProps {
  fetchFunction: (page: number, size: number) => Promise<ProductDTO[]>;
  className?: string;
  initialPageSize?: number;
  loadMoreThreshold?: number; // 距离底部多少像素时触发加载
}

export function WaterfallGrid({
  fetchFunction,
  className = '',
  initialPageSize = 20,
  loadMoreThreshold = 300,
}: WaterfallGridProps) {
  const [products, setProducts] = useState<ProductDTO[]>([]);
  const [loading, setLoading] = useState(false);
  const [hasMore, setHasMore] = useState(true);
  const [page, setPage] = useState(1);
  const [isLoadingMore, setIsLoadingMore] = useState(false);
  
  // 虚拟列表相关状态
  const [scrollTop, setScrollTop] = useState(0);
  const [containerHeight, setContainerHeight] = useState(800);
  const [containerWidth, setContainerWidth] = useState(1000);
  
  const containerRef = useRef<HTMLDivElement>(null);
  const hasInitialized = useRef(false);
  const lastLoadTime = useRef(0);

  // 根据容器宽度计算列数
  const cols = useMemo(() => {
    if (containerWidth < 768) return 2; // md
    if (containerWidth < 1024) return 3; // lg
    if (containerWidth < 1280) return 4; // xl
    return 5;
  }, [containerWidth]);

  // 预估卡片高度和间距
  const GAP = 16;
  
  // 动态计算行高，因为图片是aspect-square，高度随宽度变化
  const ROW_HEIGHT = useMemo(() => {
    if (!containerWidth) return 380;
    const itemWidth = (containerWidth - (cols - 1) * GAP) / cols;
    // 图片高度(同宽度) + 底部内容预估高度(约165px)
    return itemWidth + 165;
  }, [containerWidth, cols]);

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

  // 监听容器大小变化
  useEffect(() => {
    if (!containerRef.current) return;
    
    const resizeObserver = new ResizeObserver((entries) => {
      for (let entry of entries) {
        setContainerWidth(entry.contentRect.width);
        setContainerHeight(entry.contentRect.height);
      }
    });
    
    resizeObserver.observe(containerRef.current);
    return () => resizeObserver.disconnect();
  }, []);

  // 处理滚动和无限加载
  const handleScroll = useCallback((e: React.UIEvent<HTMLDivElement>) => {
    const target = e.currentTarget;
    setScrollTop(target.scrollTop);

    const distanceToBottom = target.scrollHeight - target.scrollTop - target.clientHeight;
    
    if (distanceToBottom <= loadMoreThreshold && hasMore && !loading && !isLoadingMore && products.length > 0) {
      loadData(page + 1, true);
    }
  }, [hasMore, loading, isLoadingMore, products.length, page, loadMoreThreshold, loadData]);

  // 计算虚拟列表的渲染范围
  const totalRows = Math.ceil(products.length / cols);
  const totalHeight = totalRows * (ROW_HEIGHT + GAP);
  
  // 多渲染上下各2行以防滚动白屏
  const startRow = Math.max(0, Math.floor(scrollTop / (ROW_HEIGHT + GAP)) - 2);
  const endRow = Math.min(totalRows - 1, Math.ceil((scrollTop + containerHeight) / (ROW_HEIGHT + GAP)) + 2);
  
  const startIndex = startRow * cols;
  const endIndex = Math.min(products.length - 1, (endRow + 1) * cols - 1);

  const visibleProducts = products.slice(startIndex, endIndex + 1);

  // 骨架屏渲染逻辑
  const renderSkeletons = () => {
    if (!loading && !isLoadingMore) return null;
    
    // 如果是首次加载，显示一整屏骨架；如果是加载更多，显示一行骨架
    const skeletonCount = products.length === 0 ? cols * 3 : cols;
    const skeletons = [];
    
    const baseIndex = products.length;
    for (let i = 0; i < skeletonCount; i++) {
      const idx = baseIndex + i;
      const row = Math.floor(idx / cols);
      const col = idx % cols;
      
      skeletons.push(
        <div
          key={`skeleton-${idx}`}
          style={{
            position: 'absolute',
            top: row * (ROW_HEIGHT + GAP),
            left: `calc(${col} * (100% - ${(cols - 1) * GAP}px) / ${cols} + ${col * GAP}px)`,
            width: `calc((100% - ${(cols - 1) * GAP}px) / ${cols})`,
            height: ROW_HEIGHT,
          }}
        >
          <ProductCardSkeleton />
        </div>
      );
    }
    return skeletons;
  };

  return (
    <div 
      ref={containerRef}
      onScroll={handleScroll}
      className={`overflow-y-auto overflow-x-hidden relative ${className}`}
      style={{ height: 'calc(100vh - 200px)' }}
    >
      <div style={{ height: totalHeight + (isLoadingMore ? ROW_HEIGHT + GAP : 0), position: 'relative', width: '100%' }}>
        {visibleProducts.map((product, index) => {
          const actualIndex = startIndex + index;
          const row = Math.floor(actualIndex / cols);
          const col = actualIndex % cols;
          
          return (
            <div 
              key={product.id || `prod-${actualIndex}`} 
              style={{
                position: 'absolute',
                top: row * (ROW_HEIGHT + GAP),
                left: `calc(${col} * (100% - ${(cols - 1) * GAP}px) / ${cols} + ${col * GAP}px)`,
                width: `calc((100% - ${(cols - 1) * GAP}px) / ${cols})`,
                height: ROW_HEIGHT,
              }}
            >
              <ProductCard product={product} className="h-full" />
            </div>
          );
        })}
        {renderSkeletons()}
      </div>
      
      {!hasMore && products.length > 0 && (
        <div className="py-8 text-center text-gray-500 absolute w-full" style={{ top: totalHeight }}>
          已经到底啦，没有更多商品了~
        </div>
      )}
    </div>
  );
}