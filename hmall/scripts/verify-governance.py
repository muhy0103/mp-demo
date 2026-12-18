"""Exercise Nacos refresh, Sentinel fallback and Gateway routes on a running course demo."""
import argparse
import json
import time
from contextlib import contextmanager
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import Request, urlopen


def request(url, method="GET", body=None, headers=None):
    with urlopen(Request(url, data=body, method=method, headers=headers or {}), timeout=8) as response:
        return response.read().decode("utf-8")


def eventually(probe, description):
    deadline = time.monotonic() + 45
    while time.monotonic() < deadline:
        if probe():
            return
        time.sleep(0.5)
    raise AssertionError(description)


@contextmanager
def changed_config(server, data_id, replace):
    url = server + "/nacos/v1/cs/configs"
    params = {"dataId": data_id, "group": "HMALL_DEMO"}

    def read():
        return request(url + "?" + urlencode(params))

    def publish(content):
        result = request(url, "POST", urlencode(dict(params, type="yaml", content=content)).encode())
        if result != "true":
            raise RuntimeError("Nacos refused " + data_id)

    initial = read()
    changed = replace(initial)
    if initial == changed:
        raise AssertionError("Expected course config in " + data_id)
    publish(changed)
    try:
        yield
    finally:
        if read() == changed:
            publish(initial)
        else:
            raise RuntimeError("Config was edited concurrently: " + data_id)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--nacos", required=True, help="e.g. http://127.0.0.1:8848")
    parser.add_argument("--gateway", default="http://127.0.0.1:8080")
    args = parser.parse_args()
    token = json.loads(request(args.gateway + "/users/login", "POST", b'{"username":"Jack","password":"123"}',
                               {"Content-Type": "application/json"}))["token"]
    headers = {"Authorization": token, "Content-Type": "application/json"}

    def carts():
        return json.loads(request(args.gateway + "/carts", headers=headers))

    added = not carts()
    if added:
        request(args.gateway + "/carts", "POST", b'{"itemId":1}', headers)
    try:
        def live():
            return any(row.get("newPrice") is not None for row in carts())

        eventually(live, "Initial item lookup failed")
        import re
        with changed_config(args.nacos, "hmall-shared.yaml",
                            lambda value: re.sub(r"item-query-qps:\s*\d+", "item-query-qps: 0", value)):
            eventually(lambda: not live(), "Nacos refresh did not enable Sentinel fallback")
        eventually(live, "Restored items should include their current price")
    finally:
        if added:
            request(args.gateway + "/carts?ids=1", "DELETE", headers=headers)
    print("PASS: Sentinel returned a cart snapshot and recovered after Nacos refresh.")

    def search_works():
        try:
            response = json.loads(request(args.gateway + "/search/list?pageSize=1"))
            return "list" in response
        except HTTPError:
            return False

    eventually(search_works, "Initial search route unavailable")
    with changed_config(args.nacos, "gateway-routes.yaml",
                        lambda value: value.replace("lb://search-service", "lb://item-service")):
        eventually(lambda: not search_works(), "Gateway route did not change")
    eventually(search_works, "Gateway search route was not restored")
    print("PASS: Gateway applied and restored its search route while running.")


if __name__ == "__main__":
    main()
