import { useCallback, useEffect, useState } from "react";
import api, { errorMessage } from "../api";
import { useAuth } from "../AuthContext";
import { useToast } from "../components/Toast";
import Modal from "../components/Modal";

const emptyForm = { title: "", author: "", isbn: "", category: "", totalCopies: 1 };

function BookCover({ book, refreshToken }) {
  const [source, setSource] = useState("loading");
  const [uploadedSrc, setUploadedSrc] = useState("");
  const [unavailable, setUnavailable] = useState(false);

  useEffect(() => {
    let active = true;
    let objectUrl;
    setSource("loading");
    setUploadedSrc("");
    setUnavailable(false);

    api.get(`/books/${book.id}/cover`, { responseType: "blob" })
      .then((response) => {
        objectUrl = URL.createObjectURL(response.data);
        if (active) {
          setUploadedSrc(objectUrl);
          setSource("uploaded");
        } else {
          URL.revokeObjectURL(objectUrl);
        }
      })
      .catch(() => {
        if (active) setSource("isbn");
      });

    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [book.id, refreshToken]);

  const onError = () => {
    if (source === "uploaded") {
      setSource("isbn");
    } else {
      setUnavailable(true);
    }
  };

  return (
    <div className="book-cover">
      {source === "loading" ? (
        <div className="book-cover-placeholder" aria-label={`Loading cover for ${book.title}`}>
          <span>{book.title}</span>
        </div>
      ) : unavailable ? (
        <div className="book-cover-placeholder" aria-label={`No cover available for ${book.title}`}>
          <span>{book.title}</span>
        </div>
      ) : (
        <img
          src={source === "uploaded"
            ? uploadedSrc
            : `https://covers.openlibrary.org/b/isbn/${encodeURIComponent(book.isbn)}-M.jpg?default=false`}
          alt={`Cover of ${book.title}`}
          loading="lazy"
          onError={onError}
        />
      )}
    </div>
  );
}

export default function Books() {
  const { user } = useAuth();
  const toast = useToast();
  const isAdmin = user?.role === "ADMIN";

  const [data, setData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [search, setSearch] = useState("");
  const [query, setQuery] = useState("");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);

  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState(emptyForm);
  const [coverFile, setCoverFile] = useState(null);
  const [coverPreview, setCoverPreview] = useState("");
  const [coverRefresh, setCoverRefresh] = useState(0);
  const [coverError, setCoverError] = useState("");
  const [editingId, setEditingId] = useState(null);
  const [formError, setFormError] = useState("");
  const [saving, setSaving] = useState(false);

  const [toDelete, setToDelete] = useState(null);
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    if (!coverFile) {
      setCoverPreview("");
      return undefined;
    }
    const previewUrl = URL.createObjectURL(coverFile);
    setCoverPreview(previewUrl);
    return () => URL.revokeObjectURL(previewUrl);
  }, [coverFile]);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await api.get("/books", { params: { search: query, page, size: 6 } });
      // if the last book of a page was deleted, step back one page
      if (res.data.content.length === 0 && page > 0) {
        setPage(page - 1);
        return;
      }
      setData(res.data);
    } catch (err) {
      toast(errorMessage(err), "error");
    } finally {
      setLoading(false);
    }
  }, [query, page, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const onSearch = (e) => {
    e.preventDefault();
    setPage(0);
    setQuery(search.trim());
  };

  const clearSearch = () => {
    setSearch("");
    setQuery("");
    setPage(0);
  };

  /* ---------- borrow ---------- */
  const borrow = async (id) => {
    setBusyId(id);
    try {
      await api.post(`/borrow/${id}`);
      toast("Book borrowed. Due in 14 days.");
      await load();
    } catch (err) {
      toast(errorMessage(err), "error");
    } finally {
      setBusyId(null);
    }
  };

  /* ---------- add / edit ---------- */
  const openAdd = () => {
    setEditingId(null);
    setForm(emptyForm);
    setCoverFile(null);
    setCoverError("");
    setFormError("");
    setShowForm(true);
  };

  const openEdit = (b) => {
    setEditingId(b.id);
    setForm({ title: b.title, author: b.author, isbn: b.isbn, category: b.category || "", totalCopies: b.totalCopies });
    setCoverFile(null);
    setCoverError("");
    setFormError("");
    setShowForm(true);
  };

  const closeForm = useCallback(() => setShowForm(false), []);

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const onCoverChange = (e) => {
    const file = e.target.files?.[0] || null;
    if (!file) {
      setCoverFile(null);
      setCoverError("");
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      setCoverFile(null);
      setCoverError("Cover image must be 5 MB or smaller.");
      e.target.value = "";
      return;
    }
    if (!["image/jpeg", "image/png", "image/gif"].includes(file.type)) {
      setCoverFile(null);
      setCoverError("Choose a JPEG, PNG, or GIF image.");
      e.target.value = "";
      return;
    }
    setCoverError("");
    setCoverFile(file);
  };

  const onSubmit = async (e) => {
    e.preventDefault();
    if (coverError) return;
    setFormError("");
    setSaving(true);
    const payload = { ...form, totalCopies: Number(form.totalCopies) };
    try {
      let requestBody = payload;
      if (coverFile) {
        requestBody = new FormData();
        requestBody.append("book", new Blob([JSON.stringify(payload)], { type: "application/json" }));
        requestBody.append("cover", coverFile);
      }
      if (editingId) {
        await api.put(`/books/${editingId}`, requestBody);
        toast("Book updated.");
      } else {
        await api.post("/books", requestBody);
        toast("Book added.");
      }
      if (coverFile) setCoverRefresh((version) => version + 1);
      setShowForm(false);
      await load();
    } catch (err) {
      setFormError(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  /* ---------- delete ---------- */
  const confirmDelete = async () => {
    setBusyId(toDelete.id);
    try {
      await api.delete(`/books/${toDelete.id}`);
      toast(`"${toDelete.title}" deleted.`);
      setToDelete(null);
      await load();
    } catch (err) {
      toast(errorMessage(err), "error");
      setToDelete(null);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <div className="page-head">
        <div>
          <h2>Books</h2>
          <p className="muted">{data.totalElements} book{data.totalElements === 1 ? "" : "s"} in the catalogue</p>
        </div>
        {isAdmin && <button className="btn btn-accent" onClick={openAdd}>＋ Add new book</button>}
      </div>
      {!isAdmin && (
        <p className="book-management-note">
          Your current role is {user?.role}. Adding, editing, and deleting books is restricted to Admin accounts.
          Sign in with an admin account to manage the catalogue.
        </p>
      )}

      <form className="search-row" onSubmit={onSearch}>
        <input
          placeholder="Search by title, author or category"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button className="btn">Search</button>
        {query && <button type="button" className="btn btn-light" onClick={clearSearch}>Clear</button>}
      </form>

      {loading && data.content.length === 0 ? (
        <p className="muted">Loading books...</p>
      ) : (
        <div className="grid">
          {data.content.map((b) => (
            <div className="card book-card" key={b.id}>
              <BookCover book={b} refreshToken={coverRefresh} />
              <div className="book-card-info">
                <h3>{b.title}</h3>
                <p className="muted">by {b.author}</p>
                <p>
                  <span className="tag">{b.category || "General"}</span>
                  <span className="muted small">ISBN {b.isbn}</span>
                </p>
                <p>
                  Available:{" "}
                  <strong className={b.availableCopies > 0 ? "ok" : "bad"}>{b.availableCopies}</strong> / {b.totalCopies}
                </p>
              </div>
              <div className="book-card-actions">
                <button
                  className="btn btn-small"
                  disabled={b.availableCopies === 0 || busyId === b.id}
                  onClick={() => borrow(b.id)}
                >
                  {busyId === b.id ? "Please wait..." : b.availableCopies === 0 ? "Unavailable" : "Borrow"}
                </button>
                {isAdmin && (
                  <>
                    <button className="btn btn-small btn-light" onClick={() => openEdit(b)}>Edit</button>
                    <button className="btn btn-small btn-danger" onClick={() => setToDelete(b)}>Delete</button>
                  </>
                )}
              </div>
            </div>
          ))}
          {data.content.length === 0 && <p>No books found.</p>}
        </div>
      )}

      <div className="pager">
        <button className="btn btn-small" disabled={page === 0} onClick={() => setPage(page - 1)}>← Previous</button>
        <span>Page {data.totalPages === 0 ? 0 : page + 1} of {data.totalPages}</span>
        <button className="btn btn-small" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next →</button>
      </div>

      {/* Add / Edit modal */}
      {showForm && (
        <Modal title={editingId ? "Edit book" : "Add a new book"} onClose={closeForm}>
          {formError && <div className="alert alert-error">{formError}</div>}
          <form onSubmit={onSubmit}>
            <label>Title</label>
            <input name="title" value={form.title} onChange={onChange} required autoFocus />
            <label>Author</label>
            <input name="author" value={form.author} onChange={onChange} required />
            <label>ISBN</label>
            <input name="isbn" value={form.isbn} onChange={onChange} required />
            <label>Category</label>
            <input name="category" value={form.category} onChange={onChange} placeholder="e.g. Programming" />
            <label>Total copies</label>
            <input name="totalCopies" type="number" min="1" value={form.totalCopies} onChange={onChange} required />
            <label htmlFor="book-cover-upload">Cover image (optional)</label>
            <input
              id="book-cover-upload"
              type="file"
              accept="image/jpeg,image/png,image/gif"
              onChange={onCoverChange}
            />
            <p className="muted small cover-help">
              JPEG, PNG, or GIF, up to 5 MB. {editingId ? "Choose an image to replace the current cover." : ""}
            </p>
            {coverError && <div className="alert alert-error">{coverError}</div>}
            {coverPreview && (
              <div className="cover-preview">
                <img src={coverPreview} alt="Selected book cover preview" />
                <span>{coverFile.name}</span>
              </div>
            )}
            <div className="modal-actions">
              <button type="button" className="btn btn-light" onClick={closeForm}>Cancel</button>
              <button className="btn btn-accent" disabled={saving || Boolean(coverError)}>
                {saving ? "Saving..." : editingId ? "Update book" : "Add book"}
              </button>
            </div>
          </form>
        </Modal>
      )}

      {/* Delete confirmation modal */}
      {toDelete && (
        <Modal title="Delete book?" onClose={() => setToDelete(null)}>
          <p>
            Are you sure you want to delete <strong>{toDelete.title}</strong>? This cannot be undone.
          </p>
          <div className="modal-actions">
            <button className="btn btn-light" onClick={() => setToDelete(null)}>Cancel</button>
            <button className="btn btn-danger" disabled={busyId === toDelete.id} onClick={confirmDelete}>
              {busyId === toDelete.id ? "Deleting..." : "Yes, delete"}
            </button>
          </div>
        </Modal>
      )}
    </div>
  );
}
