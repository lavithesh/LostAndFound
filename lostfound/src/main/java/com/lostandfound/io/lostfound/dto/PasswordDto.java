package com.lostandfound.io.lostfound.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import lombok.Data;
@Data
public class PasswordDto {

	
    @NotNull(message = "Enter the six-digit code.")
    @Min(value = 100000, message = "Enter the six-digit code.")
    @Max(value = 999999, message = "Enter the six-digit code.")
    private Integer otp;

    @NotBlank(message = "Enter a new password.")
    @Size(min = 8, message = "Your password must contain at least 8 characters.")
    private String password;

    @NotBlank(message = "Confirm your new password.")
    private String confirmPassword;

	@NotBlank(message = "Enter your email address.")
	@Email(message = "Enter a valid email address.")
	private String email;
}
