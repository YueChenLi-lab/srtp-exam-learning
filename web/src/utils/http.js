import axios from "axios";
import router from "../router";
import {ElMessage} from "element-plus";

axios.defaults.baseURL = import.meta.env.VITE_APP_API_URL;

const http = axios.create({
    timeout: 30000,  // AI接口响应较慢，设为30秒
    headers: {
        'Content-Type': 'application/json'
    }
});

// 请求拦截器 - 携带 token，AI 接口单独延长超时至 120s
http.interceptors.request.use(config => {
    const token = localStorage.getItem("token");
    if (token) {
        config.headers["token"] = token;
    }
    // AI 接口响应慢，覆盖为 120 秒
    if (config.url && config.url.includes('/ai/')) {
        config.timeout = 120000;
    }
    return config;
});

// Token 距过期剩余时间阈值：3天内自动刷新（毫秒）
const REFRESH_THRESHOLD = 3 * 24 * 60 * 60 * 1000;
let isRefreshing = false;

// 解析 JWT payload
function parseJwtPayload(token) {
    try {
        const base64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
        return JSON.parse(atob(base64));
    } catch {
        return null;
    }
}

// 检查并刷新 Token（在剩余有效期不足3天时自动刷新）
function checkAndRefreshToken() {
    const token = localStorage.getItem("token");
    if (!token || isRefreshing) return;
    const payload = parseJwtPayload(token);
    if (!payload || !payload.exp) return;
    const remaining = payload.exp * 1000 - Date.now();
    if (remaining < REFRESH_THRESHOLD && remaining > 0) {
        isRefreshing = true;
        http.post("/common/refreshToken").then(res => {
            if (res && res.data) {
                localStorage.setItem("token", res.data);
            }
        }).finally(() => {
            isRefreshing = false;
        });
    }
}

// 防止重复跳转登录页
let redirectingToLogin = false;

// 响应拦截器
http.interceptors.response.use(response => {
    // 每次成功响应后检查是否需要刷新 token
    checkAndRefreshToken();
    return response.data;
}, error => {
    if (!error.response) {
        ElMessage({message: "网络异常，请检查连接", type: "error"});
        return Promise.reject(error);
    }
    switch (error.response.status) {
        case 401: {
            const hadToken = !!localStorage.getItem("token");
            localStorage.removeItem("token");
            localStorage.removeItem("currentUser");
            // 只有持有 token 时才是"过期"，主动退出后的残留请求静默处理
            if (hadToken && !redirectingToLogin) {
                redirectingToLogin = true;
                ElMessage({message: "登录已过期，请重新登录", type: "error"});
                router.push("/login").finally(() => {
                    redirectingToLogin = false;
                });
            } else if (!hadToken && router.currentRoute.value.path !== '/login') {
                // 无 token 但不在登录页，静默跳转
                router.push("/login");
            }
            break;
        }
        case 409:
            ElMessage({message: error.response.data.data, type: "error"});
            break;
        case 400:
        case 403:
        case 413:
            ElMessage({message: error.response.data?.data || "请求无效或当前账号无权操作", type: "error"});
            break;
        case 404:
            ElMessage({message: "接口未找到", type: "error"});
            break;
        case 500:
            ElMessage({message: "服务器异常，请稍后重试", type: "error"});
            break;
        default:
            return Promise.reject(error);
    }
});

export default http;
