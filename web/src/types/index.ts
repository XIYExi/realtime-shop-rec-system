// 通用响应格式
export interface ApiResponse<T> {
  code: number;
  msg: string;
  data: T;
}

// 商品 DTO
export interface ProductDTO {
  id: number;
  productId: string;
  productTitle: string;
  productRating: number;
  totalReviews: number;
  purchasedLastMonth: number;
  discountedPrice: number;
  originalPrice: number;
  bestSeller: boolean;
  sponsored: boolean;
  hasCoupon: boolean;
  buyBoxAvailability?: string;
  deliveryDate?: string;
  sustainabilityTags?: string;
  productImageUrl: string;
  productPageUrl?: string;
  dataCollectedAt?: string;
  productCategory?: string;
  discountPercentage: number;
  views: number;
  status: number;
  createTime?: string;
}

// 登录请求
export interface LoginReq {
  username: string;
  password: string;
}

// 登录响应
export interface LoginDTO {
  token: string;
  userId: number;
  username: string;
  tokenType: string;
}

// 用户信息
export interface UserInfo {
  userId: number;
  username: string;
  token: string;
  role?: string;
}

// 推荐算法类型
export type RecAlgorithm = 'stream' | 'content' | 'hot';

// 推荐算法配置
export interface RecPreference {
  algorithm: RecAlgorithm;
  description: string;
}
