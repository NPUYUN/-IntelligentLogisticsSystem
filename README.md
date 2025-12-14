# 物流管理系统使用说明

## 一、项目概述

- **项目名称**：物流管理系统
- **技术栈**：Spring Boot 3.5.8 + Java 17 + MySQL 8+
- **构建工具**：Maven
- **项目类型**：前后端一体化（后端Spring Boot + 前端静态HTML）

## 二、功能特性

- 角色管理：管理员、客户、配送员、财务、经理、仓库管理员
- 订单管理：创建、查询、明细查看与报表导出
- 配送管理：配送任务指派、状态跟踪、路线规划页面
- 仓储管理：库存盘点、出入库、库位管理与库存预警
- 用户与系统设置：注册、登录、单设备登录控制、系统设置管理、操作日志
- 财务模块：订单财务报表、页面可视化展示
- 通知集成：钉钉机器人消息推送（可选）
- 前端静态页面：基于`resources/static`，无需单独前端启动
## 三、环境准备

### 1. 安装Java
- **版本要求**：JDK 17或更高版本
- **验证方法**：打开命令行执行
  ```bash
  java -version
  ```
  输出应包含类似 `java version "17.0.1"` 的信息

### 2. 安装MySQL
- **版本要求**：MySQL 8.0或更高版本
- **验证方法**：打开命令行执行
  ```bash
  mysql --version
  ```
  输出应包含类似 `mysql  Ver 8.0.31 for Win64 on x86_64` 的信息

### 3. 安装Maven（可选，仅源码方式需要）
- **版本要求**：Maven 3.6或更高版本
- **验证方法**：打开命令行执行
  ```bash
  mvn --version
  ```
  输出应包含Maven版本信息

## 四、数据库恢复

### 1. 启动MySQL服务
- Windows：在服务中启动MySQL服务
- Linux/macOS：执行 `sudo systemctl start mysql` 或 `brew services start mysql`

### 2. 登录MySQL
```bash
mysql -u root -p
```
输入MySQL密码后进入MySQL命令行

### 3. 创建数据库
```sql
CREATE DATABASE IF NOT EXISTS mylogistic CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 4. 恢复备份数据
备份数据已放在项目根目录下，文件名为 `mylogistic_backup.sql`
必须导入否则系统中无系统管理员，系统管理员账号：admin 密码：admin
- **方法一**：在MySQL命令行中执行
  ```sql
  USE mylogistic;
SOURCE /path/to/mylogistic_backup.sql;
  ```
  （将`/path/to/`替换为实际备份文件路径）

- **方法二**：在命令行中执行
  ```bash
  mysql -u root -p mylogistic < /path/to/mylogistic_backup.sql
  ```
  （将`/path/to/`替换为实际备份文件路径）

### 5. 验证数据恢复
```sql
USE mylogistic;
SHOW TABLES;
```
应能看到多个表，说明数据恢复成功

## 五、项目配置修改

### 1. 找到配置文件
- **源码方式**：`src/main/resources/application.yaml`
- **Jar方式**：在jar包同级目录创建`application.yaml`文件

### 2. 修改数据库连接信息
使用文本编辑器打开`application.yaml`文件，修改以下内容：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/mylogistic?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root  # 替换为你的MySQL用户名
    password: your_password  # 替换为你的MySQL密码
    driver-class-name: com.mysql.cj.jdbc.Driver
```

### 3. 其他配置（可选）
- **端口修改**：如需修改项目端口，可修改`server.port`值
- **SQL日志**：如需关闭SQL日志，可将`spring.jpa.show-sql`设为`false`

### 4. 环境变量说明（推荐）
- 支持通过环境变量覆盖数据库配置：
  - `DB_HOST`（默认：`localhost`）
  - `DB_PORT`（默认：`3306`）
  - `DB_NAME`（默认：`mylogistic`）
  - `DB_USER`（默认：`root`）
  - `DB_PASS`（默认：本地开发密码）
- 钉钉机器人Webhook：
  - `dingtalk.robot.webhook`（建议在生产环境通过外置`application.properties`或环境变量设置）
- 安全相关：
  - JWT密钥目前在`JwtUtil`中硬编码，生产环境请修改为更安全的密钥并外置到配置中

## 六、项目启动

### 方式一：源码方式启动

1. 进入项目根目录
2. 执行Maven命令启动项目
   ```bash
   mvn spring-boot:run
   ```
3. 等待项目启动完成，控制台输出类似 `Started LogisticApplication in 5.234 seconds` 的信息

### 方式二：Jar包方式启动

1. 先打包项目（在项目根目录执行）
   ```bash
   mvn clean package -DskipTests
   ```
2. 进入`target`目录，找到生成的jar文件（如：`logistic-0.0.1-SNAPSHOT.jar`）
3. 执行jar文件
   ```bash
   java -jar logistic-0.0.1-SNAPSHOT.jar
   ```
