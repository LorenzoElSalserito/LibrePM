package com.lorenzodm.librepm.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Unlike CreateUserRequest, the password is optional
 * because desktop mode needs no authentication.
 *
 * @author Lorenzo DM
 * @since 0.3.0
 */
public record CreateLocalProfileRequest(
        @NotBlank(message = "Username obbligatorio")
        @Size(min = 3, max = 50, message = "Username deve essere tra 3 e 50 caratteri")
        String username,

        @NotBlank(message = "Nome visualizzato obbligatorio")
        @Size(min = 1, max = 100, message = "Nome deve essere tra 1 e 100 caratteri")
        String displayName,

        /**
         * Email (optional, for future sync/cloud)
         */
        @Email(message = "Email non valida")
        @Size(max = 100)
        String email,

        @Size(max = 255)
        String avatarPath,

        /**
         * Password (optional, a default is used if missing)
         */
        @Size(min = 8, max = 100, message = "Password deve essere tra 8 e 100 caratteri")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^a-zA-Z\\d]).+$", message = "La password deve contenere maiuscole, minuscole, numeri e caratteri speciali")
        String password
) {}