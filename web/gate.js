/* Gibson Reborn — site gate, external-link confirm, and soft protections.
   Included on every page. The verification page itself sets data-gate="1"
   on <body> so it isn't redirected to itself. */
(function () {
  'use strict';
  var KEY = 'gibson-verified';

  /* ---------- Verification enforcement ---------- */
  var verified = false;
  try { verified = sessionStorage.getItem(KEY) === '1'; } catch (_) {}
  var isGatePage = document.body && document.body.getAttribute('data-gate') === '1';
  if (!verified && !isGatePage) {
    location.replace('/');
    return;
  }

  /* ---------- External link confirmation ---------- */
  var modal = null;
  function confirmExternal(url) {
    if (modal) return;
    var host = url.hostname;
    modal = document.createElement('div');
    modal.style.cssText =
      'position:fixed;inset:0;z-index:9997;display:flex;align-items:center;justify-content:center;' +
      'background:rgba(4,9,14,.82);backdrop-filter:blur(6px);';
    modal.innerHTML =
      '<div style="width:min(420px,88vw);background:#0a222c;border:1px solid #12333f;border-radius:14px;' +
        'padding:26px 26px 20px;font-family:Consolas,monospace;color:#d8faff;text-align:center;">' +
        '<div style="color:#59f3ff;font-size:.95rem;letter-spacing:.2em;">LEAVING THE CITY</div>' +
        '<div style="margin-top:12px;font-size:.85rem;color:#7fb3c4;">This link opens an external site:</div>' +
        '<div style="margin-top:6px;font-size:.9rem;color:#59f3ff;word-break:break-all;">' + host + '</div>' +
        '<div style="margin-top:20px;display:flex;gap:10px;justify-content:center;">' +
          '<button id="gx-go" style="background:linear-gradient(135deg,#59f3ff,#1aa7bb);color:#02161c;border:none;' +
            'border-radius:9px;padding:10px 22px;font:700 .82rem Consolas,monospace;letter-spacing:.1em;cursor:pointer;">OPEN</button>' +
          '<button id="gx-stay" style="background:none;border:1px solid #12333f;color:#7fb3c4;' +
            'border-radius:9px;padding:10px 22px;font:.82rem Consolas,monospace;cursor:pointer;">STAY</button>' +
        '</div></div>';
    document.body.appendChild(modal);
    modal.querySelector('#gx-go').onclick = function () {
      window.open(url.href, '_blank', 'noopener');
      modal.remove(); modal = null;
    };
    modal.querySelector('#gx-stay').onclick = function () { modal.remove(); modal = null; };
    modal.addEventListener('click', function (e) {
      if (e.target === modal) { modal.remove(); modal = null; }
    });
  }
  document.addEventListener('click', function (e) {
    var a = e.target.closest && e.target.closest('a[href]');
    if (!a) return;
    var href = a.getAttribute('href');
    if (!/^https?:/i.test(href)) return;
    try {
      var u = new URL(href, location.href);
      if (u.hostname === location.hostname) return;
      e.preventDefault();
      e.stopPropagation();
      confirmExternal(u);
    } catch (_) {}
  }, true);

  /* ---------- Soft protections ---------- */
  var style = document.createElement('style');
  style.textContent =
    'body { -webkit-user-select: none; user-select: none; }' +
    'input, textarea, [contenteditable] { -webkit-user-select: text; user-select: text; }';
  document.head.appendChild(style);

  function deny(msg) {
    var t = document.createElement('div');
    t.style.cssText =
      'position:fixed;bottom:22px;left:50%;transform:translateX(-50%);z-index:9996;' +
      'background:rgba(6,16,24,.92);border:1px solid #12333f;color:#59f3ff;' +
      'font:600 .8rem Consolas,monospace;letter-spacing:.15em;padding:9px 20px;border-radius:8px;';
    t.textContent = msg;
    document.body.appendChild(t);
    setTimeout(function () { t.remove(); }, 1800);
  }

  document.addEventListener('contextmenu', function (e) {
    e.preventDefault();
    deny('INSPECTION LOCKED');
  });
  document.addEventListener('copy', function (e) {
    e.preventDefault();
    deny('COPY BLOCKED');
  });
  document.addEventListener('keydown', function (e) {
    var k = e.key, c = e.ctrlKey || e.metaKey, s = e.shiftKey;
    if (k === 'F12' ||
        (c && s && ['I', 'J', 'C', 'K'].includes(k.toUpperCase())) ||
        (c && ['U', 'S', 'P'].includes(k.toUpperCase()))) {
      e.preventDefault();
      deny('INSPECTION LOCKED');
    }
  });

  /* ---------- Verification helper (used by index) ---------- */
  window.gibsonVerify = function () {
    try { sessionStorage.setItem(KEY, '1'); } catch (_) {}
  };
})();
