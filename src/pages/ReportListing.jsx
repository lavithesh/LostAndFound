import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import ItemCard from "../components/ItemCard";
import api from "../services/api";

export default function ReportListing({ type }) {
  const [reports, setReports] = useState(null);
  const [error, setError] = useState(false);
  const label = type === "found" ? "Found" : "Lost";

  useEffect(() => {
    const controller = new AbortController();
    api.get(type === "found" ? "/foundItem" : "/lostItem", { signal: controller.signal })
      .then(({ data }) => setReports(data))
      .catch(() => { if (!controller.signal.aborted) setError(true); });
    return () => controller.abort();
  }, [type]);

  return (
    <main className="items-page report-listing">
      <header className="report-listing-heading">
        <div><h1>{label} items</h1>
          <p>{type === "found" ? "Recognize something you lost? Open a report and request contact."
            : "Recognize something you found? Let the person who reported it know."}</p></div>
        <Link to={"/add-" + type + "-item"} className="theme-button">Report {type === "found" ? "a found" : "a lost"} item</Link>
      </header>
      {error && <p className="error-container" role="alert">Unable to load reports. Please try again.</p>}
      {!reports && !error && <p className="loading-container" role="status">Loading reports…</p>}
      {reports?.length === 0 && <p className="empty-items">No {label.toLowerCase()} items have been reported yet.</p>}
      {!!reports?.length && <section className="items-grid" aria-label={label + " reports"}>
        {reports.map((item) => <ItemCard key={item.id} type={type} item={item} />)}
      </section>}
    </main>
  );
}
