let map;
let userMarker;
let chefMarkers = [];
let userPos = { lat: 0, lng: 0 }; // Default

document.addEventListener('DOMContentLoaded', function () {
    initLeafletMap();
});

function initLeafletMap() {
    // 1. Initialize Default Position
    const hasSavedLoc = (typeof CURRENT_USER_LAT !== 'undefined' && CURRENT_USER_LAT !== null && CURRENT_USER_LAT !== 0);
    userPos = hasSavedLoc ? { lat: CURRENT_USER_LAT, lng: CURRENT_USER_LNG } : { lat: 28.6139, lng: 77.2090 }; // Default to Delhi if no location

    try {
        // Initialize Leaflet Map
        map = L.map('map').setView([userPos.lat, userPos.lng], 13);

        // Add OpenStreetMap Tile Layer
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '© OpenStreetMap contributors'
        }).addTo(map);

        // 2. User Marker with DivIcon (Safe from broken default icons)
        const userIcon = L.divIcon({
            html: '<div style="background: #6366f1; width: 14px; height: 14px; border: 3px solid white; border-radius: 50%; box-shadow: 0 0 15px rgba(99,102,241,0.6);"></div>',
            className: 'user-marker-icon',
            iconSize: [20, 20],
            iconAnchor: [10, 10]
        });

        userMarker = L.marker([userPos.lat, userPos.lng], {
            draggable: true,
            icon: userIcon
        }).addTo(map);

        userMarker.bindPopup("<b>Your Location</b><br><small>Drag to change</small>").openPopup();

        userMarker.on('dragend', function (e) {
            const pos = e.target.getLatLng();
            updateUserLocation(pos.lat, pos.lng, "Manual Pin Drop");
        });

        // Add Enter key listener to search box
        const searchInput = document.getElementById("pac-input");
        if (searchInput) {
            searchInput.addEventListener("keypress", (e) => {
                if (e.key === "Enter") {
                    searchNearbyChefs();
                }
            });
        }

        // 3. Auto-Locate if no saved location
        if (!hasSavedLoc) {
            useCurrentLocation(false); // Silent locate on load
        }

        // 4. Initial Chef Load
        searchNearbyChefs();

    } catch (e) {
        console.error("Error initializing map:", e);
    }
}

