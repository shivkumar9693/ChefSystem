// Minimal Chart.js initializations
document.addEventListener('DOMContentLoaded', function () {

    // Check if charts are present
    const trendCtx = document.getElementById('trendChart');
    const cuisineCtx = document.getElementById('cuisineChart');

    if (trendCtx) {
        new Chart(trendCtx, {
            type: 'line',
            data: {
                labels: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
                datasets: [{
                    label: 'Bookings',
                    data: [12, 19, 3, 5, 2, 3, 9], // Mock data for valid render
                    borderColor: '#6366f1',
                    tension: 0.4,
                    fill: true,
                    backgroundColor: 'rgba(99, 102, 241, 0.1)'
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { display: false }
                }
            }
        });
    }

    if (cuisineCtx && window.dashboardData) {
        new Chart(cuisineCtx, {
            type: 'doughnut',
            data: {
                labels: window.dashboardData.cuisineLabels,
                datasets: [{
                    data: window.dashboardData.cuisineValues,
                    backgroundColor: [
                        '#6366f1', '#ec4899', '#8b5cf6', '#14b8a6', '#f59e0b'
                    ]
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false
            }
        });
    }

    // Ripple Effect for buttons
    document.querySelectorAll('.btn').forEach(button => {
        button.addEventListener('click', function (e) {
            let x = e.clientX - e.target.offsetLeft;
            let y = e.clientY - e.target.offsetTop;

            let ripples = document.createElement('span');
            ripples.style.left = x + 'px';
            ripples.style.top = y + 'px';
            this.appendChild(ripples);

            setTimeout(() => {
                ripples.remove()
            }, 1000);
        });
    });
});
