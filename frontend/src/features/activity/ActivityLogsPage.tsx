import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Activity, Search } from "lucide-react";
import { api, extractApiError } from "@/services/api";
import type { ActivityLog, ApiResponse, PageResponse } from "@/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Input, Select } from "@/components/ui/Input";
import { EmptyState, ErrorState, TableSkeleton } from "@/components/ui/States";

export function ActivityLogsPage() {
  const [search, setSearch] = useState("");
  const [entityType, setEntityType] = useState("");
  const [page, setPage] = useState(0);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["activity-logs", { search, entityType, page }],
    queryFn: async () =>
      (
        await api.get<ApiResponse<PageResponse<ActivityLog>>>("/api/v1/activity-logs", {
          params: { search: search || undefined, entityType: entityType || undefined, page, size: 20 },
        })
      ).data.data,
  });

  const logs = data?.content || [];

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-xl font-bold tracking-tight">Activity Logs & Audit Trail</h1>
        <p className="text-xs text-muted-foreground">
          Non-sensitive operational audit trail across students, courses, attendance, grades, fees, and authentication.
        </p>
      </div>

      <div className="grid gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-2">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder="Search actor or description..."
            value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0); }}
            className="pl-9"
          />
        </div>
        <Select value={entityType} onChange={(e) => { setEntityType(e.target.value); setPage(0); }}>
          <option value="">All Entity Types</option>
          <option value="Auth">Auth</option>
          <option value="Student">Student</option>
          <option value="AcademicCourse">AcademicCourse</option>
          <option value="Enrollment">Enrollment</option>
          <option value="ClassSession">ClassSession</option>
          <option value="Examination">Examination</option>
          <option value="PaymentRecord">PaymentRecord</option>
          <option value="User">User</option>
        </Select>
      </div>

      {isLoading ? (
        <Card><TableSkeleton /></Card>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : logs.length === 0 ? (
        <EmptyState icon={Activity} title="No audit entries" description="Recorded actions will appear here." />
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-3">Timestamp</th>
                  <th className="px-4 py-3">Actor</th>
                  <th className="px-4 py-3">Action</th>
                  <th className="px-4 py-3">Entity</th>
                  <th className="px-4 py-3">Description</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {logs.map((log) => (
                  <tr key={log.id} className="hover:bg-muted/40">
                    <td className="px-4 py-3 text-xs text-muted-foreground whitespace-nowrap">
                      {new Date(log.createdAt).toLocaleString("en-IN")}
                    </td>
                    <td className="px-4 py-3 text-xs font-medium">{log.actorUsername}</td>
                    <td className="px-4 py-3"><Badge tone="primary">{log.action}</Badge></td>
                    <td className="px-4 py-3 text-xs">{log.entityType} {log.entityId ? `#${log.entityId}` : ""}</td>
                    <td className="px-4 py-3 text-xs">{log.description}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {data && data.totalPages > 1 && (
            <div className="flex items-center justify-between border-t border-border px-4 py-2.5 text-xs">
              <span>Page {page + 1} of {data.totalPages}</span>
              <div className="flex gap-1.5">
                <Button variant="outline" size="sm" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>Prev</Button>
                <Button variant="outline" size="sm" disabled={page + 1 >= data.totalPages} onClick={() => setPage((p) => p + 1)}>Next</Button>
              </div>
            </div>
          )}
        </Card>
      )}
    </div>
  );
}
