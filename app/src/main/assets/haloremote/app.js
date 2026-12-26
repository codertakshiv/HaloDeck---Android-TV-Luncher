(() => {
  const qs = new URLSearchParams(window.location.search);
  const pairTokenFromUrl = qs.get('pair');

  let sessionToken = localStorage.getItem('halo_session_token') || '';
  let clientId = localStorage.getItem('halo_client_id') || '';
  if (!clientId) {
    clientId = (crypto && crypto.randomUUID)
      ? crypto.randomUUID()
      : ('cid_' + Math.random().toString(36).slice(2) + Date.now().toString(36));
    localStorage.setItem('halo_client_id', clientId);
  }
  let currentTvName = localStorage.getItem('halo_tv_name') || 'HaloDeck TV';
  let hapticsEnabled = localStorage.getItem('halo_haptics') !== 'false';
  let remoteAppearance = localStorage.getItem('halo_appearance') || 'follow';
  let ws = null;
  let reconnectDelay = 1000;
  let reconnectTimer = null;
  let pingTimer = null;
  let pongTimeoutTimer = null;
  let pairingInFlight = false;
  let latestState = { apps: [] };
  let currentFilter = 'ALL';

  const activeHoldCleanups = new Set();

  function defaultPhoneName() {
    const ua = navigator.userAgent || '';
    if (/iphone|ipad|ipod/i.test(ua)) return 'iPhone';
    if (/android/i.test(ua)) return 'Android phone';
    return 'Smartphone';
  }

  function vibrate() {
    if (hapticsEnabled && navigator.vibrate) navigator.vibrate(12);
  }

  function clearAllHolds() {
    activeHoldCleanups.forEach((fn) => fn());
  }

  function setStatus(stateText, dotClass) {
    document.getElementById('statusText').textContent = stateText;
    const dot = document.getElementById('statusDot');
    dot.className = 'dot ' + (dotClass || '');
  }

  function showPairing(token) {
    document.getElementById('pairView').classList.remove('hidden');
    if (token) document.getElementById('pairTokenInput').value = token;
    setStatus('Pairing Required', 'warn');
  }

  async function requestPairing() {
    if (pairingInFlight) return;
    const token = document.getElementById('pairTokenInput').value.trim();
    const deviceName = document.getElementById('deviceNameInput').value.trim() || defaultPhoneName();
    if (!token) {
      document.getElementById('pairMessage').textContent = 'Please enter or scan a pairing token.';
      return;
    }

    const submitBtn = document.getElementById('pairSubmitBtn');
    const msgEl = document.getElementById('pairMessage');
    pairingInFlight = true;
    submitBtn.disabled = true;
    msgEl.textContent = 'Sending request... Check your TV screen and select Allow.';

    try {
      const res = await fetch('/api/pair/request', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ token, deviceName, clientId }),
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        msgEl.textContent = data.error || 'Pairing failed. Scan a fresh QR code on the TV.';
        pairingInFlight = false;
        submitBtn.disabled = false;
        return;
      }

      const reqId = data.requestId;
      const startedAt = Date.now();
      const poll = setInterval(async () => {
        if (Date.now() - startedAt > 60000) {
          clearInterval(poll);
          pairingInFlight = false;
          submitBtn.disabled = false;
          msgEl.textContent = 'Pairing request timed out after 60 s. Please try again.';
          return;
        }
        try {
          const r = await fetch('/api/pair/status?requestId=' + encodeURIComponent(reqId));
          const st = await r.json().catch(() => ({}));
          if (st.state === 'APPROVED' && st.sessionToken) {
            clearInterval(poll);
            pairingInFlight = false;
            submitBtn.disabled = false;
            sessionToken = st.sessionToken;
            currentTvName = st.tvName || 'HaloDeck TV';
            localStorage.setItem('halo_session_token', sessionToken);
            localStorage.setItem('halo_tv_name', currentTvName);
            saveTvEntry(window.location.origin, currentTvName);
            document.getElementById('pairView').classList.add('hidden');
            showInstallGuide();
            window.history.replaceState({}, '', '/');
            connectWebSocket();
          } else if (st.state === 'DENIED' || st.state === 'EXPIRED') {
            clearInterval(poll);
            pairingInFlight = false;
            submitBtn.disabled = false;
            msgEl.textContent = 'Pairing was denied or expired on the TV.';
          }
        } catch (_) {}
      }, 1000);
    } catch (_) {
      pairingInFlight = false;
      submitBtn.disabled = false;
      msgEl.textContent = 'Network error reaching TV. Check Wi-Fi and try again.';
    }
  }

  function showInstallGuide() {
    const banner = document.getElementById('installBanner');
    banner.classList.remove('hidden');
    const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
    document.getElementById('installHint').textContent = isIos
      ? 'On iPhone/iPad: tap Safari Share → Add to Home Screen.'
      : 'In Chrome: tap ⋮ menu → Add to Home screen.';
  }

  document.getElementById('installBtn').addEventListener('click', () => {
    document.getElementById('installBanner').classList.add('hidden');
  });

  function stopHeartbeat() {
    if (pingTimer) { clearInterval(pingTimer); pingTimer = null; }
    if (pongTimeoutTimer) { clearTimeout(pongTimeoutTimer); pongTimeoutTimer = null; }
  }

  function startHeartbeat() {
    stopHeartbeat();
    pingTimer = setInterval(() => {
      if (!ws || ws.readyState !== WebSocket.OPEN) return;
      try {
        ws.send(JSON.stringify({ cmd: 'PING', ts: Date.now() }));
        if (pongTimeoutTimer) clearTimeout(pongTimeoutTimer);
        pongTimeoutTimer = setTimeout(() => {
          if (ws) {
            try { ws.close(); } catch (_) {}
          }
        }, 5000);
      } catch (_) {}
    }, 15000);
  }

  function connectWebSocket() {
    if (reconnectTimer) {
      clearTimeout(reconnectTimer);
      reconnectTimer = null;
    }
    if (!sessionToken) {
      showPairing(pairTokenFromUrl);
      return;
    }
    if (ws && (ws.readyState === WebSocket.OPEN || ws.readyState === WebSocket.CONNECTING)) {
      return;
    }
    setStatus('Connecting...', 'warn');
    const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    ws = new WebSocket(`${proto}//${window.location.host}/ws?token=${encodeURIComponent(sessionToken)}`);

    ws.onopen = () => {
      reconnectDelay = 1000;
      setStatus('Connected', 'online');
      document.getElementById('tvNameLabel').textContent = currentTvName;
      document.getElementById('pairView').classList.add('hidden');
      if (pairTokenFromUrl) window.history.replaceState({}, '', '/');
      startHeartbeat();
    };

    ws.onmessage = (evt) => {
      try {
        const msg = JSON.parse(evt.data);
        if (msg.type === 'PONG') {
          if (pongTimeoutTimer) { clearTimeout(pongTimeoutTimer); pongTimeoutTimer = null; }
          return;
        }
        if ((msg.type === 'STATE_SYNC' || msg.type === 'STATE_DELTA') && msg.data) {
          const prevApps = latestState.apps || [];
          latestState = { ...latestState, ...msg.data };
          if (!msg.data.apps) latestState.apps = prevApps;
          renderState(latestState, !!msg.data.apps);
        }
      } catch (_) {}
    };

    ws.onclose = (evt) => {
      stopHeartbeat();
      clearAllHolds();
      ws = null;
      if (evt.code === 1008) {
        localStorage.removeItem('halo_session_token');
        sessionToken = '';
        showPairing(pairTokenFromUrl);
        return;
      }
      setStatus('Reconnecting...', 'err');
      reconnectTimer = setTimeout(connectWebSocket, reconnectDelay);
      reconnectDelay = Math.min(reconnectDelay * 2, 15000);
    };
  }

  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible' && sessionToken) {
      if (!ws || ws.readyState !== WebSocket.OPEN) {
        reconnectDelay = 1000;
        connectWebSocket();
      }
    }
  });

  // Never queue commands while disconnected
  function sendCmd(cmd, extra = {}) {
    if (!ws || ws.readyState !== WebSocket.OPEN) return false;
    vibrate();
    ws.send(JSON.stringify({ cmd, ...extra }));
    return true;
  }

  // Send single-tap commands on touch-down (pointerdown)
  document.querySelectorAll('[data-cmd]').forEach((btn) => {
    btn.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      sendCmd(btn.dataset.cmd);
    });
  });

  // Hold-to-repeat D-pad: touch-down immediately, 400ms delay, then every 80ms
  document.querySelectorAll('[data-hold-cmd]').forEach((btn) => {
    let delayTimer = null;
    let repeatTimer = null;
    const cmd = btn.dataset.holdCmd;

    const stop = () => {
      if (delayTimer) { clearTimeout(delayTimer); delayTimer = null; }
      if (repeatTimer) { clearInterval(repeatTimer); repeatTimer = null; }
      activeHoldCleanups.delete(stop);
    };

    const start = (e) => {
      e.preventDefault();
      stop();
      if (!sendCmd(cmd)) return;
      activeHoldCleanups.add(stop);
      delayTimer = setTimeout(() => {
        repeatTimer = setInterval(() => {
          if (!sendCmd(cmd)) stop();
        }, 80);
      }, 400);
    };

    btn.addEventListener('pointerdown', start);
    btn.addEventListener('pointerup', stop);
    btn.addEventListener('pointerleave', stop);
    btn.addEventListener('pointercancel', stop);
  });

  // Phone Keyboard sync (150ms debounce; Submit cancels debounce and sends exact text)
  const kbInput = document.getElementById('remoteKeyboardInput');
  let kbDebounceTimer = null;

  kbInput.addEventListener('input', () => {
    if (kbDebounceTimer) clearTimeout(kbDebounceTimer);
    const exactText = kbInput.value;
    kbDebounceTimer = setTimeout(() => {
      sendCmd('TEXT_INPUT', { text: exactText });
    }, 150);
  });

  document.getElementById('remoteSubmitTextBtn').addEventListener('click', () => {
    if (kbDebounceTimer) {
      clearTimeout(kbDebounceTimer);
      kbDebounceTimer = null;
    }
    sendCmd('TEXT_SUBMIT', { text: kbInput.value });
  });

  document.getElementById('remoteClearTextBtn').addEventListener('click', () => {
    if (kbDebounceTimer) {
      clearTimeout(kbDebounceTimer);
      kbDebounceTimer = null;
    }
    kbInput.value = '';
    sendCmd('TEXT_INPUT', { text: '' });
  });

  // Bottom Navigation (Remote, Apps, Keyboard, Settings)
  document.body.classList.add('remote-active');
  document.querySelectorAll('.nav-item').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.nav-item').forEach((b) => b.classList.remove('active'));
      document.querySelectorAll('.tab-panel').forEach((p) => p.classList.add('hidden'));
      btn.classList.add('active');
      const tab = btn.dataset.tab;
      document.getElementById('tab-' + tab).classList.remove('hidden');
      document.body.classList.toggle('remote-active', tab === 'remote');
    });
  });

  function renderState(s, appsChanged) {
    applyAppearance(s.activeThemeId, s.isLightTheme);
    if (appsChanged) renderApps(s.apps || []);
    renderCustomize(s);
    renderSavedTvs();
  }

  function applyAppearance(activeThemeId, tvIsLight) {
    let useSmoked = activeThemeId === 'smoked_glass' || (!activeThemeId && !tvIsLight);
    if (remoteAppearance === 'light') useSmoked = false;
    else if (remoteAppearance === 'dark') useSmoked = true;

    document.body.classList.toggle('smoked-glass', !!useSmoked);
    const meta = document.getElementById('metaThemeColor');
    if (meta) meta.setAttribute('content', useSmoked ? '#0B0B0F' : '#E8EEFC');
    document.getElementById('remoteThemeBtn').textContent = 'Theme: ' + remoteAppearance;
  }

  // Apps tab
  document.getElementById('appSearchInput').addEventListener('input', () => {
    renderApps(latestState.apps || []);
  });
  document.querySelectorAll('#appFilterChips .chip').forEach((ch) => {
    ch.addEventListener('click', () => {
      document.querySelectorAll('#appFilterChips .chip').forEach((c) => c.classList.remove('active'));
      ch.classList.add('active');
      currentFilter = ch.dataset.filter;
      renderApps(latestState.apps || []);
    });
  });

  function openAppActionSheet(app) {
    const existing = document.getElementById('appActionSheet');
    if (existing) existing.remove();
    const sheet = document.createElement('div');
    sheet.id = 'appActionSheet';
    sheet.className = 'app-sheet-backdrop';
    sheet.innerHTML = `
      <div class="app-sheet">
        <strong style="font-size:17px">${escapeHtml(app.label)}</strong>
        <button class="btn primary" id="sheetOpenBtn">Open App</button>
        <button class="btn" id="sheetPinBtn">${app.pinned ? '★ Remove Favorite' : '☆ Add to Favorites'}</button>
        <button class="btn" id="sheetHideBtn">${app.hidden ? 'Unhide App' : 'Hide App'}</button>
        <button class="btn" id="sheetCancelBtn">Cancel</button>
      </div>
    `;
    document.body.appendChild(sheet);
    sheet.addEventListener('click', (e) => { if (e.target === sheet) sheet.remove(); });
    document.getElementById('sheetCancelBtn').addEventListener('click', () => sheet.remove());
    document.getElementById('sheetOpenBtn').addEventListener('click', () => {
      sendCmd('LAUNCH_APP', { packageName: app.packageName });
      sheet.remove();
    });
    document.getElementById('sheetPinBtn').addEventListener('click', () => {
      sendCmd('TOGGLE_PIN', { packageName: app.packageName });
      sheet.remove();
    });
    document.getElementById('sheetHideBtn').addEventListener('click', () => {
      sendCmd('TOGGLE_HIDE', { packageName: app.packageName });
      sheet.remove();
    });
  }

  function renderApps(apps) {
    const q = (document.getElementById('appSearchInput').value || '').toLowerCase();
    const list = apps.filter((a) => {
      if (q && !a.label.toLowerCase().includes(q) && !a.packageName.toLowerCase().includes(q)) return false;
      if (currentFilter === 'FAV') return a.pinned && !a.hidden;
      if (currentFilter === 'TV') return a.isTvApp && !a.hidden;
      if (currentFilter === 'OTHER') return !a.isTvApp && !a.hidden;
      if (currentFilter === 'HIDDEN') return a.hidden;
      return !a.hidden;
    });

    const box = document.getElementById('appsContainer');
    box.innerHTML = '';
    if (!list.length) {
      box.innerHTML = '<div class="glass-card muted">No matching apps.</div>';
      return;
    }

    const grid = document.createElement('div');
    grid.className = 'apps-grid';

    list.forEach((app) => {
      const tile = document.createElement('div');
      tile.className = 'app-tile';
      tile.innerHTML = `
        <img src="/api/app-icon?pkg=${encodeURIComponent(app.packageName)}&token=${encodeURIComponent(sessionToken)}" alt="" loading="lazy" />
        <div class="app-name">${app.pinned ? '★ ' : ''}${escapeHtml(app.label)}</div>
      `;

      let pressTimer = null;
      let longPressed = false;
      const clearPress = () => { if (pressTimer) { clearTimeout(pressTimer); pressTimer = null; } };

      tile.addEventListener('pointerdown', () => {
        longPressed = false;
        clearPress();
        pressTimer = setTimeout(() => {
          longPressed = true;
          vibrate();
          openAppActionSheet(app);
        }, 480);
      });
      tile.addEventListener('pointerup', () => {
        clearPress();
        if (!longPressed) sendCmd('LAUNCH_APP', { packageName: app.packageName });
      });
      tile.addEventListener('pointercancel', clearPress);
      tile.addEventListener('pointerleave', clearPress);
      tile.addEventListener('contextmenu', (e) => {
        e.preventDefault();
        openAppActionSheet(app);
      });

      grid.appendChild(tile);
    });

    box.appendChild(grid);
  }

  function renderCustomize(s) {
    const tBox = document.getElementById('themeChips');
    tBox.innerHTML = '';
    (s.themes || []).forEach((t) => {
      const b = document.createElement('button');
      b.className = 'chip' + (t.id === s.activeThemeId ? ' active' : '');
      b.textContent = t.name;
      b.addEventListener('click', () => sendCmd('SET_THEME', { id: t.id }));
      tBox.appendChild(b);
    });

    const wBox = document.getElementById('wallpaperChips');
    wBox.innerHTML = '';
    (s.wallpapers || []).forEach((w) => {
      const b = document.createElement('button');
      b.className = 'chip' + (w.id === s.activeWallpaperId ? ' active' : '');
      b.textContent = w.name;
      b.addEventListener('click', () => sendCmd('SET_WALLPAPER', { id: w.id }));
      wBox.appendChild(b);
    });

    document.getElementById('toggleCardStyleBtn').textContent = 'Card Style: ' + (s.appCardStyle || '--');
    document.getElementById('cycleNavModeBtn').textContent = 'Nav Speed: ' + (s.navMode || '--');

    const sp = s.speedTest || {};
    document.getElementById('speedSummaryText').textContent =
      `Speed (${sp.phase || 'IDLE'}): ↓ ${sp.downloadMbps || '0.0'} Mbps • ↑ ${sp.uploadMbps || '0.0'} Mbps • ${sp.latencyMs || 0} ms`;
  }

  document.getElementById('toggleCardStyleBtn').addEventListener('click', () => sendCmd('TOGGLE_CARD_STYLE'));
  document.getElementById('cycleNavModeBtn').addEventListener('click', () => sendCmd('CYCLE_NAV_MODE'));
  document.getElementById('resetAppearanceBtn').addEventListener('click', () => sendCmd('RESET_APPEARANCE'));
  document.getElementById('runSpeedTestBtn').addEventListener('click', () => sendCmd('START_SPEEDTEST'));

  // Wallpaper Upload
  let selectedUploadFile = null;
  document.getElementById('wpFileInput').addEventListener('change', (e) => {
    const file = e.target.files[0];
    if (!file) return;
    if (file.size > 10 * 1024 * 1024) {
      document.getElementById('wpUploadProgress').textContent = 'File exceeds 10 MB limit.';
      return;
    }
    selectedUploadFile = file;
    const reader = new FileReader();
    reader.onload = () => {
      const img = document.getElementById('wpPreviewImg');
      img.src = reader.result;
      img.classList.remove('hidden');
      document.getElementById('wpUploadBtn').classList.remove('hidden');
      document.getElementById('wpCancelBtn').classList.remove('hidden');
      document.getElementById('wpUploadProgress').textContent = `Ready: ${file.name} (${(file.size / 1024).toFixed(0)} KB)`;
    };
    reader.readAsDataURL(file);
  });

  document.getElementById('wpCancelBtn').addEventListener('click', () => {
    selectedUploadFile = null;
    document.getElementById('wpPreviewImg').classList.add('hidden');
    document.getElementById('wpUploadBtn').classList.add('hidden');
    document.getElementById('wpCancelBtn').classList.add('hidden');
    document.getElementById('wpUploadProgress').textContent = '';
  });

  document.getElementById('wpUploadBtn').addEventListener('click', async () => {
    if (!selectedUploadFile || !sessionToken) return;
    document.getElementById('wpUploadProgress').textContent = 'Uploading to TV...';
    const res = await fetch('/api/upload-wallpaper?apply=true', {
      method: 'POST',
      headers: { 'Authorization': 'Bearer ' + sessionToken },
      body: selectedUploadFile,
    });
    const out = await res.json().catch(() => ({}));
    document.getElementById('wpUploadProgress').textContent = res.ok
      ? 'Wallpaper applied on TV!'
      : (out.error || 'Upload failed.');
  });

  // Saved TVs & Preferences
  function loadSavedTvs() {
    try { return JSON.parse(localStorage.getItem('halo_saved_tvs') || '[]'); } catch (_) { return []; }
  }
  function saveTvEntry(url, name) {
    const list = loadSavedTvs().filter((t) => t.url !== url);
    list.unshift({ url, name });
    localStorage.setItem('halo_saved_tvs', JSON.stringify(list.slice(0, 6)));
  }

  function renderSavedTvs() {
    const box = document.getElementById('savedTvsList');
    const list = loadSavedTvs();
    box.innerHTML = '';
    if (!list.length) {
      box.innerHTML = '<div class="muted">No saved televisions yet.</div>';
      return;
    }
    list.forEach((tv) => {
      const row = document.createElement('div');
      row.className = 'app-item';
      row.innerHTML = `
        <div>
          <div class="app-name">${escapeHtml(tv.name)}</div>
          <div class="muted">${escapeHtml(tv.url)}</div>
        </div>
        <div style="display:flex;gap:6px">
          <button class="chip active" data-open-tv="${escapeHtml(tv.url)}">Open</button>
          <button class="chip" data-del-tv="${escapeHtml(tv.url)}">Remove</button>
        </div>
      `;
      box.appendChild(row);
    });
    box.querySelectorAll('[data-open-tv]').forEach((b) => {
      b.addEventListener('click', () => {
        window.location.href = b.dataset.openTv;
      });
    });
    box.querySelectorAll('[data-del-tv]').forEach((b) => {
      b.addEventListener('click', () => {
        const filtered = loadSavedTvs().filter((x) => x.url !== b.dataset.delTv);
        localStorage.setItem('halo_saved_tvs', JSON.stringify(filtered));
        renderSavedTvs();
      });
    });
  }

  document.getElementById('hapticToggleBtn').addEventListener('click', () => {
    hapticsEnabled = !hapticsEnabled;
    localStorage.setItem('halo_haptics', String(hapticsEnabled));
    document.getElementById('hapticToggleBtn').textContent = 'Haptics: ' + (hapticsEnabled ? 'ON' : 'OFF');
  });
  document.getElementById('hapticToggleBtn').textContent = 'Haptics: ' + (hapticsEnabled ? 'ON' : 'OFF');

  document.getElementById('remoteThemeBtn').addEventListener('click', () => {
    const order = ['follow', 'light', 'dark'];
    remoteAppearance = order[(order.indexOf(remoteAppearance) + 1) % order.length];
    localStorage.setItem('halo_appearance', remoteAppearance);
    applyAppearance(latestState.activeThemeId, latestState.isLightTheme);
  });

  document.getElementById('pairNewTvBtn').addEventListener('click', () => {
    localStorage.removeItem('halo_session_token');
    sessionToken = '';
    showPairing('');
  });

  document.getElementById('pairSubmitBtn').addEventListener('click', requestPairing);

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  // Try saved sessionToken first even when ?pair= is in URL; only pair if rejected
  if (sessionToken) {
    connectWebSocket();
  } else {
    showPairing(pairTokenFromUrl);
  }
})();
