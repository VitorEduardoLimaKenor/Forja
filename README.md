# IronQuest API

API REST do **IronQuest: RPG de progressão física baseado em treinos reais**.
Projeto final de Tecnologia em Desenvolvimento de Sistemas (UTFPR, Campus Santa Helena, 2º semestre de 2026).

Aluno: Vitor Eduardo de Lima Kenor (RA 2576791).

## Entregas

| Checkpoint | Conteúdo | Situação |
|---|---|---|
| 1. Arquitetura e banco de dados | Monólito modular, 15 entidades, migrações Flyway V1 a V5, cadastros base, Swagger | Entregue |
| 2. Funcionalidades | Tratamento de erros, Bean Validation, eventos, atualização parcial, relacionamentos, regras de negócio, filtro e paginação | Entregue |
| 3. Segurança | HTTP Basic e OAuth 2 (password flow) trocados por perfil, JWT, refresh token em cookie, CORS, usuários e permissões no banco, `@PreAuthorize` em todos os endpoints e logout | Esta entrega |

Ficam para os próximos checkpoints:

- motor de progressão (experiência, nível, atributos, conquistas e missões);
- frontend Angular.

## Checkpoint 3: segurança

As aulas protegem a API do curso com Spring Security: HTTP Basic, OAuth 2 com password flow, JWT, refresh token em cookie, CORS, usuários no banco, permissões de acesso e logout. No IronQuest, as mesmas peças ficam no módulo `seguranca`:

| Curso | IronQuest |
|---|---|
| `BasicSecurityConfig` e `OAuthSecurityConfig` com `@Profile` | `BasicSecurityConfig` (perfil `basic-security`) e `OAuthSecurityConfig` (perfil padrão `oauth-security`) |
| `AuthorizationServerConfig` com os clientes `angular` e `mobile` | `AuthorizationServerConfig`, `ClientesOAuth` e `TokenController` (`POST /oauth/token`) |
| `ResourceServerConfig` | `ResourceServerConfig` (OAuth 2 Resource Server do Spring Security) |
| `JwtAccessTokenConverter` com a chave `"algaworks"` | `OAuthSecurityConfig`: `JwtEncoder` e `JwtDecoder` HS256 com a chave `ironquest.seguranca.jwt.chave-secreta` |
| `CustomTokenEnhancer` (nome no token) | `EmissorTokens` (claims `nome`, `usuario_id`, `papeis` e `authorities`) |
| `RefreshTokenPostProcessor` | `RefreshTokenCookiePostProcessor` |
| `RefreshTokenCookiePreProcessorFilter` | mesmo nome |
| `CorsFilter` | `CorsConfig` (`CorsConfigurationSource` usado pelo Spring Security) |
| `AlgamoneyApiProperty` | `SegurancaProperties` (`ironquest.seguranca.*`) |
| `AppUserDetailsService` e `UsuarioSistema` | mesmos nomes |
| `GeradorDeSenha` | mesmo nome |
| Tabelas `usuario`, `permissao` e `usuario_permissao` | `usuario`, `papel` e `usuario_papel` (checkpoint 1), mais `permissao` e `papel_permissao` (V7) |
| `ROLE_CADASTRAR_CATEGORIA`, `ROLE_PESQUISAR_PESSOA`... | `ROLE_CADASTRAR_CATALOGO`, `ROLE_REGISTRAR_TREINO`... (13 permissões) |
| `#oauth2.hasScope('write')` | `hasAuthority('SCOPE_write')` |
| `TokenResource` (`DELETE /tokens/revoke`) | `TokenRevokeController` (mesma rota) |

### Aula por aula

A coluna "Postman" indica a pasta da coleção que demonstra a aula.

