package br.com.isiflix.demomcp.dto;

public record OrderItemRequest(
    Long productId,
    Integer quantity
) {}