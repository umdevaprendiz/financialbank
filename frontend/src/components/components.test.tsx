import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AuthContext, type AuthContextValue } from "../context/auth-context";
import { resetCsrf } from "../api/client";
import { CSRF, mockFetch } from "../test/fetch";
import type { Category } from "../api/finance";
import { ProtectedRoute } from "./ProtectedRoute";
import { ExpenseForm } from "./ExpenseForm";
import { ColumnChart } from "./ColumnChart";

function auth(value: Partial<AuthContextValue>): AuthContextValue {
  return {
    user: null, loading: false, sessionExpired: false,
    login: vi.fn(), logout: vi.fn(), refresh: vi.fn(),
    ...value,
  };
}

function LoginSpy() {
  const state = useLocation().state as { from?: string; expired?: boolean } | null;
  return <p>login de={state?.from} expirou={String(state?.expired)}</p>;
}

describe("ProtectedRoute", () => {
  it("sem login manda para /login guardando de onde veio", () => {
    render(
      <AuthContext.Provider value={auth({ sessionExpired: true })}>
        <MemoryRouter initialEntries={["/gastos?x=1"]}>
          <Routes>
            <Route path="/login" element={<LoginSpy />} />
            <Route path="/gastos" element={<ProtectedRoute><p>área logada</p></ProtectedRoute>} />
          </Routes>
        </MemoryRouter>
      </AuthContext.Provider>,
    );
    expect(screen.getByText("login de=/gastos?x=1 expirou=true")).toBeInTheDocument();
  });

  it("com login mostra a página", () => {
    render(
      <AuthContext.Provider value={auth({ user: { id: 1, nome: "Ana", email: "a@x.com", dataNascimento: "2000-01-01", admin: false } })}>
        <MemoryRouter initialEntries={["/gastos"]}>
          <Routes>
            <Route path="/gastos" element={<ProtectedRoute><p>área logada</p></ProtectedRoute>} />
          </Routes>
        </MemoryRouter>
      </AuthContext.Provider>,
    );
    expect(screen.getByText("área logada")).toBeInTheDocument();
  });
});

describe("ExpenseForm", () => {
  const categories: Category[] = [
    { id: 1, name: "Alimentação", color: "#338CED", icon: "FOOD" },
    { id: 2, name: "Transporte", color: "#E76624", icon: "TRANSPORT" },
  ];

  beforeEach(() => resetCsrf());

  it("sugere a categoria pela descrição e lança com ela", async () => {
    const { calls } = mockFetch([
      CSRF,
      { path: "/api/finance/categories/suggestion", body: { category: categories[1] } },
      { method: "POST", path: "/api/finance/expenses", body: { id: 9 } },
    ]);
    const onSaved = vi.fn();
    const user = userEvent.setup();
    render(<ExpenseForm categories={categories} onSaved={onSaved} />);

    await user.type(screen.getByLabelText("Valor"), "32.5");
    await user.type(screen.getByLabelText("Descrição"), "Uber pro trabalho");
    await waitFor(() => expect(screen.getByText(/sugerida/)).toBeInTheDocument(), { timeout: 2000 });
    expect(screen.getByRole("radio", { name: /Transporte/ })).toBeChecked();

    await user.click(screen.getByRole("button", { name: "Lançar gasto" }));
    await waitFor(() => expect(onSaved).toHaveBeenCalled());

    const sent = calls.find((c) => c.method === "POST" && c.path === "/api/finance/expenses");
    expect(sent?.body).toMatchObject({ amount: 32.5, paymentMethod: "PIX", description: "Uber pro trabalho", categoryId: 2 });
  });

  it("escolha manual da categoria não é trocada pela sugestão", async () => {
    mockFetch([CSRF, { path: "/api/finance/categories/suggestion", body: { category: categories[1] } }]);
    const user = userEvent.setup();
    render(<ExpenseForm categories={categories} onSaved={vi.fn()} />);

    await user.click(screen.getByRole("radio", { name: /Alimentação/ }));
    await user.type(screen.getByLabelText("Descrição"), "Uber");
    await new Promise((r) => setTimeout(r, 600));
    expect(screen.getByRole("radio", { name: /Alimentação/ })).toBeChecked();
  });

  it("mostra o erro da API sem perder o que foi digitado", async () => {
    mockFetch([CSRF, { method: "POST", path: "/api/finance/expenses", status: 400, body: { error: "A data do gasto não pode ser no futuro." } }]);
    const user = userEvent.setup();
    render(<ExpenseForm categories={categories} onSaved={vi.fn()} />);

    await user.type(screen.getByLabelText("Valor"), "10");
    await user.click(screen.getByRole("button", { name: "Lançar gasto" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("A data do gasto não pode ser no futuro.");
    expect(screen.getByLabelText("Valor")).toHaveValue("10");
  });

  it("lê o ponto de milhar: 1.500,00 é mil e quinhentos", async () => {
    const { calls } = mockFetch([CSRF, { method: "POST", path: "/api/finance/expenses", body: { id: 9 } }]);
    const onSaved = vi.fn();
    const user = userEvent.setup();
    render(<ExpenseForm categories={categories} onSaved={onSaved} />);

    await user.type(screen.getByLabelText("Valor"), "1.500,00");
    await user.click(screen.getByRole("button", { name: "Lançar gasto" }));
    await waitFor(() => expect(onSaved).toHaveBeenCalled());

    expect(calls.find((c) => c.method === "POST")?.body).toMatchObject({ amount: 1500 });
  });

  it("avisa quando não entende o valor, em vez de salvar outro", async () => {
    const { calls } = mockFetch([CSRF]);
    const user = userEvent.setup();
    render(<ExpenseForm categories={categories} onSaved={vi.fn()} />);

    await user.type(screen.getByLabelText("Valor"), "1,500.00");
    await user.click(screen.getByRole("button", { name: "Lançar gasto" }));

    expect(screen.getByRole("alert")).toHaveTextContent("1.500,00");
    expect(calls.some((c) => c.method === "POST")).toBe(false);
  });
});

describe("ColumnChart", () => {
  it("expõe todos os valores numa tabela para leitores de tela", () => {
    render(
      <ColumnChart
        label="Gastos por dia"
        format={(v) => `R$ ${v}`}
        columns={[
          { key: "a", axisLabel: "1", title: "1 de novembro", value: 10 },
          { key: "b", axisLabel: "", title: "2 de novembro", value: 0 },
        ]}
      />,
    );
    const table = screen.getByRole("table", { name: "Gastos por dia" });
    expect(table).toHaveTextContent("1 de novembro");
    expect(table).toHaveTextContent("R$ 10");
    expect(table).toHaveTextContent("2 de novembro");
  });
});
