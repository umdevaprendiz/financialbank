import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AuthContext, type AuthContextValue } from "../context/auth-context";
import { resetCsrf } from "../api/client";
import { CSRF, mockFetch } from "../test/fetch";
import { AdminPage } from "./AdminPage";

const base = { dataNascimento: "2000-01-01", ativo: true, atualizadoEm: null };
const USERS = [
  { ...base, id: 1, nome: "Ana", email: "ana@exemplo.test", role: "ADMIN" },
  { ...base, id: 2, nome: "Bia", email: "bia@exemplo.test", role: "USER" },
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

  it("não oferece bloquear nem excluir a própria conta", async () => {
    mockFetch([{ path: "/api/admin/users", body: USERS }]);
    renderAs(true);
    expect(await screen.findByRole("button", { name: "Excluir Bia" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Excluir Ana" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Bloquear Ana" })).not.toBeInTheDocument();
  });

  it("só exclui depois da confirmação", async () => {
    const { calls } = mockFetch([
      CSRF,
      { path: "/api/admin/users", body: USERS },
      { method: "DELETE", path: "/api/admin/users/2", status: 204 },
    ]);
    // O jsdom não abre <dialog>: simula o showModal/close.
    HTMLDialogElement.prototype.showModal = function () { this.open = true; };
    HTMLDialogElement.prototype.close = function () { this.open = false; };
    const user = userEvent.setup();
    renderAs(true);

    await user.click(await screen.findByRole("button", { name: "Excluir Bia" }));
    expect(calls.some((c) => c.method === "DELETE")).toBe(false);

    await user.click(screen.getByRole("button", { name: "Excluir conta" }));
    await waitFor(() => expect(calls.some((c) => c.method === "DELETE" && c.path === "/api/admin/users/2")).toBe(true));
  });
});
