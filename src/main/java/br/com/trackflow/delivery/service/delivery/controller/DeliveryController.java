
package br.com.trackflow.delivery.service.delivery.controller;

import java.net.URI;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.trackflow.delivery.service.delivery.dto.request.AssignCourierRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.DeliveryCreateRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.FailedAttemptRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.UpdateDeliveryStatusRequest;
import br.com.trackflow.delivery.service.delivery.dto.response.DeliveryResponse;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.delivery.service.DeliveryService;
import br.com.trackflow.delivery.service.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/deliveries")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping
    public ResponseEntity<DeliveryResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeliveryCreateRequest request) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        DeliveryResponse response = deliveryService.createDelivery(
                userId,
                userId,
                request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<DeliveryResponse>> getAll(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) DeliveryStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                deliveryService.getDeliveries(userId, status, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeliveryResponse> getById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                deliveryService.getDelivery(id, userId));
    }

    @GetMapping("/tracking/{trackingCode}")
    public ResponseEntity<DeliveryResponse> getByTrackingCode(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String trackingCode) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                deliveryService.getDeliveryByTrackingCode(
                        trackingCode,
                        userId));
    }

    @PatchMapping("/{id}/courier")
    public ResponseEntity<DeliveryResponse> assignCourier(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AssignCourierRequest request) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                deliveryService.assignCourier(
                        id,
                        userId,
                        userId,
                        request.courierId()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DeliveryResponse> updateStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDeliveryStatusRequest request) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                deliveryService.updateStatus(
                        id,
                        userId,
                        userId,
                        request));
    }

    @PostMapping("/{id}/failed-attempts")
    public ResponseEntity<Void> registerFailedAttempt(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody FailedAttemptRequest request) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        deliveryService.registerFailedAttempt(
                id,
                userId,
                userId,
                request.description());

        return ResponseEntity.noContent().build();
    }
}
