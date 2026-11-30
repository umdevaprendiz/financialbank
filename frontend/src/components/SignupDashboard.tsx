import { useCallback, useEffect, useRef, useState } from "react";
import { axisTop, comparison, type MonthSignups } from "../lib/signups";

const GOAL_KEY = "admin.metaDoMes";
const DEFAULT_GOAL = 80;
/** Duração da animação do crescimento, do dia 1 até hoje. */
const GROWTH_MS = 2400;

// Mais cadastros, amarelo mais vivo; menos cadastros, amarelo mais escuro.
function shade(t: number) {
  const from = [69, 56, 12];
  const to = [255, 216, 77];
  const k = Math.max(0, Math.min(1, t));
  return `rgb(${from.map((v, i) => Math.round(v + (to[i] - v) * k)).join(",")})`;
}

function readGoal() {
  try {
    const saved = Number(window.localStorage.getItem(GOAL_KEY));
    return Number.isInteger(saved) && saved > 0 ? saved : DEFAULT_GOAL;
  } catch {
    return DEFAULT_GOAL;
  }
}

/** Revela os dias um a um até hoje; `replay` mostra o crescimento de novo. */
function useGrowth(days: number) {
  const [shown, setShown] = useState(0);
  const timer = useRef<number | undefined>(undefined);

  const replay = useCallback(() => {
    window.clearInterval(timer.current);
    if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) {
      setShown(days);
      return;
    }
    setShown(0);
    let day = 0;
    timer.current = window.setInterval(() => {
      day += 1;
      setShown(day);
      if (day >= days) window.clearInterval(timer.current);
    }, GROWTH_MS / days);
  }, [days]);

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- começar a animação ao montar
    replay();
    return () => window.clearInterval(timer.current);
  }, [replay]);

  return { shown, replay };
}

type Props = { totalAccounts: number; blocked: number; signups: MonthSignups };

export function SignupDashboard({ totalAccounts, blocked, signups }: Props) {
  const { daily, total, previousTotal, monthName, previousMonthName, today } = signups;
  const { shown, replay } = useGrowth(today);
  const [goal, setGoal] = useState(readGoal);
  const [goalText, setGoalText] = useState(() => String(readGoal()));

  const top = axisTop(Math.max(0, ...daily));
  const grown = daily.slice(0, shown).reduce((a, b) => a + b, 0);
  const percent = Math.min(100, Math.round((grown / goal) * 100));
  const donut = `conic-gradient(${shade(0)} 0%, ${shade(0.55)} ${percent / 2}%, ${shade(1)} ${percent}%, var(--surface-2) ${percent}%, var(--surface-2) 100%)`;

  function changeGoal(text: string) {
    setGoalText(text);
    const value = Number(text);
    if (!Number.isInteger(value) || value <= 0) return;
    setGoal(value);
    try {
      window.localStorage.setItem(GOAL_KEY, String(value));
    } catch {
      // Sem armazenamento (janela privada): a meta vale só enquanto a página estiver aberta.
    }
  }

  return (
    <>
      <div className="adm-head">
        <div>
          <h1>Admin</h1>
          <p className="page-sub">Contas cadastradas. Os gastos e a renda de cada pessoa não aparecem aqui.</p>
        </div>
        <button type="button" onClick={replay}>Ver o crescimento</button>
      </div>

      <div className="adm-tiles">
        <section className="panel adm-tile">
          <span className="adm-label">Total de contas</span>
          <span className="adm-value">{totalAccounts}</span>
          <span className="pill neutral">desde o início</span>
        </section>
        <section className="panel adm-tile">
          <span className="adm-label">Novas em {monthName}</span>
          <span className="adm-value hi">{total}</span>
          <span className="pill accent">{comparison(total, previousTotal, previousMonthName)}</span>
        </section>
        <section className="panel adm-tile">
          <span className="adm-label">Bloqueadas</span>
          <span className="adm-value">{blocked}</span>
          <span className="pill neutral">sem acesso ao app</span>
        </section>
      </div>

      <div className="adm-charts">
        <section className="panel adm-chart">
          <div className="adm-row-head">
            <h2>Cadastros por dia</h2>
            <span className="adm-legend">
              poucos<span style={{ background: `linear-gradient(90deg, ${shade(0)}, ${shade(1)})` }} />muitos
            </span>
          </div>
          <button
            type="button"
            className="adm-graph"
            onClick={replay}
            aria-label={`Cadastros por dia em ${monthName}: ${total} no mês. Clique para ver o crescimento de novo`}
          >
            <span className="adm-plot">
              <span className="adm-yaxis">
                {[4, 3, 2, 1, 0].map((i) => (
                  <span key={i}>{(top / 4) * i}</span>
                ))}
              </span>
              <span className="adm-bars">
                {daily.map((value, i) => (
                  <span
                    key={i}
                    className="adm-bar"
                    title={`${value} ${value === 1 ? "cadastro" : "cadastros"} em ${i + 1} de ${monthName}`}
                    style={{
                      height: i < shown ? `${Math.max(2, (value / top) * 100)}%` : "0%",
                      backgroundColor: shade(value / top),
                    }}
                  />
                ))}
              </span>
            </span>
            <span className="adm-xaxis">
              <span>1</span><span>8</span><span>15</span><span>22</span><span>{daily.length}</span>
            </span>
          </button>
          <span className="meta">até {today} de {monthName}</span>
        </section>

        <section className="panel adm-goal">
          <div className="adm-row-head">
            <h2>Meta do mês</h2>
            <label className="adm-goal-input">
              <input
                type="number"
                min={1}
                inputMode="numeric"
                value={goalText}
                onChange={(e) => changeGoal(e.target.value)}
                onBlur={() => setGoalText(String(goal))}
                aria-label="Meta de contas novas no mês"
              />
              contas
            </label>
          </div>
          <button
            type="button"
            className="adm-donut-btn"
            onClick={replay}
            aria-label={`Meta do mês: ${total} de ${goal} contas. Clique para ver o crescimento de novo`}
          >
            <span className="adm-donut" style={{ background: donut }}>
              <span className="adm-hole">
                <strong>{percent}%</strong>
                <span>{grown} de {goal}</span>
              </span>
            </span>
          </button>
        </section>
      </div>
    </>
  );
}
