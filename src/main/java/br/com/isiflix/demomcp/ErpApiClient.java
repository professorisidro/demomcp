package br.com.isiflix.demomcp;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import br.com.isiflix.demomcp.dto.OrderRequest;

@Service
public class ErpApiClient {

    private final RestClient restClient;

    public ErpApiClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public String consultarCliente(Long id) {
        return restClient
                .get()
                .uri("/customers/{id}", id)
                .retrieve()
                .body(String.class);
    }

    public String listarClientes() {
        return restClient
                .get()
                .uri("/customers")
                .retrieve()
                .body(String.class);
    }

    public String consultarProduto(Long id) {
        return restClient
                .get()
                .uri("/products/{id}", id)
                .retrieve()
                .body(String.class);
    }

    public String listarProdutos() {
        return restClient
                .get()
                .uri("/products")
                .retrieve()
                .body(String.class);
    }
    
    public String cadastrarPedido(OrderRequest pedido) {

        return restClient
                .post()
                .uri("/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(pedido)
                .retrieve()
                .body(String.class);
    }
}