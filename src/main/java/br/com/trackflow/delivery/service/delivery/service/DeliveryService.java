
package br.com.trackflow.delivery.service.delivery.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.trackflow.delivery.service.courier.entity.Courier;
import br.com.trackflow.delivery.service.courier.repository.CourierRepository;
import br.com.trackflow.delivery.service.delivery.dto.request.DeliveryCreateRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.UpdateDeliveryStatusRequest;
import br.com.trackflow.delivery.service.delivery.dto.response.DeliveryResponse;
import br.com.trackflow.delivery.service.delivery.entity.Delivery;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.delivery.repository.DeliveryRepository;
import br.com.trackflow.delivery.service.event.dto.response.DeliveryEventResponse;
import br.com.trackflow.delivery.service.event.entity.DeliveryEvent;
import br.com.trackflow.delivery.service.event.enums.DeliveryEventType;
import br.com.trackflow.delivery.service.event.repository.DeliveryEventRepository;
import br.com.trackflow.delivery.service.shared.exception.DuplicateResourceException;
import br.com.trackflow.delivery.service.shared.exception.InvalidDeliveryStatusTransitionException;
import br.com.trackflow.delivery.service.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class DeliveryService {

    private static final List<DeliveryStatus> INACTIVE_STATUSES = List.of(
            DeliveryStatus.CANCELLED,
            DeliveryStatus.RETURNED);

    private final DeliveryRepository deliveryRepository;
    private final CourierRepository courierRepository;
    private final DeliveryEventRepository deliveryEventRepository;
    private final TrackingCodeGenerator trackingCodeGenerator;

    public DeliveryService(
            DeliveryRepository deliveryRepository,
            CourierRepository courierRepository,
            DeliveryEventRepository deliveryEventRepository,
            TrackingCodeGenerator trackingCodeGenerator) {

        this.deliveryRepository = deliveryRepository;
        this.courierRepository = courierRepository;
        this.deliveryEventRepository = deliveryEventRepository;
        this.trackingCodeGenerator = trackingCodeGenerator;
    }

    @Transactional
    public DeliveryResponse createDelivery(
            Long createdBy,
            Long actorUserId,
            DeliveryCreateRequest request) {

        boolean activeDeliveryExists = deliveryRepository.existsByCreatedByAndOrderIdAndStatusNotIn(
                createdBy,
                request.orderId(),
                INACTIVE_STATUSES);

        if (activeDeliveryExists) {
            throw new DuplicateResourceException(
                    "An active delivery already exists for this order.");
        }

        String trackingCode = trackingCodeGenerator.generate();

        Delivery delivery = new Delivery(
                createdBy,
                request.orderId(),
                trackingCode);

        Delivery savedDelivery = deliveryRepository.saveAndFlush(delivery);

        registerEvent(
                savedDelivery,
                actorUserId,
                DeliveryEventType.DELIVERY_CREATED,
                "Delivery created successfully.",
                null,
                DeliveryStatus.PENDING);

        return toResponse(savedDelivery);
    }

    @Transactional
    public DeliveryResponse assignCourier(
            UUID deliveryId,
            Long createdBy,
            Long actorUserId,
            UUID courierId) {

        Delivery delivery = findDelivery(deliveryId, createdBy);

        Courier courier = courierRepository.findByIdAndCreatedBy(
                courierId,
                createdBy).orElseThrow(() -> new ResourceNotFoundException("Courier not found."));

        DeliveryStatus previousStatus = delivery.getStatus();

        if (previousStatus != DeliveryStatus.PENDING
                && previousStatus != DeliveryStatus.ASSIGNED) {

            throw new InvalidDeliveryStatusTransitionException(
                    previousStatus.name(),
                    DeliveryStatus.ASSIGNED.name());
        }

        delivery.assignCourier(courier);

        if (previousStatus == DeliveryStatus.PENDING) {
            delivery.changeStatus(DeliveryStatus.ASSIGNED);
        }

        Delivery savedDelivery = deliveryRepository.saveAndFlush(delivery);

        registerEvent(
                savedDelivery,
                actorUserId,
                DeliveryEventType.COURIER_ASSIGNED,
                "Courier assigned: " + courier.getName(),
                previousStatus,
                savedDelivery.getStatus());

        return toResponse(savedDelivery);
    }

    @Transactional
    public DeliveryResponse updateStatus(
            UUID deliveryId,
            Long createdBy,
            Long actorUserId,
            UpdateDeliveryStatusRequest request) {

        Delivery delivery = findDelivery(deliveryId, createdBy);

        DeliveryStatus previousStatus = delivery.getStatus();
        DeliveryStatus newStatus = request.status();

        if (newStatus == DeliveryStatus.ASSIGNED) {
            throw new InvalidDeliveryStatusTransitionException(
                    previousStatus.name(),
                    newStatus.name());
        }

        delivery.changeStatus(newStatus);

        Delivery savedDelivery = deliveryRepository.saveAndFlush(delivery);

        registerEvent(
                savedDelivery,
                actorUserId,
                DeliveryEventType.STATUS_CHANGED,
                request.description(),
                previousStatus,
                newStatus);

        return toResponse(savedDelivery);
    }

    public DeliveryResponse getDelivery(
            UUID deliveryId,
            Long createdBy) {

        Delivery delivery = findDelivery(deliveryId, createdBy);

        return toResponse(delivery);
    }

    public Page<DeliveryResponse> getDeliveries(
            Long createdBy,
            DeliveryStatus status,
            Pageable pageable) {

        Page<Delivery> deliveries;

        if (status == null) {
            deliveries = deliveryRepository.findAllByCreatedBy(
                    createdBy,
                    pageable);
        } else {
            deliveries = deliveryRepository.findAllByCreatedByAndStatus(
                    createdBy,
                    status,
                    pageable);
        }

        return deliveries.map(this::toResponse);
    }

    public DeliveryResponse getDeliveryByTrackingCode(
            String trackingCode,
            Long createdBy) {

        Delivery delivery = deliveryRepository
                .findByTrackingCodeAndCreatedBy(trackingCode, createdBy)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery not found."));

        return toResponse(delivery);
    }

    public Page<DeliveryEventResponse> getDeliveryEvents(
            UUID deliveryId,
            Long createdBy,
            Pageable pageable) {

        findDelivery(deliveryId, createdBy);

        return deliveryEventRepository
                .findAllByDelivery_IdAndDelivery_CreatedBy(
                        deliveryId,
                        createdBy,
                        pageable)
                .map(this::toEventResponse);
    }

    @Transactional
    public void registerFailedAttempt(
            UUID deliveryId,
            Long createdBy,
            Long actorUserId,
            String description) {

        Delivery delivery = findDelivery(deliveryId, createdBy);

        if (delivery.getStatus() != DeliveryStatus.OUT_FOR_DELIVERY) {
            throw new InvalidDeliveryStatusTransitionException(
                    delivery.getStatus().name(),
                    "FAILED_ATTEMPT");
        }

        registerEvent(
                delivery,
                actorUserId,
                DeliveryEventType.FAILED_ATTEMPT,
                description,
                delivery.getStatus(),
                delivery.getStatus());
    }

    private Delivery findDelivery(UUID deliveryId, Long createdBy) {

        return deliveryRepository.findByIdAndCreatedBy(
                deliveryId,
                createdBy).orElseThrow(() -> new ResourceNotFoundException("Delivery not found."));
    }

    private void registerEvent(
            Delivery delivery,
            Long actorUserId,
            DeliveryEventType eventType,
            String description,
            DeliveryStatus previousStatus,
            DeliveryStatus newStatus) {

        DeliveryEvent event = new DeliveryEvent(
                delivery,
                actorUserId,
                eventType,
                description,
                previousStatus,
                newStatus);

        deliveryEventRepository.save(event);
    }

    private DeliveryResponse toResponse(Delivery delivery) {

        Courier courier = delivery.getCourier();

        return new DeliveryResponse(
                delivery.getId(),
                delivery.getOrderId(),
                courier != null ? courier.getId() : null,
                courier != null ? courier.getName() : null,
                delivery.getTrackingCode(),
                delivery.getStatus(),
                delivery.getDeliveredAt(),
                delivery.getCreatedAt(),
                delivery.getUpdatedAt());
    }

    private DeliveryEventResponse toEventResponse(DeliveryEvent event) {

        return new DeliveryEventResponse(
                event.getId(),
                event.getActorUserId(),
                event.getEventType(),
                event.getDescription(),
                event.getPreviousStatus(),
                event.getNewStatus(),
                event.getOccurredAt());
    }
}
