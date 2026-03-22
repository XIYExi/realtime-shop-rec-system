import { Link } from 'react-router-dom';
import { Star, TrendingUp, Tag } from 'lucide-react';
import { ProductDTO } from '@/types';
import { cn, formatPrice, formatNumber, formatRating } from '@/lib/utils';

interface ProductCardProps {
  product: ProductDTO;
  className?: string;
  showBadge?: boolean;
}

export function ProductCard({ product, className, showBadge = true }: ProductCardProps) {
  const hasDiscount = product.discountedPrice && product.originalPrice && 
    product.discountedPrice < product.originalPrice;
  const discountPercent = hasDiscount
    ? Math.round(((product.originalPrice - product.discountedPrice) / product.originalPrice) * 100)
    : 0;

  return (
    <Link
      to={`/product/${product.id}`}
      className={cn(
        // 移除AI风格：去掉bg-white、、hover:
        'group block overflow-hidden transition-transform duration-300 will-change-transform',
        'hover:scale-[1.01]',
        'border border-gray-100 bg-white',
        className
      )}
    >
      {/* Image Container */}
      {/* 移除背景色，保持干净界面 */}
      <div className="relative aspect-square overflow-hidden">
        <img
          src={product.productImageUrl || '/placeholder-product.png'}
          alt={product.productTitle}
          // 使用 object-contain 确保图片完整显示，不被裁剪
          className="w-full h-full object-contain transition-transform duration-500 group-hover:scale-110 will-change-transform"
          onError={(e) => {
            (e.target as HTMLImageElement).src = 'https://via.placeholder.com/400x400?text=No+Image';
          }}
        />
        
        {/* Badges */}
        {showBadge && (
          <div className="absolute top-3 left-3 flex flex-col gap-2">
            {/* 移除圆角和颜色背景 */}
            {product.bestSeller && (
              <span className="inline-flex items-center px-2 py-1 border border-gray-300 bg-white text-xs font-medium text-gray-700">
                <TrendingUp className="w-3 h-3 mr-1" />
                畅销
              </span>
            )}
            {product.hasCoupon && (
              <span className="inline-flex items-center px-2 py-1 border border-gray-300 bg-white text-xs font-medium text-gray-700">
                <Tag className="w-3 h-3 mr-1" />
                优惠券
              </span>
            )}
            {hasDiscount && discountPercent > 0 && (
              <span className="inline-flex items-center px-2 py-1 border border-gray-300 bg-white text-xs font-medium text-gray-700">
                -{discountPercent}%
              </span>
            )}
          </div>
        )}
      </div>

      {/* Content */}
      <div className="p-4">
        {/* Title */}
        <h3 className="text-sm font-medium text-gray-900 line-clamp-2 min-h-[2.5rem] mb-2 group-hover:text-black transition-colors">
          {product.productTitle}
        </h3>

        {/* Rating */}
        <div className="flex items-center gap-2 mb-2">
          <div className="flex items-center">
            <Star className="w-4 h-4 text-gray-900 fill-gray-900" />
            <span className="ml-1 text-sm font-medium text-gray-700">
              {formatRating(product.productRating)}
            </span>
          </div>
          <span className="text-xs text-gray-500">
            ({formatNumber(product.totalReviews)} 评价)
          </span>
        </div>

        {/* Price */}
        <div className="flex items-baseline gap-2">
          <span className="text-lg font-bold text-gray-900">
            {formatPrice(product.discountedPrice)}
          </span>
          {hasDiscount && (
            <span className="text-sm text-gray-500 line-through">
              {formatPrice(product.originalPrice)}
            </span>
          )}
        </div>

        {/* Additional Info */}
        <div className="mt-2 flex items-center gap-2 text-xs text-gray-500">
          <span>{formatNumber(product.purchasedLastMonth)} 人月购</span>
          {product.productCategory && (
            <>
              <span className="w-1 h-1 bg-gray-300" />
              <span className="truncate max-w-[80px]">{product.productCategory}</span>
            </>
          )}
        </div>
      </div>
    </Link>
  );
}
