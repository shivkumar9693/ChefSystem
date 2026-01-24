package com.chefsystem.controller;

import com.chefsystem.entity.*;
import com.chefsystem.repository.BookingRepository;
import com.chefsystem.repository.ChefAccountRepository;
import com.chefsystem.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@RestController
@RequestMapping("/chef/test")
@RequiredArgsConstructor
public class SeederController {

    private final BookingRepository bookingRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/seed-booking")
    public String seedBooking(@AuthenticationPrincipal UserDetails userDetails) {
        try {
            if (userDetails == null) {
                return "Error: You are not logged in. Please log in first.";
            }
            String email = userDetails.getUsername();

            // 1. Fetch Chef (Current logged in session)
            ChefAccount chef = chefAccountRepository.findByEmail(email)
                    .orElse(null);

            if (chef == null) {
                return "Error: Chef account for email '" + email + "' not found. " +
                        "Please ensure your 'chef_accounts' table has an entry with this email.";
            }

            // 2. Fetch or Create Client (Alice)
            Customer customer = customerRepository.findByEmail("alice@test.com")
                    .orElseGet(() -> {
                        Customer c = new Customer();
                        c.setEmail("alice@test.com");
                        c.setFullName("Alice Smith");
                        c.setPasswordHash(passwordEncoder.encode("password"));
                        c.setPhone("1234567890");
                        c.setStatus(CustomerStatus.ACTIVE);
                        return customerRepository.save(c);
                    });

            // 3. Create Booking
            Booking b = new Booking();
            b.setCustomer(customer);
            b.setChef(chef);
            b.setStatus(BookingStatus.PENDING);
            b.setBookingDate(LocalDate.now().plusDays(1));
            b.setStartTime(LocalTime.of(18, 0));
            b.setEndTime(LocalTime.of(20, 0));
            b.setDurationHours(2);
            b.setHourlyRate(new BigDecimal("500.00"));
            b.setServiceFee(new BigDecimal("150.00"));
            b.setTaxAmount(new BigDecimal("50.00"));
            b.setTotalAmount(new BigDecimal("1200.00"));
            b.setSpecialRequests("No peanuts please.");

            bookingRepository.save(b);

            return "SUCCESS: Created Booking ID: " + b.getId() + " for chef " + chef.getFullName() +
                    " (" + email + "). <br>Go to <a href='/chef/dashboard'>Dashboard</a>";
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }
}
