import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

const counts = [
  { label: "Lost reports", path: "/my-lost-items", to: "/my-items" },
  { label: "Found reports", path: "/my-found-items", to: "/my-items" },
  { label: "Contact requests", path: "/claims/mine", to: "/my-claims" },
];

const actions = [
  { title: "Report a lost item", text: "Tell others what you’re looking for.", to: "/add-lost-item" },
  { title: "Report a found item", text: "Help return an item to its owner.", to: "/add-found-item" },
  { title: "Manage my reports", text: "Edit your reports and see requests on them.", to: "/my-items" },
  { title: "Track my requests", text: "Check approvals and view shared contact details.", to: "/my-claims" },
];

function Dashboard() {
  const { user } = useAuth();
  const [stats, setStats] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    Promise.allSettled(counts.map(({ path }) => api.get(path, { signal: controller.signal })))
      .then((results) => {
        if (!controller.signal.aborted) setStats(results.map((result) => {
          const data = result.status === "fulfilled" ? result.value.data : null;
          return Array.isArray(data) ? data.length : null;
        }));
      });
    return () => controller.abort();
  }, []);

  return (
    <main className="account-dashboard">
      <header className="account-dashboard-header">
        <div><h1>Welcome back{user?.name ? ", " + user.name : ""}.</h1>
          <p>Manage your reports and requests in one place.</p></div>
        <Link to="/profile" className="theme-button theme-button-quiet">My profile</Link>
      </header>
      <section className="account-summary" aria-label="Your report and request counts">
        {counts.map(({ label, to }, index) => (
          <Link key={label} to={to}>
            <span>{label}</span>
            <strong>{!stats ? "…" : stats[index] ?? "—"}</strong>
          </Link>
        ))}
      </section>
      {stats?.some((count) => count === null) && <p role="status" className="account-dashboard-notice">
        Some counts are unavailable. You can still open your reports and requests below.
      </p>}
      <section className="account-actions" aria-labelledby="dashboard-actions">
        <h2 id="dashboard-actions">Reports and requests</h2>
        <div>{actions.map(({ title, text, to }) => <Link to={to} key={to}>
          <strong>{title} <span aria-hidden="true">↗</span></strong><p>{text}</p>
        </Link>)}</div>
      </section>
    </main>
  );
}

export default Dashboard;
