document.addEventListener('DOMContentLoaded', () => {
    const calendarContainer = document.getElementById('calendar-grid');
    const monthLabel = document.getElementById('month-label');
    const statusBtns = document.querySelectorAll('.status-btn');
    const modal = document.getElementById('slot-modal');
    const closeModal = document.querySelector('.close-modal');
    const slotForm = document.getElementById('slot-form');

    let currentDate = new Date();
    let selectedDate = null;

    // CSRF Token
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    const headers = {
        'Content-Type': 'application/json'
    };
    if (csrfToken && csrfHeader) {
        headers[csrfHeader] = csrfToken;
    }

    // Initialize
    renderCalendar(currentDate);
    setupStatusToggles();

    // Event Listeners
    document.getElementById('prev-month').addEventListener('click', () => {
        currentDate.setMonth(currentDate.getMonth() - 1);
        renderCalendar(currentDate);
    });

    document.getElementById('next-month').addEventListener('click', () => {
        currentDate.setMonth(currentDate.getMonth() + 1);
        renderCalendar(currentDate);
    });

    closeModal.addEventListener('click', () => {
        modal.classList.remove('active');
    });

    window.onclick = (event) => {
        if (event.target == modal) {
            modal.classList.remove('active');
        }
    };

    slotForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const start = document.getElementById('start-time').value;
        const end = document.getElementById('end-time').value;

        if (!selectedDate) return;

        try {
            const res = await fetch('/api/chef/availability/slots', {
                method: 'POST',
                headers: headers,
                body: JSON.stringify({
                    date: selectedDate,
                    startTime: start,
                    endTime: end
                })
            });

            if (res.ok) {
                modal.classList.remove('active');
                renderCalendar(currentDate); // Refresh
            } else {
                const err = await res.json();
                alert(err.error || 'Failed to add slot');
            }
        } catch (error) {
            console.error('Error:', error);
        }
    });

    async function fetchSlots(start, end) {
        const response = await fetch(`/api/chef/availability/slots?start=${start}&end=${end}`);
        const data = await response.json();
        return Array.isArray(data) ? data : [];
    }

    async function renderCalendar(date) {
        calendarContainer.innerHTML = '';
        const year = date.getFullYear();
        const month = date.getMonth();

        monthLabel.textContent = new Intl.DateTimeFormat('en-US', { month: 'long', year: 'numeric' }).format(date);

        const firstDay = new Date(year, month, 1);
        const lastDay = new Date(year, month + 1, 0);
        const daysInMonth = lastDay.getDate();
        const startDayIndex = firstDay.getDay(); // 0 = Sunday

        // Headers
        const dayNames = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
        dayNames.forEach(name => {
            const div = document.createElement('div');
            div.className = 'day-header';
            div.textContent = name;
            calendarContainer.appendChild(div);
        });

        // Empty cells for previous month
        for (let i = 0; i < startDayIndex; i++) {
            const div = document.createElement('div');
            div.className = 'day-cell empty';
            calendarContainer.appendChild(div);
        }

        // Fetch slots for this range
        const startStr = `${year}-${String(month + 1).padStart(2, '0')}-01`;
        const endStr = `${year}-${String(month + 1).padStart(2, '0')}-${daysInMonth}`;
        const slots = await fetchSlots(startStr, endStr);

        // Days
        for (let i = 1; i <= daysInMonth; i++) {
            const d = new Date(year, month, i);
            const dateStr = `${year}-${String(month + 1).padStart(2, '0')}-${String(i).padStart(2, '0')}`;

            const cell = document.createElement('div');
            cell.className = 'day-cell';
            cell.dataset.date = dateStr;

            const label = document.createElement('div');
            label.className = 'date-label';
            label.textContent = i;
            cell.appendChild(label);

            // Add slots
            const daySlots = slots.filter(s => s.date === dateStr);
            daySlots.sort((a, b) => a.startTime.localeCompare(b.startTime));

            daySlots.forEach(slot => {
                const slotDiv = document.createElement('div');
                slotDiv.className = `time-slot ${slot.booked ? 'booked' : ''}`;
                slotDiv.innerHTML = `
                    ${slot.startTime.substring(0, 5)} - ${slot.endTime.substring(0, 5)}
                    ${slot.booked ? '(Booked)' : ''}
                    ${!slot.booked ? '<span class="delete-btn">x</span>' : ''}
                `;

                if (!slot.booked) {
                    slotDiv.querySelector('.delete-btn').addEventListener('click', (e) => {
                        e.stopPropagation();
                        deleteSlot(slot.id);
                    });
                }
                cell.appendChild(slotDiv);
            });

            // Click to add
            cell.addEventListener('click', (e) => {
                if (e.target === cell || e.target === label) {
                    selectedDate = dateStr;
                    document.getElementById('modal-date-display').textContent = dateStr;
                    modal.classList.add('active');
                }
            });

            calendarContainer.appendChild(cell);
        }
    }

    async function deleteSlot(id) {
        if (!confirm('Remove this available slot?')) return;

        const res = await fetch(`/api/chef/availability/slots/${id}`, {
            method: 'DELETE',
            headers: headers
        });

        if (res.ok) {
            renderCalendar(currentDate);
        } else {
            alert('Failed to delete');
        }
    }

    function setupStatusToggles() {
        statusBtns.forEach(btn => {
            btn.addEventListener('click', async () => {
                const newStatus = btn.dataset.status;

                // Visual feedback immediately (optimistic UI)
                const previousActive = document.querySelector('.status-btn.active');
                if (previousActive) previousActive.classList.remove('active');
                btn.classList.add('active');

                try {
                    const res = await fetch('/api/chef/availability/status', {
                        method: 'POST',
                        headers: headers,
                        body: JSON.stringify({ status: newStatus })
                    });

                    if (!res.ok) {
                        throw new Error('Failed to update status');
                    }
                    // Success - functionality achieved
                } catch (err) {
                    console.error(err);
                    alert('Error updating status. Please try again.');
                    // Revert UI
                    btn.classList.remove('active');
                    if (previousActive) previousActive.classList.add('active');
                }
            });
        });
    }

    // Add tooltip behavior for calendar
    calendarContainer.addEventListener('mouseover', (e) => {
        if (e.target.classList.contains('day-cell') && !e.target.classList.contains('empty')) {
            e.target.title = "Click to add availability slot";
        }
    });
});
