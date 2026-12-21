# 光年云图 LightyearCloud

[![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](https://github.com/the-shop/mitnc/blob/main/LICENSE)

功能强于星云图（starimg.vip）的自建图片托管平台。

- **当前版本**：0.6.0（2026-09-17）
- **产品定位**：极速图片托管，支持批量上传、永久外链、图库管理、二维码分享与 API 接入
- **源码与后端**：`D:\y2016\workspace\Vibecoding_space\lightyearimg\`（早期版本），本仓库已补齐可运行的前后端源码工程

## 目录结构

```
lightyearcloud-img-web/
├─ README.md          # 本文件
├─ 数据库设计.md       # 13 张表的字段设计说明（v0.5.2）
├─ docs/              # 项目文档
│  ├─ 更新日志.md
│  └─ 功能特性.md
├─ server/            # 【后端源码】Spring Boot 4 + JdbcTemplate + MySQL 8
│  ├─ pom.xml
│  ├─ src/main/java/com/lightyearcloud/lycimg/
│  │  ├─ LycimgApplication.java    # 启动入口
│  │  ├─ common/                   # Result / BizException / 全局异常 / 当前用户
│  │  ├─ config/                   # JWT、鉴权拦截器、CORS、上传目录映射
│  │  ├─ entity/                   # User / Image / Album / Plan / UserLevel / UsageLog
│  │  ├─ dao/                      # JdbcTemplate 数据访问
│  │  ├─ dto/                      # 请求与视图对象
│  │  ├─ service/                  # 鉴权 / 图片 / 分类 / 统计业务逻辑
│  │  └─ controller/               # /api/auth、/api/images、/api/albums、/api/plans、/api/stats
│  ├─ src/main/resources/
│  │  ├─ application.yml           # 数据库、JWT、上传目录配置
│  │  └─ static/                   # 前端构建产物（由 web 工程 build 输出）
│  └─ uploads/                     # 图片落盘目录（运行时生成，映射为 /files/**）
├─ web/               # 【前端源码】Vite 7 + Vue 3 + Tailwind v4
│  ├─ package.json / vite.config.js
│  └─ src/
│     ├─ api/         # 请求封装与接口定义（相对路径 /api，跨端友好）
│     ├─ components/  # 图标、图片详情灯箱
│     ├─ composables/ # useAuth / useToast
│     ├─ router/      # hash 路由（Electron / WebView 直接可用）
│     ├─ utils/       # 格式化、浏览器端压缩与水印
│     └─ views/       # 登录、上传、图库、价格、个人中心
├─ sql/               # 数据库脚本（建库建表 + 预置数据 + 测试数据）
├─ lycimg-web/        # 单页原型（纯前端 + IndexedDB，双击即用，无需后端）
├─ dist/              # 历史 Vue 构建产物（旧版，保留备查）
├─ start-dev.bat      # 一键启动开发环境（后端 8080 + 前端 5173）
└─ build-all.bat      # 一键构建前后端一体部署包（jar 内置前端）
```

## 快速开始

### 方式一：单页原型（零依赖）

双击 `lycimg-web/index.html`，数据存浏览器 IndexedDB，适合演示与离线使用。

### 方式二：前后端一体（推荐）

1. **初始化数据库**（MySQL 5.7 / 8.0）
   ```bash
   mysql -u root -p < sql/光年云图数据库初始化脚本.sql
   ```
2. **启动开发环境**：双击 `start-dev.bat`
   - 后端：`http://127.0.0.1:8080`（Spring Boot）
   - 前端：`http://127.0.0.1:5173`（Vite 热更新，已代理 /api 与 /files）
3. **构建部署包**：双击 `build-all.bat`，产出 `server/target/lycimg-server.jar`
   ```bash
   java -jar server/target/lycimg-server.jar   # 单端口 8080 同时提供页面与接口
   ```

数据库与上传目录均支持环境变量覆盖（无需改代码）：

| 变量 | 说明 | 默认值 |
|---|---|---|
| `MYSQL_HOST` / `MYSQL_PORT` / `MYSQL_DB` | 数据库地址 / 端口 / 库名 | localhost / 3306 / lightyearcloud |
| `MYSQL_USER` / `MYSQL_PASSWORD` | 数据库账号 / 口令 | root / 必填（仓库不存明文） |
| `LYCIMG_JWT_SECRET` | JWT 签名密钥（生产必改） | 内置开发密钥 |
| `LYCIMG_UPLOAD_DIR` | 图片落盘目录 | `./uploads` |

## 接口一览（v0.6.0）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | 注册（用户名 3~50 位、密码 ≥6 位） |
| POST | `/api/auth/login` | 登录，返回 JWT 与用户信息 |
| GET | `/api/auth/me` | 当前用户（校验 token） |
| POST | `/api/images/upload` | 上传单张（multipart：file / private / compressed / albumId） |
| GET | `/api/images` | 列表（albumId / visibility / search / sort / page / size） |
| GET | `/api/images/{id}` | 详情 |
| PATCH | `/api/images/{id}` | 重命名 / 移动分类（albumId=0 回默认）/ 切换私密 |
| DELETE | `/api/images/{id}` | 软删除 |
| POST | `/api/images/batch-delete` | 批量删除 |
| POST | `/api/images/batch-move` | 批量移动分类 |
| GET / POST / DELETE | `/api/albums` | 分类列表 / 新建 / 删除 |
| GET | `/api/plans` | 上架套餐 |
| GET | `/api/stats` | 个人用量统计 |
| GET | `/files/{filename}` | 图片直链（静态映射） |

统一响应：`{ "code": 0, "msg": "ok", "data": ... }`，`code != 0` 即为业务失败。

## 各版本说明

| 目录 | 说明 | 运行方式 |
|---|---|---|
| `server/` + `web/` | 前后端分离源码工程，跨平台基座（Web / 桌面 / 小程序共用同一套 REST API） | `start-dev.bat` |
| `lycimg-web/` | 单页原型，数据存浏览器本地，无需后端 | 双击 `index.html` |
| `dist/` | 早期 Vue 构建产物，保留备查 | — |

### 跨平台扩展说明

- **接口层**：所有端共用 `/api/**` REST 接口，图片直链为 `/files/**`；请求基地址集中在 [request.js](web/src/api/request.js)，非 Web 端只需改这一处或注入 `VITE_API_BASE`。
- **桌面端（Electron）**：可直接加载 `web` 构建产物（已采用 hash 路由，`file://` 下可用），或指向远程后端。
- **移动端 / 小程序**：建议复用同一套接口，用 uni-app 等框架重写视图层（原 README 规划的 `lycimg-uniapp/` 未在此次交付范围内）。
- 服务端已开启全局 CORS，便于各端直连调试；生产环境请把 `allowedOriginPatterns` 收敛为白名单。

## 核心功能

拖拽 / 粘贴批量上传（≤50 张 / 20MB）、浏览器端智能压缩与平铺水印、PNG 透明保留、哈希秒传、分类与私密筛选、多选批量删除与移动、图片详情灯箱（翻页 / 重命名 / 移动 / 私密）、软删除、套餐与用量统计、JWT 鉴权、统一异常与响应结构、单端口一体化部署。

详见 [docs/功能特性.md](docs/功能特性.md)。

## 支付方式

- **类型**：微信支付 · **native 扫码支付**（Pricing 页套餐购买场景，全流程下单 → 支付回调 → 主动查单）。
- **现状**：mock 支付。套餐下单后本地直接置为支付成功并开通对应用户等级，不请求微信真实接口。
- **接真实支付**：配置商户号 mchid、API v3 密钥、商户证书与回调地址，后端下单返回 code_url，前端生成二维码供扫码。
