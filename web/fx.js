/* Gibson Reborn — shared FX: boot loader, reveal observer, page transitions */
(function () {
  'use strict';
  var REDUCED = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  /* ---------- Backdrop layers (scanlines + city grid) ---------- */
  if (!REDUCED && document.body.getAttribute('data-fx') !== 'boot-only') {
    var grid = document.createElement('div');
    grid.className = 'fx-gridbg';
    document.body.prepend(grid);
    var scan = document.createElement('div');
    scan.className = 'fx-scanlines';
    document.body.appendChild(scan);
  }

  /* ---------- Boot loader ---------- */
  var skipBoot = REDUCED || sessionStorage.getItem('gibson-booted') === '1';
  if (!skipBoot) {
    var boot = document.createElement('div');
    boot.id = 'fx-boot';
    boot.innerHTML =
      '<div class="boot-inner">' +
        '<div class="boot-logo">GIBSON REBORN</div>' +
        '<div class="boot-line"></div>' +
        '<div class="boot-bar"><i></i></div>' +
      '</div>';
    document.body.prepend(boot);

    var line = boot.querySelector('.boot-line');
    var bar = boot.querySelector('.boot-bar i');
    var msg = document.body.getAttribute('data-boot') ||
      'booting gibson city renderer...';
    var glyphs = '!<>-_\\/[]{}—=+*^?#';
    var frame = 0, total = 26;

    function scramble() {
      frame++;
      var done = Math.floor((frame / total) * msg.length);
      var out = '';
      for (var i = 0; i < msg.length; i++) {
        out += i < done ? msg[i]
          : glyphs[Math.floor(Math.random() * glyphs.length)];
      }
      line.textContent = out;
      bar.style.width = Math.min(100, (frame / total) * 100) + '%';
      if (frame < total) requestAnimationFrame(scramble);
      else {
        line.textContent = msg + '  OK';
        sessionStorage.setItem('gibson-booted', '1');
        setTimeout(function () { boot.classList.add('done'); }, 420);
      }
    }
    requestAnimationFrame(scramble);
  }

  /* ---------- Page fade-in ---------- */
  document.body.classList.add('fx-enter');
  requestAnimationFrame(function () {
    requestAnimationFrame(function () {
      document.body.classList.remove('fx-enter');
    });
  });

  /* ---------- Internal-link fade-out ---------- */
  document.addEventListener('click', function (e) {
    var a = e.target.closest && e.target.closest('a[href]');
    if (!a || REDUCED) return;
    var href = a.getAttribute('href');
    if (!href || href.charAt(0) === '#' || a.target === '_blank' ||
        /^(https?:|mailto:|tel:)/.test(href)) return;
    e.preventDefault();
    document.documentElement.classList.add('fx-leaving');
    setTimeout(function () { location.href = href; }, 200);
  });

  /* ---------- Scroll reveals ---------- */
  var els = document.querySelectorAll('.reveal');
  if (els.length && 'IntersectionObserver' in window && !REDUCED) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) {
        if (en.isIntersecting) {
          en.target.classList.add('visible');
          io.unobserve(en.target);
        }
      });
    }, { threshold: 0.12 });
    els.forEach(function (el) { io.observe(el); });
  } else {
    els.forEach(function (el) { el.classList.add('visible'); });
  }
})();
