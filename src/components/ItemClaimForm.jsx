import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";
import "../pages/ItemWorkflow.css";

function ReceivedRequests({ item, type }) {
  const [requests, setRequests] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    api.get("/claims/received", { params: { itemType: type.toUpperCase(), itemId: item.id },
      signal: controller.signal }).then(({ data }) => setRequests(data))
      .catch(() => {
        if (!controller.signal.aborted) setError("Could not load requests for this report.");
      });
    return () => controller.abort();
  }, [type, item.id]);

  return (
    <>
      <p>This is your report. An admin reviews requests from other people before your contact details are shared.</p>
      <Link to={"/edit-" + type + "-item/" + item.id}>Edit this report</Link>
      {error && <p role="alert">{error}</p>}
      {!requests && !error && <p role="status">Checking for requests…</p>}
      {requests?.length === 0 && <p>No requests yet.</p>}
      {!!requests?.length && <ul className="received-requests">
        {requests.map(({ id, status, requestedAt }) => (
          <li key={id}>
            <time dateTime={requestedAt}>{new Date(requestedAt).toLocaleDateString()}</time>
            <strong className={"workflow-status workflow-status-" + status.toLowerCase()}>{status.toLowerCase()}</strong>
          </li>
        ))}
      </ul>}
    </>
  );
}

function ItemClaimForm({ type, item }) {
  const { user, loading } = useAuth();
  const { pathname } = useLocation();
  const [message, setMessage] = useState("");
  const [sending, setSending] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState("");
  const owner = user && Number(user.id) === Number(item.userId);

  async function submit(event) {
    event.preventDefault();
    if (!message.trim() || sending) return;
    setSending(true);
    setError("");
    try {
      await api.post("/claims", { itemType: type.toUpperCase(), itemId: item.id, message: message.trim() });
      setSent(true);
    } catch (failure) {
      setError(typeof failure.response?.data === "string"
        ? failure.response.data : "Unable to send your request.");
    } finally {
      setSending(false);
    }
  }

  return (
    <section className="workflow-card report-request-panel" id="request-contact">
      <h2>{owner ? "Requests on your report" : type === "found" ? "Request this item" : "Found this item?"}</h2>
      {loading ? <p role="status">Checking your session…</p>
        : owner ? <ReceivedRequests item={item} type={type} />
        : <>
          <p>An admin reviews your request before the reporter’s contact details are shared.</p>
          {!user ? <Link className="theme-button" to="/login" state={{ returnTo: pathname + "#request-contact" }}>
            Sign in to request contact
          </Link> : (
            <>
              {sent ? <p className="claim-success" role="status">Request submitted for admin review.</p> : (
                <form onSubmit={submit}>
                  <label htmlFor="claim-message">How do you know this is the same item?</label>
                  <textarea id="claim-message" value={message} onChange={(event) => setMessage(event.target.value)}
                    maxLength={1000} required />
                  {error && <p role="alert">{error}</p>}
                  <button type="submit" className="theme-button" disabled={sending || !message.trim()}>
                    {sending ? "Sending…" : "Send request"}
                  </button>
                </form>
              )}
              <p><Link to="/my-claims">View my requests</Link></p>
            </>
          )}
        </>}
    </section>
  );
}

export default ItemClaimForm;
