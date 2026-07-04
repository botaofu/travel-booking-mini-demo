# Travel Booking Mini Demo（中文说明）

> 英文版（对外展示用）见 [README.md](README.md)。这份中文版除了内容对照，还额外整理了**面试讲解思路**。

一个面向 **ASE travel-booking 场景**的小型全栈 Demo：Angular 前端调用 Spring Boot REST API，后端用数据库唯一约束保证**同一个航班座位绝不会被订两次**，即使请求完全并发。

这个项目不是想做完整旅游平台，而是集中展示 ASE 相关的能力：**frontend-backend integration**、Spring Boot REST API、JdbcTemplate、数据库一致性、409 Conflict 错误处理，以及可验证的并发测试。

| 层级   | 技术                                                      |
| ------ | --------------------------------------------------------- |
| 后端   | Java 21 · Spring Boot 3 · Spring JDBC (`JdbcTemplate`) · H2 |
| 前端   | Angular（standalone 组件 + signals）                       |
| 测试   | JUnit 5 · MockMvc · `TestRestTemplate` 并发测试            |
| API 文档 | springdoc 生成 OpenAPI 3（Swagger UI）                    |

## ASE 看点：先看哪里

- `backend/src/main/resources/schema.sql`：`UNIQUE (flight_id, seat_no)` 是防止重复订座的最后防线。
- `backend/src/main/java/com/demo/travelbooking/booking/BookingService.java`：直接 insert，不做有竞态窗口的 check-then-insert；唯一约束冲突会被转成领域异常。
- `backend/src/test/java/com/demo/travelbooking/ConcurrentBookingTest.java`：20 个线程同时抢同一座位，证明只有 1 个请求成功。
- `frontend/src/app/seat-map/`：Angular 座位图、订票表单、成功反馈和 409 冲突提示。

## 快速启动

```bash
# 后端（8080 端口，H2 内存数据库，无需安装任何数据库）
cd backend && ./mvnw spring-boot:run

# 前端（4200 端口，/api 自动代理到后端）
cd frontend && npm install && npm start
```

打开 <http://localhost:4200>；Swagger UI 在 <http://localhost:8080/swagger-ui.html>。

## 防双订机制（核心卖点）

朴素做法——"先查座位是否空闲，再插入"——存在**竞态窗口**：两个请求可能都通过了检查，然后都执行插入。本项目把防线放在**数据库层**：

1. **唯一约束**：`booking` 表上 `UNIQUE (flight_id, seat_no)`。无论应用层怎么写，数据库物理上不可能存进两条同座位记录。
2. **直接插入、不做预检查**：`BookingService.book()` 在事务里直接 INSERT。约束触发时 Spring 把 SQL 错误翻译成 `DuplicateKeyException`，service 再转成领域异常 `SeatAlreadyBookedException`。
3. **有意义的 API 错误**：`GlobalExceptionHandler` 把它映射为 **409 Conflict**（RFC 7807 格式），前端提示"有人手更快"，并明确告诉用户座位图已刷新。

`ConcurrentBookingTest` 用 20 个线程同时发真实 HTTP 请求抢同一座位：恰好 **1 个 201**、19 个 409、数据库里恰好 1 行。

## 面试讲解思路

**30 秒电梯陈述：**
"我做了一个贴近 ASE travel-booking 场景的小型全栈 Demo。Angular 前端通过 REST API 调 Spring Boot 后端，后端用 JdbcTemplate 写入 H2 数据库。核心问题是双重预订：应用层 check-then-insert 有竞态窗口，所以我把一致性防线放在数据库唯一约束上，直接插入并把约束冲突翻译成 409。我还写了一个 20 线程并发测试，证明同一座位恰好只有一个请求成功。"

**可能的追问及回答要点：**

- **为什么不用 `SELECT ... FOR UPDATE`（悲观锁）？**
  可以用，但订座本质是"插入新行"而不是"更新既有行"，唯一约束是最自然、开销最低的方案；悲观锁适合需要锁定多行做复杂校验的场景。
- **为什么不用乐观锁（version 字段）？**
  乐观锁解决的是"并发更新同一行"，而这里是并发插入，两者场景不同。
- **`@Transactional` 在这里起什么作用？**
  保证"校验航班存在 + 插入"是一个原子工作单元，失败时整体回滚；真正防双订的是唯一约束，两者配合。
- **如果服务水平扩容成多实例呢？**
  `synchronized`/内存锁会立刻失效，但唯一约束依然正确——保证存在于共享数据库里，与实例数无关。
- **扩展到课程的 5 微服务架构（机票 + 酒店）怎么做？**
  酒店服务用同样的模式（`UNIQUE (room_id, night)`）；跨服务的"机票+酒店"整单预订需要 Saga（订机票 → 订酒店 → 酒店失败则补偿取消机票），因为 ACID 事务无法跨两个库；API-first：每个服务先定 OpenAPI 契约再实现。

## 双窗口抢座演示步骤

1. 前后端都启动，开**两个**浏览器窗口并排放。
2. 两个窗口打开同一航班、点同一个空座位。
3. 窗口 1 提交 → 成功，座位变灰。
4. 窗口 2 提交 → "Seat ... is already booked — someone else was faster. Seat map refreshed."，座位图自动刷新。

## 测试

```bash
cd backend && ./mvnw test    # 11 个测试：API 集成测试 + 并发测试
cd frontend && npm test -- --watch=false
cd frontend && npm run build
```

## 项目结构

```
backend/
  flight/    航班查询（JdbcTemplate 手写 SQL）
  booking/   订票（@Transactional + DuplicateKeyException → 409）
  common/    全局异常处理（RFC 7807）、CORS、OpenAPI 配置
  resources/ application.yml、schema.sql（唯一约束）、data.sql（种子数据）
frontend/
  flight-list/  航班列表
  seat-map/     座位图 + 订票表单 + 409 处理
  proxy.conf.json  开发期 /api 代理到 8080
```
