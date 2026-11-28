import React, { Suspense, lazy } from "react";
import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { Toaster } from "sonner";
import { AuthProvider } from "@/contexts/AuthContext";
import { ThemeProvider } from "@/contexts/ThemeContext";
import { AppLayout } from "@/components/layout/AppLayout";
import { ProtectedRoute } from "@/components/shared/ProtectedRoute";
import { LoginPage } from "@/features/auth/LoginPage";
import { Skeleton } from "@/components/ui/States";

const DashboardPage = lazy(() => import("@/features/dashboard/DashboardPage").then((m) => ({ default: m.DashboardPage })));
const StudentsPage = lazy(() => import("@/features/students/StudentsPage").then((m) => ({ default: m.StudentsPage })));
const StudentProfilePage = lazy(() => import("@/features/students/StudentProfilePage").then((m) => ({ default: m.StudentProfilePage })));
const DepartmentsPage = lazy(() => import("@/features/departments/DepartmentsPage").then((m) => ({ default: m.DepartmentsPage })));
const FacultyPage = lazy(() => import("@/features/faculty/FacultyPage").then((m) => ({ default: m.FacultyPage })));
const FacultyProfilePage = lazy(() => import("@/features/faculty/FacultyProfilePage").then((m) => ({ default: m.FacultyProfilePage })));
const CoursesPage = lazy(() => import("@/features/courses/CoursesPage").then((m) => ({ default: m.CoursesPage })));
const EnrollmentsPage = lazy(() => import("@/features/enrollments/EnrollmentsPage").then((m) => ({ default: m.EnrollmentsPage })));
const AttendancePage = lazy(() => import("@/features/attendance/AttendancePage").then((m) => ({ default: m.AttendancePage })));
const ExaminationsPage = lazy(() => import("@/features/examinations/ExaminationsPage").then((m) => ({ default: m.ExaminationsPage })));
const GradesPage = lazy(() => import("@/features/grades/GradesPage").then((m) => ({ default: m.GradesPage })));
const TimetablePage = lazy(() => import("@/features/timetable/TimetablePage").then((m) => ({ default: m.TimetablePage })));
const FeesPage = lazy(() => import("@/features/fees/FeesPage").then((m) => ({ default: m.FeesPage })));
const AnnouncementsPage = lazy(() => import("@/features/announcements/AnnouncementsPage").then((m) => ({ default: m.AnnouncementsPage })));
const ReportsPage = lazy(() => import("@/features/reports/ReportsPage").then((m) => ({ default: m.ReportsPage })));
const UsersPage = lazy(() => import("@/features/users/UsersPage").then((m) => ({ default: m.UsersPage })));
const ActivityLogsPage = lazy(() => import("@/features/activity/ActivityLogsPage").then((m) => ({ default: m.ActivityLogsPage })));
const SettingsPage = lazy(() => import("@/features/settings/SettingsPage").then((m) => ({ default: m.SettingsPage })));

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

class ErrorBoundary extends React.Component<{ children: React.ReactNode }, { hasError: boolean }> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false };
  }
  static getDerivedStateFromError() {
    return { hasError: true };
  }
  render() {
    if (this.state.hasError) {
      return (
        <div className="flex min-h-screen flex-col items-center justify-center p-6 text-center">
          <h2 className="text-lg font-bold">Something went wrong</h2>
          <p className="mt-1 text-xs text-muted-foreground">Please refresh the page to continue.</p>
          <button
            type="button"
            onClick={() => window.location.reload()}
            className="mt-4 rounded-lg bg-indigo-600 px-4 py-2 text-xs font-medium text-white"
          >
            Reload Application
          </button>
        </div>
      );
    }
    return this.props.children;
  }
}

function PageFallback() {
  return (
    <div className="space-y-4">
      <Skeleton className="h-12 w-64" />
      <Skeleton className="h-72 w-full" />
    </div>
  );
}

export function App() {
  return (
    <ErrorBoundary>
      <QueryClientProvider client={queryClient}>
        <ThemeProvider>
          <AuthProvider>
            <BrowserRouter>
              <Suspense fallback={<PageFallback />}>
                <Routes>
                  <Route path="/login" element={<LoginPage />} />
                  <Route element={<ProtectedRoute />}>
                    <Route element={<AppLayout />}>
                      <Route path="/" element={<Navigate to="/overview" replace />} />
                      <Route path="/overview" element={<DashboardPage />} />

                      <Route element={<ProtectedRoute allowedRoles={["ROLE_ADMIN", "ROLE_FACULTY"]} />}>
                        <Route path="/students" element={<StudentsPage />} />
                        <Route path="/faculty" element={<FacultyPage />} />
                        <Route path="/examinations" element={<ExaminationsPage />} />
                        <Route path="/reports" element={<ReportsPage />} />
                      </Route>

                      <Route path="/students/:id" element={<StudentProfilePage />} />
                      <Route path="/faculty/:id" element={<FacultyProfilePage />} />
                      <Route path="/departments" element={<DepartmentsPage />} />
                      <Route path="/courses" element={<CoursesPage />} />
                      <Route path="/enrollments" element={<EnrollmentsPage />} />
                      <Route path="/attendance" element={<AttendancePage />} />
                      <Route path="/grades" element={<GradesPage />} />
                      <Route path="/timetable" element={<TimetablePage />} />
                      <Route path="/announcements" element={<AnnouncementsPage />} />
                      <Route path="/settings" element={<SettingsPage />} />

                      <Route element={<ProtectedRoute allowedRoles={["ROLE_ADMIN", "ROLE_STUDENT"]} />}>
                        <Route path="/fees" element={<FeesPage />} />
                      </Route>

                      <Route element={<ProtectedRoute allowedRoles={["ROLE_ADMIN"]} />}>
                        <Route path="/users" element={<UsersPage />} />
                        <Route path="/activity-logs" element={<ActivityLogsPage />} />
                      </Route>
                    </Route>
                  </Route>
                  <Route path="*" element={<Navigate to="/overview" replace />} />
                </Routes>
              </Suspense>
            </BrowserRouter>
            <Toaster position="top-right" richColors closeButton />
          </AuthProvider>
        </ThemeProvider>
      </QueryClientProvider>
    </ErrorBoundary>
  );
}

export default App;
