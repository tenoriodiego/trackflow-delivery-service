
package br.com.trackflow.delivery.service.persistence;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import br.com.trackflow.delivery.service.delivery.entity.Delivery;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.delivery.repository.DeliveryRepository;
import br.com.trackflow.delivery.service.event.entity.DeliveryEvent;
import br.com.trackflow.delivery.service.event.enums.DeliveryEventType;
import br.com.trackflow.delivery.service.event.repository.DeliveryEventRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DeliveryEventRepositoryTest {

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private DeliveryEventRepository deliveryEventRepository;

    @Test
    void shouldSaveAndFindDeliveryEventsByOwner() {

        Long ownerId = 100L;

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                "TFD-K8M2P9X4R7QW");

        deliveryRepository.saveAndFlush(delivery);

        DeliveryEvent event = new DeliveryEvent(
                delivery,
                ownerId,
                DeliveryEventType.DELIVERY_CREATED,
                "Delivery created successfully.",
                null,
                DeliveryStatus.PENDING);

        deliveryEventRepository.saveAndFlush(event);

        Page<DeliveryEvent> events = deliveryEventRepository.findAllByDelivery_IdAndDelivery_CreatedBy(
                delivery.getId(),
                ownerId,
                PageRequest.of(0, 10));

        assertThat(events.getContent()).hasSize(1);

        DeliveryEvent savedEvent = events.getContent().get(0);

        assertThat(savedEvent.getEventType())
                .isEqualTo(DeliveryEventType.DELIVERY_CREATED);

        assertThat(savedEvent.getActorUserId())
                .isEqualTo(ownerId);

        assertThat(savedEvent.getNewStatus())
                .isEqualTo(DeliveryStatus.PENDING);

        assertThat(savedEvent.getOccurredAt()).isNotNull();
    }

    @Test
    void shouldNotFindEventsFromAnotherOwner() {

        Long ownerId = 100L;

        Delivery delivery = new Delivery(
                ownerId,
                UUID.randomUUID(),
                "TFD-K8M2P9X4R7QW");

        deliveryRepository.saveAndFlush(delivery);

        DeliveryEvent event = new DeliveryEvent(
                delivery,
                ownerId,
                DeliveryEventType.DELIVERY_CREATED,
                "Delivery created.",
                null,
                DeliveryStatus.PENDING);

        deliveryEventRepository.saveAndFlush(event);

        Page<DeliveryEvent> events = deliveryEventRepository.findAllByDelivery_IdAndDelivery_CreatedBy(
                delivery.getId(),
                200L,
                PageRequest.of(0, 10));

        assertThat(events.getContent()).isEmpty();
    }

    @Test
    void shouldSaveEventWithoutActorForAutomaticEvents() {

        Delivery delivery = new Delivery(
                100L,
                UUID.randomUUID(),
                "TFD-A7K92M4X8P2Q");

        deliveryRepository.saveAndFlush(delivery);

        DeliveryEvent event = new DeliveryEvent(
                delivery,
                null,
                DeliveryEventType.STATUS_CHANGED,
                "Automatic status update.",
                DeliveryStatus.PENDING,
                DeliveryStatus.IN_TRANSIT);

        DeliveryEvent savedEvent = deliveryEventRepository.saveAndFlush(event);

        assertThat(savedEvent.getId()).isNotNull();
        assertThat(savedEvent.getActorUserId()).isNull();
        assertThat(savedEvent.getOccurredAt()).isNotNull();
    }
}
