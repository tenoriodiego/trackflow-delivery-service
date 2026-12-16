
package br.com.trackflow.delivery.service.delivery.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FailedAttemptRequest(

        @NotBlank(message = "Description is required.") @Size(max = 1000, message = "Description must have at most 1000 characters.") String description

) {
}
