package br.com.isiflix.demomcp;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class DemoTools {
	
	@McpTool(name = "saudacao",
	        description = "Gera uma saudacao personalizada")	
	public String sayHello(@McpToolParam(description = "Nome da pessoa", required = true)String nome) {
        return "Ola, " + nome + "! Bem-vindo ao IsiMCP.";
    }

}
