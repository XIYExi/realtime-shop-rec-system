import { useEffect, useState } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { MainLayout } from '@/components/layout/MainLayout';
import { RecSection } from '@/components/rec/RecSection';
import { ProductDTO } from '@/types';
import { getContentRec, getProductById, trackBehavior } from '@/api/rec';
import { addToCart } from '@/api/cart';
import { addBrowseHistory, addFavorite, removeFavorite, checkFavorite } from '@/api/userCenter';
import { Star, TrendingUp, Tag, ChevronLeft, ShoppingCart, Heart } from 'lucide-react';
import { formatPrice, formatNumber, formatRating } from '@/lib/utils';
import { useAuth } from '@/context/AuthContext';
import { useNotifications } from '@/context/NotificationContext';



export function ProductDetail() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { addNotification } = useNotifications();
  const [product, setProduct] = useState<ProductDTO | null>(null);
  const [similarProducts, setSimilarProducts] = useState<ProductDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [productLoading, setProductLoading] = useState(true);
  const [isFavorite, setIsFavorite] = useState(false);

  useEffect(() => {
    const fetchData = async () => {
      if (!id) return;
      
      const productId = Number(id);

      // 埋点：进入商品详情页
      if (user?.userId) {
        trackBehavior(user.userId, productId, 'click').catch(console.error);
        addBrowseHistory(user.userId, productId).catch(console.error);
        
        // 检查是否已收藏
        checkFavorite(user.userId, productId).then(res => {
          setIsFavorite(res);
        }).catch(console.error);
      }

      // 获取商品详情
      setProductLoading(true);
      try {
        const productData = await getProductById(Number(id));
        setProduct(productData);
      } catch (error) {
        console.error('Failed to fetch product:', error);
        // 如果获取失败，返回上一页
        navigate(-1);
        return;
      } finally {
        setProductLoading(false);
      }

      // 获取相似商品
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

    fetchData();
  }, [id, navigate]);

  if (productLoading) {
    return (
      <MainLayout>
        <div className="min-h-screen flex items-center justify-center">
          <div className="text-center">
            <div className="animate-spin h-12 w-12 border-b-2 border-black mx-auto mb-4"></div>
            <p className="text-gray-600">正在加载商品信息...</p>
          </div>
        </div>
      </MainLayout>
    );
  }

  if (!product) {
    return (
      <MainLayout>
        <div className="min-h-screen flex items-center justify-center">
          <div className="text-center">
            <p className="text-gray-600 mb-4">商品不存在或已被删除</p>
            <button 
              onClick={() => navigate(-1)}
              // 移除圆角等AI风格
              className="px-4 py-2 border border-gray-900 text-black hover:bg-gray-100 transition-colors"
            >
              返回上一页
            </button>
          </div>
        </div>
      </MainLayout>
    );
  }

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
            {/* 移除背景色、圆角等AI风格 */}
            <div className="aspect-square overflow-hidden border border-gray-100">
              <img
                src={product.productImageUrl}
                alt={product.productTitle}
                // 使用 object-contain 替代 object-cover，确保商品图片完整显示
                className="w-full h-full object-contain"
                onError={(e) => {
                  (e.target as HTMLImageElement).src = 'https://via.placeholder.com/800x800?text=No+Image';
                }}
              />
            </div>

            {/* Info */}
            <div className="flex flex-col">
              {/* Badges */}
              <div className="flex flex-wrap gap-2 mb-4">
                {/* 移除颜色背景和圆角等AI风格 */}
                {product.bestSeller && (
                  <span className="inline-flex items-center px-3 py-1 border border-gray-300 bg-white text-sm font-medium text-gray-700">
                    <TrendingUp className="w-4 h-4 mr-1" />
                    畅销商品
                  </span>
                )}
                {product.hasCoupon && (
                  <span className="inline-flex items-center px-3 py-1 border border-gray-300 bg-white text-sm font-medium text-gray-700">
                    <Tag className="w-4 h-4 mr-1" />
                    优惠券可用
                  </span>
                )}
                {hasDiscount && discountPercent > 0 && (
                  <span className="inline-flex items-center px-3 py-1 border border-gray-300 bg-white text-sm font-medium text-gray-700">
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
                <button
                  onClick={async () => {
                    if (!user?.userId) {
                      addNotification({ type: 'warning', message: '请先登录' });
                      navigate('/login');
                      return;
                    }
                    if (product.id) {
                      try {
                        await addToCart(user.userId, product.id, 1);
                        addNotification({ type: 'success', message: '已加入购物车' });
                        trackBehavior(user.userId, product.id, 'cart').catch(console.error);
                      } catch (error) {
                        addNotification({ type: 'error', message: '加入购物车失败' });
                      }
                    }
                  }}
                  // 移除渐变色和圆角等AI风格
                  className="flex-1 py-4 px-6 bg-black text-white font-semibold hover:bg-black text-white transition-colors flex items-center justify-center gap-2">
                  <ShoppingCart className="w-5 h-5" />
                  加入购物车
                </button>
                <button
                  onClick={() => {
                    if (!user?.userId) {
                      addNotification({ type: 'warning', message: '请先登录' });
                      navigate('/login');
                      return;
                    }
                    if (product.id) {
                      if (!isFavorite) {
                        addFavorite(user.userId, product.id).then(() => {
                          setIsFavorite(true);
                          addNotification({ type: 'success', message: '已收藏' });
                          trackBehavior(user.userId, product.id, 'favorite').catch(console.error);
                        }).catch(() => {
                          addNotification({ type: 'error', message: '收藏失败' });
                        });
                      } else {
                        removeFavorite(user.userId, product.id).then(() => {
                          setIsFavorite(false);
                          addNotification({ type: 'info', message: '已取消收藏' });
                        }).catch(() => {
                          addNotification({ type: 'error', message: '取消收藏失败' });
                        });
                      }
                    }
                  }}
                  // 移除圆角
                  className={`p-4 border-2 transition-colors ${
                    isFavorite
                      ? 'border-gray-900 text-gray-900'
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
