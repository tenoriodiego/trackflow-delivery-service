
package br.com.trackflow.delivery.service.delivery.enums;

import java.util.EnumSet;

public enum DeliveryStatus {

    PENDING,
    ASSIGNED,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    RETURNED,
    CANCELLED;

    public boolean canTransitionTo(DeliveryStatus nextStatus) {

        if (nextStatus == null || nextStatus == this) {
            return false;
        }

        return switch (this) {
            case PENDING ->
                EnumSet.of(
                        ASSIGNED,
                        CANCELLED).contains(nextStatus);

            case ASSIGNED ->
                EnumSet.of(
                        PICKED_UP,
                        CANCELLED).contains(nextStatus);

            case PICKED_UP ->
                EnumSet.of(
                        IN_TRANSIT,
                        RETURNED).contains(nextStatus);

            case IN_TRANSIT ->
                EnumSet.of(
                        OUT_FOR_DELIVERY,
                        RETURNED).contains(nextStatus);

            case OUT_FOR_DELIVERY ->
                EnumSet.of(
                        DELIVERED,
                        RETURNED).contains(nextStatus);

            case DELIVERED, RETURNED, CANCELLED -> false;
        };
    }
}
