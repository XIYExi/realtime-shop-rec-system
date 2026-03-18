# aws-rec-boot API 接口文档

> 基础 URL（经网关）：`http://localhost:9901`
> 直连推荐服务：`http://localhost:9902`
> 直连认证服务：`http://localhost:9900`

---

## 通用说明

### 统一响应格式

所有接口（除 `/rec/for-agent`）均返回如下格式：

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": { ... }
}
```

| 字段   | 类型    | 说明                   |
|------|-------|----------------------|
| code | int   | 状态码：200=成功，400/401/500=失败 |
| msg  | string | 提示信息                 |
| data | object/array/null | 响应数据             |

### 认证方式

除登录接口外，所有接口需在请求头携带 JWT Token：

```
Authorization: Bearer <token>
```

---

## 一、认证服务（rec-auth，端口 9900）

### 1.1 用户登录

**POST** `/auth/login`

**请求体（application/json）：**

```json
{
  "username": "admin",
  "password": "123456"
}
```

| 字段       | 类型     | 是否必填 | 说明   |
|----------|--------|------|------|
| username | string | 是    | 用户名  |
| password | string | 是    | 密码   |

**响应体：**

```json
{
  "code": 200,
  "msg": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "userId": 1,
    "username": "admin",
    "tokenType": "Bearer"
  }
}
```

| 字段        | 类型     | 说明        |
|-----------|--------|-----------|
| token     | string | JWT Token |
| userId    | long   | 用户ID      |
| username  | string | 用户名       |
| tokenType | string | Token 类型  |

**错误示例：**

```json
{
  "code": 401,
  "msg": "用户名或密码错误",
  "data": null
}
```

---

### 1.2 用户登出

**POST** `/auth/logout`

**请求头：**

```
Authorization: Bearer <token>
```

**响应体：**

```json
{
  "code": 200,
  "msg": "登出成功",
  "data": null
}
```

---

### 1.3 验证 Token（内部接口）

**GET** `/auth/validate?token=<jwt_token>`

| 参数    | 类型     | 说明                     |
|-------|--------|------------------------|
| token | string | JWT Token（不含 Bearer 前缀） |

**响应体：**

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": true
}
```

---

## 二、推荐算法服务（rec-rec，端口 9902）

### MeetingDTO 响应结构

| 字段          | 类型        | 说明             |
|-------------|-----------|----------------|
| id          | long      | 会议ID           |
| title       | string    | 会议标题           |
| beginTime   | datetime  | 开始时间（yyyy-MM-dd HH:mm:ss） |
| endTime     | datetime  | 结束时间           |
| location    | object    | 地理位置详情（见下方）    |
| url         | string    | 会议封面/直播链接      |
| views       | long      | 浏览量            |
| type        | long      | 会议主题类型ID       |
| status      | long      | 状态（0未开始/1进行中/2已结束） |
| meetingType | long      | 开展类型（1线上/2线下/3混合） |
| createBy    | string    | 创建人            |
| createTime  | datetime  | 创建时间           |
| remark      | string    | 备注             |

**location 字段（MeetingGeoDTO）：**

| 字段               | 类型     | 说明        |
|------------------|--------|-----------|
| id               | long   | 地点ID      |
| country          | string | 国家        |
| formattedAddress | string | 格式化地址     |
| province         | string | 省份        |
| city             | string | 城市        |
| citycode         | string | 城市编码      |
| district         | string | 区县        |
| street           | string | 街道        |
| number           | string | 门牌号       |
| location         | string | 坐标（经度,纬度） |

---

### 2.1 基于内容推荐

**GET** `/rec/content?meetingId=<id>`

**算法说明：**
Spark 离线计算所有会议间的 TF-IDF 余弦相似度，结果写入 MongoDB `content_meeting_rec` 集合。
查询时取与 meetingId 最相似的 Top4，若 MongoDB 无数据则降级为 LLM 统计推荐。

**请求参数：**

| 参数        | 类型   | 是否必填 | 说明         |
|-----------|------|------|------------|
| meetingId | long | 是    | 当前浏览的会议 ID |

**请求头：**

```
Authorization: Bearer <token>
```

