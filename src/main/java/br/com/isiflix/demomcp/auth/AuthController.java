package br.com.isiflix.demomcp.auth;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin("*")
public class AuthController {

	@Value("${gateway.url}")
    private String gatewayUrl;
	
	@GetMapping("/.well-known/oauth-protected-resource/mcp")
    public Map<String, Object> metadata() {

        return Map.of(
            "resource", gatewayUrl + "/mcp",
            "authorization_servers", List.of(gatewayUrl),
            "scopes_supported", List.of("erp.read"),
            "bearer_methods_supported", List.of("header")
        );
    }

    // Endpoint de retorno para testes manuais do OAuth.
    // Recebe o authorization code gerado pelo Spring Security.

    @GetMapping("/oauth/callback")
    public String callback(
        @RequestParam(required = false) String code,
        @RequestParam(required = false) String state,
        @RequestParam(required = false) String error
    ) {

        if (error != null || code == null) {
            return "Falha na autorizacao!";
        }

        return "OK! Codigo de autorizacao recebido.";
    }
}
