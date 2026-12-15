package com.mutuelle.api.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {
    private boolean success;
    private String message;
    private Object data;
    /** Jeton JWT renvoyé à la connexion (null pour les autres réponses). */
    private String token;

    public LoginResponse(boolean success, String message, Object data) {
        this(success, message, data, null);
    }
}