4. 等待项目启动完成

## 七、访问项目

### 1. 访问地址
在浏览器中输入：`http://localhost:8080`

### 2. 登录系统
- 系统包含多种角色：管理员、客户、配送员、财务、经理、仓库管理员
- 具体账号密码请查看数据库中的`user`表

## 八、项目结构说明

### 后端结构
- **controller/**：各种控制器，处理HTTP请求
- **entity/**：实体类，对应数据库表
- **repository/**：数据访问层，操作数据库
- **service/**：业务逻辑层
- **utils/**：工具类
- **LogisticApplication.java**：应用入口

### 前端结构
- **static/admin/**：管理员页面
- **static/customer/**：客户页面
- **static/delivery/**：配送员页面
- **static/finance/**：财务页面
- **static/manager/**：经理页面
- **static/login.html**：登录页面
- **static/register.html**：注册页面

## 九、技术依赖

- Spring Boot Web、Security、Data JPA
- 数据库连接池：HikariCP
- JWT：`io.jsonwebtoken:jjwt-* 0.12.6`
- 测试：JUnit 5、Spring Boot Test、Mockito
- 内存数据库（测试）：H2（`test` Profile）

## 十、安全与认证

- 认证流程：`/api/login`成功后颁发JWT，前端通过`Authorization: Bearer <token>`访问受保护资源
- 单设备登录控制：`ActiveSessionService`维护活跃token，旧token自动失效，确保账号同时仅在一个设备有效
- 认证过滤器：`JwtAuthenticationFilter`解析JWT、设置`SecurityContext`，对于失效token直接返回401
- 生产环境建议：
  - 将`SecurityConfig`中的`anyRequest().permitAll()`替换为按角色授权策略
  - 将JWT密钥与钉钉Webhook等敏感配置外置到环境变量或独立配置文件

## 十一、测试

- 单元与集成测试使用`test`配置文件：`src/test/resources/application-test.yaml`
- 测试数据库：H2内存库（自动建表，端口随机）
- 运行测试：
  ```bash
  mvn test
  ```
- 并发登录与单设备控制用例参考：`src/test/java/com/software/logistic/ConcurrentLoginIntegrationTest.java`

## 十二、静态资源下载（可选）

- 如需将CDN静态资源下载到本地，可在项目根目录运行：
  ```bash
  download_resources.bat
  ```
- 将下载Bootstrap、jQuery、Font Awesome到`resources/static/vendor/`目录，适用于离线环境

## 十三、API概览（节选）

- `POST /api/login`：登录，返回`token`与用户信息
- `POST /api/register`：注册新用户
- `POST /api/logout`：退出，失效当前用户活跃token
- 其他模块接口参考对应控制器：
  - 管理员：`AdminController`（用户管理、系统设置、操作日志、备份还原）
  - 客户：`CustomerController`（地址、下单、订单查看）
  - 配送：`DeliveryController`（配送任务、状态流转）
  - 仓库：`WarehouseController`（库存、库位、Excel导入导出）
  - 经理/财务：`ManagerController`、`FinanceController`（报表与统计）

## 十四、注意事项

1. **Java版本**：项目使用Java 17，必须安装对应版本
2. **MySQL版本**：推荐使用MySQL 8.0+，确保驱动类名正确
3. **数据库权限**：确保MySQL用户有创建表、插入数据等权限
4. **端口占用**：确保8080端口未被其他程序占用
5. **配置文件格式**：YAML格式对缩进敏感，修改时注意保持正确缩进
6. **首次启动**：首次启动时，Spring Boot会根据实体类自动更新数据库表结构
7. **防火墙**：确保防火墙允许8080端口访问
8. **敏感信息**：请勿在版本库中提交真实数据库密码与Webhook地址，改为通过环境变量或外置配置注入

## 十五、常见问题解决

### 1. 启动时连接数据库失败
- 检查MySQL服务是否已启动
- 检查数据库连接信息是否正确
- 检查MySQL用户是否有访问权限
- 检查防火墙是否允许访问3306端口

### 2. 启动时出现表不存在错误
- 确保已成功恢复数据库备份
- 检查数据库名称是否正确
- 检查配置文件中的数据库名是否与实际一致

### 3. 访问页面时出现404错误
- 确保项目已成功启动
- 检查访问地址是否正确
- 检查项目是否包含静态资源

### 4. 登录失败
- 检查用户名和密码是否正确
- 检查数据库中的`user`表是否有对应账号
- 检查密码是否正确加密（系统使用BCrypt加密）

## 十六、联系方式

如果在使用过程中遇到问题，请联系技术支持-qq：2650604317。

---

**祝使用愉快！**
**注意：该项目已部署在服务器上，服务器地址为：http://119.3.165.99:8080**
