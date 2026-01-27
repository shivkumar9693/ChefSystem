package com.chefsystem.service;

import com.chefsystem.entity.Booking;
import com.chefsystem.entity.BookingStatus;
import com.chefsystem.entity.NotificationType;
import com.chefsystem.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingReminderService {

    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;

    /**
     * Daily Reminder at 8:00 AM IST/Local
     * Cron: 0 0 8 * * *
     */
    @Scheduled(cron = "0 0 8 * * *")
    public void sendDailyBookingReminders() {
        log.info("Starting daily booking reminder task...");
        LocalDate today = LocalDate.now();
        List<Booking> todaysBookings = bookingRepository.findByBookingDateAndStatus(today, BookingStatus.ACCEPTED);

        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");

        for (Booking booking : todaysBookings) {
            try {
                sendReminder(booking, timeFormatter, "Aaj Aapka Booking Hai", "Your Chef is coming today");
                log.info("Sent reminders for Booking #{}", booking.getId());
            } catch (Exception e) {
                log.error("Failed to send reminder for booking ID: " + booking.getId(), e);
            }
        }
        log.info("Daily booking reminder task completed. Sent {} reminders.", todaysBookings.size());
    }

    /**
     * Periodic check every 5 minutes for bookings starting in 20-30 minutes.
     */
    @Scheduled(fixedRate = 300000) // 5 minutes
    public void sendPreStartReminders() {
        log.info("Starting pre-start booking reminder task...");
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        LocalTime windowStart = now.plusMinutes(20);
        LocalTime windowEnd = now.plusMinutes(30);

        List<Booking> startingSoon = bookingRepository
                .findByBookingDateAndStatusAndStartTimeBetweenAndPreStartReminderSentFalse(
                        today, BookingStatus.ACCEPTED, windowStart, windowEnd);
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("hh:mm a");

        for (Booking booking : startingSoon) {
            try {
                sendReminder(booking, timeFormatter, "Booking Shuru Hone Wala Hai!", "Chef is on the way!");

                // Mark as sent to avoid duplicates
                booking.setPreStartReminderSent(true);
                bookingRepository.save(booking);

                log.info("Sent pre-start reminder for Booking #{}", booking.getId());
            } catch (Exception e) {
                log.error("Failed to send pre-start reminder for booking ID: " + booking.getId(), e);
            }
        }
        log.info("Pre-start booking reminder task completed. Sent {} reminders.", startingSoon.size());
    }

    private void sendReminder(Booking booking, DateTimeFormatter timeFormatter, String chefSubject,
            String custSubject) {
        String startTime = booking.getStartTime().format(timeFormatter);
        String endTime = booking.getEndTime().format(timeFormatter);

        // Professional Indian Style Message for Chef
        String chefTitle = "Namaste Chef! " + chefSubject;
        String chefMsg = String.format(
                "Namaste %s! Reminding you of your upcoming service from %s to %s today. Please ensure you reach the location on time. Shubh Din!",
                booking.getChef().getFullName(),
                startTime,
                endTime);

        // Professional Indian Style Message for Customer
        String custTitle = "Namaste! " + custSubject;
        String custMsg = String.format(
                "Namaste %s! Your service with Chef %s is starting soon (scheduled for %s). Please be ready to welcome the chef. Enjoy your meal!",
                booking.getCustomer().getFullName(),
                booking.getChef().getFullName(),
                startTime);

        // Send Notifications
        notificationService.sendNotification(
                booking.getChef().getEmail(),
                NotificationType.SYSTEM_ALERT,
                chefTitle,
                chefMsg,
                "/chef/booking/" + booking.getId());

        notificationService.sendNotification(
                booking.getCustomer().getEmail(),
                NotificationType.SYSTEM_ALERT,
                custTitle,
                custMsg,
                "/customer/bookings/upcoming");
    }
}
