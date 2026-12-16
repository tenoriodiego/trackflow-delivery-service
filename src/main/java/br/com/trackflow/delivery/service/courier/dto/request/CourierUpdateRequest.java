
package br.com.trackflow.delivery.service.courier.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CourierUpdateRequest(

        @NotBlank(message = "Name is required.") @Size(max = 150, message = "Name must have at most 150 characters.") String name,

        @NotBlank(message = "Document is required.") @Pattern(regexp = "^(\\d{11}|\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2})$", message = "Document must be a valid CPF format.") String document,

        @NotBlank(message = "Phone is required.") @Size(max = 20, message = "Phone must have at most 20 characters.") String phone,

        @Email(message = "Email must be valid.") @Size(max = 254, message = "Email must have at most 254 characters.") String email

) {
}
