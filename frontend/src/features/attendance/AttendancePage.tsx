import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CheckCircle2, Download, FileSpreadsheet, Save } from "lucide-react";
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import { formatDate } from "@/lib/utils";
import type {
  AcademicCourse,
  ApiResponse,
  AttendanceRecord,
  AttendanceStatus,
  Enrollment,
  PageResponse,
  StudentAttendanceSummary,
} from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/Card";
import { Input, Label, Select } from "@/components/ui/Input";
import { EmptyState, Skeleton } from "@/components/ui/States";

export function AttendancePage() {
  const { user, isAdmin, isFaculty, isStudent } = useAuth();
  const queryClient = useQueryClient();

  const [selectedCourseId, setSelectedCourseId] = useState("");
  const [sessionDate, setSessionDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [topic, setTopic] = useState("");
  const [statusMap, setStatusMap] = useState<Record<number, AttendanceStatus>>({});

  // Student personal attendance view
  const { data: mySummary } = useQuery({
    queryKey: ["my-attendance-summary", user?.studentId],
    queryFn: async () =>
      (await api.get<ApiResponse<StudentAttendanceSummary>>(`/api/v1/attendance/students/${user?.studentId}/summary`)).data.data,
    enabled: isStudent && Boolean(user?.studentId),
  });

  const { data: myRecords = [], isLoading: myLoading } = useQuery({
    queryKey: ["my-attendance-records", user?.studentId],
    queryFn: async () =>
      (await api.get<ApiResponse<AttendanceRecord[]>>(`/api/v1/attendance/students/${user?.studentId}`)).data.data,
    enabled: isStudent && Boolean(user?.studentId),
  });

  // Faculty/Admin course selection
  const { data: courses = [] } = useQuery({
    queryKey: ["attendance-courses", isFaculty ? user?.facultyId : "all"],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<AcademicCourse>>>("/api/v1/courses", {
        params: { facultyId: isFaculty ? user?.facultyId || undefined : undefined, size: 100 },
      });
      return res.data.data.content;
    },
    enabled: isAdmin || isFaculty,
  });

  useEffect(() => {
    if (!selectedCourseId && courses.length > 0) {
      setSelectedCourseId(String(courses[0].id));
    }
  }, [courses, selectedCourseId]);

  const { data: roster = [], isLoading: rosterLoading } = useQuery({
    queryKey: ["course-roster", selectedCourseId],
    queryFn: async () =>
      (await api.get<ApiResponse<Enrollment[]>>(`/api/v1/courses/${selectedCourseId}/students`)).data.data,
    enabled: Boolean(selectedCourseId && (isAdmin || isFaculty)),
  });

  const { data: existingSession = [] } = useQuery({
    queryKey: ["attendance-session", selectedCourseId, sessionDate],
    queryFn: async () =>
      (
        await api.get<ApiResponse<AttendanceRecord[]>>(`/api/v1/attendance/courses/${selectedCourseId}/session`, {
          params: { date: sessionDate },
        })
      ).data.data,
    enabled: Boolean(selectedCourseId && sessionDate && (isAdmin || isFaculty)),
  });

  const { data: courseSummary = [] } = useQuery({
    queryKey: ["attendance-course-summary", selectedCourseId],
    queryFn: async () =>
      (await api.get<ApiResponse<StudentAttendanceSummary[]>>(`/api/v1/attendance/courses/${selectedCourseId}/summary`)).data.data,
    enabled: Boolean(selectedCourseId && (isAdmin || isFaculty)),
  });

  useEffect(() => {
    const next: Record<number, AttendanceStatus> = {};
    roster.forEach((e) => {
      next[e.studentId] = "PRESENT";
    });
    existingSession.forEach((r) => {
      next[r.studentId] = r.status;
    });
    if (existingSession[0]?.topic) {
      setTopic(existingSession[0].topic);
    }
    setStatusMap(next);
  }, [roster, existingSession]);

  const saveMutation = useMutation({
    mutationFn: () =>
      api.post("/api/v1/attendance/mark", {
        academicCourseId: Number(selectedCourseId),
        sessionDate,
        topic: topic || undefined,
        entries: roster.map((e) => ({
          studentId: e.studentId,
          status: statusMap[e.studentId] || "PRESENT",
        })),
      }),
    onSuccess: () => {
      toast.success("Attendance records saved");
      queryClient.invalidateQueries({ queryKey: ["attendance-session"] });
      queryClient.invalidateQueries({ queryKey: ["attendance-course-summary"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const markAllPresent = () => {
    const next: Record<number, AttendanceStatus> = {};
    roster.forEach((e) => {
      next[e.studentId] = "PRESENT";
    });
    setStatusMap(next);
  };

  const exportCsv = async () => {
    try {
      const res = await api.get(`/api/v1/attendance/courses/${selectedCourseId}/export`, {
        responseType: "blob",
      });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement("a");
      a.href = url;
      a.download = `attendance-course-${selectedCourseId}.csv`;
      a.click();
      URL.revokeObjectURL(url);
      toast.success("Attendance report exported");
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  if (isStudent) {
    return (
      <div className="space-y-6">
        <div>
          <h1 className="text-xl font-bold tracking-tight">My Attendance</h1>
          <p className="text-xs text-muted-foreground">
            Attendance percentage formula: (Present + Late + Excused) / Total Sessions × 100
          </p>
        </div>
        {mySummary && (
          <div className="grid gap-4 sm:grid-cols-4">
            <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Attendance %</div><div className="mt-1 text-2xl font-bold">{mySummary.attendancePercentage}%</div></CardContent></Card>
            <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Present</div><div className="mt-1 text-2xl font-bold text-emerald-600">{mySummary.presentCount}</div></CardContent></Card>
            <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Late / Excused</div><div className="mt-1 text-2xl font-bold text-amber-600">{mySummary.lateCount + mySummary.excusedCount}</div></CardContent></Card>
            <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Absent</div><div className="mt-1 text-2xl font-bold text-red-600">{mySummary.absentCount}</div></CardContent></Card>
          </div>
        )}
        <Card>
          <CardHeader><CardTitle>Session History</CardTitle></CardHeader>
          <CardContent>
            {myLoading ? <Skeleton className="h-40 w-full" /> : myRecords.length === 0 ? (
              <EmptyState title="No attendance records" description="Your recorded class sessions will appear here." />
            ) : (
              <div className="divide-y divide-border">
                {myRecords.map((r) => (
                  <div key={r.id} className="flex items-center justify-between py-3 text-sm">
                    <div>
                      <div className="font-medium">{r.courseCode} — {r.courseName}</div>
                      <div className="text-xs text-muted-foreground">{formatDate(r.sessionDate)} {r.topic ? `• ${r.topic}` : ""}</div>
                    </div>
                    <Badge tone={statusTone(r.status)}>{r.status}</Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Attendance Management</h1>
          <p className="text-xs text-muted-foreground">
            Mark daily class attendance and track students below the 75% threshold.
          </p>
        </div>
        {selectedCourseId && (
          <Button variant="outline" size="sm" onClick={exportCsv}>
            <Download className="h-3.5 w-3.5" /> Export Course CSV
          </Button>
        )}
      </div>

      {/* Course & Session Controls */}
      <Card>
        <CardContent className="grid gap-4 p-4 sm:grid-cols-3">
          <div>
            <Label>Course</Label>
            <Select value={selectedCourseId} onChange={(e) => setSelectedCourseId(e.target.value)}>
              {courses.map((c) => (
                <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>
              ))}
            </Select>
          </div>
          <div>
            <Label>Session Date</Label>
            <Input type="date" value={sessionDate} onChange={(e) => setSessionDate(e.target.value)} />
          </div>
          <div>
            <Label>Session Topic</Label>
            <Input placeholder="e.g., Spring Security Filter Chain" value={topic} onChange={(e) => setTopic(e.target.value)} />
          </div>
        </CardContent>
      </Card>

      {/* Mark Attendance Table */}
      <Card>
        <CardHeader className="flex-row items-center justify-between space-y-0">
          <div>
            <CardTitle>Enrolled Student Roster ({roster.length})</CardTitle>
            <CardDescription>Select status per student and save session attendance.</CardDescription>
          </div>
          <div className="flex gap-2">
            <Button variant="outline" size="sm" onClick={markAllPresent} disabled={roster.length === 0}>
              <CheckCircle2 className="h-3.5 w-3.5" /> Mark All Present
            </Button>
            <Button size="sm" onClick={() => saveMutation.mutate()} isLoading={saveMutation.isPending} disabled={roster.length === 0}>
              <Save className="h-3.5 w-3.5" /> Save Attendance
            </Button>
          </div>
        </CardHeader>
        <CardContent>
          {rosterLoading ? (
            <Skeleton className="h-44 w-full" />
          ) : roster.length === 0 ? (
            <EmptyState icon={FileSpreadsheet} title="No enrolled students" description="Enroll students in this course before marking attendance." />
          ) : (
            <div className="divide-y divide-border">
              {roster.map((e) => {
                const current = statusMap[e.studentId] || "PRESENT";
                return (
                  <div key={e.id} className="flex flex-col gap-2 py-3 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                      <div className="text-sm font-medium">{e.studentName}</div>
                      <div className="font-mono text-xs text-muted-foreground">{e.studentRollNumber || `ID #${e.studentId}`}</div>
                    </div>
                    <div className="flex flex-wrap gap-1.5">
                      {(["PRESENT", "LATE", "EXCUSED", "ABSENT"] as AttendanceStatus[]).map((st) => (
                        <button
                          key={st}
                          type="button"
                          onClick={() => setStatusMap((prev) => ({ ...prev, [e.studentId]: st }))}
                          className={`rounded-lg border px-3 py-1 text-xs font-medium transition-colors ${
                            current === st
                              ? "border-indigo-600 bg-indigo-600 text-white"
                              : "border-border bg-card text-muted-foreground hover:bg-muted"
                          }`}
                        >
                          {st}
                        </button>
                      ))}
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </CardContent>
      </Card>

      {/* Course Attendance Summary Chart */}
      {courseSummary.length > 0 && (
        <div className="grid gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle>Course Attendance Standing</CardTitle>
              <CardDescription>Student percentage across recorded sessions</CardDescription>
            </CardHeader>
            <CardContent className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={courseSummary.slice(0, 12)}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                  <XAxis dataKey="studentName" tick={{ fontSize: 10 }} stroke="var(--text-secondary)" />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <Tooltip />
                  <Bar dataKey="attendancePercentage" name="Attendance %" fill="#4F46E5" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Student Attendance Report</CardTitle>
              <CardDescription>Students below 75% are flagged</CardDescription>
            </CardHeader>
            <CardContent className="max-h-64 overflow-y-auto divide-y divide-border">
              {courseSummary.map((s) => (
                <div key={s.studentId} className="flex items-center justify-between py-2 text-sm">
                  <div>
                    <div className="font-medium">{s.studentName}</div>
                    <div className="text-xs text-muted-foreground">
                      {s.presentCount}P • {s.lateCount}L • {s.excusedCount}E • {s.absentCount}A ({s.totalSessions} total)
                    </div>
                  </div>
                  <Badge tone={s.belowThreshold ? "danger" : "success"}>{s.attendancePercentage}%</Badge>
                </div>
              ))}
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  );
}
