
package br.com.trackflow.delivery.service.delivery.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record AssignCourierRequest(

        @NotNull(message = "Courier ID is required.") UUID courierId

) {
}
