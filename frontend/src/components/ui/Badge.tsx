import * as React from "react";
import { cn } from "@/lib/utils";

type BadgeTone = "neutral" | "primary" | "success" | "warning" | "danger";

const toneMap: Record<BadgeTone, string> = {
  neutral: "bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300 border-slate-200 dark:border-slate-700",
  primary: "bg-indigo-50 text-indigo-700 dark:bg-indigo-950/60 dark:text-indigo-300 border-indigo-200 dark:border-indigo-800",
  success: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800",
  warning: "bg-amber-50 text-amber-700 dark:bg-amber-950/60 dark:text-amber-300 border-amber-200 dark:border-amber-800",
  danger: "bg-red-50 text-red-700 dark:bg-red-950/60 dark:text-red-300 border-red-200 dark:border-red-800",
};

export function Badge({
  tone = "neutral",
  className,
  children,
}: {
  tone?: BadgeTone;
  className?: string;
  children: React.ReactNode;
}) {
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-md border px-2 py-0.5 text-[11px] font-medium whitespace-nowrap",
        toneMap[tone],
        className
      )}
    >
      {children}
    </span>
  );
}

export function statusTone(status?: string | null): BadgeTone {
  switch (status) {
    case "ACTIVE":
    case "ENROLLED":
    case "PRESENT":
    case "PAID":
    case "PUBLISHED":
    case "COMPLETED":
      return "success";
    case "LATE":
    case "EXCUSED":
    case "PARTIALLY_PAID":
    case "ON_LEAVE":
    case "HIGH":
    case "DRAFT":
      return "warning";
    case "ABSENT":
    case "OVERDUE":
    case "URGENT":
    case "CANCELLED":
    case "INACTIVE":
      return "danger";
    case "ARCHIVED":
      return "neutral";
    default:
      return "primary";
  }
}
