import ProtectedRouter from "./ProtectedRouter";

function AdminRoute({ children }) {
    return <ProtectedRouter admin>{children}</ProtectedRouter>;
}

export default AdminRoute;
