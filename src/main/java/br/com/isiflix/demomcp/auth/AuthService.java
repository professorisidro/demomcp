package br.com.isiflix.demomcp.auth;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import br.com.isiflix.demomcp.storage.ErpConnection;
import br.com.isiflix.demomcp.storage.ErpConnectionRepository;

@Service
public class AuthService {
	private final RestClient api;
	private final ErpConnectionRepository repo;

	public AuthService(RestClient api, ErpConnectionRepository repo) {
		this.api = api;
		this.repo = repo;
	}

	public String login(String username, String password) {
		TokenResponse token = api.post()
				                 .uri("/auth/login")
				                 .contentType(MediaType.APPLICATION_JSON)
 				                 .body(Map.of("username", username, "password", password))
 				                 .retrieve()
 				                 .body(TokenResponse.class);

		if (token == null || token.accessToken() == null || token.accessToken().isBlank()
				|| token.expiresInSeconds() == null || token.expiresInSeconds() <= 0) {
			throw new IllegalStateException("Resposta de login invalida");
		}
		long expiresAt = System.currentTimeMillis() + token.expiresInSeconds() * 1000L;
		return repo.save(new ErpConnection(username, token.accessToken(), expiresAt)).getId();
	}

	public boolean isActive(String id) {
		return repo.findById(id).map(c -> c.getExpiresAt() > System.currentTimeMillis()).orElse(false);
	}

	private ErpConnection buscar(String id) {
		return repo.findById(id).filter(c -> c.getExpiresAt() > System.currentTimeMillis())
				.orElseThrow(() -> new SecurityException("Conexao expirada"));
	}

	public String getUsername(String id) {
		return buscar(id).getUsername();
	}

	public String getErpToken(String id) {
		return buscar(id).getAccessToken();
	}
}