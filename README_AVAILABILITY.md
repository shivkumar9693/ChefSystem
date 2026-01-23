# Availability Management Module

This module enables chefs to manage their availability, handle bookings, and control their online status.

## Features
- **Calendar Interface**: Visual management of working hours.
- **Manual Status**: Toggle between Available, Busy, and Offline.
- **Conflict Prevention**: Prevents overlapping slots.
- **Auto-Blocking**: Automatically blocks time slots when a booking is confirmed.

## Technical Components
- **Entities**: `ChefAvailabilitySlot`, `Booking` (updated).
- **Service**: `ChefAvailabilityService`.
- **API**: `/api/chef/availability/**`.
- **UI**: Thymeleaf template at `/chef/availability` with vanilla JS and glassmorphism CSS.

## How to Test
1. **Login** as a Chef.
2. Go to `http://localhost:8080/chef/availability`.
3. Use the calendar to click on a date and add a time slot (e.g., 10:00 to 12:00).
4. Try to add an overlapping slot (e.g., 11:00 to 13:00) - it should fail.
5. Toggle status buttons to see the immediate update.

## Database Changes
The module tracks slots in `chef_availability_slots`. 
Booking integration uses `bookings` table with `duration_hours`.
