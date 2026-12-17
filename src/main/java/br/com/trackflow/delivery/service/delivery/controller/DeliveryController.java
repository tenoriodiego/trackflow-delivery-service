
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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Deliveries", description = "Gerenciamento e rastreamento de entregas.")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/deliveries")
public class DeliveryController {

        private final DeliveryService deliveryService;

        public DeliveryController(DeliveryService deliveryService) {
                this.deliveryService = deliveryService;
        }

        @Operation(summary = "Criar entrega", description = "Cria uma entrega vinculada a um pedido e gera automaticamente seu código de rastreamento.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "201", description = "Entrega criada."),
                        @ApiResponse(responseCode = "400", description = "Dados inválidos."),
                        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
                        @ApiResponse(responseCode = "409", description = "Já existe uma entrega ativa para o pedido.")
        })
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

        @Operation(summary = "Listar entregas", description = "Lista as entregas do usuário autenticado, com paginação e filtro opcional por status.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Lista retornada."),
                        @ApiResponse(responseCode = "401", description = "Usuário não autenticado.")
        })
        @GetMapping
        public ResponseEntity<Page<DeliveryResponse>> getAll(
                        @AuthenticationPrincipal Jwt jwt,
                        @RequestParam(required = false) DeliveryStatus status,
                        @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {

                Long userId = AuthenticatedUser.getUserId(jwt);

                return ResponseEntity.ok(
                                deliveryService.getDeliveries(userId, status, pageable));
        }

        @Operation(summary = "Buscar entrega", description = "Busca uma entrega pelo identificador, respeitando o usuário autenticado.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Entrega encontrada."),
                        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
                        @ApiResponse(responseCode = "404", description = "Entrega não encontrada.")
        })
        @GetMapping("/{id}")
        public ResponseEntity<DeliveryResponse> getById(
                        @AuthenticationPrincipal Jwt jwt,
                        @PathVariable UUID id) {

                Long userId = AuthenticatedUser.getUserId(jwt);

                return ResponseEntity.ok(
                                deliveryService.getDelivery(id, userId));
        }

        @Operation(summary = "Consultar rastreamento", description = "Consulta os dados de uma entrega pelo código de rastreamento do usuário autenticado.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Entrega encontrada."),
                        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
                        @ApiResponse(responseCode = "404", description = "Rastreamento não encontrado.")
        })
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

        @Operation(summary = "Atribuir entregador", description = "Atribui um entregador ativo à entrega.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Entregador atribuído."),
                        @ApiResponse(responseCode = "400", description = "Dados inválidos."),
                        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
                        @ApiResponse(responseCode = "404", description = "Entrega ou entregador não encontrado."),
                        @ApiResponse(responseCode = "409", description = "Operação não permitida.")
        })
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

        @Operation(summary = "Atualizar status da entrega", description = "Atualiza o status da entrega respeitando as transições permitidas pelo fluxo de negócio.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Status atualizado."),
                        @ApiResponse(responseCode = "400", description = "Dados inválidos."),
                        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
                        @ApiResponse(responseCode = "404", description = "Entrega não encontrada."),
                        @ApiResponse(responseCode = "409", description = "Transição de status não permitida.")
        })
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

        @Operation(summary = "Registrar tentativa de entrega sem sucesso", description = "Registra um evento de tentativa de entrega não concluída, preservando o histórico da entrega.")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "204", description = "Tentativa registrada."),
                        @ApiResponse(responseCode = "400", description = "Descrição inválida."),
                        @ApiResponse(responseCode = "401", description = "Usuário não autenticado."),
                        @ApiResponse(responseCode = "404", description = "Entrega não encontrada."),
                        @ApiResponse(responseCode = "409", description = "Operação não permitida para o status atual.")
        })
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
