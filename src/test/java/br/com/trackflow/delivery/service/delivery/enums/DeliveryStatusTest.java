
package br.com.trackflow.delivery.service.delivery.enums;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class DeliveryStatusTest {

    @Test
    void shouldAllowValidStatusTransitions() {

        assertThat(
                DeliveryStatus.PENDING.canTransitionTo(
                        DeliveryStatus.ASSIGNED))
                .isTrue();

        assertThat(
                DeliveryStatus.ASSIGNED.canTransitionTo(
                        DeliveryStatus.PICKED_UP))
                .isTrue();

        assertThat(
                DeliveryStatus.PICKED_UP.canTransitionTo(
                        DeliveryStatus.IN_TRANSIT))
                .isTrue();

        assertThat(
                DeliveryStatus.IN_TRANSIT.canTransitionTo(
                        DeliveryStatus.OUT_FOR_DELIVERY))
                .isTrue();

        assertThat(
                DeliveryStatus.OUT_FOR_DELIVERY.canTransitionTo(
                        DeliveryStatus.DELIVERED))
                .isTrue();
    }

    @Test
    void shouldAllowCancellationBeforePickup() {

        assertThat(
                DeliveryStatus.PENDING.canTransitionTo(
                        DeliveryStatus.CANCELLED))
                .isTrue();

        assertThat(
                DeliveryStatus.ASSIGNED.canTransitionTo(
                        DeliveryStatus.CANCELLED))
                .isTrue();
    }

    @Test
    void shouldAllowReturningAfterPickup() {

        assertThat(
                DeliveryStatus.PICKED_UP.canTransitionTo(
                        DeliveryStatus.RETURNED))
                .isTrue();

        assertThat(
                DeliveryStatus.IN_TRANSIT.canTransitionTo(
                        DeliveryStatus.RETURNED))
                .isTrue();

        assertThat(
                DeliveryStatus.OUT_FOR_DELIVERY.canTransitionTo(
                        DeliveryStatus.RETURNED))
                .isTrue();
    }

    @Test
    void shouldRejectInvalidStatusTransitions() {

        assertThat(
                DeliveryStatus.PENDING.canTransitionTo(
                        DeliveryStatus.DELIVERED))
                .isFalse();

        assertThat(
                DeliveryStatus.ASSIGNED.canTransitionTo(
                        DeliveryStatus.IN_TRANSIT))
                .isFalse();

        assertThat(
                DeliveryStatus.DELIVERED.canTransitionTo(
                        DeliveryStatus.IN_TRANSIT))
                .isFalse();

        assertThat(
                DeliveryStatus.CANCELLED.canTransitionTo(
                        DeliveryStatus.ASSIGNED))
                .isFalse();

        assertThat(
                DeliveryStatus.RETURNED.canTransitionTo(
                        DeliveryStatus.DELIVERED))
                .isFalse();
    }

    @Test
    void shouldRejectSameStatusAndNull() {

        assertThat(
                DeliveryStatus.PENDING.canTransitionTo(
                        DeliveryStatus.PENDING))
                .isFalse();

        assertThat(
                DeliveryStatus.PENDING.canTransitionTo(null)).isFalse();
    }
}
