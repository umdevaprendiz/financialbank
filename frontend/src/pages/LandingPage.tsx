import { Link } from "react-router-dom";
import "../styles/scene.css";
import "../styles/landing.css";
import { useAuth } from "../context/useAuth";
import { LogoMark, Wordmark } from "../components/Logo";
import { Notif, PhoneBody } from "../components/Scene3D";
import { ArrowRightIcon } from "../components/Icons";
import { useTilt } from "../lib/useTilt";

// Dados de exemplo da vitrine (não são de nenhum usuário real).
const PHONE_ITEMS = [
  { m: "PIX", short: "PX", title: "Almoço com o time", meta: "12:40 · PIX", amount: "−48,90" },
  { m: "CARTAO", short: "CC", title: "Tênis em promoção", meta: "Ontem · Cartão", amount: "−189,90" },
  { m: "PIX", short: "PX", title: "Uber", meta: "09 nov · PIX", amount: "−32,40" },
  { m: "BOLETO", short: "BL", title: "Internet + luz", meta: "08 nov · Boleto", amount: "−380,00" },
  { m: "DINHEIRO", short: "R$", title: "Feira", meta: "06 nov · Dinheiro", amount: "−25,00" },
];

const METHODS = [
  { m: "CARTAO", label: "Cartão", pct: 100 },
  { m: "PIX", label: "PIX", pct: 65 },
  { m: "BOLETO", label: "Boleto", pct: 29 },
  { m: "DINHEIRO", label: "Dinheiro", pct: 10 },
];

const FAQ = [
  { q: "Preciso pagar alguma coisa?", a: "Não. Criar a conta e usar todas as funções é grátis." },
  { q: "Preciso conectar minha conta do banco?", a: "Não. Você mesmo lança seus gastos, em poucos segundos. Nenhum dado bancário é pedido." },
  {
    q: "Quem consegue ver os meus gastos?",
    a: "Só você. Seus lançamentos ficam ligados à sua conta e sua senha é guardada criptografada. Na rede, aparece apenas o que você decidir publicar.",
  },
  { q: "Funciona no celular?", a: "Sim. É só abrir o FinancialBank pelo navegador do celular ou do computador." },
  {
    q: "Como vão funcionar os avisos?",
    a: "Estão chegando. Em breve, sempre que você lançar um gasto, o FinancialBank vai recalcular quanto resta no mês e te avisar, com um alerta quando o orçamento passar de 80% da renda.",
  },
];

