# 智能组队小助手 —— 后端设计与实现指南

> 本文档面向**初学者**，从零讲解如何为该小程序搭建后端，采用经典的 MVC 架构。

---

## 目录

1. [前端代码分析](#1-前端代码分析)
2. [后端技术选型](#2-后端技术选型)
3. [MVC 架构详解](#3-mvc-架构详解)
4. [数据库设计](#4-数据库设计)
5. [API 接口设计](#5-api-接口设计)
6. [企业微信对接方案](#6-企业微信对接方案)
7. [项目目录结构](#7-项目目录结构)
8. [开发步骤（从零开始）](#8-开发步骤从零开始)

---

## 1. 前端代码分析

### 1.1 技术栈

| 技术 | 用途 |
|------|------|
| Vue 3 (Composition API) | 前端框架，使用 `<script setup>` 语法 |
| Vite | 构建工具，开发服务器端口 4001 |
| Tailwind CSS | 原子化 CSS 框架 |
| Axios | HTTP 请求库 |
| Font Awesome | 图标库 |

### 1.2 页面结构

前端是一个**单页面应用 (SPA)**，通过 `activePage` 变量控制页面切换，一共有 **9 个视图**：

```
Page 1: RecruitSquare    → 招聘广场（首页，带搜索和标签筛选）
Page 2: SmartMatch       → 智能匹配（填写匹配条件表单）
Page 3: PersonalCenter   → 个人中心（展示用户信息、技能、获奖）
Page 4: ModifyResume     → 编辑简历（表单编辑基本信息+技能+获奖）
Page 5: Feedback         → 意见反馈
Page 6: MyPublish        → 我的发布（展示自己发布的招募帖）
Page 7: PublishForm      → 发布招募表单
Page 8: MatchResultDetail → 匹配结果详情（展示AI推荐的同学列表）
Page 9: RecruitDetail    → 招募详情（查看某个招募帖的完整信息）
```

页面跳转关系：

```
底部导航栏
├── 招聘广场 (Page 1) ──点击卡片──→ 招募详情 (Page 9)
├── 智能匹配 (Page 2) ──点击匹配──→ 匹配结果 (Page 8)
└── 个人中心 (Page 3)
    ├── 编辑简历 ──→ Page 4
    ├── 我的发布 ──→ Page 6 ──→ 发布表单 (Page 7)
    └── 反馈     ──→ Page 5
```

### 1.3 当前数据流

**重要发现：目前所有数据都是 Mock 数据（假数据），没有真正连接后端。**

- `src/constant/index.js` 中的 `RECRUIT_CARD_LIST` 是硬编码的招募卡片数据
- `SmartMatch.vue` 中的匹配结果 `matchList` 是写死的模拟数据
- `Feedback.vue` 用 `setTimeout` 模拟异步提交
- `MyPublish.vue` 用 `mockData` 数组展示假数据

### 1.4 已有的 API 层（但未生效）

前端已经搭建好了完整的 API 调用框架，只是缺少后端。结构如下：

```
src/api/
├── auth.js      → POST /api/auth/hnust    (登录)
├── resume.js    → GET/PUT /api/resume/*   (简历)
├── publish.js   → POST/GET/DELETE /api/publish/* (招募帖)
├── feedback.js  → POST /api/feedback/send  (反馈)
└── (缺少 index.js — axios 实例配置文件)

src/utils/
├── request.js   → Axios 封装（拦截器、Token、错误处理）
├── storage.js   → localStorage 封装
```

`request.js` 已经配置了：
- 自动在请求头带上 `Authorization: Bearer <token>`
- 统一处理响应格式 `{ success: true, data: {...} }`
- 基础路径 `/api`

---

## 2. 后端技术选型

### 2.1 推荐方案：Node.js + Express + MySQL

**为什么选这个组合？**

| 理由 | 说明 |
|------|------|
| 语言统一 | 前端是 JavaScript，后端也用 JavaScript，初学者不需要学两门语言 |
| 生态成熟 | Express 是最流行的 Node.js 框架，中文教程极多 |
| 学习曲线平缓 | 比 Java Spring、Go 等更容易上手 |
| 企业微信 SDK | 企微官方提供 Node.js SDK，接入方便 |
| 部署简单 | 不需要编译，直接运行 |

### 2.2 技术栈清单

```
后端框架：    Express.js (Node.js)
数据库：      MySQL 8.0
ORM：         Sequelize（把数据库表映射成 JS 对象，不用写 SQL）
认证：        JWT (JSON Web Token)
加密：        bcryptjs（密码哈希）
文件上传：    multer（处理二维码图片）
环境变量：    dotenv（管理数据库密码等敏感信息）
开发工具：    nodemon（代码修改后自动重启服务）
```

### 2.3 备选方案对比

| 方案 | 优点 | 缺点 |
|------|------|------|
| **Node.js + Express**（推荐） | 语言统一、上手快 | 计算密集型任务较弱（本项目不涉及） |
| Python + Flask | 语法简单、AI/算法库丰富 | 前后端语言不统一 |
| Java + Spring Boot | 企业级、性能好 | 学习曲线陡峭，太重 |
| 云开发（微信云托管） | 免运维、自带鉴权 | 灵活性差、锁定平台 |

---

## 3. MVC 架构详解

### 3.1 什么是 MVC？

MVC 是一种经典的代码组织方式，把代码分成三个部分：

```
    用户请求
        │
        ▼
┌──────────────┐
│  Controller   │  ← 控制器：接收请求，决定调用哪个 Model，返回哪个数据
│  (控制器)     │     就像餐厅的服务员，负责接待客人、传菜
└──────┬───────┘
       │ 调用
       ▼
┌──────────────┐
│    Model      │  ← 模型：负责操作数据库（增删改查）
│   (模型)      │     就像餐厅的厨师，负责做出菜品（数据）
└──────┬───────┘
       │ 返回数据
       ▼
┌──────────────┐
│     View      │  ← 视图：展示数据给用户
│   (视图)      │     就像餐厅的餐桌，菜（数据）在这里被展示
└──────────────┘
```

**一句话总结：Controller 调度，Model 取数据，View 展示数据。**

在本项目中，View 就是你已经做好的 Vue 前端页面，我们后端主要负责 **Controller** 和 **Model**。

### 3.2 MVC 在本项目中的落地

以前端"获取招聘广场列表"为例，一次完整的请求流程：

```
[Vue 前端]                         [Express 后端]
   │                                     │
   │  GET /api/publish/list              │
   │ ──────────────────────────────────→ │
   │                                     │ 1. 路由 (Router) 匹配到这条路
   │                                     │ 2. 进入 Controller
   │                                     │    publishController.list()
   │                                     │ 3. Controller 调用 Model
   │                                     │    Publish.findAll()
   │                                     │ 4. Model 查询 MySQL
   │                                     │    SELECT * FROM publishes
   │                                     │ 5. 拿到数据后格式化
   │  { success:true, data: [...] }     │ 6. 返回 JSON 响应
   │ ←────────────────────────────────── │
   │                                     │
   │ 渲染到页面上                         │
```

### 3.3 代码示例：一个完整的 MVC 流程

下面用"获取用户简历"这个需求，展示 MVC 三层的具体代码。

#### Model 层（模型）—— `models/Resume.js`

```javascript
// Model 层：定义数据结构，操作数据库
const { DataTypes } = require('sequelize');
const sequelize = require('../config/database');  // 数据库连接

const Resume = sequelize.define('Resume', {
  // 定义数据库里有什么字段（列）
  userId:    { type: DataTypes.INTEGER, allowNull: false },
  name:      { type: DataTypes.STRING(50), allowNull: false },
  major:     { type: DataTypes.STRING(100) },
  college:   { type: DataTypes.STRING(100) },
  grade:     { type: DataTypes.STRING(20) },
  studentId: { type: DataTypes.STRING(20) },
  gpa:       { type: DataTypes.DECIMAL(3, 2) },
  skills:    { type: DataTypes.TEXT },  // JSON 字符串存储数组
  awards:    { type: DataTypes.TEXT },  // JSON 字符串存储数组
});

module.exports = Resume;
```

#### Controller 层（控制器）—— `controllers/resumeController.js`

```javascript
// Controller 层：处理请求，调用 Model，返回响应
const Resume = require('../models/Resume');

// 获取简历
exports.getResume = async (req, res) => {
  try {
    // req.userId 是登录时保存在 Token 里的用户 ID
    const resume = await Resume.findOne({
      where: { userId: req.userId }
    });

    if (!resume) {
      return res.json({ success: false, message: '简历不存在' });
    }

    // 返回给前端
    res.json({ success: true, data: resume });
  } catch (error) {
    res.status(500).json({ success: false, message: '服务器错误' });
  }
};

// 更新简历
exports.updateResume = async (req, res) => {
  try {
    const { name, major, skills, awards, /* ... */ } = req.body;

    // upsert: 有则更新，无则创建
    await Resume.upsert({
      userId: req.userId,
      name, major, skills, awards, /* ... */
    });

    res.json({ success: true, message: '更新成功' });
  } catch (error) {
    res.status(500).json({ success: false, message: '服务器错误' });
  }
};
```

#### View 层（视图）—— 就是你已有的 Vue 前端

```javascript
// 前端 api/resume.js（已经写好了）
export const resumeApi = {
  getResume: () => apiClient.get('/resume/get'),
  updateResume: (data) => apiClient.put('/resume/update', data),
};
```

### 3.4 MVC 的核心原则（记住这些就行）

1. **Model 只管数据库** —— 不要在里面写请求/响应相关代码
2. **Controller 只管调度** —— 不要在里面写复杂的数据库操作
3. **View 只管展示** —— 后端只返回 JSON 数据，不返回 HTML
4. **胖 Model，瘦 Controller** —— 复杂的业务逻辑放在 Model 里

---

## 4. 数据库设计

### 4.1 ER 图（实体关系）

```
┌──────────────┐       ┌──────────────────┐       ┌──────────────┐
│    User      │ 1───N │    Publish       │       │  Feedback    │
│  (用户表)    │       │   (招募帖表)      │       │  (反馈表)    │
├──────────────┤       ├──────────────────┤       ├──────────────┤
│ id           │       │ id               │       │ id           │
│ openid       │       │ userId (外键)     │       │ userId (外键)│
│ name         │       │ title            │       │ content      │
│ studentId    │       │ desc             │       │ createdAt    │
│ college      │       │ tag              │       └──────────────┘
│ major        │       │ requirements     │
│ ...          │       │ qrcode           │
└──────┬───────┘       │ count            │
       │               │ createdAt        │
       │               └──────────────────┘
       │
       │ 1───1
       ▼
┌──────────────┐       ┌──────────────────┐
│   Resume     │       │   MatchRecord    │
│  (简历表)    │       │  (匹配记录表)     │
├──────────────┤       ├──────────────────┤
│ id           │       │ id               │
│ userId (外键)│       │ userId           │
│ name         │       │ matchParams(JSON)│
│ major        │       │ results (JSON)   │
│ college      │       │ createdAt        │
│ grade        │       └──────────────────┘
│ studentId    │
│ gpa          │
│ scoreRank    │
│ compRank     │
│ skills (JSON)│
│ awards (JSON)│
│ aiSummary    │
└──────────────┘
```

### 4.2 建表 SQL

```sql
-- 1. 用户表
CREATE TABLE users (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  openid     VARCHAR(100) NOT NULL UNIQUE  COMMENT '企业微信用户唯一标识',
  name       VARCHAR(50)  NOT NULL         COMMENT '姓名',
  studentId  VARCHAR(20)                  COMMENT '学号',
  college    VARCHAR(100)                 COMMENT '学院',
  major      VARCHAR(100)                 COMMENT '专业',
  grade      VARCHAR(20)                  COMMENT '年级',
  avatar     VARCHAR(255)                 COMMENT '头像URL',
  created_at DATETIME DEFAULT NOW(),
  updated_at DATETIME DEFAULT NOW() ON UPDATE NOW()
);

-- 2. 简历表（与用户一对一）
CREATE TABLE resumes (
  id              INT AUTO_INCREMENT PRIMARY KEY,
  userId          INT NOT NULL UNIQUE      COMMENT '关联用户ID',
  name            VARCHAR(50)              COMMENT '姓名',
  major           VARCHAR(100)             COMMENT '专业',
  college         VARCHAR(100)             COMMENT '学院',
  grade           VARCHAR(20)              COMMENT '年级',
  studentId       VARCHAR(20)              COMMENT '学号',
  gpa             DECIMAL(3,2)             COMMENT 'GPA',
  scoreRank       VARCHAR(20)              COMMENT '成绩排名 如 1/124',
  comprehensiveRank VARCHAR(20)            COMMENT '综测排名',
  skills          JSON                     COMMENT '技能标签 ["Python","C++"]',
  awards          JSON                     COMMENT '获奖经历 [{"name":"...","level":"...","year":"2025"}]',
  aiSummary       TEXT                     COMMENT 'AI生成的个人总结',
  created_at      DATETIME DEFAULT NOW(),
  updated_at      DATETIME DEFAULT NOW() ON UPDATE NOW(),
  FOREIGN KEY (userId) REFERENCES users(id)
);

-- 3. 招募帖表
CREATE TABLE publishes (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  userId        INT NOT NULL               COMMENT '发布者用户ID',
  title         VARCHAR(200) NOT NULL      COMMENT '招募标题',
  `desc`        TEXT NOT NULL              COMMENT '招募详情描述',
  tag           VARCHAR(20) NOT NULL       COMMENT '标签：竞赛/考研/运动',
  requirements  JSON                       COMMENT '队员要求 [{"content":"熟悉Python"}]',
  qrcode        MEDIUMTEXT                COMMENT '二维码图片 base64',
  user_count    INT DEFAULT 0             COMMENT '已招募人数',
  max_count     INT DEFAULT 3             COMMENT '最大招募人数',
  status        TINYINT DEFAULT 1         COMMENT '1=招募中 0=已结束',
  created_at    DATETIME DEFAULT NOW(),
  updated_at    DATETIME DEFAULT NOW() ON UPDATE NOW(),
  FOREIGN KEY (userId) REFERENCES users(id)
);

-- 4. 反馈表
CREATE TABLE feedbacks (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  userId     INT NOT NULL                  COMMENT '反馈用户ID',
  content    TEXT NOT NULL                 COMMENT '反馈内容',
  created_at DATETIME DEFAULT NOW(),
  FOREIGN KEY (userId) REFERENCES users(id)
);

-- 5. 匹配记录表（记录用户的匹配请求和结果）
CREATE TABLE match_records (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  userId        INT NOT NULL               COMMENT '发起匹配的用户ID',
  category      VARCHAR(20)               COMMENT '类别：竞赛/考研/运动/不限',
  grade         VARCHAR(20)               COMMENT '年级要求',
  college       VARCHAR(100)              COMMENT '学院要求',
  major         VARCHAR(100)              COMMENT '专业要求',
  topic         VARCHAR(200)              COMMENT '主题',
  extra         TEXT                      COMMENT '其他要求',
  results       JSON                      COMMENT '匹配结果快照',
  created_at    DATETIME DEFAULT NOW(),
  FOREIGN KEY (userId) REFERENCES users(id)
);
```

### 4.3 为什么这样设计？

- **User 和 Resume 分开**：用户表存企业微信相关信息（openid），简历表存可编辑的个人资料。这样即使更换登录方式，简历数据不受影响
- **JSON 类型存储 skills/awards**：前端传来的技能标签和获奖经历是不定长的列表，用 JSON 字段比建关联表更灵活
- **qrcode 用 MEDIUMTEXT**：base64 编码的图片可能很长，普通 TEXT（64KB）可能不够
- **MatchRecord 存快照**：匹配结果会随时间变化（用户修改简历后），存一份历史快照方便查看

---

## 5. API 接口设计

### 5.1 接口总览

根据前端已有的 API 模块，需要实现以下接口：

| 方法 | 路径 | 说明 | 需要登录 |
|------|------|------|----------|
| POST | `/api/auth/wecom` | 企业微信登录 | 否 |
| GET  | `/api/user/info` | 获取当前用户信息 | 是 |
| GET  | `/api/publish/list` | 获取招募列表 | 是 |
| POST | `/api/publish/create` | 发布招募帖 | 是 |
| GET  | `/api/publish/my` | 获取我的发布 | 是 |
| DELETE | `/api/publish/:id` | 删除招募帖 | 是 |
| GET  | `/api/resume/get` | 获取我的简历 | 是 |
| PUT  | `/api/resume/update` | 更新简历 | 是 |
| POST | `/api/feedback/send` | 提交反馈 | 是 |
| POST | `/api/match/smart` | 智能匹配 | 是 |

### 5.2 关键接口详情

#### 企业微信登录 —— `POST /api/auth/wecom`

```
请求：
{
  "code": "企业微信 OAuth 授权码"     ← 从小程序获取
}

响应：
{
  "success": true,
  "data": {
    "token": "eyJhbGciOi...",        ← JWT，后续请求都带这个
    "user": {
      "id": 1,
      "name": "张三",
      "studentId": "20240001",
      "college": "计算机科学与工程学院",
      "major": "计算机科学与技术",
      "avatar": "https://..."
    }
  }
}
```

**登录流程**：
1. 小程序端调用 `wx.qy.login()` 获取临时 code
2. 前端把 code 发给后端 `/api/auth/wecom`
3. 后端用 code 调企业微信接口，获取用户 openid
4. 后端查数据库，有则登录，无则创建新用户
5. 后端生成 JWT Token 返回前端
6. 前端存 Token 到 localStorage，后续请求自动带上

#### 智能匹配 —— `POST /api/match/smart`

```
请求：
{
  "category": "竞赛",
  "grade": "大二",
  "college": "计算机科学与工程学院",
  "major": "计算机科学与技术",
  "topic": "数学建模大赛",
  "extra": "需要擅长Python数据分析"
}

响应：
{
  "success": true,
  "data": [
    {
      "name": "刘同学",
      "major": "计算机科学与技术",
      "grade": "大二",
      "skills": ["Python", "C语言", "C++", "数据分析"],
      "awards": ["全国大学生数学竞赛国家级二等奖", "..."],
      "reason": "他熟练掌握多种编程语言...",
      "matchScore": 85          ← 匹配度分数
    },
    // ... 更多匹配结果
  ]
}
```

**匹配算法思路（初期可以很简单）**：
1. 根据 category、grade 等条件筛选简历库
2. 计算技能匹配度（用户技能和招募需求的交集大小）
3. 按匹配度从高到低排序
4. 调用 AI（如通义千问 API）生成推荐理由
5. 返回 Top N 结果

---

## 6. 企业微信对接方案

### 6.1 企业微信小程序 vs 微信小程序

| 对比项 | 微信小程序 | 企业微信小程序 |
|--------|-----------|---------------|
| 登录 API | `wx.login()` | `wx.qy.login()` |
| 用户标识 | openid | openid（企微体系） |
| 用户信息 | 微信昵称/头像 | 企业通讯录姓名/部门 |
| 开发文档 | 微信开放文档 | 企业微信开发者文档 |
| 账号要求 | 微信开发者账号 | 企业微信管理员账号 |
| 适用场景 | C端用户 | 企业内部/学校场景 |

**你们的场景（湖南科技大学学生组队）非常适合企业微信，因为：**
- 学校可以用企业微信管理学生通讯录
- 登录即可获取真实姓名、学号、学院等信息，不需要用户手填
- 天然具备身份认证（学生/老师），防止校外人员

### 6.2 企业微信登录时序图

```
[小程序]                    [后端]                      [企业微信API]
   │                          │                             │
   │ 1. wx.qy.login()        │                             │
   │    获取 code             │                             │
   │                          │                             │
   │ 2. POST /api/auth/wecom │                             │
   │    { code: "xxx" }      │                             │
   │ ──────────────────────→ │                             │
   │                          │ 3. 用 code 换用户信息       │
   │                          │ GET /cgi-bin/user/getuserinfo│
   │                          │ ──────────────────────────→ │
   │                          │ ←───── openid + userid ──── │
   │                          │                             │
   │                          │ 4. 查/创建本地用户记录       │
   │                          │ 5. 生成 JWT Token           │
   │                          │                             │
   │ ←── { token, user } ──── │                             │
   │                          │                             │
   │ 6. 保存 token            │                             │
   │    后续请求带 Authorization: Bearer token               │
```

### 6.3 企业微信关键配置

在后端 `.env` 文件中配置：

```env
# 企业微信配置
WECOM_CORP_ID=ww1234567890abcdef      # 企业ID
WECOM_AGENT_ID=1000001                # 应用AgentId
WECOM_SECRET=your_app_secret_here     # 应用Secret
```

后端用这些配置调用企微 API 的核心代码：

```javascript
// utils/wecom.js —— 企业微信工具函数
const axios = require('axios');

// 用临时 code 换取用户 openid
async function getUserInfoByCode(code) {
  // 先获取 access_token
  const tokenRes = await axios.get(
    `https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=${CORP_ID}&corpsecret=${SECRET}`
  );
  const accessToken = tokenRes.data.access_token;

  // 再拿 code 换用户信息
  const userRes = await axios.get(
    `https://qyapi.weixin.qq.com/cgi-bin/user/getuserinfo?access_token=${accessToken}&code=${code}`
  );

  return userRes.data;  // { UserId, OpenId, DeviceId }
}
```

---

## 7. 项目目录结构

后端的推荐目录结构：

```
server/
├── app.js                    ← 应用入口，启动服务
├── package.json              ← 项目依赖
├── .env                      ← 环境变量（数据库密码、企微密钥等，不要提交Git）
├── .env.example              ← 环境变量模板（可以提交Git）
│
├── config/
│   └── database.js           ← 数据库连接配置
│
├── models/                   ← ★ Model 层：定义数据表结构
│   ├── User.js
│   ├── Resume.js
│   ├── Publish.js
│   ├── Feedback.js
│   └── MatchRecord.js
│
├── controllers/              ← ★ Controller 层：处理请求逻辑
│   ├── authController.js     ← 登录、注册
│   ├── publishController.js  ← 招募帖 CRUD
│   ├── resumeController.js   ← 简历 CRUD
│   ├── feedbackController.js ← 反馈
│   └── matchController.js    ← 智能匹配
│
├── routes/                   ← 路由：URL 到 Controller 的映射
│   ├── index.js              ← 路由汇总
│   ├── auth.js
│   ├── publish.js
│   ├── resume.js
│   ├── feedback.js
│   └── match.js
│
├── middleware/                ← 中间件：请求管道中的处理环节
│   ├── auth.js               ← JWT 认证中间件（最常用）
│   └── errorHandler.js       ← 全局错误处理
│
└── utils/                    ← 工具函数
    ├── wecom.js              ← 企业微信 API 调用封装
    └── ai.js                 ← AI 推荐理由生成（调用通义千问等）
```

### 中间件是什么？（初学者必读）

中间件是 Express 的核心概念。你可以把它理解为**请求处理管道中的一个个检查站**：

```
请求 → [中间件1: 打印日志] → [中间件2: 验证Token] → [中间件3: 处理请求] → 响应
```

本项目最重要的中间件是 **auth 中间件**，用于验证用户是否登录：

```javascript
// middleware/auth.js —— JWT 认证中间件
const jwt = require('jsonwebtoken');

module.exports = (req, res, next) => {
  // 1. 从请求头里取出 Token
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1]; // "Bearer xxx" → "xxx"

  if (!token) {
    return res.status(401).json({ success: false, message: '请先登录' });
  }

  // 2. 验证 Token 是否有效
  try {
    const decoded = jwt.verify(token, process.env.JWT_SECRET);
    req.userId = decoded.userId;  // 把用户ID挂在 req 上，后续 Controller 可以直接用
    next();  // 放行，进入下一个环节
  } catch (error) {
    return res.status(401).json({ success: false, message: 'Token已过期，请重新登录' });
  }
};
```

在路由里使用：

```javascript
// routes/resume.js
const auth = require('../middleware/auth');
const resumeController = require('../controllers/resumeController');

router.get('/get', auth, resumeController.getResume);
//                  ↑ 先过 auth 中间件验证登录，才能进入 getResume
```

---

## 8. 开发步骤（从零开始）

### 第一步：环境准备

```bash
# 1. 安装 Node.js（如果没装）
# 下载地址：https://nodejs.org/ （选 LTS 版本，18.x 或 20.x）

# 2. 安装 MySQL（如果没装）
# Windows: 下载 MySQL Installer
# Mac: brew install mysql

# 3. 创建项目目录
mkdir server
cd server

# 4. 初始化项目
npm init -y

# 5. 安装依赖
npm install express sequelize mysql2 jsonwebtoken bcryptjs cors dotenv
npm install -D nodemon

# 6. 创建入口文件
touch app.js
```

### 第二步：搭建 Express 骨架

创建 `app.js`：

```javascript
const express = require('express');
const cors = require('cors');
require('dotenv').config();

const app = express();

// 中间件
app.use(cors());                    // 允许跨域请求
app.use(express.json({ limit: '10mb' }));  // 解析 JSON 请求体（调大限制以支持二维码base64）

// 路由
const routes = require('./routes');
app.use('/api', routes);

// 启动服务
const PORT = process.env.PORT || 3000;
app.listen(PORT, () => {
  console.log(`后端服务已启动：http://localhost:${PORT}`);
});
```

### 第三步：配置数据库

创建 `config/database.js`：

```javascript
const { Sequelize } = require('sequelize');

const sequelize = new Sequelize(
  process.env.DB_NAME,      // 数据库名
  process.env.DB_USER,      // 用户名
  process.env.DB_PASSWORD,  // 密码
  {
    host: process.env.DB_HOST || 'localhost',
    dialect: 'mysql',
    logging: false,  // 设为 true 可以看到执行的 SQL 语句
  }
);

module.exports = sequelize;
```

创建 `.env` 文件：

```env
PORT=3000
DB_NAME=team_match
DB_USER=root
DB_PASSWORD=your_password
DB_HOST=localhost
JWT_SECRET=your_jwt_secret_key_here
WECOM_CORP_ID=your_corp_id
WECOM_SECRET=your_app_secret
```

### 第四步：定义 Model

参考第 4 节的建表 SQL，用 Sequelize 逐个定义 Model。

### 第五步：编写 Controller

参考第 3.3 节的示例，逐个编写控制器。

### 第六步：编写路由

把 URL 和 Controller 关联起来。

### 第七步：测试

```bash
# 启动后端
npx nodemon app.js

# 用 Postman 或 curl 测试接口
curl http://localhost:3000/api/publish/list
```

### 第八步：前后端联调

修改前端的 `vite.config.js`，添加代理配置，让前端请求转发到后端：

```javascript
// vite.config.js
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 4001,
    proxy: {
      '/api': {
        target: 'http://localhost:3000',  // 后端地址
        changeOrigin: true,
      }
    }
  }
});
```

这样前端发起的 `/api/xxx` 请求会自动转发到 `http://localhost:3000/api/xxx`，避免跨域问题。

---

## 附录：常见问题

### Q1: MVP 阶段最少需要实现哪些接口？

最少需要 **4 个接口**就能让核心流程跑通：

| 接口 | 原因 |
|------|------|
| `POST /api/auth/wecom` | 没有登录，后面都做不了 |
| `GET /api/publish/list` | 首页需要展示招募列表 |
| `POST /api/publish/create` | 核心功能：发布招募 |
| `GET /api/resume/get` + `PUT /api/resume/update` | 个人中心需要展示和编辑简历 |

### Q2: 数据库密码等敏感信息怎么处理？

- 放在 `.env` 文件中
- `.env` 文件必须加入 `.gitignore`，**绝对不能提交到 Git**
- 可以创建一个 `.env.example` 作为模板（不含真实密码），可以提交

### Q3: 怎么部署上线？

初学阶段建议使用：
- **数据库**：云数据库 MySQL（阿里云/腾讯云都有学生价）
- **后端服务**：买个最低配云服务器（2核2G），用 PM2 管理 Node 进程
- **或者**：使用微信云托管（免运维，但需要了解 Docker）

### Q4: 智能匹配的 AI 算法怎么实现？

初期不需要复杂的机器学习，可以这样：

1. **标签匹配**：用户技能 ∩ 招募需求 → 交集越大，匹配度越高
2. **AI 推荐理由**：调用通义千问/文心一言 API，把用户简历和招募需求发给 AI，让它生成推荐理由
3. 后期有数据了，可以考虑协同过滤等推荐算法

---

> 有问题随时问，祝开发顺利！
