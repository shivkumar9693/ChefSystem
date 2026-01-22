(function () {
  // Button ripple (purely UI polish; no business logic)
  document.addEventListener('click', function (e) {
    const btn = e.target && e.target.closest ? e.target.closest('.btn') : null;
    if (!btn) return;
    btn.classList.remove('rippling');
    // Force reflow
    void btn.offsetWidth;
    btn.classList.add('rippling');
  });

  // Password visibility toggles
  document.querySelectorAll('[data-toggle-password]').forEach(function (el) {
    el.addEventListener('click', function () {
      const inputId = el.getAttribute('data-toggle-password');
      const input = document.getElementById(inputId);
      if (!input) return;
      input.type = (input.type === 'password') ? 'text' : 'password';
      el.textContent = (input.type === 'password') ? 'Show' : 'Hide';
    });
  });

  // Session timeout warning (FR-ADM-AUTH-19)
  // Server injects values into <meta> tags for authenticated pages.
  const warnSecondsMeta = document.querySelector('meta[name="session-timeout-warning-seconds"]');
  const timeoutAtMeta = document.querySelector('meta[name="session-timeout-at-epoch-ms"]');

  if (warnSecondsMeta && timeoutAtMeta) {
    const warnSeconds = parseInt(warnSecondsMeta.getAttribute('content') || '60', 10);
    const timeoutAt = parseInt(timeoutAtMeta.getAttribute('content') || '0', 10);

    const backdrop = document.getElementById('sessionTimeoutBackdrop');
    const countdownEl = document.getElementById('sessionTimeoutCountdown');
    const staySignedInBtn = document.getElementById('staySignedInBtn');

    const showModal = function () {
      if (!backdrop) return;
      backdrop.classList.add('show');
    };
    const hideModal = function () {
      if (!backdrop) return;
      backdrop.classList.remove('show');
    };

    let timer = null;
    let countdownTimer = null;
    const schedule = function () {
      const now = Date.now();
      const msUntilTimeout = timeoutAt - now;
      const msUntilWarn = msUntilTimeout - (warnSeconds * 1000);
      if (msUntilWarn <= 0) {
        showModal();
        return;
      }
      timer = window.setTimeout(function () {
        showModal();
        // Countdown display to keep UI honest
        countdownTimer = window.setInterval(function () {
          const leftMs = Math.max(0, timeoutAt - Date.now());
          const leftSec = Math.ceil(leftMs / 1000);
          if (countdownEl) countdownEl.textContent = String(leftSec);
          if (leftSec <= 0) window.clearInterval(countdownTimer);
        }, 250);
      }, msUntilWarn);
    };

    if (staySignedInBtn) {
      staySignedInBtn.addEventListener('click', function () {
        // Touch a lightweight endpoint to reset inactivity clock without navigation.
        fetch('/admin/api/session/ping', { method: 'POST', headers: { 'X-Requested-With': 'fetch' } })
          .then(function () { hideModal(); })
          .catch(function () { hideModal(); });
      });
    }

    schedule();
  }
})();

