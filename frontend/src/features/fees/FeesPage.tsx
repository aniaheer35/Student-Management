import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { CreditCard, Download, Plus, Printer, Receipt } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import { formatCurrency, formatDate } from "@/lib/utils";
import type { ApiResponse, FeeRecord, FeeStatus, PageResponse, PaymentRecord, Student } from "@/types";
import { Badge, statusTone } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent } from "@/components/ui/Card";
import { Input, Label, Select } from "@/components/ui/Input";
import { Modal } from "@/components/ui/Modal";
import { EmptyState, ErrorState, TableSkeleton } from "@/components/ui/States";

const feeSchema = z.object({
  studentId: z.string().min(1),
  feeCategory: z.enum(["TUITION", "HOSTEL", "EXAMINATION", "LIBRARY", "OTHER"]),
  academicYear: z.string().min(4),
  semester: z.coerce.number().min(1).max(12),
  totalAmount: z.coerce.number().positive(),
  dueDate: z.string().min(4),
  notes: z.string().optional(),
});

const paymentSchema = z.object({
  amount: z.coerce.number().positive(),
  paymentReference: z.string().min(3, "Payment reference is required"),
  paymentMethod: z.string().min(2),
  paymentDate: z.string().optional(),
  notes: z.string().optional(),
});

