package com.chefsystem.dto;

import lombok.Data;

@Data
public class CustomerRegistrationDTO {
    private String fullName;
    private String email;
    private String phone;
    private String password;
    private String country;
    private String city;
    private String preferredLanguage;
}
