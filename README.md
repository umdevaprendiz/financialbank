<div align="center">

<img src="frontend/public/favicon.svg" width="84" alt="Logo do FinancialBank" />

# FinancialBank

**Seu dinheiro te avisa antes de acabar.**

Controle financeiro pessoal: cada pessoa tem o seu próprio painel, com seus gastos e sua renda.<br/>
API em Java com Spring Boot e front-end em React com interface 3D.

<br/>

![Java](https://img.shields.io/badge/Java-23-C8F25C?style=flat-square&logo=openjdk&logoColor=white&labelColor=111318)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4-C8F25C?style=flat-square&logo=springboot&logoColor=white&labelColor=111318)
![Spring Security](https://img.shields.io/badge/Spring_Security-6-C8F25C?style=flat-square&logo=springsecurity&logoColor=white&labelColor=111318)
![MySQL](https://img.shields.io/badge/MySQL-8-C8F25C?style=flat-square&logo=mysql&logoColor=white&labelColor=111318)
<br/>
![React](https://img.shields.io/badge/React-19-C8F25C?style=flat-square&logo=react&logoColor=white&labelColor=111318)
![TypeScript](https://img.shields.io/badge/TypeScript-6-C8F25C?style=flat-square&logo=typescript&logoColor=white&labelColor=111318)
![Vite](https://img.shields.io/badge/Vite-8-C8F25C?style=flat-square&logo=vite&logoColor=white&labelColor=111318)
![Docker](https://img.shields.io/badge/Docker-compose-C8F25C?style=flat-square&logo=docker&logoColor=white&labelColor=111318)
<br/>
![Status](https://img.shields.io/badge/status-em_desenvolvimento-F5B544?style=flat-square&labelColor=111318)
![Deploy](https://img.shields.io/badge/deploy-em_breve-7D8494?style=flat-square&labelColor=111318)

[Telas](#telas) · [Funcionalidades](#funcionalidades) · [Stack](#stack) · [Arquitetura](#arquitetura) · [Como rodar](#como-rodar) · [API](#api) · [Roadmap](#roadmap)

</div>

<br/>

<img src="docs/screenshots/inicio.png" alt="Tela inicial do FinancialBank com um celular em 3D e notificações de gastos" width="100%" />

## Sobre

O **FinancialBank** responde uma pergunta simples: *quanto ainda resta do meu dinheiro este mês?*

Você informa sua renda média, lança cada gasto em poucos segundos e o painel mostra quanto já foi, quanto sobra e quanto dá pra gastar por dia até o fim do mês. Cada gasto pode ser marcado como "valeu a pena" ou não, para você descobrir o que repetiria e o que foi impulso. Tudo é privado: cada conta enxerga apenas os próprios dados.

Por trás, o projeto é um laboratório de backend com problemas de banco de verdade: autenticação com sessão, controle de acesso por papéis, regras de negócio em camadas, validação, tratamento de erros e, em breve, eventos em tempo real.

## Telas

<table>
  <tr>
    <td colspan="2"><img src="docs/screenshots/painel.png" alt="Painel financeiro com saldo do mês, anel de orçamento, gastos por dia e por forma de pagamento" /></td>
  </tr>
  <tr>
    <td colspan="2" align="center"><sub><b>Painel financeiro</b>: saldo, orçamento, gastos por dia e por forma de pagamento</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/screenshots/entrar.png" alt="Tela de entrar com uma mesa isométrica, notebook e celular" /></td>
    <td width="50%"><img src="docs/screenshots/criar-conta.png" alt="Tela de criar conta com o formulário dentro de um celular em 3D" /></td>
  </tr>
  <tr>
    <td align="center"><sub><b>Entrar</b>: mesa isométrica com notebook e celular</sub></td>
    <td align="center"><sub><b>Criar conta</b>: o formulário fica dentro do celular 3D</sub></td>
  </tr>
</table>

> As telas usam dados de exemplo.

## Funcionalidades

### Finanças pessoais
- Renda média mensal, ajustável a qualquer momento
- Lançamento de gastos com valor, forma de pagamento (PIX, cartão, boleto, dinheiro e transferência), descrição e motivo
- **"Valeu a pena?"**: cada gasto pode ser marcado como sim, não ou não sei
- Saldo disponível do mês e percentual da renda já usado, num anel que muda de cor em 80% e 100%
- Quanto dá pra gastar por dia até o fim do mês
- Comparação com o mês anterior
- Gastos dos últimos 14 dias, gastos por forma de pagamento e total do que não valeu a pena

### Contas, transações e administração
- Contas com número gerado automaticamente
- Transações com filtros dinâmicos usando **JPA Specification**
- Área administrativa: listar, editar, bloquear, desbloquear e excluir usuários, além de um dashboard de métricas

### Segurança
- **Spring Security** com sessão guardada no banco (**Spring Session JDBC**)
- Senhas com **BCrypt**
- Controle de acesso por papéis: `ADMIN`, `MANAGER` e `USER`
- Dados isolados por usuário: toda rota usa quem está logado, nunca um id vindo do cliente
- Proteção **CSRF** em toda requisição que altera algo
- Id de sessão trocado no login e na troca de senha (contra fixação de sessão)
- Trocar a senha, ser bloqueado ou excluído encerra as sessões abertas em outros aparelhos
- Limite de tentativas: login por e-mail e por IP, cadastro por IP e troca de senha por conta
- Senha com 8 a 72 caracteres, letra e número, recusando senhas comuns
- Respostas da API só com DTOs: hash de senha e papel nunca saem do servidor
- Cookie de sessão `HttpOnly` e `SameSite=Lax` (e `Secure` no perfil de produção)
- Validação de entrada com **Bean Validation** e erros padronizados com `@RestControllerAdvice`

### Interface
- Tela inicial pública com celular em 3D e notificações flutuando
- Entrar e criar conta com cenas 3D feitas só com CSS, sem bibliotecas
- Painel responsivo: menu lateral no computador e barra de abas no celular
- Tema escuro "Noir + Lima" e respeito à preferência de reduzir movimento do sistema

## Stack

| Camada | Tecnologias |
|---|---|
| **Backend** | Java 23, Spring Boot 3.4 (Web, Data JPA, Validation, Security, Session JDBC), Lombok |
| **Banco de dados** | MySQL 8, migrations versionadas com **Flyway** |
| **Frontend** | React 19, TypeScript, Vite, React Router |
| **Interface 3D** | CSS 3D transforms (`perspective`, `preserve-3d`) |
| **Infra** | Docker, Docker Compose, GitHub Actions (CI) |

## Arquitetura

```mermaid
flowchart LR
    U([Usuário]) --> FE["Front-end<br/>React + Vite"]
    FE -->|REST + cookie de sessão| API["API<br/>Spring Boot"]
    API --> SEC{{"Spring Security"}}
    API --> DB[("MySQL 8")]
    SEC -.->|sessões| DB
    API -.->|em breve| K[["Kafka<br/>alertas de gasto"]]
```

O backend segue uma arquitetura em camadas: **controllers** recebem as requisições e validam os DTOs, **services** concentram as regras de negócio e **repositories** (Spring Data JPA) falam com o banco.

O schema do banco é versionado com **Flyway**: cada mudança é um script SQL numerado em `src/main/resources/db/migration`, aplicado automaticamente na subida da API. O Hibernate só confere se as entidades batem com o banco (`ddl-auto=validate`) e a API não sobe se não baterem.

<details>
<summary><b>Estrutura de pastas</b></summary>

```
financialbank/
├── src/main/java/com/example/financialbank/
│   ├── configuration/    # segurança, limite de login, dados iniciais
│   ├── controller/       # endpoints REST
│   ├── dto/              # objetos de entrada e saída
│   ├── enums/
│   ├── exception/        # tratamento global de erros
│   ├── model/            # entidades JPA
│   ├── repository/       # Spring Data JPA
│   ├── service/          # regras de negócio
│   ├── validation/       # regra de senha forte
│   └── Specification/    # filtros dinâmicos de transações
├── src/main/resources/db/migration/   # migrations do Flyway (V1, V2, ...)
├── frontend/             # React + TypeScript + Vite
│   └── src/
│       ├── api/          # cliente HTTP
│       ├── components/   # layout, logo, cenas 3D
│       ├── pages/        # início, entrar, criar conta, painel
│       └── styles/
├── docs/screenshots/
├── compose.yml           # MySQL + API para desenvolvimento
└── Dockerfile
```

</details>

## Como rodar

**Pré-requisitos:** Docker **ou** Java 23 com um MySQL 8, e Node.js 20.19+ (ou 22.12+) para o front-end.

```bash
git clone https://github.com/umdevaprendiz/financialbank.git
cd financialbank
```

### 1. Backend

A API lê estas variáveis de ambiente (modelo em [`.env.example`](.env.example)):

| Variável | Para que serve | Exemplo |
|---|---|---|
| `CHAVE_SQL_HOST` | Host e porta do MySQL | `localhost:3307` |
| `CHAVE_SQL_DB` | Nome do banco | `financialbank` |
| `CHAVE_SQL_USER` | Usuário do banco | `financialbank` |
| `CHAVE_SQL_PASSWORD` | Senha do banco | |
| `ADMIN_EMAIL` | E-mail do administrador criado na primeira execução | `admin@exemplo.com` |
| `ADMIN_PASSWORD` | Senha desse administrador | |
| `APP_CORS_ALLOWED_ORIGINS` | Origens do front liberadas no CORS, separadas por vírgula *(opcional em dev)* | `http://localhost:5173` |
| `SPRING_PROFILES_ACTIVE` | Use `prod` no deploy | `prod` |

**Com Docker:** preencha as variáveis do serviço `app` em [`compose.yml`](compose.yml). Para usar o MySQL do próprio compose, use `CHAVE_SQL_HOST=mysql:3306` e as credenciais definidas no serviço `mysql`. Depois:

```bash
docker compose up --build
```

**Sem Docker:** defina as variáveis no terminal ou na sua IDE e rode:

```bash
./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080`. Na primeira subida o Flyway cria as tabelas sozinho; num banco que já existia antes dele, só aplica o que falta.

### 2. Front-end

Crie o arquivo `frontend/.env.local` apontando para a API:

```env
VITE_API_BASE_URL=http://localhost:8080
```

Depois:

```bash
cd frontend
npm install
npm run dev
```

Acesse `http://localhost:5173`. Essa é a origem liberada no CORS da API.

## API

Todas as rotas exigem sessão, exceto cadastro, login e o token CSRF. As rotas `/admin/**` exigem o papel `ADMIN`.

Toda requisição que altera algo (`POST`, `PUT`, `PATCH`, `DELETE`) precisa do header `X-CSRF-TOKEN`. O token vem de `GET /api/auth/csrf` e muda a cada login e logout.

| Área | Método e rota | Descrição |
|---|---|---|
| **Conta** | `GET /api/auth/csrf` | Token CSRF da sessão *(pública)* |
| | `POST /auth/register` | Cria uma conta *(pública)* |
| | `POST /api/auth/login` | Entra e cria a sessão *(pública)* |
| | `POST /api/auth/logout` | Encerra a sessão |
| | `GET /api/auth/me` | Dados de quem está logado |
| | `PUT /api/account/password` | Troca a senha e encerra as sessões nos outros aparelhos |
| **Finanças** | `GET` / `PUT /api/finance/income` | Lê ou atualiza a renda média |
| | `POST` / `GET /api/finance/expenses` | Lança um gasto ou lista o histórico |
| | `GET /api/finance/expenses/not-worth-it` | Gastos marcados como "não valeu a pena" |
| | `GET /api/finance/summary` | Resumo do mês: gasto, sobra, % da renda, comparação e formas de pagamento |
| **Contas** | `GET /api/dashboard/balances` · `GET /api/dashboard/transactions` | Saldos e transações recentes |
| **Admin** | `GET /admin/users` · `PUT` / `DELETE /admin/users/{id}` | Gerencia usuários |
| | `PATCH /admin/user/{id}/bloquear` · `/desbloquear` | Bloqueia ou desbloqueia |
| | `GET /admin/dashboard` | Métricas gerais |

<details>
<summary><b>Exemplo: lançar um gasto</b></summary>

```http
POST /api/finance/expenses
Content-Type: application/json
X-CSRF-TOKEN: <token de GET /api/auth/csrf>

{
  "amount": 48.90,
  "paymentMethod": "PIX",
  "description": "Almoço com o time",
  "worthIt": true,
  "reason": "Valeu pela conversa"
}
```

`paymentMethod` aceita `PIX`, `CARTAO`, `BOLETO`, `DINHEIRO` ou `TRANSFERENCIA`. `worthIt` pode ser `true`, `false` ou `null`.

</details>

## Deploy

> **Em breve.** A plataforma de hospedagem está sendo definida.

Checklist para quando o projeto for publicado:

- [ ] Rodar a API com `SPRING_PROFILES_ACTIVE=prod` (cookie `Secure`, sem SQL no log, IP real atrás de proxy)
- [ ] Definir `APP_CORS_ALLOWED_ORIGINS` com a URL pública do front-end (no perfil `prod` a API não sobe sem ela)
- [ ] Servir front e API no mesmo site (ex.: `app.dominio.com` e `api.dominio.com`), por causa do cookie `SameSite=Lax`
- [ ] Configurar a hospedagem do front-end para redirecionar todas as rotas para o `index.html`
- [ ] Definir `VITE_API_BASE_URL` com a URL pública da API no build do front-end

## Roadmap

- [x] Painel financeiro com renda, gastos e "valeu a pena?"
- [x] Removida a rede social: o app agora é um painel pessoal e privado
- [x] Dados isolados por usuário: cada pessoa só acessa os próprios gastos e a própria renda
- [x] Segurança reforçada: CSRF, troca de sessão no login, limites de tentativa e senha forte
- [x] Validação com Bean Validation e tratamento global de erros
- [x] Novo front-end com tela inicial pública e interface 3D
- [ ] Alertas de gasto em tempo real com **Apache Kafka**
- [ ] Deploy público
- [ ] Testes automatizados com JUnit 5 e Mockito
- [ ] Documentação da API com OpenAPI/Swagger
- [ ] Paginação nas listagens

## Autor

**Sérgio Guilherme**, estudante de Ciência da Computação na UFPB e desenvolvedor backend Java/Spring Boot.

[![GitHub](https://img.shields.io/badge/GitHub-umdevaprendiz-C8F25C?style=flat-square&logo=github&logoColor=white&labelColor=111318)](https://github.com/umdevaprendiz)
[![E-mail](https://img.shields.io/badge/E--mail-sergiodeveloperprofissional27@gmail.com-C8F25C?style=flat-square&logo=gmail&logoColor=white&labelColor=111318)](mailto:sergiodeveloperprofissional27@gmail.com)

<br/>

<div align="center">
  <img src="frontend/public/favicon.svg" width="28" alt="" /><br/>
  <sub>Projeto em evolução constante, feito como parte do meu portfólio.</sub>
</div>
