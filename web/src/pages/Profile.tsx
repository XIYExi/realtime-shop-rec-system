import { useState, useEffect } from 'react';
import { MainLayout } from '@/components/layout/MainLayout';
import { useAuth } from '@/context/AuthContext';
import { getBrowseHistory, getFavorites, getPurchaseRecords, BrowseHistoryDTO, FavoriteDTO, PurchaseRecordDTO } from '@/api/userCenter';
import { Link } from 'react-router-dom';

type TabType = 'history' | 'favorites' | 'purchases';

export function Profile() {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState<TabType>('history');
  
  const [historyList, setHistoryList] = useState<BrowseHistoryDTO[]>([]);
  const [favoritesList, setFavoritesList] = useState<FavoriteDTO[]>([]);
  const [purchasesList, setPurchasesList] = useState<PurchaseRecordDTO[]>([]);
  
  const [pageNum, setPageNum] = useState(1);
  const [pageSize] = useState(10);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (user?.userId) {
      setPageNum(1);
      fetchData(activeTab, 1);
    }
  }, [activeTab, user?.userId]);

  const fetchData = async (tab: TabType, page: number) => {
    if (!user?.userId) return;
    setLoading(true);
    try {
      if (tab === 'history') {
        const res = await getBrowseHistory(user.userId, page, pageSize);
        setHistoryList(res.list || []);
        setTotal(res.total || 0);
      } else if (tab === 'favorites') {
        const res = await getFavorites(user.userId, page, pageSize);
        setFavoritesList(res.list || []);
        setTotal(res.total || 0);
      } else if (tab === 'purchases') {
        const res = await getPurchaseRecords(user.userId, page, pageSize);
        setPurchasesList(res.list || []);
        setTotal(res.total || 0);
      }
    } catch (error) {
      console.error('Failed to fetch data', error);
    } finally {
      setLoading(false);
    }
  };

  const handlePageChange = (newPage: number) => {
    setPageNum(newPage);
    fetchData(activeTab, newPage);
  };

  const totalPages = Math.ceil(total / pageSize);

  const renderPagination = () => {
    if (totalPages <= 1) return null;
    return (
      <div className="flex justify-center items-center mt-8 space-x-4">
        <button
          disabled={pageNum === 1 || loading}
          onClick={() => handlePageChange(pageNum - 1)}
          className="px-4 py-2 border border-black text-black disabled:opacity-50 disabled:cursor-not-allowed hover:bg-gray-100 transition-colors"
        >
          上一页
        </button>
        <span className="text-sm font-medium text-black">
          {pageNum} / {totalPages}
        </span>
        <button
          disabled={pageNum >= totalPages || loading}
          onClick={() => handlePageChange(pageNum + 1)}
          className="px-4 py-2 border border-black text-black disabled:opacity-50 disabled:cursor-not-allowed hover:bg-gray-100 transition-colors"
        >
          下一页
        </button>
      </div>
    );
  };

  const renderProductItem = (item: any, type: TabType) => {
    const product = item.product;
    if (!product) return null;
    
    return (
      <div key={item.id} className="flex border border-black p-4 mb-4 items-center bg-white hover:bg-gray-50 transition-colors">
        <Link to={`/product/${product.id}`} className="flex-shrink-0 w-24 h-24 border border-gray-200 p-1 mr-6">
          <img src={product.productImageUrl} alt={product.productTitle} className="w-full h-full object-contain" />
        </Link>
        <div className="flex-1 min-w-0 overflow-hidden">
          <Link to={`/product/${product.id}`} className="text-lg font-bold text-black truncate block hover:underline">
            {product.productTitle}
          </Link>
          <div className="mt-2 text-sm text-gray-600">
            {type === 'history' && <p>浏览时间: {new Date(item.updateTime || item.createTime).toLocaleString()}</p>}
            {type === 'favorites' && <p>收藏时间: {new Date(item.createTime).toLocaleString()}</p>}
            {type === 'purchases' && (
              <>
                <p>购买时间: {new Date(item.createTime).toLocaleString()}</p>
                <p>购买数量: {item.quantity}</p>
                <p>购买单价: ${item.price}</p>
              </>
            )}
          </div>
        </div>
        <div className="flex-shrink-0 text-right ml-4">
          <div className="text-xl font-bold text-black">
            ${product.discountedPrice || product.originalPrice || '0.00'}
          </div>
          {product.originalPrice && product.discountedPrice && product.originalPrice > product.discountedPrice && (
            <div className="text-sm text-gray-500 line-through">
              ${product.originalPrice}
            </div>
          )}
        </div>
      </div>
    );
  };

  return (
    <MainLayout>
      <div className="min-h-screen bg-white py-8">
        <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8">
          {/* Header */}
          <div className="mb-8 border-b border-black pb-4">
            <h1 className="text-3xl font-bold text-black tracking-tight">个人中心</h1>
            <p className="mt-2 text-gray-600">用户 ID: {user?.userId} | 用户名: {user?.username}</p>
          </div>

          <div className="flex flex-col md:flex-row gap-8">
            {/* Sidebar Tabs */}
            <div className="w-full md:w-64 flex-shrink-0">
              <nav className="flex flex-col border border-black">
                <button
                  onClick={() => setActiveTab('history')}
                  className={`px-4 py-3 text-left font-bold border-b border-black transition-colors ${
                    activeTab === 'history' ? 'bg-black text-white' : 'bg-white text-black hover:bg-gray-100'
                  }`}
                >
                  浏览记录
                </button>
                <button
                  onClick={() => setActiveTab('favorites')}
                  className={`px-4 py-3 text-left font-bold border-b border-black transition-colors ${
                    activeTab === 'favorites' ? 'bg-black text-white' : 'bg-white text-black hover:bg-gray-100'
                  }`}
                >
                  收藏商品
                </button>
                <button
                  onClick={() => setActiveTab('purchases')}
                  className={`px-4 py-3 text-left font-bold transition-colors ${
                    activeTab === 'purchases' ? 'bg-black text-white' : 'bg-white text-black hover:bg-gray-100'
                  }`}
                >
                  购买商品
                </button>
              </nav>
            </div>

            {/* Content Area */}
            <div className="flex-1">
              <div className="mb-4">
                <h2 className="text-2xl font-bold text-black border-b-2 border-black inline-block pb-1">
                  {activeTab === 'history' && '我的浏览记录'}
                  {activeTab === 'favorites' && '我的收藏商品'}
                  {activeTab === 'purchases' && '我的购买商品'}
                </h2>
              </div>

              {loading ? (
                <div className="py-12 text-center text-gray-500 font-medium border border-gray-200">加载中...</div>
              ) : (
                <div>
                  {activeTab === 'history' && historyList.length === 0 && (
                    <div className="py-12 text-center text-gray-500 border border-gray-200">暂无浏览记录</div>
                  )}
                  {activeTab === 'history' && historyList.map(item => renderProductItem(item, 'history'))}

                  {activeTab === 'favorites' && favoritesList.length === 0 && (
                    <div className="py-12 text-center text-gray-500 border border-gray-200">暂无收藏记录</div>
                  )}
                  {activeTab === 'favorites' && favoritesList.map(item => renderProductItem(item, 'favorites'))}

                  {activeTab === 'purchases' && purchasesList.length === 0 && (
                    <div className="py-12 text-center text-gray-500 border border-gray-200">暂无购买记录</div>
                  )}
                  {activeTab === 'purchases' && purchasesList.map(item => renderProductItem(item, 'purchases'))}
                </div>
              )}

              {/* Pagination */}
              {!loading && renderPagination()}
            </div>
          </div>
        </div>
      </div>
    </MainLayout>
  );
}
