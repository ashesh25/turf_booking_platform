import { useState } from "react";
import {
  ArrowDownRight,
  ArrowUpRight,
  CalendarDays,
  ChevronDown,
  CircleHelp,
  Clock3,
  LayoutDashboard,
  MapPin,
  Menu,
  Search,
  Settings2,
  ShieldCheck,
  UsersRound,
  WalletCards,
} from "lucide-react";

const bookings = [
  { name: "Arjun Das", venue: "Salt Lake Sports Arena", time: "Today, 6:00 PM", status: "Confirmed", amount: "₹1,200" },
  { name: "Moumita Sen", venue: "Greenfield Turf, New Town", time: "Today, 7:30 PM", status: "Awaiting payment", amount: "₹900" },
  { name: "Ritwik Roy", venue: "Howrah Playzone", time: "Tomorrow, 8:00 AM", status: "Confirmed", amount: "₹1,500" },
  { name: "Sana Khan", venue: "Salt Lake Sports Arena", time: "Tomorrow, 10:00 AM", status: "Cancelled", amount: "₹1,200" },
];

const navigation = [
  { label: "Overview", icon: LayoutDashboard },
  { label: "Bookings", icon: CalendarDays },
  { label: "Venues", icon: MapPin },
  { label: "Customers", icon: UsersRound },
  { label: "Payouts", icon: WalletCards },
];

