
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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Couriers", description = "Gerenciamento de entregadores.")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/couriers")
public class CourierController {

    private final CourierService courierService;

    public CourierController(CourierService courierService) {
        this.courierService = courierService;
    }

    @Operation(summary = "Cadastrar entregador", description = "Cadastra um novo entregador vinculado ao usuário autenticado.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Entregador cadastrado com sucesso."),
            @ApiResponse(responseCode = "400", description = "Dados inválidos."),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
            @ApiResponse(responseCode = "409", description = "CPF já cadastrado.")
    })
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

    @Operation(summary = "Listar entregadores", description = "Lista os entregadores do usuário autenticado, com paginação e filtro opcional por situação.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso."),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado.")
    })
    @GetMapping
    public ResponseEntity<Page<CourierResponse>> getAll(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                courierService.getCouriers(userId, active, pageable));
    }

    @Operation(summary = "Buscar entregador", description = "Busca um entregador pelo identificador, respeitando o usuário autenticado.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entregador encontrado."),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
            @ApiResponse(responseCode = "404", description = "Entregador não encontrado.")
    })
    @GetMapping("/{id}")
    public ResponseEntity<CourierResponse> getById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                courierService.getCourier(id, userId));
    }

    @Operation(summary = "Atualizar entregador", description = "Atualiza nome, telefone e e-mail do entregador.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Entregador atualizado."),
            @ApiResponse(responseCode = "400", description = "Dados inválidos."),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
            @ApiResponse(responseCode = "404", description = "Entregador não encontrado.")
    })
    @PutMapping("/{id}")
    public ResponseEntity<CourierResponse> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody CourierUpdateRequest request) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        return ResponseEntity.ok(
                courierService.updateCourier(id, userId, request));
    }

    @Operation(summary = "Ativar entregador", description = "Reativa um entregador anteriormente desativado.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Entregador ativado."),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
            @ApiResponse(responseCode = "404", description = "Entregador não encontrado.")
    })
    @PatchMapping("/{id}/activate")
    public ResponseEntity<Void> activate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        courierService.activateCourier(id, userId);

        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desativar entregador", description = "Desativa logicamente um entregador, preservando seu histórico.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Entregador desativado."),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
            @ApiResponse(responseCode = "404", description = "Entregador não encontrado.")
    })
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id) {

        Long userId = AuthenticatedUser.getUserId(jwt);

        courierService.deactivateCourier(id, userId);

        return ResponseEntity.noContent().build();
    }
}
