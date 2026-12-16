
package br.com.trackflow.delivery.service.delivery.dto.request;

import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDeliveryStatusRequest(

        @NotNull(message = "Status is required.") DeliveryStatus status,

        @Size(max = 1000, message = "Description must have at most 1000 characters.") String description

) {
}
