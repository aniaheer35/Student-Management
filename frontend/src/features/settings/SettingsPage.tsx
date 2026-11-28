import { useEffect, useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Lock, Moon, Save, Settings as SettingsIcon, Sun, User } from "lucide-react";
import { toast } from "sonner";
import { api, extractApiError } from "@/services/api";
import { useAuth } from "@/contexts/AuthContext";
import { useTheme } from "@/contexts/ThemeContext";
import type { ApiResponse } from "@/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/Card";
import { Input, Label } from "@/components/ui/Input";

const passwordSchema = z.object({
  currentPassword: z.string().min(1, "Current password is required"),
  newPassword: z.string().min(8, "New password must be at least 8 characters"),
});

export function SettingsPage() {
  const { user, isAdmin } = useAuth();
  const { theme, setTheme } = useTheme();
  const queryClient = useQueryClient();

  const [institutionName, setInstitutionName] = useState("");
  const [academicYear, setAcademicYear] = useState("");
  const [attendanceThreshold, setAttendanceThreshold] = useState("75");
  const [passPercentage, setPassPercentage] = useState("40");

  const { data: settings } = useQuery({
    queryKey: ["settings"],
    queryFn: async () => (await api.get<ApiResponse<Record<string, string>>>("/api/v1/settings")).data.data,
  });

  useEffect(() => {
    if (settings) {
      setInstitutionName(settings["institution.name"] || "");
      setAcademicYear(settings["academic.current_year"] || "");
      setAttendanceThreshold(settings["attendance.min_threshold"] || "75");
      setPassPercentage(settings["grading.pass_percentage"] || "40");
    }
  }, [settings]);

  const pwdForm = useForm<z.infer<typeof passwordSchema>>({
    resolver: zodResolver(passwordSchema),
  });

  const changePwdMutation = useMutation({
    mutationFn: (v: z.infer<typeof passwordSchema>) => api.post("/api/v1/auth/change-password", v),
    onSuccess: () => {
      toast.success("Password updated successfully");
      pwdForm.reset();
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  const saveSettingsMutation = useMutation({
    mutationFn: () =>
      api.put("/api/v1/settings", {
        "institution.name": institutionName,
        "academic.current_year": academicYear,
        "attendance.min_threshold": attendanceThreshold,
        "grading.pass_percentage": passPercentage,
      }),
    onSuccess: () => {
      toast.success("Institutional settings saved");
      queryClient.invalidateQueries({ queryKey: ["settings"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
    onError: (err) => toast.error(extractApiError(err)),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold tracking-tight">Settings</h1>
        <p className="text-xs text-muted-foreground">Account preferences, security, appearance, and academic configuration.</p>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        {/* Profile */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><User className="h-4 w-4" /> Profile Information</CardTitle>
            <CardDescription>Signed-in institutional identity</CardDescription>
          </CardHeader>
          <CardContent className="space-y-3 text-sm">
            <div><span className="text-xs text-muted-foreground">Full Name</span><div className="font-medium">{user?.fullName}</div></div>
            <div><span className="text-xs text-muted-foreground">Username</span><div className="font-mono text-xs">{user?.username}</div></div>
            <div><span className="text-xs text-muted-foreground">Email</span><div>{user?.email}</div></div>
            <div>
              <span className="text-xs text-muted-foreground">Roles</span>
              <div className="mt-1 flex gap-1.5">{user?.roles.map((r) => <Badge key={r} tone="primary">{r}</Badge>)}</div>
            </div>
          </CardContent>
        </Card>

        {/* Appearance */}
        <Card>
          <CardHeader>
            <CardTitle>Appearance</CardTitle>
            <CardDescription>Choose your preferred dashboard theme</CardDescription>
          </CardHeader>
          <CardContent className="grid grid-cols-2 gap-3">
            <button
              type="button"
              onClick={() => setTheme("light")}
              className={`flex flex-col items-center gap-2 rounded-xl border p-4 text-xs font-medium transition-colors ${
                theme === "light" ? "border-indigo-600 bg-indigo-50/50 text-indigo-700" : "border-border hover:bg-muted"
              }`}
            >
              <Sun className="h-5 w-5" />
              Light Mode
            </button>
            <button
              type="button"
              onClick={() => setTheme("dark")}
              className={`flex flex-col items-center gap-2 rounded-xl border p-4 text-xs font-medium transition-colors ${
                theme === "dark" ? "border-indigo-500 bg-indigo-950/40 text-indigo-300" : "border-border hover:bg-muted"
              }`}
            >
              <Moon className="h-5 w-5" />
              Dark Mode
            </button>
          </CardContent>
        </Card>

        {/* Change Password */}
        <Card>
          <CardHeader>
            <CardTitle className="flex items-center gap-2"><Lock className="h-4 w-4" /> Change Password</CardTitle>
            <CardDescription>Update your account password securely</CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={pwdForm.handleSubmit((v) => changePwdMutation.mutate(v))} className="space-y-3">
              <div>
                <Label>Current Password</Label>
                <Input type="password" {...pwdForm.register("currentPassword")} />
              </div>
              <div>
                <Label>New Password</Label>
                <Input type="password" {...pwdForm.register("newPassword")} />
                {pwdForm.formState.errors.newPassword && (
                  <p className="mt-1 text-xs text-red-600">{pwdForm.formState.errors.newPassword.message}</p>
                )}
              </div>
              <Button type="submit" size="sm" isLoading={changePwdMutation.isPending}>
                Update Password
              </Button>
            </form>
          </CardContent>
        </Card>

        {/* Institution Settings (Admin) */}
        {isAdmin && (
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2"><SettingsIcon className="h-4 w-4" /> Academic Configuration</CardTitle>
              <CardDescription>Institution name, academic year, and attendance threshold</CardDescription>
            </CardHeader>
            <CardContent className="space-y-3">
              <div>
                <Label>Institution Name</Label>
                <Input value={institutionName} onChange={(e) => setInstitutionName(e.target.value)} />
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <Label>Academic Year</Label>
                  <Input value={academicYear} onChange={(e) => setAcademicYear(e.target.value)} />
                </div>
                <div>
                  <Label>Min Attendance %</Label>
                  <Input type="number" value={attendanceThreshold} onChange={(e) => setAttendanceThreshold(e.target.value)} />
                </div>
                <div>
                  <Label>Pass %</Label>
                  <Input type="number" value={passPercentage} onChange={(e) => setPassPercentage(e.target.value)} />
                </div>
              </div>
              <Button size="sm" onClick={() => saveSettingsMutation.mutate()} isLoading={saveSettingsMutation.isPending}>
                <Save className="h-3.5 w-3.5" /> Save Settings
              </Button>
            </CardContent>
          </Card>
        )}
      </div>
    </div>
  );
}
