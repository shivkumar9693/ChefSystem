let map;
let userMarker;
let chefMarkers = [];
let userPos = { lat: 0, lng: 0 }; // Default

// Expose to global scope for Google Maps Callback
window.initMap = function () {
    // 1. Initialize Default Position
    const hasSavedLoc = (typeof CURRENT_USER_LAT !== 'undefined' && CURRENT_USER_LAT !== null && CURRENT_USER_LAT !== 0);
    userPos = hasSavedLoc ? { lat: CURRENT_USER_LAT, lng: CURRENT_USER_LNG } : { lat: 40.7128, lng: -74.0060 };

    // Check if Google Maps is loaded
    if (typeof google === 'undefined' || !google.maps) {
        console.error("Google Maps API not loaded");
        // Fallback: still try to search (for debugging or list update)
        if (hasSavedLoc) searchNearbyChefs();
        return;
    }

    try {
        map = new google.maps.Map(document.getElementById("google-map"), {
            center: userPos,
            zoom: 13,
            mapId: "CHEF_SYSTEM_MAP_ID",
            disableDefaultUI: false,
            styles: [
                { elementType: "geometry", stylers: [{ color: "#242f3e" }] },
                { elementType: "labels.text.stroke", stylers: [{ color: "#242f3e" }] },
                { elementType: "labels.text.fill", stylers: [{ color: "#746855" }] },
                { featureType: "road", elementType: "geometry", stylers: [{ color: "#38414e" }] }
            ],
        });

        // 2. User Marker
        // Only if Map initialized successfully
        if (map) {
            userMarker = new google.maps.Marker({
                position: userPos,
                map: map,
                title: "Your Location",
                icon: {
                    path: google.maps.SymbolPath.CIRCLE,
                    scale: 10,
                    fillColor: "#6366f1",
                    fillOpacity: 1,
                    strokeWeight: 2,
                    strokeColor: "white",
                },
                draggable: true
            });

            userMarker.addListener("dragend", () => {
                const pos = userMarker.getPosition();
                updateUserLocation(pos.lat(), pos.lng(), "Manual Pin Drop");
            });

            // 3. Search Box Logic
            const input = document.getElementById("pac-input");
            if (input) {
                const searchBox = new google.maps.places.SearchBox(input);
                map.addListener("bounds_changed", () => {
                    searchBox.setBounds(map.getBounds());
                });
                searchBox.addListener("places_changed", () => {
                    const places = searchBox.getPlaces();
                    if (!places || places.length == 0) return;

                    const place = places[0];
                    if (!place.geometry || !place.geometry.location) return;

                    userMarker.setPosition(place.geometry.location);
                    map.setCenter(place.geometry.location);
                    const address = place.formatted_address || place.name;
                    updateUserLocation(place.geometry.location.lat(), place.geometry.location.lng(), address);
                });
            }
        }

        // 4. Initial Chef Load if user has location
        if (hasSavedLoc) {
            searchNearbyChefs();
        }

    } catch (e) {
        console.error("Error initializing map:", e);
    }
}

// --------------------------------------------------------------------------------
// Geolocation Logic
// --------------------------------------------------------------------------------
function useCurrentLocation() {
    if (navigator.geolocation) {
        showLoader(true);
        navigator.geolocation.getCurrentPosition(
            (position) => {
                const pos = {
                    lat: position.coords.latitude,
                    lng: position.coords.longitude,
                };
                userPos = pos;

                if (map && userMarker) {
                    userMarker.setPosition(pos);
                    map.setCenter(pos);
                    map.setZoom(14);
                }

                // Reverse Geocode safely
                if (typeof google !== 'undefined' && google.maps && google.maps.Geocoder) {
                    const geocoder = new google.maps.Geocoder();
                    geocoder.geocode({ location: pos }, (results, status) => {
                        let address = "Detected Location";
                        if (status === "OK" && results[0]) {
                            address = results[0].formatted_address;
                            const input = document.getElementById("pac-input");
                            if (input) input.value = address;
                        }
                        updateUserLocation(pos.lat, pos.lng, address);
                    });
                } else {
                    updateUserLocation(pos.lat, pos.lng, "GPS Location");
                }
                showLoader(false);
            },
            () => {
                console.warn("Geolocation failed.");
                showLoader(false);
            }
        );
    } else {
        alert("Browser doesn't support geolocation.");
    }
}


// --------------------------------------------------------------------------------
// API Interactions
// --------------------------------------------------------------------------------

function updateUserLocation(lat, lng, address) {
    userPos = { lat, lng };

    const headers = new Headers();
    headers.append("Content-Type", "application/json");
    if (typeof CSRF_HEADER !== 'undefined' && CSRF_HEADER && CSRF_TOKEN) {
        headers.append(CSRF_HEADER, CSRF_TOKEN);
    }

    fetch('/api/customer/location', {
        method: 'POST',
        headers: headers,
        body: JSON.stringify({
            latitude: lat,
            longitude: lng,
            currentAddress: address
        })
    }).then(response => {
        if (response.ok) {
            console.log("Location updated successfully");
            searchNearbyChefs();
        } else {
            console.error("Failed to update location");
        }
    }).catch(e => console.error(e));
}

