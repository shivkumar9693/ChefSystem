package com.chefsystem.controller;

import com.chefsystem.admin.entity.AccountStatus;
import com.chefsystem.admin.entity.Booking;
import com.chefsystem.admin.entity.User;
import com.chefsystem.admin.entity.VerificationStatus;
import com.chefsystem.entity.ChefAccount;
import com.chefsystem.admin.repository.BookingRepository;
import com.chefsystem.admin.repository.UserRepository;
import com.chefsystem.repository.ChefAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/chef/test")
@RequiredArgsConstructor
public class SeederController {

    private final BookingRepository bookingRepository;
    private final ChefAccountRepository chefAccountRepository;
    private final UserRepository userRepository;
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
            User user = userRepository.findByEmail("alice@test.com")
                    .orElseGet(() -> {
                        User u = new User();
                        u.setEmail("alice@test.com");
                        u.setFullName("Alice Smith");
                        u.setPassword(passwordEncoder.encode("password"));
                        u.setRole(User.Role.CUSTOMER);
                        u.setEnabled(true);
                        u.setStatus(AccountStatus.ACTIVE);
                        u.setVerificationStatus(VerificationStatus.VERIFIED);
                        u.setCreatedAt(LocalDateTime.now());
                        u.setUpdatedAt(LocalDateTime.now());
                        return userRepository.save(u);
                    });

            // 3. Create Booking
            Booking b = new Booking();
            b.setCustomer(user);
            b.setChefAccount(chef);
            b.setStatus(Booking.BookingStatus.PENDING);
            b.setCuisineType("Thai");
            b.setScheduledDate(LocalDateTime.now().plusDays(1));
            b.setAmount(new BigDecimal("1500.00"));
            b.setAdminCommission(new BigDecimal("150.00"));
            b.setDurationHours(2);
            b.setAddress("123 Curry Street");
            b.setCity("Mumbai");
            b.setLatitude(19.0760);
            b.setLongitude(72.8777);
            b.setSpecialInstructions("No peanuts please.");

            bookingRepository.save(b);

            return "SUCCESS: Created Booking ID: " + b.getId() + " for chef " + chef.getFullName() +
                    " (" + email + "). <br>Go to <a href='/chef/dashboard'>Dashboard</a>";
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }
}
