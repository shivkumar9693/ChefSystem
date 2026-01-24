package com.chefsystem.service;

import com.chefsystem.dto.CustomerRegistrationDTO;
import com.chefsystem.entity.Customer;

public interface CustomerService {
    Customer register(CustomerRegistrationDTO dto);

    void verifyOtp(String email, String otp);

    void initiateForgotPassword(String email);

    void resetPassword(String email, String otp, String newPassword);

    void resendOtp(String email);
}
