# Forja

## Descrição do sistema

Forja é um RPG de progressão física baseado em treinos reais de musculação. O jogador cria um personagem, registra as sessões de treino (exercícios, séries, repetições e cargas) e, a cada treino finalizado, o personagem ganha experiência, sobe de nível, evolui os atributos Força, Resistência, Vigor e Disciplina, conquista medalhas, avança na missão da semana e causa dano no chefe da vez. Recordes pessoais (maior carga, maior 1RM estimado e maior volume em uma série) são calculados automaticamente.

O sistema tem três papéis: **jogador** (registra os próprios treinos e planos), **treinador** (acompanha jogadores e monta planos para eles) e **administrador** (gerencia usuários e os catálogos de exercícios, grupos musculares, conquistas e recompensas).

É composto por dois projetos:

- `forja-api`: API REST em Spring Boot (pasta [forja-api](forja-api));
- `forja-ui`: frontend em Angular com PrimeNG (pasta [forja-ui](forja-ui)).

Projeto final da disciplina Tecnologia em Desenvolvimento de Sistemas (UTFPR, Campus Santa Helena), aluno Vitor Eduardo de Lima Kenor.

## Tecnologias utilizadas


| Camada              | Tecnologias                                                                                |
| ------------------- | ------------------------------------------------------------------------------------------ |
| Back-end            | Java 21, Spring Boot 4.1 (Web MVC, Data JPA, Validation, Security), Hibernate 7, Jackson 3 |
| Segurança           | Spring Security 7, OAuth 2 (password flow), JWT (HS256), BCrypt, CORS                      |
| Banco de dados      | MySQL 8.4, Flyway (migrações V1 a V9)                                                      |
| Documentação da API | springdoc-openapi (Swagger UI)                                                             |
| Front-end           | Angular 21, PrimeNG 21, PrimeIcons, TypeScript, SCSS                                       |
| Testes              | JUnit 5, MockMvc, Testcontainers, Postman/Newman                                           |


## Instruções para executar o projeto

**Opção 1: tudo no Docker (MySQL, API e frontend).** Requer apenas o Docker. Na raiz do repositório:

```bash
docker compose up -d --build
```

Acesse o sistema em [http://localhost:4200](http://localhost:4200) e o Swagger em [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html). Para parar: `docker compose down` (acrescente `-v` para apagar os dados e recomeçar do zero).

**Opção 2: rodando cada projeto.** Pré-requisitos: JDK 21, Node.js 22 ou 24 com npm, MySQL 8 (ou Docker) e Postman.

1. Configure o banco de dados conforme a seção seguinte.
2. Inicie a API (porta 8080):
   ```bash
    cd forja-api
    ./mvnw spring-boot:run        # Linux/macOS
    mvnw.cmd spring-boot:run      # Windows
   ```

    No Spring Tool Suite: **File > Import > Maven > Existing Maven Projects**, selecione a pasta `forja-api` e execute `ForjaApplication` com **Run As > Spring Boot App**.
3. Inicie o frontend (porta 4200):
   ```bash
    cd forja-ui
    npm install
    npm start
   ```
4. Acesse:
   - Sistema: [http://localhost:4200](http://localhost:4200)
   - Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
5. Testes dos endpoints: importe `postman/Forja.postman_collection.json` no Postman e use **Run collection** com a API rodando (ou `npx newman run postman/Forja.postman_collection.json`).
6. Testes automatizados da API (exigem Docker): `cd forja-api && ./mvnw test`.

## Instruções para configurar o banco de dados

A API usa MySQL e cria o banco `forja` automaticamente na primeira execução. As tabelas e os dados iniciais são criados pelo Flyway a partir dos scripts em `forja-api/src/main/resources/db/migration` (V1 a V9).

**Opção A: MySQL instalado.** Por padrão a API conecta em `localhost:3306` com usuário `root` e senha `root`. Para usar outras credenciais, defina as variáveis de ambiente antes de iniciar a API:

```bash
DB_USERNAME=seu_usuario DB_PASSWORD=sua_senha ./mvnw spring-boot:run
```

Também é possível alterar a URL completa com `DB_URL` ou editar `forja-api/src/main/resources/application.yml`.

**Opção B: Docker.** Sobe um MySQL 8.4 já com o banco `forja` e as credenciais padrão (o `docker compose` da raiz já inclui este banco):

```bash
cd forja-api
docker compose up -d
```

## Usuário/senha inicial

Criados pela migração V7 (e-mails ajustados na V9):


| Papel         | E-mail                                            | Senha        |
| ------------- | ------------------------------------------------- | ------------ |
| Administrador | [admin@forja.dev](mailto:admin@forja.dev)         | admin123     |
| Treinador     | [treinador@forja.dev](mailto:treinador@forja.dev) | treinador123 |
| Jogador       | [jogador@forja.dev](mailto:jogador@forja.dev)     | jogador123   |


Novos jogadores podem criar a própria conta na tela de cadastro do sistema.

## Informações sobre autenticação

- A API usa **OAuth 2 com password flow e token JWT**. O login é feito em `POST /oauth/token` com `grant_type=password`, `username` (e-mail) e `password`. O cliente OAuth se identifica por HTTP Basic: `angular` / `@ngul@r0` (leitura e escrita) ou `mobile` / `m0b1l30` (somente leitura).
- O **access token** é um JWT assinado com HMAC-SHA256, válido por 30 minutos, enviado em todas as chamadas como `Authorization: Bearer <token>`. Ele traz o id, o nome, os papéis e as permissões do usuário.
- O **refresh token** (24 horas) fica em um cookie `HttpOnly`. A renovação é feita em `POST /oauth/token` com `grant_type=refresh_token`. O frontend renova o access token automaticamente quando ele expira.
- O **logout** é feito em `DELETE /tokens/revoke`, que invalida os refresh tokens do usuário e apaga o cookie.
- Cada endpoint exige uma permissão (`ROLE_...`) e um escopo (`read` ou `write`), conferidos com `@PreAuthorize`; jogadores só acessam os próprios dados.
- O cadastro de conta (`POST /api/usuarios`) e a documentação Swagger são públicos.
- Alternativa: iniciando a API com o perfil `basic-security` (`SPRING_PROFILES_ACTIVE=basic-security`), a autenticação passa a ser **HTTP Basic** com e-mail e senha.