import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext";
import { errorMessage } from "../api";

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [loginRole, setLoginRole] = useState("MEMBER");
  const [form, setForm] = useState({ email: "", password: "" });
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const onSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      await login(form.email, form.password, loginRole);
      navigate(loginRole === "ADMIN" ? "/admin" : "/books");
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="card auth-card">
      <h2>{loginRole === "ADMIN" ? "Admin Login" : "Member Login"}</h2>
      <div className="login-role-picker" aria-label="Choose account type">
        <button
          type="button"
          className={loginRole === "MEMBER" ? "login-role-option selected" : "login-role-option"}
          aria-pressed={loginRole === "MEMBER"}
          onClick={() => { setLoginRole("MEMBER"); setError(""); }}
        >
          Member
        </button>
        <button
          type="button"
          className={loginRole === "ADMIN" ? "login-role-option selected" : "login-role-option"}
          aria-pressed={loginRole === "ADMIN"}
          onClick={() => { setLoginRole("ADMIN"); setError(""); }}
        >
          Admin
        </button>
      </div>
      {error && <div className="alert alert-error">{error}</div>}
      <form onSubmit={onSubmit}>
        <label htmlFor="login-email">Email</label>
        <input id="login-email" name="email" type="email" autoComplete="username" value={form.email} onChange={onChange} required />
        <label htmlFor="login-password">Password</label>
        <input id="login-password" name="password" type="password" autoComplete="current-password" value={form.password} onChange={onChange} required />
        <button className="btn" disabled={loading}>{loading ? "Please wait..." : `Login as ${loginRole === "ADMIN" ? "Admin" : "Member"}`}</button>
      </form>
      <p>New here? <Link to="/register">Create an account</Link></p>
    </div>
  );
}
