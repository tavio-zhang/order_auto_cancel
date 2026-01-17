基于 Spring Boot + RabbitMQ 延时队列实现的订单超时自动取消Demo。

## 📋 项目简介

本项目实现了一个电商订单自动取消功能，使用 RabbitMQ 的延时队列插件（rabbitmq_delayed_message_exchange）实现订单超时未支付自动取消，
并采用递增延迟检查机制（类似看门狗机制）。

## 工作流程

### 订单创建流程

<img src="./img/create_order_flow.png" alt="订单创建流程图" />

### 订单取消流程

<img src="./img/order_cancel_flow.png" alt="订单取消流程图" />

### 核心功能

- 创建订单并扣减库存
- 模拟支付功能
- 订单超时自动取消（递增延迟检查机制）
- 取消订单后自动恢复库存
- 消息可靠性保证（消息持久化 + 本地消息表兜底）

### 技术栈

- Java 21
- Spring Boot 3.5.9
- RabbitMQ 3.12 + 延时队列插件
- MySQL 8.0
- MyBatis
- Docker & Docker Compose

## 快速开始

### 1. 前置环境：使用 Docker Compose（推荐），使用本地环境跳过

```bash
# 启动 MySQL 和 RabbitMQ
docker-compose up -d
```

### 2. 创建订单

```bash
POST /api/orders/create

{
    "userId": "3",
    "productId": "1001",
    "amount": "11.11"
}
```

**响应示例：**

```json
{
  "code": 200,
  "message": "success",
  "data": "http://localhost:8080/api/pay/pay_270890304040079361",
  "timestamp": 1768652481394
}
```

### 3. 模拟支付

```bash
GET /api/pay/pay_{payNo}
```

## 延迟检查策略

系统采用递增延迟检查机制，默认配置如下（可在 `RabbitMQConfig.java` 中调整）：

| 检查次数 | 延迟时间 | 累计时间 |
|---------|---------|---------|
| 1-4 | 20秒 | 80秒 |
| 5-8 | 25秒 | 180秒 |
| 9-10 | 30秒 | 240秒 |
| 11-12 | 60秒 | 360秒 |
| 13-14 | 2分钟 | 600秒 |
| 15-18 | 5分钟 | 1800秒 |

**总计约30分钟后，订单将被强制取消。**

> 注意：测试环境默认只配置了2个20秒的延迟级别，方便快速测试。

## 项目结构

```
src/main/java/com/demo/om/
├── common/                        
│   ├── ApiException.java         # 业务异常类
│   ├── ApiResp.java              # 统一响应格式
│   ├── GlobalExceptionHandler.java # 全局异常处理器
│   └── MultiDelayMessage.java    # 延迟消息封装类
├── config/
│   └── RabbitMQConfig.java       # RabbitMQ 配置
├── consumer/
│   └── MsgConsumer.java          # 消息消费者
├── order/                        # 订单服务
├── task/
│   └── MessageRetryTask.java     # 消息重试定时任务
└── util/
    └── SnowflakeIdUtil.java      # 雪花算法ID生成器
```
