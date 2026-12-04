package com.placegrid.portal.dto;

import com.placegrid.portal.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotNull UserRole role,
            String companyName,
            String industry,
            String designation,
            String department,
            String degree,
            Integer graduationYear
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UserInfo(
            Long id,
            String email,
            String fullName,
            UserRole role,
            Long candidateProfileId,
            Long recruiterProfileId,
            String companyName
    ) {}

    public record AuthResponse(
            String token,
            UserInfo user
    ) {}
}
