import { useEffect, useState } from "react";
import { Link, NavLink, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../AuthContext";

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [open, setOpen] = useState(false);

  // close the mobile menu whenever the page changes
  useEffect(() => setOpen(false), [location.pathname]);

  const onLogout = () => {
    logout();
    navigate("/login");
  };

  const cls = ({ isActive }) => (isActive ? "active" : undefined);

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <Link to="/" className="brand">
          <span className="brand-logo">📚</span> LibraSmart
        </Link>

        <button
          className="menu-toggle"
          aria-label="Toggle menu"
          aria-expanded={open}
          onClick={() => setOpen(!open)}
        >
          <span className={open ? "bar open" : "bar"} />
        </button>

        <nav className={open ? "nav-links show" : "nav-links"}>
          <NavLink to="/" end className={cls}>Home</NavLink>
          {user ? (
            <>
              <NavLink to="/books" className={cls}>Books</NavLink>
              <NavLink to="/my" className={cls}>My Borrowings</NavLink>
              {user.role === "ADMIN" && <NavLink to="/admin" className={cls}>Admin</NavLink>}
              <span className="user-chip">👤 {user.name} <small>({user.role})</small></span>
              <button className="btn btn-small btn-light" onClick={onLogout}>Logout</button>
            </>
          ) : (
            <>
              <NavLink to="/login" className={cls}>Login</NavLink>
              <Link to="/register" className="btn btn-small btn-accent">Register</Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
