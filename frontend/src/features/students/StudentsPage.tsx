import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { ColumnDef } from "@tanstack/react-table";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Archive, Download, Edit2, Eye, Plus, RotateCcw, Search, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import { getInitials } from "@/lib/utils";
import type { ApiResponse, Department, PageResponse, Student } from "@/types";
import { DataTable } from "@/components/shared/DataTable";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { ConfirmDialog } from "@/components/ui/ConfirmDialog";
import { Input, Label, Select } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { ErrorState } from "@/components/ui/States";

const studentSchema = z.object({
  name: z.string().min(1, "Student name is required"),
  email: z.string().email("Valid email address is required"),
  rollNumber: z.string().optional(),
  phone: z.string().optional(),
  dateOfBirth: z.string().optional(),
  gender: z.string().optional(),
  departmentId: z.string().optional(),
  program: z.string().optional(),
  semester: z.string().optional(),
  academicYear: z.string().optional(),
  admissionDate: z.string().optional(),
  address: z.string().optional(),
  guardianName: z.string().optional(),
  guardianContact: z.string().optional(),
  enrollmentStatus: z.enum(["ACTIVE", "INACTIVE", "GRADUATED", "ARCHIVED"]).optional(),
});

type StudentFormValues = z.infer<typeof studentSchema>;

