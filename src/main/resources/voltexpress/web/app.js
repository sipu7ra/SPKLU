const state = {
  mode: 'pelanggan',
  pelangganId: 'PLG-001',
  adminId: 'ADM-001',
  page: 'beranda',
  stasiunId: null,
  chargerId: null,
  cariStasiun: '',
  filterRes: 'SEMUA',
  filterTrx: 'SEMUA',
  cariTrx: '',
  editKendaraanId: null,
  referensiLokasi: null,
  metodeDipilih: {},
  homeKwh: 25,
  homeChargerId: null,
  theme: localStorage.getItem('voltexpress-theme') || 'light',
  mapInstance: null,
  data: null,
};

const el = (id) => document.getElementById(id);
const rp = (n) => n == null ? '-' : 'Rp ' + Number(n).toLocaleString('id-ID');
const kwh = (n) => n == null ? '-' : Number(n).toLocaleString('id-ID', { maximumFractionDigits: 2 }) + ' kWh';
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

function terapkanTema() {
  document.documentElement.setAttribute('data-theme', state.theme);
  const dark = state.theme === 'dark';
  const btnDesk = el('btnThemeDesktop');
  const btnMob = el('btnThemeMobile');
  if (btnDesk) btnDesk.textContent = dark ? '☀️ Mode Terang' : '🌙 Mode Gelap';
  if (btnMob) btnMob.textContent = dark ? '☀️' : '🌙';
}

function toggleTheme() {
  state.theme = state.theme === 'dark' ? 'light' : 'dark';
  localStorage.setItem('voltexpress-theme', state.theme);
  terapkanTema();
}

function showToast(msg, isErr = false) {
  const t = el('toast');
  if (t) {
    t.textContent = msg;
    t.className = 'toast' + (isErr ? ' error' : '');
    setTimeout(() => t.classList.add('hidden'), 4000);
  }
  if (window.innerWidth <= 768) {
    const sub = el('mobileAccountPill');
    if (sub) {
      const prev = sub.textContent;
      sub.textContent = (isErr ? '⚠ ' : '✓ ') + msg;
      setTimeout(() => { sub.textContent = prev; }, 3000);
    }
  }
}

async function api(url, body = null) {
  const opts = body ? {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  } : {};
  const res = await fetch(url, opts);
  const json = await res.json();
  if (!res.ok) throw new Error(json.error || 'Terjadi kesalahan.');
  return json;
}

async function muatSnapshot() {
  const qs = new URLSearchParams({ mode: state.mode, pelangganId: state.pelangganId, adminId: state.adminId });
  state.data = await api('/api/snapshot?' + qs.toString());
  if (!state.stasiunId && state.data.stasiun.length) state.stasiunId = state.data.stasiun[0].id;
  if (!state.homeChargerId) {
    const op = state.data.charger.find(c => c.status === 'OPERASIONAL');
    if (op) state.homeChargerId = op.id;
  }

  sinkronkanSelectAkun(el('accountSelect'));
  sinkronkanSelectAkun(el('accountSelectMobile'));
  el('modeSelect').value = state.mode;
  el('modeSelectMobile').innerHTML = '<option value="pelanggan">Pelanggan</option><option value="admin">Admin SPKLU</option>';
  el('modeSelectMobile').value = state.mode;

  const p = state.data.pelanggan.find(x => x.id === state.pelangganId);
  const a = state.data.admin.find(x => x.id === state.adminId);
  el('mobileAccountPill').textContent = state.mode === 'admin'
    ? ('Admin: ' + (a ? a.nama : 'ADM-001'))
    : (p ? p.nama : 'Pelanggan');

  const unpaidCount = state.mode === 'admin'
    ? 0
    : state.data.transaksi.filter(t => t.statusBayar === 'BELUM_DIBAYAR').length;
  ['badgeUnpaidNav', 'badgeUnpaidMobile'].forEach(bid => {
    const b = el(bid);
    if (!b) return;
    b.textContent = String(unpaidCount);
    b.classList.toggle('hidden', unpaidCount === 0);
  });

  renderPage();
}

function sinkronkanSelectAkun(sel) {
  if (!sel || !state.data) return;
  sel.innerHTML = '';
  if (state.mode === 'admin') {
    state.data.admin.forEach(a => sel.add(new Option(a.nama, a.id)));
    sel.value = state.adminId;
  } else {
    state.data.pelanggan.forEach(p => sel.add(new Option(p.nama, p.id)));
    sel.value = state.pelangganId;
  }
}

