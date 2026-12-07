# Swagger e OpenAPI — Forja

Esta pasta reúne o material para apresentar a documentação da API e os arquivos exportados. A API já gera o contrato a partir dos controllers e DTOs usando a dependência `springdoc-openapi-starter-webmvc-ui`, declarada no [pom.xml](../pom.xml).

## O que é cada coisa

| Nome | Função no projeto |
|---|---|
| **OpenAPI** | Especificação que descreve rotas, parâmetros, corpos de requisição, respostas e modelos de dados da API. |
| **springdoc** | Biblioteca que examina o código Java da aplicação em execução e gera o documento OpenAPI. |
| **Swagger UI** | Página interativa que lê o documento OpenAPI, mostra os endpoints e permite enviar requisições pelo botão **Try it out**. |

```text
Controllers + DTOs + configuração OpenAPI
                    ↓ springdoc
              Documento OpenAPI
                 ↙          ↘
           Swagger UI     exportar.sh
                              ↓
                      swagger/gerado/
                      ├── openapi.json
                      └── openapi.yaml
```

## Arquivos escritos e arquivos gerados

| Arquivo ou pasta | Origem | O que explicar na apresentação |
|---|---|---|
| [pom.xml](../pom.xml) | Escrito no projeto | A dependência `springdoc-openapi-starter-webmvc-ui` fornece o gerador e a interface Swagger UI. |
| [OpenApiConfig.java](../src/main/java/br/edu/utfpr/forja/shared/openapi/OpenApiConfig.java) | Escrito no projeto | Classe de configuração em um pacote próprio, `shared.openapi`. Define título, versão, descrição e os esquemas de segurança (OAuth 2 password flow, Bearer JWT e HTTP Basic do cliente) usados pelo botão **Authorize**. |
| [openapi/swagger.yml](../src/main/resources/openapi/swagger.yml) | Escrito no projeto | Configura o endereço da documentação, a ordenação e o `client_id` preenchido no login do Swagger UI. É carregado pelo `spring.config.import` de `application.yml`. **Não é o contrato gerado**, apesar da extensão YAML. |
| `src/main/java/br/edu/utfpr/forja/*/web/*Controller.java` | Escrito no projeto | Os mapeamentos HTTP definem as rotas. `@Tag` agrupa endpoints e `@Operation` acrescenta descrições. |
| `src/main/java/br/edu/utfpr/forja/*/web/dto/` | Escrito no projeto | Os records e suas validações descrevem os dados de entrada e saída. O springdoc usa essas informações nos schemas. |
| [exportar.sh](exportar.sh) | Escrito no projeto | Baixa os dois formatos gerados pela aplicação para esta pasta. Requer Bash e curl. |
| [gerado/openapi.json](gerado/openapi.json) | **Gerado pelo springdoc e exportado** | Contrato em JSON, obtido de `/v3/api-docs`. Pode ser importado no Postman e em ferramentas compatíveis com OpenAPI. |
| [gerado/openapi.yaml](gerado/openapi.yaml) | **Gerado pelo springdoc e exportado** | O mesmo contrato em YAML, obtido de `/v3/api-docs.yaml`, mais fácil de percorrer durante a apresentação. |
| Página `/swagger-ui.html` | Fornecida pela dependência | A interface é servida pelo springdoc; não há uma página HTML do Swagger escrita manualmente neste repositório. |

As anotações de documentação continuam junto dos endpoints e DTOs que descrevem. A configuração específica fica nas pastas `shared/openapi` e `resources/openapi`, e o material exportado fica em `swagger/gerado`.

**Não edite os arquivos de `gerado/` manualmente.** Eles são uma fotografia da API no momento da exportação. Para alterar a documentação, ajuste o código/configuração, reinicie a API e exporte novamente. A Swagger UI consulta o documento da aplicação em execução, não esses arquivos salvos.

## Executar e atualizar os arquivos

