(() => {
  const qs = new URLSearchParams(window.location.search);
  const pairTokenFromUrl = qs.get('pair');

  let sessionToken = localStorage.getItem('halo_session_token') || '';
  let currentTvName = localStorage.getItem('halo_tv_name') || 'HaloDeck TV';
  let hapticsEnabled = localStorage.getItem('halo_haptics') !== 'false';
  let remoteAppearance = localStorage.getItem('halo_appearance') || 'follow';
  let ws = null;
  let reconnectDelay = 1000;
  let latestState = null;
  let currentFilter = 'ALL';
  let deferredInstallPrompt = null;

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  }

  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    document.getElementById('installBanner').classList.remove('hidden');
  });

  function vibrate() {
    if (hapticsEnabled && navigator.vibrate) navigator.vibrate(14);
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
    const token = document.getElementById('pairTokenInput').value.trim();
    const deviceName = document.getElementById('deviceNameInput').value.trim() || navigator.platform || 'Smartphone';
    if (!token) return;
    document.getElementById('pairMessage').textContent = 'Sending request... Check your TV screen and select Allow.';

    const res = await fetch('/api/pair/request', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token, deviceName }),
    });
    const data = await res.json();
    if (!res.ok) {
      document.getElementById('pairMessage').textContent = data.error || 'Pairing failed.';
      return;
    }

    const reqId = data.requestId;
    const poll = setInterval(async () => {
      try {
        const r = await fetch('/api/pair/status?requestId=' + encodeURIComponent(reqId));
        const st = await r.json();
        if (st.state === 'APPROVED' && st.sessionToken) {
          clearInterval(poll);
          sessionToken = st.sessionToken;
          currentTvName = st.tvName || 'HaloDeck TV';
          localStorage.setItem('halo_session_token', sessionToken);
          localStorage.setItem('halo_tv_name', currentTvName);
          saveTvEntry(window.location.origin, currentTvName, sessionToken);
          document.getElementById('pairView').classList.add('hidden');
          showInstallGuide();
          window.history.replaceState({}, '', '/');
          connectWebSocket();
        } else if (st.state === 'DENIED' || st.state === 'EXPIRED') {
          clearInterval(poll);
          document.getElementById('pairMessage').textContent = 'Pairing was denied or expired on the TV.';
        }
      } catch (_) {}
    }, 1000);
  }

  function showInstallGuide() {
    const banner = document.getElementById('installBanner');
    banner.classList.remove('hidden');
    const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
    if (isIos) {
      document.getElementById('installHint').textContent = 'On iPhone/iPad: tap Safari Share button → Add to Home Screen.';
    } else if (!deferredInstallPrompt) {
      document.getElementById('installHint').textContent = 'Use browser menu → Add to Home Screen / Bookmark for quick access.';
    }
  }

  document.getElementById('installBtn').addEventListener('click', async () => {
    if (deferredInstallPrompt) {
      deferredInstallPrompt.prompt();
      await deferredInstallPrompt.userChoice;
      deferredInstallPrompt = null;
      document.getElementById('installBanner').classList.add('hidden');
    } else {
      alert('Open your browser menu (⋮ or Share) and choose "Add to Home Screen" or "Bookmark".');
    }
  });

  function connectWebSocket() {
    if (!sessionToken) {
      showPairing(pairTokenFromUrl);
      return;
    }
    setStatus('Connecting...', 'warn');
    const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    ws = new WebSocket(`${proto}//${window.location.host}/ws?token=${encodeURIComponent(sessionToken)}`);

    ws.onopen = () => {
      reconnectDelay = 1000;
      setStatus('Connected', 'online');
      document.getElementById('tvNameLabel').textContent = currentTvName;
    };

    ws.onmessage = (evt) => {
      try {
        const msg = JSON.parse(evt.data);
        if (msg.type === 'STATE_SYNC' && msg.data) {
          latestState = msg.data;
          renderState(latestState);
        }
      } catch (_) {}
    };

    ws.onclose = (evt) => {
      if (evt.code === 1008) {
        localStorage.removeItem('halo_session_token');
        sessionToken = '';
        showPairing(pairTokenFromUrl);
        return;
      }
      setStatus('Reconnecting...', 'err');
      setTimeout(connectWebSocket, reconnectDelay);
      reconnectDelay = Math.min(reconnectDelay * 2, 15000);
    };
  }

  function sendCmd(cmd, extra = {}) {
    if (!ws || ws.readyState !== WebSocket.OPEN) return;
    vibrate();
    ws.send(JSON.stringify({ cmd, ...extra }));
  }

  // Single tap buttons
  document.querySelectorAll('[data-cmd]').forEach((btn) => {
    btn.addEventListener('click', () => sendCmd(btn.dataset.cmd));
  });

  // Hold-to-repeat D-pad
  document.querySelectorAll('[data-hold-cmd]').forEach((btn) => {
    let timer = null;
    const cmd = btn.dataset.holdCmd;
    const start = (e) => {
      e.preventDefault();
      sendCmd(cmd);
      timer = setInterval(() => sendCmd(cmd), 220);
    };
    const stop = () => { if (timer) { clearInterval(timer); timer = null; } };
    btn.addEventListener('pointerdown', start);
    btn.addEventListener('pointerup', stop);
    btn.addEventListener('pointerleave', stop);
    btn.addEventListener('pointercancel', stop);
  });

  // Phone Keyboard sync
  const kbInput = document.getElementById('remoteKeyboardInput');
  kbInput.addEventListener('input', () => sendCmd('TEXT_INPUT', { text: kbInput.value }));
  document.getElementById('remoteSubmitTextBtn').addEventListener('click', () => sendCmd('TEXT_SUBMIT', { text: kbInput.value }));
  document.getElementById('remoteClearTextBtn').addEventListener('click', () => {
    kbInput.value = '';
    sendCmd('TEXT_INPUT', { text: '' });
  });

  // Bottom Navigation
  document.querySelectorAll('.nav-item').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.nav-item').forEach((b) => b.classList.remove('active'));
      document.querySelectorAll('.tab-panel').forEach((p) => p.classList.add('hidden'));
      btn.classList.add('active');
      document.getElementById('tab-' + btn.dataset.tab).classList.remove('hidden');
    });
  });

  function renderState(s) {
    applyAppearance(s.isLightTheme);
    renderApps(s.apps || []);
    renderCustomize(s);
    renderSavedTvs();
  }

  function applyAppearance(tvIsLight) {
    const isLight = remoteAppearance === 'light' || (remoteAppearance === 'follow' && tvIsLight);
    document.body.classList.toggle('light', !!isLight);
    document.getElementById('remoteThemeBtn').textContent = 'Theme: ' + remoteAppearance;
  }

  function renderApps(apps) {
    const q = (document.getElementById('appSearchInput').value || '').toLowerCase();
    const filtered = apps.filter((a) => {
      if (q && !a.label.toLowerCase().includes(q)) return false;
      if (currentFilter === 'FAV') return a.pinned && !a.hidden;
      if (currentFilter === 'TV') return a.isTvApp && !a.hidden;
      if (currentFilter === 'OTHER') return !a.isTvApp && !a.hidden;
      if (currentFilter === 'HIDDEN') return a.hidden;
      return !a.hidden;
    });

    const container = document.getElementById('appsContainer');
    container.innerHTML = '';
    filtered.forEach((a) => {
      const row = document.createElement('div');
      row.className = 'app-list-item';
      row.innerHTML = `
        <img src="/api/app-icon?pkg=${encodeURIComponent(a.packageName)}" loading="lazy" alt="" />
        <div class="app-meta">
          <div class="app-title">${a.label}</div>
          <div class="app-sub">${a.isTvApp ? 'TV App' : 'App'} ${a.pinned ? '• ★ Favorite' : ''}</div>
        </div>
        <button class="chip" data-launch="${a.packageName}">Open</button>
        <button class="chip ${a.pinned ? 'active' : ''}" data-pin="${a.packageName}">${a.pinned ? '★' : '☆'}</button>
        ${a.pinned ? `<button class="chip" data-move-left="${a.packageName}">◀</button><button class="chip" data-move-right="${a.packageName}">▶</button>` : ''}
        <button class="chip" data-hide="${a.packageName}">${a.hidden ? 'Unhide' : 'Hide'}</button>
      `;
      container.appendChild(row);
    });

    container.querySelectorAll('[data-launch]').forEach((b) => b.onclick = () => sendCmd('LAUNCH_APP', { packageName: b.dataset.launch }));
    container.querySelectorAll('[data-pin]').forEach((b) => b.onclick = () => sendCmd('TOGGLE_PIN', { packageName: b.dataset.pin }));
    container.querySelectorAll('[data-move-left]').forEach((b) => b.onclick = () => sendCmd('REORDER_PIN', { packageName: b.dataset.moveLeft, delta: -1 }));
    container.querySelectorAll('[data-move-right]').forEach((b) => b.onclick = () => sendCmd('REORDER_PIN', { packageName: b.dataset.moveRight, delta: 1 }));
    container.querySelectorAll('[data-hide]').forEach((b) => b.onclick = () => sendCmd('TOGGLE_HIDE', { packageName: b.dataset.hide }));
  }

  document.getElementById('appSearchInput').addEventListener('input', () => {
    if (latestState) renderApps(latestState.apps || []);
  });
  document.querySelectorAll('#appFilterChips .chip').forEach((c) => {
    c.addEventListener('click', () => {
      document.querySelectorAll('#appFilterChips .chip').forEach((x) => x.classList.remove('active'));
      c.classList.add('active');
      currentFilter = c.dataset.filter;
      if (latestState) renderApps(latestState.apps || []);
    });
  });

  function renderCustomize(s) {
    const tWrap = document.getElementById('themeChips');
    tWrap.innerHTML = '';
    (s.themes || []).forEach((t) => {
      const btn = document.createElement('button');
      btn.className = 'chip ' + (t.id === s.activeThemeId ? 'active' : '');
      btn.textContent = t.name;
      btn.onclick = () => sendCmd('SET_THEME', { id: t.id });
      tWrap.appendChild(btn);
    });

    const wWrap = document.getElementById('wallpaperChips');
    wWrap.innerHTML = '';
    (s.wallpapers || []).forEach((w) => {
      const btn = document.createElement('button');
      btn.className = 'chip ' + (w.id === s.activeWallpaperId ? 'active' : '');
      btn.textContent = w.name;
      btn.onclick = () => sendCmd('SET_WALLPAPER', { id: w.id });
      wWrap.appendChild(btn);
    });

    document.getElementById('toggleCardStyleBtn').textContent = 'Card Style: ' + (s.appCardStyle || '--');
    document.getElementById('cycleNavModeBtn').textContent = 'Nav Speed: ' + (s.navMode || '--');

    if (s.health) {
      document.getElementById('healthSummaryText').textContent =
        `${s.health.model} • RAM ${s.health.ramAvailMb}/${s.health.ramTotalMb} MB • Storage ${s.health.storageAvailGb} GB free`;
    }
    if (s.speedTest) {
      document.getElementById('speedSummaryText').textContent =
        `Speed Test (${s.speedTest.phase}): ↓ ${s.speedTest.downloadMbps} Mbps  ↑ ${s.speedTest.uploadMbps} Mbps  • ${s.speedTest.latencyMs} ms`;
    }
  }

  document.getElementById('toggleCardStyleBtn').onclick = () => sendCmd('TOGGLE_CARD_STYLE');
  document.getElementById('cycleNavModeBtn').onclick = () => sendCmd('CYCLE_NAV_MODE');
  document.getElementById('resetAppearanceBtn').onclick = () => {
    if (confirm('Reset HaloDeck appearance settings to defaults?')) sendCmd('RESET_APPEARANCE');
  };
  document.getElementById('runSpeedTestBtn').onclick = () => sendCmd('START_SPEEDTEST');

  // Wallpaper Upload
  const wpFileInput = document.getElementById('wpFileInput');
  const wpPreviewImg = document.getElementById('wpPreviewImg');
  const wpUploadBtn = document.getElementById('wpUploadBtn');
  const wpCancelBtn = document.getElementById('wpCancelBtn');
  let uploadXhr = null;

  wpFileInput.addEventListener('change', () => {
    const file = wpFileInput.files[0];
    if (!file) return;
    wpPreviewImg.src = URL.createObjectURL(file);
    wpPreviewImg.classList.remove('hidden');
    wpUploadBtn.classList.remove('hidden');
    wpCancelBtn.classList.remove('hidden');
  });

  wpCancelBtn.addEventListener('click', () => {
    if (uploadXhr) uploadXhr.abort();
    wpFileInput.value = '';
    wpPreviewImg.classList.add('hidden');
    wpUploadBtn.classList.add('hidden');
    wpCancelBtn.classList.add('hidden');
    document.getElementById('wpUploadProgress').textContent = '';
  });

  wpUploadBtn.addEventListener('click', () => {
    const file = wpFileInput.files[0];
    if (!file || !sessionToken) return;
    uploadXhr = new XMLHttpRequest();
    uploadXhr.open('POST', '/api/upload-wallpaper?apply=true', true);
    uploadXhr.setRequestHeader('Authorization', 'Bearer ' + sessionToken);
    uploadXhr.upload.onprogress = (e) => {
      if (e.lengthComputable) {
        document.getElementById('wpUploadProgress').textContent = `Uploading: ${Math.round((e.loaded / e.total) * 100)}%`;
      }
    };
    uploadXhr.onload = () => {
      document.getElementById('wpUploadProgress').textContent = uploadXhr.status === 200 ? 'Wallpaper applied!' : 'Upload failed.';
    };
    uploadXhr.send(file);
  });

  // Multi-TV storage
  function saveTvEntry(origin, name, token) {
    const list = JSON.parse(localStorage.getItem('halo_saved_tvs') || '[]').filter((t) => t.origin !== origin);
    list.unshift({ origin, name, token });
    localStorage.setItem('halo_saved_tvs', JSON.stringify(list.slice(0, 6)));
  }

  function renderSavedTvs() {
    const list = JSON.parse(localStorage.getItem('halo_saved_tvs') || '[]');
    const wrap = document.getElementById('savedTvsList');
    wrap.innerHTML = '';
    list.forEach((tv) => {
      const row = document.createElement('div');
      row.className = 'app-list-item';
      const isCurrent = tv.origin === window.location.origin;
      row.innerHTML = `
        <div class="app-meta">
          <div class="app-title">${tv.name} ${isCurrent ? '(Active)' : ''}</div>
          <div class="app-sub">${tv.origin}</div>
        </div>
        <button class="chip" data-rename="${tv.origin}">Rename</button>
        ${!isCurrent ? `<button class="chip active" data-switch="${tv.origin}">Switch</button>` : ''}
        <button class="chip" data-remove="${tv.origin}">Remove</button>
      `;
      wrap.appendChild(row);
    });
    wrap.querySelectorAll('[data-switch]').forEach((b) => b.onclick = () => { window.location.href = b.dataset.switch; });
    wrap.querySelectorAll('[data-rename]').forEach((b) => b.onclick = () => {
      const newName = prompt('TV Name:');
      if (!newName) return;
      const updated = JSON.parse(localStorage.getItem('halo_saved_tvs') || '[]').map((t) => t.origin === b.dataset.rename ? { ...t, name: newName } : t);
      localStorage.setItem('halo_saved_tvs', JSON.stringify(updated));
      renderSavedTvs();
    });
    wrap.querySelectorAll('[data-remove]').forEach((b) => b.onclick = () => {
      const updated = JSON.parse(localStorage.getItem('halo_saved_tvs') || '[]').filter((t) => t.origin !== b.dataset.remove);
      localStorage.setItem('halo_saved_tvs', JSON.stringify(updated));
      renderSavedTvs();
    });
  }

  document.getElementById('pairNewTvBtn').onclick = () => {
    localStorage.removeItem('halo_session_token');
    sessionToken = '';
    showPairing('');
  };

  document.getElementById('hapticToggleBtn').onclick = () => {
    hapticsEnabled = !hapticsEnabled;
    localStorage.setItem('halo_haptics', hapticsEnabled);
    document.getElementById('hapticToggleBtn').textContent = 'Haptics: ' + (hapticsEnabled ? 'ON' : 'OFF');
  };

  document.getElementById('remoteThemeBtn').onclick = () => {
    const order = ['follow', 'dark', 'light'];
    remoteAppearance = order[(order.indexOf(remoteAppearance) + 1) % order.length];
    localStorage.setItem('halo_appearance', remoteAppearance);
    applyAppearance(latestState?.isLightTheme);
  };

  document.getElementById('pairSubmitBtn').onclick = requestPairing;
  document.getElementById('hapticToggleBtn').textContent = 'Haptics: ' + (hapticsEnabled ? 'ON' : 'OFF');
  renderSavedTvs();

  if (pairTokenFromUrl) {
    showPairing(pairTokenFromUrl);
    requestPairing();
  } else {
    connectWebSocket();
  }
})();
