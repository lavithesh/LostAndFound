import { useCallback, useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../services/api";
import "./AdminUsers.css";

function AdminUsers() {
  const navigate = useNavigate();

  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [roleFilter, setRoleFilter] = useState("ALL");

  const fetchUsers = useCallback(async (isRefresh = false) => {
    if (isRefresh) {
      setRefreshing(true);
    } else {
      setLoading(true);
    }

    setError("");

    try {
      const response = await api.get("/admin/users");

      if (!Array.isArray(response.data)) {
        throw new Error("Unexpected user data received from the server.");
      }

      setUsers(response.data);
    } catch (err) {
      console.error("Failed to load users:", err);

      setError(
        err.response?.status === 403
          ? "Admin access required."
          : err.response?.status === 401
            ? "Please log in again."
            : err.message === "Unexpected user data received from the server."
              ? err.message
              : "Unable to load users."
      );
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    fetchUsers();
  }, [fetchUsers]);

  const filteredUsers = useMemo(() => {
    const searchText = search.trim().toLowerCase();

    return users.filter((user) => {
      const matchesSearch =
        String(user.name || "").toLowerCase().includes(searchText) ||
        String(user.email || "").toLowerCase().includes(searchText) ||
        String(user.mobile || "").includes(searchText);

      const matchesRole =
        roleFilter === "ALL" ||
        String(user.role || "USER").toUpperCase() === roleFilter;

      return matchesSearch && matchesRole;
    });
  }, [users, search, roleFilter]);

  return (
    <div className="admin-users-page">
      <header className="admin-users-header">
        <div>
          <p>ADMINISTRATION</p>
          <h1>User Management</h1>
          <span>View and manage registered accounts in your community.</span>
        </div>

        <button onClick={() => navigate("/admin-dashboard")}>
          ← Back to Dashboard
        </button>
      </header>

      <section className="admin-users-card">
        <div className="admin-users-card-heading">
          <h2>Registered Users</h2>

          {!loading && !error && (
            <span>
              {filteredUsers.length} of {users.length} accounts
            </span>
          )}
        </div>

        <div className="admin-users-toolbar">
          <input
            type="search"
            placeholder="Search by name, email, or mobile..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            aria-label="Search users"
          />

          <select
            value={roleFilter}
            onChange={(e) => setRoleFilter(e.target.value)}
            aria-label="Filter users by role"
          >
            <option value="ALL">All roles</option>
            <option value="ADMIN">Admins</option>
            <option value="USER">Users</option>
          </select>

          <button
            type="button"
            onClick={() => fetchUsers(true)}
            disabled={loading || refreshing}
          >
            {refreshing ? "Refreshing..." : "↻ Refresh"}
          </button>
        </div>

        {loading ? (
          <p className="admin-users-message">Loading users...</p>
        ) : error ? (
          <div>
            <p className="admin-users-error" role="alert">{error}</p>
            <button type="button" onClick={() => fetchUsers()}>
              Try again
            </button>
          </div>
        ) : filteredUsers.length === 0 ? (
          <p className="admin-users-message">
            {users.length === 0
              ? "No registered users found."
              : "No users match your search or selected role."}
          </p>
        ) : (
          <div className="admin-users-table-wrapper">
            <table className="admin-users-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Mobile</th>
                  <th>Role</th>
                </tr>
              </thead>

              <tbody>
                {filteredUsers.map((user) => (
                  <tr key={user.id}>
                    <td>{user.id}</td>
                    <td>{user.name || "—"}</td>
                    <td>{user.email || "—"}</td>
                    <td>{user.mobile || "—"}</td>
                    <td>
                      <span className="admin-user-role">
                        {String(user.role || "USER").toUpperCase()}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

export default AdminUsers;