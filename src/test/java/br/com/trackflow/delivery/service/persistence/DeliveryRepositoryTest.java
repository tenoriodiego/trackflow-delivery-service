
package br.com.trackflow.delivery.service.persistence;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import br.com.trackflow.delivery.service.delivery.entity.Delivery;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.delivery.repository.DeliveryRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DeliveryRepositoryTest {

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Test
    void shouldSaveAndFindDeliveryByOwner() {

        Long ownerId = 100L;
        UUID orderId = UUID.randomUUID();

        Delivery delivery = new Delivery(
                ownerId,
                orderId,
                "TFD-K8M2P9X4R7QW");

        Delivery savedDelivery = deliveryRepository.saveAndFlush(delivery);

        assertThat(savedDelivery.getId()).isNotNull();
        assertThat(savedDelivery.getStatus())
                .isEqualTo(DeliveryStatus.PENDING);

        assertThat(
                deliveryRepository.findByIdAndCreatedBy(
                        savedDelivery.getId(),
                        ownerId))
                .isPresent();
    }

    @Test
    void shouldNotFindDeliveryFromAnotherOwner() {

        Delivery delivery = new Delivery(
                100L,
                UUID.randomUUID(),
                "TFD-K8M2P9X4R7QW");

        Delivery savedDelivery = deliveryRepository.saveAndFlush(delivery);

        assertThat(
                deliveryRepository.findByIdAndCreatedBy(
                        savedDelivery.getId(),
                        200L))
                .isEmpty();
    }

    @Test
    void shouldFindDeliveryByTrackingCodeAndOwner() {

        Long ownerId = 100L;
        String trackingCode = "TFD-A7K92M4X8P2Q";

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                trackingCode);

        deliveryRepository.saveAndFlush(delivery);

        assertThat(
                deliveryRepository.findByTrackingCodeAndCreatedBy(
                        trackingCode,
                        ownerId))
                .isPresent();

        assertThat(
                deliveryRepository.findByTrackingCodeAndCreatedBy(
                        trackingCode,
                        200L))
                .isEmpty();
    }

    @Test
    void shouldNotAllowDuplicateActiveDeliveryForSameOrderAndOwner() {

        Long ownerId = 100L;
        UUID orderId = UUID.randomUUID();

        Delivery firstDelivery = new Delivery(
                ownerId,
                orderId,
                "TFD-K8M2P9X4R7QW");

        deliveryRepository.saveAndFlush(firstDelivery);

        Delivery secondDelivery = new Delivery(
                ownerId,
                orderId,
                "TFD-A7K92M4X8P2Q");

        assertThatThrownBy(
                () -> deliveryRepository.saveAndFlush(secondDelivery))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldAllowNewDeliveryAfterPreviousDeliveryIsCancelled() {

        Long ownerId = 100L;
        UUID orderId = UUID.randomUUID();

        Delivery firstDelivery = new Delivery(
                ownerId,
                orderId,
                "TFD-K8M2P9X4R7QW");

        deliveryRepository.saveAndFlush(firstDelivery);

        firstDelivery.changeStatus(DeliveryStatus.CANCELLED);

        deliveryRepository.saveAndFlush(firstDelivery);

        Delivery secondDelivery = new Delivery(
                ownerId,
                orderId,
                "TFD-A7K92M4X8P2Q");

        Delivery savedSecondDelivery = deliveryRepository.saveAndFlush(secondDelivery);

        assertThat(savedSecondDelivery.getId()).isNotNull();

        assertThat(
                deliveryRepository.findAllByCreatedByAndOrderId(
                        ownerId,
                        orderId,
                        org.springframework.data.domain.Pageable.unpaged()).getContent())
                .hasSize(2);
    }

    @Test
    void shouldAllowSameOrderForDifferentOwners() {

        UUID orderId = UUID.randomUUID();

        Delivery firstDelivery = new Delivery(
                100L,
                orderId,
                "TFD-K8M2P9X4R7QW");

        Delivery secondDelivery = new Delivery(
                200L,
                orderId,
                "TFD-A7K92M4X8P2Q");

        deliveryRepository.save(firstDelivery);
        deliveryRepository.saveAndFlush(secondDelivery);

        assertThat(
                deliveryRepository.findAllByCreatedByAndOrderId(
                        100L,
                        orderId,
                        org.springframework.data.domain.Pageable.unpaged()).getContent())
                .hasSize(1);

        assertThat(
                deliveryRepository.findAllByCreatedByAndOrderId(
                        200L,
                        orderId,
                        org.springframework.data.domain.Pageable.unpaged()).getContent())

                .hasSize(1);
    }

    @Test
    void shouldNotAllowDuplicateTrackingCode() {

        String trackingCode = "TFD-K8M2P9X4R7QW";

        Delivery firstDelivery = new Delivery(
                100L,
                UUID.randomUUID(),
                trackingCode);

        Delivery secondDelivery = new Delivery(
                200L,
                UUID.randomUUID(),
                trackingCode);

        deliveryRepository.saveAndFlush(firstDelivery);

        assertThatThrownBy(
                () -> deliveryRepository.saveAndFlush(secondDelivery))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

}
