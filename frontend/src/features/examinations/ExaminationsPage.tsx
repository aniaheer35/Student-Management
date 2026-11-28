import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Award, CheckCircle2, Edit3, Plus, Send } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { formatDate } from "@/lib/utils";
import type { AcademicCourse, ApiResponse, Enrollment, Examination, Grade, PageResponse } from "@/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Input, Label, Select } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, TableSkeleton } from "@/components/ui/States";

const examSchema = z.object({
  name: z.string().min(2, "Examination name is required"),
  examType: z.enum(["QUIZ", "ASSIGNMENT", "MID_SEMESTER", "END_SEMESTER", "PRACTICAL"]),
  academicCourseId: z.string().min(1, "Course is required"),
  semester: z.coerce.number().min(1).max(12),
  academicYear: z.string().min(4),
  examDate: z.string().min(4),
  maxMarks: z.coerce.number().min(1),
  passingMarks: z.coerce.number().min(0),
});

type ExamForm = z.infer<typeof examSchema>;

export function ExaminationsPage() {
  const queryClient = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);
  const [gradingExam, setGradingExam] = useState<Examination | null>(null);
  const [marksMap, setMarksMap] = useState<Record<number, string>>({});

  const { data: exams = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ["examinations"],
    queryFn: async () => (await api.get<ApiResponse<Examination[]>>("/api/v1/examinations")).data.data,
  });

  const { data: courses = [] } = useQuery({
    queryKey: ["courses-select"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<AcademicCourse>>>("/api/v1/courses", { params: { size: 100 } })).data.data.content,
  });

  const { data: roster = [] } = useQuery({
    queryKey: ["exam-roster", gradingExam?.academicCourseId],
    queryFn: async () =>
      (await api.get<ApiResponse<Enrollment[]>>(`/api/v1/courses/${gradingExam?.academicCourseId}/students`)).data.data,
    enabled: Boolean(gradingExam),
  });

  const { data: existingGrades = [] } = useQuery({
    queryKey: ["exam-grades", gradingExam?.id],
    queryFn: async () =>
      (await api.get<ApiResponse<Grade[]>>(`/api/v1/examinations/${gradingExam?.id}/grades`)).data.data,
    enabled: Boolean(gradingExam),
  });

  const openGrading = (ex: Examination) => {
    setGradingExam(ex);
    setMarksMap({});
  };

  const form = useForm<ExamForm>({
    resolver: zodResolver(examSchema),
    defaultValues: {
      examType: "MID_SEMESTER",
      semester: 5,
      academicYear: "2026-27",
      examDate: new Date().toISOString().slice(0, 10),
      maxMarks: 100,
      passingMarks: 40,
    },
  });

  const createMutation = useMutation({
    mutationFn: (v: ExamForm) =>
      api.post("/api/v1/examinations", { ...v, academicCourseId: Number(v.academicCourseId) }),
    onSuccess: () => {
      toast.success("Examination created");
      setCreateOpen(false);
      queryClient.invalidateQueries({ queryKey: ["examinations"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const saveGradesMutation = useMutation({
    mutationFn: () => {
      const entries = roster
        .map((e) => {
          const existing = existingGrades.find((g) => g.studentId === e.studentId);
          const raw = marksMap[e.studentId] ?? (existing ? String(existing.marksObtained) : "");
          return raw !== "" ? { studentId: e.studentId, marksObtained: Number(raw) } : null;
        })
        .filter(Boolean);
      return api.post("/api/v1/grades/bulk", {
        examinationId: gradingExam?.id,
        entries,
      });
    },
    onSuccess: () => {
      toast.success("Marks saved successfully");
      setGradingExam(null);
      queryClient.invalidateQueries({ queryKey: ["examinations"] });
      queryClient.invalidateQueries({ queryKey: ["exam-grades"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const publishMutation = useMutation({
    mutationFn: (id: number) => api.patch(`/api/v1/examinations/${id}/publish`),
    onSuccess: () => {
      toast.success("Results published and students notified");
      queryClient.invalidateQueries({ queryKey: ["examinations"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Examinations</h1>
          <p className="text-xs text-muted-foreground">Schedule exams, record marks in bulk, and publish results.</p>
        </div>
        <Button
          size="sm"
          onClick={() => {
            form.setValue("academicCourseId", courses[0]?.id ? String(courses[0].id) : "");
            setCreateOpen(true);
          }}
        >
          <Plus className="h-3.5 w-3.5" /> Create Examination
        </Button>
      </div>

      {isLoading ? (
        <Card><TableSkeleton /></Card>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : exams.length === 0 ? (
        <EmptyState icon={Award} title="No examinations scheduled" description="Create an examination to enter student marks." />
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-3">Examination</th>
                  <th className="px-4 py-3">Course</th>
                  <th className="px-4 py-3">Type</th>
                  <th className="px-4 py-3">Date</th>
                  <th className="px-4 py-3">Marks</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {exams.map((ex) => (
                  <tr key={ex.id} className="hover:bg-muted/40">
                    <td className="px-4 py-3 font-medium">{ex.name}</td>
                    <td className="px-4 py-3 text-xs">{ex.courseCode} — {ex.courseName}</td>
                    <td className="px-4 py-3"><Badge tone="primary">{ex.examType}</Badge></td>
                    <td className="px-4 py-3 text-xs">{formatDate(ex.examDate)}</td>
                    <td className="px-4 py-3 text-xs">Pass {ex.passingMarks} / {ex.maxMarks}</td>
                    <td className="px-4 py-3">
                      <Badge tone={ex.resultsPublished ? "success" : "warning"}>
                        {ex.resultsPublished ? `Published (${ex.gradedCount})` : `Draft (${ex.gradedCount})`}
                      </Badge>
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex gap-1.5">
                        <Button variant="outline" size="sm" onClick={() => openGrading(ex)}>
                          <Edit3 className="h-3.5 w-3.5" /> Marks
                        </Button>
                        {!ex.resultsPublished && (
                          <Button size="sm" onClick={() => publishMutation.mutate(ex.id)} isLoading={publishMutation.isPending}>
                            <Send className="h-3.5 w-3.5" /> Publish
                          </Button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create Examination">
        <form onSubmit={form.handleSubmit((v) => createMutation.mutate(v))} className="space-y-4">
          <div>
            <Label>Examination Name *</Label>
            <Input {...form.register("name")} placeholder="Mid-Semester Examination" />
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <Label>Type *</Label>
              <Select {...form.register("examType")}>
                <option value="QUIZ">QUIZ</option>
                <option value="ASSIGNMENT">ASSIGNMENT</option>
                <option value="MID_SEMESTER">MID_SEMESTER</option>
                <option value="END_SEMESTER">END_SEMESTER</option>
                <option value="PRACTICAL">PRACTICAL</option>
              </Select>
            </div>
            <div>
              <Label>Course *</Label>
              <Select {...form.register("academicCourseId")}>
                {courses.map((c) => <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>)}
              </Select>
            </div>
            <div>
              <Label>Semester</Label>
              <Input type="number" {...form.register("semester")} />
            </div>
            <div>
              <Label>Exam Date</Label>
              <Input type="date" {...form.register("examDate")} />
            </div>
            <div>
              <Label>Max Marks</Label>
              <Input type="number" step="0.5" {...form.register("maxMarks")} />
            </div>
            <div>
              <Label>Passing Marks</Label>
              <Input type="number" step="0.5" {...form.register("passingMarks")} />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={createMutation.isPending}>Create</Button>
          </div>
        </form>
      </Modal>

      <Modal
        open={Boolean(gradingExam)}
        onClose={() => setGradingExam(null)}
        title={`Enter Marks — ${gradingExam?.name}`}
        description={`${gradingExam?.courseCode} • Max Marks: ${gradingExam?.maxMarks}`}
        variant="drawer"
        size="lg"
      >
        {roster.length === 0 ? (
          <EmptyState title="No enrolled students" description="Enroll students in this course first." />
        ) : (
          <div className="space-y-4">
            <div className="divide-y divide-border">
              {roster.map((e) => {
                const existing = existingGrades.find((g) => g.studentId === e.studentId);
                const val = marksMap[e.studentId] ?? (existing ? String(existing.marksObtained) : "");
                return (
                  <div key={e.id} className="flex items-center justify-between gap-4 py-3">
                    <div>
                      <div className="text-sm font-medium">{e.studentName}</div>
                      <div className="font-mono text-xs text-muted-foreground">{e.studentRollNumber}</div>
                    </div>
                    <div className="flex items-center gap-2">
                      <Input
                        type="number"
                        min={0}
                        max={gradingExam?.maxMarks}
                        step="0.5"
                        value={val}
                        onChange={(ev) => setMarksMap((prev) => ({ ...prev, [e.studentId]: ev.target.value }))}
                        className="w-24 text-right"
                        placeholder="0"
                      />
                      <span className="text-xs text-muted-foreground">/ {gradingExam?.maxMarks}</span>
                    </div>
                  </div>
                );
              })}
            </div>
            <div className="flex justify-end gap-2 pt-4 border-t border-border">
              <Button variant="outline" onClick={() => setGradingExam(null)}>Cancel</Button>
              <Button onClick={() => saveGradesMutation.mutate()} isLoading={saveGradesMutation.isPending}>
                <CheckCircle2 className="h-3.5 w-3.5" /> Save Marks
              </Button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
