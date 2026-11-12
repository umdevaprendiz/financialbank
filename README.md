<div align="center">

<img src="frontend/public/favicon.svg" width="84" alt="Logo do FinancialBank" />

# FinancialBank

**Seu dinheiro te avisa antes de acabar.**

Controle financeiro pessoal com rede social, construído como um banco digital de estudo.<br/>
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

Você informa sua renda média, lança cada gasto em poucos segundos e o painel mostra quanto já foi, quanto sobra e quanto dá pra gastar por dia até o fim do mês. Cada gasto pode ser marcado como "valeu a pena" ou não, para você descobrir o que repetiria e o que foi impulso. E dá pra compartilhar conquistas, como o primeiro mês fechando no azul, numa rede social integrada.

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

### Rede social
- Perfil com nome de exibição, bio e foto
- Posts com foto e legenda, feed, curtidas e comentários

### Contas, transações e administração
- Contas com número gerado automaticamente
- Transações com filtros dinâmicos usando **JPA Specification**
- Área administrativa: listar, editar, bloquear, desbloquear e excluir usuários, além de um dashboard de métricas

### Segurança
- **Spring Security** com sessão guardada no banco (**Spring Session JDBC**)
- Senhas com **BCrypt**
- Controle de acesso por papéis: `ADMIN`, `MANAGER` e `USER`
- Limite de 5 tentativas de login a cada 15 minutos
- Cookie de sessão `HttpOnly` e `SameSite=Lax`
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
| **Banco de dados** | MySQL 8 |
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
│   └── Specification/    # filtros dinâmicos de transações
├── frontend/             # React + TypeScript + Vite
│   └── src/
│       ├── api/          # cliente HTTP
│       ├── components/   # layout, logo, cenas 3D
│       ├── pages/        # início, entrar, criar conta, painel, feed, perfil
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

**Com Docker:** preencha as variáveis do serviço `app` em [`compose.yml`](compose.yml). Para usar o MySQL do próprio compose, use `CHAVE_SQL_HOST=mysql:3306` e as credenciais definidas no serviço `mysql`. Depois:

```bash
docker compose up --build
```

**Sem Docker:** defina as variáveis no terminal ou na sua IDE e rode:

```bash
./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080`.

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

Todas as rotas exigem sessão, exceto cadastro e login. As rotas `/admin/**` exigem o papel `ADMIN`.

| Área | Método e rota | Descrição |
|---|---|---|
| **Conta** | `POST /auth/register` | Cria uma conta *(pública)* |
| | `POST /api/auth/login` | Entra e cria a sessão *(pública)* |
| | `POST /api/auth/logout` | Encerra a sessão |
| | `GET /api/auth/me` | Dados de quem está logado |
| **Finanças** | `GET` / `PUT /api/finance/income` | Lê ou atualiza a renda média |
| | `POST` / `GET /api/finance/expenses` | Lança um gasto ou lista o histórico |
| | `GET /api/finance/expenses/not-worth-it` | Gastos marcados como "não valeu a pena" |
| | `GET /api/finance/summary` | Resumo do mês: gasto, sobra, % da renda, comparação e formas de pagamento |
| **Social** | `GET` / `PUT /api/social/profile/me` | Lê ou edita o próprio perfil |
| | `GET /api/social/profile/{handle}` | Perfil de outra pessoa |
| | `POST /api/social/posts` · `GET /api/social/posts/feed` | Publica um post ou lê o feed |
| | `POST /api/social/posts/{id}/like` | Curte ou descurte |
| | `POST` / `GET /api/social/posts/{id}/comments` | Comenta ou lista comentários |
| **Contas** | `GET /api/dashboard/balances` · `GET /api/dashboard/transactions` | Saldos e transações recentes |
| **Admin** | `GET /admin/users` · `PUT` / `DELETE /admin/users/{id}` | Gerencia usuários |
| | `PATCH /admin/user/{id}/bloquear` · `/desbloquear` | Bloqueia ou desbloqueia |
| | `GET /admin/dashboard` | Métricas gerais |

<details>
<summary><b>Exemplo: lançar um gasto</b></summary>

```http
POST /api/finance/expenses
Content-Type: application/json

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

- [ ] Adicionar a URL pública do front-end ao CORS em `SecurityConfig`
- [ ] Ativar `server.servlet.session.cookie.secure=true` (exige HTTPS)
- [ ] Configurar a hospedagem do front-end para redirecionar todas as rotas para o `index.html`
- [ ] Definir `VITE_API_BASE_URL` com a URL pública da API no build do front-end

## Roadmap

- [x] Painel financeiro com renda, gastos e "valeu a pena?"
- [x] Rede social com posts, curtidas e comentários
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
