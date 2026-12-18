# 黑马商城微服务课程项目

**[详细部署指南](../docs/deployment.md)** · [配置环境变量](../docs/deployment.md#3-配置商城) · [启动中间件](../docs/deployment.md#4-启动中间件) · [图文验收](../docs/deployment.md#7-验收商城) · [故障排查](../docs/deployment.md#10-按现象排查)

商城前台、商品管理端和 Java 服务已接通。工程入口是本目录的 `pom.xml`，外层 `mp-demo` 用于 MyBatis-Plus 练习。

| 页面 | 地址 | 演示账号 |
| --- | --- | --- |
| 商城 | [打开商城](http://127.0.0.1:18080/) | `Jack / 123`，支付密码 `123456` |
| 商品管理 | [打开管理端](http://127.0.0.1:18082/) | `admin / admin123` |
| Sentinel 控制台 | [打开控制台](http://127.0.0.1:8858/) | `sentinel / sentinel` |

另一个买家是 `Rose / 123`，可用来验证购物车和订单按用户隔离。Jack 的初始余额是 100,000 元。数据库和接口金额以分为单位。

## 启动中间件

复制 [.env.example](.env.example) 为同目录下的 `.env`。使用普通的 `变量名=值` 格式，每行一项，不加引号。不要提交这个文件。

| 配置 | 填写方法 |
| --- | --- |
| `MIDDLEWARE_HOST` | 同机开发使用 `127.0.0.1`。若使用虚拟机，填写 Windows 能访问的虚拟机 IP。 |
| `DB_PASSWORD` | MySQL 初始化密码。连接已有数据卷时应使用原有密码。 |
| `RABBIT_PASSWORD` | RabbitMQ 用户 `hmall` 的密码。 |
| `HM_JWT_SECRET` | 用户服务和网关共用的随机签名密钥。 |

建议为三个敏感值分别运行一次 `openssl rand -hex 32`。Windows 启动脚本读取 `.env`，同名系统环境变量优先。单独在 IDE 运行服务时需自行设置环境变量。演示账号只适合本地学习，请勿将这些服务暴露到公网。

在装有 Docker Compose v2 的主机上进入本目录。若 Docker 在另一台主机上，将 `compose.yaml`、`sql` 和 `deploy` 放在同一目录，另建 `.env`，前三项配置与 Windows 一致。Docker 主机不需要 JWT 密钥。

~~~bash
docker compose up -d --build && docker compose ps
~~~

以后可以用 `docker compose start` 启动已有容器。MySQL 映射到 **3307** 端口，商品、购物车、用户、交易和支付各用独立的 `hmall_demo_*` 库。首次初始化完成后数据保存在持久卷中。

## 启动 Windows 服务和网页

在本目录打开 PowerShell。本机可以使用 JDK 21 和 IDEA 自带 Maven，代码按 Java 11 编译。

~~~powershell
.\scripts\start-apps.ps1 -Build
.\scripts\start-web.ps1
.\scripts\start-sentinel.ps1
~~~

脚本将缺少的共享配置和路由发布到 Nacos 的 `HMALL_DEMO` 分组。Java 日志位于 `.runtime`。启动后稍等服务注册和首次索引导入，在前台搜索“华为”即可检查。使用 IDEA 单独调试时可参照启动脚本设置环境变量。修改 Java 代码或切换虚拟机后，先用 `start-apps.ps1 -Stop` 停止旧进程，再运行带 `-Build` 的启动命令。

| 服务 | Windows 端口 | 负责的业务 |
| --- | --- | --- |
| hm-gateway | 8080 | 浏览器统一入口、JWT 校验、管理员权限 |
| item-service / cart-service | 8081 / 8082 | 商品、库存、购物车 |
| user-service / trade-service / pay-service | 8083 / 8084 / 8085 | 登录、收货地址、订单、余额支付 |
| search-service | 8086 | 索引、搜索、过滤和联想 |

Nacos 控制台位于虚拟机的 8848 端口、路径 `/nacos`。RabbitMQ 管理端口是 15672，用户为 `hmall`，密码由 `RABBIT_PASSWORD` 设置。Elasticsearch 和 Seata 分别监听 9200、8091。

## 课堂演示和测试

下列示例按同机部署编写。远程部署时将 Nacos 和 Elasticsearch 示例地址中的 `127.0.0.1` 换为中间件主机地址。验收脚本使用 `--rabbit-url` 时需要额外设置 `RABBIT_PASSWORD` 环境变量。

1. 在管理端新增商品，价格填 `123`，库存填 `3`，图片可填 `/products/xiaomi-14.jpg`。保存后点击上架。
2. 用 Jack 登录前台，搜索商品名、加入购物车、选择地址并支付。收据显示 **1.23 元**。再检查购物车、库存和余额。
3. 在工程根目录运行 `mvn clean package`。若要同时运行真实 ES 集成测试，先设置 `$env:HMALL_ES_TEST_URL='http://127.0.0.1:9200'`。该测试使用独立临时索引。
4. 浏览器自动验收会在演示库创建商品并实际支付。环境设置和运行命令见 [浏览器验收说明](web/README.md)。
5. `py -3 scripts/verify-checkout.py --help` 列出交易异常、订单超时和 MQ 重复投递验收的参数。为了课堂演示，可在启动 Java **之前** 设置 `$env:HM_ORDER_TIMEOUT_MS='75000'`，将超时由默认 30 分钟缩短到 75 秒。
6. `py -3 scripts/verify-governance.py --nacos http://127.0.0.1:8848` 在演示环境中修改两项 Nacos 配置，验证购物车限流降级和网关动态路由，结束后恢复配置。
7. 从本机执行 `curl.exe -X POST http://127.0.0.1:8086/internal/search/reindex` 可重新扫描商品与删除记录，补齐搜索索引。

停止项目时按需执行以下命令，虚拟机上可执行 `docker compose stop`。

~~~powershell
.\scripts\start-web.ps1 -Stop
.\scripts\start-apps.ps1 -Stop
.\scripts\start-sentinel.ps1 -Stop
~~~

课程章节与源码位置见 [课程对照](docs/课程对照.md)。
