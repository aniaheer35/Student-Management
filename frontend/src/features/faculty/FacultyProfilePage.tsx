import { useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { BookOpen, CalendarDays, Mail, Phone } from "lucide-react";
import { api, extractApiError } from "@/services/api";
import { formatDate, getInitials } from "@/lib/utils";
import type { AcademicCourse, ApiResponse, Faculty, PageResponse, TimetableEntry } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/Card";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

export function FacultyProfilePage() {
  const { id } = useParams<{ id: string }>();

  const { data: faculty, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["faculty-detail", id],
    queryFn: async () => (await api.get<ApiResponse<Faculty>>(`/api/v1/faculty/${id}`)).data.data,
    enabled: Boolean(id),
  });

  const { data: courses = [] } = useQuery({
    queryKey: ["courses", "faculty", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<AcademicCourse>>>("/api/v1/courses", {
        params: { facultyId: id, size: 50 },
      });
      return res.data.data.content;
    },
    enabled: Boolean(id),
  });

  const { data: timetable = [] } = useQuery({
    queryKey: ["timetable", "faculty", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<TimetableEntry[]>>("/api/v1/timetable", { params: { facultyId: id } });
      return res.data.data;
    },
    enabled: Boolean(id),
  });

  if (isLoading) return <Skeleton className="h-64 w-full" />;
  if (isError || !faculty) return <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />;

  return (
    <div className="space-y-6">
      <Card>
        <CardContent className="flex flex-col gap-4 p-6 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <div className="flex h-14 w-14 items-center justify-center rounded-xl bg-indigo-600 text-lg font-bold text-white">
              {getInitials(faculty.fullName)}
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xl font-bold">{faculty.fullName}</h1>
                <Badge tone={statusTone(faculty.employmentStatus)}>{faculty.employmentStatus}</Badge>
              </div>
              <p className="text-xs text-muted-foreground">
                {faculty.designation} • {faculty.departmentName} ({faculty.employeeCode})
              </p>
              <div className="mt-1 flex flex-wrap gap-4 text-xs text-muted-foreground">
                <span className="inline-flex items-center gap-1"><Mail className="h-3.5 w-3.5" /> {faculty.email}</span>
                {faculty.phone && <span className="inline-flex items-center gap-1"><Phone className="h-3.5 w-3.5" /> {faculty.phone}</span>}
              </div>
            </div>
          </div>
          <div className="text-xs text-muted-foreground space-y-1">
            <div>Specialization: <strong className="text-foreground">{faculty.specialization || "—"}</strong></div>
            <div>Joined: <strong className="text-foreground">{formatDate(faculty.joiningDate)}</strong></div>
          </div>
        </CardContent>
      </Card>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><BookOpen className="h-4 w-4" /> Assigned Courses ({courses.length})</CardTitle>
          </CardHeader>
          <CardContent>
            {courses.length === 0 ? (
              <EmptyState title="No assigned courses" description="Courses assigned to this faculty member appear here." />
            ) : (
              <div className="divide-y divide-border">
                {courses.map((c) => (
                  <div key={c.id} className="flex items-center justify-between py-2.5 text-sm">
                    <div>
                      <div className="font-medium">{c.courseCode} — {c.courseName}</div>
                      <div className="text-xs text-muted-foreground">Sem {c.semester} • {c.credits} Credits</div>
                    </div>
                    <Badge tone="primary">{c.enrolledCount}/{c.maxCapacity} seats</Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><CalendarDays className="h-4 w-4" /> Teaching Schedule</CardTitle>
          </CardHeader>
          <CardContent>
            {timetable.length === 0 ? (
              <EmptyState title="No classes scheduled" description="Weekly teaching timetable appears here." />
            ) : (
              <div className="divide-y divide-border">
                {timetable.map((t) => (
                  <div key={t.id} className="flex items-center justify-between py-2.5 text-sm">
                    <div>
                      <div className="font-medium">{t.courseCode} — {t.courseName}</div>
                      <div className="text-xs text-muted-foreground">Room {t.classroom} • {t.departmentCode} Sem {t.semester}</div>
                    </div>
                    <Badge tone="primary">{t.dayOfWeek.slice(0, 3)} {t.startTime.slice(0, 5)}–{t.endTime.slice(0, 5)}</Badge>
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
