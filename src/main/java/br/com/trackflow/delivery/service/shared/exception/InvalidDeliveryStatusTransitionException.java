
package br.com.trackflow.delivery.service.shared.exception;

public class InvalidDeliveryStatusTransitionException extends RuntimeException {

    public InvalidDeliveryStatusTransitionException(
            String currentStatus,
            String requestedStatus) {

        super(
                String.format(
                        "Invalid delivery status transition: %s -> %s",
                        currentStatus,
                        requestedStatus));
    }
}
