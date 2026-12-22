package com.googledrive.authservice.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@AllArgsConstructor @NoArgsConstructor
@Setter @Getter @Builder
public class RegisterRequest {

    @NotNull @NotBlank @NotEmpty
    private String name;

    @NotEmpty @NotBlank @NotNull @Max(50) @Email
    private String email;

    @NotNull @NotBlank @NotNull
    private String password;

    @NotNull @NotBlank @NotEmpty @Max(20)
    private String secretCode;
}
