import { describe, expect, it, vi } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { ThemeProvider } from "@/contexts/ThemeContext";
import { LoginPage } from "@/features/auth/LoginPage";
import { ProtectedRoute } from "@/components/shared/ProtectedRoute";
import { DataTable } from "@/components/shared/DataTable";
import * as AuthModule from "@/contexts/AuthContext";

function withProviders(ui: React.ReactNode, initialEntries = ["/"]) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={qc}>
      <ThemeProvider>
        <MemoryRouter initialEntries={initialEntries}>{ui}</MemoryRouter>
      </ThemeProvider>
    </QueryClientProvider>
  );
}

describe("CampusFlow Frontend Tests", () => {
  it("validates empty login form fields and toggles password visibility", async () => {
    vi.spyOn(AuthModule, "useAuth").mockReturnValue({
      user: null,
      isLoading: false,
      isAuthenticated: false,
      isAdmin: false,
      isFaculty: false,
      isStudent: false,
      hasRole: () => false,
      login: vi.fn(),
      logout: vi.fn(),
      refreshUser: vi.fn(),
    });

    withProviders(<LoginPage />, ["/login"]);

    const passwordInput = screen.getByLabelText("Password") as HTMLInputElement;
    expect(passwordInput.type).toBe("password");

    fireEvent.click(screen.getByLabelText("Show password"));
    expect(passwordInput.type).toBe("text");

    fireEvent.click(screen.getByRole("button", { name: /sign in/i }));
    await waitFor(() => {
      expect(screen.getByText("Username or email is required")).toBeInTheDocument();
      expect(screen.getByText("Password is required")).toBeInTheDocument();
    });
  });

  it("blocks unauthorized roles inside ProtectedRoute", () => {
    vi.spyOn(AuthModule, "useAuth").mockReturnValue({
      user: {
        id: 10,
        username: "student",
        email: "student@example.com",
        fullName: "Aarav Sharma",
        active: true,
        roles: ["ROLE_STUDENT"],
        studentId: 1,
        facultyId: null,
      },
      isLoading: false,
      isAuthenticated: true,
      isAdmin: false,
      isFaculty: false,
      isStudent: true,
      hasRole: (r) => r === "ROLE_STUDENT",
      login: vi.fn(),
      logout: vi.fn(),
      refreshUser: vi.fn(),
    });

    withProviders(
      <Routes>
        <Route element={<ProtectedRoute allowedRoles={["ROLE_ADMIN"]} />}>
          <Route path="/users" element={<div>Admin Users</div>} />
        </Route>
      </Routes>,
      ["/users"]
    );

    expect(screen.getByText("Access Restricted")).toBeInTheDocument();
  });

  it("renders DataTable rows and empty state cleanly", () => {
    const columns = [
      { id: "name", accessorKey: "name", header: "Name" },
      { id: "code", accessorKey: "code", header: "Code" },
    ];

    const { rerender } = render(
      <DataTable data={[{ name: "Computer Science", code: "CSE" }]} columns={columns} />
    );
    expect(screen.getByText("Computer Science")).toBeInTheDocument();
    expect(screen.getByText("CSE")).toBeInTheDocument();

    rerender(
      <DataTable
        data={[]}
        columns={columns}
        emptyTitle="Nothing here"
        emptyDescription="No rows available"
      />
    );
    expect(screen.getByText("Nothing here")).toBeInTheDocument();
  });
});
