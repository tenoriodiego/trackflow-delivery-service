
package br.com.trackflow.delivery.service.event.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.trackflow.delivery.service.delivery.service.DeliveryService;
import br.com.trackflow.delivery.service.event.dto.response.DeliveryEventResponse;
import br.com.trackflow.delivery.service.shared.security.AuthenticatedUser;

@RestController
@RequestMapping("/api/v1/deliveries/{deliveryId}/events")
public class DeliveryEventController {

    private final DeliveryService deliveryService;

    public DeliveryEventController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping
    public ResponseEntity<Page<DeliveryEventResponse>> getEvents(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID deliveryId,
            @PageableDefault(size = 20, sort = "occurredAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                deliveryService.getDeliveryEvents(
                        deliveryId,
                        userId,
                        pageable));
    }
}
