import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { MainLayout } from '@/components/layout/MainLayout';
import { RecSection } from '@/components/rec/RecSection';
import { ProductDTO } from '@/types';
import { getContentRec } from '@/api/rec';
import { Star, TrendingUp, Tag, ChevronLeft, ShoppingCart, Heart } from 'lucide-react';
import { formatPrice, formatNumber, formatRating } from '@/lib/utils';

// 模拟商品详情数据
const mockProduct: ProductDTO = {
  id: 1,
  productId: 'B08N5WRWNW',
  productTitle: 'Apple iPhone 15 Pro Max (256 GB) - 原色钛金属',
  productRating: 4.8,
  totalReviews: 12580,
  purchasedLastMonth: 3420,
  discountedPrice: 999.00,
  originalPrice: 1099.00,
  bestSeller: true,
  sponsored: false,
  hasCoupon: true,
  productImageUrl: 'https://images.unsplash.com/photo-1696446701796-da61225697cc?w=800&q=80',
  productCategory: '手机通讯',
  discountPercentage: 9.1,
  views: 50000,
  status: 1,
};

export function ProductDetail() {
  const { id } = useParams<{ id: string }>();
  const [product] = useState<ProductDTO>(mockProduct);
  const [similarProducts, setSimilarProducts] = useState<ProductDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [isFavorite, setIsFavorite] = useState(false);

  useEffect(() => {
    const fetchSimilar = async () => {
      if (!id) return;
      setLoading(true);
      try {
        const similar = await getContentRec(Number(id));
        setSimilarProducts(similar);
      } catch (error) {
        console.error('Failed to fetch similar products:', error);
      } finally {
        setLoading(false);
      }
    };

    fetchSimilar();
  }, [id]);

  const hasDiscount = product.discountedPrice && product.originalPrice && 
    product.discountedPrice < product.originalPrice;
  const discountPercent = hasDiscount
    ? Math.round(((product.originalPrice - product.discountedPrice) / product.originalPrice) * 100)
    : 0;

  return (
    <MainLayout>
      {/* Breadcrumb */}
      <div className="bg-gray-50 border-b border-gray-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-4">
          <Link
            to="/"
            className="inline-flex items-center text-sm text-gray-600 hover:text-gray-900 transition-colors"
          >
            <ChevronLeft className="w-4 h-4 mr-1" />
            返回首页
          </Link>
        </div>
      </div>

      {/* Product Detail */}
      <section className="py-8 bg-white">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid md:grid-cols-2 gap-8 lg:gap-12">
            {/* Image */}
            <div className="aspect-square rounded-3xl overflow-hidden bg-gray-50">
              <img
                src={product.productImageUrl}
                alt={product.productTitle}
                className="w-full h-full object-cover"
                onError={(e) => {
                  (e.target as HTMLImageElement).src = 'https://via.placeholder.com/800x800?text=No+Image';
                }}
              />
            </div>

            {/* Info */}
            <div className="flex flex-col">
              {/* Badges */}
              <div className="flex flex-wrap gap-2 mb-4">
                {product.bestSeller && (
                  <span className="inline-flex items-center px-3 py-1 rounded-full text-sm font-medium bg-orange-500 text-white">
                    <TrendingUp className="w-4 h-4 mr-1" />
                    畅销商品
                  </span>
                )}
                {product.hasCoupon && (
                  <span className="inline-flex items-center px-3 py-1 rounded-full text-sm font-medium bg-green-500 text-white">
                    <Tag className="w-4 h-4 mr-1" />
                    优惠券可用
                  </span>
                )}
                {hasDiscount && discountPercent > 0 && (
                  <span className="inline-flex items-center px-3 py-1 rounded-full text-sm font-medium bg-red-500 text-white">
                    省 {discountPercent}%
                  </span>
                )}
              </div>

              {/* Title */}
              <h1 className="text-2xl md:text-3xl font-bold text-gray-900 mb-4">
                {product.productTitle}
              </h1>

              {/* Rating */}
              <div className="flex items-center gap-4 mb-6">
                <div className="flex items-center">
                  <Star className="w-5 h-5 text-yellow-400 fill-yellow-400" />
                  <span className="ml-1 text-lg font-medium text-gray-700">
                    {formatRating(product.productRating)}
                  </span>
                </div>
                <span className="text-gray-500">
                  {formatNumber(product.totalReviews)} 条评价
                </span>
                <span className="text-gray-300">|</span>
                <span className="text-gray-500">
                  {formatNumber(product.purchasedLastMonth)} 人月购
                </span>
              </div>

              {/* Price */}
              <div className="flex items-baseline gap-3 mb-6">
                <span className="text-4xl font-bold text-gray-900">
                  {formatPrice(product.discountedPrice)}
                </span>
                {hasDiscount && (
                  <span className="text-xl text-gray-500 line-through">
                    {formatPrice(product.originalPrice)}
                  </span>
                )}
              </div>

              {/* Category */}
              {product.productCategory && (
                <div className="mb-6">
                  <span className="text-sm text-gray-500">分类：</span>
                  <span className="text-sm font-medium text-gray-900">
                    {product.productCategory}
                  </span>
                </div>
              )}

              {/* Actions */}
              <div className="flex gap-4 mt-auto">
                <button className="flex-1 py-4 px-6 bg-gradient-to-r from-blue-600 to-purple-600 text-white font-semibold rounded-xl hover:opacity-90 transition-opacity flex items-center justify-center gap-2">
                  <ShoppingCart className="w-5 h-5" />
                  加入购物车
                </button>
                <button
                  onClick={() => setIsFavorite(!isFavorite)}
                  className={`p-4 rounded-xl border-2 transition-all ${
                    isFavorite
                      ? 'border-red-500 text-red-500 bg-red-50'
                      : 'border-gray-200 text-gray-600 hover:border-gray-300'
                  }`}
                >
                  <Heart className={`w-6 h-6 ${isFavorite ? 'fill-current' : ''}`} />
                </button>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Similar Products */}
      <RecSection
        title="相似商品"
        description="基于内容相似度为您推荐的相关商品"
        products={similarProducts}
        loading={loading}
        className="bg-gray-50"
      />
    </MainLayout>
  );
}
