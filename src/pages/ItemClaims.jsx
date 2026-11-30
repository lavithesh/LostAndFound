import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";
import ReportPhoto from "../components/ReportPhoto";
import "./ItemWorkflow.css";

function ItemClaims({ admin = false }) {
  const [claims, setClaims] = useState(null);
  const [error, setError] = useState("");
  const [reviewing, setReviewing] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    api.get(admin ? "/admin/claims" : "/claims/mine", { signal: controller.signal })
      .then(({ data }) => setClaims(data))
      .catch(() => {
        if (!controller.signal.aborted) setError("Unable to load item requests.");
      });
    return () => controller.abort();
  }, [admin]);

  async function review(id, decision) {
    if (reviewing !== null) return;
    setReviewing(id);
    setError("");
    try {
      const { data } = await api.put("/admin/claims/" + id, { decision });
      setClaims((current) => current.map((claim) => claim.id === id ? data : claim));
    } catch (failure) {
      setError(typeof failure.response?.data === "string"
        ? failure.response.data : "Unable to review this request.");
    } finally {
      setReviewing(null);
    }
  }

  return (
    <main className="item-workflow">
      <Link to={admin ? "/admin-dashboard" : "/my-items"}>← Back</Link>
      <h1>{admin ? "Review item requests" : "My item requests"}</h1>
      {error && <p role="alert">{error}</p>}
      {claims === null && !error && <p role="status">Loading requests…</p>}
      {claims?.length === 0 && <p>No item requests yet.</p>}
      {claims?.map((claim) => (
        <article className="workflow-card" key={claim.id}>
          <h2>{claim.itemName ? (
            <Link to={"/item/" + claim.itemType.toLowerCase() + "/" + claim.itemId}>
              {claim.itemName}
            </Link>
          ) : "Report no longer available"}</h2>
          <p><strong className={"workflow-status workflow-status-" + claim.status.toLowerCase()}>{claim.status.toLowerCase()}</strong></p>
          {admin && (
            <div className="claim-review-details">
              <section aria-label="Requester details">
                <h3>Requester</h3>
                <dl>
                  <div><dt>Name</dt><dd>{claim.requester?.name || claim.requesterName || "Account unavailable"}</dd></div>
                  <div><dt>Email</dt><dd>{claim.requester?.email || "Not provided"}</dd></div>
                  <div><dt>Phone</dt><dd>{claim.requester?.mobile > 0 ? claim.requester.mobile : "Not provided"}</dd></div>
                  <div><dt>Submitted</dt><dd>{new Date(claim.requestedAt).toLocaleString()}</dd></div>
                </dl>
              </section>
              <section aria-label="Reported item">
                <h3>{claim.itemType === "FOUND" ? "Found report" : "Lost report"} #{claim.itemId}</h3>
                {claim.report && <>
                  {claim.report.image && <ReportPhoto image={claim.report.image} alt={claim.itemName} />}
                  <p>{[claim.report.location, claim.report.date].filter(Boolean).join(" · ")}</p>
                </>}
              </section>
            </div>
          )}
          {admin && <h3>Request message</h3>}
          <p className="workflow-message">{claim.message}</p>
          {claim.contact && (
            <section className="approved-contact" aria-label="Approved contact details" aria-live="polite">
              <h3>{admin ? "Contact shared with the requester" : "Reporter’s contact details"}</h3>
              <p>{claim.contact.name}</p>
              <dl>
                <div><dt>Phone</dt><dd>{claim.contact.mobile > 0 ? (
                  <a href={"tel:" + claim.contact.mobile}>{claim.contact.mobile}</a>
                ) : "Not provided"}</dd></div>
                <div><dt>Email</dt><dd>{claim.contact.email ? (
                  <a href={"mailto:" + claim.contact.email}>{claim.contact.email}</a>
                ) : "Not provided"}</dd></div>
              </dl>
            </section>
          )}
          {admin && claim.status === "PENDING" && (
            <div className="workflow-actions">
              <button type="button" disabled={!claim.itemName || reviewing !== null}
                onClick={() => review(claim.id, "APPROVED")}>Approve contact sharing</button>
              <button type="button" className="workflow-secondary" disabled={reviewing !== null}
                onClick={() => review(claim.id, "REJECTED")}>Reject</button>
            </div>
          )}
        </article>
      ))}
    </main>
  );
}

export default ItemClaims;
