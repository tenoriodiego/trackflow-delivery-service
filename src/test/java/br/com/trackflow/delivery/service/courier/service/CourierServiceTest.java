
package br.com.trackflow.delivery.service.courier.service;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.trackflow.delivery.service.courier.dto.request.CourierCreateRequest;
import br.com.trackflow.delivery.service.courier.dto.request.CourierUpdateRequest;
import br.com.trackflow.delivery.service.courier.entity.Courier;
import br.com.trackflow.delivery.service.courier.repository.CourierRepository;
import br.com.trackflow.delivery.service.shared.exception.DuplicateResourceException;
import br.com.trackflow.delivery.service.shared.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class CourierServiceTest {

    @Mock
    private CourierRepository courierRepository;

    @InjectMocks
    private CourierService courierService;

    @Test
    void shouldCreateCourierWithNormalizedDocument() {

        Long ownerId = 100L;

        CourierCreateRequest request = new CourierCreateRequest(
                " João Silva ",
                "123.456.789-01",
                "11999999999",
                "JOAO@EMAIL.COM");

        when(courierRepository.existsByCreatedByAndDocument(
                ownerId,
                "12345678901")).thenReturn(false);

        when(courierRepository.save(any(Courier.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = courierService.createCourier(ownerId, request);

        assertThat(response.name()).isEqualTo("João Silva");
        assertThat(response.document()).isEqualTo("12345678901");
        assertThat(response.email()).isEqualTo("joao@email.com");
        assertThat(response.active()).isTrue();

        verify(courierRepository).save(any(Courier.class));
    }

    @Test
    void shouldRejectDuplicateCourierDocument() {

        Long ownerId = 100L;

        CourierCreateRequest request = new CourierCreateRequest(
                "João Silva",
                "12345678901",
                "11999999999",
                null);

        when(courierRepository.existsByCreatedByAndDocument(
                ownerId,
                "12345678901")).thenReturn(true);

        assertThatThrownBy(
                () -> courierService.createCourier(ownerId, request)).isInstanceOf(DuplicateResourceException.class);

        verify(courierRepository, never()).save(any(Courier.class));
    }

    @Test
    void shouldUpdateCourierInformation() {

        Long ownerId = 100L;
        UUID courierId = UUID.randomUUID();

        Courier courier = new Courier(
                ownerId,
                "João Silva",
                "12345678901",
                "11999999999",
                null);

        CourierUpdateRequest request = new CourierUpdateRequest(
                "Maria Silva",
                "11988888888",
                "MARIA@EMAIL.COM");

        when(courierRepository.findByIdAndCreatedBy(
                courierId,
                ownerId)).thenReturn(Optional.of(courier));

        var response = courierService.updateCourier(
                courierId,
                ownerId,
                request);

        assertThat(response.name()).isEqualTo("Maria Silva");
        assertThat(response.phone()).isEqualTo("11988888888");
        assertThat(response.email()).isEqualTo("maria@email.com");

        // O CPF permanece inalterado.
        assertThat(response.document()).isEqualTo("12345678901");
    }

    @Test
    void shouldThrowExceptionWhenCourierDoesNotBelongToOwner() {

        UUID courierId = UUID.randomUUID();

        when(courierRepository.findByIdAndCreatedBy(
                courierId,
                200L)).thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> courierService.getCourier(courierId, 200L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldDeactivateCourier() {

        Long ownerId = 100L;
        UUID courierId = UUID.randomUUID();

        Courier courier = new Courier(
                ownerId,
                "João Silva",
                "12345678901",
                "11999999999",
                null);

        when(courierRepository.findByIdAndCreatedBy(
                courierId,
                ownerId)).thenReturn(Optional.of(courier));

        courierService.deactivateCourier(courierId, ownerId);

        assertThat(courier.isActive()).isFalse();
    }

    @Test
    void shouldActivateCourier() {

        Long ownerId = 100L;
        UUID courierId = UUID.randomUUID();

        Courier courier = new Courier(
                ownerId,
                "João Silva",
                "12345678901",
                "11999999999",
                null);

        courier.deactivate();

        when(courierRepository.findByIdAndCreatedBy(
                courierId,
                ownerId)).thenReturn(Optional.of(courier));

        courierService.activateCourier(courierId, ownerId);

        assertThat(courier.isActive()).isTrue();
    }
}
