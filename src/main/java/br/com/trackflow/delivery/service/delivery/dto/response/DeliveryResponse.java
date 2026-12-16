
package br.com.trackflow.delivery.service.delivery.dto.response;

import java.time.Instant;
import java.util.UUID;

import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;

public record DeliveryResponse(

        UUID id,
        UUID orderId,
        UUID courierId,
        String courierName,
        String trackingCode,
        DeliveryStatus status,
        Instant deliveredAt,
        Instant createdAt,
        Instant updatedAt

) {
}
