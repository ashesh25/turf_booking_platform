import { useEffect, useState } from "react";
import { collection, deleteDoc, doc, onSnapshot, query, serverTimestamp, updateDoc, where, writeBatch } from "firebase/firestore";
import { ref, deleteObject } from "firebase/storage";
import { Building2, CalendarCheck, LogOut, MapPin, Menu, Pencil, Plus, ShieldCheck, Trash2 } from "lucide-react";
import { db, storage } from "./firebase";
import TurfForm from "./TurfForm";
import type { Turf } from "./types";

interface Props {
  uid: string;
  name: string;
  email: string;
  role: "owner" | "admin";
  onSignOut: () => void;
}

type Tab = "turfs" | "bookings" | "approvals";

interface BookingRow {
  id: string;
  turfId: string;
  turfName: string;
  date: string;
  startTime: string;
  endTime: string;
  price: number;
  sport?: string;
  status: "pending" | "confirmed" | "declined" | "cancelled";
}

function useBookings(ownerId: string) {
  const [rows, setRows] = useState<BookingRow[] | null>(null);
  const [error, setError] = useState("");
  useEffect(() => {
    return onSnapshot(
      query(collection(db, "bookings"), where("ownerId", "==", ownerId)),
      (snap) =>
        setRows(
          snap.docs
            .map((d) => ({ id: d.id, ...d.data() }) as BookingRow)
            .sort((a, b) => (a.date + a.startTime).localeCompare(b.date + b.startTime)),
        ),
      () => setError("Couldn’t load bookings. Check Firestore rules are deployed."),
    );
  }, [ownerId]);
  return { rows, error };
}

function useTurfs(field: "ownerId" | "status", value: string, enabled = true) {
  const [turfs, setTurfs] = useState<Turf[] | null>(null);
  const [error, setError] = useState("");
  useEffect(() => {
    if (!enabled) return;
    return onSnapshot(
      query(collection(db, "turfs"), where(field, "==", value)),
      (snap) => setTurfs(snap.docs.map((d) => ({ id: d.id, ...d.data() }) as Turf).sort((a, b) => a.name.localeCompare(b.name))),
      () => setError("Couldn’t load turfs. Check Firestore rules are deployed."),
    );
  }, [field, value, enabled]);
  return { turfs, error };
}