1. Inicie o MySQL conforme o [README principal](../../README.md#instruções-para-configurar-o-banco-de-dados).
2. Inicie a API com Java 21:

   ```bash
   bash mvnw spring-boot:run
   ```

   No Windows, use `mvnw.cmd spring-boot:run`.

3. Abra a documentação:

   | Endereço padrão | Conteúdo |
   |---|---|
   | http://localhost:8080/swagger-ui.html | Interface Swagger UI |
   | http://localhost:8080/v3/api-docs | Contrato OpenAPI em JSON |
   | http://localhost:8080/v3/api-docs.yaml | Contrato OpenAPI em YAML |

4. Em outro terminal, na raiz do projeto, atualize os arquivos:

   ```bash
   bash swagger/exportar.sh
   ```

   Se a API estiver em outra porta ou tiver um caminho base:

   ```bash
   bash swagger/exportar.sh http://localhost:8081
   ```

   O script sempre grava em `swagger/gerado/`, mesmo quando executado a partir de outra pasta. Se o download falhar, preserva os arquivos anteriores.

   No Windows, execute o script no Git Bash ou WSL. Outra opção, em PowerShell na raiz do projeto, é baixar diretamente com `curl.exe`:

   ```powershell
   New-Item -ItemType Directory -Force swagger/gerado
   curl.exe --fail http://localhost:8080/v3/api-docs -o swagger/gerado/openapi.json
   curl.exe --fail http://localhost:8080/v3/api-docs.yaml -o swagger/gerado/openapi.yaml
   ```

Os arquivos exportados podem ser lidos sem iniciar a aplicação. Para usar **Try it out**, a API e o banco precisam estar em execução; as requisições usam os dados reais desse ambiente.

Desde o checkpoint 3, a API exige token. Antes do **Try it out**, clique em **Authorize**, escolha `oauth2 (OAuth2, password)` e informe um usuário (ex.: `admin@forja.dev` / `admin123`), o `client_id` `angular` e o `client_secret` `@ngul@r0`. O Swagger UI chama `POST /oauth/token` e passa a enviar o access token nas requisições.

## Roteiro de apresentação

1. **Mostre a dependência no `pom.xml`.** “Esta biblioteca gera a documentação a partir da API Spring Boot e fornece a página Swagger UI.”
2. **Abra `OpenApiConfig.java` e `openapi/swagger.yml`.** Mostre onde são definidos o título, a versão e os endereços da documentação.
3. **Abra o [UsuarioController](../src/main/java/br/edu/utfpr/forja/usuario/web/UsuarioController.java).** Relacione `@GetMapping`, `@PostMapping`, `@Tag` e `@Operation` aos endpoints exibidos na interface.
4. **Abra o [CriarUsuarioRequest](../src/main/java/br/edu/utfpr/forja/usuario/web/dto/CriarUsuarioRequest.java).** Mostre como os campos do DTO e as validações aparecem no schema de entrada.
5. **Abra a Swagger UI e faça login.** Clique em **Authorize** e use o fluxo password (veja acima). Depois expanda **Catálogo de treino → GET /api/grupos-musculares**, clique em **Try it out → Execute** e apresente a URL, o cabeçalho `Authorization: Bearer`, o status HTTP 200 e o JSON retornado. Sem login, a mesma chamada responde 401.
6. **Mostre os schemas e a pesquisa.** Expanda `GET /api/sessoes-treino` para mostrar filtros, `page`, `size` e `sort`.
7. **Abra `gerado/openapi.yaml`.** Localize `openapi` (versão da especificação), `info` (metadados da API), `paths` (rotas) e `components/schemas` (modelos). A versão em `info.version` é a versão da API, diferente da versão da especificação.
8. **Explique a geração.** “Eu mantenho o código Java e as configurações; o springdoc gera o contrato OpenAPI. A Swagger UI apresenta esse contrato, e esta pasta guarda uma cópia exportada em JSON e YAML.”

As classes `SessaoTreino_`, `Usuario_` e outras terminadas em `_`, dentro de `target/generated-sources/annotations`, são o metamodelo JPA gerado pelo Hibernate para consultas. Elas **não são arquivos do Swagger/OpenAPI**.

Referência: [documentação oficial do springdoc](https://springdoc.org/getting-started.html).
