import { useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import ReportPhoto from "../components/ReportPhoto";
import api from "../services/api";

const acceptedTypes = ["image/jpeg", "image/png", "image/gif"];

function Editor({ type, id, backPath, fromAdmin }) {
  const navigate = useNavigate();
  const [report, setReport] = useState(id ? null : {});
  const [loadError, setLoadError] = useState("");
  const [error, setError] = useState("");
  const [preview, setPreview] = useState("");
  const [replace, setReplace] = useState(false);
  const [remove, setRemove] = useState(false);
  const [saving, setSaving] = useState(false);
  const previewUrl = useRef("");
  const label = type === "lost" ? "lost" : "found";
  const endpoint = "/" + type + "Item" + (id ? "/" + id : "");

  useEffect(() => {
    if (!id) return;
    const controller = new AbortController();
    api.get(endpoint, { signal: controller.signal }).then(({ data }) => {
      if (data?.id) setReport(data);
      else setLoadError("This report could not be found.");
    }).catch(() => {
      if (!controller.signal.aborted) setLoadError("Unable to load the report.");
    });
    return () => controller.abort();
  }, [endpoint, id]);

  useEffect(() => () => {
    if (previewUrl.current) URL.revokeObjectURL(previewUrl.current);
  }, []);

  function choosePhoto(event) {
    const input = event.target;
    const file = input.files[0];
    if (previewUrl.current) URL.revokeObjectURL(previewUrl.current);
    previewUrl.current = "";
    setPreview("");
    setError("");
    setReplace(false);
    if (!file) return;
    if (!acceptedTypes.includes(file.type) || file.size > 5 * 1024 * 1024 || file.size === 0) {
      setError("Choose a JPG, PNG, or GIF image up to 5 MB.");
      input.value = "";
      return;
    }
    previewUrl.current = URL.createObjectURL(file);
    setPreview(previewUrl.current);
    setReplace(true);
    setRemove(false);
  }

  async function save(event) {
    event.preventDefault();
    if (saving) return;
    const data = new FormData(event.currentTarget);
    if (!data.get("imageFile")?.size) data.delete("imageFile");
    data.set("status", report.status || type.toUpperCase());
    if (remove) data.set("removeImage", "true");
    setError("");
    setSaving(true);
    try {
      const { data: saved } = id ? await api.put(endpoint, data) : await api.post(endpoint, data);
      navigate(fromAdmin || id ? backPath : "/item/" + type + "/" + saved.id);
    } catch (failure) {
      const status = failure.response?.status;
      setError(status === 413 ? "Choose a photo up to 5 MB."
        : typeof failure.response?.data === "string" ? failure.response.data
        : "The report could not be saved. Please try again.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <main className="report-editor">
      <Link to={backPath} className="report-back">← Back to {fromAdmin || id ? "reports" : "dashboard"}</Link>
      <header><h1>{id ? "Edit" : "Report"} a {label} item</h1>
        <p>{id ? "Update the details or replace the item photo." : "Describe the item so others can recognize it."}</p></header>
      {loadError && <p className="error-container" role="alert">{loadError}</p>}
      {!report && !loadError && <p role="status">Loading report…</p>}
      {report && (
        <form className="report-editor-card" onSubmit={save}>
          <label>Item name <input name="itemName" defaultValue={report.itemName} maxLength={255} required /></label>
          <label>Description <textarea name="description" defaultValue={report.description} rows={4} maxLength={255} required /></label>
          <div className="report-editor-row">
            <label>Location <input name="location" defaultValue={report.location} maxLength={255} required /></label>
            <label>Date {label} <input type="date" name="dateLost" defaultValue={report.dateLost} required /></label>
          </div>
          <div className="report-photo-field">
            <label htmlFor="report-image">Item photo <small>Optional</small></label>
            <p id="photo-guidance">Choose a clear photo of the item. JPG, PNG, or GIF, up to 5 MB.</p>
            <input id="report-image" name="imageFile" type="file" accept="image/jpeg,image/png,image/gif"
              aria-describedby="photo-guidance" onChange={choosePhoto} />
            {preview ? <img className="report-file-preview" src={preview} alt="Selected photo preview" />
              : report.image && !remove && <ReportPhoto image={report.image} alt="Current item photo" />}
            {id && report.image && !replace && (
              <label className="report-remove-photo">
                <input type="checkbox" checked={remove} onChange={(event) => setRemove(event.target.checked)} />
                Remove the current photo
              </label>
            )}
          </div>
          {error && <p className="report-form-error" role="alert">{error}</p>}
          <div className="report-editor-actions">
            <Link to={backPath} className="theme-button theme-button-quiet">Cancel</Link>
            <button type="submit" className="theme-button" disabled={saving}>
              {saving ? "Saving…" : id ? "Save changes" : "Publish report"}
            </button>
          </div>
        </form>
      )}
    </main>
  );
}

export default function ReportEditor({ type, edit = false }) {
  const { id } = useParams();
  const fromAdmin = useLocation().state?.fromAdmin === true;
  const backPath = fromAdmin ? "/admin-items" : edit ? "/my-items" : "/dashboard";
  return <Editor key={type + "-" + (id || "new")} type={type} id={edit ? id : null}
    backPath={backPath} fromAdmin={fromAdmin} />;
}
