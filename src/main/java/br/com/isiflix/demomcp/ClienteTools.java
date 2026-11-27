package br.com.isiflix.demomcp;

import org.springframework.stereotype.Component;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;



@Component
public class ClienteTools {

    private final ErpApiClient api;

    public ClienteTools(ErpApiClient api) {
        this.api = api;
    }

    @McpTool(
        name = "consultar_cliente",
        description = "Consulta um cliente do ERP pelo seu ID",
        annotations = @McpTool.McpAnnotations(
                readOnlyHint = true,
                destructiveHint = false,
                idempotentHint = true,
                openWorldHint = false
    ))
    public String consultarCliente(
        @McpToolParam(
            description = "Identificador numerico do cliente",
            required = true
        )
        Long id
    ) {
        return api.consultarCliente(id);
    }

    @McpTool(
        name = "listar_clientes",
        description = "Retorna a lista de clientes do ERP"
    )
    public String listarClientes() {
        return api.listarClientes();
    }
}