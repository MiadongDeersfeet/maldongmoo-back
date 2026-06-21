package com.maldongmu.api.auth.oauth;

/**
 * Raised when Kakao profile attributes fail validation before member lookup.
 */
public class KakaoProfileValidationException extends RuntimeException {

    public KakaoProfileValidationException(String message) {
        super(message);
    }
}
