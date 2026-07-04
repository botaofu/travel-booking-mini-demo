# Travel Booking Mini Demo（中文说明）

> 英文版见 [README.md](README.md)。

一个小型全栈机票预订应用：Angular 前端调用 Spring Boot REST API，后端用数据库唯一约束保证**同一个航班座位不会被重复预订**，即使请求并发到达。

| 层级   | 技术                                                      |
| ------ | --------------------------------------------------------- |
| 后端   | Java 21 · Spring Boot 3 · Spring JDBC (`JdbcTemplate`) · H2 |
| 前端   | Angular（standalone 组件 + signals）                       |
| 测试   | JUnit 5 · MockMvc · `TestRestTemplate` 并发测试            |
| API 文档 | springdoc 生成 OpenAPI 3（Swagger UI）                    |
| 运行方式 | Docker Compose                                            |

## 关键文件

- `backend/src/main/resources/schema.sql`：`UNIQUE (flight_id, seat_no)` 防止同一座位重复预订。
- `backend/src/main/java/com/demo/travelbooking/booking/BookingService.java`：创建预订，并把重复座位写入转成领域错误。
- `backend/src/test/java/com/demo/travelbooking/ConcurrentBookingTest.java`：并发发送多个同座位预订请求。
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

## 防重复预订

朴素做法——"先查座位是否空闲，再插入"——存在竞态窗口：两个请求可能都通过检查，然后都执行插入。本项目用数据库约束作为最终一致性保障：

1. **唯一约束**：`booking` 表上 `UNIQUE (flight_id, seat_no)`。
2. **座位号规范化**：service 在插入前把座位号重建为规范形式（`"02a"` → `"2A"`），保证同一个物理座位永远对应同一个字符串，唯一约束才始终生效。
3. **直接插入、不做预检查**：`BookingService.book()` 在事务里直接 INSERT。约束触发时 Spring 把 SQL 错误翻译成 `DuplicateKeyException`，service 再转成领域异常 `SeatAlreadyBookedException`。
4. **API 错误映射**：`GlobalExceptionHandler` 把它映射为 **409 Conflict**（RFC 7807 格式），前端提示该座位已被预订，并刷新座位图。

`ConcurrentBookingTest` 用 20 个线程同时发真实 HTTP 请求抢同一座位：恰好 **1 个 201**、19 个 409、数据库里恰好 1 行。

## 并发预订检查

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
