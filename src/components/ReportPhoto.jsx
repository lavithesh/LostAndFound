import { useState } from "react";
import { apiBaseUrl } from "../services/api";

function reportPhotoUrl(image) {
  if (!image) return "";
  if (/^https?:[/][/]/i.test(image)) return image;
  if (image.startsWith("uploads/")) return apiBaseUrl + "/" + image;
  return image.startsWith("/uploads/") ? apiBaseUrl + image : "";
}

export default function ReportPhoto({ image, alt = "", large = false }) {
  const source = reportPhotoUrl(image);
  const [failedSource, setFailedSource] = useState(null);
  return (
    <div className={"report-photo" + (large ? " report-photo-large" : "")}>
      {source && source !== failedSource ? (
        <img src={source} alt={alt} loading={large ? "eager" : "lazy"}
          onError={() => setFailedSource(source)} />
      ) : (
        <div className="report-photo-placeholder">
          <span className="brand-lens" aria-hidden="true" />
          <span>{image ? "Photo unavailable" : "No photo provided"}</span>
        </div>
      )}
    </div>
  );
}
