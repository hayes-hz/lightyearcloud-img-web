# lycimg-web（网页版）

光年云图 LightyearCloud 的网页版，基于已完成的演示版 `index.html` 扩展。

## 技术栈

- 单页 HTML + TailwindCSS CDN + Font Awesome 6.4 + IndexedDB（本地存储）
- 沿用原项目暗色 / 亮色主题、背景材质切换、价格页等全部设计
- 登录鉴权：localStorage 演示模式（后端接入后替换为真实接口）

## 本次新增（v0.5.2-web）

- **登录页**：左右布局，左侧 storyset 插画 + 品牌标语，右侧登录表单（邮箱/密码/记住我/忘记密码/注册）
- **导航图标**：上传（cloud-arrow-up）、图库（images）、历史（clock-rotate-left）、API（code）、价格（tags），桌面端与移动端均已添加
- **用户菜单**：登录后右上角显示用户头像 + 邮箱，下拉含「个人中心」「退出登录」
- **鉴权流程**：未登录强制显示登录页，登录后进入主应用，退出后返回登录页，状态持久化

## 目录结构

```
lycimg-web/
├─ index.html              # 网页版主文件（含登录页 + 全部功能）
├─ assets/
│  └─ login-illustration.svg  # 来自 storyset.com 的登录页插画（Mobile login-rafiki）
└─ README.md
```

## 运行方式

直接双击 `index.html` 即可在浏览器中打开（无需构建）。

## 验证清单

- [x] 登录页左右布局渲染正常
- [x] storyset 插画加载正常
- [x] 登录 → 进入主应用，导航图标显示
- [x] 用户菜单下拉正常
- [x] 退出登录 → 返回登录页
- [x] 刷新页面保持登录状态
- [x] 原有上传 / 图库 / 历史 / API / 价格功能不受影响
