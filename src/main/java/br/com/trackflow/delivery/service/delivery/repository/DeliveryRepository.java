
package br.com.trackflow.delivery.service.delivery.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.trackflow.delivery.service.delivery.entity.Delivery;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;

public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {

    Page<Delivery> findAllByCreatedBy(
            Long createdBy,
            Pageable pageable);

    Page<Delivery> findAllByCreatedByAndStatus(
            Long createdBy,
            DeliveryStatus status,
            Pageable pageable);

    Optional<Delivery> findByIdAndCreatedBy(
            UUID id,
            Long createdBy);

    Optional<Delivery> findByTrackingCodeAndCreatedBy(
            String trackingCode,
            Long createdBy);

    Page<Delivery> findAllByCreatedByAndOrderId(
            Long createdBy,
            UUID orderId,
            Pageable pageable);

    boolean existsByCreatedByAndOrderIdAndStatusNotIn(
            Long createdBy,
            UUID orderId,
            Collection<DeliveryStatus> statuses);

    boolean existsByTrackingCode(String trackingCode);

    boolean existsByIdAndCreatedBy(
            UUID id,
            Long createdBy);

}
