# Travel Booking Mini Demo（中文说明）

> 英文版见 [README.md](README.md)。

一个面向 **ASE travel-booking 场景**的小型全栈 Demo：Angular 前端调用 Spring Boot REST API，后端用数据库唯一约束保证**同一个航班座位绝不会被订两次**，即使请求完全并发。

这个项目不是想做完整旅游平台，而是集中展示 ASE 相关的能力：**frontend-backend integration**、Spring Boot REST API、JdbcTemplate、数据库一致性、409 Conflict 错误处理，以及可验证的并发测试。

| 层级   | 技术                                                      |
| ------ | --------------------------------------------------------- |
| 后端   | Java 21 · Spring Boot 3 · Spring JDBC (`JdbcTemplate`) · H2 |
| 前端   | Angular（standalone 组件 + signals）                       |
| 测试   | JUnit 5 · MockMvc · `TestRestTemplate` 并发测试            |
| API 文档 | springdoc 生成 OpenAPI 3（Swagger UI）                    |
| 运行方式 | Docker Compose                                            |

## 关键实现文件

- `backend/src/main/resources/schema.sql`：`UNIQUE (flight_id, seat_no)` 是防止重复订座的最后防线。
- `backend/src/main/java/com/demo/travelbooking/booking/BookingService.java`：直接 insert，不做有竞态窗口的 check-then-insert；唯一约束冲突会被转成领域异常。
- `backend/src/test/java/com/demo/travelbooking/ConcurrentBookingTest.java`：20 个线程同时抢同一座位，证明只有 1 个请求成功。
- `frontend/src/app/seat-map/`：Angular 座位图、订票表单、成功反馈和 409 冲突提示。

## 快速启动

使用 Docker 启动前后端：

```bash
docker compose up --build
```

打开 <http://localhost:4200>。前端容器会提供 Angular 页面，并把 `/api`
请求代理到后端容器。Swagger UI 在 <http://localhost:8080/swagger-ui.html>。

不使用 Docker 时也可以本地启动：

```bash
# 后端（8080 端口，H2 内存数据库，无需安装任何数据库）
cd backend && ./mvnw spring-boot:run

# 前端（4200 端口，/api 自动代理到后端）
cd frontend && npm install && npm start
```

打开 <http://localhost:4200>；Swagger UI 在 <http://localhost:8080/swagger-ui.html>。

## 防重复订座机制

朴素做法——"先查座位是否空闲，再插入"——存在**竞态窗口**：两个请求可能都通过了检查，然后都执行插入。本项目把防线放在**数据库层**：

1. **唯一约束**：`booking` 表上 `UNIQUE (flight_id, seat_no)`。无论应用层怎么写，数据库物理上不可能存进两条同座位记录。
2. **座位号规范化**：service 在插入前把座位号重建为规范形式（`"02a"` → `"2A"`），保证同一个物理座位永远对应同一个字符串，唯一约束才始终生效。
3. **直接插入、不做预检查**：`BookingService.book()` 在事务里直接 INSERT。约束触发时 Spring 把 SQL 错误翻译成 `DuplicateKeyException`，service 再转成领域异常 `SeatAlreadyBookedException`。
4. **有意义的 API 错误**：`GlobalExceptionHandler` 把它映射为 **409 Conflict**（RFC 7807 格式），前端提示"有人手更快"，并明确告诉用户座位图已刷新。

`ConcurrentBookingTest` 用 20 个线程同时发真实 HTTP 请求抢同一座位：恰好 **1 个 201**、19 个 409、数据库里恰好 1 行。

## 双窗口抢座演示步骤

1. 前后端都启动，开**两个**浏览器窗口并排放。
2. 两个窗口打开同一航班、点同一个空座位。
3. 窗口 1 提交 → 成功，座位变灰。
4. 窗口 2 提交 → "Seat ... is already booked — someone else was faster. Seat map refreshed."，座位图自动刷新。

## 测试

```bash
cd backend && ./mvnw test    # 14 个测试：API 集成测试 + 并发测试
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
  Dockerfile
frontend/
  flight-list/       航班列表
  seat-map/          座位图 + 订票表单 + 加载/409 错误处理
  recent-bookings/   最近订票记录面板
  Dockerfile
  nginx.conf         提供 Angular 静态文件并代理 /api
  proxy.conf.json    开发期 /api 代理到 8080
docker-compose.yml   前后端一键启动
```
