import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Archive, BookOpen, Building2, Edit2, GraduationCap, LayoutGrid, List, Plus, Trash2, UserCheck } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import type { ApiResponse, Department } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/Card";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";
import { Input, Label, Textarea } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

const deptSchema = z.object({
  code: z.string().min(2, "Code is required").max(20),
  name: z.string().min(2, "Name is required").max(150),
  headOfDepartment: z.string().optional(),
  description: z.string().optional(),
});

type DeptForm = z.infer<typeof deptSchema>;

export function DepartmentsPage() {
  const { isAdmin } = useAuth();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [view, setView] = useState<"grid" | "table">("grid");
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Department | null>(null);
  const [confirmTarget, setConfirmTarget] = useState<{ dept: Department; action: "archive" | "delete" } | null>(null);

  const { data: departments = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ["departments", search],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Department[]>>("/api/v1/departments", {
        params: { search: search || undefined },
      });
      return res.data.data;
    },
  });

  const form = useForm<DeptForm>({ resolver: zodResolver(deptSchema) });

  const openCreate = () => {
    setEditing(null);
    form.reset({ code: "", name: "", headOfDepartment: "", description: "" });
    setModalOpen(true);
  };

  const openEdit = (d: Department) => {
    setEditing(d);
    form.reset({
      code: d.code,
      name: d.name,
      headOfDepartment: d.headOfDepartment || "",
      description: d.description || "",
    });
    setModalOpen(true);
  };

  const saveMutation = useMutation({
    mutationFn: (values: DeptForm) =>
      editing
        ? api.put(`/api/v1/departments/${editing.id}`, values)
        : api.post("/api/v1/departments", values),
    onSuccess: () => {
      toast.success(editing ? "Department updated" : "Department created");
      setModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ["departments"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const actionMutation = useMutation({
    mutationFn: ({ id, action }: { id: number; action: "archive" | "delete" }) =>
      action === "archive"
        ? api.patch(`/api/v1/departments/${id}/archive`)
        : api.delete(`/api/v1/departments/${id}`),
    onSuccess: (_, vars) => {
      toast.success(`Department ${vars.action}d`);
      setConfirmTarget(null);
      queryClient.invalidateQueries({ queryKey: ["departments"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Departments</h1>
          <p className="text-xs text-muted-foreground">Academic departments, heads, and real-time counts.</p>
        </div>
        <div className="flex items-center gap-2">
          <Input
            placeholder="Search departments..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-52"
          />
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
              <Plus className="h-3.5 w-3.5" />
              Add Department
            </Button>
          )}
        </div>
      </div>

      {isLoading ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => (
            <Skeleton key={i} className="h-44 w-full" />
          ))}
        </div>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : departments.length === 0 ? (
        <EmptyState icon={Building2} title="No departments found" description="Create an academic department to begin." />
      ) : view === "grid" ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {departments.map((d) => (
            <Card key={d.id} className="flex flex-col justify-between">
              <CardHeader className="pb-2">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <Badge tone="primary">{d.code}</Badge>
                    <CardTitle className="mt-2">{d.name}</CardTitle>
                  </div>
                  <Badge tone={statusTone(d.status)}>{d.status}</Badge>
                </div>
                <p className="text-xs text-muted-foreground line-clamp-2 pt-1">{d.description || "No description"}</p>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="text-xs text-muted-foreground">
                  HOD: <strong className="text-foreground">{d.headOfDepartment || "Unassigned"}</strong>
                </div>
                <div className="grid grid-cols-3 gap-2 rounded-lg bg-muted/50 p-2.5 text-center text-xs">
                  <div>
                    <div className="flex items-center justify-center gap-1 text-muted-foreground">
                      <GraduationCap className="h-3.5 w-3.5" />
                      <span>{d.studentCount}</span>
                    </div>
                    <div className="text-[10px] text-muted-foreground">Students</div>
                  </div>
                  <div>
                    <div className="flex items-center justify-center gap-1 text-muted-foreground">
                      <UserCheck className="h-3.5 w-3.5" />
                      <span>{d.facultyCount}</span>
                    </div>
                    <div className="text-[10px] text-muted-foreground">Faculty</div>
                  </div>
                  <div>
                    <div className="flex items-center justify-center gap-1 text-muted-foreground">
                      <BookOpen className="h-3.5 w-3.5" />
                      <span>{d.courseCount}</span>
                    </div>
                    <div className="text-[10px] text-muted-foreground">Courses</div>
                  </div>
                </div>
                {isAdmin && (
                  <div className="flex justify-end gap-1 pt-1 border-t border-border">
                    <Button variant="ghost" size="sm" onClick={() => openEdit(d)}>
                      <Edit2 className="h-3.5 w-3.5" /> Edit
                    </Button>
                    <Button variant="ghost" size="sm" onClick={() => setConfirmTarget({ dept: d, action: "archive" })}>
                      <Archive className="h-3.5 w-3.5 text-amber-600" />
                    </Button>
                    <Button variant="ghost" size="sm" onClick={() => setConfirmTarget({ dept: d, action: "delete" })}>
                      <Trash2 className="h-3.5 w-3.5 text-red-600" />
                    </Button>
                  </div>
                )}
              </CardContent>
            </Card>
          ))}
        </div>
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-3">Code</th>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">Head of Dept</th>
                  <th className="px-4 py-3">Students</th>
                  <th className="px-4 py-3">Faculty</th>
                  <th className="px-4 py-3">Courses</th>
                  <th className="px-4 py-3">Status</th>
                  {isAdmin && <th className="px-4 py-3">Actions</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {departments.map((d) => (
                  <tr key={d.id} className="hover:bg-muted/40">
                    <td className="px-4 py-3 font-mono text-xs">{d.code}</td>
                    <td className="px-4 py-3 font-medium">{d.name}</td>
                    <td className="px-4 py-3 text-xs">{d.headOfDepartment || "—"}</td>
                    <td className="px-4 py-3">{d.studentCount}</td>
                    <td className="px-4 py-3">{d.facultyCount}</td>
                    <td className="px-4 py-3">{d.courseCount}</td>
                    <td className="px-4 py-3"><Badge tone={statusTone(d.status)}>{d.status}</Badge></td>
                    {isAdmin && (
                      <td className="px-4 py-3">
                        <div className="flex gap-1">
                          <Button variant="ghost" size="icon" onClick={() => openEdit(d)}>
                            <Edit2 className="h-3.5 w-3.5" />
                          </Button>
                          <Button variant="ghost" size="icon" onClick={() => setConfirmTarget({ dept: d, action: "delete" })}>
                            <Trash2 className="h-3.5 w-3.5 text-red-600" />
                          </Button>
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

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? "Edit Department" : "Add Department"}
      >
        <form onSubmit={form.handleSubmit((v) => saveMutation.mutate(v))} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label>Department Code *</Label>
              <Input {...form.register("code")} placeholder="CSE" />
              {form.formState.errors.code && <p className="mt-1 text-xs text-red-600">{form.formState.errors.code.message}</p>}
            </div>
            <div>
              <Label>Head of Department</Label>
              <Input {...form.register("headOfDepartment")} placeholder="Dr. Rajeshwar Iyer" />
            </div>
          </div>
          <div>
            <Label>Department Name *</Label>
            <Input {...form.register("name")} placeholder="Computer Science and Engineering" />
            {form.formState.errors.name && <p className="mt-1 text-xs text-red-600">{form.formState.errors.name.message}</p>}
          </div>
          <div>
            <Label>Description</Label>
            <Textarea {...form.register("description")} placeholder="Department focus and programs..." />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={saveMutation.isPending}>
              {editing ? "Save Changes" : "Create Department"}
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(confirmTarget)}
        onClose={() => setConfirmTarget(null)}
        isLoading={actionMutation.isPending}
        title={confirmTarget?.action === "delete" ? "Delete Department?" : "Archive Department?"}
        description={
          confirmTarget?.action === "delete"
            ? "Departments with dependent students, faculty, or courses cannot be deleted."
            : `Archive ${confirmTarget?.dept.name}?`
        }
        onConfirm={() => {
          if (confirmTarget) actionMutation.mutate({ id: confirmTarget.dept.id, action: confirmTarget.action });
        }}
      />
    </div>
  );
}
