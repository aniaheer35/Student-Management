import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { ClipboardCheck, Plus, XCircle } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import { formatDate } from "@/lib/utils";
import type { AcademicCourse, ApiResponse, Enrollment, PageResponse, Student } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";
import { Input, Label, Select } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, TableSkeleton } from "@/components/ui/States";

const enrollSchema = z.object({
  studentId: z.string().min(1, "Student is required"),
  academicCourseId: z.string().min(1, "Course is required"),
  semester: z.coerce.number().min(1).max(12),
  academicYear: z.string().min(4),
});

type EnrollForm = z.infer<typeof enrollSchema>;

export function EnrollmentsPage() {
  const { user, isAdmin, isStudent } = useAuth();
  const queryClient = useQueryClient();
  const [statusFilter, setStatusFilter] = useState("");
  const [modalOpen, setModalOpen] = useState(false);
  const [cancelTarget, setCancelTarget] = useState<Enrollment | null>(null);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["enrollments", statusFilter],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Enrollment>>>("/api/v1/enrollments", {
        params: { status: statusFilter || undefined, size: 50 },
      });
      return res.data.data.content;
    },
  });

  const { data: courses = [] } = useQuery({
    queryKey: ["courses-select"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<AcademicCourse>>>("/api/v1/courses", { params: { size: 100 } })).data.data.content,
  });

  const { data: students = [] } = useQuery({
    queryKey: ["students-select"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<Student>>>("/api/v1/students", { params: { size: 100 } })).data.data.content,
    enabled: isAdmin,
  });

  const form = useForm<EnrollForm>({ resolver: zodResolver(enrollSchema) });

  const openModal = () => {
    form.reset({
      studentId: isStudent && user?.studentId ? String(user.studentId) : students[0]?.id ? String(students[0].id) : "",
      academicCourseId: courses[0]?.id ? String(courses[0].id) : "",
      semester: courses[0]?.semester || 5,
      academicYear: "2026-27",
    });
    setModalOpen(true);
  };

  const enrollMutation = useMutation({
    mutationFn: (v: EnrollForm) =>
      api.post("/api/v1/enrollments", {
        studentId: Number(v.studentId),
        academicCourseId: Number(v.academicCourseId),
        semester: v.semester,
        academicYear: v.academicYear,
      }),
    onSuccess: () => {
      toast.success("Enrollment recorded successfully");
      setModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ["enrollments"] });
      queryClient.invalidateQueries({ queryKey: ["courses"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const cancelMutation = useMutation({
    mutationFn: (id: number) => api.patch(`/api/v1/enrollments/${id}/cancel`),
    onSuccess: () => {
      toast.success("Enrollment cancelled");
      setCancelTarget(null);
      queryClient.invalidateQueries({ queryKey: ["enrollments"] });
      queryClient.invalidateQueries({ queryKey: ["courses"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const enrollments = data || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Enrollments</h1>
          <p className="text-xs text-muted-foreground">
            Manage semester course registrations with duplicate and seat capacity validation.
          </p>
        </div>
        <div className="flex gap-2">
          <Select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="w-40">
            <option value="">All Statuses</option>
            <option value="ENROLLED">ENROLLED</option>
            <option value="COMPLETED">COMPLETED</option>
            <option value="CANCELLED">CANCELLED</option>
          </Select>
          {(isAdmin || (isStudent && user?.studentId)) && (
            <Button size="sm" onClick={openModal}>
              <Plus className="h-3.5 w-3.5" /> Enroll in Course
            </Button>
          )}
        </div>
      </div>

      {isLoading ? (
        <Card><TableSkeleton /></Card>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : enrollments.length === 0 ? (
        <EmptyState icon={ClipboardCheck} title="No enrollments found" description="Enroll students into courses to see registrations here." />
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-3">Student</th>
                  <th className="px-4 py-3">Course</th>
                  <th className="px-4 py-3">Semester</th>
                  <th className="px-4 py-3">Academic Year</th>
                  <th className="px-4 py-3">Enrolled Date</th>
                  <th className="px-4 py-3">Status</th>
                  {(isAdmin || isStudent) && <th className="px-4 py-3">Action</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {enrollments.map((e) => (
                  <tr key={e.id} className="hover:bg-muted/40">
                    <td className="px-4 py-3">
                      <div className="font-medium">{e.studentName}</div>
                      <div className="font-mono text-xs text-muted-foreground">{e.studentRollNumber || `#${e.studentId}`}</div>
                    </td>
                    <td className="px-4 py-3">
                      <div className="font-medium">{e.courseCode} — {e.courseName}</div>
                      <div className="text-xs text-muted-foreground">{e.credits} Credits</div>
                    </td>
                    <td className="px-4 py-3 text-xs">Sem {e.semester}</td>
                    <td className="px-4 py-3 text-xs">{e.academicYear}</td>
                    <td className="px-4 py-3 text-xs">{formatDate(e.enrollmentDate)}</td>
                    <td className="px-4 py-3"><Badge tone={statusTone(e.status)}>{e.status}</Badge></td>
                    {(isAdmin || isStudent) && (
                      <td className="px-4 py-3">
                        {e.status === "ENROLLED" && (
                          <Button variant="ghost" size="sm" onClick={() => setCancelTarget(e)} className="text-red-600">
                            <XCircle className="h-3.5 w-3.5" /> Cancel
                          </Button>
                        )}
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Course Enrollment">
        <form onSubmit={form.handleSubmit((v) => enrollMutation.mutate(v))} className="space-y-4">
          {isAdmin && (
            <div>
              <Label>Student *</Label>
              <Select {...form.register("studentId")}>
                {students.map((s) => (
                  <option key={s.id} value={s.id}>{s.name} ({s.rollNumber || `#${s.id}`})</option>
                ))}
              </Select>
            </div>
          )}
          <div>
            <Label>Course *</Label>
            <Select {...form.register("academicCourseId")}>
              {courses.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.courseCode} — {c.courseName} ({c.enrolledCount}/{c.maxCapacity})
                </option>
              ))}
            </Select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <Label>Semester *</Label>
              <Input type="number" {...form.register("semester")} />
            </div>
            <div>
              <Label>Academic Year *</Label>
              <Input {...form.register("academicYear")} />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={enrollMutation.isPending}>Confirm Enrollment</Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        onClose={() => setCancelTarget(null)}
        isLoading={cancelMutation.isPending}
        title="Cancel Enrollment?"
        description={`Cancel ${cancelTarget?.studentName}'s enrollment in ${cancelTarget?.courseCode}?`}
        confirmLabel="Cancel Enrollment"
        onConfirm={() => cancelTarget && cancelMutation.mutate(cancelTarget.id)}
      />
    </div>
  );
}
