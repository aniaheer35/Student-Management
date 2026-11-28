import { Navigate, Outlet } from "react-router-dom";
import { ShieldAlert } from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import { Skeleton } from "@/components/ui/States";
import type { RoleName } from "@/types";

export function ProtectedRoute({ allowedRoles }: { allowedRoles?: RoleName[] }) {
  const { isAuthenticated, isLoading, user } = useAuth();

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-background p-6">
        <div className="w-full max-w-md space-y-3">
          <Skeleton className="h-8 w-48" />
          <Skeleton className="h-32 w-full" />
        </div>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && allowedRoles.length > 0) {
    const hasAccess = allowedRoles.some((r) => user?.roles.includes(r));
    if (!hasAccess) {
      return (
        <div className="flex flex-col items-center justify-center rounded-xl border border-border bg-card p-12 text-center">
          <ShieldAlert className="mb-3 h-8 w-8 text-amber-500" />
          <h2 className="text-base font-semibold">Access Restricted</h2>
          <p className="mt-1 max-w-sm text-xs text-muted-foreground">
            Your current role does not have permission to view this module.
          </p>
        </div>
      );
    }
  }

  return <Outlet />;
}
