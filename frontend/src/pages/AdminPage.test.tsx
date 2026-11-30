import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AuthContext, type AuthContextValue } from "../context/auth-context";
import { resetCsrf } from "../api/client";
import { CSRF, mockFetch } from "../test/fetch";
import { AdminPage } from "./AdminPage";

const base = { dataNascimento: "2000-01-01", ativo: true, atualizadoEm: null, criadoEm: null, avatar: null };
const USERS = [
  { ...base, id: 1, nome: "Ana", email: "ana@exemplo.test", role: "ADMIN" },
  { ...base, id: 2, nome: "Bia", email: "bia@exemplo.test", role: "USER", avatar: "AZUL" },
];

function renderAs(admin: boolean) {
  const auth: AuthContextValue = {
    user: { id: 1, nome: "Ana", email: "ana@exemplo.test", dataNascimento: "2000-01-01", admin },
    loading: false, sessionExpired: false, login: vi.fn(), logout: vi.fn(), refresh: vi.fn(),
  };
  render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={["/admin"]}>
        <Routes>
          <Route path="/admin" element={<AdminPage />} />
          <Route path="/financas" element={<p>finanças</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

describe("AdminPage", () => {
  beforeEach(() => resetCsrf());

  it("quem não é admin vai para o financeiro, sem pedir a lista", () => {
    const { calls } = mockFetch([]);
    renderAs(false);
    expect(screen.getByText("finanças")).toBeInTheDocument();
    expect(calls).toHaveLength(0);
  });

  it("abre a outra conta e não oferece bloquear nem excluir a própria", async () => {
    mockFetch([{ path: "/api/admin/users", body: USERS }]);
    const user = userEvent.setup();
    renderAs(true);

    expect(await screen.findByRole("button", { name: "Excluir Bia" })).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: /^Ana/ }));
    expect(screen.queryByRole("button", { name: "Excluir Ana" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Bloquear Ana" })).not.toBeInTheDocument();
    expect(screen.getByText(/Esta é a sua conta/)).toBeInTheDocument();
  });

  it("só exclui depois da confirmação", async () => {
    const { calls } = mockFetch([
      CSRF,
      { path: "/api/admin/users", body: USERS },
      { method: "DELETE", path: "/api/admin/users/2", status: 204 },
    ]);
    const user = userEvent.setup();
    renderAs(true);

    await user.click(await screen.findByRole("button", { name: "Excluir Bia" }));
    expect(calls.some((c) => c.method === "DELETE")).toBe(false);

    await user.click(screen.getByRole("button", { name: "Sim, excluir" }));
    await waitFor(() => expect(calls.some((c) => c.method === "DELETE" && c.path === "/api/admin/users/2")).toBe(true));
  });

  it("conta os cadastros do mês e compara com o anterior", async () => {
    const now = new Date();
    const iso = (monthsAgo: number) => {
      const d = new Date(now.getFullYear(), now.getMonth() - monthsAgo, 1);
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-01T10:00:00`;
    };
    mockFetch([
      {
        path: "/api/admin/users",
        body: [
          { ...USERS[0], criadoEm: iso(0) },
          { ...USERS[1], criadoEm: iso(0) },
          { ...base, id: 3, nome: "Caio", email: "caio@exemplo.test", role: "USER", criadoEm: iso(1) },
        ],
      },
    ]);
    renderAs(true);

    expect(await screen.findByText(/^\+100% sobre /)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Cadastros por dia em .*: 2 no mês/ })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Meta do mês: 2 de 80 contas/ })).toBeInTheDocument();
  });
});
