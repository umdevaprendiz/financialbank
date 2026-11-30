import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AuthContext, type AuthContextValue } from "../context/auth-context";
import { RegisterPage } from "./RegisterPage";

const auth: AuthContextValue = { user: null, loading: false, sessionExpired: false, login: vi.fn(), logout: vi.fn(), refresh: vi.fn() };

function renderWithDraw(draw: number) {
  vi.spyOn(Math, "random").mockReturnValue(draw);
  return render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter>
        <RegisterPage />
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}

describe("RegisterPage", () => {
  afterEach(() => vi.restoreAllMocks());

  it.each([
    [0.1, "is-notebook"],
    [0.9, "is-celular"],
  ])("sorteio %s mostra a cena %s com um formulário só", (draw, scene) => {
    const { container } = renderWithDraw(draw);

    expect(container.querySelector(".reg-stage")).toHaveClass(scene);
    expect(screen.getByLabelText("Nome")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Criar conta" })).toBeInTheDocument();
  });
});
