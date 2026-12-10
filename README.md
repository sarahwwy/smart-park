# SmartPark 智慧停车全栈系统

基于 **Spring Boot 3 + Vue 3 + Uniapp + MySQL 8.0** 的智慧停车 Monorepo 全栈项目，涵盖 **车牌 OCR 识别 · 地图找车位 · ECharts 经营看板 · 智能车位预约 · 自动计费与月卡/优惠券抵扣** 完整闭环。

## 项目结构

```text
smart-park/
├── sql/                        # MySQL 8.0 16张核心表结构与演示种子数据
│   ├── 01_schema.sql
│   └── 02_seed.sql
├── smartpark-backend/          # Spring Boot 3.3 + MyBatis-Plus 后端服务 (JDK 17+)
├── smartpark-admin/            # Vue 3 + TypeScript + Element-Plus + ECharts 管理后台
├── smartpark-mp/               # Uniapp (Vue 3 + Vite) 微信小程序 / H5 用户端
├── docker-compose.yml          # MySQL 8.0 + Redis 7 一键本地依赖
└── .env.example                # 环境变量配置模板
```

## 核心技术选型

| 模块 | 技术栈 | 说明 |
| :--- | :--- | :--- |
| 后端服务 | Spring Boot 3.3 + MyBatis-Plus 3.5 + JWT + SpringDoc | JDK 17+，统一响应、全局异常、双端角色鉴权 |
| 车牌 OCR | 策略模式 (`mock` / `baidu` / `aliyun`) | 支持百度智能云与阿里云车牌识别，默认 `mock` 零密钥启动 |
| 支付通道 | 策略模式 (`BALANCE` / `WECHAT_SIMULATED`) | 钱包余额原子扣款 + 模拟微信支付确认（零商户号演示闭环） |
| 管理后台 | Vue 3 + Vite + TypeScript + Element-Plus + ECharts 5 | 7 大一级模块导航与自适应图表组件 |
| 用户小程序 | Uniapp (Vue 3 + Vite) + Pinia + ColorUI 风格样式 | 支持微信小程序与 H5 多端编译 |
| 数据存储 | MySQL 8.0 (16 张业务表) + Redis 7 | 含乐观锁防并发预约、空间经纬度距离计算 |

## 快速开始

### 1. 启动数据库与 Redis

```bash
cp .env.example .env
docker compose up -d
```

MySQL 启动时会自动执行 `sql/01_schema.sql` 与 `sql/02_seed.sql` 初始化 `smartparking` 数据库。

### 2. 启动后端服务

```bash
cd smartpark-backend
mvn spring-boot:run
```

- 后端默认端口：`http://localhost:8080`
- OpenAPI 文档：`http://localhost:8080/swagger-ui.html`
- 切换云车牌 OCR：设置 `OCR_PROVIDER=baidu`（配合 `BAIDU_OCR_API_KEY` / `BAIDU_OCR_SECRET_KEY`）或 `OCR_PROVIDER=aliyun`（配合 `ALIYUN_OCR_APPCODE`）。

### 3. 启动管理后台

```bash
cd smartpark-admin
pnpm install
pnpm dev
```

### 4. 启动小程序端（H5 或微信小程序）

```bash
cd smartpark-mp
pnpm install
pnpm dev:h5         # 浏览器预览 H5
# 或 pnpm dev:mp-weixin 生成微信小程序 dist 导入微信开发者工具
```
