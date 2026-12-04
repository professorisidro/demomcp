package br.com.isiflix.demomcp.auth;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.ai.mcp.customizer.McpServerCustomizer;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStatelessServerTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.authorization.InMemoryOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.filter.OncePerRequestFilter;

import io.modelcontextprotocol.common.McpTransportContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Value("${gateway.url}")
	private String gatewayUrl;

	// ==========================================
	// 1. ARMAZENAMENTO DAS AUTORIZACOES OAUTH
	// ==========================================

	@Bean
	public OAuth2AuthorizationService authorizationService() {

		return new InMemoryOAuth2AuthorizationService();
	}

	// ==========================================
	// 2. AUTENTICACAO NA SIMPLEAPI
	// ==========================================

	@Bean
	public AuthenticationProvider erpProvider(AuthService auth) {

		return new AuthenticationProvider() {

			@Override
			public Authentication authenticate(Authentication request) {

				if (request.getCredentials() == null) {
					throw new BadCredentialsException("Credenciais invalidas");
				}

				try {

					String id = auth.login(request.getName(), request.getCredentials().toString());

					return UsernamePasswordAuthenticationToken.authenticated(id, null,
							List.of(new SimpleGrantedAuthority("ROLE_USER")));

				} catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {

					throw new BadCredentialsException("Usuario ou senha invalidos");

				} catch (RestClientException e) {

					throw new AuthenticationServiceException("API de autenticacao indisponivel");
				}
			}

			@Override
			public boolean supports(Class<?> type) {

				return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
			}
		};
	}

	// ==========================================
	// 3. VALIDACAO DO TOKEN OPAQUE
	// ==========================================

	@Bean
	public OpaqueTokenIntrospector introspector(OAuth2AuthorizationService authorizations, AuthService auth) {

		return token -> {

			var authorization = authorizations.findByToken(token, OAuth2TokenType.ACCESS_TOKEN);

			if (authorization == null || authorization.getAccessToken() == null
					|| !authorization.getAccessToken().isActive()) {

				throw new BadOpaqueTokenException("Token invalido ou expirado");
			}

			String id = authorization.getPrincipalName();

			if (!auth.isActive(id)) {

				throw new BadOpaqueTokenException("Conexao com o ERP expirada");
			}

			List<GrantedAuthority> authorities = authorization.getAccessToken().getToken().getScopes().stream()
					.<GrantedAuthority>map(scope -> new SimpleGrantedAuthority("SCOPE_" + scope)).toList();

			return new DefaultOAuth2AuthenticatedPrincipal(id, Map.of("sub", id), authorities);
		};
	}

	// ==========================================
	// 4. ENDPOINTS DO AUTHORIZATION SERVER
	// ==========================================

	@Bean
	@Order(1)
	public SecurityFilterChain oauthChain(HttpSecurity http, AuthService auth) throws Exception {

		http.oauth2AuthorizationServer(oauth -> {

		    http.securityMatcher(oauth.getEndpointsMatcher());

		    oauth.authorizationServerMetadataEndpoint(metadata ->
		        metadata.authorizationServerMetadataCustomizer(
		            builder -> builder.claim(
		                "authorization_response_iss_parameter_supported",
		                true
		            )
		        )
		    );
		})
		.authorizeHttpRequests(request -> request.anyRequest().authenticated())
		.exceptionHandling(
				ex -> ex.defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"),
						new MediaTypeRequestMatcher(MediaType.TEXT_HTML)))
		.addFilterBefore(reauthenticationFilter(auth), LogoutFilter.class);
		return http.build();
	}

	// ==========================================
	// 5. PROTECAO DO ENDPOINT MCP
	// ==========================================

	@Bean
	@Order(2)
	public SecurityFilterChain mcpChain(HttpSecurity http, OpaqueTokenIntrospector introspector) throws Exception {

		http.securityMatcher("/mcp", "/mcp/**")

				.csrf(csrf -> csrf.disable())

				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

				.requestCache(cache -> cache.disable())

				.authorizeHttpRequests(request -> request.anyRequest().hasAuthority("SCOPE_erp.read"))

				.oauth2ResourceServer(oauth ->

				oauth.opaqueToken(opaque -> opaque.introspector(introspector))

						.authenticationEntryPoint((request, response, exception) -> {

							String challenge = "Bearer ";

							if (request.getHeader("Authorization") != null) {

								challenge += "error=\"invalid_token\", ";
							}

							challenge += "resource_metadata=\"" + gatewayUrl
									+ "/.well-known/oauth-protected-resource/mcp\"" + ", scope=\"erp.read\"";

							response.setStatus(401);

							response.setHeader("WWW-Authenticate", challenge);
						}));

		return http.build();
	}

	// ==========================================
	// 6. FORMULARIO DE LOGIN
	// ==========================================

	@Bean
	@Order(3)
	public SecurityFilterChain loginChain(HttpSecurity http, AuthenticationProvider erpProvider) throws Exception {

		http.authenticationProvider(erpProvider)

				.authorizeHttpRequests(request -> request.requestMatchers("/login", "/error",
						"/.well-known/oauth-protected-resource/mcp", "/oauth/callback").permitAll().anyRequest()
						.denyAll())

				.formLogin(Customizer.withDefaults());

		return http.build();
	}

	// ==========================================
	// 7. CONTEXTO DE AUTENTICACAO DO MCP
	// ==========================================

	@Bean
	public McpServerCustomizer<WebMvcStatelessServerTransport.Builder> transportCustomizer() {

		return builder -> builder.contextExtractor(request -> {

			String id = request.principal().orElseThrow(() -> new SecurityException("Usuario nao autenticado"))
					.getName();

			return McpTransportContext.create(Map.of("connectionId", id));
		});
	}

	// ==========================================
	// AUXILIAR: FORCAR NOVO LOGIN QUANDO
	// A CONEXAO DO ERP ESTIVER EXPIRADA
	// ==========================================

	private OncePerRequestFilter reauthenticationFilter(
		    AuthService auth
		) {

		    return new OncePerRequestFilter() {

		        @Override
		        protected void doFilterInternal(
		            HttpServletRequest request,
		            HttpServletResponse response,
		            FilterChain chain
		        ) throws ServletException, IOException {

		            // Para outros endpoints, nao modifica nada.
		            if (!"/oauth2/authorize".equals(
		                    request.getServletPath())) {

		                chain.doFilter(request, response);
		                return;
		            }

		            // Verifica se existe uma sessao autenticada.
		            Authentication current =
		                SecurityContextHolder
		                    .getContext()
		                    .getAuthentication();

		            // Se a conexao com o ERP expirou,
		            // invalida a autenticacao anterior.
		            if (current instanceof
		                    UsernamePasswordAuthenticationToken
		                && current.isAuthenticated()
		                && !auth.isActive(current.getName())) {

		                SecurityContextHolder.clearContext();

		                var session = request.getSession(false);

		                if (session != null) {
		                    session.invalidate();
		                }
		            }

		            // Intercepta o redirect gerado pelo Spring
		            // e acrescenta o parametro iss.
		            HttpServletResponseWrapper wrapper =
		                new HttpServletResponseWrapper(response) {

		                    @Override
		                    public void sendRedirect(
		                        String location
		                    ) throws IOException {

		                        super.sendRedirect(
		                            adicionarIssuer(location)
		                        );
		                    }
		                };

		            chain.doFilter(request, wrapper);
		        }
		    };
		}

	@Bean
	@Order(0)
	public SecurityFilterChain h2ConsoleChain(HttpSecurity http) throws Exception {

		http.securityMatcher("/h2-console", "/h2-console/**")

				.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())

				.csrf(csrf -> csrf.disable())

				.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

		return http.build();
	}
	
	private String adicionarIssuer(String location) {

	    URI uri = URI.create(location);

	    String query = uri.getRawQuery();

	    // Nao altera redirecionamentos comuns,
	    // como o redirecionamento para /login.
	    if (query == null) {
	        return location;
	    }

	    // Identifica uma resposta de autorizacao OAuth.
	    boolean oauthResponse = Arrays.stream(query.split("&"))
	        .anyMatch(param ->
	            param.startsWith("code=")
	            || param.startsWith("error=")
	        );

	    if (!oauthResponse) {
	        return location;
	    }

	    // Evita duplicar o parametro iss.
	    boolean possuiIssuer = Arrays.stream(query.split("&"))
	        .anyMatch(param -> param.startsWith("iss="));

	    if (possuiIssuer) {
	        return location;
	    }

	    // Codifica o endereco do emissor.
	    String issuer = URLEncoder.encode(
	        gatewayUrl,
	        StandardCharsets.UTF_8
	    );

	    return location + "&iss=" + issuer;
	}
}