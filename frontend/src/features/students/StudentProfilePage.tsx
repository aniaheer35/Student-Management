import { useState } from "react";
import { useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { Award, BookOpen, CalendarDays, CreditCard, Mail, Phone, User } from "lucide-react";
import { api, extractApiError } from "@/services/api";
import { formatCurrency, formatDate, getInitials } from "@/lib/utils";
import type {
  ApiResponse,
  AttendanceRecord,
  Enrollment,
  FeeRecord,
  Grade,
  Student,
  StudentAttendanceSummary,
} from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/Card";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

type TabKey = "overview" | "personal" | "courses" | "attendance" | "grades" | "fees";

export function StudentProfilePage() {
  const { id } = useParams<{ id: string }>();
  const [tab, setTab] = useState<TabKey>("overview");

  const { data: student, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["student", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Student>>(`/api/v1/students/${id}`);
      return res.data.data;
    },
    enabled: Boolean(id),
  });

  const { data: enrollments = [] } = useQuery({
    queryKey: ["enrollments", "student", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Enrollment[]>>(`/api/v1/enrollments/student/${id}`);
      return res.data.data;
    },
    enabled: Boolean(student),
  });

  const { data: attendanceSummary } = useQuery({
    queryKey: ["attendance-summary", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<StudentAttendanceSummary>>(`/api/v1/attendance/students/${id}/summary`);
      return res.data.data;
    },
    enabled: Boolean(student),
  });

  const { data: attendanceRecords = [] } = useQuery({
    queryKey: ["attendance-records", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<AttendanceRecord[]>>(`/api/v1/attendance/students/${id}`);
      return res.data.data;
    },
    enabled: Boolean(student),
  });

  const { data: grades = [] } = useQuery({
    queryKey: ["grades", "student", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Grade[]>>(`/api/v1/grades/student/${id}`);
      return res.data.data;
    },
    enabled: Boolean(student),
  });

  const { data: fees = [] } = useQuery({
    queryKey: ["fees", "student", id],
    queryFn: async () => {
      const res = await api.get<ApiResponse<FeeRecord[]>>("/api/v1/fees", { params: { studentId: id } });
      return res.data.data;
    },
    enabled: Boolean(student),
  });

  if (isLoading) return <Skeleton className="h-64 w-full" />;
  if (isError || !student) return <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />;

  const tabs: { key: TabKey; label: string }[] = [
    { key: "overview", label: "Overview" },
    { key: "personal", label: "Personal Information" },
    { key: "courses", label: `Courses (${enrollments.length})` },
    { key: "attendance", label: "Attendance" },
    { key: "grades", label: `Grades (${grades.length})` },
    { key: "fees", label: `Fees (${fees.length})` },
  ];

  const totalPending = fees.reduce((acc, f) => acc + Number(f.outstandingBalance), 0);

  return (
    <div className="space-y-6">
      {/* Header */}
      <Card>
        <CardContent className="flex flex-col gap-4 p-6 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-xl bg-indigo-600 text-lg font-bold text-white">
              {getInitials(student.name)}
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h1 className="text-xl font-bold">{student.name}</h1>
                <Badge tone={statusTone(student.enrollmentStatus)}>{student.enrollmentStatus}</Badge>
              </div>
              <div className="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-muted-foreground">
                <span className="font-mono">{student.rollNumber || `ID #${student.id}`}</span>
                <span className="inline-flex items-center gap-1">
                  <Mail className="h-3.5 w-3.5" /> {student.email}
                </span>
                {student.phone && (
                  <span className="inline-flex items-center gap-1">
                    <Phone className="h-3.5 w-3.5" /> {student.phone}
                  </span>
                )}
              </div>
            </div>
          </div>
          <div className="flex gap-3 text-right">
            <div className="rounded-lg bg-muted/60 px-3 py-2">
              <div className="text-[11px] text-muted-foreground">Department</div>
              <div className="text-xs font-semibold">{student.departmentCode || "—"}</div>
            </div>
            <div className="rounded-lg bg-muted/60 px-3 py-2">
              <div className="text-[11px] text-muted-foreground">Semester</div>
              <div className="text-xs font-semibold">{student.semester ? `Sem ${student.semester}` : "—"}</div>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Tabs */}
      <div className="flex gap-1 overflow-x-auto border-b border-border">
        {tabs.map((t) => (
          <button
            key={t.key}
            type="button"
            onClick={() => setTab(t.key)}
            className={`whitespace-nowrap border-b-2 px-4 py-2.5 text-xs font-medium transition-colors ${
              tab === t.key
                ? "border-indigo-600 text-indigo-600 dark:border-indigo-400 dark:text-indigo-400"
                : "border-transparent text-muted-foreground hover:text-foreground"
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {tab === "overview" && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Card>
            <CardContent className="p-4">
              <div className="flex items-center justify-between text-xs text-muted-foreground">
                <span>Enrolled Courses</span>
                <BookOpen className="h-4 w-4 text-indigo-500" />
              </div>
              <div className="mt-2 text-2xl font-bold">{enrollments.filter((e) => e.status === "ENROLLED").length}</div>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="p-4">
              <div className="flex items-center justify-between text-xs text-muted-foreground">
                <span>Attendance</span>
                <CalendarDays className="h-4 w-4 text-emerald-500" />
              </div>
              <div className="mt-2 text-2xl font-bold">
                {attendanceSummary ? `${attendanceSummary.attendancePercentage}%` : "N/A"}
              </div>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="p-4">
              <div className="flex items-center justify-between text-xs text-muted-foreground">
                <span>Published Grades</span>
                <Award className="h-4 w-4 text-indigo-500" />
              </div>
              <div className="mt-2 text-2xl font-bold">{grades.length}</div>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="p-4">
              <div className="flex items-center justify-between text-xs text-muted-foreground">
                <span>Pending Fees</span>
                <CreditCard className="h-4 w-4 text-amber-500" />
              </div>
              <div className="mt-2 text-2xl font-bold">{formatCurrency(totalPending)}</div>
            </CardContent>
          </Card>
        </div>
      )}

      {tab === "personal" && (
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2">
              <User className="h-4 w-4" /> Personal & Academic Details
            </CardTitle>
          </CardHeader>
          <CardContent className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 text-sm">
            <InfoItem label="Program" value={student.program} />
            <InfoItem label="Academic Year" value={student.academicYear} />
            <InfoItem label="Admission Date" value={formatDate(student.admissionDate)} />
            <InfoItem label="Date of Birth" value={formatDate(student.dateOfBirth)} />
            <InfoItem label="Gender" value={student.gender} />
            <InfoItem label="Guardian Name" value={student.guardianName} />
            <InfoItem label="Guardian Contact" value={student.guardianContact} />
            <InfoItem label="Address" value={student.address} />
          </CardContent>
        </Card>
      )}

      {tab === "courses" && (
        <Card>
          <CardContent className="p-5">
            {enrollments.length === 0 ? (
              <EmptyState title="No enrollments" description="This student has not enrolled in any courses yet." />
            ) : (
              <div className="divide-y divide-border">
                {enrollments.map((e) => (
                  <div key={e.id} className="flex items-center justify-between py-3">
                    <div>
                      <div className="text-sm font-medium">{e.courseCode} — {e.courseName}</div>
                      <div className="text-xs text-muted-foreground">
                        {e.departmentName} • {e.credits} Credits • Sem {e.semester} ({e.academicYear})
                      </div>
                    </div>
                    <Badge tone={statusTone(e.status)}>{e.status}</Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {tab === "attendance" && (
        <Card>
          <CardContent className="p-5 space-y-4">
            {attendanceRecords.length === 0 ? (
              <EmptyState title="No attendance records" description="Attendance sessions will appear here." />
            ) : (
              <div className="divide-y divide-border">
                {attendanceRecords.map((r) => (
                  <div key={r.id} className="flex items-center justify-between py-2.5 text-sm">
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
      )}

      {tab === "grades" && (
        <Card>
          <CardContent className="p-5">
            {grades.length === 0 ? (
              <EmptyState title="No grades available" description="Published examination results appear here." />
            ) : (
              <div className="divide-y divide-border">
                {grades.map((g) => (
                  <div key={g.id} className="flex items-center justify-between py-3 text-sm">
                    <div>
                      <div className="font-medium">{g.courseCode} — {g.examinationName}</div>
                      <div className="text-xs text-muted-foreground">
                        Marks: {g.marksObtained}/{g.maxMarks} ({g.percentage}%)
                      </div>
                    </div>
                    <div className="flex items-center gap-2">
                      <Badge tone={g.passed ? "success" : "danger"}>{g.letterGrade}</Badge>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {tab === "fees" && (
        <Card>
          <CardContent className="p-5">
            {fees.length === 0 ? (
              <EmptyState title="No fee records" description="Assigned academic fees appear here." />
            ) : (
              <div className="divide-y divide-border">
                {fees.map((f) => (
                  <div key={f.id} className="flex items-center justify-between py-3 text-sm">
                    <div>
                      <div className="font-medium">{f.feeCategory} ({f.academicYear} • Sem {f.semester})</div>
                      <div className="text-xs text-muted-foreground">
                        Paid {formatCurrency(f.paidAmount)} of {formatCurrency(f.totalAmount)} • Due {formatDate(f.dueDate)}
                      </div>
                    </div>
                    <Badge tone={statusTone(f.status)}>{f.status}</Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      )}
    </div>
  );
}

function InfoItem({ label, value }: { label: string; value?: string | null }) {
  return (
    <div>
      <div className="text-xs text-muted-foreground">{label}</div>
      <div className="mt-0.5 font-medium">{value || "—"}</div>
    </div>
  );
}
