# ShopTech API
[![CI](https://github.com/GabrielUrbano12/ShopTech/actions/workflows/ci.yml/badge.svg)](https://github.com/GabrielUrbano12/ShopTech/actions/workflows/ci.yml)
[![Cobertura](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2FGabrielUrbano12%2FShopTech%2Fbadges%2Fcobertura.json)](https://github.com/GabrielUrbano12/ShopTech/actions/workflows/ci.yml)

API REST de e-commerce com catálogo, carrinho, pedidos e pagamentos.
## Destaques
- **Estoque sem venda duplicada:** a verificação e a baixa acontecem em um único `UPDATE` condicional. Duas compras simultâneas não levam a mesma unidade.
- **Compra em transação:** se faltar estoque de um item, o pedido inteiro é desfeito.
- **Banco versionado com Flyway:** as tabelas são criadas e atualizadas por migrations.
- **Dois bancos, o mesmo código:** roda no MySQL (padrão) ou no PostgreSQL, trocando só o perfil do Spring.
- **CI no GitHub Actions:** cada pull request roda os testes e sobe a aplicação com Docker.

## Tecnologias
![Java 25](https://img.shields.io/badge/Java_25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-59666C?style=for-the-badge&logo=hibernate&logoColor=white)
![MySQL 8](https://img.shields.io/badge/MySQL_8-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL_17-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)
![Swagger](https://img.shields.io/badge/Swagger-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)
![Bucket4j](https://img.shields.io/badge/Bucket4j-4B5563?style=for-the-badge)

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

## Banco de dados
As migrations rodam quando a API sobe, e cada banco tem a sua pasta em `src/main/resources/db/migration`:

| Banco | Pasta | Perfil |
|---|---|---|
| MySQL (padrão) | `mysql` | `dev` |
| PostgreSQL | `postgresql` | `dev,postgres` |

O Flyway escolhe a pasta pelo banco conectado. Uma migration já aplicada não deve ser editada: cada mudança vira um novo arquivo (`V3__...`), criado nas duas pastas.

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
