
package br.com.trackflow.delivery.service.event.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.trackflow.delivery.service.event.entity.DeliveryEvent;

public interface DeliveryEventRepository extends JpaRepository<DeliveryEvent, UUID> {

    Page<DeliveryEvent> findAllByDelivery_IdAndDelivery_CreatedBy(
            UUID deliveryId,
            Long createdBy,
            Pageable pageable);

    Optional<DeliveryEvent> findByIdAndDelivery_IdAndDelivery_CreatedBy(
            UUID id,
            UUID deliveryId,
            Long createdBy);

    boolean existsByDelivery_IdAndDelivery_CreatedBy(
            UUID deliveryId,
            Long createdBy);

}
