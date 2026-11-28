import { NavLink } from "react-router-dom";
import {
  Activity,
  Award,
  BarChart3,
  BookOpen,
  Building2,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  ClipboardCheck,
  CreditCard,
  FileSpreadsheet,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Megaphone,
  Moon,
  Settings,
  ShieldCheck,
  Sun,
  UserCheck,
  Users,
  X,
} from "lucide-react";
import { useAuth } from "@/contexts/AuthContext";
import { useTheme } from "@/contexts/ThemeContext";
import { cn, getInitials } from "@/lib/utils";
import type { RoleName } from "@/types";
import { CampusFlowLogo } from "@/components/shared/CampusFlowLogo";

interface NavItem {
  label: string;
  to: string;
  icon: React.ComponentType<{ className?: string }>;
  roles?: RoleName[];
}

interface NavGroup {
  title: string;
  items: NavItem[];
}

const navGroups: NavGroup[] = [
  {
    title: "Workspace",
    items: [
      { label: "Overview", to: "/overview", icon: LayoutDashboard },
      { label: "Students", to: "/students", icon: GraduationCap, roles: ["ROLE_ADMIN", "ROLE_FACULTY"] },
      { label: "Faculty", to: "/faculty", icon: UserCheck, roles: ["ROLE_ADMIN", "ROLE_FACULTY"] },
      { label: "Courses", to: "/courses", icon: BookOpen },
      { label: "Departments", to: "/departments", icon: Building2 },
      { label: "Enrollments", to: "/enrollments", icon: ClipboardCheck },
    ],
  },
  {
    title: "Academics",
    items: [
      { label: "Attendance", to: "/attendance", icon: FileSpreadsheet },
      { label: "Examinations", to: "/examinations", icon: Award, roles: ["ROLE_ADMIN", "ROLE_FACULTY"] },
      { label: "Grades & Results", to: "/grades", icon: Award },
      { label: "Timetable", to: "/timetable", icon: CalendarDays },
    ],
  },
  {
    title: "Management",
    items: [
      { label: "Fees", to: "/fees", icon: CreditCard, roles: ["ROLE_ADMIN", "ROLE_STUDENT"] },
      { label: "Announcements", to: "/announcements", icon: Megaphone },
      { label: "Reports & Analytics", to: "/reports", icon: BarChart3, roles: ["ROLE_ADMIN", "ROLE_FACULTY"] },
    ],
  },
  {
    title: "System",
    items: [
      { label: "User Management", to: "/users", icon: Users, roles: ["ROLE_ADMIN"] },
      { label: "Activity Logs", to: "/activity-logs", icon: Activity, roles: ["ROLE_ADMIN"] },
      { label: "Settings", to: "/settings", icon: Settings },
    ],
  },
];

export function Sidebar({
  collapsed,
  onToggleCollapse,
  mobileOpen,
  onCloseMobile,
}: {
  collapsed: boolean;
  onToggleCollapse: () => void;
  mobileOpen: boolean;
  onCloseMobile: () => void;
}) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const userRoles = user?.roles || [];

  const canSee = (item: NavItem) => {
    if (!item.roles) return true;
    return item.roles.some((r) => userRoles.includes(r));
  };

  const roleBadge = userRoles.includes("ROLE_ADMIN")
    ? "Administrator"
    : userRoles.includes("ROLE_FACULTY")
      ? "Faculty"
      : "Student";

  const content = (
    <div className="flex h-full flex-col border-r border-border bg-sidebar">
      <div className="flex h-14 items-center justify-between border-b border-border px-4">
        <CampusFlowLogo collapsed={collapsed} />
        <button
          type="button"
          onClick={onToggleCollapse}
          aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
          className="hidden rounded-lg p-1.5 text-muted-foreground hover:bg-muted hover:text-foreground lg:inline-flex"
        >
          {collapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
        </button>
        <button
          type="button"
          onClick={onCloseMobile}
          aria-label="Close navigation"
          className="rounded-lg p-1.5 text-muted-foreground hover:bg-muted lg:hidden"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
        {navGroups.map((group) => {
          const visibleItems = group.items.filter(canSee);
          if (visibleItems.length === 0) return null;
          return (
            <div key={group.title}>
              {!collapsed && (
                <div className="mb-1.5 px-2.5 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                  {group.title}
                </div>
              )}
              <div className="space-y-0.5">
                {visibleItems.map((item) => {
                  const Icon = item.icon;
                  return (
                    <NavLink
                      key={item.to}
                      to={item.to}
                      onClick={onCloseMobile}
                      title={collapsed ? item.label : undefined}
                      className={({ isActive }) =>
                        cn(
                          "flex items-center gap-2.5 rounded-lg px-2.5 py-2 text-[13px] font-medium transition-colors",
                          isActive
                            ? "bg-indigo-50 text-indigo-700 dark:bg-indigo-950/60 dark:text-indigo-300"
                            : "text-muted-foreground hover:bg-muted hover:text-foreground",
                          collapsed && "justify-center px-2"
                        )
                      }
                    >
                      <Icon className="h-4 w-4 shrink-0" />
                      {!collapsed && <span className="truncate">{item.label}</span>}
                    </NavLink>
                  );
                })}
              </div>
            </div>
          );
        })}
      </nav>

      <div className="border-t border-border p-3 space-y-2">
        {!collapsed && (
          <div className="flex items-center gap-2.5 rounded-lg bg-muted/60 px-2.5 py-2">
            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-indigo-600 text-xs font-semibold text-white">
              {getInitials(user?.fullName)}
            </div>
            <div className="min-w-0 flex-1">
              <div className="truncate text-xs font-semibold text-foreground">{user?.fullName}</div>
              <div className="flex items-center gap-1 text-[11px] text-muted-foreground">
                <ShieldCheck className="h-3 w-3 text-indigo-500" />
                <span className="truncate">{roleBadge}</span>
              </div>
            </div>
          </div>
        )}
        <div className={cn("flex gap-1.5", collapsed ? "flex-col items-center" : "items-center")}>
          <button
            type="button"
            onClick={toggleTheme}
            aria-label="Toggle theme"
            className="flex flex-1 items-center justify-center gap-1.5 rounded-lg border border-border bg-card px-2.5 py-1.5 text-xs font-medium text-muted-foreground hover:bg-muted hover:text-foreground"
          >
            {theme === "dark" ? <Sun className="h-3.5 w-3.5" /> : <Moon className="h-3.5 w-3.5" />}
            {!collapsed && <span>{theme === "dark" ? "Light" : "Dark"}</span>}
          </button>
          <button
            type="button"
            onClick={() => logout()}
            aria-label="Sign out"
            className="flex flex-1 items-center justify-center gap-1.5 rounded-lg border border-border bg-card px-2.5 py-1.5 text-xs font-medium text-red-600 hover:bg-red-50 dark:text-red-400 dark:hover:bg-red-950/40"
          >
            <LogOut className="h-3.5 w-3.5" />
            {!collapsed && <span>Logout</span>}
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <>
      {/* Desktop sidebar */}
      <aside
        className={cn(
          "hidden lg:block shrink-0 transition-all duration-200",
          collapsed ? "w-[68px]" : "w-64"
        )}
      >
        <div className="sticky top-0 h-screen">{content}</div>
      </aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="fixed inset-0 bg-slate-950/50" onClick={onCloseMobile} />
          <aside className="relative z-10 h-full w-64">{content}</aside>
        </div>
      )}
    </>
  );
}
