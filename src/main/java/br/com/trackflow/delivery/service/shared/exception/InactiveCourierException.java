
package br.com.trackflow.delivery.service.shared.exception;

public class InactiveCourierException extends RuntimeException {

    public InactiveCourierException() {
        super("Cannot assign an inactive courier to a delivery.");
    }
}