function setPage(page) {
  state.page = page;
  tutupSheetMenu();
  document.querySelectorAll('.nav-btn, .bnav-btn').forEach(b => {
    if (b.dataset.page) b.classList.toggle('active', b.dataset.page === page);
  });
  const titles = {
    beranda: ['Beranda', 'Pilih layanan SPKLU'],
    stasiun: ['Pesan Charger', '1. Pilih SPKLU → 2. Pilih Charger → 3. Pesan'],
    peta: ['Peta SPKLU', 'Lokasi stasiun & jarak terdekat'],
    reservasi: ['Jadwal Saya', 'Status reservasi & input energi aktual'],
    pembayaran: ['Pembayaran', 'Simulasi Pembayaran & bukti lunas'],
    riwayat: ['Riwayat', 'Catatan pengisian & biaya'],
    kendaraan: ['Mobil Saya', 'Daftar kendaraan listrik'],
    admin: ['Kelola SPKLU', 'Stasiun, charger, tarif & status'],
  };
  const [t, s] = titles[page];
  el('pageTitle').textContent = t;
  el('pageSub').textContent = s;
  el('mobileTitle').textContent = t;
  renderPage();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function bukaSheetMenu() {
  const sheetLinks = el('sheetNavLinks');
  const items = state.mode === 'admin'
    ? [{ p: 'admin', l: '🛡️ Kelola SPKLU' }]
    : [
        { p: 'beranda', l: '🏠 Beranda' },
        { p: 'stasiun', l: '⚡ Pesan Charger' },
        { p: 'peta', l: '🗺️ Peta SPKLU' },
        { p: 'reservasi', l: '📅 Jadwal Saya' },
        { p: 'pembayaran', l: '💳 Pembayaran' },
        { p: 'riwayat', l: '🧾 Riwayat' },
        { p: 'kendaraan', l: '🚗 Mobil Saya' },
      ];
  sheetLinks.innerHTML = items.map(it =>
    `<button class="sheet-link-btn ${state.page === it.p ? 'active' : ''}" onclick="setPage('${it.p}')">${it.l}</button>`
  ).join('');
  el('mobileSheetBackdrop').classList.remove('hidden');
  el('mobileSheet').classList.remove('hidden');
}

function tutupSheetMenu() {
  el('mobileSheetBackdrop').classList.add('hidden');
  el('mobileSheet').classList.add('hidden');
}

function badgeStatus(status, label) {
  const cls = {
    OPERASIONAL: 'badge-green', SELESAI: 'badge-green', LUNAS: 'badge-green',
    AKTIF: 'badge-blue',
    BELUM_DIBAYAR: 'badge-amber',
    NONAKTIF: 'badge-red', DIBATALKAN: 'badge-red',
  }[status] || 'badge-blue';
  return `<span class="badge ${cls}">● ${esc(label || status)}</span>`;
}

function renderPage() {
  if (!state.data) return;
  if (state.mapInstance) {
    state.mapInstance.remove();
    state.mapInstance = null;
  }
  const c = el('content');
  if (state.page === 'beranda') c.innerHTML = renderBeranda();
  else if (state.page === 'stasiun') renderStasiun(c);
  else if (state.page === 'peta') renderPeta(c);
  else if (state.page === 'reservasi') c.innerHTML = renderReservasi();
  else if (state.page === 'pembayaran') c.innerHTML = renderPembayaran();
  else if (state.page === 'riwayat') c.innerHTML = renderRiwayat();
  else if (state.page === 'kendaraan') c.innerHTML = renderKendaraan();
  else if (state.page === 'admin') c.innerHTML = renderAdmin();
}

function hitungJarakKm(lat1, lon1, lat2, lon2) {
  const rad = Math.PI / 180;
  const dLat = (lat2 - lat1) * rad;
  const dLon = (lon2 - lon1) * rad;
  const a = Math.sin(dLat / 2) ** 2
    + Math.cos(lat1 * rad) * Math.cos(lat2 * rad) * Math.sin(dLon / 2) ** 2;
  return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function bangunPetaLeaflet(elementId, stasiunList, fokusId, opsi = {}) {
  const mapEl = el(elementId);
  if (!mapEl || typeof L === 'undefined') {
    if (mapEl) mapEl.innerHTML = '<div style="padding:18px;color:#64748B;">Peta tidak dapat dimuat.</div>';
    return;
  }
  const fokus = stasiunList.find(s => s.id === fokusId) || stasiunList[0];
  const center = opsi.center || (fokus ? [fokus.latitude, fokus.longitude] : [-6.2088, 106.8456]);
  const map = L.map(elementId).setView(center, opsi.zoom || 11);
  state.mapInstance = map;

  const esri = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}', {
    attribution: 'Tiles &copy; Esri, OpenStreetMap',
    maxZoom: 19,
  }).addTo(map);
  const osmFr = L.tileLayer('https://{s}.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png', {
    attribution: '&copy; OpenStreetMap',
    maxZoom: 19,
  });
  L.control.layers({ 'Peta Jalan': esri, 'OpenStreetMap': osmFr }).addTo(map);

  const bounds = [];
  stasiunList.forEach(st => {
    const chs = state.data.charger.filter(c => c.stasiunId === st.id);
    const op = chs.filter(c => c.status === 'OPERASIONAL').length;
    const minTarif = chs.length ? Math.min(...chs.map(c => Number(c.tarifPerKwh))) : null;
    const isSel = st.id === fokusId;
    const ikon = L.divIcon({
      className: '',
      html: `<div class="volt-pin ${op === 0 ? 'off' : ''} ${isSel ? 'sel' : ''}">⚡</div>`,
      iconSize: [34, 34],
      iconAnchor: [17, 17],
      popupAnchor: [0, -16],
    });
    const marker = L.marker([st.latitude, st.longitude], { icon: ikon }).addTo(map);
    const jarakTxt = state.referensiLokasi
      ? `<div style="color:#0284C7;font-weight:700;margin-top:3px;">${hitungJarakKm(state.referensiLokasi.lat, state.referensiLokasi.lon, st.latitude, st.longitude).toFixed(2)} km</div>`
      : '';
    const osmUrl = `https://www.openstreetmap.org/?mlat=${st.latitude}&mlon=${st.longitude}#map=16/${st.latitude}/${st.longitude}`;
    marker.bindPopup(`
      <div style="min-width:200px;font-family:Segoe UI,sans-serif;">
        <b style="font-size:13.5px;">${esc(st.nama)}</b>
        <div style="color:#64748B;font-size:12px;margin:2px 0 6px;">${esc(st.lokasi)}</div>
        <div style="font-size:12.5px;">${op}/${chs.length} charger siap</div>
        <div style="font-size:12.5px;">Mulai <b style="color:#059669;">${minTarif != null ? rp(minTarif) + '/kWh' : '-'}</b></div>
        ${jarakTxt}
        <div style="display:flex;gap:6px;margin-top:8px;">
          <button onclick="state.stasiunId='${st.id}';state.chargerId=null;setPage('stasiun')" style="flex:1;background:#10B981;color:#fff;border:none;border-radius:7px;padding:6px 8px;font-weight:700;cursor:pointer;">Pesan</button>
          <a href="${osmUrl}" target="_blank" rel="noopener" style="background:#F1F5F9;color:#0F172A;text-decoration:none;border-radius:7px;padding:6px 8px;font-weight:600;font-size:12px;">Rute</a>
        </div>
      </div>
    `);
    bounds.push([st.latitude, st.longitude]);
  });

  if (state.referensiLokasi) {
    const ref = state.referensiLokasi;
    const uIcon = L.divIcon({ className: '', html: '<div class="user-pin"></div>', iconSize: [18, 18], iconAnchor: [9, 9] });
    L.marker([ref.lat, ref.lon], { icon: uIcon }).addTo(map).bindPopup(`<b>${esc(ref.label)}</b>`);
    bounds.push([ref.lat, ref.lon]);
  }
  if (!opsi.center && bounds.length > 1) {
    map.fitBounds(bounds, { padding: [30, 30], maxZoom: 12 });
  }
}

