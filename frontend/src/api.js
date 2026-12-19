import axios from "axios";

const api = axios.create({
  baseURL: `${(import.meta.env.VITE_API_BASE_URL || "http://localhost:8080")
    .replace(/\/+$/, "")
    .replace(/\/api$/i, "")}/api`,
  headers: {
    "Content-Type": "application/json",
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("shopstack_token");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use((response) => response, (error) => {
  if (error.response?.status === 401) {
    localStorage.removeItem("shopstack_token");
    window.dispatchEvent(new Event("shopstack:session-expired"));
  }
  return Promise.reject(error);
});

export default api;
