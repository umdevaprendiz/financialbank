import { vi } from "vitest";

type Route = { method?: string; path: string | RegExp; status?: number; body?: unknown };

/** fetch falso: responde pela primeira rota que casar com método e caminho; guarda as chamadas. */
export function mockFetch(routes: Route[]) {
  const calls: { method: string; path: string; headers: Headers; body: unknown }[] = [];
  const fn = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const url = typeof input === "string" ? input : input.toString();
    const path = url.replace(/^https?:\/\/[^/]+/, "");
    const method = (init.method ?? "GET").toUpperCase();
    const headers = new Headers(init.headers);
    calls.push({ method, path, headers, body: init.body ? JSON.parse(String(init.body)) : undefined });
    const route = routes.find((r) => (r.method ?? "GET") === method
      && (typeof r.path === "string" ? path === r.path || path.startsWith(r.path + "?") : r.path.test(path)));
    if (!route) return new Response(JSON.stringify({ error: `sem rota de teste para ${method} ${path}` }), { status: 500 });
    const status = route.status ?? 200;
    return new Response(status === 204 ? null : JSON.stringify(route.body ?? {}), {
      status,
      headers: { "Content-Type": "application/json" },
    });
  });
  vi.stubGlobal("fetch", fn);
  return { fn, calls };
}

export const CSRF = { method: "GET", path: "/api/auth/csrf", body: { headerName: "X-CSRF-TOKEN", token: "tok-1" } };
