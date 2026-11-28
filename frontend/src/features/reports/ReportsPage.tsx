import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Download, Printer } from "lucide-react";
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { formatCurrency } from "@/lib/utils";
import type { ApiResponse, Department, ReportsData } from "@/types";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/Card";
import { Select } from "@/components/ui/Input";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

export function ReportsPage() {
  const [departmentId, setDepartmentId] = useState("");
  const [semester, setSemester] = useState("");

  const { data: departments = [] } = useQuery({
    queryKey: ["departments"],
    queryFn: async () => (await api.get<ApiResponse<Department[]>>("/api/v1/departments")).data.data,
  });

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["reports", { departmentId, semester }],
    queryFn: async () => {
      const res = await api.get<ApiResponse<ReportsData>>("/api/v1/reports", {
        params: {
          departmentId: departmentId || undefined,
          semester: semester || undefined,
        },
      });
      return res.data.data;
    },
  });

  const exportCsv = async () => {
    try {
      const res = await api.get("/api/v1/reports/export", {
        params: { departmentId: departmentId || undefined, semester: semester || undefined },
        responseType: "blob",
      });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement("a");
      a.href = url;
      a.download = "campusflow-analytics-report.csv";
      a.click();
      URL.revokeObjectURL(url);
      toast.success("Analytics CSV exported");
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  if (isLoading) return <Skeleton className="h-96 w-full" />;
  if (isError || !data) return <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Reports & Analytics</h1>
          <p className="text-xs text-muted-foreground">Database-backed institutional reports across academics and finance.</p>
        </div>
        <div className="flex flex-wrap gap-2 no-print">
          <Select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)} className="w-44">
            <option value="">All Departments</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.code} — {d.name}</option>)}
          </Select>
          <Select value={semester} onChange={(e) => setSemester(e.target.value)} className="w-36">
            <option value="">All Semesters</option>
            {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => <option key={s} value={s}>Sem {s}</option>)}
          </Select>
          <Button variant="outline" size="sm" onClick={exportCsv}>
            <Download className="h-3.5 w-3.5" /> Export CSV
          </Button>
          <Button variant="outline" size="sm" onClick={() => window.print()}>
            <Printer className="h-3.5 w-3.5" /> Print
          </Button>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Filtered Students</div><div className="mt-1 text-2xl font-bold">{data.totalStudents}</div></CardContent></Card>
        <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Active Enrollments</div><div className="mt-1 text-2xl font-bold">{data.totalEnrollments}</div></CardContent></Card>
        <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Avg Attendance</div><div className="mt-1 text-2xl font-bold">{data.averageAttendance !== null ? `${data.averageAttendance}%` : "N/A"}</div></CardContent></Card>
        <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Pass Rate</div><div className="mt-1 text-2xl font-bold text-emerald-600">{data.passPercentage !== null ? `${data.passPercentage}%` : "N/A"}</div></CardContent></Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Course Attendance Comparison</CardTitle>
            <CardDescription>Attendance percentage by course</CardDescription>
          </CardHeader>
          <CardContent className="h-64">
            {data.courseAttendanceReport.length === 0 ? (
              <EmptyState title="No attendance data" description="No attendance records match the filter." />
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.courseAttendanceReport}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                  <XAxis dataKey="courseCode" tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <Tooltip />
                  <Bar dataKey="attendancePercentage" name="Attendance %" fill="#4F46E5" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Course Exam Performance</CardTitle>
            <CardDescription>Average % and pass rate per course</CardDescription>
          </CardHeader>
          <CardContent className="h-64">
            {data.coursePerformanceReport.length === 0 ? (
              <EmptyState title="No exam data" description="No graded examinations match the filter." />
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.coursePerformanceReport}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                  <XAxis dataKey="courseCode" tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <Tooltip />
                  <Legend wrapperStyle={{ fontSize: 11 }} />
                  <Bar dataKey="averagePercentage" name="Avg %" fill="#6366F1" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="passPercentage" name="Pass %" fill="#16A34A" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Fee Summary & Faculty Workload */}
      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Fee Collection Summary</CardTitle>
            <CardDescription>
              Collected {formatCurrency(data.totalFeesCollected)} of {formatCurrency(data.totalFeesBilled)}
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-2 text-sm">
            {data.feeCollectionReport.length === 0 ? (
              <EmptyState title="No fee records" description="No fee records match the selected filters." />
            ) : (
              data.feeCollectionReport.map((f) => (
                <div key={f.category} className="flex items-center justify-between border-b border-border py-2 last:border-0">
                  <span className="font-medium">{f.category}</span>
                  <div className="text-xs">
                    <span className="text-emerald-600 font-semibold">{formatCurrency(f.collected)}</span>
                    <span className="mx-2 text-muted-foreground">/</span>
                    <span className="text-amber-600">{formatCurrency(f.pending)} pending</span>
                  </div>
                </div>
              ))
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Faculty Workload</CardTitle>
            <CardDescription>Assigned courses & scheduled weekly teaching hours</CardDescription>
          </CardHeader>
          <CardContent className="max-h-64 overflow-y-auto">
            {data.facultyWorkloadReport.length === 0 ? (
              <EmptyState title="No faculty records" description="No faculty data found." />
            ) : (
              <div className="divide-y divide-border text-sm">
                {data.facultyWorkloadReport.map((w) => (
                  <div key={w.employeeCode} className="flex items-center justify-between py-2">
                    <div>
                      <div className="font-medium">{w.facultyName}</div>
                      <div className="text-xs text-muted-foreground">{w.departmentName}</div>
                    </div>
                    <div className="text-xs text-right">
                      <div className="font-semibold">{w.coursesAssigned} courses</div>
                      <div className="text-muted-foreground">{w.weeklyHours} hrs/wk</div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