// --------------------------------------------------------------------------------
// Geolocation Logic
// --------------------------------------------------------------------------------
function useCurrentLocation(showError = true) {
    if (navigator.geolocation) {
        if (showError) showLoader(true);
        navigator.geolocation.getCurrentPosition(
            (position) => {
                const pos = {
                    lat: position.coords.latitude,
                    lng: position.coords.longitude,
                };
                userPos = pos;

                if (map && userMarker) {
                    userMarker.setLatLng([pos.lat, pos.lng]);
                    map.setView([pos.lat, pos.lng], 15);
                }

                // Reverse Geocoding via Nominatim
                fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${pos.lat}&lon=${pos.lng}`)
                    .then(res => res.json())
                    .then(data => {
                        let address = data.display_name || "Detected Location";
                        const input = document.getElementById("pac-input");
                        if (input) input.value = address;
                        updateUserLocation(pos.lat, pos.lng, address);
                    })
                    .catch(() => {
                        updateUserLocation(pos.lat, pos.lng, "GPS Location");
                    })
                    .finally(() => showLoader(false));
            },
            (err) => {
                if (showError) {
                    console.warn("Geolocation failed:", err.message);
                    alert("Failed to get location. Please enable location permissions in your browser.");
                }
                showLoader(false);
            },
            { timeout: 10000 }
        );
    } else if (showError) {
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
    const radius = 30;

    const searchInput = document.getElementById("pac-input");
    const searchText = searchInput ? searchInput.value : "";

    chefMarkers.forEach(marker => map.removeLayer(marker));
    chefMarkers = [];

    let url = `/api/customer/nearby-chefs?radius=${radius}`;
    if (userPos.lat !== 0 && userPos.lng !== 0) {
        url += `&latitude=${userPos.lat}&longitude=${userPos.lng}`;
    }
    if (searchText && searchText.trim() !== "" && searchText !== "Detected Location") {
        url += `&locationText=${encodeURIComponent(searchText)}`;
    }

    fetch(url)
        .then(res => res.json())
        .then(chefs => {
            if (chefs.length === 0) {
                const countBadge = document.getElementById('result-count-badge');
                if (countBadge) countBadge.innerText = '0';
                const container = document.getElementById('chef-list-container');
                if (container) {
                    container.innerHTML = `
                        <div class="empty-state-msg">
                            <i class="fa-solid fa-face-frown" style="font-size: 2.5rem; opacity: 0.3; margin-bottom: 1rem; display: block;"></i>
                            <p>No chefs found in this area.<br>Try adjusting the map or searching another city.</p>
                        </div>
                    `;
                }
            } else {
                renderChefList(chefs);
                chefs.forEach(renderChefMarker);
                if (searchText && chefs[0].latitude && chefs[0].longitude) {
                    map.setView([chefs[0].latitude, chefs[0].longitude], 12);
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
    const container = document.getElementById('chef-list-container');
    const countBadge = document.getElementById('result-count-badge');

    if (!container) return;
    if (countBadge) countBadge.innerText = chefs.length;

    container.innerHTML = '';

    chefs.forEach(chef => {
        const card = document.createElement('div');
        card.className = 'chef-list-card';

        let statusColor = '#94a3b8'; // OFFLINE
        let statusMsg = 'Currently Offline';
        let statusIcon = 'fa-moon';

        if (chef.availabilityStatus === 'AVAILABLE') {
            statusColor = '#10b981'; // Green
            statusMsg = 'Ready for Orders';
            statusIcon = 'fa-circle-check';
        } else if (chef.availabilityStatus === 'BUSY') {
            statusColor = '#ef4444'; // Red
            statusMsg = 'Busy with Service';
            statusIcon = 'fa-clock';
        }

        card.innerHTML = `
            <div class="chef-card-header">
                <div class="chef-img-wrapper">
                    <img src="${chef.profilePhotoUrl || 'https://placehold.co/60'}" class="chef-mini-img">
                    <div class="online-indicator" style="background: ${statusColor}; border-color: #1a1a2e;"></div>
                </div>
                <div class="chef-core-info">
                    <h5>
                        ${chef.fullName} 
                        <i class="fa-solid fa-circle-check" style="color: #3b82f6; font-size: 0.85rem;" title="Verified Chef"></i>
                    </h5>
                    <div class="specialty-tag">${chef.specialties || 'Culinary Specialist'}</div>
                    <div class="availability-text" style="color: ${statusColor}; font-size: 0.75rem; font-weight: 600; margin-top: 4px; display: flex; align-items: center; gap: 4px;">
                        <i class="fa-solid ${statusIcon}"></i> ${statusMsg}
                    </div>
                </div>
            </div>
            
            <div class="chef-card-stats">
                <div class="stat-item"><i class="fa-solid fa-map-marker-alt"></i> ${chef.city || 'Location N/A'}</div>
                <div class="stat-item"><i class="fa-solid fa-route"></i> ${(chef.distanceKm !== undefined && chef.distanceKm !== null) ? chef.distanceKm + ' km' : 'Dist. N/A'}</div>
                <div class="stat-item price-box">₹${chef.hourlyRate}/hr</div>
            </div>

            <a href="/customer/chef/${chef.id}" class="view-profile-link">View Profile</a>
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

    let statusColor = '#94a3b8'; // OFFLINE
    let statusMsg = 'Currently Offline';

    if (chef.availabilityStatus === 'AVAILABLE') {
        statusColor = '#10b981';
        statusMsg = 'Ready for Orders';
    } else if (chef.availabilityStatus === 'BUSY') {
        statusColor = '#ef4444';
        statusMsg = 'Busy';
    }

    // Create custom divIcon for the marker
    const chefIcon = L.divIcon({
        html: `
            <div class="chef-custom-marker">
                <div class="marker-avatar-container">
                    <img src="${chef.profilePhotoUrl || 'https://placehold.co/40'}" alt="${chef.fullName}">
                </div>
                <div class="status-ring" style="background: ${statusColor};"></div>
            </div>
        `,
        className: 'custom-leaflet-icon',
        iconSize: [44, 44],
        iconAnchor: [22, 44], // Pointing at bottom center
        popupAnchor: [0, -44] // Popup opens above marker
    });

    const marker = L.marker([chef.latitude, chef.longitude], { icon: chefIcon }).addTo(map);

    const popupContent = `
        <div class="chef-popup">
            <div style="display: flex; gap: 12px; align-items: center;">
                <img src="${chef.profilePhotoUrl || 'https://via.placeholder.com/45'}" style="width: 45px; height: 45px; border-radius: 10px; object-fit: cover;">
                <div>
                    <div style="font-weight: 800; font-size: 1rem; color: white;">
                        ${chef.fullName} 
                        <i class="fa-solid fa-circle-check" style="color: #3b82f6; font-size: 0.85rem;" title="Verified Chef"></i>
                    </div>
                    <div style="font-size: 0.75rem; color: #a0aec0;">${chef.specialties || 'Chef'}</div>
                    <div style="font-size: 0.7rem; color: ${statusColor}; font-weight: 700; text-transform: uppercase; margin-top: 2px;">
                        ${statusMsg}
                    </div>
                </div>
            </div>
            <div style="margin-top: 12px; font-size: 0.85rem; color: #cbd5e0; border-top: 1px solid rgba(255,255,255,0.1); padding-top: 10px;">
                <i class="fa-solid fa-location-dot" style="color: #6366f1;"></i> ${chef.city || 'Location N/A'} (${(chef.distanceKm !== undefined && chef.distanceKm !== null) ? chef.distanceKm + ' km' : 'N/A'})<br>
                <i class="fa-solid fa-bolt" style="color: #10b981;"></i> ₹${chef.hourlyRate}/hr
            </div>
            <a href="/customer/chef/${chef.id}" class="chef-popup-btn">View Profile</a>
        </div>
    `;

    marker.bindPopup(popupContent);
    chefMarkers.push(marker);
}

function showLoader(show) {
    const loader = document.getElementById('loader');
    if (loader) loader.style.display = show ? 'flex' : 'none';
}
