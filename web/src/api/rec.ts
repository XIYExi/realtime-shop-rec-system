import { get, post } from './request';
import { ProductDTO } from '@/types';

// 基于内容的离线推荐
export function getContentRec(productId: number): Promise<ProductDTO[]> {
  return get<ProductDTO[]>(`/rec/content?productId=${productId}`);
}

// 实时流推荐
export function getStreamRec(userId: number): Promise<ProductDTO[]> {
  return get<ProductDTO[]>(`/rec/stream?userId=${userId}`);
}

// 热门商品推荐
export function getHotRec(): Promise<ProductDTO[]> {
  return get<ProductDTO[]>('/rec/hot');
}

// 用户行为埋点
export function trackBehavior(userId: number, productId: number, eventType: 'click' | 'favorite' | 'cart'): Promise<void> {
  return post<void>(`/rec/track?userId=${userId}&productId=${productId}&eventType=${eventType}`);
}

// 为 Agent 提供推荐列表
export function getRecForAgent(userId: number): Promise<ProductDTO[]> {
  return get<ProductDTO[]>(`/rec/for-agent?userId=${userId}`);
}

// 触发完整推荐计算（ALS + 内容推荐）
export function triggerComputeAll(data?: Record<string, any>): Promise<any> {
  return post('/rec/compute/all', data || {});
}

// 触发ALS推荐计算
export function triggerComputeALS(data?: Record<string, any>): Promise<any> {
  return post('/rec/compute/als', data || {});
}

// 触发内容推荐计算
export function triggerComputeContent(data?: Record<string, any>): Promise<any> {
  return post('/rec/compute/content', data || {});
}

// 获取好评商品推荐 (按rating排序)
export function getTopRatedRec(page: number = 1, size: number = 10): Promise<ProductDTO[]> {
  return get<ProductDTO[]>(`/rec/top-rated?page=${page}&size=${size}`);
}

// 分页获取商品
export function getProducts(page: number = 1, size: number = 20, category?: string, sort?: string): Promise<ProductDTO[]> {
  let url = `/rec/products?page=${page}&size=${size}`;
  if (category) url += `&category=${encodeURIComponent(category)}`;
  if (sort) url += `&sort=${encodeURIComponent(sort)}`;
  return get<ProductDTO[]>(url);
}

// 获取所有商品分类
export function getCategories(): Promise<string[]> {
  return get<string[]>('/rec/categories');
}

// 获取单个商品详情
export function getProductById(id: number): Promise<ProductDTO> {
  return get<ProductDTO>(`/rec/product/${id}`);
}

// 获取更多hot商品
export function getMoreHotRec(page: number = 1, size: number = 20): Promise<ProductDTO[]> {
  return get<ProductDTO[]>(`/rec/hot-more?page=${page}&size=${size}`);
}

// 获取更多好评商品
export function getMoreTopRatedRec(page: number = 1, size: number = 20): Promise<ProductDTO[]> {
  return get<ProductDTO[]>(`/rec/top-rated-more?page=${page}&size=${size}`);
}

// Spark服务健康检查
export function sparkHealth(): Promise<string> {
  return get('/rec/spark/health');
}

// 手动触发商品评分计算
export function syncProductRates(): Promise<any> {
  return post('/rec/sync-rate', {});
}
