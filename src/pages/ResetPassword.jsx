import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import api from "../services/api";
import "./ResetPassword.css";

function ResetPassword() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [email, setEmail] = useState(searchParams.get("email") || "");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMessage("");
    setError("");

    if (!email.trim() || !password || !confirmPassword) {
      setError("Please fill in all fields.");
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
      formData.append("password", password);
      formData.append("confirmPassword", confirmPassword);

      const response = await api.post("/reset-password", formData, {
        headers: {
          "Content-Type": "application/x-www-form-urlencoded",
        },
      });

      setMessage(
        typeof response.data === "string"
          ? response.data
          : "Your password reset request was completed."
      );

    } catch (err) {
      console.error("Reset password error:", err);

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
          Create a new password for your Lost &amp; Found account.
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
        </form>
      </div>
    </div>
  );
}

export default ResetPassword;