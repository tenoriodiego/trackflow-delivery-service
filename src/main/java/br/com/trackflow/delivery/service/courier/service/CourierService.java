
package br.com.trackflow.delivery.service.courier.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.trackflow.delivery.service.courier.dto.request.CourierCreateRequest;
import br.com.trackflow.delivery.service.courier.dto.request.CourierUpdateRequest;
import br.com.trackflow.delivery.service.courier.dto.response.CourierResponse;
import br.com.trackflow.delivery.service.courier.entity.Courier;
import br.com.trackflow.delivery.service.courier.repository.CourierRepository;
import br.com.trackflow.delivery.service.shared.exception.DuplicateResourceException;
import br.com.trackflow.delivery.service.shared.exception.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class CourierService {

    private final CourierRepository courierRepository;

    public CourierService(CourierRepository courierRepository) {
        this.courierRepository = courierRepository;
    }

    @Transactional
    public CourierResponse createCourier(
            Long createdBy,
            CourierCreateRequest request) {

        String document = normalizeDocument(request.document());

        if (courierRepository.existsByCreatedByAndDocument(
                createdBy,
                document)) {

            throw new DuplicateResourceException(
                    "A courier with this document already exists.");
        }

        Courier courier = new Courier(
                createdBy,
                request.name().trim(),
                document,
                request.phone().trim(),
                normalizeEmail(request.email()));

        Courier savedCourier = courierRepository.save(courier);

        return toResponse(savedCourier);
    }

    @Transactional
    public CourierResponse updateCourier(
            UUID courierId,
            Long createdBy,
            CourierUpdateRequest request) {

        Courier courier = findCourier(courierId, createdBy);

        courier.updateInformation(
                request.name().trim(),
                request.phone().trim(),
                normalizeEmail(request.email()));

        return toResponse(courier);
    }

    public CourierResponse getCourier(
            UUID courierId,
            Long createdBy) {

        Courier courier = findCourier(courierId, createdBy);

        return toResponse(courier);
    }

    public Page<CourierResponse> getCouriers(
            Long createdBy,
            Boolean active,
            Pageable pageable) {

        Page<Courier> couriers;

        if (active == null) {
            couriers = courierRepository.findAllByCreatedBy(
                    createdBy,
                    pageable);
        } else {
            couriers = courierRepository.findAllByCreatedByAndActive(
                    createdBy,
                    active,
                    pageable);
        }

        return couriers.map(this::toResponse);
    }

    @Transactional
    public void deactivateCourier(
            UUID courierId,
            Long createdBy) {

        Courier courier = findCourier(courierId, createdBy);

        courier.deactivate();
    }

    @Transactional
    public void activateCourier(
            UUID courierId,
            Long createdBy) {

        Courier courier = findCourier(courierId, createdBy);

        courier.activate();
    }

    private Courier findCourier(UUID courierId, Long createdBy) {

        return courierRepository.findByIdAndCreatedBy(
                courierId,
                createdBy).orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Courier not found."));
    }

    private CourierResponse toResponse(Courier courier) {

        return new CourierResponse(
                courier.getId(),
                courier.getName(),
                courier.getDocument(),
                courier.getPhone(),
                courier.getEmail(),
                courier.isActive(),
                courier.getCreatedAt(),
                courier.getUpdatedAt());
    }

    private String normalizeDocument(String document) {
        return document.replaceAll("\\D", "");
    }

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            return null;
        }

        return email.trim().toLowerCase();
    }
}
