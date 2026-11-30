import axios from "axios";

export const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? "http://localhost:9000").replace(/\/$/, "");

const api = axios.create({
    baseURL: apiBaseUrl,
    withCredentials: true
});

export default api;