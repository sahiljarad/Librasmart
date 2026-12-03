import { useCallback, useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import api, { errorMessage } from "../api";
import { useToast } from "../components/Toast";

function csvCell(value) {
  const text = String(value ?? "");
  const safe = /^[\t\r ]*[=+\-@]/.test(text) ? `'${text}` : text;
  return `"${safe.replaceAll('"', '""')}"`;
}

export default function Admin() {
  const toast = useToast();
  const [stats, setStats] = useState(null);
  const [analytics, setAnalytics] = useState(null);
  const [items, setItems] = useState([]);
  const [months, setMonths] = useState(6);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("all");
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    try {
      const [statsResponse, allResponse, analyticsResponse] = await Promise.all([
        api.get("/borrow/stats"),
        api.get("/borrow/all"),
        api.get("/borrow/analytics", { params: { months } }),
      ]);
      setStats(statsResponse.data);
      setItems(allResponse.data);
      setAnalytics(analyticsResponse.data);
    } catch (err) {
      toast(errorMessage(err), "error");
    }
  }, [months, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const filteredItems = useMemo(() => {
    const term = search.trim().toLowerCase();
    return items.filter((item) => {
      const status = item.returnDate ? "returned" : item.overdue ? "overdue" : "active";
      const matchesStatus = statusFilter === "all" || status === statusFilter;
      const matchesSearch = !term || [item.userName, item.bookTitle, item.borrowDate, item.dueDate]
        .some((value) => String(value ?? "").toLowerCase().includes(term));
      return matchesStatus && matchesSearch;
    });
  }, [items, search, statusFilter]);

  const markReturned = async (id) => {
    setBusyId(id);
    try {
      await api.post(`/borrow/${id}/return`);
      toast("Marked as returned.");
      await load();
    } catch (err) {
      toast(errorMessage(err), "error");
    } finally {
      setBusyId(null);
    }
  };

  const downloadReport = () => {
    const columns = ["Loan ID", "Member", "Book", "Borrowed", "Due", "Returned", "Status"];
    const rows = filteredItems.map((item) => [
      item.id,
      item.userName,
      item.bookTitle,
      item.borrowDate,
      item.dueDate,
      item.returnDate || "",
      item.returnDate ? "Returned" : item.overdue ? "Overdue" : "Active",
    ]);
    const csv = [columns, ...rows].map((row) => row.map(csvCell).join(",")).join("\r\n");
    const url = URL.createObjectURL(new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" }));
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = "librasmart-borrowings-report.csv";
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 0);
  };

  const maxMonthlyBorrowings = Math.max(1, ...(analytics?.monthlyBorrowings || []).map((item) => item.borrowings));

  return (
    <div className="admin-dashboard">
      <div className="page-head admin-page-head">
        <div>
          <p className="eyebrow">LIBRARY OPERATIONS</p>
          <h2>Admin dashboard</h2>
          <p className="muted">A live view of your collection and lending activity.</p>
        </div>
        <Link to="/books" className="btn btn-accent btn-small">Manage books</Link>
      </div>

      {stats && (
        <div className="stats">
          <div className="card stat"><span className="stat-icon">▤</span><h1>{stats.totalBooks}</h1><p>Book titles</p></div>
          <div className="card stat"><span className="stat-icon">♙</span><h1>{stats.totalMembers}</h1><p>Members</p></div>
          <div className="card stat"><span className="stat-icon">↗</span><h1>{stats.activeBorrowings}</h1><p>Active loans</p></div>
          <div className="card stat"><span className="stat-icon">!</span><h1 className="bad">{stats.overdueBorrowings}</h1><p>Overdue loans</p></div>
        </div>
      )}

      <section className="report-section">
        <div className="section-heading">
          <div><h3>Lending insights</h3><p className="muted">Borrowing activity and most requested titles.</p></div>
          <label className="period-picker">
            Reporting period
            <select value={months} onChange={(event) => setMonths(Number(event.target.value))}>
              <option value={3}>Last 3 months</option>
              <option value={6}>Last 6 months</option>
              <option value={12}>Last 12 months</option>
            </select>
          </label>
        </div>
        <div className="insights-grid">
          <section className="card insight-card">
            <h4>Borrowings by month</h4>
            <p className="muted small">New loans opened during each month</p>
            {analytics?.monthlyBorrowings?.length ? (
              <div className="monthly-chart">
                {analytics.monthlyBorrowings.map((item) => (
                  <div className="month-column" key={item.month}>
                    <span className="chart-value">{item.borrowings}</span>
                    <div className="chart-track">
                      <div className="chart-bar" style={{ height: `${Math.max(4, item.borrowings / maxMonthlyBorrowings * 100)}%` }} />
                    </div>
                    <span className="month-label">{item.month}</span>
                  </div>
                ))}
              </div>
            ) : <p className="muted empty-insight">No borrowing activity for this period.</p>}
          </section>
          <section className="card insight-card">
            <h4>Most borrowed books</h4>
            <p className="muted small">Top titles in the selected reporting period</p>
            {analytics?.popularBooks?.length ? (
              <ol className="popular-list">
                {analytics.popularBooks.map((book, index) => (
                  <li key={`${book.title}-${index}`}>
                    <span className="rank">{index + 1}</span>
                    <span className="popular-title">{book.title}</span>
                    <strong>{book.borrowings}</strong>
                  </li>
                ))}
              </ol>
            ) : <p className="muted empty-insight">No borrowing activity for this period.</p>}
          </section>
        </div>
      </section>

      <section className="report-section">
        <div className="section-heading">
          <div><h3>Collection by category</h3><p className="muted">Available copies compared with total copies.</p></div>
        </div>
        <div className="card category-card">
          {analytics?.categoryInventory?.length ? analytics.categoryInventory.map((category) => {
            const availablePercent = category.totalCopies
              ? Math.round(category.availableCopies / category.totalCopies * 100)
              : 0;
            return (
              <div className="category-row" key={category.category}>
                <div className="category-info">
                  <strong>{category.category}</strong>
                  <span>{category.titles} {category.titles === 1 ? "title" : "titles"} · {category.availableCopies}/{category.totalCopies} copies available</span>
                </div>
                <div className="category-track" role="progressbar" aria-label={`${category.category} copies available`} aria-valuenow={availablePercent} aria-valuemin="0" aria-valuemax="100">
                  <span style={{ width: `${availablePercent}%` }} />
                </div>
              </div>
            );
          }) : <p className="muted empty-insight">No books have been added to the collection yet.</p>}
        </div>
      </section>

      <section className="report-section">
        <div className="section-heading borrowing-heading">
          <div><h3>Borrowing records</h3><p className="muted">{filteredItems.length} of {items.length} records</p></div>
          <button className="btn btn-small" onClick={downloadReport} disabled={filteredItems.length === 0}>Download CSV</button>
        </div>
        <div className="record-filters">
          <input aria-label="Search borrowing records" placeholder="Search member or book..." value={search} onChange={(event) => setSearch(event.target.value)} />
          <select aria-label="Filter by borrowing status" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
            <option value="all">All statuses</option>
            <option value="active">Active</option>
            <option value="overdue">Overdue</option>
            <option value="returned">Returned</option>
          </select>
        </div>
        <div className="table-wrap">
          <table className="table-cards">
            <thead>
              <tr><th>Member</th><th>Book</th><th>Borrowed</th><th>Due</th><th>Status</th><th></th></tr>
            </thead>
            <tbody>
              {filteredItems.map((b) => (
                <tr key={b.id}>
                  <td data-label="Member">{b.userName}</td>
                  <td data-label="Book"><strong>{b.bookTitle}</strong></td>
                  <td data-label="Borrowed">{b.borrowDate}</td>
                  <td data-label="Due">{b.dueDate}</td>
                  <td data-label="Status">
                    {b.returnDate ? <span className="ok">Returned {b.returnDate}</span> : b.overdue ? <span className="bad">Overdue</span> : "Borrowed"}
                  </td>
                  <td className="actions">
                    {!b.returnDate && (
                      <button className="btn btn-small" disabled={busyId === b.id} onClick={() => markReturned(b.id)}>
                        {busyId === b.id ? "..." : "Mark returned"}
                      </button>
                    )}
                  </td>
                </tr>
              ))}
              {filteredItems.length === 0 && <tr className="empty-row"><td colSpan="6">No borrowing records match these filters.</td></tr>}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
