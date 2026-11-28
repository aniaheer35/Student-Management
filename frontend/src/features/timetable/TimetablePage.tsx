import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { CalendarDays, Clock, MapPin, Plus, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import type { AcademicCourse, ApiResponse, DayOfWeek, Department, PageResponse, TimetableEntry } from "@/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/Card";
import { Input, Label, Select } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

const DAYS: DayOfWeek[] = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];

const ttSchema = z.object({
  academicCourseId: z.string().min(1),
  departmentId: z.string().min(1),
  semester: z.coerce.number().min(1).max(12),
  academicTerm: z.string().min(2),
  dayOfWeek: z.enum(["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"]),
  startTime: z.string().min(4),
  endTime: z.string().min(4),
  classroom: z.string().min(2),
});

type TTForm = z.infer<typeof ttSchema>;

const colorPalette = [
  "border-l-indigo-500 bg-indigo-50/60 dark:bg-indigo-950/30",
  "border-l-emerald-500 bg-emerald-50/60 dark:bg-emerald-950/30",
  "border-l-amber-500 bg-amber-50/60 dark:bg-amber-950/30",
  "border-l-sky-500 bg-sky-50/60 dark:bg-sky-950/30",
  "border-l-violet-500 bg-violet-50/60 dark:bg-violet-950/30",
];

export function TimetablePage() {
  const { isAdmin, isStudent } = useAuth();
  const queryClient = useQueryClient();
  const [departmentId, setDepartmentId] = useState("");
  const [semester, setSemester] = useState("");
  const [modalOpen, setModalOpen] = useState(false);

  const { data: departments = [] } = useQuery({
    queryKey: ["departments"],
    queryFn: async () => (await api.get<ApiResponse<Department[]>>("/api/v1/departments")).data.data,
  });

  const { data: courses = [] } = useQuery({
    queryKey: ["courses-select"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<AcademicCourse>>>("/api/v1/courses", { params: { size: 100 } })).data.data.content,
    enabled: isAdmin,
  });

  const { data: entries = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ["timetable", { departmentId, semester }],
    queryFn: async () => {
      const res = await api.get<ApiResponse<TimetableEntry[]>>("/api/v1/timetable", {
        params: {
          departmentId: departmentId || undefined,
          semester: semester || undefined,
        },
      });
      return res.data.data;
    },
  });

  const form = useForm<TTForm>({
    resolver: zodResolver(ttSchema),
    defaultValues: {
      semester: 5,
      academicTerm: "Fall 2026",
      dayOfWeek: "MONDAY",
      startTime: "09:00",
      endTime: "10:00",
      classroom: "LH-101",
    },
  });

  const createMutation = useMutation({
    mutationFn: (v: TTForm) =>
      api.post("/api/v1/timetable", {
        ...v,
        academicCourseId: Number(v.academicCourseId),
        departmentId: Number(v.departmentId),
      }),
    onSuccess: () => {
      toast.success("Timetable entry added");
      setModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ["timetable"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => api.delete(`/api/v1/timetable/${id}`),
    onSuccess: () => {
      toast.success("Entry removed");
      queryClient.invalidateQueries({ queryKey: ["timetable"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Academic Timetable</h1>
          <p className="text-xs text-muted-foreground">
            {isStudent ? "Your weekly enrolled course schedule." : "Weekly class schedule with classroom & faculty conflict detection."}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {!isStudent && (
            <>
              <Select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)} className="w-44">
                <option value="">All Departments</option>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.code} — {d.name}</option>)}
              </Select>
              <Select value={semester} onChange={(e) => setSemester(e.target.value)} className="w-36">
                <option value="">All Semesters</option>
                {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => <option key={s} value={s}>Sem {s}</option>)}
              </Select>
            </>
          )}
          {isAdmin && (
            <Button
              size="sm"
              onClick={() => {
                form.setValue("academicCourseId", courses[0]?.id ? String(courses[0].id) : "");
                form.setValue("departmentId", departments[0]?.id ? String(departments[0].id) : "");
                setModalOpen(true);
              }}
            >
              <Plus className="h-3.5 w-3.5" /> Add Slot
            </Button>
          )}
        </div>
      </div>

      {isLoading ? (
        <Skeleton className="h-72 w-full" />
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : entries.length === 0 ? (
        <EmptyState icon={CalendarDays} title="No classes scheduled" description="No timetable entries match your filters." />
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {DAYS.map((day) => {
            const dayEntries = entries.filter((e) => e.dayOfWeek === day);
            if (dayEntries.length === 0) return null;
            return (
              <Card key={day}>
                <CardHeader className="pb-2">
                  <CardTitle className="flex items-center justify-between text-sm">
                    <span>{day.charAt(0) + day.slice(1).toLowerCase()}</span>
                    <Badge tone="neutral">{dayEntries.length} class{dayEntries.length > 1 ? "es" : ""}</Badge>
                  </CardTitle>
                </CardHeader>
                <CardContent className="space-y-2.5">
                  {dayEntries.map((t, idx) => (
                    <div
                      key={t.id}
                      className={`rounded-lg border border-border border-l-4 p-3 ${colorPalette[idx % colorPalette.length]}`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <div className="text-xs font-semibold text-indigo-700 dark:text-indigo-300">
                            {t.courseCode} • Sem {t.semester}
                          </div>
                          <div className="text-sm font-semibold">{t.courseName}</div>
                        </div>
                        {isAdmin && (
                          <button
                            type="button"
                            onClick={() => deleteMutation.mutate(t.id)}
                            aria-label="Delete slot"
                            className="rounded p-1 text-muted-foreground hover:text-red-600"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        )}
                      </div>
                      <div className="mt-2 flex flex-wrap gap-x-3 gap-y-1 text-[11px] text-muted-foreground">
                        <span className="inline-flex items-center gap-1">
                          <Clock className="h-3 w-3" /> {t.startTime.slice(0, 5)} – {t.endTime.slice(0, 5)}
                        </span>
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3 w-3" /> {t.classroom}
                        </span>
                        {t.facultyName && <span>{t.facultyName}</span>}
                      </div>
                    </div>
                  ))}
                </CardContent>
              </Card>
            );
          })}
        </div>
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Schedule Class Slot">
        <form onSubmit={form.handleSubmit((v) => createMutation.mutate(v))} className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <Label>Course *</Label>
              <Select {...form.register("academicCourseId")}>
                {courses.map((c) => <option key={c.id} value={c.id}>{c.courseCode} — {c.courseName}</option>)}
              </Select>
            </div>
            <div>
              <Label>Department *</Label>
              <Select {...form.register("departmentId")}>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </Select>
            </div>
            <div>
              <Label>Day of Week *</Label>
              <Select {...form.register("dayOfWeek")}>
                {DAYS.map((d) => <option key={d} value={d}>{d}</option>)}
              </Select>
            </div>
            <div>
              <Label>Classroom *</Label>
              <Input {...form.register("classroom")} placeholder="LH-101" />
            </div>
            <div>
              <Label>Start Time *</Label>
              <Input type="time" {...form.register("startTime")} />
            </div>
            <div>
              <Label>End Time *</Label>
              <Input type="time" {...form.register("endTime")} />
            </div>
            <div>
              <Label>Semester *</Label>
              <Input type="number" {...form.register("semester")} />
            </div>
            <div>
              <Label>Academic Term *</Label>
              <Input {...form.register("academicTerm")} />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={createMutation.isPending}>Add Entry</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
