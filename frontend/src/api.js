import axios from "axios";

const api = axios.create({
   baseURL: `${import.meta.env.VITE_API_BASE_URL}/api`,
});

// Attach the JWT to every request
api.interceptors.request.use((config) => {
  const saved = localStorage.getItem("libra_user");
  if (saved) {
    const { token } = JSON.parse(saved);
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// If the token is expired/invalid, send the user back to the login page
api.interceptors.response.use(
  (res) => res,
  (err) => {
    const isAuthCall = err.config?.url?.startsWith("/auth/");
    if (err.response?.status === 401 && !isAuthCall) {
      localStorage.removeItem("libra_user");
      window.location.href = "/login";
    }
    return Promise.reject(err);
  }
);

export function errorMessage(err) {
  const data = err.response?.data;
  if (data?.errors) return Object.values(data.errors).join(". ");
  return data?.message || err.message || "Cannot reach the server. Is the backend running?";
}

export default api;
