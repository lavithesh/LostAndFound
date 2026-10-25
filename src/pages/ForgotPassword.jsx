import { useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../services/api";
import "./ForgotPassword.css";

function ForgotPassword() {
  const navigate = useNavigate();

  const [email, setEmail] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const handleSubmit = async (e) => {
    e.preventDefault();

    setMessage("");
    setError("");

    if (!email.trim()) {
      setError("Please enter your registered email address.");
      return;
    }

    try {
      setLoading(true);

      const response = await api.post(
        "/forgot-password",
        new URLSearchParams({ email: email.trim() }),
        {
          headers: {
            "Content-Type": "application/x-www-form-urlencoded",
          },
        }
      );

      const result =
        typeof response.data === "string"
          ? response.data
          : "Please check your email for the next steps.";

      setMessage(result);
    } catch (err) {
      console.error("Forgot password error:", err);

      setError(
        typeof err.response?.data === "string"
          ? err.response.data
          : "Unable to process your request. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="forgot-page">
      <div className="forgot-card">
        <button
          type="button"
          className="forgot-back"
          onClick={() => navigate("/login")}
        >
          ← Back to login
        </button>

        <div className="forgot-icon">🔐</div>

        <h1>Forgot your password?</h1>

        <p className="forgot-description">
          Enter the email address associated with your account.
          We’ll help you reset your password.
        </p>

        {error && (
          <div className="forgot-message error" role="alert">
            {error}
          </div>
        )}

        {message && (
          <div className="forgot-message success" role="status">
            {message}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <label htmlFor="forgot-email">Email address</label>

          <input
            id="forgot-email"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="you@example.com"
            autoComplete="email"
            required
          />

          <button
            type="submit"
            className="forgot-submit"
            disabled={loading}
          >
            {loading ? "Processing..." : "Reset password →"}
          </button>
        </form>

        <div className="forgot-footer">
          Remember your password?{" "}
          <button type="button" onClick={() => navigate("/login")}>
            Sign in
          </button>
        </div>
      </div>
    </div>
  );
}

export default ForgotPassword;