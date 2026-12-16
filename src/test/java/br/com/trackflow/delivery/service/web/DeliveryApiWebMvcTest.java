
package br.com.trackflow.delivery.service.web;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.trackflow.delivery.service.config.SecurityConfig;
import br.com.trackflow.delivery.service.courier.controller.CourierController;
import br.com.trackflow.delivery.service.courier.dto.request.CourierCreateRequest;
import br.com.trackflow.delivery.service.courier.dto.request.CourierUpdateRequest;
import br.com.trackflow.delivery.service.courier.dto.response.CourierResponse;
import br.com.trackflow.delivery.service.courier.service.CourierService;
import br.com.trackflow.delivery.service.delivery.controller.DeliveryController;
import br.com.trackflow.delivery.service.delivery.dto.request.DeliveryCreateRequest;
import br.com.trackflow.delivery.service.delivery.dto.request.UpdateDeliveryStatusRequest;
import br.com.trackflow.delivery.service.delivery.dto.response.DeliveryResponse;
import br.com.trackflow.delivery.service.delivery.enums.DeliveryStatus;
import br.com.trackflow.delivery.service.delivery.service.DeliveryService;
import br.com.trackflow.delivery.service.event.controller.DeliveryEventController;
import br.com.trackflow.delivery.service.security.JwtAuthenticationConverter;

@WebMvcTest(controllers = {
        CourierController.class,
        DeliveryController.class,
        DeliveryEventController.class
}, properties = {
        "app.security.jwt.secret=01234567890123456789012345678901"
})
@Import(SecurityConfig.class)
@EnableWebSecurity
class DeliveryApiWebMvcTest {

    private static final Long USER_ID = 42L;

    private static final UUID COURIER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private static final UUID DELIVERY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final UUID ORDER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourierService courierService;

    @MockitoBean
    private DeliveryService deliveryService;

    @MockitoBean
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    // ---------------------------------------------------------
    // COURIER CONTROLLER
    // ---------------------------------------------------------

