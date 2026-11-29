import { describe, expect, it } from "vitest";
import { addMonths, isoDate, monthKey, monthName, parseLocalDate, startOfWeek } from "./month";
import { passwordProblem } from "./password";
import { currency } from "./format";

describe("meses e datas", () => {
  it("anda entre meses atravessando o ano", () => {
    expect(addMonths("2026-12", 1)).toBe("2027-01");
    expect(addMonths("2026-01", -1)).toBe("2025-12");
    expect(monthKey(new Date(2026, 10, 30))).toBe("2026-11");
  });

  it("lê 'AAAA-MM-DD' como data local, sem pular de dia por causa do fuso", () => {
    const d = parseLocalDate("2026-11-01");
    expect(d.getDate()).toBe(1);
    expect(isoDate(d)).toBe("2026-11-01");
  });

  it("semana começa na segunda", () => {
    expect(isoDate(startOfWeek(new Date(2026, 10, 29)))).toBe("2026-11-23"); // domingo -> segunda anterior
    expect(isoDate(startOfWeek(new Date(2026, 10, 23)))).toBe("2026-11-23");
  });

  it("nome do mês com inicial maiúscula", () => {
    expect(monthName("2026-03")).toMatch(/^Março/);
  });
});

describe("regras de senha (iguais às da API)", () => {
  it("explica o primeiro problema encontrado", () => {
    expect(passwordProblem("abc1")).toMatch(/8 caracteres/);
    expect(passwordProblem("somenteletras")).toMatch(/letra e um número/);
    expect(passwordProblem("gastos2026")).toBeNull();
  });
});

describe("moeda", () => {
  it("formata em reais", () => {
    expect(currency(1234.5).replace(/\s/g, " ")).toBe("R$ 1.234,50");
  });
});
