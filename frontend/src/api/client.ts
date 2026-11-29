// Vazio (o normal): a API está na mesma origem do site, em /api. Em produção o nginx do
// container repassa /api para a API; em dev o Vite faz o mesmo (vite.config.ts).
// Só defina VITE_API_BASE_URL se a API ficar em outro domínio.
export const BASE = import.meta.env.VITE_API_BASE_URL ?? "";

export class ApiError extends Error {
  status: number;
  code?: string;
  constructor(status: number, message: string, code?: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

type CsrfToken = { headerName: string; token: string };

// Token CSRF guardado só em memória. A API exige esse token em toda requisição que
// altera algo; ele muda a cada login/logout, então é descartado nesses momentos.
let csrf: CsrfToken | null = null;
let csrfRequest: Promise<CsrfToken> | null = null;

const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);

function fetchCsrf(): Promise<CsrfToken> {
  // Várias requisições ao mesmo tempo compartilham uma única busca do token.
  csrfRequest ??= fetch(`${BASE}/api/auth/csrf`, { credentials: "include" })
    .then(async (res) => {
      if (!res.ok) throw new ApiError(res.status, "Não foi possível conectar com segurança. Tente de novo.");
      csrf = (await res.json()) as CsrfToken;
      return csrf;
    })
    .finally(() => {
      csrfRequest = null;
    });
  return csrfRequest;
}

export function resetCsrf() {
  csrf = null;
}

// Sessão expirada no meio do uso: quem estiver ouvindo (o AuthContext) desloga a tela e
// manda para o login. As rotas de /api/auth ficam de fora: lá o 401 é resposta esperada
// (senha errada no login, "ninguém logado" no /me) e cada tela trata do seu jeito.
const unauthorizedListeners = new Set<() => void>();

export function onUnauthorized(listener: () => void) {
  unauthorizedListeners.add(listener);
  return () => {
    unauthorizedListeners.delete(listener);
  };
}

async function request<T>(path: string, options: RequestInit = {}, retryOnCsrf = true): Promise<T> {
  const method = (options.method ?? "GET").toUpperCase();
  const headers = new Headers(options.headers);
  headers.set("Accept", "application/json");
  if (options.body !== undefined) headers.set("Content-Type", "application/json");

  if (!SAFE_METHODS.has(method)) {
    const token = csrf ?? (await fetchCsrf());
    headers.set(token.headerName, token.token);
  }

  const res = await fetch(`${BASE}${path}`, { ...options, method, headers, credentials: "include" });

  if (!res.ok) {
    let message = `Erro ${res.status}`;
    let code: string | undefined;
    try {
      const body = await res.json();
      // Erro de validação: mostra o motivo do primeiro campo, mais útil que "Dados inválidos".
      const fieldMessage = body.fields ? Object.values(body.fields as Record<string, string>)[0] : undefined;
      message = fieldMessage ?? body.error ?? message;
      code = body.code;
    } catch {
      // resposta sem corpo JSON — mantém a mensagem padrão
    }
    // Token vencido (a sessão mudou ou expirou): busca outro e tenta uma única vez.
    if (code === "CSRF" && retryOnCsrf) {
      resetCsrf();
      return request<T>(path, options, false);
    }
    if (res.status === 401 && !path.startsWith("/api/auth/")) {
      resetCsrf();
      unauthorizedListeners.forEach((listener) => listener());
    }
    throw new ApiError(res.status, message, code);
  }

  if (res.status === 204) return undefined as T;
  return res.json();
}

export const get = <T>(path: string) => request<T>(path);
export const post = <T>(path: string, body?: unknown) =>
  request<T>(path, { method: "POST", body: body === undefined ? undefined : JSON.stringify(body) });
export const put = <T>(path: string, body?: unknown) =>
  request<T>(path, { method: "PUT", body: body === undefined ? undefined : JSON.stringify(body) });
export const patch = <T>(path: string, body?: unknown) =>
  request<T>(path, { method: "PATCH", body: body === undefined ? undefined : JSON.stringify(body) });
export const del = <T>(path: string, body?: unknown) =>
  request<T>(path, { method: "DELETE", body: body === undefined ? undefined : JSON.stringify(body) });

/** Baixa um arquivo da API (GET) e entrega ao navegador para salvar. */
export async function download(path: string, fallbackName: string) {
  const res = await fetch(`${BASE}${path}`, { credentials: "include" });
  if (!res.ok) {
    if (res.status === 401) unauthorizedListeners.forEach((listener) => listener());
    throw new ApiError(res.status, "Não foi possível baixar o arquivo.");
  }
  const name = /filename="?([^";]+)"?/.exec(res.headers.get("Content-Disposition") ?? "")?.[1] ?? fallbackName;
  const url = URL.createObjectURL(await res.blob());
  const link = document.createElement("a");
  link.href = url;
  link.download = name;
  link.click();
  URL.revokeObjectURL(url);
}
