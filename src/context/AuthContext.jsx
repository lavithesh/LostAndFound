import { createContext, useCallback, useContext, useEffect, useState } from "react";
import api from "../services/api";

const AuthContext = createContext();

export function AuthProvider({ children }) {

    const [user, setUser] = useState(null);
    const [loading, setLoading] = useState(true);
    const [sessionError, setSessionError] = useState(false);
    const [signingOut, setSigningOut] = useState(false);
    const [logoutError, setLogoutError] = useState(false);

    const checkSession = useCallback((signal) => {
        return api.get("/session", { signal, timeout: 60_000 })
            .then(({ data }) => {
                if (!signal?.aborted) setUser(data);
            })
            .catch((error) => {
                if (signal?.aborted) return;
                if (error.response?.status === 401) setUser(null);
                else setSessionError(true);
            })
            .finally(() => {
                if (!signal?.aborted) setLoading(false);
            });
    }, []);

    useEffect(() => {
        const request = new AbortController();
        checkSession(request.signal);
        return () => request.abort();
    }, [checkSession]);

    const retrySession = () => {
        setLoading(true);
        setSessionError(false);
        return checkSession();
    };

    const logout = async () => {
        if (signingOut) return false;
        setSigningOut(true);
        setLogoutError(false);
        try {
            await api.post("/logout");
            setUser(null);
            return true;
        } catch (error) {
            if (error.response?.status === 401) {
                setUser(null);
                return true;
            }
            setLogoutError(true);
            return false;
        } finally {
            setSigningOut(false);
        }
    };

    return (
        <AuthContext.Provider
            value={{
                user,
                setUser,
                loading,
                sessionError,
                logout,
                signingOut,
                logoutError,
                retrySession
            }}
        >
            {children}
        </AuthContext.Provider>
    );
}

// eslint-disable-next-line react-refresh/only-export-components -- The hook shares this provider’s context.
export function useAuth() {
    return useContext(AuthContext);
}
