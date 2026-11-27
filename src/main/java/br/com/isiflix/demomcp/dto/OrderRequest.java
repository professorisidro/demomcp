package br.com.isiflix.demomcp.dto;

import java.util.List;

public record OrderRequest(
    Long customerId,
    String status,
    List<OrderItemRequest> items
) {}