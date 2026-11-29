import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, get, onUnauthorized, post, resetCsrf } from "./client";
import { CSRF, mockFetch } from "../test/fetch";

describe("client da API", () => {
  beforeEach(() => resetCsrf());

  it("busca o token CSRF uma vez e manda no header das requisições que alteram algo", async () => {
    const { calls } = mockFetch([CSRF, { method: "POST", path: "/api/x", body: { ok: true } }]);

    await post("/api/x", { a: 1 });
    await post("/api/x", { a: 2 });

    const posts = calls.filter((c) => c.method === "POST");
    expect(posts).toHaveLength(2);
    expect(posts[0].headers.get("X-CSRF-TOKEN")).toBe("tok-1");
    expect(posts[1].body).toEqual({ a: 2 });
    expect(calls.filter((c) => c.path === "/api/auth/csrf")).toHaveLength(1);
  });

  it("GET não precisa de token", async () => {
    const { calls } = mockFetch([{ path: "/api/y", body: [1, 2] }]);
    await expect(get("/api/y")).resolves.toEqual([1, 2]);
    expect(calls.some((c) => c.path === "/api/auth/csrf")).toBe(false);
  });

  it("token vencido: pega outro e tenta de novo uma única vez", async () => {
    let first = true;
    const fn = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
      const path = input.toString();
      if (path.endsWith("/api/auth/csrf")) {
        return new Response(JSON.stringify({ headerName: "X-CSRF-TOKEN", token: first ? "velho" : "novo" }));
      }
      const token = new Headers(init.headers).get("X-CSRF-TOKEN");
      if (token === "velho") {
        first = false;
        return new Response(JSON.stringify({ error: "Token", code: "CSRF" }), { status: 403 });
      }
      return new Response(JSON.stringify({ salvo: token }), { status: 200 });
    });
    vi.stubGlobal("fetch", fn);

    await expect(post("/api/z", {})).resolves.toEqual({ salvo: "novo" });
  });

  it("mostra a mensagem do primeiro campo inválido em vez de 'Dados inválidos'", async () => {
    mockFetch([CSRF, { method: "POST", path: "/api/x", status: 400, body: { error: "Dados inválidos", fields: { amount: "Valor alto demais" } } }]);
    await expect(post("/api/x", {})).rejects.toMatchObject({ status: 400, message: "Valor alto demais" });
  });

  it("401 fora de /api/auth avisa quem está ouvindo (sessão expirada)", async () => {
    mockFetch([
      { path: "/api/finance/summary", status: 401, body: { error: "Sessão expirada" } },
      { path: "/api/auth/me", status: 401, body: { error: "x" } },
    ]);
    const listener = vi.fn();
    const stop = onUnauthorized(listener);

    await expect(get("/api/auth/me")).rejects.toBeInstanceOf(ApiError);
    expect(listener).not.toHaveBeenCalled();

    await expect(get("/api/finance/summary")).rejects.toBeInstanceOf(ApiError);
    expect(listener).toHaveBeenCalledTimes(1);
    stop();
  });
});
