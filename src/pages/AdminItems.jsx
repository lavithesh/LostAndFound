import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";
import ReportPhoto from "../components/ReportPhoto";
import "./ItemWorkflow.css";

function AdminItems() {
  const [reports, setReports] = useState(null);
  const [error, setError] = useState("");
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    const options = { signal: controller.signal };
    Promise.all([api.get("/lostItem", options), api.get("/foundItem", options)])
      .then(([lost, found]) => setReports({ lost: lost.data, found: found.data }))
      .catch(() => {
        if (!controller.signal.aborted) setError("Unable to load reports.");
      });
    return () => controller.abort();
  }, []);

  async function remove(type, item) {
    if (deleting || !window.confirm("Delete the report for " + item.itemName + "?")) return;
    setDeleting(true);
    setError("");
    try {
      await api.delete("/" + type + "Item/" + item.id);
      setReports((current) => ({
        ...current,
        [type]: current[type].filter((report) => report.id !== item.id),
      }));
    } catch (failure) {
      setError(typeof failure.response?.data === "string"
        ? failure.response.data : "Unable to delete this report.");
    } finally {
      setDeleting(false);
    }
  }

  return (
    <main className="item-workflow admin-report-management">
      <Link to="/admin-dashboard">← Back to dashboard</Link>
      <h1>Manage item reports</h1>
      {error && <p role="alert">{error}</p>}
      {!reports && !error && <p role="status">Loading reports…</p>}
      {["lost", "found"].map((type) => (
        <section key={type}>
          <div className="workflow-actions">
            <h2>{type === "lost" ? "Lost reports" : "Found reports"}</h2>
            <Link to={"/add-" + type + "-item"} state={{ fromAdmin: true }}>Add report</Link>
          </div>
          {reports?.[type].length === 0 && <p>No reports.</p>}
          {reports?.[type].map((item) => (
            <article className="workflow-card admin-report-row" key={item.id}>
              <Link className="admin-report-photo" to={"/item/" + type + "/" + item.id}
                aria-label={"View " + item.itemName + " report"}>
                <ReportPhoto image={item.image} alt={item.itemName} />
              </Link>
              <div className="admin-report-info">
                <h3><Link to={"/item/" + type + "/" + item.id}>{item.itemName}</Link></h3>
                <p>{item.location}</p>
                <div className="workflow-actions">
                  <Link to={"/edit-" + type + "-item/" + item.id} state={{ fromAdmin: true }}>Edit</Link>
                  <button type="button" disabled={deleting} onClick={() => remove(type, item)}>Delete</button>
                </div>
              </div>
            </article>
          ))}
        </section>
      ))}
    </main>
  );
}

export default AdminItems;
