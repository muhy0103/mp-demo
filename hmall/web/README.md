# 课程前端

商城和商品管理页面基于黑马商城课程示例的 Vue 2 静态页面，保留了原有页面结构、样式和 Element UI 表单。本工程将接口统一代理到网关，使用 Elasticsearch 搜索、真实地址、购物车和余额支付。管理端添加商品时填图片地址和以分计价的单价，保存后点击该行的「上架」。两个站点均能打开本地图片，例如 `/products/xiaomi-14.jpg`。[课程页面来源（固定版本）](https://github.com/fangshuiyun/hmall/tree/000e66b3b94ef0761ea6db60d692793cb9d0269c/hmall-nginx/html)

## 本机运行

从 hmall 目录执行以下命令。首次启动下载官方 Windows Nginx 1.28.0 并核验 SHA-256。后续可离线运行；运行文件位于当前用户的 LocalAppData/hmall-web 目录。

~~~powershell
.\scripts\start-web.ps1
# 自定义端口和网关地址
.\scripts\start-web.ps1 -PortalPort 18080 -AdminPort 18082 -GatewayHost 127.0.0.1 -GatewayPort 8080
# 停止同一对端口上的站点
.\scripts\start-web.ps1 -Stop
~~~

商城地址为 [127.0.0.1:18080](http://127.0.0.1:18080)，管理地址为 [127.0.0.1:18082](http://127.0.0.1:18082)。Compose 模板内商城监听 80，管理端监听 82，使用 GATEWAY_HOST 和 GATEWAY_PORT 连接网关。

## 浏览器验收

后端服务就绪后，下列命令会创建一个独立商品、以 123 分购买一件，并保留商品和订单。默认使用 admin/admin123 管理，使用 Jack/123 登录商城，以 123456 支付。浏览器测试支持 PORTAL_URL、ADMIN_URL、BROWSER_CHANNEL、BROWSER_PATH 和 HMALL_EVIDENCE_DIR 环境变量，账户也可通过脚本中的 HM_ADMIN_*、HM_BUYER_*、HM_PAY_PASSWORD 变量指定。

~~~powershell
# 安装到系统临时目录，复用系统 Edge。
$qaDeps = Join-Path $env:TEMP 'hmall-web-qa'
npm install --prefix $qaDeps playwright@1.60.0
$env:NODE_PATH = Join-Path $qaDeps 'node_modules'
$env:HMALL_EVIDENCE_DIR = Join-Path $qaDeps 'screenshots'
node .\scripts\test-web.cjs
~~~

## 商品图来源

初始商品使用 GSMArena 对应机型的产品缩略图。下表按商品库 ID 排列。

| 商品 ID | 图像来源 |
| --- | --- |
| 1 | [huawei-mate-60-pro](https://fdn2.gsmarena.com/vv/bigpic/huawei-mate-60-pro.jpg) |
| 2 | [xiaomi-14](https://fdn2.gsmarena.com/vv/bigpic/xiaomi-14.jpg) |
| 3 | [apple-iphone-15-pro](https://fdn2.gsmarena.com/vv/bigpic/apple-iphone-15-pro.jpg) |
| 4 | [oppo-find-x7](https://fdn2.gsmarena.com/vv/bigpic/oppo-find-x7.jpg) |
| 5 | [vivo-x100-pro](https://fdn2.gsmarena.com/vv/bigpic/vivo-x100-pro.jpg) |
| 6 | [honor-magic6-pro](https://fdn2.gsmarena.com/vv/bigpic/honor-magic6-pro.jpg) |
| 7 | [samsung-galaxy-s24-ultra-5g-sm-s928](https://fdn2.gsmarena.com/vv/bigpic/samsung-galaxy-s24-ultra-5g-sm-s928.jpg) |
| 8 | [oneplus-12](https://fdn2.gsmarena.com/vv/bigpic/oneplus-12.jpg) |
| 9 | [xiaomi-redmi-k70-pro](https://fdn2.gsmarena.com/vv/bigpic/xiaomi-redmi-k70-pro.jpg) |
| 10 | [meizu-21](https://fdn2.gsmarena.com/vv/bigpic/meizu-21.jpg) |
