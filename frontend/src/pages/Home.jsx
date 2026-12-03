import { Link } from "react-router-dom";
import { useAuth } from "../AuthContext";

const features = [
  { icon: "🔎", title: "Find your next read", text: "Search the catalogue by title, author or category, then check copy availability." },
  { icon: "📖", title: "Simple borrowing", text: "Borrow available books and see due dates and return status in one place." },
  { icon: "⏰", title: "Stay on top of due dates", text: "See active and overdue loans so returns are easier to manage." },
  { icon: "🛡️", title: "Purpose-built access", text: "Members manage their own loans while library admins manage books and circulation." },
  { icon: "📊", title: "Useful library insights", text: "Admins can review borrowing trends, popular books and collection availability." },
  { icon: "📱", title: "Ready for everyday use", text: "A responsive interface for mobile, tablet and desktop screens." },
];

const steps = [
  { n: "1", title: "Create an account", text: "Register as a member in a few seconds." },
  { n: "2", title: "Search the catalogue", text: "Browse available copies and pick your book." },
  { n: "3", title: "Borrow & return", text: "Borrow up to 3 books at a time and return them from My Borrowings." },
];

export default function Home() {
  const { user } = useAuth();

  return (
    <>
      <section className="hero">
        <div className="hero-inner">
          <span className="hero-badge">A better way to run your library</span>
          <h1>Your library, <span className="hl">in good order</span>.</h1>
          <p>
            Bring the catalogue and borrowing workflow together. Members can find and track books,
            while library teams can manage the collection and understand lending activity.
          </p>
          <div className="hero-actions">
            {user ? (
              <>
                <Link to="/books" className="btn btn-accent btn-lg">Browse books</Link>
                {user.role === "ADMIN"
                  ? <Link to="/admin" className="btn btn-outline btn-lg">Admin dashboard</Link>
                  : <Link to="/my" className="btn btn-outline btn-lg">My borrowings</Link>}
              </>
            ) : (
              <>
                <Link to="/register" className="btn btn-accent btn-lg">Create a member account</Link>
                <Link to="/login" className="btn btn-outline btn-lg">Member or admin login</Link>
              </>
            )}
          </div>
          <ul className="hero-facts">
            <li><strong>14 days</strong> standard loan period</li>
            <li><strong>3 books</strong> maximum active loans</li>
            <li><strong>One place</strong> for books and borrowing</li>
          </ul>
        </div>
      </section>

      <section className="section container">
        <h2 className="section-title">Designed for the whole library</h2>
        <p className="section-sub">The everyday tools members and library teams need, without getting in the way.</p>
        <div className="feature-grid">
          {features.map((f) => (
            <div className="card feature" key={f.title}>
              <div className="feature-icon">{f.icon}</div>
              <h3>{f.title}</h3>
              <p>{f.text}</p>
            </div>
          ))}
        </div>
      </section>

      <section className="section role-section">
        <div className="container">
          <h2 className="section-title">A clear place for every role</h2>
          <p className="section-sub">Choose the path that fits what you need to do.</p>
          <div className="role-grid">
            <article className="card role-card">
              <span className="role-icon">📚</span>
              <h3>For members</h3>
              <p>Discover books, check availability, borrow titles and keep track of upcoming due dates.</p>
              <div className="role-actions">
                <Link to={user ? "/books" : "/register"} className="btn btn-accent btn-small">
                  {user ? "Browse books" : "Create account"}
                </Link>
                {!user && <Link to="/login" className="role-text-link">Member login</Link>}
              </div>
            </article>
            <article className="card role-card">
              <span className="role-icon">🗂️</span>
              <h3>For library teams</h3>
              <p>Manage the catalogue, monitor circulation and use reports to understand collection activity.</p>
              <div className="role-actions">
                <Link to={user?.role === "ADMIN" ? "/admin" : "/login"} className="btn btn-small">
                  {user?.role === "ADMIN" ? "Open dashboard" : "Admin login"}
                </Link>
              </div>
            </article>
          </div>
        </div>
      </section>

      <section className="section alt">
        <div className="container">
          <h2 className="section-title">How it works</h2>
          <div className="steps">
            {steps.map((s) => (
              <div className="step" key={s.n}>
                <div className="step-n">{s.n}</div>
                <h3>{s.title}</h3>
                <p>{s.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="section container">
        <div className="card cta">
          <div>
            <h2>{user ? "Welcome back to your library" : "Ready to get started?"}</h2>
            <p>{user ? "Pick up where you left off and keep your library tasks moving." : "Create a member account or sign in with your library role."}</p>
          </div>
          <Link to={user ? "/books" : "/login"} className="btn btn-accent btn-lg">
            {user ? "Go to books" : "Choose login"}
          </Link>
        </div>
      </section>
    </>
  );
}
