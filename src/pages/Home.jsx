import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import ItemCard from "../components/ItemCard";
import api from "../services/api";
import heroImage from "../assets/lost-found-editorial.jpg";

const reportFeeds = [
  { type: "lost", endpoint: "/lostItem" },
  { type: "found", endpoint: "/foundItem" },
];

function Home() {
  const [query, setQuery] = useState("");
  const search = query.trim();
  const [reports, setReports] = useState(null);
  const [failedFeeds, setFailedFeeds] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    Promise.allSettled(reportFeeds.map(async ({ type, endpoint }) => {
      const { data } = await api.get(endpoint, { signal: controller.signal });
      return data.map((item) => ({ type, item }));
    })).then((results) => {
      if (controller.signal.aborted) return;
      const available = results.flatMap((result) => result.status === "fulfilled" ? result.value : []);
      available.sort((a, b) => (b.item.dateLost || "").localeCompare(a.item.dateLost || ""));
      setReports(available);
      setFailedFeeds(results.filter((result) => result.status === "rejected").length);
    });
    return () => controller.abort();
  }, []);

  function submitSearch(event) {
    event.preventDefault();
    document.getElementById("home-reports")?.focus();
  }

  const terms = search.toLowerCase().split(/[^\p{L}\p{N}]+/u).filter(Boolean);
  const visible = terms.length
    ? reports?.filter(({ item, type }) => {
        const text = [item.itemName, item.location, item.description, type, item.status]
          .filter(Boolean).join(" ").toLowerCase();
        return terms.every((term) => text.includes(term));
      })
    : search ? [] : reports?.slice(0, 3);

  return (
    <main className="editorial-home">
      <section className="editorial-hero" aria-labelledby="home-title">
        <div className="editorial-intro">
          <h1 id="home-title">Find what’s lost.<br /><em>Return what’s found.</em></h1>
          <p>Search local reports, share what you’ve lost or found, and request contact when you spot a match.</p>
          <form className="editorial-search" role="search" onSubmit={submitSearch}>
            <span className="brand-lens" aria-hidden="true" />
            <input type="search" value={query} onChange={(event) => setQuery(event.target.value)}
              aria-label="Search reports by item or location" placeholder="Search by item or location" />
            <button type="submit">Search</button>
          </form>
          <div className="editorial-actions">
            <Link className="theme-button" to="/add-lost-item">Report a lost item <span aria-hidden="true">↗</span></Link>
            <Link className="theme-button theme-button-quiet" to="/add-found-item">Report a found item</Link>
          </div>
        </div>
        <div className="editorial-photo">
          <img src={heroImage} alt="Canvas backpack, headphones, and keys on a dark green surface" fetchPriority="high" />
        </div>
      </section>

      <section className="editorial-reports" id="home-reports" tabIndex={-1} aria-labelledby="reports-title">
        <div className="editorial-section-head">
          <h2 id="reports-title">{search ? "Search results" : "Browse reports"}</h2>
          <div className="editorial-browse">
            <Link to="/lost-items">Lost items ↗</Link>
            <Link to="/found-items">Found items ↗</Link>
          </div>
        </div>
        {search && <p className="editorial-search-result">{visible?.length ?? 0} results for “{search}” <button type="button"
          onClick={() => { setQuery(""); }}>Clear search</button></p>}
        {reports === null && <p role="status" className="editorial-empty">Loading reports…</p>}
        {failedFeeds > 0 && <p role="alert" className="editorial-empty">
          {failedFeeds === 2 ? "Reports are unavailable right now." : "One report category is unavailable right now."}
        </p>}
        {visible?.length === 0 && failedFeeds === 0 && (
          <p className="editorial-empty">{search ? "No reports match your search." : "No items have been reported yet."}</p>
        )}
        {!!visible?.length && <div className="editorial-report-grid">
          {visible.map(({ item, type }) => <ItemCard key={type + "-" + item.id} item={item} type={type} />)}
        </div>}
      </section>
    </main>
  );
}

export default Home;