function renderBeranda() {
  const d = state.data;
  const p = d.pelanggan.find(x => x.id === state.pelangganId) || d.pelanggan[0];
  const chOpList = d.charger.filter(x => x.status === 'OPERASIONAL');
  const resAktif = d.reservasi.filter(x => x.status === 'AKTIF');
  const unpaid = d.transaksi.filter(x => x.statusBayar === 'BELUM_DIBAYAR');
  const totalTagihan = unpaid.reduce((acc, t) => acc + Number(t.total || 0), 0);

  const homeCh = chOpList.find(c => c.id === state.homeChargerId) || chOpList[0];
  const estHome = homeCh ? Math.round(state.homeKwh * Number(homeCh.tarifPerKwh)) : 0;

  return `
    <div class="greeting-bar">
      <h2>Halo, ${esc(p.nama)}</h2>
      <div class="status-pills">
        <span class="stat-pill">⚡ <b>${d.stasiun.length}</b> SPKLU</span>
        <span class="stat-pill">🔌 <b>${chOpList.length}</b> Charger Siap</span>
        <span class="stat-pill">🚗 <b>${d.kendaraan.length}</b> Mobil</span>
      </div>
    </div>

    <div class="quick-actions-grid">
      <button class="action-tile emerald" onclick="setPage('stasiun')">
        <span class="action-tile-ico">⚡</span>
        <span class="action-tile-title">Pesan Charger</span>
        <span class="action-tile-sub">${chOpList.length} siap dipakai</span>
      </button>
      <button class="action-tile sky" onclick="setPage('peta')">
        <span class="action-tile-ico">🗺️</span>
        <span class="action-tile-title">Peta SPKLU</span>
        <span class="action-tile-sub">${d.stasiun.length} lokasi</span>
      </button>
      <button class="action-tile amber" onclick="setPage('pembayaran')">
        <span class="action-tile-ico">💳</span>
        <span class="action-tile-title">Bayar Tagihan</span>
        <span class="action-tile-sub">${unpaid.length ? unpaid.length + ' belum dibayar' : 'Semua lunas'}</span>
      </button>
      <button class="action-tile indigo" onclick="setPage('kendaraan')">
        <span class="action-tile-ico">🚗</span>
        <span class="action-tile-title">Mobil Saya</span>
        <span class="action-tile-sub">${d.kendaraan.length} terdaftar</span>
      </button>
    </div>

    <div class="home-feature-grid">
      <!-- Kalkulator Estimasi Cepat langsung di Halaman Utama -->
      <div class="card">
        <div class="card-title">Hitung Estimasi Biaya</div>
        <select onchange="state.homeChargerId=this.value;renderPage()">
          ${chOpList.map(c => {
            const st = d.stasiun.find(x => x.id === c.stasiunId);
            return `<option value="${esc(c.id)}" ${homeCh && homeCh.id === c.id ? 'selected' : ''}>${esc(st ? st.nama.replace('SPKLU VoltExpress ', '') : c.stasiunId)} • ${esc(c.jenis)} (${rp(c.tarifPerKwh)}/kWh)</option>`;
          }).join('')}
        </select>
        <div class="row" style="justify-content:space-between;">
          <span class="muted">Target pengisian</span>
          <b id="homeKwhVal">${state.homeKwh} kWh</b>
        </div>
        <input type="range" min="5" max="100" step="5" value="${state.homeKwh}" oninput="updateHomeEstimasi(this.value)" />
        <div class="estimate-box">
          <div class="row" style="justify-content:space-between;">
            <span>Estimasi Biaya</span>
            <b id="homeEstVal" style="font-size:18px;">${rp(estHome)}</b>
          </div>
        </div>
        <button class="btn btn-primary" onclick="state.stasiunId='${homeCh ? homeCh.stasiunId : ''}';state.chargerId='${homeCh ? homeCh.id : ''}';setPage('stasiun')">Pesan Charger Ini</button>
      </div>

      <!-- Status Tagihan & Jadwal Langsung -->
      <div class="card">
        <div class="card-title">${unpaid.length ? 'Tagihan Menunggu Bayar' : 'Jadwal & Aktivitas'}</div>
        ${unpaid.length ? `
          ${unpaid.slice(0, 2).map(t => `
            <div class="sub-card">
              <div>
                <b>${esc(t.namaStasiun.replace('SPKLU VoltExpress ', ''))}</b>
                <div class="muted">${kwh(t.energiKwh)} • ${esc(t.kendaraanLabel)}</div>
              </div>
              <div style="text-align:right;">
                <b style="color:var(--est-strong);">${rp(t.total)}</b>
              </div>
            </div>`).join('')}
          <button class="btn btn-warning" style="margin-top:auto;" onclick="setPage('pembayaran')">Bayar Sekarang (${rp(totalTagihan)})</button>
        ` : resAktif.length ? `
          <div class="sub-card">
            <div>
              <b>${esc(resAktif[0].namaStasiun)}</b>
              <div class="muted">${esc(resAktif[0].rentangWaktu)} • ${esc(resAktif[0].kendaraanLabel)}</div>
            </div>
            ${badgeStatus('AKTIF', 'Aktif')}
          </div>
          <button class="btn btn-info" style="margin-top:auto;" onclick="setPage('reservasi')">Buka Jadwal Saya</button>
        ` : `
          <div class="alert-box alert-ok">Semua tagihan sudah lunas.</div>
          <button class="btn btn-secondary" style="margin-top:auto;" onclick="setPage('riwayat')">Lihat Riwayat</button>
        `}
      </div>
    </div>

    <div class="card">
      <div class="row" style="justify-content:space-between;">
        <div class="card-title">SPKLU Siap Pakai (${d.stasiun.length})</div>
        <button class="btn btn-secondary" style="padding:6px 12px;min-height:32px;" onclick="setPage('stasiun')">Semua</button>
      </div>
      <div class="h-scroll-cards">
        ${d.stasiun.map(st => {
          const chs = d.charger.filter(x => x.stasiunId === st.id);
          const op = chs.filter(x => x.status === 'OPERASIONAL').length;
          const minTarif = chs.length ? Math.min(...chs.map(c => Number(c.tarifPerKwh))) : 0;
          return `<div class="h-station-card">
            ${badgeStatus(op > 0 ? 'OPERASIONAL' : 'NONAKTIF', op + '/' + chs.length + ' Siap')}
            <b>${esc(st.nama.replace('SPKLU VoltExpress ', ''))}</b>
            <div class="muted">${esc(st.lokasi)}</div>
            <div class="price" style="font-size:14px;">Mulai ${rp(minTarif)}/kWh</div>
            <button class="btn btn-primary" style="margin-top:auto;" onclick="state.stasiunId='${st.id}';state.chargerId=null;setPage('stasiun')">Pilih</button>
          </div>`;
        }).join('')}
      </div>
    </div>`;
}