| Aula | Aplicação no IronQuest | Onde está | Postman |
|---|---|---|---|
| 01. Basic Auth | Spring Security com HTTP Basic, sem sessão no servidor (stateless) e sem CSRF. O cadastro público e o Swagger ficam liberados; o resto exige login. | `seguranca/config/BasicSecurityConfig` | Seg. Aulas 01 e 02 |
| 02. Tipo de segurança com Profile | O perfil `basic-security` liga o HTTP Basic. Sem ele (perfil padrão `oauth-security`), valem OAuth 2 e JWT. | `@Profile` nas classes de `seguranca/config`, `spring.profiles.default` | Seg. Aulas 01 e 02 |
| 03. OAuth 2 | Papéis do OAuth no projeto: dono do recurso = jogador; cliente = frontend Angular ou app móvel; servidor de autorização = `/oauth/token`; servidor de recursos = `/api/**`. | Conceitual | |
| 04. OAuth 2 e password flow | `POST /oauth/token` com `grant_type=password`. O cliente se autentica com HTTP Basic (`angular` / `@ngul@r0`) e a API confere e-mail e senha do usuário. Os erros seguem a RFC 6749 (`invalid_grant`, `invalid_client`...). | `AuthorizationServerConfig`, `ClientesOAuth`, `TokenController`, `ResourceServerConfig` | Checkpoint 3 - Login; Seg. Aulas 03 e 04 |
| 05. JWT | O access token é um JWT assinado com HMAC-SHA256. O resource server confere assinatura, expiração, emissor e tipo do token. | `OAuthSecurityConfig` | Seg. Aulas 05 e 06 |
| 06. JWT aplicado ao projeto | Claims: `sub` (e-mail), `usuario_id`, `nome`, `papeis`, `authorities` (permissões), `scope`, `client_id`, `jti` e `exp` (30 minutos). | `EmissorTokens`, `ClaimsToken` | Seg. Aulas 05 e 06 |
| 07. Access token e refresh token | `grant_type=refresh_token` gera um novo par de tokens; cada renovação emite um novo refresh token. O refresh token (24 horas) não é aceito como access token. | `EmissorTokens.renovar` | Seg. Aulas 07 a 09 |
| 08. Refresh token no cookie | O refresh token sai do corpo e vai para o cookie `refreshToken`: `HttpOnly`, `SameSite=Strict`, `Path=/oauth/token` e `Secure` quando `ironquest.seguranca.enable-https=true`. | `RefreshTokenCookiePostProcessor` | Seg. Aulas 07 a 09 |
| 09. Refresh token na requisição | Na renovação, um filtro copia o cookie para o parâmetro `refresh_token`. O frontend envia só `grant_type=refresh_token`. | `RefreshTokenCookiePreProcessorFilter` | Seg. Aulas 07 a 09 |
| 10. CORS | A origem do Angular (`http://localhost:4200`, configurável em `CORS_ORIGENS`) é liberada em `/api/**`, `/oauth/**` e `/tokens/**`, com credenciais (cookie). O preflight de outra origem responde 403. | `seguranca/cors/CorsConfig` | Seg. Aula 10 |
| 11. Usuário no banco de dados | O login consulta a tabela `usuario` (e-mail e hash BCrypt). Usuário inativo não faz login nem renova o token. Os usuários iniciais estão na migração V7. | `AppUserDetailsService`, `UsuarioSistema`, `GeradorDeSenha`, `V7__criar_permissoes_e_usuarios_iniciais.sql` | Seg. Aulas 11 e 12 |
| 12. Permissões de acesso | Tabelas `permissao` e `papel_permissao`. As permissões viram `authorities` no token e são conferidas com `@EnableMethodSecurity` e `@PreAuthorize("hasAuthority('ROLE_...') and hasAuthority('SCOPE_read')")`. O cliente `mobile` só tem o escopo `read`. | `MetodoSecurityConfig`, controllers | Seg. Aulas 11 e 12 |
| 13. Desafio: permissões do projeto final | Os 53 endpoints da API têm `@PreAuthorize` com permissão, escopo e, nos dados de jogador, posse do recurso (`@acesso`). Ver [Permissões de acesso](#permissões-de-acesso-desafio). | `seguranca/acesso/ControleAcesso`, controllers | Seg. Aula 13 |
| 14. Logout | `DELETE /tokens/revoke` apaga o cookie e revoga os refresh tokens emitidos até o logout. | `TokenRevokeController`, `V8__adicionar_revogacao_tokens.sql` | Seg. Aula 14 |

### Como autenticar

Usuários iniciais, criados pela migração V7. Troque as senhas antes de publicar a API.

| E-mail | Senha | Papel |
|---|---|---|
| `admin@ironquest.dev` | `admin123` | ADMINISTRADOR |
| `treinador@ironquest.dev` | `treinador123` | TREINADOR |
| `jogador@ironquest.dev` | `jogador123` | JOGADOR |

Clientes OAuth, definidos em `application.yml` (o segredo fica guardado como hash BCrypt):

| client_id | client_secret | Escopos |
|---|---|---|
| `angular` | `@ngul@r0` | `read`, `write` |
| `mobile` | `m0b1l30` | `read` |

```bash
# 1. Login (password flow). O refresh token volta no cookie refreshToken.
curl -i -u 'angular:@ngul@r0' -c cookies.txt \
  -d grant_type=password -d username=admin@ironquest.dev -d password=admin123 \
  http://localhost:8080/oauth/token

# 2. Chamada à API com o access token
curl -H "Authorization: Bearer <access_token>" http://localhost:8080/api/grupos-musculares

# 3. Renovação: basta o grant_type, o refresh token vai no cookie
curl -u 'angular:@ngul@r0' -b cookies.txt -c cookies.txt \
  -d grant_type=refresh_token http://localhost:8080/oauth/token

# 4. Logout
curl -i -X DELETE -H "Authorization: Bearer <access_token>" http://localhost:8080/tokens/revoke
```

Resposta do login (o `refresh_token` não aparece no corpo):

```json
{
  "access_token": "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9...",
  "token_type": "bearer",
  "expires_in": 1800,
  "scope": "read write",
  "jti": "daaaf4f4-a2de-4e9b-aac4-08e087e548fb"
}
```

Conteúdo (payload) do access token do jogador de exemplo:

```json
{
  "sub": "jogador@ironquest.dev",
  "usuario_id": 3,
  "nome": "Jogador Demo",
  "papeis": ["JOGADOR"],
  "authorities": [
    "ROLE_CADASTRAR_PLANO", "ROLE_PESQUISAR_CATALOGO", "ROLE_PESQUISAR_PLANO",
    "ROLE_PESQUISAR_TREINO", "ROLE_REGISTRAR_TREINO", "ROLE_REMOVER_PLANO"
  ],
  "scope": "read write",
  "client_id": "angular",
  "token_use": "access",
  "iss": "ironquest-api",
  "iat": 1796064667,
  "exp": 1796066467,
  "jti": "0502cf28-2ca7-4bff-83a4-df729cc7f21b"
}
```

**Swagger UI:** clique em **Authorize**, escolha `oauth2 (OAuth2, password)` e informe e-mail, senha, `client_id` `angular` e `client_secret` `@ngul@r0`.

**HTTP Basic (aulas 01 e 02):** suba a API com o perfil `basic-security` e envie e-mail e senha em cada requisição:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=basic-security
curl -u admin@ironquest.dev:admin123 http://localhost:8080/api/grupos-musculares
```

### Permissões de acesso (desafio)

Cada papel recebe um conjunto de permissões (tabela `papel_permissao`). O usuário recebe as permissões de todos os seus papéis.

| Permissão | Para que serve | JOGADOR | TREINADOR | ADMINISTRADOR |
|---|---|:-:|:-:|:-:|
| `ROLE_PESQUISAR_CATALOGO` | Consultar grupos musculares, exercícios, recompensas, conquistas e papéis | ✓ | ✓ | ✓ |
| `ROLE_CADASTRAR_CATALOGO` | Cadastrar, editar, ativar e desativar itens do catálogo | | | ✓ |
| `ROLE_REMOVER_CATALOGO` | Excluir itens do catálogo | | | ✓ |
| `ROLE_PESQUISAR_USUARIO` | Listar e consultar qualquer usuário | | ✓ | ✓ |
| `ROLE_CADASTRAR_USUARIO` | Cadastrar com qualquer papel; editar, ativar e desativar contas de outras pessoas | | | ✓ |
| `ROLE_REMOVER_USUARIO` | Excluir contas de outras pessoas | | | ✓ |
| `ROLE_PESQUISAR_TREINO` | Consultar sessões, séries, recordes, personagem e jornada | ✓ | ✓ | ✓ |
| `ROLE_REGISTRAR_TREINO` | Iniciar, finalizar, cancelar e excluir sessões; registrar séries; manter o personagem | ✓ | ✓ | ✓ |
| `ROLE_PESQUISAR_PLANO` | Consultar planos de treino | ✓ | ✓ | ✓ |
| `ROLE_CADASTRAR_PLANO` | Criar, editar, ativar e desativar planos | ✓ | ✓ | ✓ |
| `ROLE_REMOVER_PLANO` | Excluir planos | ✓ | ✓ | ✓ |
| `ROLE_ACOMPANHAR_JOGADORES` | Consultar dados de qualquer jogador e montar planos para ele | | ✓ | ✓ |
| `ROLE_MODERAR_JOGADORES` | Registrar ou corrigir sessões, séries e personagem de qualquer jogador | | | ✓ |

A permissão diz **o que** o usuário pode fazer; a posse diz **de quem**. Nos dados de jogador, o `@PreAuthorize` também chama o bean `ControleAcesso` (`@acesso`):

```java
@PostMapping("/usuarios/{usuarioId}/sessoes-treino")
@PreAuthorize("hasAuthority('ROLE_REGISTRAR_TREINO') and hasAuthority('SCOPE_write') and @acesso.podeAlterarJogador(#usuarioId)")
public SessaoTreinoResponse iniciar(@PathVariable Long usuarioId, ...)
```

| Regra de posse | Quem passa |
|---|---|
| `podeVerJogador(usuarioId)` | O próprio usuário ou quem tem `ROLE_ACOMPANHAR_JOGADORES` |
| `podeAlterarJogador(usuarioId)` | O próprio usuário ou quem tem `ROLE_MODERAR_JOGADORES` |
| `podeMontarPlanoPara(usuarioId)` | O próprio usuário ou quem tem `ROLE_ACOMPANHAR_JOGADORES` |
| `podeVerPlano(id)`, `podeAlterarPlano(id)` | O dono, o autor do plano ou quem tem `ROLE_ACOMPANHAR_JOGADORES` |
| `podeIndicarAutor(autorId)` | Autor vazio ou o próprio usuário; indicar outra pessoa exige `ROLE_MODERAR_JOGADORES` |
| `podeAtribuirPapeis(papeis)` | Sem papéis ou só JOGADOR; outros papéis exigem `ROLE_CADASTRAR_USUARIO` |

Resultado por papel:

| Ação | Jogador | Treinador | Administrador |
|---|---|---|---|
| Consultar o catálogo | ✓ | ✓ | ✓ |
| Cadastrar, alterar e excluir itens do catálogo | | | ✓ |
| Criar conta (`POST /api/usuarios`) | Público, sem token: sempre JOGADOR | | Com qualquer papel |
| Consultar, editar e excluir a própria conta | ✓ | ✓ | ✓ |
| Listar e consultar outros usuários | | ✓ | ✓ |
| Ativar e desativar contas; editar e excluir contas de outros | | | ✓ |
| Registrar sessões e séries; manter o personagem | Próprios | Próprios | De qualquer jogador |
| Consultar sessões, recordes, personagem e jornada | Próprios | De qualquer jogador | De qualquer jogador |
| Criar, alterar e excluir planos | Próprios | De qualquer jogador | De qualquer jogador |
| `GET /api/sessoes-treino` sem `usuarioId` | Só as próprias sessões | Todas | Todas |

Respostas de segurança, no mesmo formato dos demais erros:

```json
{
  "title": "Acesso negado",
  "status": 403,
  "detail": "Você não tem permissão para realizar esta operação",
  "instance": "/api/grupos-musculares",
  "erros": [
    {
      "mensagemUsuario": "Você não tem permissão para realizar esta operação",
      "mensagemDesenvolvedor": "org.springframework.security.authorization.AuthorizationDeniedException: Access Denied"
    }
  ]
}
```

O endpoint `/oauth/token` responde no formato do OAuth 2: `{"error": "invalid_grant", "error_description": "Usuário inexistente ou senha inválida"}`.

### Diferenças em relação ao curso

- **Servidor de autorização:** o curso usa o `spring-security-oauth2` (`@EnableAuthorizationServer`), projeto descontinuado e incompatível com o Spring Boot 4. O Spring Authorization Server atual segue o OAuth 2.1, que removeu o password flow. Para manter o fluxo das aulas, o endpoint `/oauth/token` foi escrito no projeto (`TokenController`), seguindo a RFC 6749 (seções 4.3, 5 e 6). A validação dos tokens usa o resource server oficial do Spring Security.
- **Escopos:** `#oauth2.hasScope('read')` virou `hasAuthority('SCOPE_read')`, o padrão do Spring Security atual.
- **Permissões por papel:** o curso liga as permissões direto ao usuário (`usuario_permissao`). Aqui elas pertencem aos papéis (`papel_permissao`), aproveitando o RBAC do checkpoint 1.
- **Posse dos dados:** além da permissão, cada endpoint de dados de jogador confere se o recurso pertence ao usuário logado. No curso, quem tem `ROLE_PESQUISAR_LANCAMENTO` vê os lançamentos de todos.
- **Logout:** o curso só apaga o cookie. Aqui o logout também invalida no servidor os refresh tokens emitidos até aquele momento (coluna `usuario.tokens_revogados_em`). O access token não tem estado e vale até expirar, por isso dura 30 minutos.
- **Tipo do token:** access e refresh token levam a claim `token_use`. Um refresh token enviado no cabeçalho `Authorization` é recusado.
- **CORS:** em vez de um `CorsFilter` escrito à mão, a configuração é entregue ao Spring Security (`http.cors()`), que responde ao preflight antes da autenticação.
- **Erros:** 401 e 403 seguem o formato RFC 9457 dos outros erros, com mensagens em `messages.properties`.
- **Basic com usuários do banco:** no perfil `basic-security`, o login também consulta a tabela `usuario`. O usuário recebe os escopos `read` e `write`, e as mesmas regras de `@PreAuthorize` valem nos dois perfis.

### Configuração em produção

| Variável | Padrão | Uso |
|---|---|---|
| `JWT_CHAVE_SECRETA` | Chave de desenvolvimento | Chave HMAC que assina os tokens, com no mínimo 32 bytes. Troque obrigatoriamente. |
| `SEGURANCA_HTTPS` | `false` | `true` marca o cookie do refresh token como `Secure` (só trafega em HTTPS). |
| `CORS_ORIGENS` | `http://localhost:4200` | Origens do frontend, separadas por vírgula. |
| `JWT_VALIDADE_ACCESS_TOKEN`, `JWT_VALIDADE_REFRESH_TOKEN` | `30m`, `24h` | Validade dos tokens. |
| `SPRING_PROFILES_ACTIVE` | Vazio (vale `oauth-security`) | `basic-security` troca para HTTP Basic. |

Troque também as senhas dos usuários iniciais e os segredos dos clientes OAuth (gere os hashes com `GeradorDeSenha`).

## Checkpoint 2: funcionalidades

As aulas usam o domínio financeiro do curso (categorias, pessoas e lançamentos). No IronQuest, as mesmas técnicas foram aplicadas a:

| Curso | IronQuest |
|---|---|
| `Categoria` | `GrupoMuscular` |
| `Pessoa` (com `ativo`) | `Usuario` (com `ativo`) |
| `Lancamento` | `SessaoTreino` e suas `Serie`s |
| `dataVencimento` (`LocalDate`) | `dataTreino` (`LocalDate`) |
| `LancamentoFilter` | `SessaoTreinoFilter` |
| `LancamentoRepositoryQuery` / `LancamentoRepositoryImpl` | `SessaoTreinoRepositoryQuery` / `SessaoTreinoRepositoryImpl` |
| `PessoaInexistenteOuInativaException` | `UsuarioInativoException` |
| `RecursoCriadoEvent` / `RecursoCriadoListener` | mesmos nomes, em `shared/event` |
| `AlgamoneyExceptionHandler` | `TratadorGlobalExcecoes` |

### Aula por aula

A coluna "Postman" indica a pasta da coleção [IronQuest.postman_collection.json](postman/IronQuest.postman_collection.json) que demonstra a aula.

| Aula | Aplicação no IronQuest | Onde está | Postman |
|---|---|---|---|
| 01. Modelo, repositório e recursos | Entidade `GrupoMuscular`, `GrupoMuscularRepository` (Spring Data JPA) e controller REST. | `treino/domain`, `treino/repository`, `treino/web/CatalogoTreinoController` | Aula 01 |
| 02. Cadastrando nova categoria | `POST /api/grupos-musculares` responde 201 com o recurso criado e o cabeçalho `Location`. | `CatalogoTreinoController.criarGrupo` | Aula 02 |
| 03. Desafio: novos recursos | Cadastros de usuário (a "pessoa" do curso), personagem, exercício, plano, recompensa e conquista. | controllers de cada módulo | Aula 03 |
| 04. Atributos desconhecidos | `spring.jackson.deserialization.fail-on-unknown-properties: true`. Um atributo extra gera 400 com "O atributo 'x' não é reconhecido". | `application.yml`, `TratadorGlobalExcecoes.handleHttpMessageNotReadable` | Aula 04 |
| 05. Tratando erros com ExceptionHandler | `@RestControllerAdvice` que estende `ResponseEntityExceptionHandler`. Cada erro traz `mensagemUsuario` (do `messages.properties`) e `mensagemDesenvolvedor` (causa técnica). | `shared/web/TratadorGlobalExcecoes`, `shared/web/Erro`, `resources/messages.properties` | Aula 05 |
| 06. Bean Validation | `@Valid` nos DTOs de entrada. As mensagens e os rótulos dos campos vêm do `messages.properties` (ex.: "Nome é obrigatório(a)"). | `*/web/dto`, `messages.properties` | Aula 06 |
| 07. Controlando eventos | Todo POST que cria recurso publica `RecursoCriadoEvent`. O `RecursoCriadoListener` monta o `Location`, inclusive em rotas aninhadas (ex.: `/api/usuarios/1/personagem` gera `/api/personagens/3`). | `shared/event` | Aula 07 |
| 08. Desafio: atualizar e deletar | `PUT` e `DELETE` em todos os recursos. | controllers | Aula 08 |
| 08. Comentário 1: recurso não encontrado | `RecursoNaoEncontradoException` gera 404 com "Usuário de id 5 não encontrado(a)". | `shared/exception` | Aulas 01 e 08 |
| 08. Comentário 2: classe Service | Regras de negócio nas classes `*Service` (e-mail único, uma sessão em andamento, autor do plano). Os controllers só delegam. | `*/service` | Aula 08 |
| 09. Atualização parcial | `PUT /api/usuarios/{id}/ativo`, `/api/exercicios/{id}/ativo` e `/api/planos-treino/{id}/ativo`. O corpo é `true` ou `false` e a resposta é 204. | `UsuarioController`, `CatalogoTreinoController`, `PlanoTreinoController` | Aula 09 |
| 10. Relacionamento entre recursos | Plano → usuário, autor e exercícios; sessão → usuário e plano; série → sessão e exercício. As respostas trazem o recurso relacionado como `{ "id", "nome" }`. | entidades `@ManyToOne`/`@OneToMany`, `shared/web/dto/ReferenciaResponse` | Aula 10 |
| 11. Desafio: listar com relacionamentos e `LocalDate` | Nova coluna `data_treino` (`LocalDate`), calculada no fuso `America/Sao_Paulo`. A listagem de sessões traz usuário e plano relacionados. | `V6__adicionar_data_treino.sql`, `SessaoTreino`, `TempoConfig` | Aula 11 |
| 12. Validando inconsistências | Violação de restrição do banco (ex.: excluir exercício já usado em plano) gera 409 "Operação não permitida", com a causa SQL em `mensagemDesenvolvedor`. | `TratadorGlobalExcecoes.tratarIntegridade` | Aula 12 |
| 13. Desafio: Bean Validation nas classes | Todos os DTOs validados, incluindo itens aninhados do plano (`itens[0].seriesAlvo`) e o filtro de pesquisa (`@AssertTrue` no período). | `*/web/dto`, `SessaoTreinoFilter` | Aula 13 |
| 14. Regra: não salvar com pessoa inativa | `UsuarioInativoException` (422). Usuário inativo não inicia nem finaliza sessão, não registra nem corrige séries e não cria plano ou personagem. | `Usuario.exigirAtivo`, `SessaoTreino`, `UsuarioService.buscarAtivo` | Aula 14 |
| 15. Filtro na pesquisa | `GET /api/sessoes-treino` filtra por usuário, status, plano, exercício, período e texto. A consulta usa Criteria API com o metamodelo JPA (`SessaoTreino_`). | `treino/repository/filter`, `treino/repository/sessao` | Aula 15 |
| 16. Paginação | `Pageable` (`page`, `size`, `sort`) com resposta `PagedModel`. A ordenação só aceita `dataTreino`, `iniciadaEm` e `volumeTotalKg`. | `SessaoTreinoController.pesquisar`, `SessaoTreinoRepositoryImpl` | Aula 16 |

### Diferenças em relação ao curso

- **Envelope de erro:** os erros seguem a RFC 9457 (`application/problem+json`). A lista `erros` mantém `mensagemUsuario` e `mensagemDesenvolvedor`, como no curso.
- **DTOs:** requisições e respostas são records Java, e não as próprias entidades. Por isso a Bean Validation fica nos DTOs.
- **Códigos HTTP:** conflitos respondem 409 e regras de negócio respondem 422. O curso usa 400 para os dois.
- **Recurso inexistente:** no Spring Data 3 ou superior, `deleteById` não lança mais `EmptyResultDataAccessException`. Os services verificam a existência e lançam `RecursoNaoEncontradoException` (404).
- **Atualização:** em vez de `BeanUtils.copyProperties`, as entidades expõem métodos de domínio (`atualizar`, `definirAtivo`), que preservam as regras.
- **Detalhes técnicos:** `ironquest.erros.expor-detalhes=false` oculta `mensagemDesenvolvedor`. Use essa opção em produção.

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.1 (Web MVC, Data JPA, Validation, Security) |
| Persistência | Hibernate 7 (Criteria API e metamodelo JPA), MySQL 8.4, Flyway 12 |
| JSON | Jackson 3 |
| Segurança | Spring Security 7: HTTP Basic, OAuth 2 Resource Server, JWT (Nimbus JOSE, HS256) e BCrypt |
| Documentação | springdoc-openapi 3 (Swagger UI) |
| Testes | JUnit 5, MockMvc, Testcontainers (MySQL), Postman/Newman |

A proposta inicial citava PostgreSQL. O projeto usa MySQL, conforme a lista de softwares da disciplina.

## Arquitetura

A API é um **monólito modular**: um único deploy, dividido em módulos de domínio com as mesmas camadas.

```
br.edu.utfpr.ironquest
├── shared        EntidadeBase, exceções, tratador de erros, eventos, relógio, BCrypt
│   ├── event         RecursoCriadoEvent, RecursoCriadoListener
│   ├── exception     IronQuestException e subclasses (404, 409, 422, 400)
│   ├── openapi       OpenApiConfig (configuração da documentação)
│   └── web           TratadorGlobalExcecoes, Erro, ReferenciaResponse
├── seguranca     Spring Security (checkpoint 3)
│   ├── config        BasicSecurityConfig, OAuthSecurityConfig, AuthorizationServerConfig, ResourceServerConfig
│   ├── token         TokenController (/oauth/token), EmissorTokens, cookie do refresh token, logout
│   ├── usuario       AppUserDetailsService, UsuarioSistema
│   ├── acesso        ControleAcesso (@acesso no @PreAuthorize), UsuarioLogado
│   ├── cors          CorsConfig
│   └── util          GeradorDeSenha
├── usuario       Usuario, Papel, Permissao, UsuarioInativoException
├── personagem    Personagem, Atributo, objetivos pessoais
├── treino        GrupoMuscular, Exercicio, PlanoTreino, SessaoTreino, Serie, RecordePessoal
│   └── repository
│       ├── filter    SessaoTreinoFilter
│       └── sessao    SessaoTreinoRepositoryQuery, SessaoTreinoRepositoryImpl (Criteria API)
└── progressao    Recompensa, Conquista, Missao, Objetivo, EventoProgressao

Cada módulo:
  domain/       entidades JPA e regras de domínio (ex.: SessaoTreino.finalizar)
  repository/   interfaces Spring Data JPA
  service/      casos de uso, transações e conversão para DTO
  web/          controllers REST e DTOs (records Java)
```

```mermaid
flowchart LR
    Angular[Frontend Angular] -->|POST /oauth/token| Token
    Angular -->|HTTP/JSON + Bearer JWT| Filtros
    subgraph API Spring Boot
        Token[TokenController: emite JWT] -.->|refresh token em cookie| Angular
        Filtros[Spring Security: CORS + validação do JWT] --> Web
        Web[web: controllers + DTOs + @PreAuthorize] --> Service[service: regras de negócio]
        Web -.->|publica| Evento[RecursoCriadoEvent]
        Evento -.-> Listener[RecursoCriadoListener: Location]
        Service --> Domain[domain: entidades]
        Service --> Repo[repository: Spring Data + Criteria API]
        Erros[TratadorGlobalExcecoes] -.->|messages.properties| Web
    end
    Repo -->|Hibernate| DB[(MySQL)]
    Flyway[Flyway] -->|migrações V1 a V8| DB
```

Regras de dependência:

- Os controllers só chamam services. Os services devolvem DTOs, nunca entidades (`open-in-view` desligado).
- Um módulo acessa outro pelo service público, e não pelo repositório do outro módulo.
- O esquema pertence ao Flyway. O Hibernate roda com `ddl-auto: validate` e a aplicação não sobe se o mapeamento divergir das tabelas.

## Formato dos erros

Todos os erros têm o mesmo formato. Exemplo de `POST /api/usuarios` com dados inválidos:

```json
{
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos são inválidos",
  "instance": "/api/usuarios",
  "erros": [
    {
      "campo": "email",
      "mensagemUsuario": "E-mail deve ser um e-mail válido",
      "mensagemDesenvolvedor": "Field error in object 'criarUsuarioRequest' on field 'email': rejected value [x]; ..."
    },
    { "campo": "nome", "mensagemUsuario": "Nome é obrigatório(a)", "mensagemDesenvolvedor": "..." }
  ]
}
```

| Situação | Status | Exemplo de `mensagemUsuario` |
|---|---|---|
| JSON malformado, corpo ausente, atributo desconhecido, valor fora do enum | 400 | O atributo 'apelido' não é reconhecido |
| Bean Validation | 400 | Senha deve ter entre 8 e 72 caracteres |
| Parâmetro com tipo errado, ordenação não permitida | 400 | Valor 'abc' inválido para o parâmetro 'id' |
| Sem token, token inválido ou expirado | 401 | Autentique-se para acessar este recurso |
| Sem permissão, escopo ou posse do recurso | 403 | Você não tem permissão para realizar esta operação |
| Recurso inexistente | 404 | Sessão de treino de id 9 não encontrado(a) |
| Duplicidade ou vínculo | 409 | Já existe um usuário com o e-mail ana@ironquest.dev |
| Restrição do banco violada | 409 | Operação não permitida: o registro está vinculado a outros dados... |
| Regra de negócio | 422 | O usuário 4 está inativo e não pode registrar treinos |

## Pesquisa de sessões (filtro e paginação)

`GET /api/sessoes-treino` e `GET /api/usuarios/{usuarioId}/sessoes-treino` aceitam os parâmetros abaixo, todos opcionais:

| Parâmetro | Exemplo | Efeito |
|---|---|---|
| `usuarioId` | `1` | Sessões do usuário |
| `status` | `FINALIZADA` | `EM_ANDAMENTO`, `FINALIZADA` ou `CANCELADA` |
| `planoTreinoId` | `2` | Sessões feitas com o plano |
| `exercicioId` | `11` | Sessões com ao menos uma série do exercício |
| `dataTreinoDe`, `dataTreinoAte` | `2026-09-01` | Período (inclusivo), no formato `yyyy-MM-dd` |
| `observacoes` | `pernas` | Trecho das observações, sem diferenciar maiúsculas |
| `page`, `size` | `0`, `10` | Página (começa em 0) e tamanho (padrão 10, máximo 50) |
| `sort` | `volumeTotalKg,desc` | `dataTreino`, `iniciadaEm` ou `volumeTotalKg`. Sem `sort`, os treinos mais recentes vêm primeiro. |

Exemplo: `GET /api/sessoes-treino?usuarioId=1&size=2`

```json
{
  "content": [
    {
      "id": 3,
      "usuario": { "id": 1, "nome": "Vitor Eduardo Kenor" },
      "planoTreino": null,
      "status": "CANCELADA",
      "dataTreino": "2026-09-30",
      "iniciadaEm": "2026-10-01T01:30:00Z",
      "finalizadaEm": null,
      "volumeTotalKg": 0.00
    }
  ],
  "page": { "size": 2, "number": 0, "totalElements": 3, "totalPages": 2 }
}
```

A sessão acima começou às 01:30 em UTC. No fuso de Brasília, isso ainda é 30/09, e por isso `dataTreino` é `2026-09-30`.

## Modelo de dados

```mermaid
erDiagram
    USUARIO ||--o{ USUARIO_PAPEL : possui
    PAPEL ||--o{ USUARIO_PAPEL : atribuido
    PAPEL ||--o{ PAPEL_PERMISSAO : concede
    PERMISSAO ||--o{ PAPEL_PERMISSAO : atribuida
    USUARIO ||--o| PERSONAGEM : controla
    PERSONAGEM ||--|{ ATRIBUTO : tem
    GRUPO_MUSCULAR ||--o{ EXERCICIO : agrupa
    USUARIO ||--o{ PLANO_TREINO : segue
    USUARIO |o--o{ PLANO_TREINO : "monta (autor)"
    PLANO_TREINO ||--|{ ITEM_PLANO_TREINO : contem
    EXERCICIO ||--o{ ITEM_PLANO_TREINO : prescrito
    USUARIO ||--o{ SESSAO_TREINO : realiza
    PLANO_TREINO |o--o{ SESSAO_TREINO : base
    SESSAO_TREINO ||--o{ SERIE : registra
    EXERCICIO ||--o{ SERIE : executado
    USUARIO ||--o{ RECORDE_PESSOAL : detem
    EXERCICIO ||--o{ RECORDE_PESSOAL : mede
    SERIE |o--o{ RECORDE_PESSOAL : origem
    RECOMPENSA |o--o{ CONQUISTA : concede
    PERSONAGEM ||--o{ CONQUISTA_PERSONAGEM : obtem
    CONQUISTA ||--o{ CONQUISTA_PERSONAGEM : obtida
    PERSONAGEM ||--o{ MISSAO : recebe
    RECOMPENSA |o--o{ MISSAO : concede
    MISSAO ||--|{ OBJETIVO : define
    EXERCICIO |o--o{ OBJETIVO : alvo
    PERSONAGEM ||--o{ EVENTO_PROGRESSAO : historico
    SESSAO_TREINO |o--o{ EVENTO_PROGRESSAO : origem

    USUARIO {
        bigint id PK
        varchar email UK
        varchar senha_hash
        boolean ativo
        datetime tokens_revogados_em
    }
    PERMISSAO {
        bigint id PK
        varchar codigo UK
        varchar descricao
    }
    SESSAO_TREINO {
        bigint id PK
        bigint usuario_id FK
        varchar status
        datetime iniciada_em
        date data_treino
        decimal volume_total_kg
        bigint versao
    }
    SERIE {
        bigint id PK
        bigint sessao_treino_id FK
        int repeticoes
        decimal carga_kg
        decimal rpe
        decimal volume_kg
        decimal um_rm_estimado_kg
    }
    EVENTO_PROGRESSAO {
        bigint id PK
        bigint personagem_id FK
        varchar chave_idempotencia UK
    }
```

| Migração | Conteúdo |
|---|---|
| `V1__criar_modulo_usuario` | `papel`, `usuario`, `usuario_papel` |
| `V2__criar_modulo_personagem` | `personagem`, `atributo` |
| `V3__criar_modulo_treino` | `grupo_muscular`, `exercicio`, `plano_treino`, `item_plano_treino`, `sessao_treino`, `serie`, `recorde_pessoal` |
| `V4__criar_modulo_progressao` | `recompensa`, `conquista`, `conquista_personagem`, `missao`, `objetivo`, `evento_progressao` |
| `V5__inserir_dados_iniciais` | 3 papéis, 10 grupos musculares, 17 exercícios, 5 recompensas e 5 conquistas |
| `V6__adicionar_data_treino` | Coluna `data_treino` (preenchida para sessões antigas) e índice `(usuario_id, data_treino)` |
| `V7__criar_permissoes_e_usuarios_iniciais` | `permissao`, `papel_permissao`, 13 permissões distribuídas entre os papéis e 3 usuários iniciais (administrador, treinador e jogador) |
| `V8__adicionar_revogacao_tokens` | Coluna `usuario.tokens_revogados_em`, preenchida no logout |

Integridade garantida pelo banco:

- `UNIQUE` em `evento_progressao.chave_idempotencia` (premiação única) e em `conquista_personagem (personagem_id, conquista_id)`.
- Um personagem por usuário. Um recorde atual por usuário, exercício e tipo.
- `CHECK` para enums, RPE de 1 a 10, RIR de 0 a 10, repetições, carga e chefe das missões `CHEFE`.
- Chaves estrangeiras sem cascata nos catálogos: exercício usado em plano, série ou recorde não pode ser excluído (aula 12).
- `ON DELETE CASCADE` a partir do usuário: excluir a conta remove personagem, planos, sessões, séries, recordes e progressão.

## Regras de domínio

- **Volume da série:** `carga × repetições`.
- **1RM estimado (Epley):** `carga × (1 + repetições / 30)`. Com 1 repetição, o 1RM é a própria carga.
- **Volume da sessão:** soma das séries de `TRABALHO`. Séries de `AQUECIMENTO` não contam.
- **Recordes:** calculados na finalização da sessão (maior carga, maior 1RM estimado e maior volume em uma série).
- **Finalização idempotente:** reenviar a finalização devolve `jaEstavaFinalizada: true` sem recalcular nada.
- **Uma sessão em andamento por usuário.** Séries só podem ser registradas, corrigidas ou removidas em sessão `EM_ANDAMENTO`.
- **Sessão finalizada não pode ser excluída** (422). Sessões em andamento ou canceladas podem ser excluídas.
- **Usuário inativo não registra treinos** (422).
- **Exercício inativo** não entra em planos nem em séries novas, mas continua no histórico.

## Como executar

### Pré-requisitos

- JDK 21 (ex.: Eclipse Temurin 21);
- MySQL Community 8.x, ou Docker;
- Spring Tool Suite 4 ou mais recente (o STS 3 não suporta Java 21 nem Spring Boot 4);
- Postman.

### 1. Banco de dados

**Opção A: MySQL Community instalado.** A API cria o banco `ironquest` automaticamente. Informe usuário e senha com as variáveis `DB_USERNAME` e `DB_PASSWORD` (padrão `root`/`root`) ou edite `src/main/resources/application.yml`.

**Opção B: Docker.**

```bash
docker compose up -d
```

### 2. Rodar no Spring Tool Suite

1. Abra **File > Import > Maven > Existing Maven Projects** e selecione a pasta `ironquest-api`.
2. Confirme que o projeto usa o JDK 21 em **Project > Properties > Java Build Path**.
3. Clique com o botão direito em `IronQuestApplication` e escolha **Run As > Spring Boot App**.
4. Se a senha do MySQL não for `root`, defina `DB_PASSWORD` em **Run Configurations > Environment**.
5. Para testar o HTTP Basic (aulas 01 e 02), informe `basic-security` no campo **Profile** do **Run Configurations**. Sem perfil, a API usa OAuth 2 com JWT.

Classes como `SessaoTreino_` são geradas na compilação pelo `hibernate-processor`. Se o STS indicar que elas não existem, clique com o botão direito no projeto e escolha **Maven > Update Project**.

### 3. Rodar pela linha de comando

```bash
./mvnw spring-boot:run        # Linux/macOS
mvnw.cmd spring-boot:run      # Windows
```

### 4. Endereços

- API: `http://localhost:8080/api` (exige token; veja [Como autenticar](#como-autenticar))
- Token (OAuth 2): `http://localhost:8080/oauth/token`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- OpenAPI YAML: `http://localhost:8080/v3/api-docs.yaml`

### 5. Swagger/OpenAPI: arquivos e apresentação

O material da documentação está separado na pasta [swagger/](swagger/README.md), com um roteiro de apresentação e uma tabela que distingue configurações escritas no projeto dos contratos gerados automaticamente.

- Configuração Java: `src/main/java/br/edu/utfpr/ironquest/shared/openapi/OpenApiConfig.java`.
- Configuração do springdoc: `src/main/resources/openapi/swagger.yml`, importada por `application.yml`.
- Contratos exportados: `swagger/gerado/openapi.json` e `swagger/gerado/openapi.yaml`.

Com a API em execução, atualize os arquivos gerados:

```bash
bash swagger/exportar.sh
```

## Endpoints

Todos os endpoints exigem `Authorization: Bearer <access_token>`, exceto o cadastro público (`POST /api/usuarios`), o endpoint de token (cliente via HTTP Basic) e a documentação. As permissões de cada um estão em [Permissões de acesso](#permissões-de-acesso-desafio).

| Recurso | Endpoints |
|---|---|
| Autenticação | `POST /oauth/token` (`grant_type=password` ou `refresh_token`) · `DELETE /tokens/revoke` (logout) |
| Papéis | `GET /api/papeis` |
| Usuários | `GET /api/usuarios?ativo=` · `POST /api/usuarios` · `GET, PUT, DELETE /api/usuarios/{id}` · `PUT /api/usuarios/{id}/ativo` |
| Personagem | `POST, GET /api/usuarios/{usuarioId}/personagem` · `GET, PUT /api/personagens/{id}` |
| Grupos musculares | `GET, POST /api/grupos-musculares` · `GET, PUT, DELETE /api/grupos-musculares/{id}` |
| Exercícios | `GET /api/exercicios?grupoMuscularId=&ativo=` · `POST /api/exercicios` · `GET, PUT, DELETE /api/exercicios/{id}` · `PUT /api/exercicios/{id}/ativo` |
| Planos de treino | `GET, POST /api/usuarios/{usuarioId}/planos-treino` · `GET, PUT, DELETE /api/planos-treino/{id}` · `PUT /api/planos-treino/{id}/ativo` |
| Sessões de treino | `GET /api/sessoes-treino` (filtro e paginação) · `GET, POST /api/usuarios/{usuarioId}/sessoes-treino` · `GET, DELETE /api/sessoes-treino/{id}` |
| Séries | `POST /api/sessoes-treino/{id}/series` · `GET, PUT, DELETE /api/sessoes-treino/{id}/series/{serieId}` |
| Ciclo da sessão | `POST /api/sessoes-treino/{id}/finalizar` · `POST /api/sessoes-treino/{id}/cancelar` |
| Recordes | `GET /api/usuarios/{usuarioId}/recordes?exercicioId=` |
| Recompensas | `GET, POST /api/recompensas` · `GET, PUT, DELETE /api/recompensas/{id}` |
| Conquistas | `GET, POST /api/conquistas` · `GET, PUT, DELETE /api/conquistas/{id}` |
| Jornada | `GET /api/personagens/{id}/missoes?status=` · `/conquistas` · `/eventos` |

## Testes

### Postman

1. Importe `postman/IronQuest.postman_collection.json`.
2. Com a API rodando, use **Run collection**.

A coleção tem 111 requisições em 26 pastas, uma por aula, executadas em ordem. A primeira pasta faz o login do administrador e guarda o access token, usado pela autenticação Bearer da coleção. As pastas "Seg." demonstram as aulas de segurança: 401 e 403, erros do OAuth 2, conteúdo do JWT, renovação pelo cookie, CORS, permissões de jogador, treinador e cliente `mobile`, e logout. As 206 asserções conferem status, mensagens, cabeçalhos, cookies, filtros e paginação. A última pasta remove os dados criados, então a coleção pode ser executada várias vezes.

Pela linha de comando:

```bash
npx newman run postman/IronQuest.postman_collection.json
```

### JUnit

Os testes de integração precisam do Docker em execução (Testcontainers sobe um MySQL 8.4 descartável). Eles fazem login de verdade em `/oauth/token`: as requisições da classe base `TesteIntegracao` levam o token do administrador inicial.

```bash
./mvnw test
```

| Classe | O que verifica |
|---|---|
| `CalculadoraDesempenhoTest` | Fórmulas de volume e 1RM |
| `FluxoTreinoIntegrationTest` | Fluxo completo: cadastro, sessão, séries, finalização idempotente e recordes |
| `TratamentoErrosIntegrationTest` | Aulas 04, 05, 06, 12 e 13: atributo desconhecido, JSON inválido, Bean Validation, 404 e "operação não permitida" |
| `RegrasCadastroIntegrationTest` | Aulas 07, 08, 09 e 14: `Location`, atualização parcial, usuário inativo e exclusões |
| `PesquisaSessoesIntegrationTest` | Aulas 10, 11, 15 e 16: relacionamentos, `LocalDate`, filtros, paginação e ordenação |
| `RestricoesBancoTest` | Restrições do banco: idempotência, unicidade, `CHECK` e cascata |
| `SegurancaIntegrationTest` | Checkpoint 3: 401 e 403 padronizados, password flow e erros do OAuth 2, claims do JWT, cookie e rotação do refresh token, CORS, cliente `mobile` só leitura, cadastro público, posse dos dados de jogador, treinador, usuário inativo e logout |
| `SegurancaBasicIntegrationTest` | Aulas 01 e 02: perfil `basic-security` com usuários e permissões do banco |
| `MensagensTest` | Toda chave de mensagem usada no código existe em `messages.properties` |
