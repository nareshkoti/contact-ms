package com.naresh.contact.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ContactDetailsDTO(@NotNull @NotEmpty String name,
                                @Size(min = 10, max = 10) String mobileNumber,
                                @Email String emailId) {
}
