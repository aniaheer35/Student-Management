import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import {
  AlertTriangle,
  Award,
  BookOpen,
  CalendarDays,
  CreditCard,
  GraduationCap,
  Megaphone,
  Plus,
  UserCheck,
  Users,
} from "lucide-react";
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { useAuth } from "@/contexts/AuthContext";
import { api, extractApiError } from "@/services/api";
import { formatCurrency, formatDate } from "@/lib/utils";
import type { ApiResponse, DashboardData } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/Card";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

export function DashboardPage() {
  const { user, isAdmin, isFaculty, isStudent } = useAuth();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["dashboard"],
    queryFn: async () => {
      const res = await api.get<ApiResponse<DashboardData>>("/api/v1/dashboard");
      return res.data.data;
    },
  });

  if (isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-20 w-full" />
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
          {Array.from({ length: 6 }).map((_, i) => (
            <Skeleton key={i} className="h-28 w-full" />
          ))}
        </div>
        <div className="grid gap-6 lg:grid-cols-2">
          <Skeleton className="h-72 w-full" />
          <Skeleton className="h-72 w-full" />
        </div>
      </div>
    );
  }

  if (isError || !data) {
    return <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />;
  }

  const todayStr = new Date().toLocaleDateString("en-IN", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric",
  });

  const kpiCards = [
    {
      label: isStudent ? "My Profile" : "Total Students",
      value: isStudent ? "Enrolled" : data.kpis.totalStudents.toLocaleString(),
      sub: isStudent ? "Active student record" : `${data.kpis.activeStudents} active`,
      icon: GraduationCap,
      show: true,
    },
    {
      label: "Active Students",
      value: data.kpis.activeStudents.toLocaleString(),
      sub: "Currently enrolled",
      icon: Users,
      show: isAdmin || isFaculty,
    },
    {
      label: "Total Faculty",
      value: data.kpis.totalFaculty.toLocaleString(),
      sub: "Teaching staff",
      icon: UserCheck,
      show: isAdmin,
    },
    {
      label: isStudent ? "Enrolled Courses" : "Active Courses",
      value: data.kpis.activeCourses.toLocaleString(),
      sub: isFaculty ? "Assigned to you" : "Current catalog",
      icon: BookOpen,
      show: true,
    },
    {
      label: "Average Attendance",
      value: data.kpis.averageAttendance !== null ? `${data.kpis.averageAttendance}%` : "N/A",
      sub: "Recorded sessions",
      icon: CalendarDays,
      show: true,
    },
    {
      label: "Pending Fees",
      value: formatCurrency(data.kpis.pendingFees),
      sub: "Outstanding balance",
      icon: CreditCard,
      show: isAdmin || isStudent,
    },
  ].filter((k) => k.show);

  return (
    <div className="space-y-6">
      {/* Welcome Banner */}
      <div className="flex flex-col gap-4 rounded-xl border border-border bg-card p-5 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-xl font-bold tracking-tight">
              Welcome back, {user?.fullName}
            </h1>
            <Badge tone="primary">AY {data.academicYear}</Badge>
          </div>
          <p className="mt-1 text-xs text-muted-foreground">{todayStr}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          {isAdmin && (
            <>
              <Link to="/students">
                <Button size="sm">
                  <Plus className="h-3.5 w-3.5" />
                  Manage Students
                </Button>
              </Link>
              <Link to="/announcements">
                <Button variant="outline" size="sm">
                  <Megaphone className="h-3.5 w-3.5" />
                  Post Notice
                </Button>
              </Link>
            </>
          )}
          {isFaculty && (
            <>
              <Link to="/attendance">
                <Button size="sm">Mark Attendance</Button>
              </Link>
              <Link to="/examinations">
                <Button variant="outline" size="sm">Enter Grades</Button>
              </Link>
            </>
          )}
          {isStudent && (
            <>
              <Link to="/timetable">
                <Button size="sm">View Timetable</Button>
              </Link>
              <Link to="/grades">
                <Button variant="outline" size="sm">My Results</Button>
              </Link>
            </>
          )}
        </div>
      </div>

      {/* KPI Grid */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
        {kpiCards.map((kpi) => {
          const Icon = kpi.icon;
          return (
            <Card key={kpi.label} className="transition-shadow hover:shadow-md">
              <CardContent className="p-4">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-medium text-muted-foreground">{kpi.label}</span>
                  <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-50 text-indigo-600 dark:bg-indigo-950/60 dark:text-indigo-400">
                    <Icon className="h-4 w-4" />
                  </div>
                </div>
                <div className="mt-2 text-2xl font-bold tracking-tight tabular-nums">{kpi.value}</div>
                <div className="mt-0.5 text-[11px] text-muted-foreground">{kpi.sub}</div>
              </CardContent>
            </Card>
          );
        })}
      </div>

      {/* Charts Row 1 */}
      <div className="grid gap-6 lg:grid-cols-2">
        {data.attendanceOverview.length > 0 && (
          <Card>
            <CardHeader>
              <CardTitle>Attendance Overview</CardTitle>
              <CardDescription>Daily attendance percentage across recent sessions</CardDescription>
            </CardHeader>
            <CardContent className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={data.attendanceOverview}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                  <XAxis dataKey="label" tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <Tooltip />
                  <Area
                    type="monotone"
                    dataKey="percentage"
                    name="Attendance %"
                    stroke="#4F46E5"
                    fill="#6366F1"
                    fillOpacity={0.18}
                  />
                </AreaChart>
              </ResponsiveContainer>
            </CardContent>
          </Card>
        )}

        {(isAdmin || isFaculty) && (
          <Card>
            <CardHeader>
              <CardTitle>{isAdmin ? "Students by Department" : "Course Enrollment Distribution"}</CardTitle>
              <CardDescription>
                {isAdmin ? "Active student headcount per department" : "Enrolled vs capacity in your courses"}
              </CardDescription>
            </CardHeader>
            <CardContent className="h-72">
              {(isAdmin ? data.studentsByDepartment : data.courseEnrollmentDistribution).length === 0 ? (
                <EmptyState title="No chart data" description="Add records to populate department analytics." />
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={isAdmin ? data.studentsByDepartment : data.courseEnrollmentDistribution}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                    <XAxis
                      dataKey={isAdmin ? "name" : "courseCode"}
                      tick={{ fontSize: 11 }}
                      stroke="var(--text-secondary)"
                    />
                    <YAxis tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                    <Tooltip />
                    <Bar
                      dataKey={isAdmin ? "value" : "enrolled"}
                      name={isAdmin ? "Students" : "Enrolled"}
                      fill="#4F46E5"
                      radius={[6, 6, 0, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              )}
            </CardContent>
          </Card>
        )}
      </div>

      {/* Charts Row 2 */}
      <div className="grid gap-6 lg:grid-cols-3">
        {data.monthlyEnrollmentTrend.length > 0 && (
          <Card>
            <CardHeader>
              <CardTitle>Monthly Enrollments</CardTitle>
              <CardDescription>Course registrations over the last 6 months</CardDescription>
            </CardHeader>
            <CardContent className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.monthlyEnrollmentTrend}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                  <XAxis dataKey="name" tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <YAxis tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <Tooltip />
                  <Bar dataKey="value" name="Enrollments" fill="#6366F1" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </CardContent>
          </Card>
        )}

        <Card>
          <CardHeader>
            <CardTitle>Academic Performance</CardTitle>
            <CardDescription>Letter grade distribution across examinations</CardDescription>
          </CardHeader>
          <CardContent className="h-64">
            {data.gradeDistribution.length === 0 ? (
              <EmptyState title="No published grades yet" description="Grades appear here once evaluations are recorded." />
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.gradeDistribution}>
                  <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                  <XAxis dataKey="name" tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <YAxis tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                  <Tooltip />
                  <Bar dataKey="value" name="Students" fill="#16A34A" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        {(isAdmin || isStudent) && (
          <Card>
            <CardHeader>
              <CardTitle>Fee Collection Overview</CardTitle>
              <CardDescription>Collected vs pending amount by category</CardDescription>
            </CardHeader>
            <CardContent className="h-64">
              {data.feeCollectionOverview.length === 0 ? (
                <EmptyState title="No fee records" description="Fee records will appear here once assigned." />
              ) : (
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data.feeCollectionOverview}>
                    <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                    <XAxis dataKey="category" tick={{ fontSize: 10 }} stroke="var(--text-secondary)" />
                    <YAxis tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                    <Tooltip />
                    <Legend wrapperStyle={{ fontSize: 11 }} />
                    <Bar dataKey="collected" name="Collected" fill="#16A34A" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="pending" name="Pending" fill="#D97706" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              )}
            </CardContent>
          </Card>
        )}
      </div>

      {/* Operational Widgets Grid */}
      <div className="grid gap-6 lg:grid-cols-2">
        {/* Upcoming Examinations */}
        <Card>
          <CardHeader className="flex-row items-center justify-between space-y-0">
            <div>
              <CardTitle>Upcoming Examinations</CardTitle>
              <CardDescription>Scheduled assessments</CardDescription>
            </div>
            <Link to="/grades" className="text-xs font-medium text-indigo-600 hover:underline dark:text-indigo-400">
              View all
            </Link>
          </CardHeader>
          <CardContent>
            {data.upcomingExaminations.length === 0 ? (
              <EmptyState icon={Award} title="No upcoming exams" description="No future examinations scheduled." />
            ) : (
              <div className="divide-y divide-border">
                {data.upcomingExaminations.map((ex) => (
                  <div key={ex.id} className="flex items-center justify-between py-2.5">
                    <div>
                      <div className="text-sm font-medium">{ex.name}</div>
                      <div className="text-xs text-muted-foreground">
                        {ex.courseCode} • {ex.courseName}
                      </div>
                    </div>
                    <div className="text-right">
                      <Badge tone="primary">{ex.examType}</Badge>
                      <div className="mt-1 text-[11px] text-muted-foreground">{formatDate(ex.examDate)}</div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        {/* Recent Announcements */}
        <Card>
          <CardHeader className="flex-row items-center justify-between space-y-0">
            <div>
              <CardTitle>Recent Announcements</CardTitle>
              <CardDescription>Latest campus notices</CardDescription>
            </div>
            <Link to="/announcements" className="text-xs font-medium text-indigo-600 hover:underline dark:text-indigo-400">
              View all
            </Link>
          </CardHeader>
          <CardContent>
            {data.recentAnnouncements.length === 0 ? (
              <EmptyState icon={Megaphone} title="No announcements" description="Published announcements appear here." />
            ) : (
              <div className="divide-y divide-border">
                {data.recentAnnouncements.map((a) => (
                  <div key={a.id} className="py-2.5">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-medium truncate">{a.title}</span>
                      <Badge tone={statusTone(a.priority)}>{a.priority}</Badge>
                    </div>
                    <p className="mt-1 line-clamp-1 text-xs text-muted-foreground">{a.description}</p>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        {/* Low Attendance Alerts */}
        {data.lowAttendanceStudents.length > 0 && (
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <AlertTriangle className="h-4 w-4 text-amber-500" />
                Students Requiring Attention
              </CardTitle>
              <CardDescription>Attendance below institutional threshold</CardDescription>
            </CardHeader>
            <CardContent>
              <div className="divide-y divide-border">
                {data.lowAttendanceStudents.map((s) => (
                  <div key={s.studentId} className="flex items-center justify-between py-2.5">
                    <div>
                      <Link to={`/students/${s.studentId}`} className="text-sm font-medium hover:underline">
                        {s.studentName}
                      </Link>
                      <div className="text-xs text-muted-foreground">{s.rollNumber || `ID #${s.studentId}`}</div>
                    </div>
                    <Badge tone="danger">{s.attendancePercentage}%</Badge>
                  </div>
                ))}
              </div>
            </CardContent>
          </Card>
        )}

        {/* Recent Activity or Upcoming Classes */}
        <Card>
          <CardHeader>
            <CardTitle>{isAdmin ? "Recent Administrative Activity" : "Upcoming Classes"}</CardTitle>
            <CardDescription>
              {isAdmin ? "Latest audit log entries" : "Weekly scheduled sessions"}
            </CardDescription>
          </CardHeader>
          <CardContent>
            {isAdmin ? (
              data.recentActivity.length === 0 ? (
                <EmptyState title="No recent activity" description="Audit actions appear here." />
              ) : (
                <div className="divide-y divide-border">
                  {data.recentActivity.map((log) => (
                    <div key={log.id} className="py-2">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-semibold">{log.action}</span>
                        <span className="text-[11px] text-muted-foreground">{log.actorUsername}</span>
                      </div>
                      <p className="text-xs text-muted-foreground">{log.description}</p>
                    </div>
                  ))}
                </div>
              )
            ) : data.upcomingClasses.length === 0 ? (
              <EmptyState title="No classes scheduled" description="Timetable entries appear here." />
            ) : (
              <div className="divide-y divide-border">
                {data.upcomingClasses.map((cls) => (
                  <div key={cls.id} className="flex items-center justify-between py-2.5">
                    <div>
                      <div className="text-sm font-medium">{cls.courseCode} • {cls.courseName}</div>
                      <div className="text-xs text-muted-foreground">Room {cls.classroom}</div>
                    </div>
                    <Badge tone="primary">
                      {cls.dayOfWeek.slice(0, 3)} {cls.startTime.slice(0, 5)}
                    </Badge>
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
