
package br.com.trackflow.delivery.service.event.dto.response;

import java.time.Instant;
import java.util.UUID;

import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.event.enums.DeliveryEventType;

public record DeliveryEventResponse(

        UUID id,
        Long actorUserId,
        DeliveryEventType eventType,
        String description,
        DeliveryStatus previousStatus,
        DeliveryStatus newStatus,
        Instant occurredAt

) {
}