export function LandingPage() {
  const { user } = useAuth();
  const { targetRef, stageHandlers } = useTilt<HTMLDivElement>({ rx: 10, ry: -26, rz: -3, rangeX: 22, rangeY: 44 });
  const startHref = user ? "/financas" : "/registrar";

  return (
    <div className="ld">
      <header className="ld-header ld-wrap">
        <Link to="/" aria-label="FinancialBank, início">
          <Wordmark size={32} />
        </Link>
        <nav className="ld-nav" aria-label="Seções">
          <a href="#funcoes">Funções</a>
          <a href="#como-funciona">Como funciona</a>
          <a href="#duvidas">Dúvidas</a>
        </nav>
        <div className="ld-header-actions">
          {user ? (
            <Link to="/financas" className="ld-pill ld-pill-accent">Abrir meu painel</Link>
          ) : (
            <>
              <Link to="/login" className="ld-pill">Entrar</Link>
              <Link to="/registrar" className="ld-pill ld-pill-accent">Criar conta</Link>
            </>
          )}
        </div>
      </header>

      <main>
        <section className="ld-hero ld-wrap grid-bg">
          <div className="ld-hero-copy">
            <span className="ld-badge">
              <span className="ld-dot fb-pulse" />
              Controle financeiro pessoal, grátis
            </span>
            <h1 className="ld-title">
              Seu dinheiro te avisa <span>antes</span> de acabar.
            </h1>
            <p className="ld-lead">
              Lance seus gastos em segundos e veja quanto ainda resta no mês. Sem planilha, sem conta complicada.
            </p>
            <div className="ld-ctas">
              <Link to={startHref} className="btn-primary">
                {user ? "Abrir meu painel" : "Criar conta grátis"} <ArrowRightIcon />
              </Link>
              <a href="#como-funciona" className="btn-secondary">Ver como funciona</a>
            </div>
            <ul className="ld-checks">
              <li><b>✓</b>Sem conectar seu banco</li>
              <li><b>✓</b>No celular e no computador</li>
              <li><b>✓</b>Aviso a cada gasto <span className="ld-soon">em breve</span></li>
            </ul>
          </div>

          <div className="ld-stage" {...stageHandlers} aria-hidden="true">
            <div className="ld-shadow" />
            <div className="ld-stage-inner">
              <div className="fb-sway">
                <div className="tilt-target" ref={targetRef}>
                  <PhoneBody>
                    <div className="ld-phone">
                      <div className="ld-phone-top">
                        <div>
                          <small>Boa noite,</small>
                          <strong>Usuário</strong>
                        </div>
                        <LogoMark size={30} />
                      </div>
                      <div className="ld-phone-card">
                        <small>Disponível este mês</small>
                        <strong>R$ 1.352,10</strong>
                        <div className="ld-phone-bar"><span /></div>
                        <div className="ld-phone-foot"><span>66% da renda</span><span>19 dias</span></div>
                      </div>
                      {PHONE_ITEMS.map((e) => (
                        <div key={e.title} className="ld-phone-item">
                          <span className={`method-badge m-${e.m}`}>{e.short}</span>
                          <div>
                            <b>{e.title}</b>
                            <small>{e.meta}</small>
                          </div>
                          <span>{e.amount}</span>
                        </div>
                      ))}
                    </div>
                  </PhoneBody>
                  <Notif className="ld-n1" time="agora" title="Gasto de R$ 48,90 no PIX" body="Almoço com o time. Restam R$ 1.352,10 este mês." />
                  <Notif className="ld-n2" time="2 min" iconTone="warning" icon="%" delay="-1.7s" title="Você usou 66% da renda" body="Dá R$ 71 por dia até o fim do mês." />
                  <Notif className="ld-n3" time="hoje" iconTone="teal" icon="7d" delay="-3.4s" title="Últimos 7 dias" body="R$ 1.343 gastos. O maior foi o boleto de R$ 380." />
                </div>
              </div>
            </div>
          </div>
        </section>

        <section id="funcoes" className="ld-section ld-wrap">
          <div className="ld-eyebrow">Funções</div>
          <h2 className="ld-h2">Tudo o que você precisa para fechar o mês no azul.</h2>
          <div className="ld-features">
            <article className="ld-feature">
              <div className="ld-visual" aria-hidden="true">
                <div className="ld-ring">
                  <svg width="112" height="112" viewBox="0 0 176 176">
                    <circle cx="88" cy="88" r="72" fill="none" stroke="var(--border)" strokeWidth="16" />
                    <circle cx="88" cy="88" r="72" fill="none" stroke="var(--accent)" strokeWidth="16" strokeLinecap="round" strokeDasharray="298 453" transform="rotate(-90 88 88)" />
                  </svg>
                  <span>66%</span>
                </div>
                <div>
                  <div className="meta">Disponível</div>
                  <div className="display-num" style={{ fontSize: 22 }}>R$ 1.352,10</div>
                </div>
              </div>
              <div>
                <h3>Saiba quanto resta</h3>
                <p>Informe sua renda média e veja, a qualquer momento, quanto já foi e quanto ainda sobra no mês.</p>
              </div>
            </article>

            <article className="ld-feature">
              <div className="ld-visual" aria-hidden="true">
                <div className="ld-mini-notif">
                  <span className="notif-icon tone-accent"><LogoMark size={20} tone="dark" /></span>
                  <div>
                    <b>R$ 48,90 no PIX</b>
                    <small>Restam R$ 1.352,10 este mês.</small>
                  </div>
                </div>
              </div>
              <div>
                <h3>Um aviso a cada gasto <span className="ld-soon">em breve</span></h3>
                <p>Lançou uma compra? Você vai receber na hora quanto ainda pode gastar, e um alerta quando o mês começar a apertar.</p>
              </div>
            </article>

            <article className="ld-feature">
              <div className="ld-visual col" aria-hidden="true">
                <div className="meta" style={{ textAlign: "center" }}>Tênis em promoção · R$ 189,90</div>
                <div className="segmented" style={{ maxWidth: 280, margin: "0 auto", width: "100%" }}>
                  <label>Sim</label>
                  <label className="selected neg">Não</label>
                  <label>Não sei</label>
                </div>
              </div>
              <div>
                <h3>Valeu a pena?</h3>
                <p>Marque cada gasto e, no fim do mês, descubra o que você repetiria e o que foi só impulso.</p>
              </div>
            </article>

            <article className="ld-feature">
              <div className="ld-visual col" aria-hidden="true">
                <div>
                  <div className="ld-compare-top"><span>Outubro</span><span>R$ 2.410,00</span></div>
                  <div className="ld-compare-track"><span style={{ width: "91%", background: "#3A3F4B" }} /></div>
                </div>
                <div>
                  <div className="ld-compare-top"><span style={{ color: "var(--ink)" }}>Novembro</span><b style={{ color: "var(--negative-text)" }}>+9,9%</b></div>
                  <div className="ld-compare-track"><span style={{ width: "100%", background: "var(--accent)" }} /></div>
                </div>
              </div>
              <div>
                <h3>Compare com o mês passado</h3>
                <p>Veja se você está gastando mais ou menos que no mês anterior antes que vire surpresa na fatura.</p>
              </div>
            </article>

            <article className="ld-feature">
              <div className="ld-visual col" aria-hidden="true">
                {METHODS.map((m) => (
                  <div key={m.m} className={`ld-method m-${m.m}`}>
                    <span>{m.label}</span>
                    <div className="method-track"><span style={{ width: `${m.pct}%` }} /></div>
                  </div>
                ))}
              </div>
              <div>
                <h3>Veja para onde vai o dinheiro</h3>
                <p>PIX, cartão, boleto, dinheiro ou transferência: seus gastos separados por forma de pagamento.</p>
              </div>
            </article>

            <article className="ld-feature">
              <div className="ld-visual" aria-hidden="true">
                <div className="ld-avatars">
                  <span>AS</span>
                  <span style={{ background: "var(--accent-soft)", color: "var(--accent)" }}>JP</span>
                  <span style={{ background: "#1E2A33", color: "var(--m-pix)" }}>RL</span>
                </div>
                <span className="pill negative" style={{ fontSize: 14, padding: "8px 14px" }}>♥ 12</span>
              </div>
              <div>
                <h3>Compartilhe conquistas</h3>
                <p>Fechou o mês no azul? Publique, curta e comente com quem também está organizando a vida financeira.</p>
              </div>
            </article>
          </div>
        </section>

        <section id="como-funciona" className="ld-section ld-wrap">
          <div className="ld-eyebrow">Como funciona</div>
          <h2 className="ld-h2">Três passos. Menos de um minuto.</h2>
          <div className="ld-steps">
            <div className="ld-step">
              <div className="ld-step-n">01</div>
              <h3>Crie sua conta</h3>
              <p>Nome, e-mail e senha. Depois, conte qual é a sua renda média por mês.</p>
            </div>
            <div className="ld-step">
              <div className="ld-step-n">02</div>
              <h3>Lance seus gastos</h3>
              <p>Valor, forma de pagamento e, se quiser, se valeu a pena. Leva segundos.</p>
            </div>
            <div className="ld-step accent">
              <div className="ld-step-n">03</div>
              <h3>Acompanhe quanto resta</h3>
              <p>Veja quanto ainda sobra no mês. Em breve, você também vai receber avisos antes de o dinheiro acabar.</p>
            </div>
          </div>
        </section>

        <section id="duvidas" className="ld-section ld-wrap ld-faq">
          <div className="ld-faq-head">
            <div className="ld-eyebrow">Dúvidas</div>
            <h2 className="ld-h2">Perguntas frequentes</h2>
          </div>
          <div className="ld-faq-list">
            {FAQ.map((item, i) => (
              <details key={item.q} open={i === 0}>
                <summary>
                  {item.q}
                  <span className="ld-faq-plus" aria-hidden="true">+</span>
                </summary>
                <p>{item.a}</p>
              </details>
            ))}
          </div>
        </section>

        <section className="ld-section ld-wrap">
          <div className="ld-cta">
            <h2>Comece hoje e saiba quanto resta até o fim do mês.</h2>
            <Link to={startHref}>{user ? "Abrir meu painel" : "Criar conta grátis"}</Link>
          </div>
        </section>
      </main>

      <footer className="ld-footer ld-wrap">
        <span>
          <LogoMark size={22} tone="muted" />© {new Date().getFullYear()} FinancialBank · Feito por Sérgio Guilherme
        </span>
        <nav aria-label="Conta">
          <Link to="/login">Entrar</Link>
          <Link to="/registrar">Criar conta</Link>
        </nav>
      </footer>
    </div>
  );
}