    @Test
    void shouldReturnUnauthorizedWhenRequestHasNoToken() throws Exception {

        mockMvc.perform(get("/api/v1/couriers"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(courierService);
    }

    @Test
    void shouldCreateCourierAndReturnCreated() throws Exception {

        CourierResponse response = new CourierResponse(
                COURIER_ID,
                "John Courier",
                "12345678901",
                "11999999999",
                "courier@example.com",
                true,
                Instant.parse("2026-12-16T10:00:00Z"),
                Instant.parse("2026-12-16T10:00:00Z"));

        when(courierService.createCourier(
                eq(USER_ID),
                any(CourierCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/couriers")
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "John Courier",
                            "document": "12345678901",
                            "phone": "11999999999",
                            "email": "courier@example.com"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(COURIER_ID.toString()))
                .andExpect(jsonPath("$.name").value("John Courier"))
                .andExpect(jsonPath("$.active").value(true));

        verify(courierService).createCourier(
                eq(USER_ID),
                any(CourierCreateRequest.class));
    }

    @Test
    void shouldRejectCourierWithInvalidData() throws Exception {

        mockMvc.perform(post("/api/v1/couriers")
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "",
                            "document": "123",
                            "phone": "",
                            "email": "invalid-email"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(courierService);
    }

    @Test
    void shouldGetCourierUsingAuthenticatedUserId() throws Exception {

        CourierResponse response = new CourierResponse(
                COURIER_ID,
                "John Courier",
                "12345678901",
                "11999999999",
                "courier@example.com",
                true,
                Instant.now(),
                Instant.now());

        when(courierService.getCourier(COURIER_ID, USER_ID))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/couriers/{id}", COURIER_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(COURIER_ID.toString()));

        verify(courierService).getCourier(COURIER_ID, USER_ID);
    }

    @Test
    void shouldListCouriersUsingAuthenticatedUserId() throws Exception {

        when(courierService.getCouriers(
                eq(USER_ID),
                isNull(),
                any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/couriers")
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isOk());

        verify(courierService).getCouriers(
                eq(USER_ID),
                isNull(),
                any(Pageable.class));
    }

    @Test
    void shouldUpdateCourier() throws Exception {

        CourierResponse response = new CourierResponse(
                COURIER_ID,
                "Updated Courier",
                "12345678901",
                "11888888888",
                "updated@example.com",
                true,
                Instant.now(),
                Instant.now());

        when(courierService.updateCourier(
                eq(COURIER_ID),
                eq(USER_ID),
                any(CourierUpdateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/v1/couriers/{id}", COURIER_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Updated Courier",
                            "phone": "11888888888",
                            "email": "updated@example.com"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Courier"));

        verify(courierService).updateCourier(
                eq(COURIER_ID),
                eq(USER_ID),
                any(CourierUpdateRequest.class));
    }

    @Test
    void shouldDeactivateCourier() throws Exception {

        mockMvc.perform(patch(
                "/api/v1/couriers/{id}/deactivate", COURIER_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isNoContent());

        verify(courierService).deactivateCourier(COURIER_ID, USER_ID);
    }

    @Test
    void shouldActivateCourier() throws Exception {

        mockMvc.perform(patch(
                "/api/v1/couriers/{id}/activate", COURIER_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isNoContent());

        verify(courierService).activateCourier(COURIER_ID, USER_ID);
    }

    // ---------------------------------------------------------
    // DELIVERY CONTROLLER
    // ---------------------------------------------------------

    @Test
    void shouldCreateDeliveryAndReturnCreated() throws Exception {

        DeliveryResponse response = new DeliveryResponse(
                DELIVERY_ID,
                ORDER_ID,
                null,
                null,
                "TFD-ABC123DEF456",
                DeliveryStatus.PENDING,
                null,
                Instant.now(),
                Instant.now());

        when(deliveryService.createDelivery(
                eq(USER_ID),
                eq(USER_ID),
                any(DeliveryCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/deliveries")
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "orderId": "33333333-3333-3333-3333-333333333333"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(DELIVERY_ID.toString()))
                .andExpect(jsonPath("$.trackingCode").value("TFD-ABC123DEF456"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(deliveryService).createDelivery(
                eq(USER_ID),
                eq(USER_ID),
                any(DeliveryCreateRequest.class));
    }

    @Test
    void shouldRejectDeliveryWithoutOrderId() throws Exception {

        mockMvc.perform(post("/api/v1/deliveries")
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(deliveryService);
    }

    @Test
    void shouldGetDeliveryUsingAuthenticatedUserId() throws Exception {

        DeliveryResponse response = new DeliveryResponse(
                DELIVERY_ID,
                ORDER_ID,
                null,
                null,
                "TFD-ABC123DEF456",
                DeliveryStatus.PENDING,
                null,
                Instant.now(),
                Instant.now());

        when(deliveryService.getDelivery(DELIVERY_ID, USER_ID))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/deliveries/{id}", DELIVERY_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(DELIVERY_ID.toString()));

        verify(deliveryService).getDelivery(DELIVERY_ID, USER_ID);
    }

    @Test
    void shouldGetDeliveryByTrackingCode() throws Exception {

        DeliveryResponse response = new DeliveryResponse(
                DELIVERY_ID,
                ORDER_ID,
                null,
                null,
                "TFD-ABC123DEF456",
                DeliveryStatus.PENDING,
                null,
                Instant.now(),
                Instant.now());

        when(deliveryService.getDeliveryByTrackingCode(
                "TFD-ABC123DEF456",
                USER_ID))
                .thenReturn(response);

        mockMvc.perform(get(
                "/api/v1/deliveries/tracking/{trackingCode}",
                "TFD-ABC123DEF456")
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingCode").value("TFD-ABC123DEF456"));

        verify(deliveryService).getDeliveryByTrackingCode(
                "TFD-ABC123DEF456",
                USER_ID);
    }

    @Test
    void shouldAssignCourierToDelivery() throws Exception {

        DeliveryResponse response = new DeliveryResponse(
                DELIVERY_ID,
                ORDER_ID,
                COURIER_ID,
                "John Courier",
                "TFD-ABC123DEF456",
                DeliveryStatus.ASSIGNED,
                null,
                Instant.now(),
                Instant.now());

        when(deliveryService.assignCourier(
                DELIVERY_ID,
                USER_ID,
                USER_ID,
                COURIER_ID))
                .thenReturn(response);

        mockMvc.perform(patch(
                "/api/v1/deliveries/{id}/courier", DELIVERY_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "courierId": "11111111-1111-1111-1111-111111111111"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courierId").value(COURIER_ID.toString()));

        verify(deliveryService).assignCourier(
                DELIVERY_ID,
                USER_ID,
                USER_ID,
                COURIER_ID);
    }

    @Test
    void shouldUpdateDeliveryStatus() throws Exception {

        DeliveryResponse response = new DeliveryResponse(
                DELIVERY_ID,
                ORDER_ID,
                COURIER_ID,
                "John Courier",
                "TFD-ABC123DEF456",
                DeliveryStatus.PICKED_UP,
                null,
                Instant.now(),
                Instant.now());

        when(deliveryService.updateStatus(
                eq(DELIVERY_ID),
                eq(USER_ID),
                eq(USER_ID),
                any(UpdateDeliveryStatusRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch(
                "/api/v1/deliveries/{id}/status", DELIVERY_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "status": "PICKED_UP",
                            "description": "Package collected."
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKED_UP"));

        verify(deliveryService).updateStatus(
                eq(DELIVERY_ID),
                eq(USER_ID),
                eq(USER_ID),
                any(UpdateDeliveryStatusRequest.class));
    }

    @Test
    void shouldRegisterFailedAttempt() throws Exception {

        mockMvc.perform(post(
                "/api/v1/deliveries/{id}/failed-attempts", DELIVERY_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "description": "Recipient was not at home."
                        }
                        """))
                .andExpect(status().isNoContent());

        verify(deliveryService).registerFailedAttempt(
                DELIVERY_ID,
                USER_ID,
                USER_ID,
                "Recipient was not at home.");
    }

    @Test
    void shouldRejectFailedAttemptWithoutDescription() throws Exception {

        mockMvc.perform(post(
                "/api/v1/deliveries/{id}/failed-attempts", DELIVERY_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "description": ""
                        }
                        """))
                .andExpect(status().isBadRequest());

        verify(deliveryService, never()).registerFailedAttempt(
                any(UUID.class),
                any(Long.class),
                any(Long.class),
                any(String.class));
    }

    @Test
    void shouldListDeliveriesUsingAuthenticatedUserId() throws Exception {

        when(deliveryService.getDeliveries(
                eq(USER_ID),
                isNull(),
                any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/deliveries")
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isOk());

        verify(deliveryService).getDeliveries(
                eq(USER_ID),
                isNull(),
                any(Pageable.class));
    }

    // ---------------------------------------------------------
    // DELIVERY EVENT CONTROLLER
    // ---------------------------------------------------------

    @Test
    void shouldListDeliveryEventsUsingAuthenticatedUserId() throws Exception {

        when(deliveryService.getDeliveryEvents(
                eq(DELIVERY_ID),
                eq(USER_ID),
                any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get(
                "/api/v1/deliveries/{deliveryId}/events", DELIVERY_ID)
                .with(jwt().jwt(token -> token.claim("userId", USER_ID))))
                .andExpect(status().isOk());

        verify(deliveryService).getDeliveryEvents(
                eq(DELIVERY_ID),
                eq(USER_ID),
                any(Pageable.class));
    }
}
