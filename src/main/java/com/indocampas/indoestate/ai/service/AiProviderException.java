package com.indocampas.indoestate.ai.service;

public class AiProviderException extends RuntimeException {

    public enum Kind {
        NOT_CONFIGURED,
        RATE_LIMITED,
        UNAVAILABLE,
        BAD_RESPONSE
    }

    private final Kind kind;

    public AiProviderException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public AiProviderException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
