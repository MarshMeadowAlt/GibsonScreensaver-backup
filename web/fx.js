/* Gibson Reborn — shared FX: boot loader, reveal observer, page transitions */
(function () {
  'use strict';
  var REDUCED = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  /* ---------- Console easter egg ---------- */
  try {
    console.log(
      '%c  ▄▄ ▄▄ ▄▄  GIBSON REBORN  ▄▄ ▄▄ ▄▄ ',
      'color:#59f3ff;font-family:monospace;font-size:14px;text-shadow:0 0 8px #59f3ff;'
    );
    console.log(
      '%chack the planet.\n' +
      'the screensaver listens — try typing: davinci · hacktheplanet · zerocool · crashoverride\n' +
      'or the konami code, here or over there: ↑↑↓↓←→←→BA',
      'color:#2e7a8c;font-family:monospace;font-size:11px;'
    );
  } catch (_) {}

  /* ---------- Konami code → party mode on the live screensaver ---------- */
  /* (the screensaver page has its own handler — skip there) */
  if (!document.getElementById('gl')) {
    var KONAMI = ['ArrowUp','ArrowUp','ArrowDown','ArrowDown','ArrowLeft','ArrowRight','ArrowLeft','ArrowRight','KeyB','KeyA'];
    var kPos = 0;
    document.addEventListener('keydown', function (e) {
      kPos = e.code === KONAMI[kPos] ? kPos + 1 : (e.code === KONAMI[0] ? 1 : 0);
      if (kPos === KONAMI.length) {
        kPos = 0;
        var ov = document.createElement('div');
        ov.style.cssText = 'position:fixed;inset:0;z-index:9998;display:flex;align-items:center;justify-content:center;' +
          'background:#04090e;color:#59f3ff;font:700 clamp(1.2rem,5vw,2.4rem) Consolas,monospace;letter-spacing:.3em;' +
          'text-shadow:0 0 30px #59f3ff;';
        ov.textContent = 'H A C K   T H E   P L A N E T';
        document.body.appendChild(ov);
        setTimeout(function () { location.href = '/screensaver.html#party'; }, 1400);
      }
    });
  }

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

  /* ---------- Nav burger menu (every page) ---------- */
  var navLinks = document.querySelector('nav .nav-links');
  if (navLinks) {
    var burger = document.createElement('button');
    burger.className = 'nav-burger';
    burger.setAttribute('aria-label', 'menu');
    burger.textContent = '☰';
    navLinks.parentNode.insertBefore(burger, navLinks);
    burger.addEventListener('click', function (e) {
      e.stopPropagation();
      navLinks.classList.toggle('open');
    });
    navLinks.addEventListener('click', function () {
      navLinks.classList.remove('open');
    });
    document.addEventListener('click', function (e) {
      if (!navLinks.contains(e.target) && e.target !== burger)
        navLinks.classList.remove('open');
    });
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
