import { useEffect, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import ItemClaimForm from "../components/ItemClaimForm";
import ReportPhoto from "../components/ReportPhoto";
import api from "../services/api";

function ItemDetails({ type }) {
  const { id } = useParams();
  const { hash } = useLocation();
  const key = type + "-" + id;
  const [result, setResult] = useState(null);
  const current = result?.key === key ? result : null;
  const item = current?.item;
  const label = type === "found" ? "Found" : "Lost";

  useEffect(() => {
    const controller = new AbortController();
    api.get("/" + type + "Item/" + id, { signal: controller.signal })
      .then(({ data }) => setResult({ key, item: data?.id ? data : null }))
      .catch((error) => {
        if (!controller.signal.aborted) {
          setResult({ key, error: error.response?.status === 404
            ? "This report could not be found." : "Unable to load the report. Please try again." });
        }
      });
    return () => controller.abort();
  }, [id, key, type]);

  useEffect(() => {
    if (item && hash === "#request-contact") {
      document.getElementById("request-contact")?.scrollIntoView({ block: "nearest" });
    }
  }, [hash, item]);

  return (
    <main className="items-page report-details-page">
      <Link className="report-back" to={"/" + type + "-items"}>← {label} items</Link>
      {!current ? <p className="loading-container" role="status">Loading report…</p>
        : !item ? <p className="error-container" role="alert">{current.error || "This report could not be found."}</p>
        : (
          <>
            <header className="report-details-heading">
              <span className="report-kind">{label} item</span>
              <h1>{item.itemName}</h1>
            </header>
            <div className="report-details-layout">
              <article className="report-details-panel">
                <ReportPhoto image={item.image} alt={item.itemName} large />
                <div className="report-details-copy">
                  <dl>
                    {item.location && <div><dt>Location</dt><dd>{item.location}</dd></div>}
                    {item.dateLost && <div><dt>Date {type}</dt><dd><time dateTime={item.dateLost}>{item.dateLost}</time></dd></div>}
                    {item.status && <div><dt>Status</dt><dd>{item.status.toLowerCase()}</dd></div>}
                  </dl>
                  {item.description && <><h2>Description</h2><p>{item.description}</p></>}
                </div>
              </article>
              <ItemClaimForm key={key} type={type} item={item} />
            </div>
          </>
        )}
    </main>
  );
}

export default ItemDetails;
