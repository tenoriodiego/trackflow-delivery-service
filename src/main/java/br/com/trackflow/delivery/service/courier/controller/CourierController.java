
package br.com.trackflow.delivery.service.courier.controller;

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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.trackflow.delivery.service.courier.dto.request.CourierCreateRequest;
import br.com.trackflow.delivery.service.courier.dto.request.CourierUpdateRequest;
import br.com.trackflow.delivery.service.courier.dto.response.CourierResponse;
import br.com.trackflow.delivery.service.courier.service.CourierService;
import br.com.trackflow.delivery.service.shared.security.AuthenticatedUser;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/couriers")
public class CourierController {

    private final CourierService courierService;

    public CourierController(CourierService courierService) {
        this.courierService = courierService;
    }

    @PostMapping
    public ResponseEntity<CourierResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CourierCreateRequest request) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        CourierResponse response = courierService.createCourier(userId, request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<CourierResponse>> getAll(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                courierService.getCouriers(userId, active, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CourierResponse> getById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                courierService.getCourier(id, userId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CourierResponse> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody CourierUpdateRequest request) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                courierService.updateCourier(id, userId, request));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<Void> activate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        courierService.activateCourier(id, userId);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        courierService.deactivateCourier(id, userId);

        return ResponseEntity.noContent().build();
    }
}
