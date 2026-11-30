import { useState } from "react";
import { Link, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import api from "../services/api";
import "./ResetPassword.css";

function ResetPassword() {
  const navigate = useNavigate();
  const { state } = useLocation();
  const [searchParams] = useSearchParams();

  const [email, setEmail] = useState(state?.email || searchParams.get("email") || "");
  const [otp, setOtp] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (loading || message) return;
    setError("");

    if (!email.trim() || !password || !confirmPassword) {
      setError("Please fill in all fields.");
      return;
    }

    if (!/^[1-9][0-9]{5}$/.test(otp)) {
      setError("Enter the six-digit code from your email.");
      return;
    }

    if (password.length < 8) {
      setError("Your password must contain at least 8 characters.");
      return;
    }

    if (password !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    try {
      setLoading(true);

      const formData = new URLSearchParams();
      formData.append("email", email.trim());
      formData.append("otp", otp);
      formData.append("password", password);
      formData.append("confirmPassword", confirmPassword);

      await api.post("/reset-password", formData, {
        headers: {
          "Content-Type": "application/x-www-form-urlencoded",
        },
      });

      setMessage("Your password was updated. You can now sign in.");
      setOtp("");
      setPassword("");
      setConfirmPassword("");
    } catch (err) {

      setError(
        typeof err.response?.data === "string"
          ? err.response.data
          : "Unable to reset your password. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="reset-page">
      <div className="reset-card">
        <button
          type="button"
          className="reset-back"
          onClick={() => navigate("/login")}
        >
          ← Back to login
        </button>

        <div className="reset-icon">🔐</div>

        <h1>Reset your password</h1>

        <p className="reset-description">
          {state?.codeRequested
            ? "If an account exists, check your email for a six-digit reset code."
            : "Enter the code from your email to choose a new password."}
        </p>

        {error && (
          <div className="reset-message error" role="alert">
            {error}
          </div>
        )}

        {message && (
          <div className="reset-message success" role="status">
            {message}
            <div>
              <button
                type="button"
                className="reset-login-link"
                onClick={() => navigate("/login")}
              >
                Go to login
              </button>
            </div>
          </div>
        )}

        {!message && (
          <form onSubmit={handleSubmit}>
            <label htmlFor="reset-email">Email address</label>
            <input
              id="reset-email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              autoComplete="email"
              required
            />

            <label htmlFor="reset-otp">Six-digit code</label>
            <input
              id="reset-otp"
              type="text"
              value={otp}
              onChange={(e) => setOtp(e.target.value.replace(/[^0-9]/g, "").slice(0, 6))}
              inputMode="numeric"
              autoComplete="one-time-code"
              minLength={6}
              maxLength={6}
              required
            />

            <label htmlFor="reset-password">New password</label>
            <input
              id="reset-password"
              type={showPassword ? "text" : "password"}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter your new password"
              autoComplete="new-password"
              minLength={8}
              required
            />

            <label htmlFor="reset-confirm-password">
              Confirm new password
            </label>
            <input
              id="reset-confirm-password"
              type={showPassword ? "text" : "password"}
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              placeholder="Re-enter your new password"
              autoComplete="new-password"
              minLength={8}
              required
            />

            <label className="reset-show-password">
              <input
                type="checkbox"
                checked={showPassword}
                onChange={(e) => setShowPassword(e.target.checked)}
              />
              Show passwords
            </label>

            <button
              type="submit"
              className="reset-submit"
              disabled={loading}
            >
              {loading ? "Resetting password..." : "Update password →"}
            </button>
            <Link to="/forgot-password">Request a new code</Link>
          </form>
        )}
      </div>
    </div>
  );
}

export default ResetPassword;