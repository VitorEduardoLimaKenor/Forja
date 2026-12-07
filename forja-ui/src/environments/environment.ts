/** Configuração do frontend. A API (forja-api) roda por padrão em http://localhost:8080. */
export const environment = {
  apiUrl: 'http://localhost:8080',
  /** Cliente OAuth 2 cadastrado na API (application.yml: forja.seguranca.clientes). */
  oauthCliente: 'angular',
  oauthSegredo: '@ngul@r0',
  /** Rotas da API que recebem o token Bearer. */
  tokenWhitelistedDomains: ['localhost:8080'],
};
