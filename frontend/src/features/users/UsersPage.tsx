import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { KeyRound, Plus, Search, Shield, UserCog } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { formatDate } from "@/lib/utils";
import type { ApiResponse, Faculty, PageResponse, RoleName, Student, UserProfile } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Input, Label, Select } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, TableSkeleton } from "@/components/ui/States";

const createSchema = z.object({
  username: z.string().min(3),
  email: z.string().email(),
  fullName: z.string().min(2),
  password: z.string().min(8, "Password must be at least 8 characters"),
  role: z.enum(["ROLE_ADMIN", "ROLE_FACULTY", "ROLE_STUDENT"]),
  studentId: z.string().optional(),
  facultyId: z.string().optional(),
});

export function UsersPage() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [roleFilter, setRoleFilter] = useState("");
  const [page, setPage] = useState(0);
  const [createOpen, setCreateOpen] = useState(false);
  const [resetTarget, setResetTarget] = useState<UserProfile | null>(null);
  const [newPassword, setNewPassword] = useState("");

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ["users", { search, roleFilter, page }],
    queryFn: async () =>
      (
        await api.get<ApiResponse<PageResponse<UserProfile>>>("/api/v1/users", {
          params: { search: search || undefined, role: roleFilter || undefined, page, size: 15 },
        })
      ).data.data,
  });

  const { data: students = [] } = useQuery({
    queryKey: ["students-select"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<Student>>>("/api/v1/students", { params: { size: 100 } })).data.data.content,
  });

  const { data: faculty = [] } = useQuery({
    queryKey: ["faculty-all"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<Faculty>>>("/api/v1/faculty", { params: { size: 100 } })).data.data.content,
  });

  const form = useForm<z.infer<typeof createSchema>>({
    resolver: zodResolver(createSchema),
    defaultValues: { role: "ROLE_STUDENT" },
  });
  const selectedRole = form.watch("role");

  const createMutation = useMutation({
    mutationFn: (v: z.infer<typeof createSchema>) =>
      api.post("/api/v1/users", {
        ...v,
        studentId: v.role === "ROLE_STUDENT" && v.studentId ? Number(v.studentId) : null,
        facultyId: v.role === "ROLE_FACULTY" && v.facultyId ? Number(v.facultyId) : null,
      }),
    onSuccess: () => {
      toast.success("User account created");
      setCreateOpen(false);
      form.reset({ role: "ROLE_STUDENT" });
      queryClient.invalidateQueries({ queryKey: ["users"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const toggleActiveMutation = useMutation({
    mutationFn: (u: UserProfile) =>
      api.put(`/api/v1/users/${u.id}`, {
        email: u.email,
        fullName: u.fullName,
        role: (u.roles[0] || "ROLE_STUDENT") as RoleName,
        active: !u.active,
      }),
    onSuccess: () => {
      toast.success("User status updated");
      queryClient.invalidateQueries({ queryKey: ["users"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const resetPwdMutation = useMutation({
    mutationFn: () => api.patch(`/api/v1/users/${resetTarget?.id}/reset-password`, { newPassword }),
    onSuccess: () => {
      toast.success("Password reset successfully");
      setResetTarget(null);
      setNewPassword("");
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const users = data?.content || [];

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">User Management</h1>
          <p className="text-xs text-muted-foreground">Manage system accounts, role assignments, and account status.</p>
        </div>
        <Button size="sm" onClick={() => setCreateOpen(true)}>
          <Plus className="h-3.5 w-3.5" /> Create User
        </Button>
      </div>

      <div className="grid gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-2">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
          <Input placeholder="Search username, name, email..." value={search} onChange={(e) => setSearch(e.target.value)} className="pl-9" />
        </div>
        <Select value={roleFilter} onChange={(e) => { setRoleFilter(e.target.value); setPage(0); }}>
          <option value="">All Roles</option>
          <option value="ROLE_ADMIN">Administrator</option>
          <option value="ROLE_FACULTY">Faculty</option>
          <option value="ROLE_STUDENT">Student</option>
        </Select>
      </div>

      {isLoading ? (
        <Card><TableSkeleton /></Card>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : users.length === 0 ? (
        <EmptyState icon={UserCog} title="No users found" description="Create user accounts to grant portal access." />
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-3">User</th>
                  <th className="px-4 py-3">Username</th>
                  <th className="px-4 py-3">Role</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Created</th>
                  <th className="px-4 py-3">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {users.map((u) => (
                  <tr key={u.id} className="hover:bg-muted/40">
                    <td className="px-4 py-3">
                      <div className="font-medium">{u.fullName}</div>
                      <div className="text-xs text-muted-foreground">{u.email}</div>
                    </td>
                    <td className="px-4 py-3 font-mono text-xs">{u.username}</td>
                    <td className="px-4 py-3">
                      <Badge tone="primary">
                        <Shield className="h-3 w-3" /> {u.roles[0]?.replace("ROLE_", "")}
                      </Badge>
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone={statusTone(u.active ? "ACTIVE" : "INACTIVE")}>
                        {u.active ? "Active" : "Inactive"}
                      </Badge>
                    </td>
                    <td className="px-4 py-3 text-xs">{formatDate(u.createdAt)}</td>
                    <td className="px-4 py-3">
                      <div className="flex gap-1.5">
                        <Button variant="outline" size="sm" onClick={() => toggleActiveMutation.mutate(u)}>
                          {u.active ? "Deactivate" : "Activate"}
                        </Button>
                        <Button variant="ghost" size="sm" onClick={() => setResetTarget(u)} title="Reset password">
                          <KeyRound className="h-3.5 w-3.5" />
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Create User Account">
        <form onSubmit={form.handleSubmit((v) => createMutation.mutate(v))} className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            <div><Label>Username *</Label><Input {...form.register("username")} /></div>
            <div><Label>Full Name *</Label><Input {...form.register("fullName")} /></div>
            <div><Label>Email *</Label><Input type="email" {...form.register("email")} /></div>
            <div><Label>Initial Password *</Label><Input type="password" {...form.register("password")} /></div>
          </div>
          <div>
            <Label>Role *</Label>
            <Select {...form.register("role")}>
              <option value="ROLE_STUDENT">Student</option>
              <option value="ROLE_FACULTY">Faculty</option>
              <option value="ROLE_ADMIN">Administrator</option>
            </Select>
          </div>
          {selectedRole === "ROLE_STUDENT" && (
            <div>
              <Label>Associate Student Record</Label>
              <Select {...form.register("studentId")}>
                <option value="">None</option>
                {students.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.rollNumber})</option>)}
              </Select>
            </div>
          )}
          {selectedRole === "ROLE_FACULTY" && (
            <div>
              <Label>Associate Faculty Record</Label>
              <Select {...form.register("facultyId")}>
                <option value="">None</option>
                {faculty.map((f) => <option key={f.id} value={f.id}>{f.fullName} ({f.employeeCode})</option>)}
              </Select>
            </div>
          )}
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={createMutation.isPending}>Create User</Button>
          </div>
        </form>
      </Modal>

      <Modal open={Boolean(resetTarget)} onClose={() => setResetTarget(null)} title={`Reset Password — ${resetTarget?.username}`} size="sm">
        <div className="space-y-4">
          <div>
            <Label>New Password (min 8 chars)</Label>
            <Input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setResetTarget(null)}>Cancel</Button>
            <Button onClick={() => resetPwdMutation.mutate()} isLoading={resetPwdMutation.isPending}>
              Reset Password
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
