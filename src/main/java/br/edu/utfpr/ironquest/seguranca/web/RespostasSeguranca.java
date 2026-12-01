package br.edu.utfpr.ironquest.seguranca.web;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Respostas 401 e 403 geradas pelos filtros do Spring Security, antes de chegar a um controller. Os filtros só
 * definem o status e o cabeçalho {@code WWW-Authenticate}; o corpo é montado pelo {@code TratadorGlobalExcecoes},
 * no mesmo formato (RFC 9457 com a lista {@code erros}) dos demais erros da API.
 */
@Component
public class RespostasSeguranca {

	private final HandlerExceptionResolver resolvedor;

	public RespostasSeguranca(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolvedor) {
		this.resolvedor = resolvedor;
	}

	/** Perfil oauth-security: token ausente, inválido ou expirado ({@code WWW-Authenticate: Bearer ...}). */
	public AuthenticationEntryPoint bearer() {
		BearerTokenAuthenticationEntryPoint cabecalho = new BearerTokenAuthenticationEntryPoint();
		return (requisicao, resposta, excecao) -> {
			cabecalho.commence(requisicao, resposta, excecao);
			resolvedor.resolveException(requisicao, resposta, null, excecao);
		};
	}

	/** Perfil basic-security: credenciais ausentes ou inválidas ({@code WWW-Authenticate: Basic ...}). */
	public AuthenticationEntryPoint basic() {
		return (requisicao, resposta, excecao) -> {
			resposta.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"IronQuest\"");
			resolvedor.resolveException(requisicao, resposta, null, excecao);
		};
	}

	/** Perfil oauth-security: autenticado, mas sem permissão ({@code WWW-Authenticate: Bearer error=...}). */
	public AccessDeniedHandler acessoNegadoBearer() {
		BearerTokenAccessDeniedHandler cabecalho = new BearerTokenAccessDeniedHandler();
		return (requisicao, resposta, excecao) -> {
			cabecalho.handle(requisicao, resposta, excecao);
			resolvedor.resolveException(requisicao, resposta, null, excecao);
		};
	}

	/** Perfil basic-security: autenticado, mas sem permissão. */
	public AccessDeniedHandler acessoNegado() {
		return (requisicao, resposta, excecao) -> resolvedor.resolveException(requisicao, resposta, null, excecao);
	}
}
