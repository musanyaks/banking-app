package com.banking.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "Username is required")
    private String username;

    private String code; // only needed with two-factor login

    @NotBlank(message = "Password is required")
    private String password;
}
