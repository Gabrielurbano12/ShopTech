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

![Fluxo de compra: o pedido só é salvo se todos os itens tiverem estoque](docs/fluxo-compra.svg)

### Pagamento
O cliente registra o pagamento e um ADMIN decide. Não há integração com um meio de pagamento real.

![Fluxo de pagamento: o cliente registra e um ADMIN aprova ou recusa](docs/fluxo-pagamento.svg)

### Status do pedido
![Status do pedido, da criação até a entrega ou o cancelamento](docs/status-pedido.svg)

Ao cancelar, as unidades voltam para o estoque. Depois de enviado, o pedido não pode mais ser cancelado.

## Banco de dados
### Esquema
![Esquema do banco com as 11 tabelas e suas ligações](docs/esquema-banco.svg)

- **`cart_item`:** o mesmo produto não se repete no carrinho (`UNIQUE` em `cart_id` + `product_id`).
- **`product`:** um `CHECK` no banco impede estoque negativo.
- **`order_item`:** guarda o nome e o preço do produto no momento da compra.
- **`payments`:** a forma pode ser `PIX`, `BOLETO` ou `CARTAO`, e o status, `PENDENTE`, `APROVADO` ou `RECUSADO`.
- **`roles`:** os perfis são `ROLE_CLIENTE` e `ROLE_ADMIN`.
- **`users`:** a senha é guardada como hash BCrypt.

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
