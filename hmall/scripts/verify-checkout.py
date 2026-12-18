"""Verify checkout on a dedicated, running hmall demo database using normal accounts.

Example: python scripts/verify-checkout.py --rabbit-url http://localhost:15672
Creates two products and real orders, and spends 7 cents from the first test
account. Products are taken off sale on exit; completed orders remain available.
"""
import argparse
import base64
import json
import os
import time
import uuid
from datetime import datetime
from urllib.error import HTTPError
from urllib.parse import quote, urlencode
from urllib.request import Request, urlopen


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def wait_for(read, valid, timeout, label):
    deadline = time.monotonic() + timeout
    while True:
        value = read()
        if valid(value):
            return value
        if time.monotonic() >= deadline:
            raise AssertionError(f"{label} 超时，末次结果 = {value}")
        time.sleep(1)


class API:
    def __init__(self, url, authorization=None):
        self.url = url.rstrip("/")
        self.headers = {"Content-Type": "application/json"}
        if authorization:
            self.headers["Authorization"] = authorization

    def response(self, method, path, body=None):
        data = None if body is None else json.dumps(body, ensure_ascii=False).encode("utf-8")
        req = Request(self.url + path, method=method, data=data, headers=self.headers)
        try:
            with urlopen(req, timeout=20) as resp:
                status, raw = resp.status, resp.read().decode("utf-8")
        except HTTPError as err:
            status, raw = err.code, err.read().decode("utf-8", errors="replace")
        try:
            return status, json.loads(raw) if raw else None
        except ValueError:
            return status, raw

    def call(self, method, path, body=None):
        status, result = self.response(method, path, body)
        require(200 <= status < 300, f"{method} {path} -> HTTP {status} {result}")
        return result


def login(api, username, password):
    result = api.call("POST", "/users/login", {"username": username, "password": password})
    return API(api.url, result["token"]), result


def item(admin, tag, price, stock):
    info = {"name": tag, "brand": tag, "category": "验收商品", "price": price,
            "stock": stock, "status": 1, "image": "/products/xiaomi-14.jpg", "spec": "{}"}
    admin.call("POST", "/items", info)
    rows = admin.call("GET", "/items/page?" + urlencode({"brand": tag}))["list"]
    require(len(rows) == 1 and rows[0]["name"] == tag, "无法按本次验收标识定位商品")
    return rows[0]


def form(address, lines):
    return {"paymentType": 3, "addressId": address,
            "details": [{"itemId": item_id, "num": num} for item_id, num in lines]}


def add_cart(account, product):
    fields = {k: product[k] for k in ("name", "price", "spec", "image")}
    account.call("POST", "/carts", {**fields, "itemId": product["id"]})


def cart_ids(account):
    return {int(row["itemId"]) for row in account.call("GET", "/carts")}


def payment_status(account, pay_id):
    return next(row["status"] for row in account.call("GET", "/pay-orders") if int(row["id"]) == int(pay_id))


def replay_messages(mq, order_id, key, queue):
    endpoint = "/api/queues/%2F/" + quote(queue)
    def counters():
        data = mq.call("GET", endpoint)
        stats = data.get("message_stats", {})
        return (stats.get("deliver_get", 0), stats.get("ack", 0),
                data.get("messages_ready", 0) + data.get("messages_unacknowledged", 0))
    before = counters()
    for _ in range(2):
        result = mq.call("POST", "/api/exchanges/%2F/trade.direct/publish", {
            "properties": {"content_type": "application/json", "delivery_mode": 2},
            "routing_key": key, "payload": json.dumps({"orderId": order_id}), "payload_encoding": "string"
        })
        require(result.get("routed") is True, f"{key} 消息未路由")
    after = wait_for(counters, lambda c: c[0] >= before[0] + 2 and c[1] >= before[1] + 2 and c[2] == 0,
                     35, f"{queue} 重复消息投递及消费")
    print(f"PASS {key} 重复投递两条，{queue} 消费/确认计数 {before[:2]} -> {after[:2]}", flush=True)


