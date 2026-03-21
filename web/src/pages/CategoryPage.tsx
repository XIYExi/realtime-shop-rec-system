import { useEffect, useState } from 'react';
import { MainLayout } from '@/components/layout/MainLayout';
import { ProductCard } from '@/components/product/ProductCard';
import { ProductCardSkeleton } from '@/components/product/ProductCardSkeleton';
import { getCategories, getProducts } from '@/api/rec';
import { ProductDTO } from '@/types';

export function CategoryPage() {
  const [categories, setCategories] = useState<string[]>([]);
  const [selectedCategory, setSelectedCategory] = useState<string>('all');
  const [sort, setSort] = useState<string>('default');
  
  const [products, setProducts] = useState<ProductDTO[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [page, setPage] = useState<number>(1);
  const [hasMore, setHasMore] = useState<boolean>(true);
  
  const pageSize = 50;

  useEffect(() => {
    const fetchCategories = async () => {
      try {
        const data = await getCategories();
        setCategories(['all', ...data]);
      } catch (error) {
        console.error('Failed to fetch categories:', error);
      }
    };
    fetchCategories();
  }, []);

  const fetchProducts = async (currentPage: number, currentCategory: string, currentSort: string) => {
    setLoading(true);
    try {
      const data = await getProducts(currentPage, pageSize, currentCategory === 'all' ? undefined : currentCategory, currentSort);
      setProducts(data);
      setHasMore(data.length === pageSize);
    } catch (error) {
      console.error('Failed to fetch products:', error);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    setPage(1);
    fetchProducts(1, selectedCategory, sort);
  }, [selectedCategory, sort]);

  const handlePrevPage = () => {
    if (page > 1) {
      const prevPage = page - 1;
      setPage(prevPage);
      fetchProducts(prevPage, selectedCategory, sort);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  };

  const handleNextPage = () => {
    if (hasMore) {
      const nextPage = page + 1;
      setPage(nextPage);
      fetchProducts(nextPage, selectedCategory, sort);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
  };

  return (
    <MainLayout>
      <div className="max-w-7xl mx-auto px-4 py-8">
        <div className="mb-6 flex flex-col md:flex-row md:items-center justify-between gap-4 border-b pb-4">
          <h1 className="text-2xl font-bold">分类</h1>
          <div className="flex items-center gap-2">
            <span className="text-sm">排序:</span>
            <select 
              value={sort} 
              onChange={(e) => setSort(e.target.value)}
              className="border px-2 py-1 text-sm"
            >
              <option value="default">默认</option>
              <option value="hot">热度优先</option>
              <option value="new">最新上架</option>
            </select>
          </div>
        </div>

        <div className="flex flex-col md:flex-row gap-6">
          <div className="w-full md:w-48 shrink-0">
            <div className="border p-2">
              <h3 className="font-bold border-b pb-2 mb-2">全部分类</h3>
              <ul className="space-y-1 max-h-[600px] overflow-y-auto">
                {categories.map((cat) => (
                  <li key={cat}>
                    <button
                      onClick={() => setSelectedCategory(cat)}
                      className={`w-full text-left px-2 py-1 text-sm hover:bg-gray-100 ${
                        selectedCategory === cat ? 'font-bold bg-gray-100' : ''
                      }`}
                    >
                      {cat === 'all' ? '全部' : cat}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          </div>

          <div className="flex-1">
            <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
              {products.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
              {loading && Array.from({ length: pageSize }).map((_, i) => (
                <ProductCardSkeleton key={i} />
              ))}
            </div>

            {!loading && products.length === 0 && (
              <div className="py-12 text-center text-gray-500 border mt-4">
                暂无数据
              </div>
            )}

            {(products.length > 0 || page > 1) && (
              <div className="mt-8 flex justify-center items-center gap-4 border-t pt-4">
                <button
                  onClick={handlePrevPage}
                  disabled={page === 1 || loading}
                  className={`px-4 py-2 border ${page === 1 || loading ? 'bg-gray-100 text-gray-400 cursor-not-allowed' : 'hover:bg-gray-50'}`}
                >
                  上一页
                </button>
                <span className="text-sm text-gray-600">
                  第 {page} 页
                </span>
                <button
                  onClick={handleNextPage}
                  disabled={!hasMore || loading}
                  className={`px-4 py-2 border ${!hasMore || loading ? 'bg-gray-100 text-gray-400 cursor-not-allowed' : 'hover:bg-gray-50'}`}
                >
                  下一页
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    </MainLayout>
  );
}
