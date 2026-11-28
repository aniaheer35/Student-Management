import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Archive, Megaphone, Plus, Search, Send } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import { formatDate } from "@/lib/utils";
import type { Announcement, ApiResponse } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/Card";
import { Input, Label, Select, Textarea } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/States";

const annSchema = z.object({
  title: z.string().min(3, "Title is required"),
  description: z.string().min(5, "Description is required"),
  category: z.enum(["ACADEMIC", "EXAMINATION", "ADMINISTRATIVE", "EVENTS", "GENERAL"]),
  priority: z.enum(["LOW", "NORMAL", "HIGH", "URGENT"]),
  targetAudience: z.enum(["ALL", "STUDENTS", "FACULTY", "DEPARTMENT"]),
  status: z.enum(["DRAFT", "PUBLISHED", "ARCHIVED"]),
  expiryDate: z.string().optional(),
});

export function AnnouncementsPage() {
  const { isAdmin, isFaculty } = useAuth();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [modalOpen, setModalOpen] = useState(false);

  const { data: announcements = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ["announcements", search],
    queryFn: async () =>
      (await api.get<ApiResponse<Announcement[]>>("/api/v1/announcements", { params: { search: search || undefined } })).data.data,
  });

  const form = useForm<z.infer<typeof annSchema>>({
    resolver: zodResolver(annSchema),
    defaultValues: {
      category: "ACADEMIC",
      priority: "NORMAL",
      targetAudience: "ALL",
      status: "PUBLISHED",
    },
  });

  const createMutation = useMutation({
    mutationFn: (v: z.infer<typeof annSchema>) =>
      api.post("/api/v1/announcements", { ...v, expiryDate: v.expiryDate || null }),
    onSuccess: () => {
      toast.success("Announcement saved");
      setModalOpen(false);
      form.reset();
      queryClient.invalidateQueries({ queryKey: ["announcements"] });
      queryClient.invalidateQueries({ queryKey: ["notifications"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const actionMutation = useMutation({
    mutationFn: ({ id, action }: { id: number; action: "publish" | "archive" }) =>
      api.patch(`/api/v1/announcements/${id}/${action}`),
    onSuccess: () => {
      toast.success("Announcement updated");
      queryClient.invalidateQueries({ queryKey: ["announcements"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Announcements</h1>
          <p className="text-xs text-muted-foreground">Institutional circulars, exam notices, and campus updates.</p>
        </div>
        <div className="flex gap-2">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
            <Input placeholder="Search notices..." value={search} onChange={(e) => setSearch(e.target.value)} className="w-56 pl-9" />
          </div>
          {(isAdmin || isFaculty) && (
            <Button size="sm" onClick={() => setModalOpen(true)}>
              <Plus className="h-3.5 w-3.5" /> New Notice
            </Button>
          )}
        </div>
      </div>

      {isLoading ? (
        <div className="space-y-3">{Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-28 w-full" />)}</div>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : announcements.length === 0 ? (
        <EmptyState icon={Megaphone} title="No announcements" description="Announcements matching your search will appear here." />
      ) : (
        <div className="space-y-3">
          {announcements.map((a) => (
            <Card key={a.id}>
              <CardHeader className="pb-2">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <CardTitle>{a.title}</CardTitle>
                      <Badge tone="primary">{a.category}</Badge>
                      <Badge tone={statusTone(a.priority)}>{a.priority}</Badge>
                      <Badge tone={statusTone(a.status)}>{a.status}</Badge>
                    </div>
                    <p className="mt-1 text-[11px] text-muted-foreground">
                      Audience: {a.targetAudience} • By {a.createdByName} • Published {formatDate(a.publishDate || a.createdAt)}
                    </p>
                  </div>
                  {(isAdmin || isFaculty) && (
                    <div className="flex gap-1">
                      {a.status === "DRAFT" && (
                        <Button size="sm" variant="outline" onClick={() => actionMutation.mutate({ id: a.id, action: "publish" })}>
                          <Send className="h-3.5 w-3.5" /> Publish
                        </Button>
                      )}
                      {a.status !== "ARCHIVED" && (
                        <Button size="sm" variant="ghost" onClick={() => actionMutation.mutate({ id: a.id, action: "archive" })}>
                          <Archive className="h-3.5 w-3.5" />
                        </Button>
                      )}
                    </div>
                  )}
                </div>
              </CardHeader>
              <CardContent>
                <p className="text-sm text-foreground/90 whitespace-pre-line">{a.description}</p>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Modal open={modalOpen} onClose={() => setModalOpen(false)} title="Create Announcement" size="lg">
        <form onSubmit={form.handleSubmit((v) => createMutation.mutate(v))} className="space-y-4">
          <div>
            <Label>Title *</Label>
            <Input {...form.register("title")} placeholder="Notice title" />
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <Label>Category *</Label>
              <Select {...form.register("category")}>
                <option value="ACADEMIC">ACADEMIC</option>
                <option value="EXAMINATION">EXAMINATION</option>
                <option value="ADMINISTRATIVE">ADMINISTRATIVE</option>
                <option value="EVENTS">EVENTS</option>
                <option value="GENERAL">GENERAL</option>
              </Select>
            </div>
            <div>
              <Label>Priority</Label>
              <Select {...form.register("priority")}>
                <option value="LOW">LOW</option>
                <option value="NORMAL">NORMAL</option>
                <option value="HIGH">HIGH</option>
                <option value="URGENT">URGENT</option>
              </Select>
            </div>
            <div>
              <Label>Audience</Label>
              <Select {...form.register("targetAudience")}>
                <option value="ALL">ALL</option>
                <option value="STUDENTS">STUDENTS</option>
                <option value="FACULTY">FACULTY</option>
              </Select>
            </div>
            <div>
              <Label>Status</Label>
              <Select {...form.register("status")}>
                <option value="PUBLISHED">PUBLISHED</option>
                <option value="DRAFT">DRAFT</option>
              </Select>
            </div>
          </div>
          <div>
            <Label>Description *</Label>
            <Textarea {...form.register("description")} rows={4} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setModalOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={createMutation.isPending}>Save Announcement</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
