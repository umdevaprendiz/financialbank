// Leitura e escrita dos campos de dinheiro. O campo é de texto porque o type="number" do
// navegador não entende o separador de milhar: "1.500,00" virava 1,5.

export const MONEY_HINT = "Digite o valor como 1500 ou 1.500,00.";

/** "1500", "1.500", "1.500,00", "48,90" ou "48.90". Devolve null se não der para ter certeza. */
export function parseMoney(text: string): number | null {
  const clean = text.replace(/R\$|\s/g, "");
  // Ponto seguido de três dígitos é milhar.
  if (/^[1-9]\d{0,2}(\.\d{3})+(,\d{1,2})?$/.test(clean) || /^\d+(,\d{1,2})?$/.test(clean)) {
    return Number(clean.replace(/\./g, "").replace(",", "."));
  }
  // Ponto como separador decimal, com no máximo duas casas.
  return /^\d+\.\d{1,2}$/.test(clean) ? Number(clean) : null;
}

/** Valor que veio da API, no formato do campo: 1500 -> "1.500,00". */
export function moneyText(value: number) {
  return Number(value).toLocaleString("pt-BR", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}
