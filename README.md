# Loja backend

API da loja virtual acessada pelos clientes. Usa:

- Java 21
- Spring Boot 4.2.0 (Web MVC, Data JPA, Security, Validation)
- JWT assinado com HS256, pelo OAuth2 Resource Server do Spring Security
- PostgreSQL 16 com migrações do Flyway
- JUnit, MockMvc e Testcontainers

## Executar

Com o Docker aberto:

```bash
./mvnw spring-boot:run
```

O comando ativa o perfil `dev`, sobe o PostgreSQL do `compose.yaml` na porta 5433, cria as tabelas e carrega um catálogo de exemplo. A API fica em http://localhost:8081.

Para rodar pela IDE, ative o perfil `dev` na configuração de execução.

## Estrutura

O código segue o MVC, com um pacote por camada em `br.com.ananias.loja`:

| Pacote | Conteúdo |
| --- | --- |
| `controller` | rotas HTTP |
| `service` | regras de negócio |
| `repository` | acesso ao banco com Spring Data JPA |
| `model` | entidades e demais tipos do domínio |
| `dto` | dados de entrada e saída da API, que fazem o papel da View |
| `config` | segurança, JWT e CORS |
| `exception` | exceções e tratamento de erros |

## Rotas

| Método | Rota | Acesso |
| --- | --- | --- |
| POST | `/api/autenticacao/cadastro` | público |
| POST | `/api/autenticacao/login` | público |
| GET | `/api/clientes/eu` | token |
| GET | `/api/categorias` | público |
| GET | `/api/produtos` | público |
| GET | `/api/produtos/{id}` | público |

`GET /api/produtos` aceita `busca`, `categoria` (slug), `ordem` (`NOME`, `MENOR_PRECO`, `MAIOR_PRECO`), `pagina` (começa em 0) e `tamanho` (até 100).

Nas rotas com token, envie o cabeçalho `Authorization: Bearer <token>`. O token vale 1 hora.

Toda rota nova exige token, a menos que seja liberada em `SegurancaConfig`.

## Testar

Com o Docker aberto:

```bash
./mvnw verify
```

## Configuração fora do perfil dev

| Variável | Conteúdo |
| --- | --- |
| `SPRING_DATASOURCE_URL` | URL JDBC do PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | usuário do banco |
| `SPRING_DATASOURCE_PASSWORD` | senha do banco |
| `LOJA_JWT_SEGREDO` | segredo do JWT, com pelo menos 32 caracteres |
| `LOJA_CORS_ORIGENS` | endereços do site, separados por vírgula |