function updateHomeEstimasi(val) {
  state.homeKwh = Number(val);
  const d = state.data;
  const ch = d.charger.find(c => c.id === state.homeChargerId) || d.charger.find(c => c.status === 'OPERASIONAL');
  const kwhEl = el('homeKwhVal');
  const estEl = el('homeEstVal');
  if (kwhEl) kwhEl.textContent = `${state.homeKwh} kWh`;
  if (estEl && ch) estEl.textContent = rp(Math.round(state.homeKwh * Number(ch.tarifPerKwh)));
}

function renderStasiun(container) {
  const d = state.data;
  const q = state.cariStasiun.toLowerCase();
  const stasiunList = d.stasiun.filter(s => !q || (s.id + s.nama + s.lokasi).toLowerCase().includes(q));
  if (stasiunList.length && !stasiunList.some(s => s.id === state.stasiunId)) state.stasiunId = stasiunList[0].id;
  const chargers = d.charger.filter(c => c.stasiunId === state.stasiunId);
  if (chargers.length && !chargers.some(c => c.id === state.chargerId)) {
    const firstOp = chargers.find(c => c.status === 'OPERASIONAL') || chargers[0];
    state.chargerId = firstOp.id;
  }
  const chSel = chargers.find(c => c.id === state.chargerId);
  const dBesok = new Date();
  dBesok.setDate(dBesok.getDate() + 1);
  const besok = `${dBesok.getFullYear()}-${String(dBesok.getMonth() + 1).padStart(2, '0')}-${String(dBesok.getDate()).padStart(2, '0')}`;

  container.innerHTML = `
    <div class="split-2">
      <div style="display:flex;flex-direction:column;gap:16px;">
        <div class="card">
          <div class="row" style="justify-content:space-between;">
            <div class="card-title">1. Pilih SPKLU (${stasiunList.length})</div>
            <button class="btn btn-secondary" style="padding:5px 10px;min-height:32px;font-size:12px;" onclick="setPage('peta')">Peta Penuh</button>
          </div>
          <input id="cariStInput" placeholder="Cari lokasi (Senayan, BSD, Depok)..." value="${esc(state.cariStasiun)}" />
          <div id="mapMini" class="map-mini"></div>
          <div class="station-scroll-list">
          ${stasiunList.map(st => {
            const chs = d.charger.filter(x => x.stasiunId === st.id);
            const op = chs.filter(x => x.status === 'OPERASIONAL').length;
            return `<div class="item-card ${st.id === state.stasiunId ? 'selected' : ''}" onclick="state.stasiunId='${st.id}';state.chargerId=null;renderPage()">
              <div><b>${esc(st.nama)}</b><div class="muted">${esc(st.lokasi)}</div></div>
              ${badgeStatus(op > 0 ? 'OPERASIONAL' : 'NONAKTIF', op + '/' + chs.length + ' Siap')}
            </div>`;
          }).join('') || '<div class="muted">Lokasi tidak ditemukan.</div>'}
          </div>
        </div>

        <div class="card">
          <div class="card-title">2. Pilih Charger</div>
          ${chargers.map(c => `
            <div class="item-card ${c.id === state.chargerId ? 'selected' : ''}" onclick="state.chargerId='${c.id}';renderPage()">
              <div>
                <div class="row"><b>${esc(c.jenis)}</b> ${badgeStatus(c.status, c.statusLabel)}</div>
                <div class="muted" style="margin-top:4px;">${c.jadwalAktif.length ? 'Terpesan: ' + c.jadwalAktif.map(j => esc(j.rentang)).join(', ') : 'Semua jam kosong'}</div>
              </div>
              <div style="text-align:right;"><div class="price">${rp(c.tarifPerKwh)}</div><div class="muted">/ kWh</div></div>
            </div>`).join('')}
        </div>
      </div>

      <div class="card">
        <div class="card-title">3. Jadwal &amp; Pesan</div>
        <div class="sub-card" style="flex-direction:column;align-items:flex-start;gap:4px;">
          <b>${chSel ? esc(chSel.id + ' • ' + chSel.jenis) : 'Pilih charger'}</b>
          <div class="price">${chSel ? rp(chSel.tarifPerKwh) + ' / kWh' : '-'}</div>
        </div>
        <div>
          <label class="field-lbl">Mobil</label>
          <select id="resKendaraan">${d.kendaraan.map(k => `<option value="${esc(k.id)}">${esc(k.label)}</option>`).join('')}</select>
        </div>
        <div class="row">
          <div style="flex:1;min-width:130px;"><label class="field-lbl">Tanggal</label><input type="date" id="resTgl" value="${besok}" /></div>
          <div style="width:105px;"><label class="field-lbl">Mulai</label><input type="time" id="resMulai" value="11:00" /></div>
          <div style="width:105px;"><label class="field-lbl">Selesai</label><input type="time" id="resSelesai" value="12:00" /></div>
        </div>
        <button class="btn btn-info" onclick="aksiCekSlot()">Cek Jam Tersedia</button>
        <div class="estimate-box">
          <b>Estimasi Biaya</b>
          <div class="row">
            <input id="resKwh" type="number" step="0.5" min="0.5" value="25" style="flex:1;" oninput="hitungEstimasi()" />
            <button class="btn btn-warning" onclick="hitungEstimasi()">Hitung</button>
          </div>
          <div id="estimasiOut" style="font-size:16px;font-weight:800;">Estimasi: ${chSel ? rp(Math.round(25 * chSel.tarifPerKwh)) : '-'}</div>
        </div>
        <div id="slotFeedback" class="hidden"></div>
        <button class="btn btn-primary" ${!chSel || chSel.status !== 'OPERASIONAL' ? 'disabled' : ''} onclick="aksiBuatReservasi()">Pesan Sekarang</button>
      </div>
    </div>`;

  const inpCari = el('cariStInput');
  inpCari.addEventListener('input', (e) => {
    const pos = e.target.selectionStart;
    state.cariStasiun = e.target.value;
    renderPage();
    const baru = el('cariStInput');
    if (baru) {
      baru.focus();
      if (pos != null) baru.setSelectionRange(pos, pos);
    }
  });
  const fokus = stasiunList.find(s => s.id === state.stasiunId);
  bangunPetaLeaflet('mapMini', stasiunList, state.stasiunId, {
    center: fokus ? [fokus.latitude, fokus.longitude] : null,
    zoom: 13,
  });
}