export default function App() {
  const [activeNav, setActiveNav] = useState("Overview");
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <div className="app-shell">
      <aside className={`sidebar ${menuOpen ? "sidebar-open" : ""}`}>
        <a className="brand" href="#overview" aria-label="Turfdesk home">
          <span className="brand-mark">t.</span>
          <span>turfdesk<span className="brand-period">.</span></span>
        </a>
        <div className="workspace-label">WORKSPACE</div>
        <button className="venue-switcher">
          <span className="venue-avatar">S</span>
          <span className="venue-switcher-copy"><strong>Salt Lake Sports</strong><small>Owner account</small></span>
          <ChevronDown size={16} />
        </button>
        <nav className="nav-list" aria-label="Main navigation">
          {navigation.map(({ label, icon: Icon }) => (
            <button
              className={`nav-item ${activeNav === label ? "nav-item-active" : ""}`}
              key={label}
              onClick={() => setActiveNav(label)}
            >
              <Icon size={18} strokeWidth={1.8} />
              <span>{label}</span>
              {label === "Bookings" && <span className="nav-count">8</span>}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <button className="nav-item"><Settings2 size={18} /><span>Settings</span></button>
          <button className="nav-item"><CircleHelp size={18} /><span>Help centre</span></button>
          <div className="account-row">
            <div className="account-avatar">AD</div>
            <div><strong>Arjun Das</strong><small>Venue owner</small></div>
            <ChevronDown size={15} />
          </div>
        </div>
      </aside>

      <main className="main-content" id="overview">
        <header className="topbar">
          <button className="icon-button menu-button" aria-label="Toggle navigation" onClick={() => setMenuOpen(!menuOpen)}><Menu size={20} /></button>
          <div className="breadcrumbs">Workspace <span>/</span> <strong>{activeNav}</strong></div>
          <div className="topbar-right"><span className="location-chip"><MapPin size={14} /> Kolkata</span><button className="date-button"><CalendarDays size={15} /> 28 Nov, 2026 <ChevronDown size={14} /></button></div>
        </header>

        <div className="page-wrap">
          <section className="welcome-row">
            <div><div className="eyebrow">SATURDAY, 28 NOVEMBER 2026 <span className="eyebrow-dot" /></div><h1>Good morning, Arjun</h1><p>Here’s what’s happening across your venues today.</p></div>
            <button className="primary-button"><CalendarDays size={16} /> View calendar</button>
          </section>

          <section className="metric-grid" aria-label="Business summary">
            <article className="metric-card"><div className="metric-top"><span>Bookings today</span><CalendarDays size={17} /></div><div className="metric-value">24</div><div className="metric-foot positive"><ArrowUpRight size={14} /> 12% <span>vs. last Saturday</span></div><div className="metric-spark spark-green"><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/></div></article>
            <article className="metric-card"><div className="metric-top"><span>Revenue today</span><WalletCards size={17} /></div><div className="metric-value">₹18,450</div><div className="metric-foot positive"><ArrowUpRight size={14} /> 8.4% <span>vs. last Saturday</span></div><div className="metric-spark spark-coral"><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/><i/></div></article>
            <article className="metric-card"><div className="metric-top"><span>Available slots</span><Clock3 size={17} /></div><div className="metric-value">11 <small>/ 36</small></div><div className="metric-foot neutral"><span>Across 3 playing surfaces</span></div><div className="slot-track"><span /></div></article>
            <article className="metric-card"><div className="metric-top"><span>Active venues</span><ShieldCheck size={17} /></div><div className="metric-value">3 <small>venues</small></div><div className="metric-foot neutral"><span>All venues operational</span></div><div className="venue-status"><i/><i/><i/></div></article>
          </section>

          <section className="content-grid">
            <div className="panel bookings-panel">
              <div className="panel-heading"><div><div className="panel-kicker">YOUR BUSINESS</div><h2>Recent bookings</h2></div><button className="text-button">All bookings <ArrowUpRight size={15} /></button></div>
              <div className="table-tools"><div className="search-box"><Search size={16} /><input placeholder="Search bookings" aria-label="Search bookings" /></div><button className="filter-button">This week <ChevronDown size={14} /></button></div>
              <div className="table-scroll"><table><thead><tr><th>PLAYER</th><th>VENUE & SLOT</th><th>STATUS</th><th className="amount-heading">AMOUNT</th></tr></thead><tbody>{bookings.map((booking) => <tr key={`${booking.name}-${booking.time}`}><td><div className="player-cell"><span className="player-avatar">{booking.name.split(" ").map((part) => part[0]).join("")}</span><strong>{booking.name}</strong></div></td><td><strong className="venue-name">{booking.venue}</strong><span className="booking-time">{booking.time}</span></td><td><span className={`status status-${booking.status.toLowerCase().replace(/ /g, "-")}`}><i />{booking.status}</span></td><td className="amount-cell">{booking.amount}</td></tr>)}</tbody></table></div>
              <div className="panel-footer"><span>Showing 4 of 24 bookings</span><button className="pagination-button" disabled aria-label="Previous page">‹</button><button className="pagination-button" aria-label="Next page">›</button></div>
            </div>

            <div className="right-rail">
              <div className="panel availability-panel"><div className="panel-heading"><div><div className="panel-kicker">SLOT UTILISATION</div><h2>Today’s schedule</h2></div><button className="small-icon-button" aria-label="Search schedule"><Search size={16} /></button></div><div className="schedule-summary"><div><strong>25</strong><span>booked</span></div><div><strong>11</strong><span>available</span></div><div><strong>69%</strong><span>utilised</span></div></div><div className="utilisation-bar"><span /></div><div className="schedule-list"><div className="schedule-row"><span className="schedule-time">06:00 PM</span><span className="schedule-line"><i className="line-booked" /></span><span className="schedule-venue">Main Turf</span><strong>Booked</strong></div><div className="schedule-row"><span className="schedule-time">06:30 PM</span><span className="schedule-line"><i className="line-open" /></span><span className="schedule-venue">Side Turf</span><strong className="open-label">Open</strong></div><div className="schedule-row"><span className="schedule-time">07:00 PM</span><span className="schedule-line"><i className="line-booked" /></span><span className="schedule-venue">Main Turf</span><strong>Booked</strong></div><div className="schedule-row"><span className="schedule-time">07:30 PM</span><span className="schedule-line"><i className="line-held" /></span><span className="schedule-venue">Practice Box</span><strong className="held-label">Held</strong></div></div><button className="schedule-link">Open full schedule <ArrowUpRight size={14} /></button></div>
              <div className="insight-panel"><div className="insight-icon"><ArrowDownRight size={17} /></div><div><span className="insight-label">QUICK INSIGHT</span><p>Friday evenings are your busiest. Consider opening one more late slot.</p><button>View weekly trends <ArrowUpRight size={13} /></button></div></div>
            </div>
          </section>
          <footer className="page-footer"><span>Turfdesk <span className="brand-period">.</span> Owner workspace</span><span>Help <span className="footer-separator">·</span> Feedback</span></footer>
        </div>
      </main>
    </div>
  );
}