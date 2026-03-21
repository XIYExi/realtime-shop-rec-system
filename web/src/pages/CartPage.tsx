import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { MainLayout } from '@/components/layout/MainLayout';
import { useAuth } from '@/context/AuthContext';
import { useNotifications } from '@/context/NotificationContext';
import { CartDTO, getCartList, updateCartQuantity, removeFromCart, checkoutCart, clearCart } from '@/api/cart';
import { formatPrice } from '@/lib/utils';
import { ChevronLeft, Trash2, Plus, Minus, ShoppingBag } from 'lucide-react';

export function CartPage() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const { addNotification } = useNotifications();
  const [cartItems, setCartItems] = useState<CartDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedItems, setSelectedItems] = useState<Set<number>>(new Set());
  const [isCheckingOut, setIsCheckingOut] = useState(false);

  useEffect(() => {
    if (user?.userId) {
      fetchCartList();
    }
  }, [user]);

  const fetchCartList = async () => {
    if (!user?.userId) return;
    try {
      setLoading(true);
      const items = await getCartList(user.userId);
      setCartItems(items);
    } catch (error) {
      console.error('Failed to fetch cart list:', error);
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateQuantity = async (id: number, quantity: number) => {
    if (quantity < 1) return;
    try {
      await updateCartQuantity(id, quantity);
      setCartItems(cartItems.map(item => item.id === id ? { ...item, quantity } : item));
    } catch (error) {
      addNotification({ type: 'error', message: '更新数量失败' });
    }
  };

  const handleRemoveItem = async (id: number) => {
    try {
      await removeFromCart(id);
      setCartItems(cartItems.filter(item => item.id !== id));
      setSelectedItems(prev => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
      addNotification({ type: 'success', message: '已移除商品' });
    } catch (error) {
      addNotification({ type: 'error', message: '移除失败' });
    }
  };

  const handleClearCart = async () => {
    if (!user?.userId) return;
    if (!window.confirm('确定要清空购物车吗？')) return;
    try {
      await clearCart(user.userId);
      setCartItems([]);
      setSelectedItems(new Set());
      addNotification({ type: 'success', message: '购物车已清空' });
    } catch (error) {
      addNotification({ type: 'error', message: '清空失败' });
    }
  };

  const toggleSelect = (id: number) => {
    setSelectedItems(prev => {
      const next = new Set(prev);
      if (next.has(id)) {
        next.delete(id);
      } else {
        next.add(id);
      }
      return next;
    });
  };

  const toggleSelectAll = () => {
    if (selectedItems.size === cartItems.length) {
      setSelectedItems(new Set());
    } else {
      setSelectedItems(new Set(cartItems.map(item => item.id)));
    }
  };

  const handleCheckout = async () => {
    if (!user?.userId || selectedItems.size === 0) return;
    try {
      setIsCheckingOut(true);
      const cartIds = Array.from(selectedItems);
      await checkoutCart(user.userId, cartIds);
      addNotification({ type: 'success', message: '购买成功，已生成购买记录' });
      // 刷新列表
      fetchCartList();
      setSelectedItems(new Set());
    } catch (error) {
      addNotification({ type: 'error', message: '购买失败' });
    } finally {
      setIsCheckingOut(false);
    }
  };

  // 计算选中商品的总价
  const totalPrice = cartItems
    .filter(item => selectedItems.has(item.id))
    .reduce((sum, item) => {
      const price = item.product?.discountedPrice || item.product?.originalPrice || 0;
      return sum + price * item.quantity;
    }, 0);

  return (
    <MainLayout>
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
              <ShoppingBag className="w-6 h-6 text-gray-800" />
              <div>
                <h1 className="text-xl font-bold text-gray-900">购物车</h1>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="max-w-7xl mx-auto px-4 py-8">
        {loading ? (
          <div className="text-center py-12 text-gray-500">加载中...</div>
        ) : cartItems.length === 0 ? (
          <div className="text-center py-12 border border-gray-200">
            <p className="text-gray-500 mb-4">您的购物车是空的</p>
            <button
              onClick={() => navigate('/')}
              className="px-6 py-2 border border-blue-600 text-blue-600 hover:bg-blue-50 transition-colors"
            >
              去购物
            </button>
          </div>
        ) : (
          <div className="flex flex-col lg:flex-row gap-8">
            {/* 左侧商品列表 */}
            <div className="flex-1">
              <div className="flex items-center justify-between border-b border-gray-300 pb-4 mb-4">
                <div className="flex items-center gap-2">
                  <input
                    type="checkbox"
                    checked={selectedItems.size === cartItems.length && cartItems.length > 0}
                    onChange={toggleSelectAll}
                    className="w-4 h-4"
                  />
                  <span className="font-medium text-gray-700">全选</span>
                </div>
                <button
                  onClick={handleClearCart}
                  className="text-red-600 hover:text-red-800 text-sm flex items-center gap-1"
                >
                  <Trash2 className="w-4 h-4" />
                  清空购物车
                </button>
              </div>

              <div className="space-y-4">
                {cartItems.map((item) => {
                  const product = item.product;
                  const price = product?.discountedPrice || product?.originalPrice || 0;
                  return (
                    <div key={item.id} className="flex gap-4 border border-gray-200 p-4">
                      <div className="flex items-center">
                        <input
                          type="checkbox"
                          checked={selectedItems.has(item.id)}
                          onChange={() => toggleSelect(item.id)}
                          className="w-4 h-4"
                        />
                      </div>
                      
                      <div className="w-24 h-24 bg-gray-100 flex-shrink-0 cursor-pointer" onClick={() => navigate(`/product/${product?.id}`)}>
                        {product?.productImageUrl ? (
                          <img
                            src={product.productImageUrl}
                            alt={product.productTitle}
                            className="w-full h-full object-cover"
                            onError={(e) => {
                              (e.target as HTMLImageElement).src = 'https://via.placeholder.com/150?text=No+Image';
                            }}
                          />
                        ) : (
                          <div className="w-full h-full flex items-center justify-center text-gray-400">
                            无图片
                          </div>
                        )}
                      </div>

                      <div className="flex-1 flex flex-col justify-between">
                        <div>
                          <h3 
                            className="text-base font-medium text-gray-900 line-clamp-2 hover:text-blue-600 cursor-pointer"
                            onClick={() => navigate(`/product/${product?.id}`)}
                          >
                            {product?.productTitle || '未知商品'}
                          </h3>
                          <div className="text-sm text-gray-500 mt-1">
                            {product?.productCategory && <span>分类: {product.productCategory}</span>}
                          </div>
                        </div>

                        <div className="flex items-end justify-between mt-4">
                          <div className="text-lg font-bold text-red-600">
                            {formatPrice(price)}
                          </div>
                          
                          <div className="flex items-center border border-gray-300">
                            <button
                              onClick={() => handleUpdateQuantity(item.id, item.quantity - 1)}
                              disabled={item.quantity <= 1}
                              className="px-2 py-1 hover:bg-gray-100 disabled:opacity-50"
                            >
                              <Minus className="w-4 h-4" />
                            </button>
                            <div className="px-4 py-1 border-l border-r border-gray-300 min-w-[3rem] text-center">
                              {item.quantity}
                            </div>
                            <button
                              onClick={() => handleUpdateQuantity(item.id, item.quantity + 1)}
                              className="px-2 py-1 hover:bg-gray-100"
                            >
                              <Plus className="w-4 h-4" />
                            </button>
                          </div>
                        </div>
                      </div>

                      <div className="flex items-start ml-4">
                        <button
                          onClick={() => handleRemoveItem(item.id)}
                          className="text-gray-400 hover:text-red-600 p-1"
                          title="移除商品"
                        >
                          <Trash2 className="w-5 h-5" />
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* 右侧结算面板 */}
            <div className="w-full lg:w-80 flex-shrink-0">
              <div className="border border-gray-200 p-6 sticky top-24">
                <h2 className="text-lg font-bold border-b border-gray-200 pb-4 mb-4">订单摘要</h2>
                
                <div className="flex justify-between mb-4 text-gray-600">
                  <span>已选商品</span>
                  <span>{selectedItems.size} 件</span>
                </div>
                
                <div className="flex justify-between mb-6 text-gray-900 font-bold text-xl border-t border-gray-200 pt-4">
                  <span>总计</span>
                  <span className="text-red-600">{formatPrice(totalPrice)}</span>
                </div>

                <button
                  onClick={handleCheckout}
                  disabled={selectedItems.size === 0 || isCheckingOut}
                  className="w-full py-3 bg-blue-600 text-white font-medium hover:bg-blue-700 disabled:bg-gray-300 disabled:cursor-not-allowed transition-colors"
                >
                  {isCheckingOut ? '处理中...' : '去结算'}
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </MainLayout>
  );
}