function searchNearbyChefs() {
    showLoader(true);

    // Use dynamic radius if input exists, else 30 default
    const radiusInput = document.getElementById('radius-input'); // Future proofing
    const radius = radiusInput ? radiusInput.value : 30;

    // Text Search Fallback
    const searchInput = document.getElementById("pac-input");
    const searchText = searchInput ? searchInput.value : "";

    // Clear old markers if map exists
    if (typeof google !== 'undefined' && chefMarkers.length > 0) {
        chefMarkers.forEach(m => m.setMap(null));
        chefMarkers = [];
    }

    // Build URL with hybrid params
    let url = `/api/customer/nearby-chefs?radius=${radius}`;

    // Priority 1: Coords if available and valid
    if (userPos.lat !== 0 && userPos.lng !== 0) {
        url += `&latitude=${userPos.lat}&longitude=${userPos.lng}`;
    }

    // Priority 2: Text if present (API uses this filtering if coords match nothing or as supplement)
    if (searchText && searchText.trim() !== "" && searchText !== "Detected Location") {
        url += `&locationText=${encodeURIComponent(searchText)}`;
    }

    fetch(url)
        .then(res => res.json())
        .then(chefs => {
            console.log("Chefs found:", chefs.length);

            if (chefs.length === 0) {
                console.log("No chefs found.");
                if (document.getElementById('result-count')) document.getElementById('result-count').innerText = '0';
                if (document.getElementById('chef-results-panel')) document.getElementById('chef-results-panel').style.display = 'none';
            } else {
                // Update List View Overlay regardless of map status
                renderChefList(chefs);

                // If map is working, plot them
                if (typeof google !== 'undefined' && map) {
                    chefs.forEach(renderChefMarker);

                    // Center map on first result if search was text-based and we have results
                    if (searchText && chefs[0].latitude && chefs[0].longitude) {
                        map.setCenter({ lat: chefs[0].latitude, lng: chefs[0].longitude });
                    }
                } else {
                    console.log("Map not loaded, using List View Overlay.");
                }
            }
            showLoader(false);
        })
        .catch(err => {
            console.error("Error fetching chefs", err);
            showLoader(false);
        });
}

function renderChefList(chefs) {
    const panel = document.getElementById('chef-results-panel');
    const container = document.getElementById('chef-list-container');
    const count = document.getElementById('result-count');

    if (!panel || !container) return;

    panel.style.display = 'block';
    if (count) count.innerText = chefs.length;

    container.innerHTML = '';

    chefs.forEach(chef => {
        const card = document.createElement('div');
        card.className = 'chef-list-card';
        // Reuse same HTML structure or simplified version
        let statusClass = (chef.availabilityStatus === 'ONLINE') ? 'status-online' : 'status-offline';
        if (chef.availabilityStatus === 'BUSY') statusClass = 'status-busy';

        card.innerHTML = `
            <div style="display:flex; gap:10px; align-items:center;">
                <img src="${chef.profilePhotoUrl || 'https://placehold.co/50'}" style="width:50px; height:50px; border-radius:10px; object-fit:cover;">
                <div>
                    <div style="font-weight:700; font-size:1rem;">${chef.fullName}</div>
                    <div style="font-size:0.8rem; color:#ccc;">${chef.specialties || 'Chef'}</div>
                </div>
                <div style="margin-left:auto; text-align:right;">
                    <div style="color:#68d391; font-weight:600;">$${chef.hourlyRate}/hr</div>
                    <span class="${statusClass}" style="font-size:0.7rem; padding:2px 6px; border-radius:4px; border:1px solid currentColor;">${chef.availabilityStatus}</span>
                </div>
            </div>
            <div style="margin-top:10px; display:flex; justify-content:space-between; align-items:center;">
                <span style="font-size:0.8rem; color:#a0aec0;"><i class="fa-solid fa-location-arrow"></i> ${chef.distanceKm != null ? chef.distanceKm + ' km' : 'N/A'}</span>
                <a href="/customer/book-chef/${chef.id}" style="background:#6366f1; color:white; text-decoration:none; padding:5px 12px; border-radius:6px; font-size:0.85rem;">View</a>
            </div>
        `;
        container.appendChild(card);
    });
}

function toggleResultsPanel() {
    const panel = document.getElementById('chef-results-panel');
    if (panel) panel.style.display = 'none';
}

function renderChefMarker(chef) {
    if (!map) return;

    let iconColor = "gray";
    if (chef.availabilityStatus === 'ONLINE') iconColor = "#68d391";
    if (chef.accountStatus === 'BUSY' || chef.availabilityStatus === 'BUSY') iconColor = "#fc8181";

    try {
        const marker = new google.maps.Marker({
            position: { lat: chef.latitude, lng: chef.longitude },
            map: map,
            title: chef.fullName,
            icon: {
                url: "http://maps.google.com/mapfiles/ms/icons/" + (iconColor === "#68d391" ? "green" : "red") + "-dot.png"
            }
        });

        const contentString = `
            <div class="chef-info-window">
                <div class="chef-info-header">
                    <img src="${chef.profilePhotoUrl || 'https://via.placeholder.com/40'}" class="chef-avatar">
                    <div>
                         <div class="chef-name">${chef.fullName}</div>
                         <span class="chef-status status-${chef.availabilityStatus ? chef.availabilityStatus.toLowerCase() : 'offline'}">${chef.availabilityStatus}</span>
                    </div>
                </div>
                <div class="chef-details">
                    <i class="fa-solid fa-utensils"></i> ${chef.specialties || 'General Cuisine'}<br>
                    <i class="fa-solid fa-coins"></i> $${chef.hourlyRate}/hr<br>
                    <i class="fa-solid fa-location-dot"></i> ${chef.distanceKm} km away
                </div>
                <a href="/customer/book-chef/${chef.id}?source=map" class="book-btn" style="margin-top: 5px;">View Profile & Book</a>
            </div>
        `;

        const infoWindow = new google.maps.InfoWindow({
            content: contentString,
            maxWidth: 300
        });

        marker.addListener("click", () => {
            infoWindow.open(map, marker);
        });

        chefMarkers.push(marker);
    } catch (e) {
        console.error("Marker creation failed", e);
    }
}

function showLoader(show) {
    const loader = document.getElementById('loader');
    if (loader) loader.style.display = show ? 'flex' : 'none';
}
