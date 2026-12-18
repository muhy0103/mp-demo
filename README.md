# MyBatis-Plus 用户管理与黑马商城微服务

**[从零部署指南](docs/deployment.md)** · [日常启停与更新](docs/deployment.md#8-日常启停与更新) · [端口与日志](docs/deployment.md#9-端口与日志) · [故障排查](docs/deployment.md#10-按现象排查)

首次部署可按 [Windows 同机](docs/deployment.md#4a-windows-同机部署)、[Linux 虚拟机](docs/deployment.md#4b-linux-虚拟机部署) 或 [已有课程镜像包](docs/deployment.md#4c-已有课程镜像包) 选择中间件安装方式。先完成 [商城配置](docs/deployment.md#3-配置商城)，再启动中间件。

这个目录里有两个独立的 Maven 工程。学 MyBatis-Plus 时启动外层 `mp-demo` 就够了。想看商品、购物车和下单流程时启动 `hmall`。两个工程可以同时运行，用户数据彼此独立。

以下快捷命令适用于 Windows。准备 JDK 21 和 Maven 3.9，配置 `JAVA_HOME` 并将 `mvn` 加入 PATH。用户管理练习另外需要安装 MySQL Server 8.0，商城的中间件使用 Docker Compose v2。

在资源管理器里打开有 `run.cmd` 的目录，在地址栏输入 `powershell` 并按回车。以下命令都在这个目录执行，虚拟机命令另有标注。

| 目的 | 用户管理练习 | 黑马商城 |
| --- | --- | --- |
| 首次从源码启动 | `.\run.cmd mp` | `.\run.cmd mall build` |
| 日常启动 | `.\run.cmd mp` | `.\run.cmd mall` |
| 停止 Windows 进程 | `.\run.cmd mp stop` | `.\run.cmd mall stop` |
| 改过 Java 代码后，先停止再编译启动 | `.\run.cmd mp build` | `.\run.cmd mall build` |

启动成功后可以关闭终端，进程会留在后台。`run.cmd` 只为这次调用的本地 PowerShell 脚本设置执行策略，不改系统设置。

## 先学用户管理

1. 运行 `.\run.cmd mp`。见到文档网址后，打开 [Knife4j 接口文档](http://127.0.0.1:8088/doc.html)。服务没有首页，直接访问根路径可能返回 404。
2. 点击 [查询 1 号用户](http://127.0.0.1:8088/users/1)，观察 JSON 里的 `addresses`。再试 [按用户名查询](http://127.0.0.1:8088/users/list?name=Jack) 和 [每页显示两人](http://127.0.0.1:8088/users/page?pageNo=1&pageSize=2)。把 `pageNo` 改成 `2` 看下一页。
3. 在 IDEA 中打开外层 [pom.xml](pom.xml)。从 [UserController](src/main/java/com/itheima/mp/controller/UserController.java) 的 `queryUserById` 跟到 [UserServiceImpl](src/main/java/com/itheima/mp/service/impl/UserServiceImpl.java) 的 `queryUserAndAddressById`。它先查用户，再按用户 ID 查地址，最后组装成 [UserVO](src/main/java/com/itheima/mp/domain/vo/UserVO.java) 返回。数据库访问由 [UserMapper](src/main/java/com/itheima/mp/mapper/UserMapper.java) 和 MyBatis-Plus 完成。

条件筛选走 `/users/list`。当前 `/users/page` 只处理分页和排序，请同时提供 `pageNo` 和 `pageSize`。新增、删除、扣款以及部分 Mapper 测试会改动练习库。

### 运行环境

[run-mp.ps1](run-mp.ps1) 支持本机已安装的 Android OpenJDK 21 和 IDEA 自带的 Maven，也可从 `JAVA_HOME` 和 PATH 查找。MySQL 使用 Windows 默认安装目录 `C:\Program Files\MySQL\MySQL Server 8.0`。构建目标是 Java 11，脚本在构建时指定 Lombok 1.18.46 并跳过会写库的测试。首次启动或找不到 JAR 时会打包。

脚本单独运行一个只监听 `127.0.0.1:13306` 的 MySQL 实例，首次从 [虚构示例数据](sql/mp.sql) 导入 4 位用户和地址。后续重启沿用数据。应用使用专属账号，凭据由当前 Windows 用户加密保存。数据和日志在 `%LOCALAPPDATA%\mp-demo`，排错时先看 `app.log` 和 `mysql.log`。

直接在 IDEA 运行 `MpDemoApplication` 使用 [application.yaml](src/main/resources/application.yaml) 中的 MySQL 端口 `3306` 和 HTTP 端口 `8080`。这种方式需自行准备独立的 `mp` 库，并设置 `MP_DB_PASSWORD` 或 Spring 数据源环境变量。用上述命令启动才会套用独立库和 `8088`，并避开商城网关。

## 再看黑马商城

### 1. 准备商城配置与容器

本项目用于本地课程练习，包含演示账号。请在隔离的开发网络使用，不要把管理端和中间件暴露到公网。

在 Windows PowerShell 中复制配置模板，已有配置时跳过这一步。

```powershell
Copy-Item .\hmall\.env.example .\hmall\.env
```

打开 `hmall/.env`，按 [商城配置说明](hmall/README.md) 填写主机地址、数据库密码、RabbitMQ 密码和 JWT 签名密钥。用 Docker Compose v2 在 Docker 主机的 `hmall` 目录运行以下命令。

```bash
docker compose up -d --build && docker compose ps
```

### 2. 启动 Windows 应用

首次从源码启动时，在仓库根目录运行 `.\run.cmd mall build`。之后用 `.\run.cmd mall` 启动。脚本会等待网关和六个业务服务注册成功，再启动网页和 Sentinel。运行日志位于 `hmall/.runtime/`。

| 入口 | 演示账号 | 可以做什么 |
| --- | --- | --- |
| [商城前台](http://127.0.0.1:18080/) | `Jack` / `123` | 搜索“华为”、查看购物车和地址 |
| [商品管理](http://127.0.0.1:18082/) | `admin` / `admin123` | 查看商品、库存和上下架状态 |
| [Sentinel](http://127.0.0.1:8858/) | `sentinel` / `sentinel` | 发送业务请求后观察流量 |

**动手练习**　在前台搜索“华为”，在管理端的“品牌”框输入“华为”再点“查询”。初始数据里两边都能看到 Mate 60 Pro。管理端的价格是 699900 分，前台显示 6999.00 元，初始库存是 100 件。前台只展示已上架商品，初始可搜到 9 件，管理端共 10 件。

也可以 [通过网页代理查询商品](http://127.0.0.1:18080/api/search/list?pageSize=1)。若能打开网页却查不到商品，检查虚拟机 Nacos 就绪接口 `http://<中间件主机>:8848/nacos/v1/console/health/readiness`、网关 `8080` 以及搜索服务日志。首次启动需要等搜索索引导入。等控制台显示 `Gateway and all seven services are ready` 再刷新网页。

### 3. 跟踪一次购买

1. 浏览器发送的 `/api` 请求由 Nginx 转发给 [网关](hmall/hm-gateway/src/main/java/com/hmall/gateway/IdentityFilter.java)。网关检查令牌和权限，再根据路由找到对应服务。
2. [搜索服务](hmall/search-service/src/main/java/com/hmall/search/SearchController.java) 从 Elasticsearch 查商品。[购物车](hmall/cart-service/src/main/java/com/hmall/cart/service/impl/CartServiceImpl.java) 通过 [ItemClient](hmall/hm-api/src/main/java/com/hmall/api/client/ItemClient.java) 调用商品服务，补全最新价格和库存。
3. [交易服务](hmall/trade-service/src/main/java/com/hmall/trade/OrderService.java) 查询地址、计算价格、写订单并预扣库存。[支付服务](hmall/pay-service/src/main/java/com/hmall/pay/PaymentService.java) 调用用户服务扣余额。Seata 协调跨服务事务，RabbitMQ 传递清理购物车、支付结果和超时关单等消息。

下单会改变库存，支付会扣除演示余额。接口金额按分计算。更多操作见 [商城说明](hmall/README.md) 和 [课程对照](hmall/docs/课程对照.md)。

结束时先在 Windows 运行 `.\run.cmd mall stop`。若也要停止中间件，在 Docker 主机的 `hmall` 目录执行 `docker compose stop`，数据卷会保留。