function renderPeta(container) {
  const d = state.data;
  const ref = state.referensiLokasi;
  const terurut = [...d.stasiun].sort((a, b) => {
    if (!ref) return 0;
    return hitungJarakKm(ref.lat, ref.lon, a.latitude, a.longitude)
      - hitungJarakKm(ref.lat, ref.lon, b.latitude, b.longitude);
  });

  container.innerHTML = `
    <div class="card">
      <div class="row">
        <input id="geoQuery" style="flex:1;min-width:190px;" placeholder="Cari daerah (Monas, BSD, Bekasi)..." />
        <button class="btn btn-info" onclick="aksiCariLokasiOsm()">Cari</button>
        <button class="btn btn-secondary" onclick="aksiGunakanGps()">GPS Saya</button>
      </div>
      ${ref ? `<div class="muted">Titik acuan: <b>${esc(ref.label)}</b></div>` : ''}
      <div id="mapPeta" class="map-box"></div>
    </div>
    <div class="card">
      <div class="card-title">Daftar SPKLU (${terurut.length})</div>
      ${terurut.map(st => {
        const chs = d.charger.filter(x => x.stasiunId === st.id);
        const op = chs.filter(x => x.status === 'OPERASIONAL').length;
        const jarak = ref ? ` • <b>${hitungJarakKm(ref.lat, ref.lon, st.latitude, st.longitude).toFixed(2)} km</b>` : '';
        return `<div class="sub-card">
          <div>
            <div class="row"><b>${esc(st.nama)}</b> ${badgeStatus(op > 0 ? 'OPERASIONAL' : 'NONAKTIF', op + '/' + chs.length + ' Siap')}</div>
            <div class="muted">${esc(st.lokasi)}${jarak}</div>
          </div>
          <div class="row">
            <button class="btn btn-secondary" onclick="fokusPetaKe('${st.id}')">Fokus</button>
            <button class="btn btn-primary" onclick="state.stasiunId='${st.id}';state.chargerId=null;setPage('stasiun')">Pesan</button>
          </div>
        </div>`;
      }).join('')}
    </div>`;

  bangunPetaLeaflet('mapPeta', terurut, state.stasiunId, { openPopup: false });
}

function fokusPetaKe(stasiunId) {
  state.stasiunId = stasiunId;
  const st = state.data.stasiun.find(s => s.id === stasiunId);
  if (st && state.mapInstance) state.mapInstance.flyTo([st.latitude, st.longitude], 15);
}

async function aksiCariLokasiOsm() {
  const q = el('geoQuery').value.trim();
  if (!q) { showToast('Masukkan nama daerah.', true); return; }
  try {
    const hasil = await api('/api/geocode?q=' + encodeURIComponent(q));
    if (!Array.isArray(hasil) || !hasil.length) { showToast('Lokasi tidak ditemukan.', true); return; }
    const top = hasil[0];
    state.referensiLokasi = { lat: Number(top.lat), lon: Number(top.lon), label: top.display_name.split(',').slice(0, 2).join(', ') };
    showToast(state.referensiLokasi.label);
    renderPage();
  } catch (e) { showToast(e.message, true); }
}

function aksiGunakanGps() {
  if (!navigator.geolocation) { showToast('GPS tidak didukung.', true); return; }
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      state.referensiLokasi = { lat: pos.coords.latitude, lon: pos.coords.longitude, label: 'Lokasi Saya' };
      showToast('Lokasi GPS aktif.');
      renderPage();
    },
    () => showToast('Izin lokasi ditolak.', true)
  );
}

async function aksiCekSlot() {
  const fb = el('slotFeedback');
  try {
    const tgl = el('resTgl').value;
    const r = await api('/api/cek-ketersediaan', {
      chargerId: state.chargerId,
      mulai: `${tgl}T${el('resMulai').value}`,
      selesai: `${tgl}T${el('resSelesai').value}`,
    });
    fb.className = 'alert-box ' + (r.tersedia ? 'alert-ok' : 'alert-err');
    fb.textContent = (r.tersedia ? 'Tersedia — ' : 'Tidak tersedia — ') + r.pesan;
  } catch (e) {
    fb.className = 'alert-box alert-err';
    fb.textContent = e.message;
  }
}

async function hitungEstimasi() {
  try {
    const r = await api('/api/estimasi', { chargerId: state.chargerId, targetKwh: el('resKwh').value });
    el('estimasiOut').textContent = 'Estimasi: ' + r.formatted;
  } catch (e) {
    el('estimasiOut').textContent = 'Estimasi: -';
  }
}

async function aksiBuatReservasi() {
  const fb = el('slotFeedback');
  try {
    const tgl = el('resTgl').value;
    const r = await api('/api/reservasi/buat', {
      pelangganId: state.pelangganId,
      chargerId: state.chargerId,
      kendaraanId: el('resKendaraan').value,
      mulai: `${tgl}T${el('resMulai').value}`,
      selesai: `${tgl}T${el('resSelesai').value}`,
      targetKwh: el('resKwh').value,
    });
    showToast(r.pesan);
    await muatSnapshot();
    setPage('reservasi');
  } catch (e) {
    fb.className = 'alert-box alert-err';
    fb.textContent = e.message;
    showToast(e.message, true);
  }
}

