import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, expect, it } from "vitest";
import type { AvatarChoice } from "../lib/avatar";
import { AvatarCarousel } from "./AvatarCarousel";

function Harness() {
  const [value, setValue] = useState<AvatarChoice>("AMARELO");
  return (
    <>
      <AvatarCarousel name="Ana Souza" value={value} onChange={setValue} />
      <output>{value ?? "iniciais"}</output>
    </>
  );
}

const chosen = () => screen.getByRole("status").textContent;

describe("AvatarCarousel", () => {
  it("troca com as setas, as bolinhas e volta para as iniciais", async () => {
    const user = userEvent.setup();
    render(<Harness />);

    await user.click(screen.getByRole("button", { name: "Próximo personagem" }));
    expect(chosen()).toBe("AZUL");

    await user.click(screen.getByRole("radio", { name: "Rosa" }));
    expect(chosen()).toBe("ROSA");
    // Depois da última cor vêm as iniciais.
    await user.click(screen.getByRole("button", { name: "Próximo personagem" }));
    expect(chosen()).toBe("iniciais");
  });

  it("desliza: arrastar para a esquerda avança, para a direita volta", () => {
    const { container } = render(<Harness />);
    const stage = container.querySelector(".avc-stage")!;
    const drag = (from: number, to: number) => {
      // O jsdom não tem PointerEvent com clientX: um MouseEvent com o mesmo tipo basta.
      fireEvent(stage, new MouseEvent("pointerdown", { bubbles: true, clientX: from }));
      fireEvent(stage, new MouseEvent("pointerup", { bubbles: true, clientX: to }));
    };

    drag(200, 100);
    expect(chosen()).toBe("AZUL");
    drag(100, 200);
    expect(chosen()).toBe("AMARELO");
    // Tremida pequena não conta.
    drag(100, 110);
    expect(chosen()).toBe("AMARELO");
  });
});
