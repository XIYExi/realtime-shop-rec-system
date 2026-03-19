#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Amazon商品数据导入脚本
从CSV文件读取数据并导入到MySQL数据库
"""

import csv
import re
import pymysql
from datetime import datetime
from urllib.parse import urlparse, parse_qs
import sys

# 数据库配置
DB_CONFIG = {
    'host': '192.168.31.94',
    'port': 3306,
    'user': 'root',
    'password': 'Zhou_xi730428_ppwwdd',
    'database': 'rec_db',
    'charset': 'utf8mb4'
}

# CSV文件路径
CSV_FILE = 'amazon_products_sales_data_cleaned.csv'


def extract_product_id(url):
    """从Amazon商品URL中提取商品ID"""
    if not url:
        return None
    try:
        # 尝试从URL中提取/dp/后面的商品ID
        match = re.search(r'/dp/([A-Z0-9]{10})', url)
        if match:
            return match.group(1)
        # 尝试从URL参数中提取
        parsed = urlparse(url)
        params = parse_qs(parsed.query)
        if 'url' in params:
            url_param = params['url'][0]
            match = re.search(r'/dp/([A-Z0-9]{10})', url_param)
            if match:
                return match.group(1)
    except Exception:
        pass
    return None


def parse_price(price_str):
    """解析价格字符串为浮点数"""
    if not price_str or price_str == '':
        return None
    try:
        # 移除逗号和货币符号
        price_str = str(price_str).replace(',', '').replace('$', '').strip()
        return float(price_str) if price_str else None
    except (ValueError, TypeError):
        return None


def parse_int(val):
    """解析整数"""
    if not val or val == '':
        return 0
    try:
        return int(float(str(val).replace(',', '').strip()))
    except (ValueError, TypeError):
        return 0


def parse_float(val):
    """解析浮点数"""
    if not val or val == '':
        return None
    try:
        return float(str(val).strip())
    except (ValueError, TypeError):
        return None


def parse_date(date_str):
    """解析日期字符串"""
    if not date_str or date_str == '':
        return None
    try:
        return datetime.strptime(date_str.strip(), '%Y-%m-%d').date()
    except (ValueError, TypeError):
        return None


def parse_datetime(datetime_str):
    """解析日期时间字符串"""
    if not datetime_str or datetime_str == '':
        return None
    try:
        return datetime.strptime(datetime_str.strip(), '%Y-%m-%d %H:%M:%S')
    except (ValueError, TypeError):
        try:
            return datetime.strptime(datetime_str.strip(), '%Y-%m-%d')
        except (ValueError, TypeError):
            return None


def is_best_seller(badge):
    """判断是否畅销"""
    return 1 if badge and 'Best Seller' in str(badge) else 0


def is_sponsored(sponsored_str):
    """判断是否赞助"""
    return 1 if sponsored_str and 'Sponsored' in str(sponsored_str) else 0


def has_coupon(coupon_str):
    """判断是否有优惠券"""
    return 1 if coupon_str and 'coupon' in str(coupon_str).lower() else 0


def import_products(batch_size=1000):
    """导入商品数据到数据库"""
    conn = None
    cursor = None
    
    try:
        # 连接数据库
        conn = pymysql.connect(**DB_CONFIG)
        cursor = conn.cursor()
        
        # 清空现有数据
        print("清空现有商品数据...")
        cursor.execute("DELETE FROM amazon_product")
        cursor.execute("ALTER TABLE amazon_product AUTO_INCREMENT = 1")
        conn.commit()
        
        # 读取CSV文件
        print(f"开始读取CSV文件: {CSV_FILE}")
        
        with open(CSV_FILE, 'r', encoding='utf-8') as f:
            reader = csv.DictReader(f)
            
            # 准备插入语句
            insert_sql = """
                INSERT IGNORE INTO amazon_product (
                    product_id, product_title, product_rating, total_reviews,
                    purchased_last_month, discounted_price, original_price,
                    is_best_seller, is_sponsored, has_coupon, buy_box_availability,
                    delivery_date, sustainability_tags, product_image_url,
                    product_page_url, data_collected_at, product_category,
                    discount_percentage, views
                ) VALUES (
                    %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s
                )
            """
            
            batch = []
            count = 0
            
            for row in reader:
                count += 1
                product_id = str(count)  # 从1开始自增
                
                # 解析数据
                data = (
                    product_id,
                    row.get('product_title', '')[:500],  # 限制长度
                    parse_float(row.get('product_rating')),
                    parse_int(row.get('total_reviews')),
                    parse_int(row.get('purchased_last_month')),
                    parse_price(row.get('discounted_price')),
                    parse_price(row.get('original_price')),
                    is_best_seller(row.get('is_best_seller')),
                    is_sponsored(row.get('is_sponsored')),
                    has_coupon(row.get('has_coupon')),
                    row.get('buy_box_availability', '')[:64] if row.get('buy_box_availability') else None,
                    parse_date(row.get('delivery_date')),
                    row.get('sustainability_tags', '')[:255] if row.get('sustainability_tags') else None,
                    row.get('product_image_url', '')[:512] if row.get('product_image_url') else None,
                    row.get('product_page_url', '')[:1024] if row.get('product_page_url') else None,
                    parse_datetime(row.get('data_collected_at')),
                    row.get('product_category', '')[:100] if row.get('product_category') else None,
                    parse_float(row.get('discount_percentage')),
                    parse_int(row.get('purchased_last_month'))  # 用购买量作为初始浏览量
                )
                
                batch.append(data)
                
                # 批量插入
                if len(batch) >= batch_size:
                    cursor.executemany(insert_sql, batch)
                    conn.commit()
                    print(f"已导入 {count} 条数据...")
                    batch = []
            
            # 插入剩余数据
            if batch:
                cursor.executemany(insert_sql, batch)
                conn.commit()
        
        print(f"\n导入完成!")
        print(f"总记录数: {count}")
        
        # 生成商品综合评分
        print("\n生成商品综合评分...")
        generate_product_rates(cursor, conn)
        
    except Exception as e:
        print(f"错误: {e}")
        if conn:
            conn.rollback()
        sys.exit(1)
    finally:
        if cursor:
            cursor.close()
        if conn:
            conn.close()


def generate_product_rates(cursor, conn):
    """生成商品综合评分（用于冷启动推荐）"""
    # 基于评分、评论数、销量计算综合得分
    sql = """
        INSERT INTO product_rate (product_id, rate)
        SELECT 
            id,
            (
                COALESCE(product_rating, 3.0) / 5.0 * 0.4 +
                LEAST(COALESCE(total_reviews, 0) / 100000.0, 1.0) * 0.3 +
                LEAST(COALESCE(purchased_last_month, 0) / 10000.0, 1.0) * 0.3
            ) as computed_rate
        FROM amazon_product
        WHERE status = 1 AND del_flag = '0'
        ON DUPLICATE KEY UPDATE rate = VALUES(rate)
    """
    cursor.execute(sql)
    conn.commit()
    print("商品综合评分生成完成")


def generate_test_ratings(user_count=100):
    """生成测试用户评分数据（用于ALS/LFM算法训练）"""
    import random
    
    conn = None
    cursor = None
    
    try:
        conn = pymysql.connect(**DB_CONFIG)
        cursor = conn.cursor()
        
        # 获取所有商品ID
        cursor.execute("SELECT id FROM amazon_product WHERE status = 1 AND del_flag = '0'")
        product_ids = [row[0] for row in cursor.fetchall()]
        
        if not product_ids:
            print("没有可用的商品数据")
            return
        
        print(f"为 {user_count} 个用户生成测试评分数据...")
        
        # 清空现有评分
        cursor.execute("DELETE FROM user_product_rating")
        conn.commit()
        
        insert_sql = """
            INSERT INTO user_product_rating (user_id, product_id, score, timestamp)
            VALUES (%s, %s, %s, %s)
        """
        
        batch = []
        total_ratings = 0
        
        for user_id in range(1, user_count + 1):
            # 每个用户随机评分5-50个商品
            num_ratings = random.randint(5, 50)
            rated_products = random.sample(product_ids, min(num_ratings, len(product_ids)))
            
            for product_id in rated_products:
                # 生成1-5的评分，偏向高分
                score = round(random.uniform(3.0, 5.0), 1)
                timestamp = int(datetime.now().timestamp()) - random.randint(0, 2592000)  # 30天内
                
                batch.append((user_id, product_id, score, timestamp))
                total_ratings += 1
                
                if len(batch) >= 1000:
                    cursor.executemany(insert_sql, batch)
                    conn.commit()
                    batch = []
        
        if batch:
            cursor.executemany(insert_sql, batch)
            conn.commit()
        
        print(f"生成了 {total_ratings} 条用户评分数据")
        
    except Exception as e:
        print(f"生成测试评分错误: {e}")
        if conn:
            conn.rollback()
    finally:
        if cursor:
            cursor.close()
        if conn:
            conn.close()


if __name__ == '__main__':
    print("=" * 60)
    print("Amazon商品数据导入工具")
    print("=" * 60)
    
    # 导入商品数据
    import_products()
    
    # 生成测试评分数据
    print("\n")
    generate_test_ratings(user_count=100)
    
    print("\n" + "=" * 60)
    print("所有操作完成!")
    print("=" * 60)
