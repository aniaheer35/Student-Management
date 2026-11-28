import React, { createContext, useCallback, useContext, useEffect } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { api, ensureCsrfToken, refreshCsrfToken, registerUnauthorizedHandler } from "@/services/api";
import type { ApiResponse, RoleName, UserProfile } from "@/types";

interface AuthContextValue {
  user: UserProfile | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  isAdmin: boolean;
  isFaculty: boolean;
  isStudent: boolean;
  hasRole: (role: RoleName) => boolean;
  login: (username: string, password: string) => Promise<UserProfile>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const queryClient = useQueryClient();

  const { data: user = null, isLoading, refetch } = useQuery<UserProfile | null>({
    queryKey: ["auth", "me"],
    queryFn: async () => {
      try {
        await ensureCsrfToken();
        const res = await api.get<ApiResponse<UserProfile>>("/api/v1/auth/me");
        return res.data.data;
      } catch {
        return null;
      }
    },
    retry: false,
    staleTime: 60_000,
  });

  const handleUnauthorized = useCallback(() => {
    queryClient.setQueryData(["auth", "me"], null);
  }, [queryClient]);

  useEffect(() => {
    registerUnauthorizedHandler(handleUnauthorized);
  }, [handleUnauthorized]);

  const login = async (username: string, password: string): Promise<UserProfile> => {
    await ensureCsrfToken();
    const res = await api.post<ApiResponse<UserProfile>>("/api/v1/auth/login", { username, password });
    const profile = res.data.data;
    await refreshCsrfToken();
    queryClient.setQueryData(["auth", "me"], profile);
    return profile;
  };

  const logout = async () => {
    try {
      await refreshCsrfToken();
      await api.post("/api/v1/auth/logout");
    } finally {
      queryClient.setQueryData(["auth", "me"], null);
      queryClient.removeQueries({ predicate: (q) => q.queryKey[0] !== "auth" });
    }
  };

  const refreshUser = async () => {
    await refetch();
  };

  const roles = user?.roles || [];
  const hasRole = (role: RoleName) => roles.includes(role);

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoading,
        isAuthenticated: Boolean(user),
        isAdmin: hasRole("ROLE_ADMIN"),
        isFaculty: hasRole("ROLE_FACULTY"),
        isStudent: hasRole("ROLE_STUDENT"),
        hasRole,
        login,
        logout,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used inside AuthProvider");
  return ctx;
}
