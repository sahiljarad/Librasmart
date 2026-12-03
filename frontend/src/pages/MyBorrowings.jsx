import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api, { errorMessage } from "../api";
import { useToast } from "../components/Toast";

export default function MyBorrowings() {
  const toast = useToast();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);

  const load = useCallback(async () => {
    try {
      const res = await api.get("/borrow/my");
      setItems(res.data);
    } catch (err) {
      toast(errorMessage(err), "error");
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    load();
  }, [load]);

  const giveBack = async (id) => {
    setBusyId(id);
    try {
      await api.post(`/borrow/${id}/return`);
      toast("Book returned. Thank you!");
      await load();
    } catch (err) {
      toast(errorMessage(err), "error");
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <div className="page-head">
        <h2>My Borrowings</h2>
        <Link to="/books" className="btn btn-small">Browse books</Link>
      </div>
      <div className="table-wrap">
        <table className="table-cards">
          <thead>
            <tr><th>Book</th><th>Borrowed</th><th>Due</th><th>Returned</th><th>Status</th><th></th></tr>
          </thead>
          <tbody>
            {items.map((b) => (
              <tr key={b.id}>
                <td data-label="Book"><strong>{b.bookTitle}</strong></td>
                <td data-label="Borrowed">{b.borrowDate}</td>
                <td data-label="Due">{b.dueDate}</td>
                <td data-label="Returned">{b.returnDate || "-"}</td>
                <td data-label="Status">
                  {b.returnDate ? <span className="ok">Returned</span> : b.overdue ? <span className="bad">Overdue</span> : "Borrowed"}
                </td>
                <td className="actions">
                  {!b.returnDate && (
                    <button className="btn btn-small" disabled={busyId === b.id} onClick={() => giveBack(b.id)}>
                      {busyId === b.id ? "..." : "Return"}
                    </button>
                  )}
                </td>
              </tr>
            ))}
            {!loading && items.length === 0 && (
              <tr className="empty-row"><td colSpan="6">You have not borrowed any books yet.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
