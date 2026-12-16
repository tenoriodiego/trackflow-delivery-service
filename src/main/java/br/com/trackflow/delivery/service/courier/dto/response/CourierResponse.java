
package br.com.trackflow.delivery.service.courier.dto.response;

import java.time.Instant;
import java.util.UUID;

public record CourierResponse(

        UUID id,
        String name,
        String document,
        String phone,
        String email,
        boolean active,
        Instant createdAt,
        Instant updatedAt

) {
}
