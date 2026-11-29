package com.marketplace.desapegoUniversitario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "ID token obtido do Google Sign-In")
public record GoogleLoginDTO(
        @Schema(description = "ID token (JWT) emitido pelo Google para este client id", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "idToken é obrigatório")
        String idToken
) {
}
