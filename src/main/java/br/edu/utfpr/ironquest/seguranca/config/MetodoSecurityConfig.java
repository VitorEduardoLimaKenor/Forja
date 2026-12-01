package br.edu.utfpr.ironquest.seguranca.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * Aula 12: liga o {@code @PreAuthorize} nos controllers (no curso, {@code @EnableGlobalMethodSecurity}). Vale para
 * os dois perfis de segurança.
 * <p>
 * As expressões combinam três coisas: a permissão do usuário ({@code hasAuthority('ROLE_...')}), o escopo do cliente
 * ({@code hasAuthority('SCOPE_read')}, o antigo {@code #oauth2.hasScope('read')}) e, quando o recurso pertence a um
 * jogador, a posse ({@code @acesso.podeVerJogador(#usuarioId)}, ver {@code ControleAcesso}).
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(SegurancaProperties.class)
public class MetodoSecurityConfig {
}