function renderReservasi() {
  const list = state.data.reservasi.filter(r => state.filterRes === 'SEMUA' || r.status === state.filterRes);
  return `
    <div class="row" style="justify-content:space-between;">
      <div class="chips-scroll">
        ${['SEMUA', 'AKTIF', 'SELESAI', 'DIBATALKAN'].map(st =>
          `<button class="chip ${state.filterRes === st ? 'active' : ''}" onclick="state.filterRes='${st}';renderPage()">${st}</button>`
        ).join('')}
      </div>
      <button class="btn btn-primary" onclick="setPage('stasiun')">+ Pesan Baru</button>
    </div>
    ${list.map(r => `
      <div class="card">
        <div class="row" style="justify-content:space-between;">
          <b>${esc(r.id)} • ${esc(r.namaStasiun)}</b>
          ${badgeStatus(r.status, r.statusLabel)}
        </div>
        <div class="muted">${esc(r.jenisCharger)} • ${esc(r.kendaraanLabel)}<br/>
        ${esc(r.rentangWaktu)} • ${rp(r.tarifPerKwh)}/kWh</div>
        <div class="row">
          ${r.estimasiBiaya != null ? `<div class="estimate-box"><b>Estimasi (${kwh(r.targetKwh)})</b><span>${rp(r.estimasiBiaya)}</span></div>` : ''}
          ${r.totalAktual != null ? `<div class="actual-box"><b>Aktual (${kwh(r.energiAktual)})</b><span>${rp(r.totalAktual)} • ${esc(r.statusBayar)}</span></div>` : ''}
        </div>
        <div class="row">
          ${r.status === 'AKTIF' ? `
            <button class="btn btn-primary" onclick="aksiSelesaikan('${r.id}', '${r.targetKwh || 20}')">Selesai &amp; Isi kWh</button>
            <button class="btn btn-danger" onclick="aksiBatalkan('${r.id}')">Batalkan</button>
          ` : r.status === 'SELESAI' ? `
            <button class="btn btn-info" onclick="setPage('${r.statusBayar === 'BELUM_DIBAYAR' ? 'pembayaran' : 'riwayat'}')">${r.statusBayar === 'BELUM_DIBAYAR' ? 'Bayar' : 'Riwayat'}</button>
          ` : `<span class="muted">Slot telah dibebaskan.</span>`}
        </div>
      </div>`).join('') || '<div class="card muted">Belum ada jadwal reservasi.</div>'}`;
}

async function aksiSelesaikan(reservasiId, defKwh) {
  const input = prompt('Energi aktual terpakai (kWh):', defKwh);
  if (!input) return;
  try {
    const r = await api('/api/reservasi/selesai', { pelangganId: state.pelangganId, reservasiId, energiKwh: input });
    showToast(r.pesan);
    await muatSnapshot();
    setPage('pembayaran');
  } catch (e) { showToast(e.message, true); }
}

async function aksiBatalkan(reservasiId) {
  if (!confirm(`Batalkan reservasi ${reservasiId}?`)) return;
  try {
    const r = await api('/api/reservasi/batal', { pelangganId: state.pelangganId, reservasiId });
    showToast(r.pesan);
    await muatSnapshot();
  } catch (e) { showToast(e.message, true); }
}

function renderPembayaran() {
  const unpaid = state.data.transaksi.filter(t => t.statusBayar === 'BELUM_DIBAYAR');
  const paid = state.data.transaksi.filter(t => t.statusBayar === 'LUNAS');
  const sumUnpaid = unpaid.reduce((a, b) => a + Number(b.total || 0), 0);
  const sumPaid = paid.reduce((a, b) => a + Number(b.total || 0), 0);

  const metodeInfo = {
    QRIS: { label: 'QRIS', sub: 'Scan QR instan', kode: 'QR-VE-9824-005' },
    VIRTUAL_ACCOUNT: { label: 'Virtual Account', sub: 'Transfer bank VA', kode: '8801-0812-2026-005' },
    EWALLET: { label: 'E-Wallet', sub: 'GoPay / OVO / DANA', kode: 'EW-VE-0812-005' },
    KARTU_DEBIT: { label: 'Kartu Debit', sub: 'Visa / Mastercard / GPN', kode: '4111-XXXX-2026' },
  };

  return `
    <div class="grid-kpi">
      <div class="card kpi-card amber"><div class="muted">Belum Dibayar</div><div class="kpi-val" style="color:var(--est-strong);">${rp(sumUnpaid)}</div><div class="muted">${unpaid.length} tagihan</div></div>
      <div class="card kpi-card"><div class="muted">Sudah Lunas</div><div class="kpi-val" style="color:var(--act-strong);">${rp(sumPaid)}</div><div class="muted">${paid.length} transaksi</div></div>
    </div>

    <div class="card">
      <div class="card-title">Tagihan Menunggu (Simulasi Pembayaran)</div>
      ${unpaid.map(t => {
        const m = state.metodeDipilih[t.id] || 'QRIS';
        const info = metodeInfo[m];
        return `<div class="sub-card" style="flex-direction:column;align-items:stretch;">
          <div class="row" style="justify-content:space-between;">
            <div>
              <b>${esc(t.id)} • ${esc(t.namaStasiun)}</b>
              <div class="muted">${esc(t.jenisCharger)} • ${esc(t.kendaraanLabel)} • ${kwh(t.energiKwh)}</div>
            </div>
            ${badgeStatus('BELUM_DIBAYAR', 'Belum Dibayar')}
          </div>
          <div class="pay-methods">
            ${Object.entries(metodeInfo).map(([key, val]) => `
              <button type="button" class="pay-method-tile ${m === key ? 'active' : ''}" onclick="state.metodeDipilih['${t.id}']='${key}';renderPage()">
                <span>${esc(val.label)}</span>
                <small>${esc(val.sub)}</small>
              </button>`).join('')}
          </div>
          <div class="sim-code-box">
            <span>Kode ${esc(info.label)}</span>
            <b>${esc(info.kode)}</b>
          </div>
          <div class="row" style="justify-content:space-between;">
            <b style="font-size:16px;color:var(--est-strong);">${rp(t.total)}</b>
            <button class="btn btn-primary" onclick="aksiBayarDariMenu('${t.id}','${m}',${t.total})">Simulasi Pembayaran</button>
          </div>
        </div>`;
      }).join('') || '<div class="alert-box alert-ok">Semua tagihan sudah lunas.</div>'}
    </div>

    <div class="card">
      <div class="card-title">Sudah Dibayar (${paid.length})</div>
      ${paid.map(t => `
        <div class="sub-card">
          <div>
            <b>${esc(t.idPembayaran)} (${esc(t.id)}) • ${esc(t.namaStasiun)}</b>
            <div class="muted">${esc(t.metode)} • ${esc(t.waktuBayar)} • ${rp(t.total)}</div>
          </div>
          ${badgeStatus('LUNAS', 'Lunas')}
        </div>`).join('') || '<div class="muted">Belum ada pembayaran.</div>'}
    </div>`;
}

async function aksiBayarDariMenu(transaksiId, metode, total) {
  if (!confirm(`Proses Simulasi Pembayaran ${rp(total)}?`)) return;
  try {
    const r = await api('/api/pembayaran', { pelangganId: state.pelangganId, transaksiId, metode });
    showToast(r.pesan);
    await muatSnapshot();
  } catch (e) { showToast(e.message, true); }
}

