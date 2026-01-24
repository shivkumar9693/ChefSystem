# Location & Map Module for ChefSystem

This module enables users (Customers) to find chefs near them using GPS or manual search.

## Features
1.  **Auto-detect Location**: Uses Browser Geolocation API to find the user.
2.  **Manual Search**: Google Maps Places Autocomplete to search for addresses.
3.  **Nearby Chefs**: Server-side Haversine formula to find chefs within N km.
4.  **Interactive Map**: Google Maps integration with custom markers and InfoWindows.

## Setup Requirements
1.  **Google Maps API Key**:
    -   You MUST replace `"YOUR_GOOGLE_MAPS_API_KEY"` in `CustomerMapViewController.java` with a valid key.
    -   Enable APIs: "Maps JavaScript API", "Places API", "Geocoding API".

2.  **Database**:
    -   Ensure `chef_accounts` table has `latitude` and `longitude` populated for testing.
    -   New columns added to `customers` table: `latitude`, `longitude`, `current_address`, `country`, `city`.

## How to Run
1.  **Register/Login as a Customer**.
2.  Navigate to `http://localhost:8080/customer/map-search`.
3.  **Allow Location Access** when prompted by the browser.
    -   *If testing on localhost without https, some browsers block geolocation. Use manual search or `localhost` explicitly.*
4.  **View Chefs**:
    -   Chefs with `latitude/longitude` set in the DB will appear as markers.
    -   Green Marker: Online
    -   Red Marker: Busy/Offline
    -   Click markers to see details and "Book Now".

## API Endpoints
-   `POST /api/customer/location`: Update current user location.
-   `GET /api/customer/nearby-chefs?latitude=...&longitude=...&radius=10`: Returns JSON list of nearby chefs.

## Key Files
-   `src/main/resources/templates/customer/map/search.html`: UI
-   `src/main/resources/static/js/map/map-logic.js`: JS Logic
-   `src/main/java/com/chefsystem/service/impl/ChefDiscoveryServiceImpl.java`: Distance Logic
