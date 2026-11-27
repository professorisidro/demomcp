package br.com.isiflix.demomcp;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;

import br.com.isiflix.demomcp.ErpApiClient;
import br.com.isiflix.demomcp.dto.OrderRequest;
import br.com.isiflix.demomcp.dto.OrderItemRequest;

@Component
public class PedidoTool {

    private final ErpApiClient api;

    public PedidoTool(ErpApiClient api) {
        this.api = api;
    }

    @McpTool(
        name = "cadastrar_pedido",
        description = """
            Cadastra um novo pedido de venda no ERP.

            Recebe o identificador do cliente e uma lista
            de produtos com suas respectivas quantidades.

            O sistema calcula automaticamente os precos
            e o valor total do pedido.

            O pedido sera criado com status PENDING.

            Consulte previamente os clientes e produtos
            para obter seus identificadores corretos.

            Solicite confirmacao explicita do usuario
            antes de executar esta operacao.
            """,
        annotations = @McpTool.McpAnnotations(
            readOnlyHint = false,
            destructiveHint = false,
            idempotentHint = false,
            openWorldHint = true
        )
    )
    public String cadastrarPedido(

        @McpToolParam(
            description = "Identificador do cliente no ERP",
            required = true
        )
        Long customerId,

        @McpToolParam(
            description = """
                Lista de produtos do pedido.
                Cada item deve conter productId e quantity.
                A quantidade deve ser um inteiro positivo.
                """,
            required = true
        )
        List<OrderItemRequest> items

    ) {

        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException(
                "Identificador do cliente invalido"
            );
        }

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                "O pedido deve conter pelo menos um produto"
            );
        }

        for (OrderItemRequest item : items) {

            if (item == null ||
                item.productId() == null ||
                item.productId() <= 0) {

                throw new IllegalArgumentException(
                    "Identificador do produto invalido"
                );
            }

            if (item.quantity() == null ||
                item.quantity() <= 0) {

                throw new IllegalArgumentException(
                    "Quantidade invalida"
                );
            }
        }

        OrderRequest pedido = new OrderRequest(
            customerId,
            "PENDING",
            items
        );

        return api.cadastrarPedido(pedido);
    }
}