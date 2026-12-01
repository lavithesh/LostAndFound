import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import SessionStatus from "./SessionStatus";

export default function GuestRoute({ children }) {
  const { user, loading, sessionError } = useAuth();
  const returnTo = useLocation().state?.returnTo;

  if (loading || sessionError) return <SessionStatus />;
  if (!user) return children;

  const internalPath = typeof returnTo === "string" && /^\/(?!\/)/.test(returnTo) && !returnTo.includes("\\");
  const dashboard = user.role?.toUpperCase() === "ADMIN" ? "/admin-dashboard" : "/dashboard";
  return <Navigate to={internalPath ? returnTo : dashboard} replace />;
}
