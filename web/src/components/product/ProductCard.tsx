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
        'group block bg-white rounded-2xl overflow-hidden transition-all duration-300',
        'hover:shadow-xl hover:scale-[1.02]',
        'border border-gray-100',
        className
      )}
    >
      {/* Image Container */}
      <div className="relative aspect-square overflow-hidden bg-gray-50">
        <img
          src={product.productImageUrl || '/placeholder-product.png'}
          alt={product.productTitle}
          className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-110"
          onError={(e) => {
            (e.target as HTMLImageElement).src = 'https://via.placeholder.com/400x400?text=No+Image';
          }}
        />
        
        {/* Badges */}
        {showBadge && (
          <div className="absolute top-3 left-3 flex flex-col gap-2">
            {product.bestSeller && (
              <span className="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium bg-orange-500 text-white">
                <TrendingUp className="w-3 h-3 mr-1" />
                畅销
              </span>
            )}
            {product.hasCoupon && (
              <span className="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium bg-green-500 text-white">
                <Tag className="w-3 h-3 mr-1" />
                优惠券
              </span>
            )}
            {hasDiscount && discountPercent > 0 && (
              <span className="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-medium bg-red-500 text-white">
                -{discountPercent}%
              </span>
            )}
          </div>
        )}
      </div>

      {/* Content */}
      <div className="p-4">
        {/* Title */}
        <h3 className="text-sm font-medium text-gray-900 line-clamp-2 min-h-[2.5rem] mb-2 group-hover:text-blue-600 transition-colors">
          {product.productTitle}
        </h3>

        {/* Rating */}
        <div className="flex items-center gap-2 mb-2">
          <div className="flex items-center">
            <Star className="w-4 h-4 text-yellow-400 fill-yellow-400" />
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
              <span className="w-1 h-1 rounded-full bg-gray-300" />
              <span className="truncate max-w-[80px]">{product.productCategory}</span>
            </>
          )}
        </div>
      </div>
    </Link>
  );
}
