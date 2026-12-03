import { Link } from "react-router-dom";
import { useAuth } from "../AuthContext";

export default function Footer() {
  const { user } = useAuth();
  return (
    <footer className="footer">
      <div className="footer-inner">
        <div className="footer-col">
          <h4>📚 LibraSmart</h4>
          <p>A smart library management system to search, borrow, return and manage books with role based access.</p>
        </div>
        <div className="footer-col">
          <h4>Quick links</h4>
          <Link to="/">Home</Link>
          {user ? (
            <>
              <Link to="/books">Books</Link>
              <Link to="/my">My Borrowings</Link>
              {user.role === "ADMIN" && <Link to="/admin">Admin Dashboard</Link>}
            </>
          ) : (
            <>
              <Link to="/login">Login</Link>
              <Link to="/register">Register</Link>
            </>
          )}
        </div>
        <div className="footer-col">
          <h4>Built with</h4>
          <p>React · Vite · Spring Boot · Spring Security (JWT) · MySQL</p>
        </div>
      </div>
      <div className="footer-bottom">
        © {new Date().getFullYear()} LibraSmart · Developed by <strong>Sahil Jarad</strong>
      </div>
    </footer>
  );
}
