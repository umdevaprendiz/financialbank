import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import { Wordmark } from "../components/Logo";

const UPDATED_AT = "29 de novembro de 2026";

function LegalLayout({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="legal-page">
      <header className="legal-header">
        <Link to="/" aria-label="FinancialBank, início"><Wordmark size={26} /></Link>
        <nav aria-label="Documentos">
          <Link to="/privacidade">Privacidade</Link>
          <Link to="/termos">Termos de uso</Link>
        </nav>
      </header>
      <main className="legal">
        <h1>{title}</h1>
        <p className="meta">Atualizado em {UPDATED_AT}</p>
        {children}
      </main>
    </div>
  );
}

export function PrivacyPage() {
  return (
    <LegalLayout title="Política de Privacidade">
      <p>
        Esta política explica quais dados o FinancialBank guarda, por que e o que você pode fazer com eles,
        conforme a Lei Geral de Proteção de Dados (Lei 13.709/2018, LGPD).
      </p>

      <h2>Quais dados guardamos</h2>
      <ul>
        <li><strong>Cadastro:</strong> nome, e-mail, data de nascimento e, se você escolher, a cor do seu personagem. A senha nunca é guardada como texto: só um código (hash) que não dá para reverter.</li>
        <li><strong>O que você lança:</strong> renda média, gastos (valor, forma de pagamento, descrição, categoria, dia, se valeu a pena e o motivo), categorias, orçamentos e gastos recorrentes.</li>
        <li><strong>O que o app gera:</strong> avisos (notificações), resumos dos meses fechados e a data em que você aceitou estes termos.</li>
        <li><strong>Para segurança:</strong> o endereço IP de quem entra, cria conta, erra a senha ou faz muitas alterações seguidas é usado para limitar tentativas repetidas e fica no registro de segurança do servidor (log), com o horário e o tipo de tentativa. O e-mail aparece nele mascarado (an***@gmail.com) e a senha nunca é registrada. O IP não é gravado no banco de dados.</li>
      </ul>

      <h2>Para que usamos</h2>
      <ul>
        <li>Mostrar quanto você gastou, com o quê e quanto resta no mês; calcular resumos, observações e avisos.</li>
        <li>Proteger sua conta (limite de tentativas de login, sessões encerradas ao trocar a senha).</li>
      </ul>
      <p>
        Não pedimos dados bancários, não conectamos com o seu banco, não vendemos dados e não usamos seus dados para publicidade.
      </p>

      <h2>Base legal</h2>
      <p>
        Os dados são tratados para prestar o serviço que você pediu ao criar a conta (execução de contrato, art. 7º, V da LGPD)
        e, no caso da proteção contra tentativas abusivas, por legítimo interesse em manter o serviço seguro (art. 7º, IX).
      </p>

      <h2>Cookies</h2>
      <p>
        Usamos um único cookie, o de sessão, que mantém você conectado. Ele é essencial para o app funcionar.
        Não há cookies de rastreamento, de análise ou de publicidade, e nenhum recurso do site é carregado de terceiros.
      </p>

      <h2>Com quem os dados ficam</h2>
      <p>
        Só com quem é necessário para o serviço funcionar: a empresa de hospedagem onde o app roda.
        Ela atua em nosso nome e não usa os dados para outros fins. O FinancialBank não manda e-mails.
      </p>

      <h2>Por quanto tempo</h2>
      <p>
        Enquanto a sua conta existir. Ao excluir a conta, todos os dados ligados a ela (gastos, categorias, orçamentos,
        recorrentes, avisos e resumos) são apagados na hora, sem período de espera. A cópia de segurança do banco,
        feita uma vez por dia para não perder nada numa falha do servidor, guarda cada dia por até 14 dias: depois
        disso, não sobra nenhuma cópia dos dados de uma conta excluída. Os registros técnicos de processamento
        (que levam só o número da conta e os valores, sem nome nem e-mail) também somem sozinhos em até 7 dias.
      </p>
      <p>
        O registro de segurança do servidor não fica para sempre: os registros mais antigos são apagados
        automaticamente conforme os novos entram.
      </p>

      <h2>Seus direitos</h2>
      <ul>
        <li><strong>Acesso e portabilidade:</strong> na página <Link to="/conta">Conta</Link>, “Baixar meus dados” gera um arquivo com tudo o que guardamos sobre você.</li>
        <li><strong>Correção:</strong> nome e todos os lançamentos podem ser editados no próprio app.</li>
        <li><strong>Exclusão:</strong> na página <Link to="/conta">Conta</Link>, “Excluir conta” apaga a conta e os dados de vez.</li>
        <li><strong>Informação e revogação:</strong> esta página descreve tudo o que é feito com os seus dados, e você pode deixar de usar o serviço e excluir a conta a qualquer momento.</li>
      </ul>

      <h2>Segurança</h2>
      <p>
        Senhas com hash (BCrypt), conexão protegida (HTTPS) em produção, proteção contra requisições forjadas (CSRF),
        limite de tentativas de login, registro das tentativas suspeitas e cópia de segurança diária do banco. Nenhum sistema é 100% seguro, mas tratamos os seus dados com o cuidado que eles merecem.
      </p>

      <h2>Mudanças nesta política</h2>
      <p>Se esta política mudar, a data no topo é atualizada e avisamos no app quando a mudança for relevante.</p>
    </LegalLayout>
  );
}

export function TermsPage() {
  return (
    <LegalLayout title="Termos de Uso">
      <p>Ao criar uma conta no FinancialBank, você concorda com estes termos.</p>

      <h2>O que é o serviço</h2>
      <p>
        O FinancialBank é uma ferramenta gratuita para organizar gastos pessoais: você lança o que gastou e o app mostra
        resumos, gráficos, observações e avisos. Ele não é um banco nem uma instituição financeira, não movimenta dinheiro
        e não oferece consultoria financeira. As observações automáticas são informativas.
      </p>

      <h2>Sua conta</h2>
      <ul>
        <li>Use um e-mail seu e uma senha que só você conheça. Você é responsável pelo que for feito com a sua conta.</li>
        <li>Os dados que você lança são seus. Você pode baixá-los ou apagá-los a qualquer momento, como explica a <Link to="/privacidade">Política de Privacidade</Link>.</li>
      </ul>

      <h2>Uso permitido</h2>
      <p>
        Não é permitido tentar acessar contas de outras pessoas, sobrecarregar o serviço de propósito, explorar falhas
        de segurança ou usar o app para fins ilegais. Contas que fizerem isso podem ser bloqueadas.
      </p>

      <h2>Disponibilidade</h2>
      <p>
        O serviço é oferecido como está, sem garantia de funcionamento ininterrupto. Fazemos o possível para manter tudo
        no ar e os dados seguros; recomendamos baixar uma cópia dos seus dados de vez em quando.
      </p>

      <h2>Encerramento</h2>
      <p>Você pode excluir sua conta quando quiser, pela página Conta. Os dados são apagados na hora.</p>

      <h2>Mudanças e lei aplicável</h2>
      <p>
        Estes termos podem mudar; a data no topo indica a versão atual. Valem as leis brasileiras, incluindo o Código de
        Defesa do Consumidor e a LGPD.
      </p>
    </LegalLayout>
  );
}