function ubahCariTrx(inp) {
  const pos = inp.selectionStart;
  state.cariTrx = inp.value;
  renderPage();
  const baru = el('cariTrxInput');
  if (baru) {
    baru.focus();
    if (pos != null) baru.setSelectionRange(pos, pos);
  }
}

function renderRiwayat() {
  const q = state.cariTrx.toLowerCase();
  const list = state.data.transaksi.filter(t =>
    (state.filterTrx === 'SEMUA' || t.statusBayar === state.filterTrx) &&
    (!q || (t.id + t.namaStasiun + t.jenisCharger + t.kendaraanLabel).toLowerCase().includes(q)));

  return `
    <div class="row" style="justify-content:space-between;">
      <input id="cariTrxInput" style="flex:1;min-width:200px;" placeholder="Cari stasiun, transaksi, mobil..." value="${esc(state.cariTrx)}" oninput="ubahCariTrx(this)" />
      <div class="chips-scroll">
        ${['SEMUA', 'BELUM_DIBAYAR', 'LUNAS'].map(st =>
          `<button class="chip ${state.filterTrx === st ? 'active' : ''}" onclick="state.filterTrx='${st}';renderPage()">${st === 'BELUM_DIBAYAR' ? 'BELUM DIBAYAR' : st}</button>`
        ).join('')}
      </div>
    </div>
    ${list.map(t => `
      <div class="card">
        <div class="row" style="justify-content:space-between;">
          <b>${esc(t.id)} • ${esc(t.namaStasiun)}</b>
          ${badgeStatus(t.statusBayar, t.statusBayarLabel)}
        </div>
        <div class="muted">${esc(t.jenisCharger)} • ${esc(t.kendaraanLabel)} • ${esc(t.dibuat)}</div>
        <div class="row">
          ${t.estimasiBiaya != null ? `<div class="estimate-box" style="flex:1;min-width:140px;"><span class="micro-label">ESTIMASI</span><b>${rp(t.estimasiBiaya)}</b><span class="muted">${kwh(t.targetEstimasiKwh)}</span></div>` : ''}
          <div class="actual-box" style="flex:1;min-width:140px;"><span class="micro-label">AKTUAL</span><b>${rp(t.total)}</b><span class="muted">${kwh(t.energiKwh)} × ${rp(t.tarifPerKwh)}/kWh</span></div>
        </div>
        ${t.statusBayar === 'LUNAS' ? `
          <div class="muted" style="color:var(--act-strong);font-weight:700;">Lunas (${esc(t.idPembayaran)}) • ${esc(t.metode)}</div>` : `
          <div class="row" style="justify-content:space-between;">
            <span class="muted" style="color:var(--est-strong);font-weight:700;">Belum dibayar</span>
            <button class="btn btn-primary" onclick="setPage('pembayaran')">Bayar</button>
          </div>`}
      </div>`).join('') || '<div class="card muted">Belum ada transaksi.</div>'}`;
}

function renderKendaraan() {
  const edit = state.data.kendaraan.find(k => k.id === state.editKendaraanId);
  return `
    <div class="split-2">
      <div class="card">
        <div class="card-title">Mobil Terdaftar</div>
        ${state.data.kendaraan.map(k => `
          <div class="sub-card">
            <div><b>${esc(k.merek)}</b> <span class="plate-tag">${esc(k.plat)}</span></div>
            <div class="row">
              <button class="btn btn-secondary" onclick="state.editKendaraanId='${esc(k.id)}';renderPage()">Ubah</button>
              <button class="btn btn-danger" onclick="aksiHapusKendaraan('${esc(k.id)}')">Hapus</button>
            </div>
          </div>`).join('') || '<div class="muted">Belum ada mobil.</div>'}
      </div>
      <div class="card">
        <div class="card-title">${edit ? 'Ubah Mobil' : 'Tambah Mobil'}</div>
        <div><label class="field-lbl">Merek / Model</label><input id="kMerek" value="${edit ? esc(edit.merek) : ''}" placeholder="Hyundai Ioniq 5" /></div>
        <div><label class="field-lbl">Nomor Polisi</label><input id="kPlat" value="${edit ? esc(edit.plat) : ''}" placeholder="B 1512 EV" /></div>
        <button class="btn btn-primary" onclick="aksiSimpanKendaraan()">${edit ? 'Simpan' : 'Tambah'}</button>
        ${edit ? `<button class="btn btn-secondary" onclick="state.editKendaraanId=null;renderPage()">Batal</button>` : ''}
      </div>
    </div>`;
}

async function aksiSimpanKendaraan() {
  try {
    const body = { pelangganId: state.pelangganId, merek: el('kMerek').value, plat: el('kPlat').value };
    const r = state.editKendaraanId
      ? await api('/api/kendaraan/ubah', { ...body, kendaraanId: state.editKendaraanId })
      : await api('/api/kendaraan/tambah', body);
    state.editKendaraanId = null;
    showToast(r.pesan);
    await muatSnapshot();
  } catch (e) { showToast(e.message, true); }
}

async function aksiHapusKendaraan(kendaraanId) {
  const k = state.data.kendaraan.find(x => x.id === kendaraanId);
  const label = k ? k.label : kendaraanId;
  if (!confirm(`Hapus ${label}?`)) return;
  try {
    const r = await api('/api/kendaraan/hapus', { pelangganId: state.pelangganId, kendaraanId });
    showToast(r.pesan);
    await muatSnapshot();
  } catch (e) { showToast(e.message, true); }
}

