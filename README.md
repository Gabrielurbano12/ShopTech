# ShopTech API
[![CI](https://github.com/gbr1xdev/ShopTech/actions/workflows/ci.yml/badge.svg)](https://github.com/gbr1xdev/ShopTech/actions/workflows/ci.yml)
[![Cobertura](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fgbr1xdev%2FShopTech%2Fbadges%2Fcobertura.json)](https://github.com/gbr1xdev/ShopTech/actions/workflows/ci.yml)

API REST de e-commerce com catálogo, carrinho, pedidos e pagamentos.
## Arquitetura
![Desenho da arquitetura do ShopTech](docs/arquitetura.svg)

A API é uma única aplicação Spring Boot dividida em camadas. Toda requisição passa primeiro pela segurança, segue para o controller e chega ao service, onde ficam as regras de negócio.

## Índice
- [Destaques](#destaques)
- [Tecnologias](#tecnologias)
- [Fluxos](#fluxos)
  - [Compra](#compra)
  - [Pagamento](#pagamento)
  - [Status do pedido](#status-do-pedido)
- [Banco de dados](#banco-de-dados)
  - [Esquema](#esquema)
  - [Migrations](#migrations)
- [Como rodar com Docker](#como-rodar-com-docker-recomendado)
- [Como rodar sem Docker](#como-rodar-sem-docker-intellij)
- [Como rodar com PostgreSQL](#como-rodar-com-postgresql-opcional)
- [Primeiro acesso](#primeiro-acesso)
- [Principais endpoints](#principais-endpoints)
- [Segurança](#segurança)
- [Testes](#testes)

## Destaques
- **Estoque sem venda duplicada:** a verificação e a baixa acontecem em um único `UPDATE` condicional. Duas compras simultâneas não levam a mesma unidade.
- **Compra em transação:** se faltar estoque de um item, o pedido inteiro é desfeito.
- **Banco versionado com Flyway:** as tabelas são criadas e atualizadas por migrations.
- **Dois bancos, o mesmo código:** roda no MySQL (padrão) ou no PostgreSQL, trocando só o perfil do Spring.
- **CI no GitHub Actions:** cada pull request roda os testes e sobe a aplicação com Docker.

## Tecnologias
| Área | Tecnologia |
|---|---|
| Linguagem | Java 25 |
| Framework | Spring Boot 4.2 |
| Segurança | Spring Security, JWT (JJWT) e BCrypt |
| Limite de requisições no login | Bucket4j |
| Acesso a dados | Spring Data JPA (Hibernate) |
| Bancos de dados | MySQL 8 (padrão) e PostgreSQL 17 (opcional) |
| Migrations | Flyway |
| Documentação da API | Swagger (springdoc-openapi) |
| Testes | JUnit, Mockito, H2 e JaCoCo |
| Build | Maven |
| Containers | Docker e Docker Compose |
| CI | GitHub Actions |

## Fluxos
### Compra
O pedido nasce do carrinho do usuário autenticado. Tudo acontece em uma única transação.

```mermaid
sequenceDiagram
    actor C as Cliente
    participant A as API
    participant B as Banco

    C->>A: POST /orders (token JWT)
    A->>B: Busca o carrinho ativo do usuário
    loop Cada item, em ordem de id do produto
        A->>B: UPDATE que só baixa se houver estoque
    end
    alt Todos os itens têm estoque
        A->>B: Salva o pedido e esvazia o carrinho
        A-->>C: 201 com o pedido CRIADO
    else Falta estoque de algum item
        A->>B: Desfaz tudo (rollback)
        A-->>C: 400 informando o produto
    end
```

### Pagamento
O cliente registra o pagamento e um ADMIN decide. Não há integração com um meio de pagamento real.

```mermaid
sequenceDiagram
    actor C as Cliente
    actor D as ADMIN
    participant A as API
    participant B as Banco

    C->>A: POST /payments
    A->>B: Confere se o pedido é do cliente e está CRIADO
    A->>B: Salva o pagamento PENDENTE
    A-->>C: 201 com o pagamento
    alt Aprovado
        D->>A: PATCH /payments/{id}/approve
        A->>B: Pagamento APROVADO e pedido PAGO
    else Recusado
        D->>A: PATCH /payments/{id}/refuse
        A->>B: Pagamento RECUSADO, com o motivo
        Note over C,A: O pedido continua CRIADO e o cliente pode tentar de novo
    end
```

### Status do pedido
```mermaid
stateDiagram-v2
    [*] --> CRIADO: compra
    CRIADO --> PAGO: pagamento aprovado
    PAGO --> ENVIADO: ADMIN envia
    ENVIADO --> ENTREGUE: ADMIN confirma a entrega
    CRIADO --> CANCELADO: cancelamento
    PAGO --> CANCELADO: cancelamento
    ENTREGUE --> [*]
    CANCELADO --> [*]
```

Ao cancelar, as unidades voltam para o estoque. Depois de enviado, o pedido não pode mais ser cancelado.

## Banco de dados
### Esquema
```mermaid
erDiagram
    users ||--o{ users_roles : possui
    roles ||--o{ users_roles : define
    users |o--o{ cart : tem
    cart ||--o{ cart_item : contem
    product ||--o{ cart_item : aparece_em
    product ||--o{ product_category : pertence
    category ||--o{ product_category : agrupa
    users |o--o{ orders : faz
    orders ||--o{ order_item : contem
    product |o--o{ order_item : vendido_em
    orders ||--o{ payments : recebe
    users ||--o{ payments : paga
    users |o--o{ payments : decide

    users {
        int id PK
        varchar name
        varchar email UK
        varchar password "hash BCrypt"
        boolean ativo
        datetime data_cadastro
    }
    roles {
        int id PK
        varchar nome "ROLE_CLIENTE ou ROLE_ADMIN"
    }
    users_roles {
        int users_id PK, FK
        int roles_id PK, FK
    }
    category {
        int id PK
        varchar categoria
        varchar descricao
        boolean ativo
    }
    product {
        int id PK
        varchar produto
        varchar descricao
        decimal preco
        int estoque "nunca negativo"
        boolean ativo
    }
    product_category {
        int product_id PK, FK
        int category_id PK, FK
    }
    cart {
        int id PK
        int user_id FK
        boolean ativo
    }
    cart_item {
        int id PK
        int cart_id FK
        int product_id FK
        int quantidade
        decimal preco_unitario
        decimal subtotal
    }
    orders {
        int id PK
        int users_id FK
        enum status_pedido
        decimal subtotal
        datetime data_cadastro
    }
    order_item {
        int id PK
        int order_id FK
        int product_id FK
        varchar nome_product
        int quantidade
        decimal preco_unitario
        decimal subtotal
    }
    payments {
        int id PK
        int order_id FK
        int users_id FK
        int decidido_por_id FK
        enum forma_pagamento "PIX, BOLETO ou CARTAO"
        enum status "PENDENTE, APROVADO ou RECUSADO"
        decimal valor
        varchar motivo_recusa
        datetime data_cadastro
        datetime data_decisao
    }
```

- **`cart_item`:** o mesmo produto não se repete no carrinho (`UNIQUE` em `cart_id` + `product_id`).
- **`product`:** um `CHECK` no banco impede estoque negativo.
- **`order_item`:** guarda o nome e o preço do produto no momento da compra.

### Migrations
As migrations rodam quando a API sobe, e cada banco tem a sua pasta em `src/main/resources/db/migration`:

| Banco | Pasta | Perfil |
|---|---|---|
| MySQL (padrão) | `mysql` | `dev` |
| PostgreSQL | `postgresql` | `dev,postgres` |

O Flyway escolhe a pasta pelo banco conectado. Uma migration já aplicada não deve ser editada: cada mudança vira um novo arquivo (`V3__...`), criado nas duas pastas.

## Como rodar com Docker (recomendado)
Só é preciso ter o [Docker Desktop](https://www.docker.com/products/docker-desktop/) instalado e aberto. Não precisa instalar Java, Maven nem MySQL.

1. Clone o repositório
2. Crie o arquivo `.env` a partir do modelo e preencha os valores:
   ```bash
   cp .env.example .env
   ```
   > O `JWT_KEY` precisa ter pelo menos 32 caracteres. O `.env` está no `.gitignore` e nunca deve ir para o GitHub.
3. Suba a API e o banco:
   ```bash
   docker compose up -d
   ```
4. Acesse http://localhost:8080/swagger-ui.html

O Compose sobe três containers (o PostgreSQL é opcional, veja [como usar](#como-rodar-com-postgresql-opcional)):

| Container | Porta no seu PC | Descrição |
|---|---|---|
| `shoptech-api` | `8080` | API Spring Boot |
| `shoptech-mysql` | `3307` | MySQL 8 (dados salvos no volume `shoptech-data`) |
| `shoptech-adminer` | `8082` | Adminer, para ver o banco pelo navegador |
### Comandos úteis
| Comando | O que faz |
|---|---|
| `docker compose up -d` | Sobe a API e o banco em segundo plano |
| `docker compose up -d --build` | Reconstrói a imagem da API (use depois de mudar o código) |
| `docker compose logs -f api` | Mostra os logs da API em tempo real |
| `docker compose ps` | Lista os containers e o status |
| `docker compose stop` | Para os containers (os dados continuam) |
| `docker compose down` | Remove os containers (os dados continuam no volume) |
| `docker compose down -v` | Remove os containers **e apaga os dados do banco** |

### Acessar o banco (DBeaver, Workbench, IntelliJ)
Use host `localhost`, porta `3307` e o usuário e senha definidos no `.env`. Se aparecer o erro *Public Key Retrieval is not allowed*, use a URL:
```
jdbc:mysql://localhost:3307/techShop?allowPublicKeyRetrieval=true&useSSL=false
```

## Como rodar sem Docker (IntelliJ)
1. Suba só o banco pelo Docker com `docker compose up -d db`, ou use um MySQL 8 instalado na máquina
2. Configure as variáveis de ambiente (no IntelliJ: **Run → Edit Configurations → Environment variables**):

| Variável | Descrição | Exemplo |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Perfil do Spring | `dev` |
| `DATABASE_HOST` | Host do banco | `localhost` |
| `DATABASE_PORT` | Porta do banco | `3307` |
| `DATABASE_NAME` | Nome do banco | `techShop` |
| `DATABASE_USERNAME` | Usuário do banco | `root` |
| `DATABASE_PASSWORD` | Senha do banco | — |
| `JWT_KEY` | Chave de assinatura do token (mín. 32 caracteres) | — |
| `JWT_EXPIRATION` | Expiração do token em ms (opcional) | `900000` |

> Com o perfil `dev`, a URL do banco vem do `application-dev.yaml` (`localhost:3307/techShop`).

3. Rode a classe `ShopTechApplication` pelo IntelliJ ou execute `mvn spring-boot:run`
4. Acesse http://localhost:8080/swagger-ui.html

> Para rodar a API pelo IntelliJ enquanto o Compose está ligado, pare antes o container da API com `docker compose stop api`, para liberar a porta 8080.

## Como rodar com PostgreSQL (opcional)
O MySQL é o banco padrão. Para usar o PostgreSQL, rodando a API pelo IntelliJ:

1. Suba o banco:
   ```bash
   docker compose up -d postgres
   ```
2. Use o perfil `dev,postgres` em `SPRING_PROFILES_ACTIVE` e configure o `JWT_KEY`
3. Rode a classe `ShopTechApplication`: o Flyway cria as tabelas sozinho

Ele é opcional: o `docker compose up -d` não o inicia. Para parar, use `docker compose stop postgres`.

A URL, o usuário e a senha ficam no `application-postgres.yaml` e servem só para o banco local. Para voltar ao MySQL, use apenas o perfil `dev`.

## Primeiro acesso
Crie um usuário em `POST /v1/auth/register`. Todo usuário novo é um cliente comum.

Para cadastrar categorias e produtos, transforme-o em ADMIN pelo banco (por exemplo, no Adminer), trocando o e-mail:

```sql
INSERT INTO roles (nome)
SELECT 'ROLE_ADMIN' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE nome = 'ROLE_ADMIN');

INSERT INTO users_roles (users_id, roles_id)
SELECT u.id, r.id FROM users u JOIN roles r ON r.nome = 'ROLE_ADMIN'
WHERE u.email = 'seu@email.com';
```

> No PostgreSQL, retire o `FROM DUAL` do primeiro comando.

Depois, faça login de novo. Produtos novos começam com estoque 0; use `PATCH /product/{id}/estoque` para repor.

## Principais endpoints
| Método | Rota | O que faz | Acesso |
|---|---|---|---|
| POST | `/v1/auth/register` | Cria um usuário | Público |
| POST | `/v1/auth/login` | Devolve o token JWT | Público |
| GET | `/product` | Lista os produtos | Público |
| POST | `/product` | Cadastra um produto | ADMIN |
| PATCH | `/product/{id}/estoque` | Soma unidades ao estoque | ADMIN |
| POST | `/cart` | Cria o carrinho | Autenticado |
| POST | `/cart/{cartId}/itens` | Adiciona itens ao carrinho | Autenticado |
| POST | `/orders` | Cria o pedido e baixa o estoque | Autenticado |
| PATCH | `/orders/{id}/cancel` | Cancela o pedido e devolve o estoque | Dono ou ADMIN |
| POST | `/payments` | Registra um pagamento | Autenticado |
| PATCH | `/payments/{id}/approve` | Aprova o pagamento | ADMIN |

A lista completa está no Swagger: http://localhost:8080/swagger-ui.html
## Segurança
- Senhas com BCrypt e autenticação por JWT
- Limite de tentativas de login e bloqueio temporário após 5 senhas erradas
- Cada usuário acessa apenas os próprios carrinhos, pedidos e pagamentos

## Testes
São mais de 250 testes, entre unitários e de integração (com H2 em memória).

`mvn test` (ou pelo IntelliJ)

O `mvn test` também gera o relatório de cobertura do JaCoCo em `target/site/jacoco/index.html`. No GitHub Actions, ele fica disponível em cada execução do CI, no artefato `relatorio-cobertura`.