export function StudentsPage() {
  const { isAdmin } = useAuth();
  const queryClient = useQueryClient();

  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [departmentId, setDepartmentId] = useState("");
  const [semester, setSemester] = useState("");
  const [status, setStatus] = useState("");
  const [page, setPage] = useState(0);
  const [sortBy, setSortBy] = useState("id");
  const [sortDir, setSortDir] = useState<"asc" | "desc">("desc");
  const [selectedRows, setSelectedRows] = useState<Student[]>([]);

  const [drawerOpen, setDrawerOpen] = useState(false);
  const [editingStudent, setEditingStudent] = useState<Student | null>(null);
  const [confirmTarget, setConfirmTarget] = useState<{ student: Student; action: "archive" | "delete" } | null>(null);

  useEffect(() => {
    const t = setTimeout(() => {
      setSearch(searchInput.trim());
      setPage(0);
    }, 250);
    return () => clearTimeout(t);
  }, [searchInput]);

  const { data: departments = [] } = useQuery({
    queryKey: ["departments"],
    queryFn: async () => {
      const res = await api.get<ApiResponse<Department[]>>("/api/v1/departments");
      return res.data.data;
    },
  });

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["students", { search, departmentId, semester, status, page, sortBy, sortDir }],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Student>>>("/api/v1/students", {
        params: {
          search: search || undefined,
          departmentId: departmentId || undefined,
          semester: semester || undefined,
          status: status || undefined,
          includeArchived: status === "ARCHIVED",
          page,
          size: 10,
          sortBy,
          sortDir,
        },
      });
      return res.data.data;
    },
  });

  const form = useForm<StudentFormValues>({
    resolver: zodResolver(studentSchema),
  });

  const openCreate = () => {
    setEditingStudent(null);
    form.reset({
      name: "",
      email: "",
      rollNumber: "",
      phone: "",
      gender: "Male",
      departmentId: departments[0]?.id ? String(departments[0].id) : "",
      program: "B.Tech",
      semester: "1",
      academicYear: "2026-27",
      enrollmentStatus: "ACTIVE",
    });
    setDrawerOpen(true);
  };

  const openEdit = async (student: Student) => {
    setEditingStudent(student);
    try {
      const res = await api.get<ApiResponse<Student>>(`/api/v1/students/${student.id}`);
      const full = res.data.data;
      form.reset({
        name: full.name || "",
        email: full.email || "",
        rollNumber: full.rollNumber || "",
        phone: full.phone || "",
        dateOfBirth: full.dateOfBirth || "",
        gender: full.gender || "",
        departmentId: full.departmentId ? String(full.departmentId) : "",
        program: full.program || "",
        semester: full.semester ? String(full.semester) : "",
        academicYear: full.academicYear || "",
        admissionDate: full.admissionDate || "",
        address: full.address || "",
        guardianName: full.guardianName || "",
        guardianContact: full.guardianContact || "",
        enrollmentStatus: full.enrollmentStatus || "ACTIVE",
      });
      setDrawerOpen(true);
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const saveMutation = useMutation({
    mutationFn: async (values: StudentFormValues) => {
      const payload = {
        ...values,
        departmentId: values.departmentId ? Number(values.departmentId) : null,
        semester: values.semester ? Number(values.semester) : null,
        dateOfBirth: values.dateOfBirth || null,
        admissionDate: values.admissionDate || null,
      };
      if (editingStudent) {
        return api.put(`/api/v1/students/${editingStudent.id}`, payload);
      }
      return api.post("/api/v1/students", payload);
    },
    onSuccess: () => {
      toast.success(editingStudent ? "Student updated successfully" : "Student created successfully");
      setDrawerOpen(false);
      queryClient.invalidateQueries({ queryKey: ["students"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const actionMutation = useMutation({
    mutationFn: async ({ id, action }: { id: number; action: "archive" | "restore" | "delete" }) => {
      if (action === "archive") return api.patch(`/api/v1/students/${id}/archive`);
      if (action === "restore") return api.patch(`/api/v1/students/${id}/restore`);
      return api.delete(`/api/v1/students/${id}`);
    },
    onSuccess: (_, vars) => {
      toast.success(`Student ${vars.action}d successfully`);
      setConfirmTarget(null);
      queryClient.invalidateQueries({ queryKey: ["students"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const bulkArchive = async () => {
    try {
      await Promise.all(selectedRows.map((s) => api.patch(`/api/v1/students/${s.id}/archive`)));
      toast.success(`Archived ${selectedRows.length} student(s)`);
      setSelectedRows([]);
      queryClient.invalidateQueries({ queryKey: ["students"] });
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const handleExportCsv = async () => {
    try {
      const res = await api.get("/api/v1/students/export", {
        params: {
          search: search || undefined,
          departmentId: departmentId || undefined,
          semester: semester || undefined,
          status: status || undefined,
        },
        responseType: "blob",
      });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement("a");
      a.href = url;
      a.download = "campusflow-students.csv";
      a.click();
      URL.revokeObjectURL(url);
      toast.success("Student directory exported");
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const toggleSort = (field: string) => {
    if (sortBy === field) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortBy(field);
      setSortDir("asc");
    }
  };

  const columns: ColumnDef<Student, unknown>[] = [
    ...(isAdmin
      ? [
          {
            id: "select",
            enableHiding: false,
            header: ({ table }) => (
              <input
                type="checkbox"
                checked={table.getIsAllRowsSelected()}
                onChange={table.getToggleAllRowsSelectedHandler()}
                aria-label="Select all students"
              />
            ),
            cell: ({ row }) => (
              <input
                type="checkbox"
                checked={row.getIsSelected()}
                onChange={row.getToggleSelectedHandler()}
                aria-label={`Select ${row.original.name}`}
              />
            ),
          } as ColumnDef<Student, unknown>,
        ]
      : []),
    {
      id: "name",
      accessorKey: "name",
      header: "Student",
      enableSorting: true,
      cell: ({ row }) => {
        const s = row.original;
        return (
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-xs font-semibold text-indigo-700 dark:bg-indigo-950 dark:text-indigo-300">
              {getInitials(s.name)}
            </div>
            <div>
              <Link to={`/students/${s.id}`} className="font-medium hover:text-indigo-600 hover:underline">
                {s.name}
              </Link>
              <div className="text-xs text-muted-foreground">{s.email}</div>
            </div>
          </div>
        );
      },
    },
    {
      id: "rollNumber",
      accessorKey: "rollNumber",
      header: "Roll Number",
      enableSorting: true,
      cell: ({ row }) => <span className="font-mono text-xs">{row.original.rollNumber || "—"}</span>,
    },
    {
      id: "department",
      header: "Department",
      cell: ({ row }) => row.original.departmentCode || row.original.departmentName || "—",
    },
    {
      id: "semester",
      accessorKey: "semester",
      header: "Semester",
      enableSorting: true,
      cell: ({ row }) => (row.original.semester ? `Sem ${row.original.semester}` : "—"),
    },
    {
      id: "attendance",
      header: "Attendance",
      cell: ({ row }) => {
        const pct = row.original.attendancePercentage;
        if (pct == null) return <span className="text-xs text-muted-foreground">N/A</span>;
        return <Badge tone={pct < 75 ? "danger" : "success"}>{pct}%</Badge>;
      },
    },
    {
      id: "enrollmentStatus",
      accessorKey: "enrollmentStatus",
      header: "Status",
      cell: ({ row }) => (
        <Badge tone={statusTone(row.original.enrollmentStatus)}>{row.original.enrollmentStatus}</Badge>
      ),
    },
    {
      id: "actions",
      enableHiding: false,
      header: "Actions",
      cell: ({ row }) => {
        const s = row.original;
        return (
          <div className="flex items-center gap-1">
            <Link to={`/students/${s.id}`}>
              <Button variant="ghost" size="icon" title="View profile">
                <Eye className="h-3.5 w-3.5" />
              </Button>
            </Link>
            {isAdmin && (
              <>
                <Button variant="ghost" size="icon" title="Edit" onClick={() => openEdit(s)}>
                  <Edit2 className="h-3.5 w-3.5" />
                </Button>
                {s.enrollmentStatus === "ARCHIVED" ? (
                  <Button
                    variant="ghost"
                    size="icon"
                    title="Restore"
                    onClick={() => actionMutation.mutate({ id: s.id, action: "restore" })}
                  >
                    <RotateCcw className="h-3.5 w-3.5 text-emerald-600" />
                  </Button>
                ) : (
                  <Button
                    variant="ghost"
                    size="icon"
                    title="Archive"
                    onClick={() => setConfirmTarget({ student: s, action: "archive" })}
                  >
                    <Archive className="h-3.5 w-3.5 text-amber-600" />
                  </Button>
                )}
                <Button
                  variant="ghost"
                  size="icon"
                  title="Delete"
                  onClick={() => setConfirmTarget({ student: s, action: "delete" })}
                >
                  <Trash2 className="h-3.5 w-3.5 text-red-600" />
                </Button>
              </>
            )}
          </div>
        );
      },
    },
  ];

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Students</h1>
          <p className="text-xs text-muted-foreground">
            Manage enrolled student records, academic details, and attendance standing.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          {selectedRows.length > 0 && isAdmin && (
            <Button variant="outline" size="sm" onClick={bulkArchive}>
              Archive Selected ({selectedRows.length})
            </Button>
          )}
          <Button variant="outline" size="sm" onClick={handleExportCsv}>
            <Download className="h-3.5 w-3.5" />
            Export CSV
          </Button>
          {isAdmin && (
            <Button size="sm" onClick={openCreate}>
              <Plus className="h-3.5 w-3.5" />
              Add Student
            </Button>
          )}
        </div>
      </div>

      {/* Filters Bar */}
      <div className="grid gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder="Search name, email, or roll..."
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            className="pl-9"
          />
        </div>
        <Select
          value={departmentId}
          onChange={(e) => {
            setDepartmentId(e.target.value);
            setPage(0);
          }}
        >
          <option value="">All Departments</option>
          {departments.map((d) => (
            <option key={d.id} value={d.id}>
              {d.code} — {d.name}
            </option>
          ))}
        </Select>
        <Select
          value={semester}
          onChange={(e) => {
            setSemester(e.target.value);
            setPage(0);
          }}
        >
          <option value="">All Semesters</option>
          {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => (
            <option key={s} value={s}>
              Semester {s}
            </option>
          ))}
        </Select>
        <Select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value);
            setPage(0);
          }}
        >
          <option value="">Active & Enrolled</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="INACTIVE">INACTIVE</option>
          <option value="GRADUATED">GRADUATED</option>
          <option value="ARCHIVED">ARCHIVED</option>
        </Select>
      </div>

      {isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : (
        <DataTable
          data={data?.content || []}
          columns={columns}
          isLoading={isLoading}
          page={data?.page || 0}
          totalPages={data?.totalPages || 1}
          totalElements={data?.totalElements || 0}
          onPageChange={setPage}
          sortBy={sortBy}
          sortDir={sortDir}
          onSortChange={toggleSort}
          enableRowSelection={isAdmin}
          onSelectionChange={setSelectedRows}
        />
      )}

      {/* Add / Edit Student Drawer */}
      <Modal
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        title={editingStudent ? "Edit Student" : "Add New Student"}
        description="Complete academic and contact details."
        variant="drawer"
        size="lg"
      >
        <form onSubmit={form.handleSubmit((v) => saveMutation.mutate(v))} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label>Full Name *</Label>
              <Input {...form.register("name")} placeholder="e.g., Aarav Sharma" />
              {form.formState.errors.name && (
                <p className="mt-1 text-xs text-red-600">{form.formState.errors.name.message}</p>
              )}
            </div>
            <div>
              <Label>Email Address *</Label>
              <Input type="email" {...form.register("email")} placeholder="student@example.com" />
              {form.formState.errors.email && (
                <p className="mt-1 text-xs text-red-600">{form.formState.errors.email.message}</p>
              )}
            </div>
            <div>
              <Label>Roll Number</Label>
              <Input {...form.register("rollNumber")} placeholder="CF26CSE001" />
            </div>
            <div>
              <Label>Phone</Label>
              <Input {...form.register("phone")} placeholder="9876543210" />
            </div>
            <div>
              <Label>Department</Label>
              <Select {...form.register("departmentId")}>
                <option value="">Select department</option>
                {departments.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name}
                  </option>
                ))}
              </Select>
            </div>
            <div>
              <Label>Program</Label>
              <Input {...form.register("program")} placeholder="B.Tech CSE" />
            </div>
            <div>
              <Label>Semester</Label>
              <Select {...form.register("semester")}>
                {[1, 2, 3, 4, 5, 6, 7, 8].map((s) => (
                  <option key={s} value={s}>
                    Semester {s}
                  </option>
                ))}
              </Select>
            </div>
            <div>
              <Label>Academic Year</Label>
              <Input {...form.register("academicYear")} placeholder="2026-27" />
            </div>
            <div>
              <Label>Date of Birth</Label>
              <Input type="date" {...form.register("dateOfBirth")} />
            </div>
            <div>
              <Label>Gender</Label>
              <Select {...form.register("gender")}>
                <option value="">Select</option>
                <option value="Male">Male</option>
                <option value="Female">Female</option>
                <option value="Other">Other</option>
              </Select>
            </div>
            <div>
              <Label>Admission Date</Label>
              <Input type="date" {...form.register("admissionDate")} />
            </div>
            <div>
              <Label>Enrollment Status</Label>
              <Select {...form.register("enrollmentStatus")}>
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
                <option value="GRADUATED">GRADUATED</option>
                <option value="ARCHIVED">ARCHIVED</option>
              </Select>
            </div>
            <div>
              <Label>Guardian Name</Label>
              <Input {...form.register("guardianName")} />
            </div>
            <div>
              <Label>Guardian Contact</Label>
              <Input {...form.register("guardianContact")} />
            </div>
          </div>
          <div>
            <Label>Address</Label>
            <Input {...form.register("address")} />
          </div>
          <div className="flex justify-end gap-2 pt-3 border-t border-border">
            <Button type="button" variant="outline" onClick={() => setDrawerOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" isLoading={saveMutation.isPending}>
              {editingStudent ? "Save Changes" : "Create Student"}
            </Button>
          </div>
        </form>
      </Modal>

      <ConfirmDialog
        open={Boolean(confirmTarget)}
        onClose={() => setConfirmTarget(null)}
        isLoading={actionMutation.isPending}
        title={confirmTarget?.action === "delete" ? "Delete Student?" : "Archive Student?"}
        description={
          confirmTarget?.action === "delete"
            ? `Permanently delete ${confirmTarget?.student.name}? Deletion is blocked if enrollments or fee records exist.`
            : `Archive ${confirmTarget?.student.name}? You can restore archived students later.`
        }
        confirmLabel={confirmTarget?.action === "delete" ? "Delete" : "Archive"}
        onConfirm={() => {
          if (confirmTarget) {
            actionMutation.mutate({ id: confirmTarget.student.id, action: confirmTarget.action });
          }
        }}
      />
    </div>
  );
}