export default function Dashboard({ uid, name, email, role, onSignOut }: Props) {
  const [tab, setTab] = useState<Tab>("turfs");
  const [menuOpen, setMenuOpen] = useState(false);
  const [editing, setEditing] = useState<Turf | "new" | null>(null);

  const mine = useTurfs("ownerId", uid);
  const pending = useTurfs("status", "pending", role === "admin");

  const remove = async (turf: Turf) => {
    if (!confirm(`Delete “${turf.name}”? This can’t be undone.`)) return;
    await deleteDoc(doc(db, "turfs", turf.id));
    await Promise.allSettled(turf.photos.map((url) => deleteObject(ref(storage, url))));
  };

  const review = (turf: Turf, status: "active" | "rejected") => updateDoc(doc(db, "turfs", turf.id), { status });

  const bookings = useBookings(uid);
  const [bookingError, setBookingError] = useState("");
  const pendingBookings = bookings.rows?.filter((b) => b.status === "pending") ?? [];

  const decide = async (b: BookingRow, status: "confirmed" | "declined") => {
    setBookingError("");
    try {
      const batch = writeBatch(db);
      batch.update(doc(db, "bookings", b.id), { status, decidedAt: serverTimestamp() });
      // Declining frees the slot so another player can book it.
      if (status === "declined") {
        batch.delete(doc(db, "turfs", b.turfId, "slots", `${b.date}_${b.startTime.replace(":", "")}`));
      }
      await batch.commit();
    } catch (e) {
      setBookingError(`Couldn’t update the booking (${(e as { code?: string }).code ?? "unknown"}).`);
    }
  };

  const nav: { id: Tab; label: string; icon: typeof Building2; badge?: number }[] = [
    { id: "turfs", label: "My turfs", icon: Building2 },
    { id: "bookings", label: "Bookings", icon: CalendarCheck, badge: pendingBookings.length },
    ...(role === "admin"
      ? [{ id: "approvals" as Tab, label: "Approvals", icon: ShieldCheck, badge: pending.turfs?.length }]
      : []),
  ];

  return (
    <div className="app-shell">
      <aside className={`sidebar ${menuOpen ? "sidebar-open" : ""}`}>
        <div className="brand"><span className="brand-mark">G</span><span>Game<span className="brand-green">On</span></span></div>
        <div className="workspace-label">{role === "admin" ? "ADMIN CONSOLE" : "OWNER CONSOLE"}</div>
        <nav className="nav-list" aria-label="Main navigation">
          {nav.map(({ id, label, icon: Icon, badge }) => (
            <button key={id} className={`nav-item ${tab === id ? "nav-item-active" : ""}`} onClick={() => { setTab(id); setMenuOpen(false); }}>
              <Icon size={18} strokeWidth={1.8} /><span>{label}</span>
              {!!badge && <span className="nav-count">{badge}</span>}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="account-row">
            <div className="account-avatar">{(name || email).slice(0, 2).toUpperCase()}</div>
            <div><strong>{name || email}</strong><small>{role === "admin" ? "Admin" : "Venue owner"}</small></div>
          </div>
          <button className="nav-item" onClick={onSignOut}><LogOut size={18} /><span>Sign out</span></button>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <button className="icon-button menu-button" aria-label="Toggle navigation" onClick={() => setMenuOpen(!menuOpen)}><Menu size={20} /></button>
          <div className="breadcrumbs">Workspace <span>/</span>           <strong>{tab === "turfs" ? "My turfs" : tab === "bookings" ? "Bookings" : "Approvals"}</strong></div>
        </header>

        <div className="page-wrap">
                    {tab === "bookings" ? (
                      <>
                        <section className="welcome-row"><div><h1>Bookings</h1><p>Approve or decline booking requests for your turfs. Players are notified of your decision.</p></div></section>
                        {(bookings.error || bookingError) && <div className="auth-error">{bookings.error || bookingError}</div>}
                        {bookings.rows === null && !bookings.error && <p className="muted">Loading…</p>}
                        {bookings.rows?.length === 0 && <div className="empty"><CalendarCheck size={32} /><h3>No bookings yet</h3><p>Requests from players will show up here.</p></div>}
                        <div className="booking-list">
                          {bookings.rows?.map((b) => (
                            <article className="booking-row" key={b.id}>
                              <div>
                                <h3>{b.turfName}</h3>
                                <p className="muted">{b.date} · {b.startTime}–{b.endTime}{b.sport ? ` · ${b.sport}` : ""} · ₹{b.price} · pay at venue</p>
                              </div>
                              <span className={`badge badge-${b.status}`}>{b.status}</span>
                              {b.status === "pending" && (
                                <div className="turf-actions">
                                  <button className="small-btn approve" onClick={() => decide(b, "confirmed")}>Approve</button>
                                  <button className="small-btn danger" onClick={() => decide(b, "declined")}>Decline</button>
                                </div>
                              )}
                            </article>
                          ))}
                        </div>
                      </>
                    ) : tab === "turfs" ? (
            <>
              <section className="welcome-row">
                <div><h1>My turfs</h1><p>List your grounds and keep their details up to date.</p></div>
                <button className="primary-button" onClick={() => setEditing("new")}><Plus size={16} /> Add turf</button>
              </section>
              {mine.error && <div className="auth-error">{mine.error}</div>}
              {mine.turfs === null && !mine.error && <p className="muted">Loading…</p>}
              {mine.turfs?.length === 0 && (
                <div className="empty">
                  <Building2 size={32} />
                  <h3>No turfs listed yet</h3>
                  <p>Add your first turf with photos, timings and pricing so players can book it.</p>
                  <button className="primary-button" onClick={() => setEditing("new")}><Plus size={16} /> Add turf</button>
                </div>
              )}
              <div className="turf-grid">
                {mine.turfs?.map((t) => (
                  <TurfCard key={t.id} turf={t}
                    actions={<>
                      <button className="small-btn" onClick={() => setEditing(t)}><Pencil size={14} /> Edit</button>
                      <button className="small-btn danger" onClick={() => remove(t)}><Trash2 size={14} /> Delete</button>
                    </>} />
                ))}
              </div>
            </>
          ) : (
            <>
              <section className="welcome-row"><div><h1>Pending approvals</h1><p>Review new turf listings before players can see them.</p></div></section>
              {pending.error && <div className="auth-error">{pending.error}</div>}
              {pending.turfs?.length === 0 && <div className="empty"><ShieldCheck size={32} /><h3>All caught up</h3><p>No listings are waiting for review.</p></div>}
              <div className="turf-grid">
                {pending.turfs?.map((t) => (
                  <TurfCard key={t.id} turf={t}
                    actions={<>
                      <button className="small-btn approve" onClick={() => review(t, "active")}>Approve</button>
                      <button className="small-btn danger" onClick={() => review(t, "rejected")}>Reject</button>
                    </>} />
                ))}
              </div>
            </>
          )}
        </div>
      </main>

      {editing && (
        <TurfForm ownerId={uid} ownerName={name} existing={editing === "new" ? undefined : editing} onClose={() => setEditing(null)} />
      )}
    </div>
  );
}

function TurfCard({ turf, actions }: { turf: Turf; actions: React.ReactNode }) {
  return (
    <article className="turf-card">
      <div className="turf-photo">
        {turf.photos[0] ? <img src={turf.photos[0]} alt={turf.name} /> : <div className="turf-photo-empty" />}
        <span className={`badge badge-${turf.status}`}>{turf.status}</span>
      </div>
      <div className="turf-body">
        <h3>{turf.name}</h3>
        <p className="muted"><MapPin size={13} /> {turf.address}, {turf.city}</p>
        <p className="turf-meta">₹{turf.pricePerHour}/hr · {turf.openTime}–{turf.closeTime} · {turf.slotMinutes} min slots</p>
        <div className="chips small">{turf.sports.map((s) => <span className="chip chip-on" key={s}>{s}</span>)}</div>
        <div className="turf-actions">{actions}</div>
      </div>
    </article>
  );
}
