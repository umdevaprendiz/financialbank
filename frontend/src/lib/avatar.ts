// Personagem do perfil. Os códigos são os mesmos do enum AvatarColor da API;
// null quer dizer "usar as iniciais do nome".
export type AvatarColor = "AMARELO" | "AZUL" | "LARANJA" | "LILAS" | "TURQUESA" | "ROSA";

export type AvatarChoice = AvatarColor | null;

export const AVATAR_COLORS: Record<AvatarColor, { label: string; fg: string; bg: string }> = {
  AMARELO: { label: "Amarelo", fg: "#FFD84D", bg: "#403612" },
  AZUL: { label: "Azul", fg: "#6FB1FF", bg: "#1C2D47" },
  LARANJA: { label: "Laranja", fg: "#FF9A6B", bg: "#442A20" },
  LILAS: { label: "Lilás", fg: "#B79CFF", bg: "#2F2750" },
  TURQUESA: { label: "Turquesa", fg: "#4FD8C0", bg: "#163C37" },
  ROSA: { label: "Rosa", fg: "#FF8FB8", bg: "#452433" },
};

/** Na ordem em que o carrossel e o seletor mostram: iniciais primeiro. */
export const AVATAR_CHOICES: AvatarChoice[] = [null, "AMARELO", "AZUL", "LARANJA", "LILAS", "TURQUESA", "ROSA"];

export const avatarLabel = (choice: AvatarChoice) => (choice ? AVATAR_COLORS[choice].label : "Iniciais do nome");
