
package br.com.trackflow.delivery.service.shared.security;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;

public final class AuthenticatedUser {

    private AuthenticatedUser() {
    }

    public static Long getUserId(Jwt jwt) {

        Object userId = jwt.getClaim("userId");

        if (userId instanceof Number number) {
            return number.longValue();
        }

        if (userId instanceof String value) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException exception) {
                throw new BadCredentialsException(
                        "JWT contains an invalid userId claim.");
            }
        }

        throw new BadCredentialsException(
                "JWT does not contain a valid userId claim.");
    }
}
