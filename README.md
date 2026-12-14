# Loja backend

API da loja virtual acessada pelos clientes. Usa:

- Java 21
- Spring Boot 4.2.0 (Web MVC, Data JPA, Security, Validation)
- JWT assinado com HS256, pelo OAuth2 Resource Server do Spring Security
- PostgreSQL 16 com migrações do Flyway
- RustFS para as imagens, acessado pelo AWS SDK (API S3)
- JUnit, Mockito, MockMvc e H2 nos testes

## Executar

A API usa um banco PostgreSQL que já exista, seja instalado, em contêiner ou de um serviço externo. Crie um banco vazio e informe as variáveis de ambiente na configuração de execução da IDE ou no terminal. Todas são obrigatórias:

| Variável | Conteúdo | Exemplo |
| --- | --- | --- |
| `LOJA_DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/loja` |
| `LOJA_DB_USUARIO` | usuário do banco | |
| `LOJA_DB_SENHA` | senha do banco | |
| `LOJA_JWT_SEGREDO` | segredo do JWT, com pelo menos 32 caracteres | gere com `openssl rand -hex 32` |
| `LOJA_CORS_ORIGENS` | endereços do site, separados por vírgula | `http://localhost:4200` |
| `LOJA_IMAGENS_ENDPOINT` | endereço da API S3 do RustFS | |
| `LOJA_IMAGENS_BUCKET` | bucket das imagens | |
| `LOJA_IMAGENS_CHAVE_ACESSO` | chave de acesso do RustFS | |
| `LOJA_IMAGENS_CHAVE_SECRETA` | chave secreta do RustFS | |

Execute a classe `LojaBackendApplication` ou, no terminal:

```bash
./mvnw spring-boot:run
```

Ao iniciar, a API cria as tabelas e carrega os dados iniciais da Homepage. Ela fica em http://localhost:8081.

## Estrutura

O código segue o MVC, com um pacote por camada em `br.com.ananias.loja`:

| Pacote | Conteúdo |
| --- | --- |
| `controller` | rotas HTTP |
| `service` | regras de negócio |
| `repository` | acesso ao banco com Spring Data JPA |
| `model` | entidades e demais tipos do domínio |
| `dto` | dados de entrada e saída da API, que fazem o papel da View |
| `config` | segurança, JWT, CORS e armazenamento de imagens |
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
| GET | `/api/secoes` | público |
| GET | `/api/secoes/{slug}/produtos` | público |
| GET | `/api/estilos` | público |
| GET | `/api/avaliacoes` | público |
| GET | `/api/institucional` | público |
| GET | `/imagens/{nome}` | público |

`GET /api/produtos` aceita `busca`, `categoria` (slug), `ordem` (`NOME`, `MENOR_PRECO`, `MAIOR_PRECO`), `pagina` (começa em 0) e `tamanho` (até 100).

`GET /api/secoes/{slug}/produtos` aceita `limite` (de 1 a 20, padrão 4) e só existe para seções do tipo `PRODUTOS`.

`/api/avaliacoes` e `/api/institucional` devolvem dados fixos, definidos em `ConteudoMockService`.

As imagens ficam na raiz de um bucket privado do RustFS, que precisa existir antes do uso. O banco guarda a URL completa de cada objeto e a API devolve só o nome do arquivo. `GET /imagens/{nome}` busca o arquivo no RustFS e devolve os bytes: responde 404 se ele não existir e 503 se o RustFS não atender.

Nas rotas com token, envie o cabeçalho `Authorization: Bearer <token>`. O token vale 1 hora.

Toda rota nova exige token, a menos que seja liberada em `SegurancaConfig`.

## Testar

```bash
./mvnw verify
```

Os testes não usam o banco da aplicação. Eles rodam em um banco H2 em memória, no modo de compatibilidade com o PostgreSQL, com as mesmas migrações. Também não dependem do RustFS.
