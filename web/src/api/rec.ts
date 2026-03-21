import { get } from './request';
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

// 为 Agent 提供推荐列表
export function getRecForAgent(userId: number): Promise<ProductDTO[]> {
  return get<ProductDTO[]>(`/rec/for-agent?userId=${userId}`);
}
