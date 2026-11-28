import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { BookOpen, Building2, GraduationCap, Megaphone, Search, UserCheck, X } from "lucide-react";
import { api } from "@/services/api";
import type { ApiResponse, GlobalSearchResult } from "@/types";
import { useAuth } from "@/contexts/AuthContext";

export function CommandPalette({
  open,
  onClose,
}: {
  open: boolean;
  onClose: () => void;
}) {
  const [query, setQuery] = useState("");
  const [debounced, setDebounced] = useState("");
  const navigate = useNavigate();
  const { isAdmin, isFaculty } = useAuth();

  useEffect(() => {
    const t = setTimeout(() => setDebounced(query.trim()), 200);
    return () => clearTimeout(t);
  }, [query]);

  useEffect(() => {
    if (!open) {
      setQuery("");
      setDebounced("");
    }
  }, [open]);

  const { data } = useQuery({
    queryKey: ["global-search", debounced],
    queryFn: async () => {
      const res = await api.get<ApiResponse<GlobalSearchResult>>("/api/v1/search", {
        params: { q: debounced },
      });
      return res.data.data;
    },
    enabled: open && debounced.length >= 2,
  });

  if (!open) return null;

  const quickLinks = [
    { label: "Overview Dashboard", route: "/overview", show: true },
    { label: "Student Directory", route: "/students", show: isAdmin || isFaculty },
    { label: "Courses Catalog", route: "/courses", show: true },
    { label: "Attendance Tracking", route: "/attendance", show: true },
    { label: "Examinations & Grades", route: "/grades", show: true },
    { label: "Academic Timetable", route: "/timetable", show: true },
    { label: "Fee Management", route: "/fees", show: isAdmin || !isFaculty },
    { label: "Announcements", route: "/announcements", show: true },
    { label: "Reports & Analytics", route: "/reports", show: isAdmin || isFaculty },
  ].filter((q) => q.show);

  const go = (route: string) => {
    navigate(route);
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-start justify-center bg-slate-950/50 pt-20 p-4 backdrop-blur-[1px]">
      <div className="fixed inset-0" onClick={onClose} />
      <div className="relative z-10 w-full max-w-xl overflow-hidden rounded-xl border border-border bg-card shadow-2xl">
        <div className="flex items-center border-b border-border px-4">
          <Search className="h-4 w-4 text-muted-foreground" />
          <input
            autoFocus
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search students, faculty, courses, departments, or jump to page..."
            className="h-12 w-full bg-transparent px-3 text-sm text-foreground placeholder:text-muted-foreground focus:outline-none"
          />
          <button
            type="button"
            onClick={onClose}
            className="rounded-md p-1 text-muted-foreground hover:bg-muted"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="max-h-96 overflow-y-auto p-3 space-y-4">
          {debounced.length < 2 ? (
            <div>
              <p className="px-2 pb-1.5 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                Quick Navigation
              </p>
              <div className="space-y-1">
                {quickLinks.map((item) => (
                  <button
                    key={item.route}
                    type="button"
                    onClick={() => go(item.route)}
                    className="flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-sm hover:bg-muted"
                  >
                    <span>{item.label}</span>
                    <span className="text-xs text-muted-foreground">{item.route}</span>
                  </button>
                ))}
              </div>
            </div>
          ) : (
            <>
              <SearchGroup icon={GraduationCap} title="Students" items={data?.students} onSelect={go} />
              <SearchGroup icon={UserCheck} title="Faculty" items={data?.faculty} onSelect={go} />
              <SearchGroup icon={BookOpen} title="Courses" items={data?.courses} onSelect={go} />
              <SearchGroup icon={Building2} title="Departments" items={data?.departments} onSelect={go} />
              <SearchGroup icon={Megaphone} title="Announcements" items={data?.announcements} onSelect={go} />
              {data &&
                data.students.length === 0 &&
                data.faculty.length === 0 &&
                data.courses.length === 0 &&
                data.departments.length === 0 &&
                data.announcements.length === 0 && (
                  <p className="py-6 text-center text-xs text-muted-foreground">
                    No matching records found for "{debounced}"
                  </p>
                )}
            </>
          )}
        </div>
      </div>
    </div>
  );
}

function SearchGroup({
  icon: Icon,
  title,
  items,
  onSelect,
}: {
  icon: React.ComponentType<{ className?: string }>;
  title: string;
  items?: { id: number; title: string; subtitle: string; route: string }[];
  onSelect: (route: string) => void;
}) {
  if (!items || items.length === 0) return null;
  return (
    <div>
      <p className="px-2 pb-1 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
        {title}
      </p>
      <div className="space-y-1">
        {items.map((item) => (
          <button
            key={`${title}-${item.id}`}
            type="button"
            onClick={() => onSelect(item.route)}
            className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left hover:bg-muted"
          >
            <Icon className="h-4 w-4 shrink-0 text-indigo-500" />
            <div className="min-w-0 flex-1">
              <div className="truncate text-sm font-medium">{item.title}</div>
              <div className="truncate text-xs text-muted-foreground">{item.subtitle}</div>
            </div>
          </button>
        ))}
      </div>
    </div>
  );
}
