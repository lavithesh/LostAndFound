import { useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useEffect, useState } from "react";
import api from "../services/api";
import "./AdminDashboard.css";

function AdminDashboard() {
  const navigate = useNavigate();
  const { user, logout, signingOut } = useAuth();

  const [stats, setStats] = useState({
    totalUsers: 0,
    totalLostItems: 0,
    totalFoundItems: 0,
  });

  const [statsLoading, setStatsLoading] = useState(true);
  const [statsError, setStatsError] = useState("");

  useEffect(() => {
    const fetchStats = async () => {
      try {
        const response = await api.get("/admin/dashboard/stats");
        setStats(response.data);
      } catch (error) {
        console.error("Failed to load dashboard statistics:", error);
        setStatsError(
          typeof error.response?.data === "string"
            ? error.response.data
            : "Unable to load dashboard statistics."
        );
      } finally {
        setStatsLoading(false);
      }
    };

    fetchStats();
  }, []);

  const handleLogout = async () => {
    if (await logout()) navigate("/login", { replace: true });
  };

  return (
    <div className="admin-page">
      <aside className="admin-sidebar">
        <div className="admin-brand">
          <span>🔎</span>
          <h2>
            Lost<span>&</span>Found
          </h2>
        </div>

        <p className="admin-label">ADMIN MENU</p>

        <button className="admin-nav active">
          <span>▦</span> Dashboard
        </button>

        <button className="admin-nav" onClick={() => navigate("/lost-items")}>
          <span>⌕</span> Lost Items
        </button>

        <button className="admin-nav" onClick={() => navigate("/found-items")}>
          <span>✓</span> Found Items
        </button>

        <button className="admin-nav" onClick={() => navigate("/admin-users")}>
          <span>👥</span> User Management
        </button>

        <button className="admin-nav" onClick={() => navigate("/profile")}>
          <span>♙</span> My Profile
        </button>

        <button className="admin-nav" onClick={() => navigate("/admin-items")}>
          Manage item reports
        </button>
        <button className="admin-nav" onClick={() => navigate("/admin-claims")}>
          Review item requests
        </button>

        <div className="admin-sidebar-bottom">
          <button className="admin-nav" onClick={handleLogout} disabled={signingOut}>
            <span>↪</span> Logout
          </button>
        </div>
      </aside>

      <main className="admin-main">
        <header className="admin-topbar">
          <div>
            <p className="admin-eyebrow">ADMINISTRATION</p>
            <h1>Dashboard</h1>
            <p className="admin-subtitle">
              Welcome back! Here's your administration workspace.
            </p>
          </div>

          <div className="admin-user">
            <div className="admin-avatar">
              {(user?.name || "A").charAt(0).toUpperCase()}
            </div>
            <div>
              <strong>{user?.name || "Administrator"}</strong>
              <span>Administrator</span>
            </div>
          </div>
        </header>

        <section className="admin-welcome">
          <div>
            <span className="admin-welcome-tag">ADMIN CONTROL CENTER</span>
            <h2>Manage your Lost & Found community</h2>
            <p>
              Review reports, explore items, and keep the platform organized.
            </p>
          </div>
          <div className="admin-welcome-icon">🛡️</div>
        </section>

        <section className="admin-section">
          <div className="admin-section-heading">
            <div>
              <h2>Quick overview</h2>
              <p>Your administration shortcuts</p>
            </div>
          </div>

          <div className="admin-stats">
            <article className="admin-stat-card">
              <div className="admin-stat-icon purple">♙</div>
              <p>Total registered users</p>
              <h3>{statsLoading ? "Loading..." : statsError ? "—" : stats.totalUsers}</h3>
            </article>

            <article className="admin-stat-card">
              <div className="admin-stat-icon orange">⌕</div>
              <p>Total lost items</p>
              <h3>{statsLoading ? "Loading..." : statsError ? "—" : stats.totalLostItems}</h3>
            </article>

            <article className="admin-stat-card">
              <div className="admin-stat-icon green">✓</div>
              <p>Total found items</p>
              <h3>{statsLoading ? "Loading..." : statsError ? "—" : stats.totalFoundItems}</h3>
            </article>
          </div>

          {statsError && (
            <p role="alert" style={{ color: "red" }}>
              {statsError}
            </p>
          )}
        </section>

        <section className="admin-section">
          <div className="admin-section-heading">
            <div>
              <h2>Quick actions</h2>
              <p>Navigate to frequently used pages</p>
            </div>
          </div>

          <div className="admin-actions">
            <button onClick={() => navigate("/lost-items")}>
              <span>🔎</span>
              <div>
                <strong>Review lost items</strong>
                <small>Browse submitted lost-item reports</small>
              </div>
              <span className="admin-arrow">→</span>
            </button>

            <button onClick={() => navigate("/found-items")}>
              <span>📦</span>
              <div>
                <strong>Review found items</strong>
                <small>Browse submitted found-item reports</small>
              </div>
              <span className="admin-arrow">→</span>
            </button>

            <button onClick={() => navigate("/my-items")}>
              <span>📋</span>
              <div>
                <strong>My items</strong>
                <small>View items associated with your account</small>
              </div>
              <span className="admin-arrow">→</span>
            </button>
          </div>
        </section>

        <footer className="admin-footer">
          Lost & Found Administration <span>•</span> Admin Workspace
        </footer>
      </main>
    </div>
  );
}

export default AdminDashboard;
