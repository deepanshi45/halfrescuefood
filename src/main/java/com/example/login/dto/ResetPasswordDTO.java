package com.example.login.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordDTO {

    @NotBlank
    private String token;

    @NotBlank(message = "Please enter a new password.")
    @Size(min = 6, message = "Password must be at least 6 characters long.")
    private String newPassword;

    @NotBlank(message = "Please confirm your new password.")
    private String confirmPassword;
}