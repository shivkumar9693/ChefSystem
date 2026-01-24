package com.chefsystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DataAccessRequestDTO {

    @NotNull(message = "Request type is required")
    private String requestType; // ACCESS, MODIFICATION, DELETION, EXPORT

    private String requestDetails;
}
