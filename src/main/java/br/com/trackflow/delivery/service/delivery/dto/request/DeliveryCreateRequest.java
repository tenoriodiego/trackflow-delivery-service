
package br.com.trackflow.delivery.service.delivery.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record DeliveryCreateRequest(

        @NotNull(message = "Order ID is required.") UUID orderId

) {
}
