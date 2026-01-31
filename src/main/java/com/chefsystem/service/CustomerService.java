package com.chefsystem.service;

import com.chefsystem.dto.CustomerRegistrationDTO;
import com.chefsystem.entity.Customer;

public interface CustomerService {
    void initiateRegistration(String email, String phone);

    Customer completeRegistration(CustomerRegistrationDTO dto, String otp);

    void verifyOtp(String email, String otp);

    void initiateForgotPassword(String email);

    void resetPassword(String email, String otp, String newPassword);

    void resendOtp(String email);
}
