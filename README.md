# Loja backend

API da loja virtual acessada pelos clientes. Usa:

- Java 21
- Spring Boot 4.2.0 (Web MVC, Data JPA, Security, Validation)
- JWT assinado com HS256, pelo OAuth2 Resource Server do Spring Security
- PostgreSQL 16, com a estrutura criada pelas migrações do `loja-backoffice`
- RustFS para as imagens, acessado pelo AWS SDK (API S3)
- JUnit, Mockito e MockMvc nos testes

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

Com as migrações do backoffice já aplicadas no banco, a API fica em http://localhost:8081.

Este projeto não cria nem altera a estrutura do banco: não tem Flyway nem migrações. Quem cria as tabelas é o `loja-backoffice`, dono de todas as migrações. Antes de subir a API, o backoffice precisa ter rodado as migrações no banco. A API sobe com `ddl-auto: validate` e falha na subida se a estrutura não bater com as entidades.

As migrações criam só a estrutura. Os dados da loja (categorias, produtos, seções da Homepage e estilos) vêm do script de carga `../banco/carga-inicial.sql`, que fica fora deste repositório, na raiz do time. Assim cada ambiente recebe os produtos que quiser. Para carregar, rode as migrações pelo backoffice e siga o `../banco/LEIAME.md`. Com o banco vazio, a API responde normalmente, com listas vazias.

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

`GET /api/produtos` aceita `busca`, `categoria` (slug), `ordem` (`NOME`, `MENOR_PRECO`, `MAIOR_PRECO`), `pagina` (começa em 0) e `tamanho` (até 100). A `busca` tem até 100 caracteres.

`GET /api/secoes/{slug}/produtos` aceita `limite` (de 1 a 20, padrão 4) e só existe para seções do tipo `PRODUTOS`.

`/api/avaliacoes` e `/api/institucional` devolvem dados fixos, definidos em `ConteudoMockService`.

As imagens ficam na raiz de um bucket privado do RustFS, que precisa existir antes do uso. O banco guarda a URL completa de cada objeto e a API devolve só o nome do arquivo. `GET /imagens/{nome}` busca o arquivo no RustFS e devolve os bytes: responde 404 se ele não existir e 503 se o RustFS não atender.

Nas rotas com token, envie o cabeçalho `Authorization: Bearer <token>`. O token vale 1 hora.

Toda rota nova exige token, a menos que seja liberada em `SegurancaConfig`.

## Limites

As propriedades ficam em `loja.limites`, no `application.yaml`:

| Propriedade | Padrão | Conteúdo |
| --- | --- | --- |
| `login-por-email` | 5 | falhas de login por e-mail e IP, dentro da janela |
| `login-por-ip` | 30 | falhas de login por IP, dentro da janela |
| `login-janela` | 15m | janela das falhas de login |
| `cadastro-por-ip` | 10 | cadastros por IP, dentro da janela |
| `cadastro-janela` | 1h | janela dos cadastros |
| `maximo-de-entradas` | 10000 | quantidade máxima de chaves em cada contador |
| `senhas-simultaneas` | 4 | cálculos de senha ao mesmo tempo, somando login e cadastro |
| `espera-por-vaga` | 800ms | espera máxima por uma vaga de cálculo |

- Acima de um limite de tentativas, a API responde 429. Sem vaga para o cálculo da senha, responde 503. Os dois trazem `Retry-After` em segundos.
- Os contadores ficam na memória: reiniciar a API zera tudo, e cada instância conta em separado.
- O IP é o da conexão. Atrás de um proxy, todos os clientes teriam o mesmo IP: antes de usar um, configure `server.forward-headers-strategy` e aceite os cabeçalhos só dele.
- O corpo das rotas `/api/autenticacao/**` tem até 16 KB. Acima disso, a resposta é 413.
- Caracteres de controle nos campos de autenticação, em `busca`, em `categoria` e no `slug` da seção recebem 400.

## Testar

```bash
./mvnw verify
```

Os testes não usam banco de dados nem Docker e não dependem do RustFS nem de outro projeto. Os controllers são testados com `@WebMvcTest`, com a segurança e o JWT reais e os services trocados por mocks (`@MockitoBean`): conferem status, JSON, mensagens de erro, limites, cabeçalhos e regras de acesso. Os services são testados com os repositories e o cliente do armazenamento de imagens mockados.
