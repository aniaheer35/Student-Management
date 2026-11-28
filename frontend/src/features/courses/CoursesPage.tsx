import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Archive, BookOpen, Edit2, LayoutGrid, List, Plus, RotateCcw, Search, Users } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import type { AcademicCourse, ApiResponse, Department, Enrollment, Faculty, PageResponse } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/Card";
import { Input, Label, Select, Textarea } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

const courseSchema = z.object({
  courseCode: z.string().min(2, "Course code is required"),
  courseName: z.string().min(2, "Course name is required"),
  description: z.string().optional(),
  departmentId: z.string().min(1, "Department is required"),
  facultyId: z.string().optional(),
  credits: z.coerce.number().min(1).max(10),
  semester: z.coerce.number().min(1).max(12),
  academicYear: z.string().min(4),
  maxCapacity: z.coerce.number().min(1),
});

type CourseForm = z.infer<typeof courseSchema>;

export function CoursesPage() {
  const { isAdmin, isFaculty } = useAuth();
  const queryClient = useQueryClient();

  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [departmentId, setDepartmentId] = useState("");
  const [semester, setSemester] = useState("");
  const [view, setView] = useState<"grid" | "table">("grid");
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<AcademicCourse | null>(null);
  const [rosterCourse, setRosterCourse] = useState<AcademicCourse | null>(null);

  useEffect(() => {
    const t = setTimeout(() => setSearch(searchInput.trim()), 250);
    return () => clearTimeout(t);
  }, [searchInput]);

  const { data: departments = [] } = useQuery({
    queryKey: ["departments"],
    queryFn: async () => (await api.get<ApiResponse<Department[]>>("/api/v1/departments")).data.data,
  });

  const { data: facultyList = [] } = useQuery({
    queryKey: ["faculty-all"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<Faculty>>>("/api/v1/faculty", { params: { size: 100 } })).data.data.content,
    enabled: isAdmin,
  });

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["courses", { search, departmentId, semester }],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<AcademicCourse>>>("/api/v1/courses", {
        params: {
          search: search || undefined,
          departmentId: departmentId || undefined,
          semester: semester || undefined,
          size: 50,
        },
      });
      return res.data.data.content;
    },
  });

  const { data: roster = [], isLoading: rosterLoading } = useQuery({
    queryKey: ["course-roster", rosterCourse?.id],
    queryFn: async () =>
      (await api.get<ApiResponse<Enrollment[]>>(`/api/v1/courses/${rosterCourse?.id}/students`)).data.data,
    enabled: Boolean(rosterCourse && (isAdmin || isFaculty)),
  });

  const form = useForm<CourseForm>({ resolver: zodResolver(courseSchema) });

  const openCreate = () => {
    setEditing(null);
    form.reset({
      courseCode: "",
      courseName: "",
      description: "",
      departmentId: departments[0]?.id ? String(departments[0].id) : "",
      facultyId: "",
      credits: 4,
      semester: 5,
      academicYear: "2026-27",
      maxCapacity: 60,
    });
    setModalOpen(true);
  };

  const openEdit = (c: AcademicCourse) => {
    setEditing(c);
    form.reset({
      courseCode: c.courseCode,
      courseName: c.courseName,
      description: c.description || "",
      departmentId: String(c.departmentId),
      facultyId: c.facultyId ? String(c.facultyId) : "",
      credits: c.credits,
      semester: c.semester,
      academicYear: c.academicYear,
      maxCapacity: c.maxCapacity,
    });
    setModalOpen(true);
  };

  const saveMutation = useMutation({
    mutationFn: (values: CourseForm) => {
      const payload = {
        ...values,
        departmentId: Number(values.departmentId),
        facultyId: values.facultyId ? Number(values.facultyId) : null,
      };
      return editing ? api.put(`/api/v1/courses/${editing.id}`, payload) : api.post("/api/v1/courses", payload);
    },
    onSuccess: () => {
      toast.success(editing ? "Course updated" : "Course created");
      setModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ["courses"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const toggleArchive = useMutation({
    mutationFn: ({ id, restore }: { id: number; restore: boolean }) =>
      api.patch(`/api/v1/courses/${id}/${restore ? "restore" : "archive"}`),
    onSuccess: () => {
      toast.success("Course status updated");
      queryClient.invalidateQueries({ queryKey: ["courses"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const courses = data || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Courses</h1>
          <p className="text-xs text-muted-foreground">Academic course catalog, faculty assignments, and seat capacity.</p>
        </div>
        <div className="flex items-center gap-2">
          <div className="flex rounded-lg border border-border bg-card p-0.5">
            <button
              type="button"
              onClick={() => setView("grid")}
              aria-label="Grid view"
              className={`rounded-md p-1.5 ${view === "grid" ? "bg-muted text-foreground" : "text-muted-foreground"}`}
            >
              <LayoutGrid className="h-4 w-4" />
            </button>
            <button
              type="button"
              onClick={() => setView("table")}
              aria-label="Table view"
              className={`rounded-md p-1.5 ${view === "table" ? "bg-muted text-foreground" : "text-muted-foreground"}`}
            >
              <List className="h-4 w-4" />
            </button>
          </div>
          {isAdmin && (
            <Button size="sm" onClick={openCreate}>
              <Plus className="h-3.5 w-3.5" /> Add Course
            </Button>
          )}
        </div>
      </div>

      <div className="grid gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-3">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder="Search course code or title..."
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            className="pl-9"
          />
        </div>
        <Select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)}>
          <option value="">All Departments</option>
          {departments.map((d) => (
            <option key={d.id} value={d.id}>{d.code} — {d.name}</option>
          ))}
        </Select>
        <Select value={semester} onChange={(e) => setSemester(e.target.value)}>
          <option value="">All Semesters</option>
          {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => (
            <option key={s} value={s}>Semester {s}</option>
          ))}
        </Select>
      </div>

      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => <Skeleton key={i} className="h-48 w-full" />)}
        </div>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : courses.length === 0 ? (
        <EmptyState icon={BookOpen} title="No courses found" description="Try clearing filters or create a new course." />
      ) : view === "grid" ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {courses.map((c) => {
            const pct = Math.min(100, Math.round((c.enrolledCount / Math.max(1, c.maxCapacity)) * 100));
            return (
              <Card key={c.id} className="flex flex-col justify-between">
                <CardHeader className="pb-2">
                  <div className="flex items-start justify-between gap-2">
                    <Badge tone="primary">{c.courseCode}</Badge>
                    <Badge tone={statusTone(c.status)}>{c.status}</Badge>
                  </div>
                  <CardTitle className="mt-2">{c.courseName}</CardTitle>
                  <p className="text-xs text-muted-foreground">
                    {c.departmentCode} • Sem {c.semester} • {c.credits} Credits
                  </p>
                </CardHeader>
                <CardContent className="space-y-3">
                  <div className="text-xs text-muted-foreground">
                    Faculty: <strong className="text-foreground">{c.facultyName || "Unassigned"}</strong>
                  </div>
                  <div>
                    <div className="mb-1 flex justify-between text-[11px] text-muted-foreground">
                      <span>Enrollment Capacity</span>
                      <span className="font-medium text-foreground">{c.enrolledCount} / {c.maxCapacity}</span>
                    </div>
                    <div className="h-1.5 w-full overflow-hidden rounded-full bg-muted">
                      <div className="h-full rounded-full bg-indigo-600" style={{ width: `${pct}%` }} />
                    </div>
                  </div>
                  <div className="flex justify-end gap-1 pt-2 border-t border-border">
                    {(isAdmin || isFaculty) && (
                      <Button variant="ghost" size="sm" onClick={() => setRosterCourse(c)}>
                        <Users className="h-3.5 w-3.5" /> Roster
                      </Button>
                    )}
                    {isAdmin && (
                      <>
                        <Button variant="ghost" size="sm" onClick={() => openEdit(c)}>
                          <Edit2 className="h-3.5 w-3.5" />
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => toggleArchive.mutate({ id: c.id, restore: c.status === "ARCHIVED" })}
                        >
                          {c.status === "ARCHIVED" ? <RotateCcw className="h-3.5 w-3.5 text-emerald-600" /> : <Archive className="h-3.5 w-3.5 text-amber-600" />}
                        </Button>
                      </>
                    )}
                  </div>
                </CardContent>
              </Card>
            );
          })}
        </div>
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-3">Code</th>
                  <th className="px-4 py-3">Course Title</th>
                  <th className="px-4 py-3">Department</th>
                  <th className="px-4 py-3">Faculty</th>
                  <th className="px-4 py-3">Sem</th>
                  <th className="px-4 py-3">Enrolled</th>
                  <th className="px-4 py-3">Status</th>
                  {(isAdmin || isFaculty) && <th className="px-4 py-3">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {courses.map((c) => (
                  <tr key={c.id} className="hover:bg-muted/40">
                    <td className="px-4 py-3 font-mono text-xs">{c.courseCode}</td>
                    <td className="px-4 py-3 font-medium">{c.courseName}</td>
                    <td className="px-4 py-3 text-xs">{c.departmentCode}</td>
                    <td className="px-4 py-3 text-xs">{c.facultyName || "Unassigned"}</td>
                    <td className="px-4 py-3 text-xs">Sem {c.semester}</td>
                    <td className="px-4 py-3 text-xs">{c.enrolledCount}/{c.maxCapacity}</td>
                    <td className="px-4 py-3"><Badge tone={statusTone(c.status)}>{c.status}</Badge></td>
                    {(isAdmin || isFaculty) && (
                      <td className="px-4 py-3">
                        <div className="flex gap-1">
                          <Button variant="ghost" size="icon" onClick={() => setRosterCourse(c)} title="Enrolled students">
                            <Users className="h-3.5 w-3.5" />
                          </Button>
                          {isAdmin && (
                            <Button variant="ghost" size="icon" onClick={() => openEdit(c)}>
                              <Edit2 className="h-3.5 w-3.5" />
                            </Button>
                          )}
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title={editing ? "Edit Course" : "Create Course"} size="lg">
        <form onSubmit={form.handleSubmit((v) => saveMutation.mutate(v))} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label>Course Code *</Label>
              <Input {...form.register("courseCode")} placeholder="CS301" />
            </div>
            <div>
              <Label>Course Name *</Label>
              <Input {...form.register("courseName")} placeholder="Enterprise Java & Spring Boot" />
            </div>
            <div>
              <Label>Department *</Label>
              <Select {...form.register("departmentId")}>
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </Select>
            </div>
            <div>
              <Label>Assigned Faculty</Label>
              <Select {...form.register("facultyId")}>
                <option value="">Unassigned</option>
                {facultyList.map((f) => <option key={f.id} value={f.id}>{f.fullName} ({f.departmentCode})</option>)}
              </Select>
            </div>
            <div>
              <Label>Credits *</Label>
              <Input type="number" {...form.register("credits")} />
            </div>
            <div>
              <Label>Semester *</Label>
              <Input type="number" {...form.register("semester")} />
            </div>
            <div>
              <Label>Academic Year *</Label>
              <Input {...form.register("academicYear")} />
            </div>
            <div>
              <Label>Max Capacity *</Label>
              <Input type="number" {...form.register("maxCapacity")} />
            </div>
          </div>
          <div>
            <Label>Description</Label>
            <Textarea {...form.register("description")} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={saveMutation.isPending}>{editing ? "Save Changes" : "Create Course"}</Button>
          </div>
        </form>
      </Modal>

      <Modal
        open={Boolean(rosterCourse)}
        onClose={() => setRosterCourse(null)}
        title={`Enrolled Students — ${rosterCourse?.courseCode}`}
        description={rosterCourse?.courseName}
        variant="drawer"
      >
        {rosterLoading ? (
          <Skeleton className="h-40 w-full" />
        ) : roster.length === 0 ? (
          <EmptyState title="No enrolled students" description="Students enrolled in this course will appear here." />
        ) : (
          <div className="divide-y divide-border">
            {roster.map((e) => (
              <div key={e.id} className="flex items-center justify-between py-3 text-sm">
                <div>
                  <div className="font-medium">{e.studentName}</div>
                  <div className="text-xs text-muted-foreground">{e.studentRollNumber || `ID #${e.studentId}`}</div>
                </div>
                <Badge tone="success">{e.status}</Badge>
              </div>
            ))}
          </div>
        )}
      </Modal>
    </div>
  );
}