**响应体：**

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": [
    {
      "id": 2,
      "title": "全球网络安全研讨会",
      "beginTime": "2025-04-15 10:00:00",
      "endTime": "2025-04-15 17:00:00",
      "location": {
        "id": 2,
        "country": "中国",
        "formattedAddress": "上海市浦东新区陆家嘴金融中心",
        "province": "上海市",
        "city": "上海市",
        "citycode": "021",
        "district": "浦东新区",
        "location": "121.499,31.239"
      },
      "url": "https://example.com/security-conf",
      "views": 2300,
      "type": 2,
      "status": 0,
      "meetingType": 2
    }
  ]
}
```

---

### 2.2 LLM 统计冷启动推荐

**GET** `/rec/llm-static`

**算法说明：**
综合评分 = Softmax(views 归一化 × 0.6 + LLM打分归一化 × 0.4)，取 Top4。
LLM 每天 20:00 定时重新计算，结果存 MySQL `meeting_rate` 表。
适用于：新用户无历史数据的冷启动场景。

**请求头：**

```
Authorization: Bearer <token>
```

**响应体：** 同 2.1，返回 `data: [MeetingDTO × 4]`

---

### 2.3 实时流推荐

**GET** `/rec/stream?userId=<id>`

**算法说明：**
Spark Streaming 消费 Kafka `rec-user-behavior` Topic，实时更新用户兴趣模型，
结果写入 MongoDB `stream rec` 集合（注意 collection 名含空格）。
查询时取 userId 对应的 Top4；若无数据（冷启动），自动降级为 LLM 统计推荐。

**请求参数：**

| 参数     | 类型   | 是否必填 | 说明    |
|--------|------|------|-------|
| userId | long | 是    | 当前用户ID |

**请求头：**

```
Authorization: Bearer <token>
```

**响应体：** 同 2.1，返回 `data: [MeetingDTO × 4]`

---

### 2.4 手动触发会议权重同步

**POST** `/rec/sync-rate`

**说明：**
手动触发 LLM 打分 + Softmax 权重计算流程，更新 `meeting_rate` 表。
正常情况由定时任务（每天 20:00）自动执行，此接口供测试和紧急刷新使用。

**请求头：**

```
Authorization: Bearer <token>
```

**请求体：** 无

**响应体：**

```json
{
  "code": 200,
  "msg": "会议权重同步已触发",
  "data": null
}
```

---

### 2.5 Agent 推荐接口

**GET** `/rec/for-agent?userId=<id>`

**说明：**
供 Agent 模块直接调用，返回实时流推荐结果（不包装 R 格式，直接返回数组）。

**请求参数：**

| 参数     | 类型   | 是否必填 | 说明    |
|--------|------|------|-------|
| userId | long | 是    | 用户 ID |

**响应体（直接返回数组）：**

```json
[
  {
    "id": 1,
    "title": "人工智能发展峰会2025",
    ...
  }
]
```

---

## 三、Kafka 消息格式

### Topic：`rec-user-behavior`

**生产者：** rec-rec 推荐接口调用后自动发送曝光事件
**消费者：** Spark Streaming（外部）消费后更新用户实时兴趣模型

**消息格式（JSON）：**

```json
{
  "userId": 1001,
  "meetingId": 5,
  "eventType": "impression",
  "timestamp": 1742000000000
}
```

| 字段        | 类型     | 说明                              |
|-----------|--------|---------------------------------|
| userId    | long   | 用户ID                            |
| meetingId | long   | 会议ID                            |
| eventType | string | 事件类型：impression=曝光, click=点击, favorite=收藏 |
| timestamp | long   | 事件时间戳（毫秒）                       |

---

## 四、MongoDB 数据格式

### collection: `content_meeting_rec`

Spark 离线计算结果，每个会议对应一条文档：

```json
{
  "meetingId": 1,
  "recs": [
    {"meetingId": 3, "score": 0.92},
    {"meetingId": 2, "score": 0.87},
    {"meetingId": 4, "score": 0.75},
    {"meetingId": 5, "score": 0.63}
  ]
}
```

### collection: `stream rec`

Spark Streaming 实时计算结果，每个用户对应一条文档：

```json
{
  "userId": 1001,
  "recs": [
    {"meetingId": 2, "score": 0.95},
    {"meetingId": 5, "score": 0.88},
    {"meetingId": 1, "score": 0.72},
    {"meetingId": 4, "score": 0.65}
  ]
}
```

---

## 五、错误码说明

| 错误码 | 说明             |
|-----|----------------|
| 200 | 成功             |
| 400 | 请求参数错误         |
| 401 | 未授权（Token 无效/过期） |
| 500 | 服务内部错误         |

---

## 六、服务端口汇总

| 服务        | 端口   | 说明          |
|-----------|------|-------------|
| rec-gateway | 9901 | 网关（统一入口）    |
| rec-auth  | 9900 | 认证服务        |
| rec-rec   | 9902 | 推荐算法核心服务    |
| Nacos     | 8848 | 注册/配置中心     |
| MySQL     | 3306 | 数据库（rec_db） |
| MongoDB   | 27017 | 文档存储        |
| Redis     | 6379 | 缓存          |
| Kafka     | 9092 | 消息中间件       |

---

## 七、Swagger UI

启动各服务后，可访问：

- 推荐服务 Swagger：`http://localhost:9902/swagger-ui.html`
- 认证服务 Swagger：`http://localhost:9900/swagger-ui.html`
- 网关聚合文档：`http://localhost:9901/swagger-ui.html`
