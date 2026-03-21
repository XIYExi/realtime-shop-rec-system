import React from 'react';

export function ProductCardSkeleton() {
  return (
    // 移除圆角和多余背景色，保持一致的极简风格
    <div className="border border-gray-100 overflow-hidden flex flex-col h-full animate-pulse">
      {/* 图片骨架 */}
      <div className="relative aspect-square w-full bg-gray-100" />
      
      <div className="p-4 flex flex-col flex-grow">
        {/* 标题骨架 */}
        <div className="h-4 bg-gray-200 w-full mb-2" />
        <div className="h-4 bg-gray-200 w-3/4 mb-4" />
        
        {/* 评分骨架 */}
        <div className="flex items-center gap-2 mb-3">
          <div className="flex gap-1">
            {[1, 2, 3, 4, 5].map((i) => (
              <div key={i} className="w-4 h-4 bg-gray-200" />
            ))}
          </div>
          <div className="h-3 bg-gray-200 w-12" />
        </div>
        
        {/* 价格骨架 */}
        <div className="mt-auto pt-4 flex items-end justify-between">
          <div>
            <div className="h-6 bg-gray-200 w-20 mb-1" />
            <div className="h-3 bg-gray-200 w-16" />
          </div>
          <div className="w-8 h-8 bg-gray-200" />
        </div>
      </div>
    </div>
  );
}