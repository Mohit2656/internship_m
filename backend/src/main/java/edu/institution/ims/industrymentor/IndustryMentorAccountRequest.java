package edu.institution.ims.industrymentor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Locale;

public record IndustryMentorAccountRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email format is invalid")
        @Size(max = 254, message = "Email must be at most 254 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @Size(max = 150, message = "Name must be at most 150 characters")
        String name,

        @Size(max = 200, message = "Company name must be at most 200 characters")
        String companyName,

        @Size(max = 150, message = "Designation must be at most 150 characters")
        String designation,

        @Size(max = 30, message = "Phone must be at most 30 characters")
        String phone
) {
    public IndustryMentorAccountRequest {
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        name = clean(name);
        companyName = clean(companyName);
        designation = clean(designation);
        phone = clean(phone);
    }

    private static String clean(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
