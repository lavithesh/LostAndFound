import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";
import heroImage from "../assets/lost-found-editorial.jpg";

function Login() {
  const navigate = useNavigate();
  const returnTo = useLocation().state?.returnTo;
  const { setUser } = useAuth();
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function handleLogin(event) {
    event.preventDefault();
    if (loading) return;
    const fields = new FormData(event.currentTarget);
    setLoading(true);
    setError("");
    try {
      const { data } = await api.post("/login", {
        email: fields.get("email").trim(),
        password: fields.get("password"),
      });
      setUser(data);
      const reportLink = typeof returnTo === "string" &&
        /^\/item\/(lost|found)\/\d+#request-contact$/.test(returnTo);
      navigate(reportLink ? returnTo : data.role === "ADMIN" ? "/admin-dashboard" : "/dashboard",
        { replace: true });
    } catch (failure) {
      setError(failure.response?.status === 401 ? "The email or password is incorrect."
        : "Sign-in is unavailable. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="sign-in-page">
      <div className="sign-in-layout">
        <div className="sign-in-art">
          <img src={heroImage} alt="" />
        </div>
        <section className="sign-in-panel" aria-labelledby="sign-in-title">
          <Link className="report-back" to="/">← Home</Link>
          <h1 id="sign-in-title">Sign in</h1>
          <p>Manage reports and contact requests from your account.</p>
          <form onSubmit={handleLogin}>
            <label>Email address <input type="email" name="email" autoComplete="email" required /></label>
            <div className="sign-in-password">
              <label htmlFor="sign-in-password">Password</label>
              <Link to="/forgot-password">Forgot password?</Link>
              <div>
                <input id="sign-in-password" name="password" autoComplete="current-password"
                  type={showPassword ? "text" : "password"} required />
                <button type="button" onClick={() => setShowPassword(!showPassword)}>
                  {showPassword ? "Hide" : "Show"}
                </button>
              </div>
            </div>
            {error && <p className="report-form-error" role="alert">{error}</p>}
            <button type="submit" className="theme-button" disabled={loading}>{loading ? "Signing in…" : "Sign in"}</button>
          </form>
          <p>New to Lost & Found? <Link to="/register">Create an account</Link></p>
        </section>
      </div>
    </main>
  );
}

export default Login;
