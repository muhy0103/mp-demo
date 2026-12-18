# 部署指南 · 用户管理与黑马商城

这份指南从克隆仓库开始，使用仓库自带的 [Windows 启动入口](../run.cmd)。两个工程互相独立，只想体验商城可以跳过用户管理。**已经部署成功过的电脑，直接看 [日常启停](#8-日常启停与更新)**。

| 想做什么 | 阅读顺序 | 成功标志 |
| --- | --- | --- |
| 学习 MyBatis-Plus | [准备环境](#1-准备环境) → [用户管理](#2-启动用户管理) | 能查到 Jack 和两条有效地址 |
| 在 Windows 上用 Docker Desktop 跑商城 | [准备环境](#1-准备环境) → [商城配置](#3-配置商城) → [同机启动](#4a-windows-同机部署) → [检查依赖](#5-从-windows-检查中间件) → [启动应用](#6-编译并启动商城) → [验收](#7-验收商城) | 7 个应用注册成功，前台可搜索，后台可查库存 |
| 在 VMware 里运行中间件 | 同上，把同机启动换成 [Linux 虚拟机部署](#4b-linux-虚拟机部署) | 从 Windows 能访问虚拟机里的 5 个容器 |
| 已有课程镜像包 | 先确认 [配置](#3-配置商城)，再看 [课程机](#4c-已有课程镜像包) | 不必从网络重新构建镜像 |
| 启动失败 | [端口与日志](#9-端口与日志) · [按现象排查](#10-按现象排查) | 找出第一个没有通过的检查步骤 |

> 适用范围为本地学习和隔离的开发环境。仓库内置演示账号，Compose 关闭了 Nacos 鉴权和 Elasticsearch 安全功能，端口映射没有限定到回环地址。请在可信网络内使用，只允许开发机访问中间件，勿直接发布到公网。详见 [仓库配置](../hmall/compose.yaml) 和 [Docker 端口发布说明](https://docs.docker.com/engine/network/port-publishing/)。

## 1 准备环境

### 运行位置

~~~text
Windows
├─ 用户管理 8088 ──────── 独立 MySQL 13306
└─ 浏览器
   ├─ 前台 18080 ─┐
   └─ 管理 18082 ─┴─ Nginx 转发 /api → 网关 8080 → 六个业务服务 8081–8086
                                                  │
同机 Docker Desktop 或 Linux 虚拟机                 │
   MySQL、Nacos、RabbitMQ、Seata、Elasticsearch ←───┘
~~~

**Compose 只启动中间件。** 商城的 Java 服务、Nginx 和 Sentinel 由 Windows 脚本启动。网页使用本地 Vue 2 静态资源，正常运行不需要安装 Node.js。

### 软件清单

| 软件 | 安装位置 | 要点 |
| --- | --- | --- |
| [Git for Windows](https://git-scm.com/downloads/win) | Windows | 获取源码及后续更新 |
| [OpenJDK 21](https://learn.microsoft.com/en-us/java/openjdk/download) | Windows | 安装 JDK，`JAVA_HOME` 指向包含 `bin` 的目录。两个 Maven 工程的 Java 编译目标都是 11 |
| [Maven 3.9](https://maven.apache.org/download.cgi) | Windows | 解压二进制包，将 Maven 的 `bin` 和 `%JAVA_HOME%\bin` 加入用户 PATH。更改后重新打开 PowerShell |
| [MySQL Server 8.0](https://dev.mysql.com/downloads/installer/) | Windows，仅用户管理 | 选装 Server，保留默认安装路径。脚本会单独启动练习实例 |
| [Docker 与 Compose v2](https://docs.docker.com/compose/install/) | 仅商城，二选一 | Windows 同机用 Docker Desktop 的 Linux 容器模式，虚拟机用 Docker Engine 和 Compose 插件 |

全新环境首次构建需要访问 Maven 仓库。商城还会下载 Docker 镜像、IK 插件、Nginx 和 Sentinel，已有课程镜像包只能省去 Docker 镜像构建这一步。可参考曾经跑通的虚拟机配置，4 个虚拟 CPU、8 GB 内存，另给 Windows 上的 Java 服务留出可用内存。

### 下载与检查

**Windows PowerShell**，在准备放项目的父目录执行。已有仓库时直接进入根目录，不要再次克隆。

~~~powershell
git clone https://github.com/muhy0103/mp-demo.git
Set-Location .\mp-demo
Get-Item .\run.cmd, .\pom.xml, .\hmall\pom.xml
git --version
java -version
mvn -version
~~~

最后两条命令应指向同一个 JDK 21。脚本也会尝试使用特定路径的 Android OpenJDK 和 IDEA 内置 Maven。若命令行找不到工具，先检查 `JAVA_HOME` 和 PATH，或对照 [用户管理脚本](../run-mp.ps1) 与 [商城脚本](../hmall/scripts/start-apps.ps1) 中的路径。

**下文所有 Windows 命令默认在含 `run.cmd` 的仓库根目录执行。** 可在资源管理器打开该目录，在地址栏输入 `powershell` 并回车。PowerShell 和 Linux 命令请分开复制。

## 2 启动用户管理

**Windows PowerShell**，先检查 MySQL 安装文件，再运行启动入口。

~~~powershell
$mysqlBin = Join-Path $env:ProgramFiles 'MySQL\MySQL Server 8.0\bin'
Get-Item "$mysqlBin\mysqld.exe", "$mysqlBin\mysql.exe", "$mysqlBin\mysqladmin.exe"
.\run.cmd mp
~~~

第一次会自动打包，单独在 `127.0.0.1:13306` 初始化 MySQL，并导入 [sql/mp.sql](../sql/mp.sql)。看到 `http://127.0.0.1:8088/doc.html  (4 users)` 即可开始。此后重启会沿用原数据。

| 浏览器检查 | 全新示例库应看到的内容 |
| --- | --- |
| [接口文档](http://127.0.0.1:8088/doc.html) | 展开「用户管理接口」有 7 个操作 |
| [查询 1 号用户](http://127.0.0.1:8088/users/1) | `username` 为 `Jack`，`addresses` 有 2 项。已逻辑删除的地址不显示 |
| [每页 2 人](http://127.0.0.1:8088/users/page?pageNo=1&pageSize=2) | `total` 为 4，`pages` 为 2，`list` 有 2 项 |

<details>
<summary>查看 Knife4j 用户管理接口实测画面</summary>

![用户管理接口文档，接口统计为四个 GET 和各一个 POST、DELETE、PUT](images/mp-api.png)

</details>

脚本把数据、日志和由当前 Windows 用户加密的凭据放在 `%LOCALAPPDATA%\mp-demo`。原有的 MySQL 服务可以继续使用 `3306`。同一 Windows 用户的多个仓库副本会共享这份练习数据，建议固定使用一个目录启动。

**若直接从 IDEA 运行**，打开外层 [pom.xml](../pom.xml)，入口为 [MpDemoApplication](../src/main/java/com/itheima/mp/MpDemoApplication.java)。按 [application.yaml](../src/main/resources/application.yaml) 准备自己的测试库，设置 `MP_DB_PASSWORD` 或 `SPRING_DATASOURCE_*` 环境变量，并把 HTTP 端口设置为未占用的端口。默认的 `8080` 与商城网关冲突。不要在有重要数据的库上运行 [UserMapperTest](../src/test/java/com/itheima/mp/mapper/UserMapperTest.java)，其中有修改和删除数据的用例。

只学习这个工程，到这里就已经完成部署。停机时执行 `.\run.cmd mp stop`。

## 3 配置商城

### 先确定中间件地址

- **Docker Desktop 同机**使用 `127.0.0.1`。
- **Linux 虚拟机**先在 VMware 启动虚拟机，登录后执行 `hostname -I`。选择 Windows 能访问的虚拟机 IPv4，通常与 MobaXterm 的 SSH 目标一致。跳过 Docker 网桥地址。地址中不写 `http://`、端口或路径。
- **已有容器或数据卷**沿用初始化时的数据库和 RabbitMQ 密码。已有 `hmall/.env` 时先核对它，直接前往 [启动中间件](#4-启动中间件)。改配置文件不会自动替换旧数据库中的密码。

### 首次创建配置

Windows 上的 [配置模板](../hmall/.env.example) 有四项。任选下面一种方法配置。已有配置时勿重复生成。

| 变量 | Windows Java 应用 | Docker 主机 |
| --- | --- | --- |
| `MIDDLEWARE_HOST` | 连接全部中间件的主机地址 | Seata 使用的主机地址，两端保持一致 |
| `DB_PASSWORD` | 连接商城 MySQL | 首次初始化 MySQL，密码与 Windows 一致 |
| `RABBIT_PASSWORD` | 连接 RabbitMQ | 首次创建 `hmall` 用户，密码与 Windows 一致 |
| `HM_JWT_SECRET` | 网关与用户服务共用，生成一个随机密钥 | 无需复制到虚拟机 |

**方法一，自动生成。** 仅适用于全新数据卷。将整个代码块粘贴到 Windows PowerShell。按提示输入虚拟机 IP，同机直接回车。命令分别生成三个随机值，使用 ASCII 写入文件，遇到已有文件会停止。

~~~powershell
& {
    $file = '.\hmall\.env'
    if (Test-Path -LiteralPath $file) { throw 'hmall/.env already exists' }
    $ip = (Read-Host 'Docker host IPv4 [127.0.0.1]').Trim()
    if (!$ip) { $ip = '127.0.0.1' }
    if ($ip -notmatch '^\d{1,3}(\.\d{1,3}){3}$' -or !($ip -as [ipaddress])) {
        throw 'Enter an IPv4 address only'
    }
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $lines = @("MIDDLEWARE_HOST=$ip")
        foreach ($name in 'DB_PASSWORD','RABBIT_PASSWORD','HM_JWT_SECRET') {
            $bytes = New-Object byte[] 32
            $rng.GetBytes($bytes)
            $lines += "$name=" + [BitConverter]::ToString($bytes).Replace('-', '')
        }
        $lines | Out-File -LiteralPath $file -Encoding ascii -NoClobber
    } finally { $rng.Dispose() }
}
~~~

**方法二，手动填写。** 在资源管理器中将 `hmall/.env.example` 复制为同目录下的 `.env`，显示文件扩展名以免存成 `.env.txt`。每项一行，格式为 `变量名=值`，用无引号的字母和数字，不在行尾写注释。设置三个不同的值，签名密钥可用 `openssl rand -hex 32` 生成。保存为 UTF-8 无 BOM 或 ASCII。

**检查配置是否被 Git 忽略。** 在 Windows 执行 `git check-ignore hmall/.env`，应输出 `hmall/.env`。启动脚本优先采用进程中已有的同名环境变量，再读取文件中的四项。不要在截图或 Issue 中展示配置值。

## 4 启动中间件

只执行 **4A、4B、4C 中的一种**。启动后再到第 5 节检查。首次构建的版本由 [compose.yaml](../hmall/compose.yaml) 和 [Elasticsearch Dockerfile](../hmall/deploy/elasticsearch/Dockerfile) 决定。

### 4A Windows 同机部署

启动 Docker Desktop，等待引擎运行。在 **Windows PowerShell，仓库根目录** 执行，每条成功后再执行下一条。

~~~powershell
docker version
docker compose version
docker compose -f .\hmall\compose.yaml --env-file .\hmall\.env config --quiet
docker compose -f .\hmall\compose.yaml --env-file .\hmall\.env up -d --build
docker compose -f .\hmall\compose.yaml --env-file .\hmall\.env ps
~~~

`config --quiet` 成功时没有输出，可检查 `$LASTEXITCODE` 是否为 `0`。使用 [静默校验](https://docs.docker.com/reference/cli/docker/compose/config/) 可以避免在终端打印展开后的配置。完成后跳到 [第 5 节](#5-从-windows-检查中间件)。

### 4B Linux 虚拟机部署

适用于只有 Docker Engine 和 Compose v2 的新虚拟机。下面统一使用 `~/hmall-lab`。若当前用户没有 Docker 权限，在 Linux 的每条 `docker` 命令前加 `sudo`。

**第一步，在 MobaXterm 登录虚拟机。** 新建 SSH 会话，填写虚拟机地址、用户名和 SSH 端口。连接成功后在 Linux 终端检查 Docker 并创建目录。以下每个 Linux 代码框都可以整行复制，保留连接命令的 `&&`。

~~~bash
docker version && docker compose version && mkdir -p ~/hmall-lab && cd ~/hmall-lab && pwd
~~~

**第二步，在 Windows 准备 Docker 专用配置。** 下面的命令从第 3 节生成的配置中提取三项，保留 JWT 密钥在 Windows 上。已有 `.env.docker` 时会拒绝覆盖，先核对它是否属于当前环境。

~~~powershell
Get-Content -LiteralPath .\hmall\.env |
    Where-Object { $_ -match '^(MIDDLEWARE_HOST|DB_PASSWORD|RABBIT_PASSWORD)=' } |
    Out-File -LiteralPath .\hmall\.env.docker -Encoding ascii -NoClobber
~~~

**第三步，通过 MobaXterm 左侧 SFTP 面板上传。** 从 Windows 的 `hmall` 目录拖入以下四项。打开刚才 `pwd` 输出的目录，不要多套一层 `hmall` 文件夹。

~~~text
~/hmall-lab/
├── compose.yaml
├── .env.docker
├── deploy/
│   ├── elasticsearch/Dockerfile
│   └── nacos/
└── sql/
    ├── demo-catalog.sql
    ├── item-index-outbox.sql
    └── commerce.sql
~~~

在 **Linux 终端** 中将上传的配置改名为 `.env` 并限制为当前用户可读写。如果已有 `.env`，该命令会保留原文件，请先核对配置。

~~~bash
cd ~/hmall-lab && test ! -e .env && chmod 600 .env.docker && mv -n .env.docker .env
~~~

**第四步，在 Linux 上启动容器。** 普通用户已有 Docker 权限时用这一行。

~~~bash
cd ~/hmall-lab && docker compose config --quiet && docker compose up -d --build && docker compose ps
~~~

若需要管理员权限，改用下面这一行。看到 `sudo` 的密码提示后，输入虚拟机账号密码并回车，输入时不会回显。

~~~bash
cd ~/hmall-lab && sudo docker compose config --quiet && sudo docker compose up -d --build && sudo docker compose ps
~~~

首次 [构建并启动](https://docs.docker.com/reference/cli/docker/compose/up/) 会拉取镜像，安装与 Elasticsearch 7.17.22 匹配的 IK 分词插件。看到五个容器后跳到 [第 5 节](#5-从-windows-检查中间件)。

### 4C 已有课程镜像包

此路线只适用于预装了 `~/hmall-course/bin/docker-compose` 和 `cache/images.tar.gz` 的课程机。GitHub 仓库不包含离线镜像包、课程虚拟机或该二进制文件。若缺少这些文件，选择 4A 或 4B。

**Linux 终端**，确认已有课程配置与 Windows 端的主机及密码一致。使用仓库版 Compose 时按 4B 准备对应的 `.env`。如果课程机已经创建过容器，可直接使用 [日常启动命令](#8-日常启停与更新)。

第一次请复制以下**完整一行**，保留所有 `&&`。

~~~bash
cd ~/hmall-course && sudo docker load -i cache/images.tar.gz && sudo ./bin/docker-compose up -d --no-build && sudo ./bin/docker-compose ps
~~~

MobaXterm 可能将多行粘成一行。若几个命令拼在同一行，中间只有空格而没有 `&&`，后续内容可能变成 `cd` 的参数。看见 `Loading layer` 或 `Loaded image` 表示正在导入，等待命令提示符返回。不要每次开机都重新加载镜像。

### 首次初始化了什么

三条路线都应看到 `mysql`、`nacos`、`rabbit`、`seata`、`elasticsearch` 五个服务。商城 MySQL 的容器内部端口为 `3306`，Windows 连接宿主机的 `3307`。

| 首次初始化的文件 | 用途 |
| --- | --- |
| [01 商品与购物车](../hmall/sql/demo-catalog.sql) | 创建 `hmall_demo_item`、`hmall_demo_cart`，写入演示商品和购物车 |
| [02 索引同步](../hmall/sql/item-index-outbox.sql) | 在商品库中记录搜索索引的待同步项及修订号 |
| [03 交易与支付](../hmall/sql/commerce.sql) | 创建 `hmall_demo_user`、`hmall_demo_trade`、`hmall_demo_pay`，初始化演示账号和地址 |

数据库首次初始化后使用持久卷。重新启动不会重新灌入示例数据。`hm-item.sql` 和 `hm-cart.sql` 属于早期练习，有重建表语句，正常部署无需手动执行。

## 5 从 Windows 检查中间件

`Up` 只代表容器进程正在运行。先从真正运行 Java 的 Windows 电脑测试连接，再启动商城。以下命令读取 `.env` 的地址，若当前终端已设置 `MIDDLEWARE_HOST`，则与启动脚本一样优先使用它。

~~~powershell
$mw = $env:MIDDLEWARE_HOST
if (!$mw) {
    $line = Get-Content .\hmall\.env | Where-Object { $_ -like 'MIDDLEWARE_HOST=*' } | Select-Object -First 1
    if ($line) { $mw = ($line -split '=', 2)[1].Trim() }
}
if (!$mw) { throw 'Check MIDDLEWARE_HOST in hmall/.env' }
foreach ($port in 3307,8848,9848,5672,8091,9200) {
    $ok = Test-NetConnection -ComputerName $mw -Port $port -InformationLevel Quiet
    Write-Output "$mw port $port = $ok"
}
Invoke-RestMethod "http://$($mw):8848/nacos/v1/console/health/readiness" -TimeoutSec 5
Invoke-RestMethod "http://$($mw):9200/_cluster/health" -TimeoutSec 5 | Select-Object status,number_of_nodes
~~~

应看到 6 个 `True`，Nacos 返回 `OK`，Elasticsearch 至少有一个节点。若某项暂时未就绪，先等容器完成初始化再查。SSH 能登录只说明 SSH 端口可达。持续超时请看 [网络排查](#10-按现象排查)。

## 6 编译并启动商城

**Windows PowerShell，仓库根目录**。从 GitHub 下载的源码不带 JAR，第一次必须带 `build`。

~~~powershell
.\run.cmd mall build
~~~

启动入口会依次完成以下工作。

1. [start-apps.ps1](../hmall/scripts/start-apps.ps1) 用 `hmall/pom.xml` 构建全部模块，读取配置并等待 Nacos。它只会补充 `HMALL_DEMO` 分组缺少的 [共享配置](../hmall/deploy/nacos/hmall-shared.yaml) 和 [网关路由](../hmall/deploy/nacos/gateway-routes.yaml)。
2. 脚本将七个 JAR 复制到 `hmall/.runtime` 后启动，等待 Nacos 注册列表齐全且网关能返回搜索结果。`hm-common` 与 `hm-api` 是共享模块，不需要单独启动。
3. [start-web.ps1](../hmall/scripts/start-web.ps1) 准备 Nginx 1.28.0，检查配置后启动前台和管理端。[start-sentinel.ps1](../hmall/scripts/start-sentinel.ps1) 启动 Sentinel Dashboard 1.8.6。两者在首次下载后都会校验文件摘要。

**控制台成功标志**如下。日志路径随项目目录而变。仅看到 `BUILD SUCCESS` 时还需要等待服务启动。

~~~text
Gateway and all seven services are ready. Logs: ...
http://127.0.0.1:18080/
http://127.0.0.1:18082/
~~~

Nacos 就绪检查约等待 2 分钟，Java 注册与搜索检查约等待 3 分钟，下载和编译时间另计。看到成功提示后可以关闭 PowerShell，应用继续在后台运行。Sentinel 控制台单独启动，稍后再打开。

## 7 验收商城

### 先查接口，再看网页

在 Windows 执行以下只读检查。第一条请求直接访问网关，第二条经过 Nginx 的 `/api` 代理。两条都成功，说明从浏览器入口到搜索服务的路径已连通。

~~~powershell
$catalog = Invoke-RestMethod 'http://127.0.0.1:8080/search/list?pageSize=1'
$hits = Invoke-RestMethod 'http://127.0.0.1:18080/api/search/list?key=%E5%8D%8E%E4%B8%BA&pageSize=2'
$catalog.total
$hits.total
$hits.list | Select-Object name,price
~~~

全新示例库有 **10 件商品、9 件上架**，搜索「华为」命中 1 件 Mate 60 Pro，名称可能带高亮标签。若已修改库存或上下架状态，以实际数据为准。

| 页面 | 演示凭据 | 操作与预期 |
| --- | --- | --- |
| [前台商城](http://127.0.0.1:18080/) | `Jack` / `123` 或 `Rose` / `123` | 点击「请登录」，登录后搜索「华为」。可看到商品图和 6999.00 元的价格 |
| [商品管理](http://127.0.0.1:18082/) | `admin` / `admin123` | 在「品牌」输入「华为」并点「查询」。初始价格 699900 分，库存 100 件 |
| [Sentinel 控制台](http://127.0.0.1:8858/) | `sentinel` / `sentinel` | 先访问购物车等业务接口，再看流量 |
| Nacos 控制台 | 浏览器访问 `http://中间件主机:8848/nacos/` | 在服务列表选择 `HMALL_DEMO` 分组，核对网关和 6 个业务服务的健康实例 |

<details>
<summary>查看实测截图，前台搜索与后台库存对照</summary>

**商城前台**

![Jack 登录后搜索华为，结果为一台 Mate 60 Pro，价格为 6999 元](images/mall-search.png)

**商品管理端**

![管理员按品牌筛选，华为 Mate 60 Pro 的库存为 100，价格以分为单位](images/mall-admin.png)

</details>

### 可选的深入验证

在仓库根目录执行 `mvn -f .\hmall\pom.xml test`。若要同时跑真实 Elasticsearch 测试，保留第 5 节设置的 `$mw`，在同一 PowerShell 里执行下面的命令。该测试创建独立的临时索引，完成后清理。

~~~powershell
$env:HMALL_ES_TEST_URL = "http://$($mw):9200"
mvn -f .\hmall\pom.xml test
~~~

**以下操作会改数据，基础验收无需执行。** 使用演示账号下单会修改库存，余额支付密码为 `123456`。需要验证完整链路时，请用独立的演示环境。

- [浏览器验收](../hmall/web/README.md) 会创建商品、下单并支付 1.23 元。
- [交易验证](../hmall/scripts/verify-checkout.py) 会创建商品和订单、支付 7 分并等待超时关单。默认未付款超时为 30 分钟。
- [治理验证](../hmall/scripts/verify-governance.py) 会临时修改 Nacos 的限流配置和路由，避免在他人正在使用的环境执行。

## 8 日常启停与更新

### 每天开机

**用户管理**只需要在 Windows 仓库根目录执行 `.\run.cmd mp`。

**商城**先启动 Docker 引擎或 VMware 虚拟机，再按原来的部署方式选择一条命令。以下命令用于已创建且保留的容器。若容器已自动运行，只需检查状态。

| 原部署方式 | 在哪里运行 | 启动中间件 |
| --- | --- | --- |
| Docker Desktop | Windows，仓库根目录 | `docker compose -f .\hmall\compose.yaml --env-file .\hmall\.env start` |
| Linux 虚拟机 | Linux 终端 | `cd ~/hmall-lab && sudo docker compose start && sudo docker compose ps` |
| 课程机 | MobaXterm 的 Linux 终端 | `cd ~/hmall-course && sudo ./bin/docker-compose start && sudo ./bin/docker-compose ps` |

等 [中间件就绪](#5-从-windows-检查中间件) 后，回到 **Windows 仓库根目录** 启动商城。

~~~powershell
.\run.cmd mall
~~~

**以后不需要重新导入镜像、生成密钥或导入 SQL。** 若出现 `Missing ... jar`，使用 `.\run.cmd mall build`。

### 停止

先在 Windows 按需运行下面的命令。第一行停止商城网页、七个 Java 应用和 Sentinel。第二行只停止用户管理及脚本创建的独立 MySQL。

~~~powershell
.\run.cmd mall stop
.\run.cmd mp stop
~~~

需要关闭中间件时，再按原来的路线选择一条命令。

| 运行位置 | 停止并保留数据 |
| --- | --- |
| Windows，仓库根目录 | `docker compose -f .\hmall\compose.yaml --env-file .\hmall\.env stop` |
| Linux 虚拟机 | `cd ~/hmall-lab && sudo docker compose stop` |
| 课程机 | `cd ~/hmall-course && sudo ./bin/docker-compose stop` |

日常停止使用 `stop`。`down` 会移除容器，之后需要重新执行 `up`。**不要加 `-v`**，该选项还会删除 Compose 管理的命名卷，包括商城数据库。见 [Docker Compose 停止与移除说明](https://docs.docker.com/reference/cli/docker/compose/down/)。

### 拉取更新或修改配置

1. 在仓库根目录用 `git status --short` 查看本地改动，先保存自己的修改。只停止需要更新的工程。
2. 需要同步 GitHub 时执行 `git pull --ff-only`。若提示分支分叉，先检查自己的提交，不要强制覆盖。
3. 用户管理执行 `.\run.cmd mp build`，商城执行 `.\run.cmd mall build`。已运行的应用会被脚本跳过，**重新编译前要先停止**。
4. 若虚拟机 IP 改变，同步修改两端 `MIDDLEWARE_HOST`，在 Docker 主机相应目录执行 `docker compose up -d` 使 Compose 配置生效，再启动应用。课程机使用 `sudo ./bin/docker-compose up -d --no-build`。
5. 若更改了 Compose、镜像或 SQL，先备份已有数据，核对数据库变更。Linux 分开部署时还需同步相关文件。重新构建镜像不会升级已有数据卷的表结构。更新后重复 [验收](#7-验收商城)。

## 9 端口与日志

### Windows 端

| 端口 | 服务 | 常用检查 |
| --- | --- | --- |
| 8088 / 13306 | 用户管理 HTTP / 独立 MySQL | `/doc.html`、`/users/1` |
| 18080 / 18082 | 前台 / 管理端 | [Nginx 代理模板](../hmall/web/default.conf.template) 将 `/api/` 转发至网关 |
| 8080 | hm-gateway | 登录校验、请求路由 |
| 8081 / 8082 | item-service / cart-service | 商品、库存、购物车 |
| 8083 / 8084 | user-service / trade-service | 账号、地址、订单 |
| 8085 / 8086 | pay-service / search-service | 支付、商品搜索 |
| 8858 | Sentinel Dashboard | 控制台独立于业务网关 |

查看实际占用端口的进程 ID，再决定是否需要停止自己启动的服务。

~~~powershell
$ports = 8088,13306,18080,18082,8080,8081,8082,8083,8084,8085,8086,8858
Get-NetTCPConnection -State Listen | Where-Object { $_.LocalPort -in $ports } |
    Sort-Object LocalPort | Format-Table LocalAddress,LocalPort,OwningProcess
~~~

### Docker 主机端

| 端口 | 组件 | 用途 |
| --- | --- | --- |
| 3307 | MySQL 8.0.39 | 映射容器内 3306，连接五个业务库 |
| 8848 / 9848 | Nacos 2.2.3 | HTTP 接口、控制台 / 客户端 gRPC 通信 |
| 5672 / 15672 | RabbitMQ 3.13.7 | 消息收发 / 管理页面。管理用户为 `hmall`，密码见本机配置 |
| 8091 | Seata 1.6.1 | 分布式事务协调 |
| 9200 | Elasticsearch 7.17.22 + IK | 中文分词、索引与查询 |

### 从日志定位错误

Windows 上按问题选一条查看。商城每个服务都有同名的 `.log` 和 `.err` 文件，重启前先保存需要的报错片段。

~~~powershell
Get-Content "$env:LOCALAPPDATA\mp-demo\app.log" -Tail 60
Get-Content "$env:LOCALAPPDATA\mp-demo\mysql.log" -Tail 60
Get-Content .\hmall\.runtime\hm-gateway.log -Tail 60
Get-Content .\hmall\.runtime\search-service.log -Tail 60
Get-Content .\hmall\.runtime\sentinel.log -Tail 60
Get-Content "$env:LOCALAPPDATA\hmall-web\18080-18082\logs\error.log" -Tail 40
~~~

定位 Java 异常链可以执行 `Select-String -Path .\hmall\.runtime\*.log -Pattern ' ERROR ', 'Caused by:'`。分享日志前遮盖令牌、密码、用户信息和内网地址。

Windows 同机部署时，在仓库根目录执行以下两行。

~~~powershell
docker compose -f .\hmall\compose.yaml --env-file .\hmall\.env ps -a
docker compose -f .\hmall\compose.yaml --env-file .\hmall\.env logs --tail=80 mysql nacos rabbit seata elasticsearch
~~~

Linux 虚拟机上，在含 `compose.yaml` 和 `.env` 的目录执行以下命令。课程机将两处 `docker compose` 都替换为 `sudo ./bin/docker-compose`。

~~~bash
docker compose ps -a && docker compose logs --tail=80 mysql nacos rabbit seata elasticsearch
~~~

## 10 按现象排查

建议沿着 **容器 → Windows 到中间件 → 服务注册 → 网关 → 网页** 的顺序找出第一处失败。

| 现象 | 检查与处理 |
| --- | --- |
| 找不到 `run.cmd` 或 `pom.xml` | 执行 `Get-Location` 和 `Get-Item .\run.cmd`。切回克隆后的仓库根目录，避免留在 `hmall` 子目录。 |
| 双击窗口一闪而过，或直接执行 `.ps1` 被拒绝 | 在仓库根目录打开 PowerShell，通过 `.\run.cmd` 加工程参数运行，保留报错输出。入口只为本次脚本调用设置执行策略。 |
| JDK、Maven 或 Lombok 编译错误 | 复核 `mvn -version` 的 Java 路径。用户管理用 `.\run.cmd mp build`，脚本会指定 Lombok 1.18.46 并跳过有写库操作的测试。 |
| 用户管理根路径 404，分页接口报错 | 打开 `/doc.html`。分页必须同时提供 `pageNo` 和 `pageSize`，例如 `/users/page?pageNo=1&pageSize=2`。 |
| 用户管理报告 `Access denied` 或 `Incomplete local database setup` | 先区分 IDE 的 `3306` 与启动脚本的 `13306`。检查 `%LOCALAPPDATA%\mp-demo` 下的 `mysql.log`、`import.log` 和凭据文件是否齐全。不要删除已有数据目录强行重建。 |
| `Missing DB_PASSWORD`、`Missing HM_JWT_SECRET` 或 Compose 配置校验失败 | 检查 `hmall/.env` 文件名、非空值、引号和同名环境变量。Windows 需四项，虚拟机需前三项。MySQL 和 RabbitMQ 已初始化时要使用原密码。 |
| 只有旧容器，全部显示 `Exited` | 在正确目录执行 `docker compose ps -a`。只有旧练习容器时，按第 4 节执行首次创建命令。课程机注意保留 `&&`。 |
| SSH 正常，但 `Nacos is unavailable` 或请求超时 | 在虚拟机执行 `curl -fsS http://127.0.0.1:8848/nacos/v1/console/health/readiness`。若本机也失败，查 Nacos 日志。若返回 `OK` 但 Windows 不通，核对虚拟机 IP、端口映射、网络模式及防火墙对开发机的放行范围。 |
| Nacos 返回 `OK`，但网关等不到全部应用 | 检查 `9848` 及其余端口，再看 `HMALL_DEMO` 中缺少哪个服务，打开对应日志。脚本只补充缺失的 Nacos 配置，旧路由不会被本地文件自动覆盖。 |
| 网页能打开，搜索却返回 502、503 或无数据 | 对比第 7 节两条查询。网关可查而代理失败，查 Nginx 配置。网关也失败，查搜索服务注册、`9200` 和 `search-service.log` 的索引初始化记录。 |
| 构建 Elasticsearch 失败或提示 `ik_max_word` 不存在 | 检查 Docker 主机能否下载 [指定版本的 IK 插件](../hmall/deploy/elasticsearch/Dockerfile)。[索引映射](../hmall/search-service/src/main/resources/items-mapping.json) 依赖 IK，不能只启动原版 Elasticsearch。 |
| 网关正常，但 Nginx 或 Sentinel 下载失败 | 检查 Windows 能否访问 `nginx.org` 与 GitHub Releases。校验失败时不要跳过摘要检查，先确认下载的是完整压缩包或 JAR。 |
| 订单或支付失败 | 先核对库存、地址、演示余额，再检查 Seata 8091、RabbitMQ 5672 和交易、支付、用户服务日志。先确认订单状态再重试。 |

更深入的源码学习可阅读 [仓库首页](../README.md)、[商城模块说明](../hmall/README.md)、[课程和源码对照](../hmall/docs/课程对照.md) 及 [前端验收说明](../hmall/web/README.md)。
