# 智能组队小助手 —— Spring Boot 后端设计与实现指南

> 本文档面向**初学者**，从零讲解如何用 Spring Boot 为该小程序搭建后端，采用经典的 MVC 分层架构。

---

## 目录

1. [前端代码分析](#1-前端代码分析)
2. [后端技术选型（Spring Boot）](#2-后端技术选型spring-boot)
3. [Spring Boot 的 MVC 分层架构](#3-spring-boot-的-mvc-分层架构)
4. [数据库设计](#4-数据库设计)
5. [完整代码：从 Entity 到 Controller](#5-完整代码从-entity-到-controller)
6. [API 接口设计](#6-api-接口设计)
7. [企业微信对接方案](#7-企业微信对接方案)
8. [项目目录结构](#8-项目目录结构)
9. [拦截器与统一返回格式](#9-拦截器与统一返回格式)
10. [开发步骤（从零开始）](#10-开发步骤从零开始)

---

## 1. 前端代码分析

### 1.1 当前技术栈

| 技术 | 用途 |
|------|------|
| Vue 3 (Composition API) | 前端框架，使用 `<script setup>` 语法 |
| Vite | 构建工具，开发服务器端口 4001 |
| Tailwind CSS | 原子化 CSS 框架 |
| Axios | HTTP 请求库 |
| Font Awesome | 图标库 |

### 1.2 页面结构

前端是一个**单页面应用 (SPA)**，通过 `activePage` 变量控制页面切换，共 **9 个视图**：

```
Page 1: RecruitSquare     → 招聘广场（首页，带搜索和标签筛选）
Page 2: SmartMatch        → 智能匹配（填写匹配条件表单）
Page 3: PersonalCenter    → 个人中心（展示用户信息、技能、获奖）
Page 4: ModifyResume      → 编辑简历（表单编辑基本信息+技能+获奖）
Page 5: Feedback          → 意见反馈
Page 6: MyPublish         → 我的发布（展示自己发布的招募帖）
Page 7: PublishForm       → 发布招募表单
Page 8: MatchResultDetail → 匹配结果详情（展示AI推荐的同学列表）
Page 9: RecruitDetail     → 招募详情（查看某个招募帖的完整信息）
```

### 1.3 当前数据流

**重要：目前所有数据都是 Mock（假数据），没有真正连接后端。**

- `src/constant/index.js` — 硬编码的招募卡片数据
- `SmartMatch.vue` 的 `matchList` — 写死的模拟匹配结果
- `Feedback.vue` — 用 `setTimeout` 模拟异步提交
- `MyPublish.vue` — 用 `mockData` 展示假数据

### 1.4 已有的前端 API 层

前端已经搭建好了 API 调用框架，**和后端用什么技术无关**（无论 Node.js 还是 Spring Boot，前端的调用方式完全一样）：

```
src/api/
├── auth.js      → POST /api/auth/wecom     (登录)
├── resume.js    → GET/PUT /api/resume/*    (简历)
├── publish.js   → POST/GET/DELETE /api/publish/* (招募帖)
├── feedback.js  → POST /api/feedback/send   (反馈)

src/utils/
├── request.js   → Axios 封装（拦截器、Token、错误处理）
└── storage.js   → localStorage 封装
```

`request.js` 已配置：
- 请求头自动带 `Authorization: Bearer <token>`
- 统一处理响应格式 `{ success: true, data: {...} }`
- 基础路径 `/api`

---

## 2. 后端技术选型（Spring Boot）

### 2.1 一句话解释：Spring Boot 是什么？

Spring Boot 是 Java 生态里最流行的 Web 后端框架。你只需要写很少的配置和注解，它就能跑起来一个 HTTP 服务，接收前端请求、操作数据库、返回 JSON 数据。

**和 Node.js Express 做的是同一件事，只是用 Java 写的。**

### 2.2 技术栈清单

| 技术 | 版本 | 干什么用的 |
|------|------|-----------|
| **Spring Boot** | 3.x | Web 框架，项目的骨架 |
| **MyBatis-Plus** | 3.5.x | ORM 框架（操作数据库，不用手写 SQL） |
| **MySQL** | 8.0 | 关系型数据库 |
| **Spring Security** | — | 安全框架（这里主要用 JWT 做登录验证） |
| **jjwt** | 0.12.x | 生成和验证 JWT Token |
| **Hutool** | 5.8.x | Java 工具库（HTTP 请求、JSON 处理等） |
| **Lombok** | — | 省去 getter/setter/构造器样板代码 |
| **Maven** | 3.x | 项目构建和依赖管理（类似前端的 npm） |
| **JDK** | 17 | Java 运行环境 |

### 2.3 为什么选 MyBatis-Plus 而不是其他 ORM？

```
你的需求                          用 MyBatis-Plus 的做法
────────────────────────────────────────────────────────────
查所有招募帖          →   publishMapper.selectList(null)
根据用户ID查简历       →   resumeMapper.selectOne(wrapper.eq("user_id", userId))
创建新招募帖           →   publishMapper.insert(publish)
更新简历               →   resumeMapper.updateById(resume)
获取"我发布的帖子"      →   publishMapper.selectList(wrapper.eq("user_id", myId))
```

**核心优势：常见的增删改查一行代码搞定，复杂查询可以自己写 SQL。**

MyBatis-Plus 比 JPA 更简单直观，是国内 Spring Boot 项目的事实标准。

### 2.4 新手接触 Spring Boot 最常见的困惑

| 困惑 | 解答 |
|------|------|
| "Spring Boot 和 Spring 是同一个东西吗？" | Spring 是基础框架，Spring Boot 是在 Spring 之上封装的快速启动器。你现在只需要学 Spring Boot |
| "@Autowired 是干什么的？" | 自动帮你 new 对象，不用手动创建，Spring 容器帮你管理 |
| "@RestController 是什么意思？" | 告诉 Spring：这个类是一个控制器，方法的返回值直接写成 JSON 返回给前端 |
| "注解太多了记不住怎么办？" | 先记住 5 个就好，后面慢慢加：`@RestController`、`@RequestMapping`、`@GetMapping`、`@PostMapping`、`@Autowired` |
| "application.yml 是什么？" | 等同于 Node.js 的 `.env` 文件，放配置信息（数据库密码等） |

---

## 3. Spring Boot 的 MVC 分层架构

### 3.1 Spring Boot 的代码分层

和 Node.js 一样遵循 MVC 思想，但 Spring Boot 的分层更清晰，文件夹分得更多：

```
                    用户请求
                        │
                        ▼
┌──────────────────────────────────────────────┐
│              Controller 层                    │
│  (控制器：接待请求，校验参数，调用 Service)       │
│  @RestController                             │
│  只管"接待"和"返回"，不要写业务逻辑             │
└──────────────────┬───────────────────────────┘
                   │ 调用
                   ▼
┌──────────────────────────────────────────────┐
│              Service 层                       │
│  (服务层：处理业务逻辑)                         │
│  @Service                                    │
│  比如"智能匹配"的算法就写在这里                  │
└──────────────────┬───────────────────────────┘
                   │ 调用
                   ▼
┌──────────────────────────────────────────────┐
│              Mapper 层                        │
│  (数据访问层：操作数据库)                       │
│  @Mapper                                     │
│  就是以前的 Model 层，只和数据库打交道            │
└──────────────────┬───────────────────────────┘
                   │
                   ▼
┌──────────────────────────────────────────────┐
│              MySQL 数据库                      │
└──────────────────────────────────────────────┘
```

**Controller → Service → Mapper → Database，数据流向永远是这个方向，不要反过来。**

### 3.2 和 Node.js MVC 的对应关系

| Node.js | Spring Boot | 职责 |
|---------|-------------|------|
| Controller | **Controller** (`@RestController`) | 处理请求/响应 |
| 写在 Controller 里的业务逻辑 | **Service** (`@Service`) | 业务逻辑（新增，Node.js 版本没分开） |
| Model (Sequelize) | **Mapper** (`@Mapper`) + **Entity** | 数据库操作 + 数据表映射 |
| — | **Entity** (`@Data`) | 对应数据库里的一行数据（一个 Java 对象） |

Spring Boot 多了一个 **Service 层**，把业务逻辑从 Controller 中抽出来。这样 Controller 只管请求接收和响应返回，Service 管业务规则，Mapper 管数据库，各司其职。

### 3.3 一次完整请求的具体流程

以前端发起"获取我的简历"请求为例，追踪代码的执行路径：

```
前端请求: GET /api/resume/get
    │
    ▼
1. ResumeController.getResume()
   @GetMapping("/get")
   → req.userId 从拦截器获取当前登录用户ID
   → 调用 resumeService.getByUserId(userId)
    │
    ▼
2. ResumeServiceImpl.getByUserId(userId)
   → 可以做业务判断，比如"没有简历则创建空简历"
   → 调用 resumeMapper.selectOne(wrapper)
    │
    ▼
3. ResumeMapper.selectOne(wrapper)
   → MyBatis-Plus 自动生成 SQL：
   → SELECT * FROM resumes WHERE user_id = ?
   → 返回 Java 对象
    │
    ▼
4. 数据原路返回：
   Service → Controller → JSON 响应 → 前端
```

---

## 4. 数据库设计

### 4.1 ER 图（实体关系）

```
┌──────────────┐       ┌──────────────────┐       ┌──────────────┐
│    User      │ 1───N │    Publish       │       │  Feedback    │
│  (用户表)    │       │   (招募帖表)      │       │  (反馈表)    │
├──────────────┤       ├──────────────────┤       ├──────────────┤
│ id           │       │ id               │       │ id           │
│ openid       │───┤   │ userId (外键)     │       │ userId (外键)│
│ name         │   │   │ title            │       │ content      │
│ studentId    │   │   │ desc             │       │ createdAt    │
│ college      │   │   │ tag              │       └──────────────┘
│ major        │   │   │ requirements     │
│ ...          │   │   │ qrcode           │
└──────┬───────┘   │   │ maxCount         │
       │           │   │ status           │
       │ 1───1     │   │ createdAt        │
       ▼           │   └──────────────────┘
┌──────────────┐   │
│   Resume     │   │   ┌──────────────────┐
│  (简历表)    │   │   │  MatchRecord     │
├──────────────┤   │   │ (匹配记录表)      │
│ id           │   │   ├──────────────────┤
│ userId (外键)│───┘   │ id               │
│ name         │       │ userId           │
│ major        │       │ matchParams(JSON)│
│ college      │       │ results (JSON)   │
│ grade        │       │ createdAt        │
│ gpa          │       └──────────────────┘
│ skills (JSON)│
│ awards (JSON)│
└──────────────┘
```

### 4.2 建表 SQL

```sql
-- 创建数据库
CREATE DATABASE IF NOT EXISTS team_match
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE team_match;

-- 1. 用户表
CREATE TABLE users (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  openid     VARCHAR(100) NOT NULL UNIQUE  COMMENT '企业微信用户唯一标识',
  name       VARCHAR(50)  NOT NULL         COMMENT '姓名',
  student_id VARCHAR(20)                   COMMENT '学号',
  college    VARCHAR(100)                  COMMENT '学院',
  major      VARCHAR(100)                  COMMENT '专业',
  grade      VARCHAR(20)                   COMMENT '年级',
  avatar     VARCHAR(255)                  COMMENT '头像URL',
  created_at DATETIME DEFAULT NOW(),
  updated_at DATETIME DEFAULT NOW() ON UPDATE NOW()
) COMMENT '用户表';

-- 2. 简历表（与用户一对一）
CREATE TABLE resumes (
  id                 INT AUTO_INCREMENT PRIMARY KEY,
  user_id            INT NOT NULL UNIQUE      COMMENT '关联用户ID',
  name               VARCHAR(50)              COMMENT '姓名',
  major              VARCHAR(100)             COMMENT '专业',
  college            VARCHAR(100)             COMMENT '学院',
  grade              VARCHAR(20)              COMMENT '年级',
  student_id         VARCHAR(20)              COMMENT '学号',
  gpa                DECIMAL(3,2)             COMMENT 'GPA绩点',
  score_rank         VARCHAR(20)              COMMENT '成绩排名 如 1/124',
  comprehensive_rank VARCHAR(20)              COMMENT '综测排名',
  skills             JSON                     COMMENT '技能标签 ["Python","C++"]',
  awards             JSON                     COMMENT '获奖经历 [{"name":"...","level":"...","year":"2025"}]',
  ai_summary         TEXT                     COMMENT 'AI生成的个人总结',
  created_at         DATETIME DEFAULT NOW(),
  updated_at         DATETIME DEFAULT NOW() ON UPDATE NOW(),
  FOREIGN KEY (user_id) REFERENCES users(id)
) COMMENT '简历表';

-- 3. 招募帖表
CREATE TABLE publishes (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  user_id     INT NOT NULL               COMMENT '发布者用户ID',
  title       VARCHAR(200) NOT NULL      COMMENT '招募标题',
  description TEXT NOT NULL              COMMENT '招募详情描述',
  tag         VARCHAR(20) NOT NULL       COMMENT '标签：竞赛/考研/运动',
  requirements JSON                      COMMENT '队员要求 [{"content":"熟悉Python"}]',
  qrcode      MEDIUMTEXT                 COMMENT '二维码图片 base64',
  user_count  INT DEFAULT 0              COMMENT '已招募人数',
  max_count   INT DEFAULT 3              COMMENT '最大招募人数',
  status      TINYINT DEFAULT 1          COMMENT '1=招募中 0=已结束',
  created_at  DATETIME DEFAULT NOW(),
  updated_at  DATETIME DEFAULT NOW() ON UPDATE NOW(),
  FOREIGN KEY (user_id) REFERENCES users(id)
) COMMENT '招募帖表';

-- 4. 反馈表
CREATE TABLE feedbacks (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  user_id    INT NOT NULL               COMMENT '反馈用户ID',
  content    TEXT NOT NULL              COMMENT '反馈内容',
  created_at DATETIME DEFAULT NOW(),
  FOREIGN KEY (user_id) REFERENCES users(id)
) COMMENT '反馈表';

-- 5. 匹配记录表
CREATE TABLE match_records (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  user_id     INT NOT NULL              COMMENT '发起匹配的用户ID',
  category    VARCHAR(20)               COMMENT '类别：竞赛/考研/运动/不限',
  grade       VARCHAR(20)               COMMENT '年级要求',
  college     VARCHAR(100)              COMMENT '学院要求',
  major       VARCHAR(100)              COMMENT '专业要求',
  topic       VARCHAR(200)              COMMENT '主题',
  extra       TEXT                      COMMENT '其他要求',
  results     JSON                      COMMENT '匹配结果快照',
  created_at  DATETIME DEFAULT NOW(),
  FOREIGN KEY (user_id) REFERENCES users(id)
) COMMENT '匹配记录表';
```

### 4.3 设计要点

- **user 和 resume 独立**：user 表存企业微信登录信息，resume 表存用户编辑的个人资料。更换登录方式不影响简历数据
- **skills 和 awards 用 JSON 类型**：不定长列表，比再建两张关联表简单得多
- **qrcode 用 MEDIUMTEXT**：base64 编码图片可能很长，普通 TEXT（64KB）不够
- **MatchRecord 存快照**：用户修改简历后匹配结果会变，存一份历史方便回看

---

## 5. 完整代码：从 Entity 到 Controller

下面以"简历管理"为例，展示从数据库到前端的完整代码。

### 5.1 Entity（实体类）—— 对应数据库里的一行数据

```java
// entity/Resume.java
package com.team.match.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data                                          // Lombok：自动生成 getter/setter/toString
@TableName("resumes")                          // 对应数据库的哪张表
public class Resume {

    @TableId(type = IdType.AUTO)               // 主键，自增
    private Integer id;

    private Integer userId;                    // 驼峰命名 user_id → userId，MyBatis-Plus 自动映射

    private String name;
    private String major;
    private String college;
    private String grade;
    private String studentId;                  // 数据库中叫 student_id，自动映射
    private BigDecimal gpa;

    private String scoreRank;                  // 成绩排名
    private String comprehensiveRank;           // 综测排名

    // 对于 JSON 字段，MyBatis-Plus 可以自动做 JSON 字符串 ↔ Java 对象的转换
    // 配置后这里写 List<String>，存到数据库自动变成 JSON 数组
    private String skills;                     // 存 JSON 字符串，如 '["Python","Java"]'
    private String awards;                     // 存 JSON 字符串

    private String aiSummary;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

### 5.2 Mapper（数据访问层）—— 操作数据库

```java
// mapper/ResumeMapper.java
package com.team.match.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.team.match.entity.Resume;
import org.apache.ibatis.annotations.Mapper;

@Mapper                                        // 告诉 Spring：这是一个 Mapper
public interface ResumeMapper extends BaseMapper<Resume> {
    // 继承 BaseMapper，自动拥有：
    //   selectById(id)          查一条
    //   selectList(wrapper)     条件查询
    //   insert(entity)          新增
    //   updateById(entity)      按ID更新
    //   deleteById(id)          按ID删除
    // ... 不需要写一行代码！
}
```

**这就是 MyBatis-Plus 的最大优势**——继承 `BaseMapper<T>` 后，常规的增删改查不用写任何代码。

### 5.3 Service（服务层）—— 业务逻辑

在 Spring Boot 中，Service 通常分接口和实现类两个文件：

```java
// service/ResumeService.java —— 接口
package com.team.match.service;

import com.team.match.entity.Resume;

public interface ResumeService {
    Resume getByUserId(Integer userId);        // 查简历
    void saveOrUpdate(Resume resume);          // 保存/更新
}
```

```java
// service/impl/ResumeServiceImpl.java —— 实现类
package com.team.match.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.team.match.entity.Resume;
import com.team.match.mapper.ResumeMapper;
import com.team.match.service.ResumeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service                                       // 告诉 Spring：这是一个 Service
public class ResumeServiceImpl implements ResumeService {

    @Autowired                                // 自动注入 Mapper（Spring 帮你 new）
    private ResumeMapper resumeMapper;

    @Override
    public Resume getByUserId(Integer userId) {
        // 构造查询条件：WHERE user_id = ?
        LambdaQueryWrapper<Resume> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Resume::getUserId, userId);

        return resumeMapper.selectOne(wrapper);  // 查一条记录
    }

    @Override
    public void saveOrUpdate(Resume resume) {
        // 先查是否有旧数据
        Resume existing = getByUserId(resume.getUserId());

        if (existing != null) {
            // 有 → 更新
            resume.setId(existing.getId());     // 设置主键ID
            resumeMapper.updateById(resume);
        } else {
            // 没有 → 新增
            resumeMapper.insert(resume);
        }
    }
}
```

**LambdaQueryWrapper 是什么？** 它是 MyBatis-Plus 提供的条件构造器。不用写 SQL 字符串，用 Java 的 Lambda 表达式构造查询条件，避免字段名写错：

```java
// 传统方式（容易写错字段名）
wrapper.eq("user_id", userId);

// Lambda 方式（编译器帮你检查字段名是否正确）
wrapper.eq(Resume::getUserId, userId);   // 如果字段名改了，编译直接报错
```

### 5.4 Controller（控制器）—— 接待请求

```java
// controller/ResumeController.java
package com.team.match.controller;

import com.team.match.common.Result;
import com.team.match.entity.Resume;
import com.team.match.service.ResumeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController                                // = @Controller + @ResponseBody（返回JSON）
@RequestMapping("/api/resume")                 // 这个类里所有接口的前缀
public class ResumeController {

    @Autowired
    private ResumeService resumeService;

    /**
     * 获取当前用户的简历
     * GET /api/resume/get
     */
    @GetMapping("/get")
    public Result getResume(@RequestAttribute("userId") Integer userId) {
        // @RequestAttribute 从请求中取出拦截器存放的 userId
        Resume resume = resumeService.getByUserId(userId);

        if (resume == null) {
            return Result.fail("简历不存在，请先完善个人信息");
        }

        return Result.ok(resume);
    }

    /**
     * 更新简历
     * PUT /api/resume/update
     */
    @PutMapping("/update")
    public Result updateResume(@RequestAttribute("userId") Integer userId,
                               @RequestBody Resume resume) {
        // @RequestBody 把前端传来的 JSON 自动转成 Java 对象
        resume.setUserId(userId);              // 确保修改的是当前用户的简历
        resumeService.saveOrUpdate(resume);

        return Result.ok("更新成功");
    }
}
```

### 5.5 前端调用代码（已存在，不需要改）

```javascript
// src/api/resume.js —— 已经写好了
export const resumeApi = {
  getResume: ()    => apiClient.get('/resume/get'),
  updateResume: (data) => apiClient.put('/resume/update', data),
};
```

**Spring Boot 版本的后端和 Node.js 版本暴露的接口完全一样，所以前端代码一行都不用改。**

---

## 6. API 接口设计

### 6.1 接口总览

| 方法 | 路径 | 说明 | 需登录 |
|------|------|------|--------|
| POST | `/api/auth/wecom` | 企业微信登录 | 否 |
| GET | `/api/user/info` | 获取当前用户信息 | 是 |
| GET | `/api/publish/list` | 获取招募列表 | 否 |
| GET | `/api/publish/detail/{id}` | 获取招募详情 | 否 |
| POST | `/api/publish/create` | 发布招募帖 | 是 |
| GET | `/api/publish/my` | 我的发布 | 是 |
| DELETE | `/api/publish/{id}` | 删除招募帖 | 是 |
| GET | `/api/resume/get` | 获取我的简历 | 是 |
| PUT | `/api/resume/update` | 更新简历 | 是 |
| POST | `/api/feedback/send` | 提交反馈 | 是 |
| POST | `/api/match/smart` | 智能匹配 | 是 |

### 6.2 统一响应格式

所有接口返回相同结构的 JSON，前端已经按这个格式在解析了：

```json
// 成功
{ "success": true,  "data": {...},  "message": "操作成功" }

// 失败
{ "success": false, "data": null,   "message": "参数不能为空" }
```

### 6.3 登录接口详情 —— `POST /api/auth/wecom`

```
请求：
{ "code": "企业微信临时授权码" }

响应：
{
  "success": true,
  "data": {
    "token": "eyJhbGciOi...",        ← JWT，后续请求放 Authorization 头
    "user": {
      "id": 1,
      "name": "张三",
      "studentId": "20240001",
      "college": "计算机科学与工程学院",
      "major": "计算机科学与技术"
    }
  }
}
```

### 6.4 智能匹配接口 —— `POST /api/match/smart`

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
  "data": [{
    "name": "刘同学",
    "major": "计算机科学与技术",
    "grade": "大二",
    "skills": ["Python", "C语言", "C++", "数据分析"],
    "awards": ["全国大学生数学竞赛国家级二等奖"],
    "reason": "他熟练掌握多种编程语言...",
    "matchScore": 85
  }]
}
```

**匹配算法（MVP 版本，不用机器学习）：**
1. 根据 category / grade / college / major 做数据库筛选
2. 逐一计算技能标签的重合度（交集越多分数越高）
3. 按匹配度降序排列，取 Top 10
4. 调用通义千问 API 为每条结果生成"AI 推荐理由"
5. 返回结果

---

## 7. 企业微信对接方案

### 7.1 为什么企业微信适合你们的场景？

| 优势 | 说明 |
|------|------|
| 学校通讯录集成 | 湖南科技大学可把学生导入企业微信通讯录 |
| 真实身份 | `wx.qy.login()` 直接获取学生姓名、学号、学院，无需用户手填 |
| 防校外人员 | 只有通讯录内的学生/老师才能登录 |
| 免费 | 企微对学校场景免费 |

### 7.2 登录流程时序图

```
[企业微信小程序]             [Spring Boot 后端]                  [企业微信 API]
       │                          │                                  │
       │ 1. wx.qy.login()        │                                  │
       │    获取临时 code         │                                  │
       │                          │                                  │
       │ 2. POST /api/auth/wecom │                                  │
       │    { code: "xxx" }      │                                  │
       │ ──────────────────────→ │                                  │
       │                          │ 3. GET /cgi-bin/gettoken         │
       │                          │ ──────────────────────────────→ │
       │                          │ ←── access_token ────────────── │
       │                          │                                  │
       │                          │ 4. GET /cgi-bin/user/getuserinfo │
       │                          │     ?access_token=xxx&code=xxx  │
       │                          │ ──────────────────────────────→ │
       │                          │ ←── { UserId, OpenId } ──────── │
       │                          │                                  │
       │                          │ 5. 根据 OpenId 查/建本地用户       │
       │                          │ 6. 生成 JWT Token                │
       │                          │                                  │
       │ ←── { token, user } ──── │                                  │
       │                          │                                  │
       │ 7. 保存 token，后续请求   │                                  │
       │    头带 Authorization    │                                  │
```

### 7.3 核心代码

```java
// util/WecomUtil.java —— 企业微信 API 工具类
package com.team.match.util;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class WecomUtil {

    @Value("${wecom.corp-id}")               // 从 application.yml 读取
    private String corpId;

    @Value("${wecom.secret}")
    private String secret;

    private static final String TOKEN_URL =
        "https://qyapi.weixin.qq.com/cgi-bin/gettoken";
    private static final String USER_INFO_URL =
        "https://qyapi.weixin.qq.com/cgi-bin/user/getuserinfo";

    /**
     * 根据临时 code 获取用户的 OpenId 和 UserId
     */
    public JSONObject getUserInfo(String code) {
        // 1. 获取 access_token
        String tokenResult = HttpUtil.get(
            TOKEN_URL + "?corpid=" + corpId + "&corpsecret=" + secret
        );
        JSONObject tokenJson = JSONUtil.parseObj(tokenResult);
        String accessToken = tokenJson.getStr("access_token");

        // 2. 用 code 换用户信息
        String userResult = HttpUtil.get(
            USER_INFO_URL + "?access_token=" + accessToken + "&code=" + code
        );

        return JSONUtil.parseObj(userResult);
        // 返回：{ "UserId": "zhangsan", "OpenId": "xxx", "DeviceId": "xxx" }
    }
}
```

### 7.4 application.yml 配置

```yaml
# application.yml —— Spring Boot 的配置文件（相当于 Node.js 的 .env）
server:
  port: 3000

spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/team_match?useUnicode=true&characterEncoding=utf8mb4&serverTimezone=Asia/Shanghai
    username: root
    password: your_password

# JWT 密钥
jwt:
  secret: your_jwt_secret_key_here_keep_it_safe

# 企业微信配置
wecom:
  corp-id: ww1234567890abcdef
  secret: your_app_secret_here
```

---

## 8. 项目目录结构

```
team-match-server/                          ← 项目根目录
├── pom.xml                                 ← Maven 配置（类似 package.json）
│
└── src/main/
    ├── java/com/team/match/
    │   │
    │   ├── TeamMatchApplication.java       ← Spring Boot 启动入口
    │   │
    │   ├── entity/                         ← ★ 实体类：对应数据库表
    │   │   ├── User.java
    │   │   ├── Resume.java
    │   │   ├── Publish.java
    │   │   ├── Feedback.java
    │   │   └── MatchRecord.java
    │   │
    │   ├── mapper/                         ← ★ Mapper：数据库操作
    │   │   ├── UserMapper.java
    │   │   ├── ResumeMapper.java
    │   │   ├── PublishMapper.java
    │   │   ├── FeedbackMapper.java
    │   │   └── MatchRecordMapper.java
    │   │
    │   ├── service/                        ← ★ Service 接口：定义业务方法
    │   │   ├── UserService.java
    │   │   ├── ResumeService.java
    │   │   ├── PublishService.java
    │   │   ├── FeedbackService.java
    │   │   └── MatchService.java
    │   │
    │   ├── service/impl/                   ← ★ Service 实现：具体的业务逻辑
    │   │   ├── UserServiceImpl.java
    │   │   ├── ResumeServiceImpl.java
    │   │   ├── PublishServiceImpl.java
    │   │   ├── FeedbackServiceImpl.java
    │   │   └── MatchServiceImpl.java
    │   │
    │   ├── controller/                     ← ★ Controller：接收前端请求
    │   │   ├── AuthController.java
    │   │   ├── UserController.java
    │   │   ├── ResumeController.java
    │   │   ├── PublishController.java
    │   │   ├── FeedbackController.java
    │   │   └── MatchController.java
    │   │
    │   ├── config/                         ← 配置类
    │   │   ├── WebMvcConfig.java           ← 注册拦截器
    │   │   └── MyBatisPlusConfig.java      ← MyBatis-Plus 配置
    │   │
    │   ├── interceptor/                    ← 拦截器（Spring 版的中间件）
    │   │   └── JwtInterceptor.java         ← JWT 认证拦截器
    │   │
    │   ├── common/                         ← 公共类
    │   │   ├── Result.java                 ← 统一响应格式
    │   │   └── GlobalExceptionHandler.java ← 全局异常处理
    │   │
    │   └── util/                           ← 工具类
    │       ├── JwtUtil.java                ← JWT 生成/验证
    │       └── WecomUtil.java              ← 企业微信 API 调用
    │
    └── resources/
        ├── application.yml                 ← 配置文件
        └── mapper/                         ← （可选）放自定义 SQL 的 XML 文件
```

### 目录结构记忆口诀

```
请求进来 →
  Controller（接待）→
    Service（办事）→
      Mapper（查库）→
        返回结果 ←
```

---

## 9. 拦截器与统一返回格式

### 9.1 JWT 拦截器（替代 Node.js 版的 auth 中间件）

```java
// interceptor/JwtInterceptor.java
package com.team.match.interceptor;

import com.team.match.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {

        // 1. 从请求头取出 Token
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"success\":false,\"message\":\"请先登录\"}");
            return false;                    // 直接拦截，不往下走
        }

        String token = authHeader.substring(7);  // "Bearer xxx" → "xxx"

        // 2. 验证 Token
        try {
            Integer userId = jwtUtil.getUserIdFromToken(token);
            request.setAttribute("userId", userId);  // 存到 request 里，Controller 直接取用
            return true;                     // 放行
        } catch (Exception e) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"success\":false,\"message\":\"Token已过期，请重新登录\"}");
            return false;
        }
    }
}
```

### 9.2 注册拦截器（配置哪些路径需要拦截）

```java
// config/WebMvcConfig.java
package com.team.match.config;

import com.team.match.interceptor.JwtInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
            .addPathPatterns("/api/**")           // 拦截所有 /api 开头的请求
            .excludePathPatterns(                  // 但排除这些（不需要登录）
                "/api/auth/wecom"                 // 登录接口不需要 Token
            );
    }
}
```

**拦截器 vs Node.js 中间件：概念完全一样，只是写法不同。**

```
Node.js 中间件：            Spring 拦截器：
app.use('/api', auth)   →  registry.addInterceptor(auth).addPathPatterns("/api/**")
```

### 9.3 统一返回格式

```java
// common/Result.java
package com.team.match.common;

import lombok.Data;

@Data
public class Result {
    private boolean success;
    private Object data;
    private String message;

    // 成功 —— 快捷静态方法
    public static Result ok() {
        Result r = new Result();
        r.success = true;
        r.message = "操作成功";
        return r;
    }

    public static Result ok(Object data) {
        Result r = ok();
        r.data = data;
        return r;
    }

    public static Result ok(String message) {
        Result r = ok();
        r.message = message;
        return r;
    }

    // 失败
    public static Result fail(String message) {
        Result r = new Result();
        r.success = false;
        r.message = message;
        return r;
    }
}
```

这样 Controller 里只用一行就返回结果：

```java
@GetMapping("/get")
public Result getResume(...) {
    Resume resume = resumeService.getByUserId(userId);
    return Result.ok(resume);              // 自动变成 { success: true, data: {...} }
}
```

### 9.4 JWT 工具类

```java
// util/JwtUtil.java
package com.team.match.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    private static final long EXPIRE = 1000 * 60 * 60 * 2;  // 2小时过期

    // 生成 Token
    public String generateToken(Integer userId) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
            .subject(userId.toString())                                  // 把 userId 存进去
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + EXPIRE))
            .signWith(key)
            .compact();
    }

    // 从 Token 中解析出 userId
    public Integer getUserIdFromToken(String token) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

        Claims claims = Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload();

        return Integer.parseInt(claims.getSubject());
    }
}
```

---

## 10. 开发步骤（从零开始）

### 第一步：安装环境

```
需要安装的软件：
├── JDK 17     → https://adoptium.net/ （推荐 Eclipse Temurin）
├── MySQL 8.0  → https://dev.mysql.com/downloads/
├── Maven      → https://maven.apache.org/download.cgi （Windows 解压后配环境变量）
└── IDEA       → https://www.jetbrains.com/idea/ （用社区版 Community 就够，免费）
```

**检查环境是否装好：**

```bash
java -version     # 应该显示 17.x
mvn -version      # 应该显示 3.x
mysql --version   # 应该显示 8.x
```

### 第二步：创建 Spring Boot 项目

用 **Spring Initializr** 网页快速创建项目骨架：

1. 打开 https://start.spring.io/
2. 配置如下：

```
项目类型：  Maven
语言：      Java
Spring Boot：3.x（选最新稳定版）
Group：     com.team
Artifact：  match
JDK：       17

Dependencies（搜索并勾选）：
  ✅ Spring Web              ← 做 Web 接口必须
  ✅ MySQL Driver            ← 连接 MySQL
  ✅ MyBatis-Plus            ← 操作数据库（搜 "mybatis-plus"）
      注意：Spring Initializr 上搜不到，需要手动在 pom.xml 加
  ✅ Lombok                  ← 省代码
```

3. 点击 "Generate" 下载，解压后用 IDEA 打开

### 第三步：配置 pom.xml

在 `<dependencies>` 中补充 MyBatis-Plus 和 JWT 等依赖：

```xml
<!-- MyBatis-Plus（Initializr 上可能没有，手动加） -->
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
    <version>3.5.7</version>
</dependency>

<!-- JWT -->
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>

<!-- Hutool 工具库 -->
<dependency>
    <groupId>cn.hutool</groupId>
    <artifactId>hutool-all</artifactId>
    <version>5.8.28</version>
</dependency>
```

### 第四步：配置 application.yml

```yaml
server:
  port: 3000

spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/team_match?useUnicode=true&characterEncoding=utf8mb4&serverTimezone=Asia/Shanghai
    username: root
    password: your_password

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true   # 自动把数据库下划线命名映射成 Java 驼峰
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 打印SQL（调试用）

jwt:
  secret: your_jwt_secret_here

wecom:
  corp-id: ww1234567890abcdef
  secret: your_app_secret_here
```

### 第五步：运行数据库

打开 MySQL，执行第 4 节的建表 SQL。

### 第六步：启动后端

在 IDEA 中找到 `TeamMatchApplication.java`，点运行按钮，看到：

```
Tomcat started on port 3000
```

### 第七步：前后端联调

前端 Vite 开发服务器在 `localhost:4001`，后端在 `localhost:3000`。需要配置代理：

```javascript
// 前端 vite.config.js
export default defineConfig({
  server: {
    port: 4001,
    proxy: {
      '/api': {
        target: 'http://localhost:3000',
        changeOrigin: true,
      }
    }
  }
});
```

这样前端发 `/api/xxx` 会自动转发到后端。

### 第八步：测试

```bash
# 用 curl 测试
curl -X POST http://localhost:3000/api/auth/wecom \
  -H "Content-Type: application/json" \
  -d '{"code":"test"}'
```

---

## 附录 A：给新手的 Spring Boot 核心概念速查

| 概念 | 一句话解释 | 代码标识 |
|------|-----------|---------|
| **IoC 容器** | Spring 帮你管理所有 Java 对象（Bean），自动 new | 看不见，自动跑的 |
| **依赖注入** | 需要什么对象不用 new，用注解声明，Spring 送过来 | `@Autowired` |
| **Bean** | 被 Spring 管理的 Java 对象 | `@Component` `@Service` `@Repository` |
| **Controller** | 处理 HTTP 请求，返回 JSON | `@RestController` |
| **Service** | 写业务逻辑 | `@Service` |
| **Mapper** | 操作数据库 | `@Mapper` |
| **拦截器** | 请求进来时先过验证（登录检查） | `HandlerInterceptor` |
| **AOP** | 在不改原代码的情况下插入额外逻辑（如打日志） | `@Aspect`（本项目暂不需要） |

## 附录 B：常用 MyBatis-Plus 操作速查

```java
// 假设已经 @Autowired 注入了 PublishMapper

// 查全部
publishMapper.selectList(null);

// 条件查询
LambdaQueryWrapper<Publish> wrapper = new LambdaQueryWrapper<>();
wrapper.eq(Publish::getUserId, userId)            // user_id = ?
       .eq(Publish::getStatus, 1)                 // AND status = 1
       .orderByDesc(Publish::getCreatedAt);       // ORDER BY created_at DESC
publishMapper.selectList(wrapper);

// 分页查询（需要先配置分页插件）
Page<Publish> page = new Page<>(1, 10);            // 第1页，每页10条
publishMapper.selectPage(page, wrapper);

// 新增
publishMapper.insert(publish);

// 按ID更新
publishMapper.updateById(publish);

// 按ID删除
publishMapper.deleteById(id);

// 想自己写复杂SQL？直接在 Mapper 接口里加方法：
@Select("SELECT * FROM publishes WHERE tag = #{tag} ORDER BY created_at DESC")
List<Publish> findByTag(String tag);
```

## 附录 C：常见问题

### Q1: MVP 最少需要实现哪些接口？

**4 个接口就能跑通核心流程：**

| 接口 | 必要性 |
|------|--------|
| `POST /api/auth/wecom` | 登录是入口 |
| `GET /api/publish/list` | 首页展示招募列表 |
| `POST /api/publish/create` | 核心功能：发布招募 |
| `GET/PUT /api/resume/*` | 个人中心需要展示和编辑简历 |

### Q2: 密码等敏感信息放哪里？

- 放在 `application.yml` 中
- 生产环境用**环境变量**覆盖：`export DB_PASSWORD=xxx`
- 不要提交 `application.yml` 到公开仓库（可用 `application.yml.example` 作模板）

### Q3: 怎么部署上线？

初学者方案：
1. **数据库**：阿里云/腾讯云 MySQL（学生价一年 ~100 元）
2. **后端**：云服务器（2核2G），用 `mvn package` 打包成 jar，`java -jar` 运行
3. **或者**：白嫖阿里云函数计算 / 微信云托管（需要学 Docker）

### Q4: Spring Boot 和 Node.js 到底选哪个？

| 你的情况 | 推荐 |
|----------|------|
| 急着上线、追求开发速度 | Node.js |
| 想学 Java 为就业铺路 | Spring Boot |
| 团队有其他 Java 同学 | Spring Boot |
| 后端只是配套、不深入 | Node.js |

**本项目选 Spring Boot 的最大理由：国内 Java 岗位多，学这套技能练手价值高。**

---

> 有问题随时问，祝开发顺利！
