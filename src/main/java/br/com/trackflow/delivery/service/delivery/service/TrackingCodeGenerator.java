
package br.com.trackflow.delivery.service.delivery.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

import br.com.trackflow.delivery.service.delivery.repository.DeliveryRepository;
import br.com.trackflow.delivery.service.shared.exception.TrackingCodeGenerationException;

@Component
public class TrackingCodeGenerator {

    private static final String PREFIX = "TFD-";
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private static final int CODE_LENGTH = 12;
    private static final int MAX_ATTEMPTS = 10;

    private final SecureRandom secureRandom;
    private final DeliveryRepository deliveryRepository;

    public TrackingCodeGenerator(DeliveryRepository deliveryRepository) {
        this.secureRandom = new SecureRandom();
        this.deliveryRepository = deliveryRepository;
    }

    public String generate() {

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {

            String trackingCode = generateRandomCode();

            if (!deliveryRepository.existsByTrackingCode(trackingCode)) {
                return trackingCode;
            }
        }

        throw new TrackingCodeGenerationException();
    }

    private String generateRandomCode() {

        StringBuilder code = new StringBuilder(PREFIX);

        for (int i = 0; i < CODE_LENGTH; i++) {

            int index = secureRandom.nextInt(CHARACTERS.length());

            code.append(CHARACTERS.charAt(index));
        }

        return code.toString();
    }
}
