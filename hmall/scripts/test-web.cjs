/*
 * Live course acceptance: creates a new product and spends 1.23 of the
 * supplied demo account balance. Set HMALL_EVIDENCE_DIR to retain screenshots.
 * Requires Node and Playwright (npm install --no-save playwright).
 */
const {chromium} = require("playwright");
const assert = require("node:assert/strict");
const fs = require("node:fs/promises");
const path = require("node:path");

const portalUrl = process.env.PORTAL_URL || "http://127.0.0.1:18080";
const adminUrl = process.env.ADMIN_URL || "http://127.0.0.1:18082";
const sku = "HM" + Date.now();
const name = "课堂验收手机 " + sku;
const brand = "课程" + sku;
const evidence = process.env.HMALL_EVIDENCE_DIR;
const problems = [];

function checkPage(page) {
  page.setDefaultTimeout(20000);
  page.on("pageerror", e => problems.push(e.message));
  page.on("console", m => {
    if (m.type() === "error" || m.type() === "warning") problems.push(m.text());
  });
  page.on("response", r => {
    if (r.status() >= 400) problems.push(r.status() + " " + r.url());
  });
  page.on("dialog", async dialog => {
    problems.push(dialog.message());
    await dialog.dismiss();
  });
}

async function capture(page, stage) {
  if (!evidence) return;
  await fs.mkdir(evidence, {recursive: true});
  await page.screenshot({path: path.join(evidence, stage + ".png"), animations: "disabled"});
}

async function publish(admin) {
  await admin.goto(adminUrl);
  await admin.getByPlaceholder("请输入用户名").fill(process.env.HM_ADMIN_USER || "admin");
  await admin.getByPlaceholder("请输入密码").fill(process.env.HM_ADMIN_PASSWORD || "admin123");
  await admin.getByRole("button", {name: "登录"}).click();
  await admin.getByRole("button", {name: "新增商品"}).click();
  const dialog = admin.getByRole("dialog");
  const fields = {
    "商品名称": name, "商品分类": "手机", "商品品牌": brand, "商品价格（分）": "123",
    "商品库存": "3", "商品规格": '{"颜色":"黑色"}', "图片地址": "/products/xiaomi-14.jpg"
  };
  for (const [label, value] of Object.entries(fields)) {
    const item = dialog.locator(".el-form-item").filter({has: admin.getByText(label, {exact: true})});
    await item.locator("input").fill(value);
  }
  await dialog.getByRole("button", {name: /确\s*定/}).click();
  await dialog.waitFor({state: "hidden"});
  await admin.getByPlaceholder("品牌").fill(brand);
  await admin.getByRole("button", {name: "查询", exact: true}).click();
  const row = admin.getByRole("row").filter({hasText: name});
  await row.getByRole("button", {name: "上架"}).click();
  await row.getByRole("button", {name: "下架"}).waitFor();
  await capture(admin, "01-admin-published");
  return (await row.getByRole("cell").first().innerText()).trim();
}

async function buy(portal, itemId) {
  await portal.goto(portalUrl);
  assert.match(await portal.title(), /黑马商城/);
  await portal.getByRole("link", {name: "请登录"}).click();
  await portal.locator("#username").fill(process.env.HM_BUYER_USER || "Jack");
  await portal.locator("#password").fill(process.env.HM_BUYER_PASSWORD || "123");
  await portal.getByRole("button", {name: "登录"}).click();
  await portal.locator("#autocomplete").fill(sku);
  await portal.getByRole("button", {name: "搜索"}).click();
  const product = portal.locator(".item-box").filter({hasText: name});
  // 商品上架事件经 RabbitMQ 写入 ES。每次只通过页面的搜索按钮刷新。
  for (let attempt = 0; attempt < 30; attempt++) {
    if (await product.isVisible()) break;
    await portal.getByRole("button", {name: "搜索"}).click();
    try { await product.waitFor({timeout: 1000}); break; } catch (_) {}
  }
  await product.waitFor();
  assert.equal(await product.locator(".item-price").innerText(), "1.23");
  assert.ok(await product.locator("img").last().evaluate(img => img.complete && img.naturalWidth > 0));
  await capture(portal, "02-portal-search");
  await product.getByText("加入购物车").click();
  const cartItem = portal.locator(".goods-list").filter({hasText: name});
  await cartItem.waitFor();
  for (const item of await portal.locator(".cart-body .goods-list").all()) {
    const checkbox = item.getByRole("checkbox");
    if ((await item.innerText()).includes(name)) await checkbox.check();
    else if (await checkbox.isChecked()) await checkbox.uncheck();
  }
  await portal.getByRole("link", {name: "结算", exact: true}).click();
  await portal.locator(".sendGoods").filter({hasText: name}).waitFor();
  await portal.locator(".addr-item .name.selected").first().waitFor();
  assert.match(await portal.locator(".fc-price").innerText(), /1\.23/);
  await capture(portal, "03-order-confirmation");
  await portal.getByRole("link", {name: "提交订单"}).click();
  await portal.waitForURL("**/pay.html?id=*");
  const orderId = new URL(portal.url()).searchParams.get("id");
  assert.match(orderId, /^\d+$/);
  await portal.getByLabel("请输入支付密码：").fill(process.env.HM_PAY_PASSWORD || "123456");
  await portal.getByRole("button", {name: "确认支付"}).click();
  await portal.getByRole("heading", {name: /支付成功/}).waitFor();
  assert.match(await portal.locator(".paydetail").innerText(), /1\.23元/);
  assert.ok((await portal.locator(".paydetail").innerText()).includes("订单号：" + orderId));
  await capture(portal, "04-payment-receipt");
  return {itemId, orderId, product: name, paid: "1.23", viewport: "1440x900", evidence};
}

async function main() {
  const options = {headless: true};
  if (process.env.BROWSER_PATH) options.executablePath = process.env.BROWSER_PATH;
  else if (process.env.BROWSER_CHANNEL || process.platform === "win32") options.channel = process.env.BROWSER_CHANNEL || "msedge";
  const browser = await chromium.launch(options);
  try {
    const admin = await browser.newPage({viewport: {width: 1440, height: 900}});
    const portal = await browser.newPage({viewport: {width: 1440, height: 900}});
    checkPage(admin);
    checkPage(portal);
    const result = await buy(portal, await publish(admin));
    assert.deepEqual(problems, []);
    console.log(JSON.stringify(result, null, 2));
  } finally {
    if (problems.length) console.error(problems.join("\n"));
    await browser.close();
  }
}

main().catch(err => { console.error(err); process.exitCode = 1; });
