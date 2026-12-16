
package br.com.trackflow.delivery.service.delivery.service;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.trackflow.delivery.service.courier.entity.Courier;
import br.com.trackflow.delivery.service.courier.repository.CourierRepository;
import br.com.trackflow.delivery.service.delivery.dto.request.DeliveryCreateRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.UpdateDeliveryStatusRequest;
import br.com.trackflow.delivery.service.delivery.entity.Delivery;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.delivery.repository.DeliveryRepository;
import br.com.trackflow.delivery.service.event.entity.DeliveryEvent;
import br.com.trackflow.delivery.service.event.enums.DeliveryEventType;
import br.com.trackflow.delivery.service.event.repository.DeliveryEventRepository;
import br.com.trackflow.delivery.service.shared.exception.DuplicateResourceException;
import br.com.trackflow.delivery.service.shared.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private CourierRepository courierRepository;

    @Mock
    private DeliveryEventRepository deliveryEventRepository;

    @Mock
    private TrackingCodeGenerator trackingCodeGenerator;

    @InjectMocks
    private DeliveryService deliveryService;

    @Test
    void shouldCreateDeliveryAndRegisterEvent() {

        Long ownerId = 100L;
        Long actorUserId = 100L;
        UUID orderId = UUID.randomUUID();

        DeliveryCreateRequest request = new DeliveryCreateRequest(orderId);

        when(deliveryRepository
                .existsByCreatedByAndOrderIdAndStatusNotIn(
                        eq(ownerId),
                        eq(orderId),
                        any()))
                .thenReturn(false);

        when(trackingCodeGenerator.generate())
                .thenReturn("TFD-A8K2M9X4R7QW");

        when(deliveryRepository.saveAndFlush(any(Delivery.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = deliveryService.createDelivery(
                ownerId,
                actorUserId,
                request);

        assertThat(response.orderId()).isEqualTo(orderId);
        assertThat(response.trackingCode())
                .isEqualTo("TFD-A8K2M9X4R7QW");
        assertThat(response.status()).isEqualTo(DeliveryStatus.PENDING);

        verify(deliveryEventRepository).save(any(DeliveryEvent.class));
    }

    @Test
    void shouldRejectCreationWhenActiveDeliveryAlreadyExists() {

        Long ownerId = 100L;
        UUID orderId = UUID.randomUUID();

        DeliveryCreateRequest request = new DeliveryCreateRequest(orderId);

        when(deliveryRepository
                .existsByCreatedByAndOrderIdAndStatusNotIn(
                        eq(ownerId),
                        eq(orderId),
                        any()))
                .thenReturn(true);

        assertThatThrownBy(
                () -> deliveryService.createDelivery(
                        ownerId,
                        ownerId,
                        request))
                .isInstanceOf(DuplicateResourceException.class);

        verify(trackingCodeGenerator, never()).generate();
        verify(deliveryRepository, never())
                .saveAndFlush(any(Delivery.class));
    }

    @Test
    void shouldAssignCourierAndRegisterEvent() {

        Long ownerId = 100L;
        UUID deliveryId = UUID.randomUUID();
        UUID courierId = UUID.randomUUID();

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                "TFD-A8K2M9X4R7QW");

        Courier courier = new Courier(
                ownerId,
                "João Silva",
                "12345678901",
                "11999999999",
                null);

        when(deliveryRepository.findByIdAndCreatedBy(
                deliveryId,
                ownerId)).thenReturn(Optional.of(delivery));

        when(courierRepository.findByIdAndCreatedBy(
                courierId,
                ownerId)).thenReturn(Optional.of(courier));

        when(deliveryRepository.saveAndFlush(any(Delivery.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = deliveryService.assignCourier(
                deliveryId,
                ownerId,
                ownerId,
                courierId);

        assertThat(response.status()).isEqualTo(DeliveryStatus.ASSIGNED);
        assertThat(response.courierName()).isEqualTo("João Silva");

        verify(deliveryEventRepository).save(any(DeliveryEvent.class));
    }

    @Test
    void shouldNotAssignCourierFromAnotherOwner() {

        Long ownerId = 100L;
        UUID deliveryId = UUID.randomUUID();
        UUID courierId = UUID.randomUUID();

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                "TFD-A8K2M9X4R7QW");

        when(deliveryRepository.findByIdAndCreatedBy(
                deliveryId,
                ownerId)).thenReturn(Optional.of(delivery));

        when(courierRepository.findByIdAndCreatedBy(
                courierId,
                ownerId)).thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> deliveryService.assignCourier(
                        deliveryId,
                        ownerId,
                        ownerId,
                        courierId))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(deliveryEventRepository, never())
                .save(any(DeliveryEvent.class));
    }

    @Test
    void shouldUpdateDeliveryStatusAndRegisterEvent() {

        Long ownerId = 100L;
        UUID deliveryId = UUID.randomUUID();

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                "TFD-A8K2M9X4R7QW");

        UpdateDeliveryStatusRequest request = new UpdateDeliveryStatusRequest(
                DeliveryStatus.CANCELLED,
                "Order cancelled.");

        when(deliveryRepository.findByIdAndCreatedBy(
                deliveryId,
                ownerId)).thenReturn(Optional.of(delivery));

        when(deliveryRepository.saveAndFlush(any(Delivery.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = deliveryService.updateStatus(
                deliveryId,
                ownerId,
                ownerId,
                request);

        assertThat(response.status()).isEqualTo(DeliveryStatus.CANCELLED);

        verify(deliveryEventRepository).save(any(DeliveryEvent.class));
    }

    @Test
    void shouldRejectInvalidStatusTransition() {

        Long ownerId = 100L;
        UUID deliveryId = UUID.randomUUID();

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                "TFD-A8K2M9X4R7QW");

        UpdateDeliveryStatusRequest request = new UpdateDeliveryStatusRequest(
                DeliveryStatus.DELIVERED,
                "Delivered.");

        when(deliveryRepository.findByIdAndCreatedBy(
                deliveryId,
                ownerId)).thenReturn(Optional.of(delivery));

        assertThatThrownBy(
                () -> deliveryService.updateStatus(
                        deliveryId,
                        ownerId,
                        ownerId,
                        request))
                .isInstanceOf(
                        br.com.trackflow.delivery.service.shared.exception.InvalidDeliveryStatusTransitionException.class);

        verify(deliveryRepository, never())
                .saveAndFlush(any(Delivery.class));

        verify(deliveryEventRepository, never())
                .save(any(DeliveryEvent.class));
    }

    @Test
    void shouldRegisterFailedAttemptWithoutChangingStatus() {

        Long ownerId = 100L;
        UUID deliveryId = UUID.randomUUID();

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                "TFD-A8K2M9X4R7QW");

        delivery.changeStatus(DeliveryStatus.ASSIGNED);
        delivery.changeStatus(DeliveryStatus.PICKED_UP);
        delivery.changeStatus(DeliveryStatus.IN_TRANSIT);
        delivery.changeStatus(DeliveryStatus.OUT_FOR_DELIVERY);

        when(deliveryRepository.findByIdAndCreatedBy(
                deliveryId,
                ownerId)).thenReturn(Optional.of(delivery));

        deliveryService.registerFailedAttempt(
                deliveryId,
                ownerId,
                ownerId,
                "Recipient was not available.");

        assertThat(delivery.getStatus())
                .isEqualTo(DeliveryStatus.OUT_FOR_DELIVERY);

        verify(deliveryEventRepository).save(
                argThat(event -> event.getEventType() == DeliveryEventType.FAILED_ATTEMPT
                        && event.getPreviousStatus() == DeliveryStatus.OUT_FOR_DELIVERY
                        && event.getNewStatus() == DeliveryStatus.OUT_FOR_DELIVERY));

        verify(deliveryRepository, never())
                .saveAndFlush(any(Delivery.class));
    }

    @Test
    void shouldReturnNotFoundWhenDeliveryDoesNotBelongToOwner() {

        UUID deliveryId = UUID.randomUUID();

        when(deliveryRepository.findByIdAndCreatedBy(
                deliveryId,
                200L)).thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> deliveryService.getDelivery(deliveryId, 200L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
