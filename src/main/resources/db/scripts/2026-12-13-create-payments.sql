-- Cria a tabela de pagamentos (entidade Payment). MySQL / InnoDB.
--
-- O projeto não usa ferramenta de migration: este script NÃO roda sozinho.
--   Produção (ddl-auto: validate): execute-o manualmente ANTES de subir esta versão,
--     senão a aplicação não inicia por falta da tabela.
--   Dev (ddl-auto: update): não é necessário, o Hibernate cria a tabela sozinho.
--
-- De propósito sem "IF NOT EXISTS": se já houver uma tabela payments, o script falha
-- em vez de seguir em frente com uma estrutura ou dados desconhecidos.

CREATE TABLE payments (
    id               INTEGER        NOT NULL AUTO_INCREMENT,
    users_id         INTEGER        NOT NULL,
    order_id         INTEGER        NOT NULL,
    valor            DECIMAL(10, 2) NOT NULL,
    forma_pagamento  ENUM ('BOLETO', 'CARTAO', 'PIX') NOT NULL,
    status           ENUM ('APROVADO', 'PENDENTE', 'RECUSADO') NOT NULL,
    decidido_por_id  INTEGER,
    data_decisao     DATETIME(6),
    motivo_recusa    VARCHAR(255),
    data_cadastro    DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_payments_users FOREIGN KEY (users_id) REFERENCES users (id),
    CONSTRAINT fk_payments_orders FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_payments_decidido_por FOREIGN KEY (decidido_por_id) REFERENCES users (id)
) ENGINE = InnoDB;