export function FeesPage() {
  const { isAdmin } = useAuth();
  const queryClient = useQueryClient();
  const [statusFilter, setStatusFilter] = useState<string>("");
  const [createOpen, setCreateOpen] = useState(false);
  const [payTarget, setPayTarget] = useState<FeeRecord | null>(null);
  const [historyTarget, setHistoryTarget] = useState<FeeRecord | null>(null);

  const { data: fees = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ["fees", statusFilter],
    queryFn: async () => {
      const res = await api.get<ApiResponse<FeeRecord[]>>("/api/v1/fees", {
        params: { status: (statusFilter as FeeStatus) || undefined },
      });
      return res.data.data;
    },
  });

  const { data: students = [] } = useQuery({
    queryKey: ["students-select"],
    queryFn: async () =>
      (await api.get<ApiResponse<PageResponse<Student>>>("/api/v1/students", { params: { size: 100 } })).data.data.content,
    enabled: isAdmin,
  });

  const { data: payments = [] } = useQuery({
    queryKey: ["fee-payments", historyTarget?.id],
    queryFn: async () =>
      (await api.get<ApiResponse<PaymentRecord[]>>(`/api/v1/fees/${historyTarget?.id}/payments`)).data.data,
    enabled: Boolean(historyTarget),
  });

  const feeForm = useForm<z.infer<typeof feeSchema>>({
    resolver: zodResolver(feeSchema),
    defaultValues: {
      feeCategory: "TUITION",
      academicYear: "2026-27",
      semester: 5,
      totalAmount: 55000,
      dueDate: new Date().toISOString().slice(0, 10),
    },
  });

  const payForm = useForm<z.infer<typeof paymentSchema>>({
    resolver: zodResolver(paymentSchema),
    defaultValues: {
      paymentMethod: "UPI",
      paymentDate: new Date().toISOString().slice(0, 10),
    },
  });

  const createFeeMutation = useMutation({
    mutationFn: (v: z.infer<typeof feeSchema>) =>
      api.post("/api/v1/fees", { ...v, studentId: Number(v.studentId) }),
    onSuccess: () => {
      toast.success("Fee record assigned");
      setCreateOpen(false);
      queryClient.invalidateQueries({ queryKey: ["fees"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const recordPaymentMutation = useMutation({
    mutationFn: (v: z.infer<typeof paymentSchema>) =>
      api.post(`/api/v1/fees/${payTarget?.id}/payments`, v),
    onSuccess: () => {
      toast.success("Payment recorded");
      setPayTarget(null);
      queryClient.invalidateQueries({ queryKey: ["fees"] });
      queryClient.invalidateQueries({ queryKey: ["fee-payments"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const exportCsv = async () => {
    try {
      const res = await api.get("/api/v1/fees/export", { responseType: "blob" });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement("a");
      a.href = url;
      a.download = "campusflow-fees.csv";
      a.click();
      URL.revokeObjectURL(url);
      toast.success("Fee report exported");
    } catch (err) {
      toast.error(extractApiError(err));
    }
  };

  const totalBilled = fees.reduce((a, f) => a + Number(f.totalAmount), 0);
  const totalPaid = fees.reduce((a, f) => a + Number(f.paidAmount), 0);
  const totalPending = fees.reduce((a, f) => a + Number(f.outstandingBalance), 0);

  return (
    <div className="space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Fee Management</h1>
          <p className="text-xs text-muted-foreground">
            Track academic fee assignments, manual payment receipts, and outstanding balances.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="w-40">
            <option value="">All Statuses</option>
            <option value="UNPAID">UNPAID</option>
            <option value="PARTIALLY_PAID">PARTIALLY_PAID</option>
            <option value="PAID">PAID</option>
            <option value="OVERDUE">OVERDUE</option>
          </Select>
          {isAdmin && (
            <>
              <Button variant="outline" size="sm" onClick={exportCsv}>
                <Download className="h-3.5 w-3.5" /> Export CSV
              </Button>
              <Button
                size="sm"
                onClick={() => {
                  feeForm.setValue("studentId", students[0]?.id ? String(students[0].id) : "");
                  setCreateOpen(true);
                }}
              >
                <Plus className="h-3.5 w-3.5" /> Assign Fee
              </Button>
            </>
          )}
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Total Billed</div><div className="mt-1 text-2xl font-bold">{formatCurrency(totalBilled)}</div></CardContent></Card>
        <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Total Collected</div><div className="mt-1 text-2xl font-bold text-emerald-600">{formatCurrency(totalPaid)}</div></CardContent></Card>
        <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Outstanding Balance</div><div className="mt-1 text-2xl font-bold text-amber-600">{formatCurrency(totalPending)}</div></CardContent></Card>
      </div>

      {isLoading ? (
        <Card><TableSkeleton /></Card>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : fees.length === 0 ? (
        <EmptyState icon={CreditCard} title="No fee records" description="Assigned academic fee records will appear here." />
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  <th className="px-4 py-3">Student</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Term</th>
                  <th className="px-4 py-3">Total</th>
                  <th className="px-4 py-3">Paid</th>
                  <th className="px-4 py-3">Balance</th>
                  <th className="px-4 py-3">Due Date</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {fees.map((f) => (
                  <tr key={f.id} className="hover:bg-muted/40">
                    <td className="px-4 py-3">
                      <div className="font-medium">{f.studentName}</div>
                      <div className="font-mono text-xs text-muted-foreground">{f.studentRollNumber}</div>
                    </td>
                    <td className="px-4 py-3 text-xs font-medium">{f.feeCategory}</td>
                    <td className="px-4 py-3 text-xs">{f.academicYear} • S{f.semester}</td>
                    <td className="px-4 py-3 font-medium">{formatCurrency(f.totalAmount)}</td>
                    <td className="px-4 py-3 text-emerald-600">{formatCurrency(f.paidAmount)}</td>
                    <td className="px-4 py-3 font-semibold">{formatCurrency(f.outstandingBalance)}</td>
                    <td className="px-4 py-3 text-xs">{formatDate(f.dueDate)}</td>
                    <td className="px-4 py-3"><Badge tone={statusTone(f.status)}>{f.status}</Badge></td>
                    <td className="px-4 py-3">
                      <div className="flex gap-1">
                        <Button variant="outline" size="sm" onClick={() => setHistoryTarget(f)}>
                          <Receipt className="h-3.5 w-3.5" /> Receipts
                        </Button>
                        {isAdmin && f.outstandingBalance > 0 && (
                          <Button
                            size="sm"
                            onClick={() => {
                              setPayTarget(f);
                              payForm.reset({
                                amount: f.outstandingBalance,
                                paymentReference: `CF-${Date.now().toString().slice(-6)}`,
                                paymentMethod: "Bank Transfer",
                                paymentDate: new Date().toISOString().slice(0, 10),
                              });
                            }}
                          >
                            Record Pay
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

      <Modal open={createOpen} onClose={() => setCreateOpen(false)} title="Assign Fee Record">
        <form onSubmit={feeForm.handleSubmit((v) => createFeeMutation.mutate(v))} className="space-y-4">
          <div>
            <Label>Student *</Label>
            <Select {...feeForm.register("studentId")}>
              {students.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.rollNumber})</option>)}
            </Select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <Label>Category *</Label>
              <Select {...feeForm.register("feeCategory")}>
                <option value="TUITION">TUITION</option>
                <option value="HOSTEL">HOSTEL</option>
                <option value="EXAMINATION">EXAMINATION</option>
                <option value="LIBRARY">LIBRARY</option>
                <option value="OTHER">OTHER</option>
              </Select>
            </div>
            <div>
              <Label>Amount (INR) *</Label>
              <Input type="number" step="0.01" {...feeForm.register("totalAmount")} />
            </div>
            <div>
              <Label>Semester *</Label>
              <Input type="number" {...feeForm.register("semester")} />
            </div>
            <div>
              <Label>Due Date *</Label>
              <Input type="date" {...feeForm.register("dueDate")} />
            </div>
          </div>
          <div>
            <Label>Academic Year *</Label>
            <Input {...feeForm.register("academicYear")} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setCreateOpen(false)}>Cancel</Button>
            <Button type="submit" isLoading={createFeeMutation.isPending}>Assign Fee</Button>
          </div>
        </form>
      </Modal>

      <Modal open={Boolean(payTarget)} onClose={() => setPayTarget(null)} title={`Record Payment — ${payTarget?.studentName}`}>
        <form onSubmit={payForm.handleSubmit((v) => recordPaymentMutation.mutate(v))} className="space-y-4">
          <div className="rounded-lg bg-muted/60 p-3 text-xs">
            Outstanding Balance: <strong>{formatCurrency(payTarget?.outstandingBalance)}</strong>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <Label>Amount *</Label>
              <Input type="number" step="0.01" {...payForm.register("amount")} />
            </div>
            <div>
              <Label>Method *</Label>
              <Select {...payForm.register("paymentMethod")}>
                <option value="UPI">UPI</option>
                <option value="Bank Transfer">Bank Transfer</option>
                <option value="Demand Draft">Demand Draft</option>
                <option value="Cash">Cash</option>
              </Select>
            </div>
            <div>
              <Label>Reference ID *</Label>
              <Input {...payForm.register("paymentReference")} />
            </div>
            <div>
              <Label>Payment Date</Label>
              <Input type="date" {...payForm.register("paymentDate")} />
            </div>
          </div>
          <div>
            <Label>Notes</Label>
            <Input {...payForm.register("notes")} />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setPayTarget(null)}>Cancel</Button>
            <Button type="submit" isLoading={recordPaymentMutation.isPending}>Save Payment</Button>
          </div>
        </form>
      </Modal>

      <Modal
        open={Boolean(historyTarget)}
        onClose={() => setHistoryTarget(null)}
        title={`Payment Receipts — ${historyTarget?.studentName}`}
        description={`${historyTarget?.feeCategory} • Total ${formatCurrency(historyTarget?.totalAmount)}`}
        variant="drawer"
      >
        <div className="space-y-4">
          <div className="flex justify-end no-print">
            <Button variant="outline" size="sm" onClick={() => window.print()}>
              <Printer className="h-3.5 w-3.5" /> Print Receipt
            </Button>
          </div>
          {payments.length === 0 ? (
            <EmptyState title="No payments recorded" description="Manual payments recorded for this fee appear here." />
          ) : (
            <div className="divide-y divide-border">
              {payments.map((p) => (
                <div key={p.id} className="py-3 text-sm space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="font-mono text-xs font-semibold">{p.paymentReference}</span>
                    <span className="font-bold text-emerald-600">{formatCurrency(p.amount)}</span>
                  </div>
                  <div className="text-xs text-muted-foreground">
                    {p.paymentMethod} • {formatDate(p.paymentDate)} • Recorded by {p.recordedByUsername}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </Modal>
    </div>
  );
}
