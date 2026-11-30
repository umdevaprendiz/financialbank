<div align="center">

<img src="frontend/public/favicon.svg" width="84" alt="Logo do FinancialBank" />

# FinancialBank

**Seu dinheiro te avisa antes de acabar.**

Controle financeiro pessoal: cada pessoa tem o seu próprio painel, com seus gastos e sua renda.<br/>
API em Java com Spring Boot e front-end em React com interface 3D.

### 🔗 [financialbank.techoverdrive.com.br](https://financialbank.techoverdrive.com.br)

<br/>

![Java](https://img.shields.io/badge/Java-25-C8F25C?style=flat-square&logo=openjdk&logoColor=white&labelColor=111318)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2-C8F25C?style=flat-square&logo=springboot&logoColor=white&labelColor=111318)
![Spring Security](https://img.shields.io/badge/Spring_Security-7-C8F25C?style=flat-square&logo=springsecurity&logoColor=white&labelColor=111318)
![MySQL](https://img.shields.io/badge/MySQL-8.4-C8F25C?style=flat-square&logo=mysql&logoColor=white&labelColor=111318)
<br/>
![React](https://img.shields.io/badge/React-19-C8F25C?style=flat-square&logo=react&logoColor=white&labelColor=111318)
![TypeScript](https://img.shields.io/badge/TypeScript-6-C8F25C?style=flat-square&logo=typescript&logoColor=white&labelColor=111318)
![Vite](https://img.shields.io/badge/Vite-8-C8F25C?style=flat-square&logo=vite&logoColor=white&labelColor=111318)
![Kafka](https://img.shields.io/badge/Apache_Kafka-KRaft-C8F25C?style=flat-square&logo=apachekafka&logoColor=white&labelColor=111318)
![Docker](https://img.shields.io/badge/Docker-compose-C8F25C?style=flat-square&logo=docker&logoColor=white&labelColor=111318)
<br/>
[![Status](https://img.shields.io/badge/status-no_ar-C8F25C?style=flat-square&labelColor=111318)](https://financialbank.techoverdrive.com.br)
[![Deploy](https://img.shields.io/badge/deploy-Coolify-C8F25C?style=flat-square&labelColor=111318)](#deploy)

[Telas](#telas) · [Funcionalidades](#funcionalidades) · [Stack](#stack) · [Arquitetura](#arquitetura) · [Como rodar](#como-rodar) · [API](#api) · [Roadmap](#roadmap)

</div>

<br/>

<img src="docs/screenshots/inicio.png" alt="Tela inicial do FinancialBank com um celular em 3D e notificações de gastos" width="100%" />

## Sobre

O projeto está **no ar**: acesse [financialbank.techoverdrive.com.br](https://financialbank.techoverdrive.com.br), crie sua conta e comece a lançar seus gastos.

O **FinancialBank** responde uma pergunta simples: *quanto ainda resta do meu dinheiro este mês?*

Você informa sua renda média, lança cada gasto em poucos segundos e o painel mostra quanto já foi, quanto sobra e quanto dá pra gastar por dia até o fim do mês. Cada gasto tem categoria (sugerida pela descrição), pode ser marcado como "valeu a pena" ou não, e entra em orçamentos, observações automáticas e no resumo de fechamento do mês. Quando o mês aperta, um aviso chega na hora. Tudo é privado: cada conta enxerga apenas os próprios dados.

Por trás, o projeto é um laboratório de backend com problemas de banco de verdade: autenticação com sessão, controle de acesso por papéis, regras de negócio em camadas, validação, tratamento de erros e uma orquestração de eventos com **Kafka** (outbox transacional, consumidores idempotentes, novas tentativas e dead letter).

## Telas

<table>
  <tr>
    <td colspan="2"><img src="docs/screenshots/painel.png" alt="Painel financeiro com saldo do mês, anel da renda usada, projeção do mês, gastos por dia e por categoria" /></td>
  </tr>
  <tr>
    <td colspan="2" align="center"><sub><b>Painel financeiro</b>: saldo, % da renda, projeção do mês, gastos por dia e por categoria</sub></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/screenshots/gastos.png" alt="Página Gastos com totais do período, gráfico por dia, categorias e evolução de 6 meses" /></td>
    <td width="50%"><img src="docs/screenshots/orcamentos.png" alt="Categorias com barras de orçamento mensal, uma delas estourada" /></td>
  </tr>
  <tr>
    <td align="center"><sub><b>Gastos</b>: semana, mês ou período, por categoria e evolução</sub></td>
    <td align="center"><sub><b>Orçamentos</b>: limite por categoria com aviso aos 80%</sub></td>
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
- Lançamento de gastos com valor, dia, forma de pagamento (PIX, cartão, boleto, dinheiro e transferência), categoria, descrição e motivo; dá para editar e excluir
- **Categorias** próprias (8 padrão, com cor e ícone) e **sugestão de categoria** pela descrição, aprendendo com o que você já lançou
- **"Valeu a pena?"**: cada gasto pode ser marcado como sim, não ou não sei
- Saldo do mês e percentual da renda já usado, num anel que muda de cor em 80% e 100%
- Quanto dá pra gastar por dia até o fim do mês e **projeção** de quanto o mês vai fechar no ritmo atual
- Meses anteriores com o mesmo painel; histórico paginado com busca e filtros (categoria, forma de pagamento, "valeu a pena")
- Página **Gastos**: semana, mês ou período escolhido, por categoria e forma de pagamento, evolução dos últimos 6 meses e maiores gastos
- **Orçamento por categoria** com aviso ao chegar a 80% e ao estourar
- **Gastos recorrentes** (aluguel, assinaturas): lançados sozinhos no vencimento, com lembrete alguns dias antes
- **Observações automáticas** do mês ("+32% com delivery", onde mais saiu dinheiro, o que não valeu a pena)
- **Fechamento do mês**: na virada, um resumo guardado e um aviso com o balanço

### Notificações
- Central de notificações com lidas e não lidas
- Avisos **em tempo real** (Server-Sent Events): o sino acende e um aviso aparece sem recarregar a página
- Alertas de renda (80% e 100%), de orçamento, de recorrentes e de fechamento do mês, cada um uma vez só

### Conta e privacidade (LGPD)
- Página Conta: trocar nome e senha, **baixar todos os seus dados** (JSON) e **excluir a conta** de vez
- Política de Privacidade e Termos de Uso, com aceite no cadastro
- Nenhum recurso de terceiros no site (fontes servidas pelo próprio app) e nenhum cookie além do de sessão

### Segurança
- **Spring Security** com sessão guardada no banco (**Spring Session JDBC**)
- Senhas com **BCrypt**
- Dados isolados por usuário: toda rota usa quem está logado, nunca um id vindo do cliente
- Proteção **CSRF** em toda requisição que altera algo
- Id de sessão trocado no login e na troca de senha (contra fixação de sessão)
- Trocar a senha, ser bloqueado ou excluído encerra as sessões abertas em outros aparelhos
- Limite de tentativas: login por e-mail e por IP, cadastro por IP, conferência de senha por conta (trocar senha, excluir conta) e um limite geral de gravações por conta (60 por minuto, 1000 por dia) contra quem tenta encher o banco
- **Registro de segurança** (logger `financialbank.security`): senha errada, limite atingido, token CSRF recusado, acesso negado, troca de senha e exclusão de conta, com IP e e-mail mascarado (`an***@gmail.com`), nunca a senha
- Senha com 8 a 72 caracteres, letra e número, recusando senhas comuns
- Respostas da API só com DTOs: o hash da senha nunca sai do servidor
- Cookie de sessão `HttpOnly` e `SameSite=Lax` (e `Secure` no perfil de produção)
- Validação de entrada com **Bean Validation** e erros padronizados com `@RestControllerAdvice` (404, 405, 415 e 400 com o status certo, nunca 500 por requisição mal feita)
- Atrás de proxy, o limite por IP usa o IP real do cliente: um `X-Forwarded-For` inventado não fura o limite
- Containers sem root, sem privilégios extras do kernel e com sistema de arquivos só leitura; headers de segurança no nginx (CSP sem nenhuma origem externa, HSTS quando o acesso chega por HTTPS, `X-Frame-Options`, COOP, `nosniff`)
- Dependências vigiadas: Dependabot toda semana e `npm audit` no CI
- Logs em JSON no perfil de produção, com `requestId` (o mesmo do nginx) e o id do usuário em cada linha

### Interface
- Tela inicial pública com celular em 3D e notificações flutuando
- Entrar e criar conta com cenas 3D feitas só com CSS, sem bibliotecas
- Painel responsivo: menu lateral no computador e barra de abas no celular
- Gráficos próprios (sem biblioteca) com tooltip e tabela para leitores de tela; cores das categorias validadas para daltonismo
- Tema escuro "Noir + Lima" e respeito à preferência de reduzir movimento do sistema

## Stack

| Camada | Tecnologias |
|---|---|
| **Backend** | Java 25, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Security, Session JDBC, Actuator, Mail), Lombok |
| **Eventos** | Apache Kafka (KRaft), Spring Kafka, outbox transacional |
| **Banco de dados** | MySQL 8.4, migrations versionadas com **Flyway** |
| **Frontend** | React 19, TypeScript, Vite, React Router, Server-Sent Events |
| **Interface 3D** | CSS 3D transforms (`perspective`, `preserve-3d`) |
| **Testes** | JUnit 5, Mockito, MockMvc, **Testcontainers** (Kafka), Vitest e Testing Library |
| **Documentação** | OpenAPI 3 com springdoc (Swagger UI) |
| **Infra** | Docker (API + nginx), Docker Compose (MySQL, Kafka, Kafka UI), GitHub Actions (testes, build e compose) |

## Arquitetura

```mermaid
flowchart LR
    U([Usuário]) --> NG["nginx<br/>site React + /api"]
    NG -->|/api + cookie de sessão| API["API<br/>Spring Boot"]
    NG -.->|notificações ao vivo via SSE| API
    API --> DB[("MySQL 8<br/>dados + outbox")]
    API -->|relay do outbox| K[["Kafka<br/>financialbank.events"]]
    K -->|um consumer group por consumidor| C["Consumidores<br/>projeção · alertas · fechamento"]
    C --> DB
```

O navegador só conversa com o nginx: ele entrega o site (React) e repassa `/api` para a API. Site e API ficam na mesma origem, então não há CORS para configurar e o cookie de sessão funciona sem ajuste. Em desenvolvimento, o Vite faz o mesmo papel do nginx.

O backend segue uma arquitetura em camadas: **controllers** recebem as requisições e validam os DTOs, **services** concentram as regras de negócio e **repositories** (Spring Data JPA) falam com o banco.

### Eventos com Kafka

Cada mudança relevante (gasto lançado, editado ou apagado, renda alterada, orçamento definido, mês fechado) vira um **evento de domínio**:

1. **Outbox transacional:** o service grava o evento na tabela `outbox_events` na **mesma transação** da mudança. Nunca existe gasto salvo sem evento, nem evento de algo que não foi salvo.
2. **Relay:** logo depois do commit (e a cada poucos segundos, por garantia), o relay lê o outbox em ordem e publica no tópico `financialbank.events`, com o id do usuário como chave: os eventos de uma pessoa ficam na mesma partição e chegam na ordem certa.
3. **Consumidores:** cada um tem o seu consumer group, então um travado não atrasa os outros:
   - `monthly-totals`: mantém a projeção `monthly_category_totals` (read model) usada na evolução mensal
   - `spending-alerts`: avisos de 80% e 100% da renda e do orçamento por categoria
   - `month-closed-notifier`: aviso de fechamento do mês
4. **Idempotência:** cada consumidor anota em `processed_events` o que já processou, na mesma transação do efeito. Entrega repetida (retry, rebalance, relay de novo) não duplica nada.
5. **Falhas:** 3 novas tentativas com espera crescente e, depois, o evento vai para o **dead letter topic** `financialbank.events.dlt`, sem travar a partição.

Sem Kafka (rodando pela IDE ou nos testes), o mesmo caminho funciona com o **transporte local**: o relay entrega os eventos aos mesmos consumidores, dentro da própria API, com a mesma idempotência e novas tentativas com espera. Basta `APP_EVENTS_TRANSPORT=local` (o padrão); o compose usa `kafka`.

O schema do banco é versionado com **Flyway**: cada mudança é um script SQL numerado em `src/main/resources/db/migration`, aplicado automaticamente na subida da API. O Hibernate só confere se as entidades batem com o banco (`ddl-auto=validate`) e a API não sobe se não baterem.

<details>
<summary><b>Estrutura de pastas</b></summary>

```
financialbank/
├── src/main/java/com/example/financialbank/
│   ├── configuration/    # configuração do Spring: segurança, CORS, logs, relógio/fuso, OpenAPI
│   ├── controller/       # endpoints REST
│   ├── dto/
│   │   ├── request/      # o que o front manda (validado com Bean Validation)
│   │   └── response/     # o que a API devolve (nunca a entidade)
│   ├── enums/            # valores fixos: forma de pagamento, ícone de categoria...
│   ├── events/           # outbox, relay, transporte (local/Kafka), consumidores, projeção
│   ├── exception/        # tratamento global de erros
│   ├── model/            # entidades JPA
│   ├── repository/       # Spring Data JPA
│   ├── security/         # limite de tentativas, registro de segurança, encerramento de sessões
│   ├── service/          # regras de negócio (alerts/: consumidores de alertas)
│   ├── util/             # formatação de dinheiro, porcentagem e mês
│   └── validation/       # regra de senha forte
├── src/main/resources/db/migration/   # migrations do Flyway (V1, V2, ...)
├── frontend/             # React + TypeScript + Vite
│   ├── nginx/            # config do nginx da imagem do site
│   ├── Dockerfile
│   └── src/
│       ├── api/          # cliente HTTP (CSRF, sessão expirada)
│       ├── components/   # layout, gráficos, formulários, sino de notificações, cenas 3D
│       ├── context/      # sessão e notificações (SSE)
│       ├── pages/        # início, entrar, criar conta, finanças, gastos, orçamentos, recorrentes, conta, LGPD
│       └── styles/
├── docs/screenshots/
├── deploy/backup/       # imagem do backup diário do banco (produção)
├── compose.yml           # MySQL + Kafka + API + site, tudo com um comando (local)
├── compose.prod.yml      # o mesmo app para produção (sem portas, com backup), usado no Coolify
├── .env.example          # modelo das variáveis (copie para .env)
└── Dockerfile            # imagem da API
```

</details>

## Como rodar

**Pré-requisitos:** Docker. Para desenvolver fora do Docker: Java 25 e Node.js 20.19+ (ou 22.12+).

```bash
git clone https://github.com/umdevaprendiz/financialbank.git
cd financialbank
cp .env.example .env   # e preencha o banco, o usuário e as senhas
```

### Variáveis de ambiente

Tudo fica no arquivo `.env` (modelo comentado em [`.env.example`](.env.example)). O docker compose lê esse arquivo, e a API também lê quando roda fora do Docker.

| Variável | Para que serve | Exemplo |
|---|---|---|
| `CHAVE_SQL_DB` | Nome do banco | `financialbank` |
| `CHAVE_SQL_USER` | Usuário do banco | `financialbank` |
| `CHAVE_SQL_PASSWORD` | Senha do usuário do banco *(obrigatória)* | |
| `CHAVE_SQL_ROOT_PASSWORD` | Senha do root do MySQL do compose *(obrigatória)* | |
| `CHAVE_SQL_HOST` | Host e porta do MySQL quando a API roda fora do Docker | `localhost:3307` |
| `APP_CORS_ALLOWED_ORIGINS` | Endereço que o navegador usa para abrir o app | `http://localhost:8081` |
| `FRONT_PORT` | Porta do site no compose | `8081` |
| `APP_TIME_ZONE` | Fuso para datar gastos e virar o mês *(opcional)* | `America/Sao_Paulo` |
| `APP_COOKIE_SECURE` | Cookie de sessão só por HTTPS *(opcional, deixe `true`)* | `true` |
| `APP_EVENTS_TRANSPORT` | `local` (padrão fora do Docker) ou `kafka` (o compose já usa) | `local` |

### Com Docker (o app inteiro)

```bash
docker compose up -d --build
```

Acesse `http://localhost:8081`. O compose sobe o MySQL, o Kafka, a API (perfil `prod`) e o site (nginx), cada um com health check, na ordem certa. Na primeira subida o Flyway cria as tabelas sozinho; num banco que já existia antes dele, só aplica o que falta.

O Kafka UI fica num perfil à parte:

```bash
docker compose --profile ferramentas up -d
```

Ele abre em `http://localhost:8090`, com tópicos, mensagens, consumer groups e o dead letter topic.

### Desenvolvendo (API e front fora do Docker)

```bash
docker compose up -d mysql   # só o banco, em localhost:3307
./mvnw spring-boot:run       # API em http://localhost:8080 (lê o .env)

cd frontend
npm install
npm run dev                  # site em http://localhost:5173
```

O Vite repassa `/api` para `http://localhost:8080`, como o nginx faz em produção.

Fora do Docker os eventos usam o transporte local (sem Kafka). Para usar o Kafka do compose pela IDE: `APP_EVENTS_TRANSPORT=kafka` e `SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9094`.

A documentação interativa da API fica em `http://localhost:8080/api/docs/ui` (desligada no perfil `prod`).

### Testes

```bash
./mvnw verify          # API: unidade + integração com MySQL (CHAVE_SQL_*) e Kafka via Testcontainers (precisa de Docker)
cd frontend && npm test  # front: Vitest + Testing Library
```

## API

Todas as rotas exigem sessão, exceto cadastro, login e o token CSRF. A lista completa, com os formatos de entrada e saída, está na documentação OpenAPI (`/api/docs/ui` em desenvolvimento).

Toda requisição que altera algo (`POST`, `PUT`, `PATCH`, `DELETE`) precisa do header `X-CSRF-TOKEN`. O token vem de `GET /api/auth/csrf` e muda a cada login e logout.

| Área | Método e rota | Descrição |
|---|---|---|
| **Conta** | `GET /api/auth/csrf` | Token CSRF da sessão *(pública)* |
| | `POST /api/auth/register` | Cria uma conta *(pública)* |
| | `POST /api/auth/login` | Entra e cria a sessão *(pública)* |
| | `POST /api/auth/logout` | Encerra a sessão |
| | `GET /api/auth/me` | Dados de quem está logado |
| | `GET /api/account` · `PUT /api/account/profile` | Perfil |
| | `PUT /api/account/password` | Troca a senha e encerra as sessões nos outros aparelhos |
| | `GET /api/account/export` · `DELETE /api/account` | Cópia de todos os dados (JSON) e exclusão da conta |
| **Finanças** | `GET` / `PUT /api/finance/income` | Lê ou atualiza a renda média |
| | `POST /api/finance/expenses` · `PUT` / `DELETE /api/finance/expenses/{id}` | Lança, edita ou exclui um gasto |
| | `GET /api/finance/expenses` | Histórico paginado (`month`, `category`, `method`, `worthIt`, `q`, `page`, `size`) |
| | `GET /api/finance/summary?month=` | Resumo do mês: gasto, sobra, % da renda, projeção, por dia, categoria e forma de pagamento |
| | `GET /api/finance/spending?from=&to=` · `GET /api/finance/spending/evolution` | Gastos de um período e evolução mensal |
| | `GET /api/finance/insights?month=` · `GET /api/finance/month-summaries` | Observações do mês e resumos de fechamento |
| | `/api/finance/categories` | Categorias (CRUD) e `GET .../suggestion?description=` |
| | `/api/finance/budgets` · `/api/finance/recurring` | Orçamentos por categoria e gastos recorrentes |
| **Notificações** | `GET /api/notifications` · `GET .../unread-count` | Lista e contador de não lidas |
| | `PATCH .../{id}/read` · `POST .../read-all` | Marca como lida |
| | `GET /api/notifications/stream` | Avisos em tempo real (Server-Sent Events) |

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
  "categoryId": 12,
  "date": "2026-11-28",
  "worthIt": true,
  "reason": "Valeu pela conversa"
}
```

`paymentMethod` aceita `PIX`, `CARTAO`, `BOLETO`, `DINHEIRO` ou `TRANSFERENCIA`. `worthIt` pode ser `true`, `false` ou `null`. `categoryId` e `date` são opcionais (sem `date`, vale hoje).

</details>

## Deploy

O app está publicado em **[financialbank.techoverdrive.com.br](https://financialbank.techoverdrive.com.br)**.

O deploy é no **Coolify**, num servidor próprio (VPS): ele builda as imagens direto do repositório, sobe o `compose.prod.yml` e cuida do HTTPS. A cada push, o CI builda as imagens, sobe o compose inteiro (com Kafka) e usa o app pelo nginx: cadastro, login, gasto, resumo, a projeção que chega pelo Kafka, os headers de segurança e o registro de senha errada.

### Primeira vez

1. **Servidor:** Ubuntu 24.04 com pelo menos 4 GB de RAM (8 GB dá folga, porque o próprio Coolify também usa memória), com o Coolify instalado pelo comando da [documentação oficial](https://coolify.io/docs).
2. **Proteja o servidor e o painel:**
   - SSH só com chave (desligue o login por senha) e atualizações automáticas de segurança (`unattended-upgrades`)
   - Firewall liberando só 22, 80 e 443, mais as portas do painel do Coolify enquanto ele não tem domínio (8000, 6001 e 6002)
   - Dê um domínio com HTTPS ao painel, ligue a verificação em duas etapas e depois feche 8000, 6001 e 6002, como explica a página de firewall da documentação do Coolify
3. **Recurso:** *New Resource* → *Public Repository* (ou *GitHub App*, se o repositório for privado) → branch `main` → Build Pack **Docker Compose** → *Docker Compose Location* `/compose.prod.yml`.
4. **Variáveis** (aba *Environment Variables*):

   | Variável | Valor |
   |---|---|
   | `CHAVE_SQL_PASSWORD`, `CHAVE_SQL_ROOT_PASSWORD` | Senhas longas e aleatórias (`openssl rand -hex 24`). O MySQL só lê na criação do banco: não troque depois |
   | `APP_CORS_ALLOWED_ORIGINS` | O endereço do site: `https://seu-dominio.com.br` |
   | `APP_TIME_ZONE`, `BACKUP_HOUR`, `BACKUP_KEEP_DAYS` | Opcionais: fuso (`America/Sao_Paulo`), hora do backup (`3`) e quantos dias guardar (`14`) |

5. **Domínio:** crie um registro DNS do tipo **A** apontando para o IP do servidor. No serviço `financialbank-web`, preencha *Domains* com `https://seu-dominio.com.br:8080`. O `:8080` só diz ao Coolify em que porta o nginx escuta dentro do container; o site abre sem porta. Nenhum outro serviço recebe domínio: banco, Kafka e API ficam só na rede interna.
6. **Deploy.** A primeira vez demora alguns minutos (build das imagens). O Flyway cria as tabelas e o Coolify pega o certificado HTTPS sozinho. Para publicar a cada push, ligue o *Auto Deploy*.

### Depois de no ar

- **Backup:** o serviço `financialbank-backup` grava um arquivo por dia no volume `mysql_backups` e guarda 14 dias. Um backup na hora (antes de uma atualização, por exemplo): no *Terminal* do Coolify, no container `financialbank-backup`, rode `backup.sh agora`.
- **Cópia fora do servidor:** um backup que só existe no servidor some junto com ele. De vez em quando, no servidor:

  ```bash
  docker cp $(docker ps -qf name=financialbank-backup):/backups ./backups-copia
  ```

  Depois baixe a pasta para o seu computador (por `scp`) e apague a cópia do servidor.
- **Restaurar** um backup (troca os dados atuais pelos do arquivo):

  ```bash
  gunzip -c financialbank-AAAA-MM-DD_HHMM.sql.gz | \
    docker exec -i $(docker ps -qf name=financialbank-mysql) sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" "$MYSQL_DATABASE"'
  ```

- **Registro de segurança:** nos *Logs* do serviço `financialbank-api`, procure `financialbank.security`. Pelo servidor: `docker logs $(docker ps -qf name=financialbank-api) 2>&1 | grep financialbank.security`.
- **Kafka UI:** fica só no `compose.yml` local. Não suba no servidor, porque ele não tem login.

### Detalhes

- **Imagens:** `Dockerfile` (API), `frontend/Dockerfile` (site + nginx) e `deploy/backup/Dockerfile` (backup). Todas rodam com o sistema de arquivos só leitura, sem privilégios extras e com teto de memória; a API e o site também rodam sem root.
- **IP real:** o proxy do Coolify e o nginx ficam na rede interna do Docker, então a API já enxerga o IP de quem acessa (para os limites de tentativa e o registro de segurança). Atrás de outro proxy fora de rede interna (10.x, 172.16-31.x, 192.168.x), informe os IPs dele em `SERVER_TOMCAT_REMOTEIP_TRUSTED_PROXIES`.
- **API em outro domínio** (opcional): builde o site com `--build-arg VITE_API_BASE_URL=https://api.seudominio.com` e coloque o endereço do site em `APP_CORS_ALLOWED_ORIGINS`. Os dois precisam estar no mesmo site (ex.: `app.dominio.com` e `api.dominio.com`), por causa do cookie `SameSite=Lax`.
- **Health check:** `GET /actuator/health/readiness` (API pronta e banco respondendo). O nginx não repassa `/actuator` para fora.
- **Logs:** no perfil `prod`, uma linha JSON (ECS) por evento, com `requestId` e `userId`. Cada container guarda no máximo 5 arquivos de log de 10 MB.
- **Limpeza automática:** toda madrugada a API apaga das tabelas de eventos o que já passou do prazo (publicados após 7 dias, marcas de idempotência após 30), ajustável em `app.events.retention.*`.
- **No GitHub:** em *Settings > Code security*, ligue os alertas e as atualizações de segurança do Dependabot e o *secret scanning* com *push protection* (barra um push que tenha senha ou chave).

## Roadmap

- [x] Painel financeiro com renda, gastos e "valeu a pena?"
- [x] Removida a rede social: o app agora é um painel pessoal e privado
- [x] Dados isolados por usuário: cada pessoa só acessa os próprios gastos e a própria renda
- [x] Segurança reforçada: CSRF, troca de sessão no login, limites de tentativa e senha forte
- [x] Validação com Bean Validation e tratamento global de erros
- [x] Novo front-end com tela inicial pública e interface 3D
- [x] Eventos com **Apache Kafka**: outbox, consumidores idempotentes, dead letter e projeção mensal
- [x] Notificações em tempo real (SSE), alertas de renda e de orçamento
- [x] Categorias com sugestão, orçamentos, gastos recorrentes, observações e fechamento do mês
- [x] Conta e LGPD: exportar e excluir dados, política de privacidade e termos de uso
- [x] Pronto para deploy: imagens Docker sem root, compose completo e CI que sobe tudo
- [x] Deploy público em [financialbank.techoverdrive.com.br](https://financialbank.techoverdrive.com.br)
- [x] Testes de integração com MySQL real (fluxo completo, cascata, proxy)
- [x] Testes com Testcontainers (Kafka) e testes do front com Vitest
- [x] Documentação da API com OpenAPI/Swagger
- [x] Paginação e filtros no histórico de gastos

## Autor

**Sérgio Guilherme**, estudante de Ciência da Computação na UFPB e desenvolvedor backend Java/Spring Boot.

[![GitHub](https://img.shields.io/badge/GitHub-umdevaprendiz-C8F25C?style=flat-square&logo=github&logoColor=white&labelColor=111318)](https://github.com/umdevaprendiz)
[![E-mail](https://img.shields.io/badge/E--mail-sergiodeveloperprofissional27@gmail.com-C8F25C?style=flat-square&logo=gmail&logoColor=white&labelColor=111318)](mailto:sergiodeveloperprofissional27@gmail.com)

<br/>

<div align="center">
  <img src="frontend/public/favicon.svg" width="28" alt="" /><br/>
  <sub>Projeto em evolução constante, feito como parte do meu portfólio.</sub>
</div>
