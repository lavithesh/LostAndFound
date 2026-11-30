import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import ReportPhoto from "./ReportPhoto";

function ItemCard({ item, type }) {
  const { user } = useAuth();
  const detail = "/item/" + type + "/" + item.id;
  const own = user && Number(user.id) === Number(item.userId);
  return (
    <article className="item-card polished-item-card report-card">
      <div className="report-card-image">
        <Link to={detail} aria-label={"View " + item.itemName}><ReportPhoto image={item.image} /></Link>
        <span className={"status-badge item-status-" + type}>{item.status || type}</span>
      </div>
      <div className="item-content">
        <div className="polished-card-title"><h3><Link to={detail}>{item.itemName}</Link></h3></div>
        {item.description && <p className="report-card-description">{item.description}</p>}
        <div className="polished-card-meta">
          {item.location && <span>{item.location}</span>}
          {item.dateLost && <time dateTime={item.dateLost}>{item.dateLost}</time>}
        </div>
        <div className="report-card-actions">
          <Link to={detail + "#request-contact"} className="theme-button theme-button-quiet">
            {own ? "View requests" : type === "found" ? "Request item" : "I found this item"}
          </Link>
          {own && <span className="report-owned-label">Your report</span>}
        </div>
      </div>
    </article>
  );
}

export default ItemCard;
