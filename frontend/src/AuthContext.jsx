import { createContext, useContext, useState } from "react";
import api from "./api";

const AuthContext = createContext(null);
export const useAuth = () => useContext(AuthContext);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem("libra_user"));
    } catch {
      return null;
    }
  });

  const save = (data) => {
    localStorage.setItem("libra_user", JSON.stringify(data));
    setUser(data);
  };

  const login = async (email, password, expectedRole) => {
    const { data } = await api.post("/auth/login", { email, password });
    if (expectedRole && data.role !== expectedRole) {
      throw new Error(expectedRole === "ADMIN"
        ? "This account is not an admin account. Choose Member Login."
        : "This account is not a member account. Choose Admin Login.");
    }
    save(data);
  };

  const register = async (name, email, password) => {
    const { data } = await api.post("/auth/register", { name, email, password });
    save(data);
  };

  const logout = () => {
    localStorage.removeItem("libra_user");
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}
