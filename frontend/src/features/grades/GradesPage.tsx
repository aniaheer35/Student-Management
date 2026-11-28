import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Award, Printer } from "lucide-react";
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import { formatDate } from "@/lib/utils";
import type { ApiResponse, Examination, Grade } from "@/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/Card";
import { Select } from "@/components/ui/Input";
import { EmptyState, ErrorState, TableSkeleton } from "@/components/ui/States";

export function GradesPage() {
  const { user, isStudent } = useAuth();
  const [selectedExamId, setSelectedExamId] = useState("");

  const { data: exams = [] } = useQuery({
    queryKey: ["examinations"],
    queryFn: async () => (await api.get<ApiResponse<Examination[]>>("/api/v1/examinations")).data.data,
    enabled: !isStudent,
  });

  useEffect(() => {
    if (!isStudent && !selectedExamId && exams.length > 0) {
      setSelectedExamId(String(exams[0].id));
    }
  }, [exams, selectedExamId, isStudent]);

  const { data: grades = [], isLoading, isError, error, refetch } = useQuery({
    queryKey: ["grades-view", isStudent ? user?.studentId : selectedExamId],
    queryFn: async () => {
      if (isStudent && user?.studentId) {
        return (await api.get<ApiResponse<Grade[]>>(`/api/v1/grades/student/${user.studentId}`)).data.data;
      }
      return (await api.get<ApiResponse<Grade[]>>(`/api/v1/examinations/${selectedExamId}/grades`)).data.data;
    },
    enabled: isStudent ? Boolean(user?.studentId) : Boolean(selectedExamId),
  });

  const avgPct = grades.length
    ? Math.round((grades.reduce((acc, g) => acc + Number(g.percentage), 0) / grades.length) * 10) / 10
    : 0;
  const highest = grades.length ? Math.max(...grades.map((g) => Number(g.marksObtained))) : 0;
  const passPct = grades.length
    ? Math.round((grades.filter((g) => g.passed).length / grades.length) * 1000) / 10
    : 0;

  const distBuckets = ["A+", "A", "B+", "B", "C", "D", "F"].map((grade) => ({
    grade,
    count: grades.filter((g) => g.letterGrade === grade).length,
  }));

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-bold tracking-tight">Grades & Results</h1>
          <p className="text-xs text-muted-foreground">
            {isStudent ? "Published academic marks and performance summary." : "Course-wise examination results and grade distribution."}
          </p>
        </div>
        <div className="flex items-center gap-2 no-print">
          {!isStudent && exams.length > 0 && (
            <Select value={selectedExamId} onChange={(e) => setSelectedExamId(e.target.value)} className="w-72">
              {exams.map((ex) => (
                <option key={ex.id} value={ex.id}>
                  {ex.courseCode} — {ex.name}
                </option>
              ))}
            </Select>
          )}
          <Button variant="outline" size="sm" onClick={() => window.print()}>
            <Printer className="h-3.5 w-3.5" /> Print Report
          </Button>
        </div>
      </div>

      {grades.length > 0 && (
        <div className="grid gap-4 sm:grid-cols-3">
          <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Average Percentage</div><div className="mt-1 text-2xl font-bold">{avgPct}%</div></CardContent></Card>
          <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Highest Marks</div><div className="mt-1 text-2xl font-bold">{highest}</div></CardContent></Card>
          <Card><CardContent className="p-4"><div className="text-xs text-muted-foreground">Pass Rate</div><div className="mt-1 text-2xl font-bold text-emerald-600">{passPct}%</div></CardContent></Card>
        </div>
      )}

      {grades.length > 0 && (
        <Card>
          <CardHeader>
            <CardTitle>Grade Distribution</CardTitle>
            <CardDescription>Configurable percentage grading policy (A+ ≥90, A ≥80, B+ ≥70, B ≥60, C ≥50, D ≥40, F &lt;40)</CardDescription>
          </CardHeader>
          <CardContent className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={distBuckets}>
                <CartesianGrid strokeDasharray="3 3" stroke="var(--border-color)" />
                <XAxis dataKey="grade" tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} stroke="var(--text-secondary)" />
                <Tooltip />
                <Bar dataKey="count" name="Count" fill="#4F46E5" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>
      )}

      {isLoading ? (
        <Card><TableSkeleton /></Card>
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : grades.length === 0 ? (
        <EmptyState icon={Award} title="No grades published" description="Grades appear once faculty publish examination results." />
      ) : (
        <Card>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-border bg-muted/50 text-xs text-muted-foreground">
                <tr>
                  {!isStudent && <th className="px-4 py-3">Student</th>}
                  <th className="px-4 py-3">Course</th>
                  <th className="px-4 py-3">Examination</th>
                  <th className="px-4 py-3">Date</th>
                  <th className="px-4 py-3">Marks</th>
                  <th className="px-4 py-3">%</th>
                  <th className="px-4 py-3">Grade</th>
                  <th className="px-4 py-3">Result</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {grades.map((g) => (
                  <tr key={g.id} className="hover:bg-muted/40">
                    {!isStudent && (
                      <td className="px-4 py-3">
                        <div className="font-medium">{g.studentName}</div>
                        <div className="font-mono text-xs text-muted-foreground">{g.studentRollNumber}</div>
                      </td>
                    )}
                    <td className="px-4 py-3 text-xs">{g.courseCode} — {g.courseName}</td>
                    <td className="px-4 py-3 text-xs">{g.examinationName}</td>
                    <td className="px-4 py-3 text-xs">{formatDate(g.examDate)}</td>
                    <td className="px-4 py-3 font-medium">{g.marksObtained} / {g.maxMarks}</td>
                    <td className="px-4 py-3">{g.percentage}%</td>
                    <td className="px-4 py-3"><Badge tone="primary">{g.letterGrade}</Badge></td>
                    <td className="px-4 py-3">
                      <Badge tone={g.passed ? "success" : "danger"}>{g.passed ? "PASS" : "FAIL"}</Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}
    </div>
  );
}
