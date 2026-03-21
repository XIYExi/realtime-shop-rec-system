import { get, post, put, del } from './request';
import { ProductDTO } from '@/types';

export interface CartDTO {
  id: number;
  userId: number;
  productId: number;
  quantity: number;
  product: ProductDTO;
  createTime: string;
  updateTime: string;
}

// 获取用户的购物车列表
export function getCartList(userId: number) {
  return get<CartDTO[]>(`/rec/cart/list?userId=${userId}`);
}

// 添加商品到购物车
export function addToCart(userId: number, productId: number, quantity: number = 1) {
  return post<void>(`/rec/cart/add?userId=${userId}&productId=${productId}&quantity=${quantity}`);
}

// 更新购物车商品数量
export function updateCartQuantity(id: number, quantity: number) {
  return put<void>(`/rec/cart/update?id=${id}&quantity=${quantity}`);
}

// 移除购物车商品
export function removeFromCart(id: number) {
  return del<void>(`/rec/cart/remove/${id}`);
}

// 清空购物车
export function clearCart(userId: number) {
  return del<void>(`/rec/cart/clear?userId=${userId}`);
}

// 购物车结算
export function checkoutCart(userId: number, cartIds: number[]) {
  return post<void>(`/rec/cart/checkout?userId=${userId}`, cartIds);
}
