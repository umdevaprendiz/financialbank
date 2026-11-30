import { describe, expect, it } from "vitest";
import { addMonths, isoDate, monthKey, monthName, parseLocalDate, startOfWeek } from "./month";
import { passwordProblem } from "./password";
import { currency } from "./format";
import { moneyText, parseMoney } from "./money";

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

  it("lê o que a pessoa digita no campo de valor", () => {
    const accepted: [string, number][] = [
      ["1500", 1500], ["1.500", 1500], ["1.500,00", 1500], ["1.234.567,89", 1234567.89],
      ["48,90", 48.9], ["48.90", 48.9], ["32.5", 32.5], ["0,50", 0.5], ["R$ 10", 10], ["0", 0],
    ];
    for (const [text, value] of accepted) expect(parseMoney(text), text).toBe(value);
    for (const text of ["", "abc", "1,500.00", "1.50000", "10,999", "-5", "0.500", "1.50,00"]) {
      expect(parseMoney(text), text).toBeNull();
    }
  });

  it("o valor da API volta para o campo e é lido de novo igual", () => {
    expect(moneyText(1500)).toBe("1.500,00");
    expect(parseMoney(moneyText(48.9))).toBe(48.9);
  });
});
