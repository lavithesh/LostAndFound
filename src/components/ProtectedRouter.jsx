import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import SessionStatus from "./SessionStatus";

function ProtectedRoute({ children, admin = false }) {
    const { user, loading, sessionError } = useAuth();
    const { pathname, search, hash } = useLocation();

    if (loading || sessionError) return <SessionStatus />;
    if (!user) {
        return <Navigate to="/login" state={{ returnTo: pathname + search + hash }} replace />;
    }
    if (admin && user.role?.toUpperCase() !== "ADMIN") {
        return <Navigate to="/dashboard" replace />;
    }

    return children;
}

export default ProtectedRoute;
