-- Schema inicial: o mesmo que o Hibernate criava com ddl-auto=update.
--
-- Tudo com IF NOT EXISTS e com os mesmos nomes de constraint que o Hibernate gerou,
-- para esta migration servir tanto para banco novo (cria tudo) quanto para banco que
-- já existia antes do Flyway (não muda nada). Ver spring.flyway.baseline-* em
-- application.properties.

CREATE TABLE IF NOT EXISTS users (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    ativo           BIT(1)       NOT NULL,
    atualizado_em   DATETIME(6)  NULL,
    data_nascimento DATE         NOT NULL,
    email_user      VARCHAR(255) NOT NULL,
    name            VARCHAR(255) NOT NULL,
    role            ENUM ('ADMIN','MANAGER','USER') NULL,
    senha           VARCHAR(255) NOT NULL,
    situation_email ENUM ('PENDING','VERIFIED') NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UKsgpbvva83aaeroqfb77028a38 UNIQUE (email_user)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS accounts (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    balance        DECIMAL(38,2) NOT NULL,
    date_creation  DATETIME(6)   NULL,
    number_account VARCHAR(255)  NOT NULL,
    status         ENUM ('ATIVA','BLOQUEADA','ENCERRADA','PENDENTE') NOT NULL,
    user_id        BIGINT        NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UKjtc2kx57cch4bpevu2dw3404o UNIQUE (number_account),
    CONSTRAINT FKnjuop33mo69pd79ctplkck40n FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS transactions (
    id                     BIGINT        NOT NULL AUTO_INCREMENT,
    amount                 DECIMAL(38,2) NOT NULL,
    date_creation          DATETIME(6)   NULL,
    date_update            DATETIME(6)   NULL,
    description            VARCHAR(255)  NULL,
    status                 ENUM ('APROVADA','ESTORNADA','PENDENTE','RECUSADA') NOT NULL,
    tracking_code          VARCHAR(255)  NOT NULL,
    type                   ENUM ('BOLETO','CARTAO','DOC','PIX','TED') NOT NULL,
    account_destination_id BIGINT        NULL,
    account_origin_id      BIGINT        NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UK3823y0ykm6dwu3kerv6nj8nx5 UNIQUE (tracking_code),
    CONSTRAINT FKco5n47y1cko7u5b3wl7ht5nsd FOREIGN KEY (account_destination_id) REFERENCES accounts (id),
    CONSTRAINT FK20yomabx62wm1wqoaamioftmc FOREIGN KEY (account_origin_id) REFERENCES accounts (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS expense_entries (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    amount         DECIMAL(38,2) NOT NULL,
    date_creation  DATETIME(6)   NULL,
    description    VARCHAR(200)  NULL,
    payment_method ENUM ('BOLETO','CARTAO','DINHEIRO','PIX','TRANSFERENCIA') NOT NULL,
    reason         VARCHAR(300)  NULL,
    worth_it       BIT(1)        NULL,
    user_id        BIGINT        NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT FKp8w9f5273x208dsvhvb3oxjlu FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS income_settings (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    average_income DECIMAL(38,2) NOT NULL,
    date_update    DATETIME(6)   NULL,
    user_id        BIGINT        NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT UK7r113gtul7uxf2h3my5x4bp05 UNIQUE (user_id),
    CONSTRAINT FKn3w7v7f3duc403l4tw1mfphfe FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Sessões de login (Spring Session JDBC). Mesmo schema do
-- org/springframework/session/jdbc/schema-mysql.sql, que antes era criado na
-- subida da API (spring.session.jdbc.initialize-schema=always).
CREATE TABLE IF NOT EXISTS SPRING_SESSION (
    PRIMARY_ID            CHAR(36)     NOT NULL,
    SESSION_ID            CHAR(36)     NOT NULL,
    CREATION_TIME         BIGINT       NOT NULL,
    LAST_ACCESS_TIME      BIGINT       NOT NULL,
    MAX_INACTIVE_INTERVAL INT          NOT NULL,
    EXPIRY_TIME           BIGINT       NOT NULL,
    PRINCIPAL_NAME        VARCHAR(100) NULL,
    CONSTRAINT SPRING_SESSION_PK PRIMARY KEY (PRIMARY_ID),
    UNIQUE INDEX SPRING_SESSION_IX1 (SESSION_ID),
    INDEX SPRING_SESSION_IX2 (EXPIRY_TIME),
    INDEX SPRING_SESSION_IX3 (PRINCIPAL_NAME)
) ENGINE = InnoDB ROW_FORMAT = DYNAMIC DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS SPRING_SESSION_ATTRIBUTES (
    SESSION_PRIMARY_ID CHAR(36)     NOT NULL,
    ATTRIBUTE_NAME     VARCHAR(200) NOT NULL,
    ATTRIBUTE_BYTES    BLOB         NOT NULL,
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_PK PRIMARY KEY (SESSION_PRIMARY_ID, ATTRIBUTE_NAME),
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_FK FOREIGN KEY (SESSION_PRIMARY_ID)
        REFERENCES SPRING_SESSION (PRIMARY_ID) ON DELETE CASCADE
) ENGINE = InnoDB ROW_FORMAT = DYNAMIC DEFAULT CHARSET = utf8mb4;
