import { get, post } from './request';
import { ProductDTO } from '@/types';

export interface PageResult<T> {
  list: T[];
  total: number;
  pageNum: number;
  pageSize: number;
}

export interface BrowseHistoryDTO {
  id: number;
  userId: number;
  productId: number;
  product: ProductDTO;
  updateTime: string;
}

export interface FavoriteDTO {
  id: number;
  userId: number;
  productId: number;
  product: ProductDTO;
  createTime: string;
}

export interface PurchaseRecordDTO {
  id: number;
  userId: number;
  productId: number;
  quantity: number;
  price: number;
  product: ProductDTO;
  createTime: string;
}

export function getBrowseHistory(userId: number, pageNum = 1, pageSize = 10): Promise<PageResult<BrowseHistoryDTO>> {
  return get<PageResult<BrowseHistoryDTO>>(`/rec/user-center/history?userId=${userId}&pageNum=${pageNum}&pageSize=${pageSize}`);
}

export function getFavorites(userId: number, pageNum = 1, pageSize = 10): Promise<PageResult<FavoriteDTO>> {
  return get<PageResult<FavoriteDTO>>(`/rec/user-center/favorites?userId=${userId}&pageNum=${pageNum}&pageSize=${pageSize}`);
}

export function getPurchaseRecords(userId: number, pageNum = 1, pageSize = 10): Promise<PageResult<PurchaseRecordDTO>> {
  return get<PageResult<PurchaseRecordDTO>>(`/rec/user-center/purchases?userId=${userId}&pageNum=${pageNum}&pageSize=${pageSize}`);
}

export function addBrowseHistory(userId: number, productId: number): Promise<void> {
  return post<void>(`/rec/user-center/history/add?userId=${userId}&productId=${productId}`, {});
}

export function addFavorite(userId: number, productId: number): Promise<void> {
  return post<void>(`/rec/user-center/favorites/add?userId=${userId}&productId=${productId}`, {});
}

export function removeFavorite(userId: number, productId: number): Promise<void> {
  return post<void>(`/rec/user-center/favorites/remove?userId=${userId}&productId=${productId}`, {});
}

export function checkFavorite(userId: number, productId: number): Promise<boolean> {
  return get<boolean>(`/rec/user-center/favorites/check?userId=${userId}&productId=${productId}`);
}
