# Loja backend

API da loja virtual acessada pelos clientes.

## Projetos da loja

A loja é formada por três repositórios que usam o mesmo banco PostgreSQL e o mesmo bucket de imagens (RustFS):

| projeto | o que é | porta local |
|---|---|---|
| [loja-backoffice](https://github.com/ananiasc/loja-backoffice) | painel administrativo (JSF/PrimeFaces): cadastra produtos, categorias, seções, estilos e bloqueia clientes; dono de todas as migrações do banco | 8080 |
| [loja-backend](https://github.com/ananiasc/loja-backend) (este repositório) | API REST usada pelo site: lê o catálogo, cadastra e autentica clientes e serve as imagens | 8081 |
| [loja-frontend](https://github.com/ananiasc/loja-frontend) | site da loja para os clientes (Angular com SSR) | 4200 |

Como se relacionam:

- O **backoffice** cria e altera a estrutura do banco (Flyway) e grava os dados do catálogo e as imagens no bucket.
- O **backend** não tem migrações: valida a estrutura criada pelo backoffice, lê o catálogo, grava só os clientes do
  site e entrega tudo ao site pela API.
- O **frontend** não acessa banco nem bucket: tudo passa pela API do backend, inclusive as imagens.

Para subir tudo localmente: banco e RustFS no ar, depois o backoffice (aplica as migrações), o backend e o site.

## Tecnologias

- Java 21
- Spring Boot 4.2.0 (Web MVC, Data JPA, Security, Validation)
- Hibernate Envers para o histórico das entidades gravadas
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
| `service` | só as interfaces `*Service`, com o contrato das regras de negócio |
| `service.impl` | implementações dos services (`<Nome>Impl`), com as regras de negócio |
| `service.impl.<assunto>` | classes usadas só por dentro das implementações (ex.: `tentativa`, a mecânica da janela de tentativas) |
| `repository` | acesso ao banco com Spring Data JPA |
| `model` | entidades e demais tipos do domínio |
| `dto` | dados de entrada e saída da API, que fazem o papel da View, e dados que passam pelas interfaces dos services |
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

`GET /api/produtos` aceita `busca`, `categoria` (slug), `ordem` (`NOME`, `MENOR_PRECO`, `MAIOR_PRECO`), `pagina` (de 0 a 10000, padrão 0) e `tamanho` (de 1 a 100, padrão 20). A `busca` tem até 100 caracteres.

`GET /api/secoes/{slug}/produtos` aceita `limite` (de 1 a 20, padrão 4) e só existe para seções do tipo `PRODUTOS`.

A loja só mostra o que está ativo:

- `GET /api/categorias` devolve só categorias ativas.
- `GET /api/produtos`, `GET /api/produtos/{id}` e `GET /api/secoes/{slug}/produtos` devolvem só produtos ativos de categorias ativas. Produto inativo, ou de categoria inativa, responde 404 em `/api/produtos/{id}`.
- `GET /api/estilos` devolve só estilos ativos.
- `GET /api/secoes` devolve só seções ativas.

Quem ativa e inativa categorias, produtos, estilos e seções é o `loja-backoffice`. Este projeto só lê.

`/api/avaliacoes` e `/api/institucional` devolvem dados fixos, definidos em `ConteudoMockServiceImpl`.

As imagens ficam na raiz de um bucket privado do RustFS, que precisa existir antes do uso. O banco guarda a URL completa de cada objeto e a API devolve só o nome do arquivo. `GET /imagens/{nome}` busca o arquivo no RustFS e devolve os bytes: responde 404 se ele não existir e 503 se o RustFS não atender.

Nas rotas com token, envie o cabeçalho `Authorization: Bearer <token>`. O token vale 1 hora.

O cliente bloqueado pelo backoffice não entra:

- No login, o cliente bloqueado com a senha certa recebe a mesma resposta da senha errada (401, "E-mail ou senha inválidos"), e a tentativa conta no limite de falhas.
- Se o cliente for bloqueado depois do login, toda requisição com o token dele recebe 401 com `WWW-Authenticate` contendo `invalid_token`.
- O backend nunca altera a coluna de bloqueio (`ativo` do cliente): no cadastro grava `true`, igual ao padrão da coluna, e depois só lê. Quem bloqueia e desbloqueia é o `loja-backoffice`.

Toda rota nova exige token, a menos que seja liberada em `SegurancaConfig`.

## Auditoria

Toda mudança numa entidade gravada pelo backend fica no histórico do Hibernate Envers. Hoje, a única é `Cliente`: cada cadastro gera uma linha em `auditoria.cliente_aud`. Leituras e login não geram histórico.

- Cada revisão fica em `auditoria_backoffice.revinfo`, a mesma tabela usada pelo backoffice, mapeada em `model/Revisao`. O `login` da revisão fica sempre nulo, porque o site não tem usuário do painel.
- Cada `<tabela>_aud` tem uma coluna `<propriedade>_mod` que diz o que mudou em cada revisão.
- A senha (`@NotAudited`) e `versao` não entram no histórico.
- O Envers copia o `insertable` da coluna para a `_aud`: um campo auditado com `insertable = false` sai nulo no histórico. Para proteger uma coluna que o backend não deve mudar, use `updatable = false`.
- As tabelas `_aud`, a `revinfo` e a sequence são criadas pelas migrações do `loja-backoffice`. A API as confere na subida, com `ddl-auto: validate`.

**Regra:** toda entidade gravada pelo backend é auditada, em `auditoria.<tabela>_aud`. Uma entidade nova que o backend grave (ex.: `pedido`) recebe `@Audited(withModifiedFlag = true)` e `@AuditTable(value = "<tabela>_aud", schema = "auditoria")`, e a migração do backoffice que cria a tabela cria também a sua `_aud`. Entidades que o backend só lê ficam sem `@Audited`: quem as audita é o backoffice.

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
./mvnw test
```

Os testes não usam banco de dados nem Docker e não dependem do RustFS nem de outro projeto. Os controllers são testados com `@WebMvcTest`, com a segurança e o JWT reais e os services trocados por mocks (`@MockitoBean`): conferem status, JSON, mensagens de erro, limites, cabeçalhos e regras de acesso. Os services são testados pela implementação (`<Nome>ImplTest`), com os repositories e o cliente do armazenamento de imagens mockados.
