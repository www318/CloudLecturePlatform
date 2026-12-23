# CloudLecture · 云讲义与在线教学平台

**Vue 3 · TypeScript · Spring Boot · MyBatis · MySQL · WebSocket**

围绕教师发布讲义和作业、学生在线批注与提交、教师复核和反馈，分别提供学生、教师与管理员界面。前端代码在 [web](web/src)，后端代码在 [server](server/src/main/java/com/cloudlecture/platform)。

## 界面预览

> 以下界面由本地 Vite 前端实际运行截取，接口使用演示数据。

| 登录页 | 教师工作台 |
|---|---|
| ![登录页](docs/screenshots/login.png) | ![教师工作台](docs/screenshots/teacher-dashboard.png) |

## 一份作业如何流转

1. 教师发布作业，[通知服务](server/src/main/java/com/cloudlecture/platform/service/WebSocketService.java)通过 STOMP 将新作业消息发送给学生。
2. [提交服务](server/src/main/java/com/cloudlecture/platform/service/HomeworkService.java)检查学生身份、截止时间和批改状态，区分第一次提交与更新。已批改的作业禁止重交。
3. [相似度服务](server/src/main/java/com/cloudlecture/platform/service/SimilarityService.java)将同一作业的提交文本映射到统一词表，用词频向量计算余弦相似度。结果以 0 到 100 表示，按阈值筛选并排序，交由教师复核。
4. 学生在[讲义页面](web/src/views/lectures/Annotate.vue)查看和标注材料，通过[消息客户端](web/src/utils/websocket.ts)接收通知。

## 推荐与检索

[课程推荐](server/src/main/java/com/cloudlecture/platform/service/RecommendationService.java)先排除未发布课程和学生已选课程，再按选课人数、作业数、讲义数及课程标签计算分数，返回排名靠前的课程与推荐理由。

## 本地验证

需要 JDK 17、Maven 3.9 和 Node.js 22.12+。在仓库根目录运行以下命令，无需接入学生数据。

```bash
mvn -f server/pom.xml test
cd web
npm ci
npm run build-only
```

[四项单元测试](server/src/test/java/com/cloudlecture/platform/service/SimilarityServiceTest.java)覆盖空输入、词序互换、无共同词和重复词。词频方法对未分词的连续中文和同义改写有局限，相似度不能单独判定抄袭。

## 联调说明

[表结构](server/src/main/resources/tables_only.sql)仅用于理解数据关系。按[服务配置](server/src/main/resources/application.yml)在本地设置 DB_URL、DB_USERNAME、DB_PASSWORD、JWT_SECRET、MINIO_ENDPOINT、MINIO_ACCESS_KEY、MINIO_SECRET_KEY，并准备 MySQL、Redis 和 MinIO。前端开发代理指向本机 8080 端口。

公开版不提供预置账号、环境文件、上传附件或数据库记录。以上命令分别验证后端算法和前端打包，完整联调需要另行配置本地服务。
