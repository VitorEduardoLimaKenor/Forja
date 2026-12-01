package br.edu.utfpr.ironquest.seguranca.token;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Erros do endpoint de token no formato do OAuth 2 ({@code error} e {@code error_description}), que é o que
 * bibliotecas clientes e o Swagger UI esperam. Os demais endpoints seguem o formato do {@code TratadorGlobalExcecoes}.
 */
@RestControllerAdvice(assignableTypes = TokenController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TratadorErrosOAuth {

	private final MessageSource mensagens;

	public TratadorErrosOAuth(MessageSource mensagens) {
		this.mensagens = mensagens;
	}

	@ExceptionHandler(ErroOAuthException.class)
	public ResponseEntity<Map<String, String>> tratar(ErroOAuthException ex) {
		HttpStatus status = ex.getCodigo() == ErroOAuthException.Codigo.INVALID_CLIENT
				? HttpStatus.UNAUTHORIZED
				: HttpStatus.BAD_REQUEST;
		return responder(status, ex.getCodigo(), mensagem(ex.getCodigoMensagem(), ex.getArgumentos()));
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<Map<String, String>> tratarParametroAusente(MissingServletRequestParameterException ex) {
		return responder(HttpStatus.BAD_REQUEST, ErroOAuthException.Codigo.INVALID_REQUEST,
				mensagem("oauth.parametro-obrigatorio", ex.getParameterName()));
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<Map<String, String>> tratarTipoConteudo(HttpMediaTypeNotSupportedException ex) {
		return responder(HttpStatus.BAD_REQUEST, ErroOAuthException.Codigo.INVALID_REQUEST,
				mensagem("oauth.tipo-conteudo"));
	}

	private static ResponseEntity<Map<String, String>> responder(HttpStatus status, ErroOAuthException.Codigo codigo,
			String descricao) {
		Map<String, String> corpo = new LinkedHashMap<>();
		corpo.put("error", codigo.valor());
		corpo.put("error_description", descricao);
		return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(corpo);
	}

	private String mensagem(String codigo, Object... argumentos) {
		return mensagens.getMessage(codigo, argumentos, codigo, LocaleContextHolder.getLocale());
	}
}
