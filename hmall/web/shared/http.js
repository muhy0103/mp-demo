axios.defaults.baseURL = "/api";
axios.defaults.timeout = 12000;

const util = {
  store: {
    set(key, value) { sessionStorage.setItem(key, JSON.stringify(value)); },
    get(key) { return JSON.parse(sessionStorage.getItem(key)); },
    del(key) { sessionStorage.removeItem(key); }
  },
  isLogin() { return Boolean(sessionStorage.getItem("token")); },
  getUser() { return this.store.get("user-info"); },
  logout() {
    sessionStorage.clear();
    location.assign("/login.html");
  },
  requireLogin() {
    if (this.isLogin()) return true;
    this.store.set("return-url", location.pathname + location.search + location.hash);
    location.assign("/login.html");
    return false;
  },
  finishLogin(account) {
    const {token, ...user} = account;
    if (!token) throw new Error("登录服务未返回凭证");
    sessionStorage.setItem("token", token);
    this.store.set("user-info", user);
    const path = this.store.get("return-url");
    this.store.del("return-url");
    location.assign(path && /^\/(?!\/)/.test(path) ? path : "/");
  },
  readId(body) {
    if (typeof body !== "string") return body;
    const raw = body.trim();
    if (/^\d+$/.test(raw)) return raw;
    try { return JSON.parse(raw); } catch (_) { return raw; }
  },
  getUrlParam(name) { return new URLSearchParams(location.search).get(name) || ""; },
  formatPrice(cents) { return cents == null ? "" : (Number(cents) / 100).toFixed(2); },
  spec(value) {
    if (!value) return {};
    try {
      const obj = typeof value === "string" ? JSON.parse(value) : value;
      if (obj && typeof obj === "object") return obj;
    } catch (_) {
      // 旧版商品库也保存纯文本规格。
    }
    return {规格: value};
  },
  errorMessage(err) {
    const data = err.response && err.response.data;
    return data && (data.msg || data.message) || err.message || "请求失败";
  }
};

Vue.config.productionTip = false;
axios.interceptors.request.use(config => {
  const token = sessionStorage.getItem("token");
  if (token) config.headers.authorization = token;
  return config;
});
axios.interceptors.response.use(response => {
  const body = response.data;
  if (body && typeof body === "object" && body.code >= 400) {
    const error = new Error(body.msg || "请求失败");
    error.response = response;
    return Promise.reject(error);
  }
  return response;
}, error => {
  if (error.response && error.response.status === 401 && location.pathname !== "/login.html") {
    sessionStorage.removeItem("token");
    sessionStorage.removeItem("user-info");
    util.requireLogin();
  }
  return Promise.reject(error);
});
