import { Link, NavLink } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

function Navbar() {
  const { user, loading, logout, signingOut, logoutError } = useAuth();
  return (
    <nav className="navbar polished-nav" aria-label="Main navigation">
      <div className="navbar-container">
        <Link to="/" className="navbar-logo" aria-label="Lost and Found home">
          <span className="logo-icon"><span className="brand-lens" aria-hidden="true" /></span>
          <span className="logo-text">Lost<span className="wordmark-and">&</span>Found</span>
        </Link>
        <div className="navbar-links">
          <NavLink to="/" className="nav-link" end>Home</NavLink>
          <NavLink to="/lost-items" className="nav-link">Lost items</NavLink>
          <NavLink to="/found-items" className="nav-link">Found items</NavLink>
          {user && <NavLink to="/my-claims" className="nav-link">My requests</NavLink>}
          {user && <NavLink to={user.role === "ADMIN" ? "/admin-dashboard" : "/dashboard"}
            className="nav-link">Dashboard</NavLink>}
        </div>
        <div className="navbar-actions">
          {user ? (
            <>
              <Link to="/profile" className="login-btn nav-profile">{user.name || "Profile"}</Link>
              <button type="button" className="logout-btn" onClick={logout} disabled={signingOut}>
                {signingOut ? "Signing out…" : "Sign out"}
              </button>
              {logoutError && <span role="alert">Couldn’t sign out. Try again.</span>}
            </>
          ) : !loading ? (
            <>
              <Link to="/login" className="login-btn">Sign in</Link>
              <Link to="/register" className="register-btn">Create account <span aria-hidden="true">↗</span></Link>
            </>
          ) : null}
        </div>
      </div>
    </nav>
  );
}

export default Navbar;
