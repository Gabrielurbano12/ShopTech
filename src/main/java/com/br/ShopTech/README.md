# ShopTech API
API REST de e-commerce com catálogo, carrinho, pedidos e pagamentos.

## Tecnologias
Java, Spring Boot, Spring Security (JWT), Spring Data JPA, Bucket4j, Maven

## Como rodar
1. Clone o repositório
2. Configure as variáveis de ambiente:

| Variável | Descrição |
|---|---|
| `DB_URL` | URL do banco |
| `JWT_SECRET` | Chave do token |

3. Execute `./mvnw spring-boot:run`
4. Acesse http://localhost:8080/swagger-ui.html

## Principais endpoints
| Método | Rota | Acesso |
|---|---|---|
| POST | `/v1/auth/login` | Público |
| GET | `/product` | Público |
| POST | `/payments` | Autenticado |
| PATCH | `/payments/{id}/approve` | ADMIN |

## Segurança
BCrypt, JWT, rate limit no login e controle de acesso por dono do recurso

## Testes
`./mvnw test`