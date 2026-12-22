package com.googledrive.authservice.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@NoArgsConstructor @AllArgsConstructor
@Setter @Getter @Builder
public class LoginRequest {

    @NotNull @NotBlank @NotEmpty @Max(50) @Email
    private String email;

    @NotNull @NotBlank @NotEmpty
    private String password;
}
