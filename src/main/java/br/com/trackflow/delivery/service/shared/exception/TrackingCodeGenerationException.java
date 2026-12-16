
package br.com.trackflow.delivery.service.shared.exception;

public class TrackingCodeGenerationException extends RuntimeException {

    public TrackingCodeGenerationException() {
        super("Unable to generate a unique tracking code after maximum attempts.");
    }
}