function renderAdmin() {
  const d = state.data;
  const op = d.charger.filter(c => c.status === 'OPERASIONAL').length;
  return `
    <div class="grid-kpi">
      <div class="card kpi-card"><div class="muted">SPKLU</div><div class="kpi-val">${d.stasiun.length}</div></div>
      <div class="card kpi-card blue"><div class="muted">Charger Siap</div><div class="kpi-val">${op} / ${d.charger.length}</div></div>
      <div class="card kpi-card indigo"><div class="muted">Reservasi</div><div class="kpi-val">${d.reservasi.length}</div></div>
      <div class="card kpi-card amber"><div class="muted">Transaksi</div><div class="kpi-val">${d.transaksi.length}</div></div>
    </div>

    <div class="card">
      <div class="row" style="justify-content:space-between;">
        <div class="card-title">Daftar SPKLU (${d.stasiun.length})</div>
        <div class="row">
          <button class="btn btn-danger" onclick="aksiResetData()">Reset Data</button>
          <button class="btn btn-primary" onclick="aksiTambahStasiun()">+ SPKLU</button>
        </div>
      </div>
      ${d.stasiun.map(st => `
        <div class="sub-card">
          <div><b>${esc(st.id)} • ${esc(st.nama)}</b><div class="muted">${esc(st.lokasi)}</div></div>
          <button class="btn btn-secondary" onclick="aksiUbahStasiun('${esc(st.id)}')">Ubah</button>
        </div>`).join('')}
    </div>

    <div class="card">
      <div class="row" style="justify-content:space-between;">
        <div class="card-title">Unit Charger (${d.charger.length})</div>
        <button class="btn btn-primary" onclick="aksiTambahCharger()">+ Charger</button>
      </div>
      ${d.charger.map(c => {
        const st = d.stasiun.find(x => x.id === c.stasiunId);
        const isOp = c.status === 'OPERASIONAL';
        return `<div class="sub-card">
          <div>
            <div class="row"><b>${esc(c.id)} • ${esc(c.jenis)}</b> ${badgeStatus(c.status, c.statusLabel)}</div>
            <div class="muted">${esc(st ? st.nama : c.stasiunId)} • ${rp(c.tarifPerKwh)}/kWh</div>
          </div>
          <div class="row">
            <button class="btn btn-secondary" onclick="aksiUbahCharger('${esc(c.id)}')">Ubah</button>
            <button class="btn ${isOp ? 'btn-danger' : 'btn-primary'}" onclick="aksiToggleCharger('${c.id}','${isOp ? 'NONAKTIF' : 'OPERASIONAL'}')">${isOp ? 'Nonaktifkan' : 'Aktifkan'}</button>
          </div>
        </div>`;
      }).join('')}
    </div>`;
}

async function aksiTambahStasiun() {
  const nama = prompt('Nama SPKLU:'); if (!nama) return;
  const lokasi = prompt('Alamat:'); if (!lokasi) return;
  let lat = '', lon = '';
  try {
    const geo = await api('/api/geocode?q=' + encodeURIComponent(lokasi));
    if (Array.isArray(geo) && geo.length) { lat = String(geo[0].lat); lon = String(geo[0].lon); }
  } catch (_) {}
  const latIn = prompt('Latitude:', lat || '-6.2088'); if (latIn === null) return;
  const lonIn = prompt('Longitude:', lon || '106.8456'); if (lonIn === null) return;
  try { const r = await api('/api/admin/stasiun/tambah', { adminId: state.adminId, nama, lokasi, latitude: latIn, longitude: lonIn }); showToast(r.pesan); await muatSnapshot(); }
  catch (e) { showToast(e.message, true); }
}

async function aksiUbahStasiun(stasiunId) {
  const st = state.data.stasiun.find(x => x.id === stasiunId);
  const nama = prompt('Nama SPKLU:', st ? st.nama : ''); if (!nama) return;
  const lokasi = prompt('Alamat:', st ? st.lokasi : ''); if (!lokasi) return;
  const latIn = prompt('Latitude:', st ? String(st.latitude) : '-6.2088'); if (latIn === null) return;
  const lonIn = prompt('Longitude:', st ? String(st.longitude) : '106.8456'); if (lonIn === null) return;
  try { const r = await api('/api/admin/stasiun/ubah', { adminId: state.adminId, stasiunId, nama, lokasi, latitude: latIn, longitude: lonIn }); showToast(r.pesan); await muatSnapshot(); }
  catch (e) { showToast(e.message, true); }
}

async function aksiTambahCharger() {
  const stasiunId = prompt('ID SPKLU:', state.data.stasiun[0]?.id || 'ST-01'); if (!stasiunId) return;
  const jenis = prompt('Jenis charger:'); if (!jenis) return;
  const tarifPerKwh = prompt('Tarif per kWh (Rp):', '2800'); if (!tarifPerKwh) return;
  try { const r = await api('/api/admin/charger/tambah', { adminId: state.adminId, stasiunId, jenis, tarifPerKwh, status: 'OPERASIONAL' }); showToast(r.pesan); await muatSnapshot(); }
  catch (e) { showToast(e.message, true); }
}

async function aksiUbahCharger(chargerId) {
  const c = state.data.charger.find(x => x.id === chargerId);
  const jenis = prompt('Jenis charger:', c ? c.jenis : ''); if (!jenis) return;
  const tarifPerKwh = prompt('Tarif per kWh (Rp):', c ? String(c.tarifPerKwh) : '2800'); if (!tarifPerKwh) return;
  const status = c ? c.status : 'OPERASIONAL';
  try { const r = await api('/api/admin/charger/ubah', { adminId: state.adminId, chargerId, jenis, tarifPerKwh, status }); showToast(r.pesan); await muatSnapshot(); }
  catch (e) { showToast(e.message, true); }
}

async function aksiToggleCharger(chargerId, status) {
  try { const r = await api('/api/admin/charger/status', { adminId: state.adminId, chargerId, status }); showToast(r.pesan); await muatSnapshot(); }
  catch (e) { showToast(e.message, true); }
}

async function aksiResetData() {
  if (!confirm('Pulihkan seluruh data ke pengaturan awal?')) return;
  try { const r = await api('/api/admin/reset', { adminId: state.adminId }); showToast(r.pesan); await muatSnapshot(); }
  catch (e) { showToast(e.message, true); }
}

async function ubahMode(modeBaru) {
  state.mode = modeBaru;
  el('navPelanggan').classList.toggle('hidden', state.mode === 'admin');
  el('navAdmin').classList.toggle('hidden', state.mode !== 'admin');
  await muatSnapshot();
  setPage(state.mode === 'admin' ? 'admin' : 'beranda');
}

async function ubahAkun(akunBaru) {
  if (state.mode === 'admin') state.adminId = akunBaru;
  else state.pelangganId = akunBaru;
  await muatSnapshot();
}

el('modeSelect').addEventListener('change', (e) => ubahMode(e.target.value));
el('modeSelectMobile').addEventListener('change', (e) => ubahMode(e.target.value));
el('accountSelect').addEventListener('change', (e) => ubahAkun(e.target.value));
el('accountSelectMobile').addEventListener('change', (e) => ubahAkun(e.target.value));

document.querySelectorAll('.nav-btn, .bnav-btn').forEach(btn => {
  if (btn.dataset.page) btn.addEventListener('click', () => setPage(btn.dataset.page));
});

terapkanTema();
muatSnapshot().catch(e => showToast(e.message, true));
