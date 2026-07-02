# 多模态智能图书馆 - Vue3前端

这是多模态智能图书馆管理系统的Vue3前端界面。

## 功能特性

- 🎨 **现代化UI**: 基于 Element Plus 的精美界面
- 🔍 **自然语言检索**: 智能语义搜索
- 📷 **封面识别**: GPT-4o Vision 多模态识别
- 📊 **数据可视化**: 热门图书实时展示
- 📱 **响应式设计**: 适配各种屏幕尺寸

## 技术栈

- **Vue 3** - 渐进式 JavaScript 框架
- **Element Plus** - Vue 3 UI 组件库
- **Vue Router** - 官方路由管理器
- **Axios** - HTTP 客户端
- **Vite** - 下一代前端构建工具

## 快速开始

### 1. 安装依赖

```bash
cd frontend
npm install
```

### 2. 启动开发服务器

```bash
npm run dev
```

访问: http://localhost:5173

### 3. 构建生产版本

```bash
npm run build
```

## 项目结构

```
frontend/
├── src/
│   ├── api/           # API 接口
│   ├── assets/        # 静态资源
│   ├── components/    # 公共组件
│   ├── views/         # 页面视图
│   │   ├── Home.vue              # 首页
│   │   ├── NLPSearch.vue         # 自然语言检索
│   │   ├── VisionReturn.vue      # 封面识别归还
│   │   └── SystemInfo.vue        # 系统架构
│   ├── App.vue        # 根组件
│   └── main.js        # 入口文件
├── index.html
├── package.json
└── vite.config.js
```

## API 接口

前端通过 Vite 代理连接到后端 API (http://127.0.0.1:8000/api)

主要接口:
- `GET /api/search` - 自然语言检索
- `POST /api/vision/cover-return` - 封面识别归还
- `GET /api/books/top10` - 获取热门图书

## 环境要求

- Node.js >= 16
- npm >= 8

## 许可证

MIT
