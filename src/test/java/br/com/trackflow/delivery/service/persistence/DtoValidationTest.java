
package br.com.trackflow.delivery.service.persistence;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import br.com.trackflow.delivery.service.courier.dto.request.CourierCreateRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.DeliveryCreateRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.UpdateDeliveryStatusRequest;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class DtoValidationTest {

    private static Validator validator;
    private static ValidatorFactory factory;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void shouldAcceptValidCourierRequest() {

        CourierCreateRequest request = new CourierCreateRequest(
                "João Silva",
                "123.456.789-01",
                "11999999999",
                "joao@email.com");

        Set<?> violations = validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    void shouldRejectInvalidCourierDocument() {

        CourierCreateRequest request = new CourierCreateRequest(
                "João Silva",
                "12345",
                "11999999999",
                "joao@email.com");

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void shouldRejectMissingCourierName() {

        CourierCreateRequest request = new CourierCreateRequest(
                " ",
                "12345678901",
                "11999999999",
                "joao@email.com");

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void shouldRejectInvalidCourierEmail() {

        CourierCreateRequest request = new CourierCreateRequest(
                "João Silva",
                "12345678901",
                "11999999999",
                "email-invalido");

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void shouldRejectNullOrderId() {

        DeliveryCreateRequest request = new DeliveryCreateRequest(null);

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void shouldRejectNullDeliveryStatus() {

        UpdateDeliveryStatusRequest request = new UpdateDeliveryStatusRequest(null, null);

        assertThat(validator.validate(request)).isNotEmpty();
    }

    @Test
    void shouldAcceptValidDeliveryStatusRequest() {

        UpdateDeliveryStatusRequest request = new UpdateDeliveryStatusRequest(
                DeliveryStatus.IN_TRANSIT,
                "Package is on its way.");

        assertThat(validator.validate(request)).isEmpty();
    }
}
