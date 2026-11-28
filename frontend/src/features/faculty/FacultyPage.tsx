import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { ColumnDef } from "@tanstack/react-table";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Archive, Edit2, Eye, Plus, RotateCcw, Search } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import type { ApiResponse, Department, Faculty, PageResponse } from "@/types";
import { DataTable } from "@/components/shared/DataTable";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Input, Label, Select } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { ErrorState } from "@/components/ui/States";

const facultySchema = z.object({
  employeeCode: z.string().min(2, "Employee code is required"),
  fullName: z.string().min(2, "Full name is required"),
  email: z.string().email("Valid email is required"),
  phone: z.string().optional(),
  departmentId: z.string().min(1, "Department is required"),
  designation: z.string().min(2, "Designation is required"),
  specialization: z.string().optional(),
  joiningDate: z.string().optional(),
  employmentStatus: z.enum(["ACTIVE", "ON_LEAVE", "ARCHIVED"]).optional(),
});

type FacultyForm = z.infer<typeof facultySchema>;

export function FacultyPage() {
  const { isAdmin } = useAuth();
  const queryClient = useQueryClient();
  const [searchInput, setSearchInput] = useState("");
  const [search, setSearch] = useState("");
  const [departmentId, setDepartmentId] = useState("");
  const [includeArchived, setIncludeArchived] = useState(false);
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Faculty | null>(null);

  useEffect(() => {
    const t = setTimeout(() => {
      setSearch(searchInput.trim());
      setPage(0);
    }, 250);
    return () => clearTimeout(t);
  }, [searchInput]);

  const { data: departments = [] } = useQuery({
    queryKey: ["departments"],
    queryFn: async () => (await api.get<ApiResponse<Department[]>>("/api/v1/departments")).data.data,
  });

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["faculty", { search, departmentId, includeArchived, page }],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<Faculty>>>("/api/v1/faculty", {
        params: {
          search: search || undefined,
          departmentId: departmentId || undefined,
          includeArchived,
          page,
          size: 12,
        },
      });
      return res.data.data;
    },
  });

  const form = useForm<FacultyForm>({ resolver: zodResolver(facultySchema) });

  const openCreate = () => {
    setEditing(null);
    form.reset({
      employeeCode: "",
      fullName: "",
      email: "",
      phone: "",
      departmentId: departments[0]?.id ? String(departments[0].id) : "",
      designation: "Assistant Professor",
      specialization: "",
      employmentStatus: "ACTIVE",
    });
    setModalOpen(true);
  };

  const openEdit = (f: Faculty) => {
    setEditing(f);
    form.reset({
      employeeCode: f.employeeCode,
      fullName: f.fullName,
      email: f.email,
      phone: f.phone || "",
      departmentId: String(f.departmentId),
      designation: f.designation,
      specialization: f.specialization || "",
      joiningDate: f.joiningDate || "",
      employmentStatus: f.employmentStatus,
    });
    setModalOpen(true);
  };

  const saveMutation = useMutation({
    mutationFn: (values: FacultyForm) => {
      const payload = {
        ...values,
        departmentId: Number(values.departmentId),
        joiningDate: values.joiningDate || null,
      };
      return editing ? api.put(`/api/v1/faculty/${editing.id}`, payload) : api.post("/api/v1/faculty", payload);
    },
    onSuccess: () => {
      toast.success(editing ? "Faculty updated" : "Faculty member added");
      setModalOpen(false);
      queryClient.invalidateQueries({ queryKey: ["faculty"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const toggleArchive = useMutation({
    mutationFn: ({ id, restore }: { id: number; restore: boolean }) =>
      api.patch(`/api/v1/faculty/${id}/${restore ? "restore" : "archive"}`),
    onSuccess: (_, vars) => {
      toast.success(vars.restore ? "Faculty restored" : "Faculty archived");
      queryClient.invalidateQueries({ queryKey: ["faculty"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const columns: ColumnDef<Faculty, unknown>[] = [
    {
      id: "fullName",
      header: "Faculty Member",
      cell: ({ row }) => (
        <div>
          <Link to={`/faculty/${row.original.id}`} className="font-medium hover:text-indigo-600 hover:underline">
            {row.original.fullName}
          </Link>
          <div className="text-xs text-muted-foreground">{row.original.email}</div>
        </div>
      ),
    },
    {
      id: "employeeCode",
      header: "Employee Code",
      cell: ({ row }) => <span className="font-mono text-xs">{row.original.employeeCode}</span>,
    },
    { id: "department", header: "Department", cell: ({ row }) => row.original.departmentCode },
    { id: "designation", header: "Designation", cell: ({ row }) => row.original.designation },
    { id: "courses", header: "Courses", cell: ({ row }) => row.original.assignedCoursesCount },
    {
      id: "status",
      header: "Status",
      cell: ({ row }) => <Badge tone={statusTone(row.original.employmentStatus)}>{row.original.employmentStatus}</Badge>,
    },
    {
      id: "actions",
      enableHiding: false,
      header: "Actions",
      cell: ({ row }) => (
        <div className="flex gap-1">
          <Link to={`/faculty/${row.original.id}`}>
            <Button variant="ghost" size="icon" title="Profile"><Eye className="h-3.5 w-3.5" /></Button>
          </Link>
          {isAdmin && (
            <>
              <Button variant="ghost" size="icon" onClick={() => openEdit(row.original)}>
                <Edit2 className="h-3.5 w-3.5" />
              </Button>
              <Button
                variant="ghost"
                size="icon"
                onClick={() =>
                  toggleArchive.mutate({
                    id: row.original.id,
                    restore: row.original.employmentStatus === "ARCHIVED",
                  })
                }
              >
                {row.original.employmentStatus === "ARCHIVED" ? (
                  <RotateCcw className="h-3.5 w-3.5 text-emerald-600" />
                ) : (
                  <Archive className="h-3.5 w-3.5 text-amber-600" />
                )}
              </Button>
            </>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Faculty</h1>
          <p className="text-xs text-muted-foreground">Faculty directory, specializations, and assigned courses.</p>
        </div>
        {isAdmin && (
          <Button size="sm" onClick={openCreate}>
            <Plus className="h-3.5 w-3.5" /> Add Faculty
          </Button>
        )}
      </div>

      <div className="grid gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-3">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder="Search name, code, specialization..."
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
        <label className="flex items-center gap-2 text-xs text-muted-foreground px-2">
          <input
            type="checkbox"
            checked={includeArchived}
            onChange={(e) => setIncludeArchived(e.target.checked)}
          />
          Show archived faculty
        </label>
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
        />
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title={editing ? "Edit Faculty" : "Add Faculty"} size="lg">
        <form onSubmit={form.handleSubmit((v) => saveMutation.mutate(v))} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label>Employee Code *</Label>
              <Input {...form.register("employeeCode")} placeholder="FAC-115" />
            </div>
            <div>
              <Label>Full Name *</Label>
              <Input {...form.register("fullName")} placeholder="Dr. Kavita Menon" />
            </div>
            <div>
              <Label>Email *</Label>
              <Input type="email" {...form.register("email")} />
            </div>
            <div>
              <Label>Phone</Label>
              <Input {...form.register("phone")} />
            </div>
            <div>
              <Label>Department *</Label>
              <Select {...form.register("departmentId")}>
                {departments.map((d) => (
                  <option key={d.id} value={d.id}>{d.name}</option>
                ))}
              </Select>
            </div>
            <div>
              <Label>Designation *</Label>
              <Input {...form.register("designation")} placeholder="Associate Professor" />
            </div>
            <div>
              <Label>Specialization</Label>
              <Input {...form.register("specialization")} placeholder="Distributed Systems" />
            </div>
            <div>
              <Label>Joining Date</Label>
              <Input type="date" {...form.register("joiningDate")} />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={saveMutation.isPending}>
              {editing ? "Save Changes" : "Add Faculty"}
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
