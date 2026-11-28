import { useState } from "react";
import {
  flexRender,
  getCoreRowModel,
  useReactTable,
  type ColumnDef,
  type VisibilityState,
} from "@tanstack/react-table";
import { ArrowUpDown, ChevronLeft, ChevronRight, Columns3 } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { EmptyState, TableSkeleton } from "@/components/ui/States";
import { cn } from "@/lib/utils";

interface DataTableProps<TData> {
  data: TData[];
  columns: ColumnDef<TData, unknown>[];
  isLoading?: boolean;
  emptyTitle?: string;
  emptyDescription?: string;
  page?: number;
  totalPages?: number;
  totalElements?: number;
  onPageChange?: (page: number) => void;
  sortBy?: string;
  sortDir?: "asc" | "desc";
  onSortChange?: (field: string) => void;
  enableRowSelection?: boolean;
  onSelectionChange?: (rows: TData[]) => void;
}

export function DataTable<TData>({
  data,
  columns,
  isLoading,
  emptyTitle = "No records found",
  emptyDescription = "Try adjusting your search or filter criteria.",
  page = 0,
  totalPages = 1,
  totalElements = data.length,
  onPageChange,
  sortBy,
  onSortChange,
  enableRowSelection = false,
  onSelectionChange,
}: DataTableProps<TData>) {
  const [columnVisibility, setColumnVisibility] = useState<VisibilityState>({});
  const [rowSelection, setRowSelection] = useState<Record<string, boolean>>({});
  const [showColMenu, setShowColMenu] = useState(false);

  const table = useReactTable({
    data,
    columns,
    state: { columnVisibility, rowSelection },
    enableRowSelection,
    onColumnVisibilityChange: setColumnVisibility,
    onRowSelectionChange: (updater) => {
      const next = typeof updater === "function" ? updater(rowSelection) : updater;
      setRowSelection(next);
      if (onSelectionChange) {
        const selected = Object.keys(next)
          .filter((k) => next[k])
          .map((idx) => data[Number(idx)])
          .filter(Boolean);
        onSelectionChange(selected);
      }
    },
    getCoreRowModel: getCoreRowModel(),
  });

  if (isLoading) {
    return (
      <div className="rounded-xl border border-border bg-card">
        <TableSkeleton />
      </div>
    );
  }

  return (
    <div className="rounded-xl border border-border bg-card shadow-[0_1px_2px_rgba(15,23,42,0.04)]">
      <div className="flex items-center justify-between border-b border-border px-4 py-2.5">
        <span className="text-xs text-muted-foreground">
          Showing <strong className="font-semibold text-foreground">{data.length}</strong> of{" "}
          <strong className="font-semibold text-foreground">{totalElements}</strong> records
        </span>
        <div className="relative">
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => setShowColMenu((v) => !v)}
          >
            <Columns3 className="h-3.5 w-3.5" />
            Columns
          </Button>
          {showColMenu && (
            <div className="absolute right-0 z-20 mt-1.5 w-48 rounded-lg border border-border bg-card p-2 shadow-lg">
              {table
                .getAllLeafColumns()
                .filter((col) => col.getCanHide())
                .map((col) => (
                  <label
                    key={col.id}
                    className="flex cursor-pointer items-center gap-2 rounded-md px-2 py-1.5 text-xs hover:bg-muted"
                  >
                    <input
                      type="checkbox"
                      checked={col.getIsVisible()}
                      onChange={col.getToggleVisibilityHandler()}
                      className="rounded border-border text-indigo-600 focus:ring-indigo-500"
                    />
                    <span className="truncate capitalize">{col.id.replace(/([A-Z])/g, " $1")}</span>
                  </label>
                ))}
            </div>
          )}
        </div>
      </div>

      {data.length === 0 ? (
        <div className="p-4">
          <EmptyState title={emptyTitle} description={emptyDescription} />
        </div>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-border bg-muted/50 text-xs font-medium text-muted-foreground">
              {table.getHeaderGroups().map((hg) => (
                <tr key={hg.id}>
                  {hg.headers.map((header) => {
                    const sortable = Boolean(onSortChange && header.column.columnDef.enableSorting);
                    return (
                      <th key={header.id} className="whitespace-nowrap px-4 py-3 font-medium">
                        {header.isPlaceholder ? null : sortable ? (
                          <button
                            type="button"
                            onClick={() => onSortChange?.(header.column.id)}
                            className={cn(
                              "inline-flex items-center gap-1 hover:text-foreground",
                              sortBy === header.column.id && "text-indigo-600 dark:text-indigo-400"
                            )}
                          >
                            {flexRender(header.column.columnDef.header, header.getContext())}
                            <ArrowUpDown className="h-3 w-3" />
                          </button>
                        ) : (
                          flexRender(header.column.columnDef.header, header.getContext())
                        )}
                      </th>
                    );
                  })}
                </tr>
              ))}
            </thead>
            <tbody className="divide-y divide-border">
              {table.getRowModel().rows.map((row) => (
                <tr
                  key={row.id}
                  className={cn(
                    "transition-colors hover:bg-muted/40",
                    row.getIsSelected() && "bg-indigo-50/50 dark:bg-indigo-950/20"
                  )}
                >
                  {row.getVisibleCells().map((cell) => (
                    <td key={cell.id} className="px-4 py-3 align-middle text-[13px]">
                      {flexRender(cell.column.columnDef.cell, cell.getContext())}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {onPageChange && totalPages > 1 && (
        <div className="flex items-center justify-between border-t border-border px-4 py-2.5">
          <span className="text-xs text-muted-foreground">
            Page {page + 1} of {totalPages}
          </span>
          <div className="flex items-center gap-1.5">
            <Button
              variant="outline"
              size="sm"
              disabled={page <= 0}
              onClick={() => onPageChange(page - 1)}
            >
              <ChevronLeft className="h-3.5 w-3.5" />
              Previous
            </Button>
            <Button
              variant="outline"
              size="sm"
              disabled={page + 1 >= totalPages}
              onClick={() => onPageChange(page + 1)}
            >
              Next
              <ChevronRight className="h-3.5 w-3.5" />
            </Button>
          </div>
        </div>
      )}
    </div>
  );
}
