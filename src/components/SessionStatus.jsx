import { useAuth } from "../context/AuthContext";

export default function SessionStatus() {
  const { loading, retrySession } = useAuth();

  return (
    <main className="sign-in-page">
      {loading ? (
        <p role="status">Checking your session…</p>
      ) : (
        <>
          <p role="alert">We couldn’t check your session. Please try again.</p>
          <button type="button" className="theme-button" onClick={retrySession}>Try again</button>
        </>
      )}
    </main>
  );
}
