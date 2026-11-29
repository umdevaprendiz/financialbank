// Mesma regra da API (StrongPasswordValidator), para avisar antes de enviar.
export function passwordProblem(senha: string): string | null {
  if (senha.length < 8) return "A senha precisa ter pelo menos 8 caracteres.";
  if (new TextEncoder().encode(senha).length > 72) return "A senha está longa demais.";
  if (!/\p{L}/u.test(senha) || !/\p{Nd}/u.test(senha)) return "Use pelo menos uma letra e um número na senha.";
  return null;
}