def verify(args):
    api = API(args.gateway)
    admin, _ = login(api, os.getenv("HM_ADMIN_USER", "admin"), os.getenv("HM_ADMIN_PASSWORD", "admin123"))
    jack_login = (os.getenv("HM_BUYER_USER", "Jack"), os.getenv("HM_BUYER_PASSWORD", "123"))
    rose_login = (os.getenv("HM_OTHER_USER", "Rose"), os.getenv("HM_OTHER_PASSWORD", "123"))
    jack, jack_info = login(api, *jack_login)
    rose, rose_info = login(api, *rose_login)
    require(jack_info["userId"] != rose_info["userId"], "需要两个不同的买家账户")
    require(jack_info["balance"] >= 7, "第一个买家余额至少需要 7 分")
    jack_address = jack.call("GET", "/addresses")[0]["id"]
    rose_address = rose.call("GET", "/addresses")[0]["id"]
    run = "QA" + uuid.uuid4().hex[:10]
    created = []
    status_failures = []

    def rejected(account, method, path, body, message, expected_reason):
        status, result = account.response(method, path, body)
        require(status >= 400, f"{message} 应被拒绝，实际 HTTP {status} {result}")
        matches = status == 400 and expected_reason in str(result)
        if not matches:
            status_failures.append(f"{message}: 期望 400 和 {expected_reason}，实际 {status} {result}")
        print(f"{'PASS' if matches else 'FAIL'} {message} HTTP {status} {result}", flush=True)

    def stock(product_id):
        return api.call("GET", f"/items/{product_id}")["stock"]

    def balance(credentials):
        return login(api, *credentials)[1]["balance"]

    try:
        cheap = item(admin, run + "-A", 7, 3)
        created.append(cheap["id"])
        expensive = item(admin, run + "-B", rose_info["balance"] + 1, 1)
        created.append(expensive["id"])
        a, b = created
        print(f"本次标识 {run}，商品 {a}、{b}", flush=True)

        add_cart(jack, cheap)
        add_cart(rose, expensive)
        require(cart_ids(jack).intersection(created) == {a}, "Jack 的购物车隔离失败")
        require(cart_ids(rose).intersection(created) == {b}, "Rose 的购物车隔离失败")
        print("PASS 两个账户只读到各自加入的验收商品", flush=True)

        # 库存按商品 ID 顺序扣减。先扣有货商品，再遇到第二个库存不足的行。
        rejected(jack, "POST", "/orders", form(jack_address, [(a, 1), (b, 2)]), "多商品库存不足", "库存不足")
        require((stock(a), stock(b)) == (3, 1), "失败订单未回滚所有商品库存")
        require(a in cart_ids(jack), "失败订单提前清除了购物车")
        print("PASS 多商品下单失败后库存仍为 3、1，购物车保留", flush=True)

        expensive_order = rose.call("POST", "/orders", form(rose_address, [(b, 1)]))
        details = rose.call("GET", f"/orders/{expensive_order}")
        require(details["status"] == 1 and stock(b) == 0, "待付订单创建或预扣库存失败")
        expensive_payment = rose.call("POST", "/pay-orders", {"bizOrderNo": expensive_order, "payChannelCode": "balance"})
        pay_body = {"pw": os.getenv("HM_OTHER_PAY_PASSWORD", "123456")}
        rejected(rose, "POST", f"/pay-orders/{expensive_payment}", pay_body, "余额不足", "余额不足")
        require(balance(rose_login) == rose_info["balance"], "失败扣款改变了余额")
        require(rose.call("GET", f"/orders/{expensive_order}")["status"] == 1, "余额不足时订单未回滚到待付")
        require(payment_status(rose, expensive_payment) == 1, "失败后支付单状态错误")
        print(f"PASS 余额不足后订单 {expensive_order} 和支付单均待付，钱包余额不变", flush=True)

        paid_order = jack.call("POST", "/orders", form(jack_address, [(a, 1)]))
        require(jack.call("GET", f"/orders/{paid_order}")["userId"] == jack_info["userId"], "订单归属错误")
        rejected(jack, "GET", f"/orders/{expensive_order}", None, "Jack 查看 Rose 的本次订单", "订单不存在")
        rejected(rose, "GET", f"/orders/{paid_order}", None, "Rose 查看 Jack 的本次订单", "订单不存在")
        payment = {"bizOrderNo": paid_order, "payChannelCode": "balance"}
        pay_id = jack.call("POST", "/pay-orders", payment)
        require(jack.call("POST", "/pay-orders", payment) == pay_id, "重复申请产生了第二张支付单")
        pay_body = {"pw": os.getenv("HM_PAY_PASSWORD", "123456")}
        for _ in range(2):
            jack.call("POST", f"/pay-orders/{pay_id}", pay_body)
        paid = wait_for(lambda: jack.call("GET", f"/orders/{paid_order}"), lambda o: o["status"] == 2, 40, "订单支付确认")
        require(balance(jack_login) == jack_info["balance"] - 7 and stock(a) == 2, "重复支付造成多次扣款或扣库存")
        require(payment_status(jack, pay_id) == 2, "支付单未成功")
        wait_for(lambda: cart_ids(jack), lambda ids: a not in ids, 30, "Jack 的购物车异步清理")
        wait_for(lambda: cart_ids(rose), lambda ids: b not in ids, 30, "Rose 的购物车异步清理")
        print(f"PASS 订单 {paid_order}、支付单 {pay_id} 重复付款只扣 7 分，库存 3 -> 2", flush=True)

        timeout = (datetime.fromisoformat(details["expireTime"]) - datetime.fromisoformat(details["createTime"])).total_seconds()
        print(f"等待订单 {expensive_order} 超时关单，配置时长 {timeout:g} 秒", flush=True)
        wait_for(lambda: rose.call("GET", f"/orders/{expensive_order}"), lambda o: o["status"] == 5,
                 timeout + 45, "超时订单关闭")
        require(stock(b) == 1 and balance(rose_login) == rose_info["balance"], "超时释放库存或余额错误")
        print(f"PASS 订单 {expensive_order} 已关闭，库存 1 -> 0 -> 1", flush=True)

        if args.rabbit_url:
            auth = os.getenv("RABBIT_USER", "hmall") + ":" + os.environ["RABBIT_PASSWORD"]
            mq = API(args.rabbit_url, "Basic " + base64.b64encode(auth.encode()).decode())
            replay_messages(mq, paid_order, "pay.success", "trade.pay.success")
            replay_messages(mq, expensive_order, "order.timeout", "trade.order.timeout")
            require(jack.call("GET", f"/orders/{paid_order}")["payTime"] == paid["payTime"], "重复支付事件修改支付时间")
            require(rose.call("GET", f"/orders/{expensive_order}")["status"] == 5, "重复超时事件修改终态")
            require((stock(a), stock(b)) == (2, 1), "重复消息造成多次扣减或返还库存")
            require(balance(jack_login) == jack_info["balance"] - 7 and balance(rose_login) == rose_info["balance"],
                    "重复消息改变钱包余额")
            print("PASS 重复消息消费后订单、库存和余额均保持正确", flush=True)
        else:
            print("SKIP 重复消息投递（可指定 --rabbit-url）", flush=True)
        require(not status_failures, "\n".join(status_failures))
    finally:
        # 只清理当前测试两个账户中本轮创建的商品，保留已有购物车。
        for account in (jack, rose):
            for row in account.call("GET", "/carts"):
                if row["itemId"] in created:
                    account.call("DELETE", f"/carts/{row['id']}")
        for product_id in created:
            admin.call("PUT", f"/items/status/{product_id}/2")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--gateway", default=os.getenv("HM_GATEWAY_URL", "http://127.0.0.1:8080"))
    parser.add_argument("--rabbit-url", default=os.getenv("RABBIT_MANAGEMENT_URL"))
    verify(parser.parse_args())
