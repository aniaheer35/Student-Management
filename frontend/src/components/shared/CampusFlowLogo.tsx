export function CampusFlowLogo({ collapsed = false }: { collapsed?: boolean }) {
  return (
    <div className="flex items-center gap-2.5 select-none">
      <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-indigo-600 text-white shadow-sm">
        <svg viewBox="0 0 24 24" className="h-4.5 w-4.5" fill="none" stroke="currentColor" strokeWidth="2">
          <path d="M12 3L2 8l10 5 10-5-10-5z" />
          <path d="M6 10.5v5.2c0 1.4 2.7 2.8 6 2.8s6-1.4 6-2.8v-5.2" />
          <path d="M20 9v6" strokeLinecap="round" />
        </svg>
      </div>
      {!collapsed && (
        <div className="leading-tight">
          <div className="text-sm font-bold tracking-tight text-foreground">CampusFlow</div>
          <div className="text-[10px] font-medium text-muted-foreground">Academic Suite</div>
        </div>
      )}
    </div>
  );
}
