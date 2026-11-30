'use strict';
/* MedDrop - antarmuka web (vanilla JS, tanpa library). Terhubung ke REST API dua arah MedDropServer. */

/* ============================== Util & Konstanta ============================== */
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const ic = (n, c = '') => `<svg class="ic ${c}" aria-hidden="true"><use href="#i-${n}"/></svg>`;
const fmtSuhu = (v) => Number(v).toFixed(1);
const BLOOD_RE = /^(a|b|ab|o)[+-]$/i;
const KODE_DARAH = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
const DIAGNOSIS_OPSI = ['Trauma Kecelakaan', 'Operasi Bedah', 'Anemia Berat', 'Perdarahan Persalinan', 'Gigitan Ular Berbisa'];
const RUANGAN_OPSI = ['IGD', 'Ruang Operasi (OK)', 'Rawat Inap', 'ICU'];
const PER_HAL = 10;

const ST = {
  T: 'TERSEDIA',
  B: 'DIBOOKING',
  K: 'SEDANG DALAM PENGIRIMAN',
  D: 'DITERIMA RS',
  P: 'RANTAI DINGIN PUTUS DI JALAN',
};
const REQ_ST = {
  M: 'MENUNGGU KONFIRMASI PMI/BDRS',
  K: 'SEDANG DALAM PENGIRIMAN',
  T: 'DITOLAK PMI/BDRS',
  D: 'DITERIMA RS',
  P: 'RANTAI DINGIN PUTUS DI JALAN',
};
const PERAN = {
  RS_LAB: 'Petugas RS / Laboratorium',
  PMI_BDRS: 'Petugas UTD PMI / BDRS',
  PETUGAS_IGD: 'Petugas RS / Laboratorium',
  PETUGAS_BDRS: 'Petugas UTD PMI / BDRS',
};
const LABEL = {
  golonganDarah: 'Golongan darah',
  rhesus: 'Rhesus',
  volumeMl: 'Volume (mL)',
  komponen: 'Komponen',
  jenisToksin: 'Jenis toksin',
  namaSerum: 'Nama serum',
  dosisVial: 'Dosis (vial)',
};
const telHref = (k) => 'tel:' + String(k).split('(')[0].replace(/[^\d+]/g, '');
const inisial = (n) => String(n || '?').split(/\s+/).filter(Boolean).slice(0, 2).map((x) => x[0]).join('').toUpperCase();
const debounce = (fn, ms) => { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; };
const siap = (p) => p.layakPakai && p.statusLogistik === ST.T;
const isRs = () => S.akun?.peran === 'RS_LAB';
const isPmi = () => S.akun?.peran === 'PMI_BDRS';
const sudahDisetujui = (st) => st === ST.K || st === ST.D || st === ST.P;
const TOKEN_KEY = 'meddrop_token';
const UNIT_PMI_CADANGAN = [
  'UTD PMI Kota Pusat', 'UTD PMI Pusat Jakarta', 'UTD PMI Kota Bandung', 'UTD PMI Kota Surabaya',
  'UTD PMI Kota Semarang', 'UTD PMI Kota Yogyakarta', 'UTD PMI Kota Medan', 'UTD PMI Kota Makassar',
  'UTD PMI Kota Denpasar', 'BDRS RSUD Dr. Sardjito', 'BDRS RSUD Cut Meutia', 'BDRS RSUP Fatmawati',
  'BDRS RSUD Harapan Kita', 'BDRS RSUD Dr. Soetomo', 'BDRS RSUD Tarakan', 'BDRS RSUP Dr. Kariadi',
];
function getToken() { try { return sessionStorage.getItem(TOKEN_KEY) || ''; } catch (e) { return ''; } }
function setToken(t) { try { if (t) sessionStorage.setItem(TOKEN_KEY, t); else sessionStorage.removeItem(TOKEN_KEY); } catch (e) {} }
function clearToken() { setToken(''); }
function cocokUnitSaya(unitPengirim) {
  const saya = (S.akun?.unitRs || '').trim().toLowerCase();
  const target = (unitPengirim || '').trim().toLowerCase();
  return !!saya && saya === target;
}
function hitungMenungguUnitSaya() {
  return S.permintaan.filter((r) => r.statusPermintaan === REQ_ST.M && cocokUnitSaya(r.unitPengirim)).length;
}

/* ============================== Stiker kaca (SVG) ============================== */
const STIKER = {
  cold: { t: 'COLD-CHAIN 1–8°C', i: 'snow', a: '#4DBBDB', b: '#117C9F' },
  bdrs: { t: 'BDRS / UTD PMI', i: 'hospital', a: '#4C95C9', b: '#1D5E8D' },
  aman: { t: 'AMAN 1–8°C', i: 'thermo', a: '#2DBB8C', b: '#12805B' },
  rusak: { t: 'SUHU RUSAK', i: 'warn', a: '#E35468', b: '#B01D31' },
  prio: { t: 'PRIORITAS O-', i: 'drop', a: '#E35468', b: '#B01D31' },
  verif: { t: 'TERVERIFIKASI', i: 'shield', a: '#38BDB2', b: '#0E8077' },
  tersedia: { t: 'TERSEDIA', i: 'check', a: '#2DBB8C', b: '#12805B' },
  dibooking: { t: 'DIBOOKING', i: 'lock', a: '#4C95C9', b: '#1D5E8D' },
  menunggu: { t: 'MENUNGGU KONFIRMASI', i: 'clock', a: '#EBA040', b: '#B86002' },
  kirim: { t: 'SEDANG DALAM PENGIRIMAN', i: 'truck', a: '#EBA040', b: '#B86002' },
  terima: { t: 'DITERIMA RS', i: 'hospital', a: '#4C7FA3', b: '#13334C' },
  putus: { t: 'RANTAI PUTUS', i: 'warn', a: '#E35468', b: '#B01D31' },
  ditolak: { t: 'DITOLAK PMI', i: 'x', a: '#E35468', b: '#B01D31' },
  blokir: { t: 'DIBLOKIR', i: 'x', a: '#E35468', b: '#B01D31' },
  reguler: { t: 'REGULER', i: 'doc', a: '#4C95C9', b: '#1D5E8D' },
  sos: { t: 'SOS CODE RED', i: 'siren', a: '#E35468', b: '#B01D31' },
};
const _ctx = document.createElement('canvas').getContext('2d');
const _lebar = new Map();
function lebarTeks(t) {
  if (!_lebar.has(t)) {
    _ctx.font = '700 11px "Plus Jakarta Sans","Segoe UI",sans-serif';
    _lebar.set(t, _ctx.measureText(t).width + t.length * 0.3);
  }
  return _lebar.get(t);
}
function pasangGradien() {
  const defs = Object.entries(STIKER).map(([k, d]) =>
    `<linearGradient id="g-${k}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${d.a}"/><stop offset="1" stop-color="${d.b}"/></linearGradient>`).join('')
    + '<linearGradient id="g-gloss" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".82"/><stop offset="1" stop-color="#fff" stop-opacity=".06"/></linearGradient>';
  $('#defs').innerHTML = defs;
}
function stiker(kind, teksUbah) {
  const d = STIKER[kind] || STIKER.verif;
  const t = teksUbah || d.t;
  const w = Math.ceil(lebarTeks(t)) + 46;
  return `<svg class="stk" width="${w}" height="26" viewBox="0 0 ${w} 26" role="img" aria-label="${esc(t)}">
    <rect x=".75" y=".75" width="${w - 1.5}" height="24.5" rx="12.25" fill="url(#g-${kind})" stroke="${d.b}" stroke-width="1"/>
    <rect x="2" y="1.8" width="${w - 4}" height="11" rx="5.5" fill="url(#g-gloss)"/>
    <rect x="1.7" y="1.7" width="${w - 3.4}" height="22.6" rx="11.3" fill="none" stroke="#fff" stroke-opacity=".6" stroke-width="1"/>
    <use href="#i-${d.i}" x="10" y="6" width="14" height="14" fill="none" stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>
    <text x="30" y="17" font-size="11" font-weight="700" fill="#fff" letter-spacing=".02em">${esc(t)}</text></svg>`;
}
function stikerStatus(p, pendek) {
  if (p.statusLogistik === ST.P) return stiker('putus', pendek ? 'RANTAI PUTUS' : 'RANTAI DINGIN PUTUS');
  if (!p.layakPakai && p.statusLogistik === ST.T) return stiker('blokir');
  if (p.statusLogistik === ST.B) return stiker('dibooking');
  if (p.statusLogistik === ST.K) return stiker('kirim', pendek ? 'DALAM KIRIM' : null);
  if (p.statusLogistik === ST.D) return stiker('terima');
  return stiker('tersedia');
}
function stikerReq(r, pendek) {
  switch (r.statusPermintaan) {
    case REQ_ST.M: return stiker('menunggu', pendek ? 'MENUNGGU' : 'MENUNGGU KONFIRMASI');
    case REQ_ST.K: return stiker('kirim', pendek ? 'DALAM KIRIM' : null);
    case REQ_ST.D: return stiker('terima');
    case REQ_ST.T: return stiker('ditolak');
    case REQ_ST.P: return stiker('putus', pendek ? 'RANTAI PUTUS' : 'RANTAI DINGIN PUTUS');
    default: return stiker('verif', r.statusPermintaan);
  }
}
function gauge(s) {
  const lo = -2, hi = 14, ok = s >= 1 && s <= 8;
  const pos = Math.max(0, Math.min(100, ((s - lo) / (hi - lo)) * 100));
  return `<div class="gauge" title="Rentang aman 1–8 °C"><i class="g-safe" style="left:${((1 - lo) / (hi - lo)) * 100}%;width:${(7 / (hi - lo)) * 100}%"></i><b class="${ok ? 'ok' : 'bad'}" style="left:${pos}%"></b></div>`;
}

/* ============================== State & API ============================== */
const S = {
  akun: null, route: '', params: {}, page: null, online: true, polling: false,
  stok: [], ring: {}, logs: [], permintaan: [],
  pub: { q: '', jenis: '', status: '', kode: '', data: [], ring: null, units: null, hal: 1 },
  sf: { q: '', jenis: '', status: '', unit: '', hal: 1 }, sel: null,
  dispatch: { mode: 'reguler', hasil: null, unitId: '' },
  dispatchPrefill: null,
  pmiFilter: 'saya',
  pmiStatus: '',
  sos: { aktif: false, info: '' },
  sj: { id: null, data: null, error: '', sig: '' },
  logtab: 'aktif',
};

async function api(path, opt = {}) {
  const o = { method: opt.method || 'GET', headers: {}, credentials: 'same-origin' };
  const tok = getToken();
  if (tok) o.headers.Authorization = 'Bearer ' + tok;
  if (opt.body !== undefined) { o.headers['Content-Type'] = 'application/json'; o.body = JSON.stringify(opt.body); }
  let res;
  try { res = await fetch(path, o); } catch (e) { setOnline(false); throw new Error('Tidak dapat terhubung ke server MedDrop. Pastikan aplikasi Java masih berjalan.'); }
  setOnline(true);
  let data = {};
  try { data = await res.json(); } catch (e) { /* body kosong */ }
  if (res.status === 401 && S.akun && path !== '/api/auth/login') sesiBerakhir();
  return { ok: res.ok, status: res.status, data };
}
const pesanErr = (r) => (r.data && (r.data.error || r.data.pesan)) || 'Terjadi kesalahan (kode ' + r.status + ')';

function toast(msg, type = 'info', judul) {
  const judulDef = { ok: 'Berhasil', err: 'Gagal', warn: 'Perhatian', info: 'Informasi' }[type];
  const el = document.createElement('div');
  el.className = 'toast t-' + type;
  el.setAttribute('role', 'status');
  el.innerHTML = `${ic({ ok: 'check', err: 'x', warn: 'warn', info: 'info' }[type])}<div><b>${esc(judul || judulDef)}</b><span>${esc(msg)}</span></div><button type="button" aria-label="Tutup">${ic('x')}</button>`;
  const tutup = () => el.remove();
  el.querySelector('button').onclick = tutup;
  $('#toasts').appendChild(el);
  setTimeout(tutup, type === 'err' || type === 'warn' ? 7000 : 4500);
}

function setOnline(v) {
  if (S.online === v) return;
  S.online = v;
  const el = $('#online');
  if (el) { el.classList.toggle('off', !v); el.querySelector('em').textContent = v ? 'Server tersambung' : 'Server terputus'; }
}

/* ============================== Data & Sync ============================== */
async function muatMe() {
  if (!getToken()) { S.akun = null; return; }
  try {
    const r = await api('/api/auth/me');
    S.akun = r.data.loggedIn ? r.data.akun : null;
    if (!S.akun) clearToken();
  } catch (e) { S.akun = null; }
}
async function muatStok(diam = false) {
  try {
    const r = await api('/api/stok');
    if (r.ok) { S.stok = r.data.data || []; S.ring = r.data.ringkasan || {}; }
  } catch (e) { /* offline: dipantau setOnline */ }
  if (!diam) {
    S.page?.update?.();
    updateChrome();
  }
}
async function muatPermintaan(diam = false) {
  if (!S.akun) { S.permintaan = []; return; }
  try {
    const r = await api('/api/permintaan');
    if (r.ok) {
      S.permintaan = r.data.data || [];
      if (r.data.ringkasan) S.ring = r.data.ringkasan;
    }
  } catch (e) { /* abaikan */ }
  if (!diam) {
    S.page?.update?.();
    updateChrome();
  }
}
async function muatLog() {
  try {
    const r = await api('/api/logs');
    if (r.ok) S.logs = r.data.logs || [];
  } catch (e) { /* abaikan */ }
  tampilLog();
}
async function muatSemuaPetugas(hanyaJikaBerubah = false) {
  const sigLama = hanyaJikaBerubah ? JSON.stringify([S.stok, S.permintaan, S.ring]) : '';
  await Promise.all([muatStok(true), muatPermintaan(true), muatLog()]);
  if (hanyaJikaBerubah && JSON.stringify([S.stok, S.permintaan, S.ring]) === sigLama) {
    return;
  }
  S.page?.update?.();
  updateChrome();
}
function sesiBerakhir() {
  clearToken();
  S.akun = null; S.sos.aktif = false; S.permintaan = [];
  toast('Sesi petugas berakhir. Silakan masuk kembali.', 'warn');
  location.hash = '#/masuk';
}
function filterStok(list, f) {
  const q = (f.q || '').trim().toLowerCase();
  const kodeTyped = BLOOD_RE.test(q) ? q.toUpperCase() : (f.kode || '');
  return list.filter((p) => {
    const teks = [p.id, p.info, p.unitPengirim, p.kontak, p.kode, p.statusLogistik, p.rsTujuan, p.idPermintaanAktif].join(' ').toLowerCase();
    if (kodeTyped) { if (p.kode.toUpperCase() !== kodeTyped) return false; } else if (q && !teks.includes(q)) return false;
    if (f.jenis && p.jenis !== f.jenis) return false;
    if (f.unit && p.unitPengirim !== f.unit) return false;
    switch (f.status) {
      case 'READY': return siap(p);
      case 'DIBOOKING': return p.statusLogistik === ST.B;
      case 'DITOLAK': return !p.layakPakai;
      case 'DALAM_KIRIM': return p.statusLogistik === ST.K;
      case 'DITERIMA': return p.statusLogistik === ST.D;
      case 'RANTAI_PUTUS': return p.statusLogistik === ST.P;
      default: return true;
    }
  });
}
const urutStok = (a, b) => rank(a) - rank(b) || a.id.localeCompare(b.id);
const rank = (p) => (siap(p) ? 0 : p.layakPakai ? 1 : 2);

/* ============================== Chrome: navbar, sidebar, pita SOS ============================== */
function renderNav() {
  const r = S.route;
  const kanan = S.akun
    ? `<a class="btn btn-ghost btn-sm" href="#/dashboard">${ic('grid')}Command Center</a>
       <button type="button" class="chip-akun" data-act="bukaProfil" title="Lihat &amp; Edit Profil" aria-label="Lihat dan Edit Profil"><span class="avatar">${esc(inisial(S.akun.namaLengkap))}</span><div><b>${esc(S.akun.namaLengkap)}</b><small>${esc(PERAN[S.akun.peran] || S.akun.peran)} · ${esc(S.akun.unitRs)}</small></div></button>
       <button class="btn btn-ghost btn-sm" data-act="logout">${ic('logout')}Keluar</button>`
    : `<a class="btn btn-ghost" href="#/masuk">${ic('lock')}Masuk Petugas</a><a class="btn btn-primary" href="#/daftar">Daftar Unit</a>`;
  $('#nav').innerHTML = `<div class="nav-in">
    <a class="brand" href="#/"><img src="assets/logo.svg" alt=""><span><b>MedDrop</b><small>Radar Stok Darah &amp; Serum</small></span></a>
    <nav class="nav-links" aria-label="Navigasi utama"><a href="#/" class="${r === '' ? 'on' : ''}">Radar Stok</a><a href="#/alur" class="${r === 'alur' ? 'on' : ''}">Alur Darurat</a></nav>
    <div class="nav-right"><span class="online ${S.online ? '' : 'off'}" id="online"><i></i><em>${S.online ? 'Server tersambung' : 'Server terputus'}</em></span>${kanan}</div></div>`;
}
function menuPeran() {
  if (isPmi()) {
    return [
      ['dashboard', 'Dashboard', 'grid'],
      ['permintaan', 'Permintaan Masuk (e-Blangko)', 'inbox'],
      ['stok', 'Manajemen Stok', 'box'],
      ['logistik', 'Pelacakan Logistik', 'truck'],
    ];
  }
  return [
    ['dashboard', 'Dashboard', 'grid'],
    ['stok', 'Manajemen Stok', 'box'],
    ['dispatch', 'Smart Dispatch (e-Blangko)', 'siren'],
    ['logistik', 'Pelacakan Logistik', 'truck'],
  ];
}
function shell(aktif, isi) {
  const nav = menuPeran().map(([k, t, i]) => {
    const badge = k === 'permintaan'
      ? '<span class="cnt ruby" data-cnt="menungguKonfirmasi" hidden></span>'
      : k === 'stok'
        ? '<span class="cnt" data-cnt="total"></span>'
        : k === 'logistik'
          ? '<span class="cnt amber" data-cnt="dalamKirim" hidden></span>'
          : '';
    return `<a href="#/${k}" class="${k === aktif ? 'on' : ''}">${ic(i)}<span>${t}</span>${badge}</a>`;
  }).join('');
  const labelMode = isPmi() ? 'Mode Penyedia (PMI/BDRS)' : 'Mode Pemohon (RS/Lab)';
  return `<div class="shell"><aside class="side glass" aria-label="Menu petugas"><div class="lbl">${labelMode}</div>${nav}<hr><a href="#/">${ic('radar')}Portal Publik</a></aside><div class="main">${isi}</div></div>`;
}
function updateChrome() {
  $$('[data-cnt]').forEach((el) => {
    const key = el.dataset.cnt;
    const v = key === 'menungguKonfirmasi' && isPmi() ? hitungMenungguUnitSaya() : S.ring[key];
    el.textContent = v ?? '';
    if (key === 'dalamKirim' || key === 'menungguKonfirmasi') el.hidden = !v;
  });
  updateRibbon();
}
function updateRibbon() {
  const rib = $('#sos-ribbon');
  const sosMasukList = isPmi() ? S.permintaan.filter((r) => r.sos && r.statusPermintaan === REQ_ST.M && cocokUnitSaya(r.unitPengirim)) : [];
  const sosMasuk = sosMasukList.length > 0;
  const tampil = !!S.akun && (S.sos.aktif || sosMasuk);
  rib.hidden = !tampil;
  if (tampil) {
    if (sosMasuk && isPmi()) {
      rib.innerHTML = `<div class="rib-in">${stiker('sos')}<span class="rib-t"><b>PERINGATAN VISUAL SOS CODE RED:</b> Ada <b>${sosMasukList.length}</b> e-Blangko darurat untuk unit <b>${esc(S.akun.unitRs)}</b> menunggu konfirmasi Anda.</span><a class="btn btn-danger btn-sm" href="#/permintaan">Tinjau Permintaan Masuk</a></div>`;
    } else {
      rib.innerHTML = `<div class="rib-in">${stiker('sos')}<span class="rib-t"><b>MODE SOS CODE RED AKTIF.</b> Prioritas pengiriman tertinggi, stok O- dan armada tercepat disiagakan.${S.sos.info ? ' Pasien: ' + esc(S.sos.info) : ''}</span><button class="btn btn-danger btn-sm" data-act="sosOff">Matikan Mode SOS</button></div>`;
    }
  }
  document.documentElement.style.setProperty('--rib-h', tampil ? rib.offsetHeight + 'px' : '0px');
  $('#o-panel')?.classList.toggle('sos-glow', S.sos.aktif);
  if (S.route === 'stok') renderTabelStok();
}

/* ============================== Komponen Bersama ============================== */
function kartuStok(p) {
  const prio = p.kode === 'O-' && siap(p);
  return `<article class="stok ${p.layakPakai ? '' : 'is-bad'}">
    <header><span class="id">${esc(p.id)}</span><div class="stk-row">${prio ? stiker('prio') : ''}${p.layakPakai ? stiker('aman') : stiker('rusak')}</div></header>
    <h3>${esc(p.info)}</h3>
    <div class="meta"><div>${ic('hospital')}<span>${esc(p.unitPengirim)}</span></div><div>${ic('phone')}<a href="${telHref(p.kontak)}">${esc(p.kontak)}</a></div></div>
    <div class="temp"><span class="t-val ${p.layakPakai ? 'ok' : 'bad'}">${fmtSuhu(p.suhu)} °C</span>${gauge(p.suhu)}</div>
    <footer>${stikerStatus(p)}</footer>
    ${p.layakPakai ? '' : '<p class="note-bad">Ditolak: suhu di luar 1–8 °C. Stok ini tidak boleh didistribusikan.</p>'}
  </article>`;
}
const kosong = (judul, teks, aksi = '') => `<div class="empty">${ic('search')}<h3>${esc(judul)}</h3><p>${esc(teks)}</p>${aksi}</div>`;

function stepper(p) {
  if (p.statusLogistik === ST.P) {
    return `<ol class="steps steps-4" aria-label="Progres pengiriman"><li class="done">DIBOOKING</li><li class="done">DISETUJUI<br>PMI/BDRS</li><li class="done">DALAM<br>PENGIRIMAN</li><li class="fail">RANTAI DINGIN<br>PUTUS</li></ol>`;
  }
  const idx = p.statusLogistik === ST.D ? 3 : p.statusLogistik === ST.K ? 2 : p.statusLogistik === ST.B ? 1 : 0;
  const cls = (n) => (n < idx || (idx === 3 && n === 3) ? 'done' : n === idx ? 'cur' : '');
  return `<ol class="steps steps-4" aria-label="Progres pengiriman"><li class="${idx === 0 ? 'done' : 'done'}">TERSEDIA</li><li class="${cls(1)}">DIBOOKING</li><li class="${cls(2)}">DALAM<br>PENGIRIMAN</li><li class="${cls(3)}">DITERIMA RS</li></ol>`;
}
function stepperReq(r) {
  const st = r.statusPermintaan;
  if (st === REQ_ST.T) {
    return `<ol class="steps steps-4" aria-label="Progres e-Blangko"><li class="done">E-BLANGKO<br>DIAJUKAN</li><li class="fail">DITOLAK<br>PMI/BDRS</li><li>DALAM<br>PENGIRIMAN</li><li>DITERIMA RS</li></ol>`;
  }
  if (st === REQ_ST.P) {
    return `<ol class="steps steps-4" aria-label="Progres e-Blangko"><li class="done">E-BLANGKO<br>DIAJUKAN</li><li class="done">DISETUJUI<br>PMI/BDRS</li><li class="done">DALAM<br>PENGIRIMAN</li><li class="fail">RANTAI DINGIN<br>PUTUS</li></ol>`;
  }
  const idx = st === REQ_ST.D ? 3 : st === REQ_ST.K ? 2 : 1;
  const cls = (n) => (n < idx || (idx === 3 && n === 3) ? 'done' : n === idx ? 'cur' : '');
  return `<ol class="steps steps-4" aria-label="Progres e-Blangko"><li class="done">E-BLANGKO<br>DIAJUKAN</li><li class="${cls(1)}">MENUNGGU<br>PMI/BDRS</li><li class="${cls(2)}">DALAM<br>PENGIRIMAN</li><li class="${cls(3)}">DITERIMA RS</li></ol>`;
}

/* ---------- Log radar ---------- */
const LOG_RE = /^\[(\d\d:\d\d:\d\d)\](\s*)(?:\[([^\]]+)\])?\s?(.*)$/;
function tagClass(tag) {
  if (/SOS|DITOLAK|DONOR|PROTOKOL|RUSAK|PUTUS/.test(tag)) return 'tg-r';
  if (/DISETUJUI|DITERIMA|STOK BARU/.test(tag)) return 'tg-g';
  if (/PERINGATAN|CEGAH|DIBOOKING/.test(tag)) return 'tg-a';
  return 'tg-b';
}
function tampilLog() {
  const sig = S.logs.length ? S.logs.join('\n') : '__EMPTY__';
  $$('.term[data-term]').forEach((box) => {
    if (box.dataset.sig === sig) return;
    box.dataset.sig = sig;
    const dekat = box.scrollHeight - box.scrollTop - box.clientHeight < 40;
    box.innerHTML = S.logs.length ? S.logs.map((l) => {
      const m = LOG_RE.exec(l);
      if (!m) return `<div class="ln">${esc(l)}</div>`;
      const sub = !m[3] && m[2].length > 1;
      return `<div class="ln ${sub ? 'sub' : ''}"><span class="tm">${m[1]}</span>${m[3] ? `<span class="tag ${tagClass(m[3])}">${esc(m[3])}</span>` : ''}<span>${esc(m[4])}</span></div>`;
    }).join('') : '<div class="ln"><span class="tm">--:--:--</span><span>Belum ada aktivitas.</span></div>';
    if (dekat) box.scrollTop = box.scrollHeight;
  });
}
const logPanel = (judul) => `<section class="glass card"><div class="card-h"><h2>${ic('term')} ${judul}</h2><button class="btn btn-ghost btn-sm" data-act="clearLog">Bersihkan Log</button></div><div class="term" data-term role="log" aria-live="polite"></div></section>`;

/* ============================== Halaman: Portal Publik ============================== */
const ALUR = [
  ['Hubungi 119 atau IGD terdekat', 'Sebutkan lokasi, jumlah korban, dan kondisi. Jangan memindahkan korban cedera berat tanpa arahan tenaga medis.'],
  ['Amankan korban', 'Tekan luka perdarahan dengan kain bersih. Pada gigitan ular: tenangkan korban, imobilisasi anggota gerak, jangan mengiris atau menghisap luka.'],
  ['Cek stok aman di radar ini', 'Pilih golongan darah atau jenis serum. Hanya stok bertanda AMAN 1–8°C yang layak; stok SUHU RUSAK ditolak sistem.'],
  ['Ajukan e-Blangko & konfirmasi PMI', 'Petugas RS/Lab mengajukan e-Blangko lewat Command Center, disetujui UTD PMI/BDRS, lalu suhu tiba diverifikasi ulang saat barang sampai.'],
];
function pageHome() {
  const chips = KODE_DARAH.concat(['Neurotoksin', 'Hemotoksin']).map((k) => `<button type="button" class="chip ${k === 'O-' ? 'red' : ''}" data-act="pubKode" data-kode="${k}">${k}</button>`).join('');
  return {
    html: `<section class="hero container"><div class="hero-copy">
        <div class="stk-row">${stiker('cold')}${stiker('bdrs')}${stiker('verif')}</div>
        <h1>Cek stok darah dan serum anti-bisa yang <em>aman</em>, saat setiap menit berarti.</h1>
        <p class="lead">Radar publik ini menampilkan stok darah dan serum anti-bisa di BDRS RSUD dan UTD PMI lengkap dengan status rantai dingin 1–8 °C. Tidak perlu masuk untuk mencari.</p>
        <div class="row"><button class="btn btn-primary btn-lg" data-act="scrollTo" data-to="radar">${ic('search')}Cek Stok Sekarang</button><a class="btn btn-ghost btn-lg" href="#/masuk">${ic('lock')}Masuk Petugas</a></div>
        <div class="hero-stats" id="hero-stats"></div></div>
        <div class="hero-art"><img src="assets/emblem-cold-chain.svg" alt="Emblem rantai dingin 1 sampai 8 derajat Celsius"></div></section>
      <section id="radar" class="container sect"><div class="sect-h"><h2>Radar Cek Stok</h2><p>Ketik golongan darah (misalnya O-), jenis serum, atau nama BDRS / UTD PMI. Hasil diperbarui langsung dari server.</p></div>
        <div class="glass radar-ctl"><label class="search">${ic('search')}<input type="search" data-input="pubQ" placeholder="Cari golongan darah, jenis serum, atau nama BDRS / UTD PMI" autocomplete="off" aria-label="Cari stok"></label>
          <div class="seg" role="group" aria-label="Jenis pasokan"><button class="seg-b on" data-act="pubJenis" data-v="">Semua</button><button class="seg-b" data-act="pubJenis" data-v="DARAH">Darah</button><button class="seg-b" data-act="pubJenis" data-v="SERUM">Serum</button></div>
          <select class="ctl" data-input="pubStatus" aria-label="Filter status"><option value="">Semua status</option><option value="READY">Siap dikirim &amp; suhu aman</option><option value="DITOLAK">Ditolak (suhu rusak)</option></select></div>
        <div class="chips" id="chips">${chips}</div>
        <div class="pub-sum" id="pub-sum"></div><div class="grid-cards" id="pub-hasil"></div><div id="pub-pager"></div></section>
      <section id="alur" class="container sect"><div class="sect-h"><h2>Alur Cepat Penanganan Darurat</h2><p>Langkah singkat untuk penolong dan keluarga pasien sambil menunggu bantuan medis.</p></div>
        <div class="alur">${ALUR.map((a, i) => `<div class="glass alur-i"><div class="no">${i + 1}</div><h3>${a[0]}</h3><p>${a[1]}</p></div>`).join('')}</div>
        <p class="disclaimer">${ic('info')}<span>Informasi ini bersifat umum dan bukan pengganti penanganan tenaga medis. Selalu utamakan arahan petugas kesehatan.</span></p></section>
      <footer class="footer container">MedDrop Command Center · Proyek Praktikum Pemrograman Berorientasi Objek</footer>`,
    mount() { syncChips(); cariPublik(); },
    update() { cariPublik(); },
  };
}
function syncChips() {
  const k = BLOOD_RE.test(S.pub.q.trim()) ? S.pub.q.trim().toUpperCase() : S.pub.kode;
  $$('#chips .chip').forEach((c) => c.classList.toggle('on', c.dataset.kode === k));
  $$('[data-act="pubJenis"]').forEach((b) => b.classList.toggle('on', b.dataset.v === S.pub.jenis));
}
async function cariPublik(hanyaJikaBerubah = false) {
  if (S.route !== '' && S.route !== 'alur') return;
  const p = S.pub;
  const q = BLOOD_RE.test(p.q.trim()) ? '' : p.q.trim();
  const qs = new URLSearchParams({ q, jenis: p.jenis, status: p.status }).toString();
  try {
    const r = await api('/api/stok?' + qs);
    if (!r.ok) return;
    const baru = JSON.stringify([r.data.data || [], r.data.ringkasan || null]);
    if (hanyaJikaBerubah && p._sig === baru && $('#pub-hasil')?.children.length) return;
    p._sig = baru;
    p.data = r.data.data || []; p.ring = r.data.ringkasan || p.ring;
  } catch (e) { $('#pub-hasil') && ($('#pub-hasil').innerHTML = `<div class="glass card" style="grid-column:1/-1">${kosong('Server tidak terhubung', e.message)}</div>`); return; }
  renderPublik();
}
function renderPager(el, target, hal, totalHal, dari, sampai, total) {
  if (!el) return;
  if (!total) { el.innerHTML = ''; return; }
  el.innerHTML = `<div class="glass pager">
    <span class="pager-info">Halaman <b class="mono">${hal}</b> dari <b class="mono">${totalHal}</b> <span class="mono">(${dari}–${sampai} dari ${total} stok)</span></span>
    <div class="row">
      <button type="button" class="btn btn-ghost btn-sm" data-act="pager" data-target="${target}" data-hal="${hal - 1}" ${hal <= 1 ? 'disabled' : ''}>Sebelumnya</button>
      <button type="button" class="btn btn-ghost btn-sm" data-act="pager" data-target="${target}" data-hal="${hal + 1}" ${hal >= totalHal ? 'disabled' : ''}>Berikutnya</button>
    </div>
  </div>`;
}
function renderPublik() {
  const p = S.pub;
  const hasil = filterStok(p.data, { kode: p.kode, q: p.q.trim() && BLOOD_RE.test(p.q.trim()) ? p.q : '' }).sort(urutStok);
  const box = $('#pub-hasil');
  if (!box) return;
  const totalHal = Math.max(1, Math.ceil(hasil.length / PER_HAL));
  p.hal = Math.min(Math.max(1, p.hal || 1), totalHal);
  const awal = (p.hal - 1) * PER_HAL;
  const halaman = hasil.slice(awal, awal + PER_HAL);
  const aman = hasil.filter(siap).length, rusak = hasil.filter((x) => !x.layakPakai).length;
  $('#pub-sum').innerHTML = `<span>Ditemukan <b class="mono">${hasil.length}</b> stok:</span><span><b class="mono">${aman}</b> siap &amp; aman</span><span>·</span><span><b class="mono">${rusak}</b> ditolak suhu</span>`;
  box.innerHTML = halaman.length ? halaman.map(kartuStok).join('')
    : `<div class="glass card" style="grid-column:1/-1">${kosong('Tidak ada stok yang cocok', 'Coba kata kunci lain atau hapus filter. Bila darurat, hubungi 119 atau IGD terdekat.', '<button class="btn btn-ghost" data-act="pubReset">Reset pencarian</button>')}</div>`;
  renderPager($('#pub-pager'), 'pub', p.hal, totalHal, awal + 1, Math.min(awal + PER_HAL, hasil.length), hasil.length);
  const r = p.ring;
  if (r && $('#hero-stats')) {
    const units = new Set(p.data.map((x) => x.unitPengirim)).size;
    if (!p.q && !p.jenis && !p.status) p.units = units;
    $('#hero-stats').innerHTML = [[r.ready, 'Stok siap &amp; aman'], [r.ditolak, 'Ditolak suhu'], [p.units ?? (units || '-'), 'Unit BDRS / UTD']].map(([n, t]) => `<div class="glass mini-stat"><b>${n ?? '-'}</b><span>${t}</span></div>`).join('');
  }
  syncChips();
}

/* ============================== Halaman: Masuk & Daftar ============================== */
function daftarUnitPmi() {
  const set = new Set(S.stok.length ? S.stok.map((p) => p.unitPengirim).filter(Boolean) : UNIT_PMI_CADANGAN);
  set.add('UTD PMI Kota Pusat');
  const arr = Array.from(set).sort((a, b) => a.localeCompare(b));
  const idx = arr.indexOf('UTD PMI Kota Pusat');
  if (idx > 0) { arr.splice(idx, 1); arr.unshift('UTD PMI Kota Pusat'); }
  return arr;
}
function isiUnitPmiDaftar() {
  const sel = $('#r-unit-select');
  if (!sel) return;
  const prev = sel.value;
  const units = daftarUnitPmi();
  sel.innerHTML = units.map((u) => `<option value="${esc(u)}">${esc(u)}</option>`).join('')
    + '<option value="__BARU__">Input Nama Unit Baru</option>';
  if (prev && (prev === '__BARU__' || units.includes(prev))) sel.value = prev;
}
function syncPeranDaftar() {
  const peran = $('#r-peran')?.value;
  const pmi = peran === 'PMI_BDRS';
  const grpSel = $('#r-unit-pmi-wrap');
  const inp = $('#r-unit');
  const sel = $('#r-unit-select');
  const lbl = $('#r-unit-lbl');
  if (!grpSel || !inp || !sel) return;
  grpSel.hidden = !pmi;
  const butuhInput = !pmi || sel.value === '__BARU__';
  inp.hidden = !butuhInput;
  if (lbl) lbl.hidden = !butuhInput;
  if (lbl) lbl.textContent = pmi ? 'Nama unit PMI / BDRS baru' : 'Nama unit RS / IGD';
  inp.placeholder = pmi ? 'contoh: UTD PMI Kota Baru / BDRS RSUD ...' : 'contoh: IGD RSUD Kota Harapan';
}
function pageAuth() {
  const daftar = S.route === 'daftar';
  const demo = `<div class="divider">atau</div><div class="demo-box">
      <p>Mode presentasi split-screen: masuk otomatis dengan 1 klik tanpa mengetik akun.</p>
      <div class="demo-grid">
        <button type="button" class="btn btn-ok" data-act="demo" data-peran="RS_LAB">${ic('pulse')}1-Klik Demo Petugas RS / Lab</button>
        <button type="button" class="btn btn-navy" data-act="demo" data-peran="PMI_BDRS">${ic('hospital')}1-Klik Demo Petugas UTD PMI / BDRS</button>
      </div>
    </div>`;
  const formMasuk = `<form data-form="login" novalidate><div id="auth-err"></div>
      <div class="field"><label for="l-user">Username</label><input id="l-user" name="username" autocomplete="username" placeholder="contoh: demo_rs atau demo_pmi" required></div>
      <div class="field"><label for="l-pass">Password</label><input id="l-pass" name="password" type="password" autocomplete="current-password" placeholder="Password petugas" required></div>
      <button class="btn btn-primary btn-lg btn-block" type="submit">${ic('lock')}Masuk</button></form>${demo}`;
  const formDaftar = `<form data-form="register" novalidate><div id="auth-err"></div>
      <div class="field"><label for="r-nama">Nama lengkap petugas</label><input id="r-nama" name="namaLengkap" autocomplete="name" placeholder="contoh: dr. Dewi Lestari" required></div>
      <div class="row-2"><div class="field"><label for="r-kontak">Kontak unit</label><input id="r-kontak" name="kontak" inputmode="tel" placeholder="0812-0000-0000" required></div>
        <div class="field"><label for="r-peran">Peran</label><select id="r-peran" name="peran">
          <option value="RS_LAB">Petugas RS / Laboratorium (Pemohon)</option>
          <option value="PMI_BDRS">Petugas UTD PMI / BDRS (Penyedia Stok)</option>
        </select></div></div>
      <div class="field" id="r-unit-pmi-wrap" hidden><label for="r-unit-select">Pilih Unit PMI / BDRS Penyedia</label><select id="r-unit-select" name="unitPmiSelect"></select><span class="hint">Gabung dengan unit yang sudah memiliki stok atau pilih "Input Nama Unit Baru".</span></div>
      <div class="field"><label for="r-unit" id="r-unit-lbl">Nama unit RS / IGD</label><input id="r-unit" name="unitRs" placeholder="contoh: IGD RSUD Kota Harapan" required></div>
      <div class="row-2"><div class="field"><label for="r-user">Username</label><input id="r-user" name="username" autocomplete="username" placeholder="huruf kecil, 3-20 karakter" required></div>
        <div class="field"><label for="r-pass">Password</label><input id="r-pass" name="password" type="password" autocomplete="new-password" placeholder="minimal 6 karakter" required></div></div>
      <button class="btn btn-primary btn-lg btn-block" type="submit">${ic('plus')}Daftarkan Unit &amp; Masuk</button></form>`;
  return {
    html: `<div class="auth-wrap"><div class="glass auth"><div class="stk-row" style="margin-bottom:.8rem">${stiker('bdrs')}${stiker('verif')}</div>
      <h1>${daftar ? 'Daftar Unit RS / PMI Baru' : 'Masuk Petugas MedDrop'}</h1>
      <p class="sub">${daftar ? 'Registrasi akun pemohon RS/Lab atau penyedia stok UTD PMI/BDRS.' : 'Akses Command Center sesuai peran pemohon RS/Lab atau penyedia stok UTD PMI/BDRS.'}</p>
      <div class="tabs"><a href="#/masuk" class="${daftar ? '' : 'on'}">Masuk</a><a href="#/daftar" class="${daftar ? 'on' : ''}">Daftar Unit Baru</a></div>
      ${daftar ? formDaftar : formMasuk}<p class="disclaimer" style="margin-top:1rem">${ic('info')}<span>Password disimpan di server sebagai hash (salt + SHA-256), tidak pernah dalam bentuk teks biasa.</span></p></div></div>`,
    async mount() {
      if (!daftar) return;
      isiUnitPmiDaftar();
      syncPeranDaftar();
      if (!S.stok.length) {
        try {
          const r = await api('/api/stok');
          if (r.ok && r.data.data) { S.stok = r.data.data; isiUnitPmiDaftar(); syncPeranDaftar(); }
        } catch (e) { /* abaikan */ }
      }
    },
  };
}
function setBusy(f, v) {
  $$('button[type="submit"],[data-act="demo"]', f.closest('.auth') || f).forEach((b) => { b.disabled = v; b.classList.toggle('busy', v); });
}
async function masukSukses(akun, pesan, token) {
  if (token) setToken(token);
  S.akun = akun;
  await muatSemuaPetugas();
  toast(pesan, 'ok', 'Selamat datang');
  location.hash = '#/dashboard';
}
async function doLogin(f) {
  setBusy(f, true);
  try {
    const r = await api('/api/auth/login', { method: 'POST', body: { username: f.elements.username.value, password: f.elements.password.value } });
    if (r.ok) await masukSukses(r.data.akun, 'Masuk sebagai ' + r.data.akun.namaLengkap + '.', r.data.token);
    else $('#auth-err').innerHTML = `<div class="form-err" role="alert">${esc(pesanErr(r))}</div>`;
  } catch (e) { $('#auth-err').innerHTML = `<div class="form-err">${esc(e.message)}</div>`; }
  setBusy(f, false);
}
async function doRegister(f) {
  setBusy(f, true);
  const e = f.elements;
  const unitRs = e.peran.value === 'PMI_BDRS' && e.unitPmiSelect && e.unitPmiSelect.value !== '__BARU__'
    ? e.unitPmiSelect.value
    : e.unitRs.value;
  try {
    const r = await api('/api/auth/register', { method: 'POST', body: { username: e.username.value, password: e.password.value, namaLengkap: e.namaLengkap.value, unitRs, kontak: e.kontak.value, peran: e.peran.value } });
    if (r.ok) await masukSukses(r.data.akun, 'Unit ' + r.data.akun.unitRs + ' berhasil terdaftar.', r.data.token);
    else $('#auth-err').innerHTML = `<div class="form-err" role="alert">${esc(pesanErr(r))}</div>`;
  } catch (err) { $('#auth-err').innerHTML = `<div class="form-err">${esc(err.message)}</div>`; }
  setBusy(f, false);
}
async function doDemo(btn) {
  const box = btn.closest('.auth');
  const peran = btn.dataset.peran || 'RS_LAB';
  setBusy(box, true);
  try {
    const r = await api('/api/auth/login', { method: 'POST', body: { demo: true, peran } });
    if (r.ok) await masukSukses(r.data.akun, 'Masuk demo sebagai ' + r.data.akun.namaLengkap + '.', r.data.token);
    else toast(pesanErr(r), 'err');
  } catch (e) { toast(e.message, 'err'); }
  setBusy(box, false);
}

/* ---------- Modal Profil & Edit Data Petugas ---------- */
function bukaModalProfil() {
  const a = S.akun;
  if (!a) return;
  const pmi = isPmi();
  const badgePeran = pmi ? stiker('bdrs', 'Petugas UTD PMI / BDRS') : stiker('verif', 'Petugas RS / Laboratorium');
  $('#modal-root').innerHTML = `<div class="overlay" data-act="tutupModal"><div class="glass modal" role="dialog" aria-modal="true" aria-labelledby="m-prof-j">
    <div class="modal-h"><h2 id="m-prof-j">Profil Petugas</h2><button class="x" data-act="tutupModalBtn" aria-label="Tutup">${ic('x')}</button></div>
    <div class="prof-head">
      <div class="prof-av">${esc(inisial(a.namaLengkap))}</div>
      <div class="prof-meta">
        <h3>${esc(a.namaLengkap)}</h3>
        <span class="prof-user">@${esc(a.username)}</span>
        <div class="stk-row">${badgePeran}</div>
      </div>
    </div>
    <form data-form="profil" novalidate><div id="form-err"></div>
      <div class="row-2">
        <div class="field"><label for="p-nama">Nama Lengkap</label><input id="p-nama" name="namaLengkap" value="${esc(a.namaLengkap)}" required></div>
        <div class="field"><label for="p-kontak">Nomor Telepon / Kontak</label><input id="p-kontak" name="kontak" inputmode="tel" value="${esc(a.kontak)}" placeholder="contoh: 0812-3456-7890" required></div>
      </div>
      <div class="field">
        <label for="p-unit">Unit / Instansi</label>
        <input id="p-unit" name="unitRs" value="${esc(a.unitRs)}" ${pmi ? 'readonly' : 'required'}>
        ${pmi ? '<span class="hint">Unit terkunci demi menjaga otoritas stok</span>' : '<span class="hint">Digunakan sebagai RS tujuan bawaan pada e-Blangko Smart Dispatch.</span>'}
      </div>
      <div class="prof-pw">
        <h4>Ubah Kata Sandi</h4>
        <span class="hint">Kosongkan jika tidak ingin mengubah kata sandi</span>
        <div class="row-2">
          <div class="field"><label for="p-pass-lama">Password Lama</label><input id="p-pass-lama" name="passwordLama" type="password" autocomplete="current-password" placeholder="Masukkan password lama"></div>
          <div class="field"><label for="p-pass-baru">Password Baru</label><input id="p-pass-baru" name="passwordBaru" type="password" autocomplete="new-password" placeholder="Minimal 6 karakter"></div>
        </div>
      </div>
      <div class="row" style="justify-content:flex-end">
        <button type="button" class="btn btn-ghost" data-act="tutupModalBtn">Batal</button>
        <button type="submit" class="btn btn-primary">${ic('check')}Simpan Perubahan</button>
      </div>
    </form></div></div>`;
  $('#p-nama').focus();
}
async function doSimpanProfil(f) {
  const e = f.elements;
  const namaLengkap = e.namaLengkap.value.trim();
  const kontak = e.kontak.value.trim();
  const unitRs = e.unitRs.value.trim();
  const passwordLama = e.passwordLama.value;
  const passwordBaru = e.passwordBaru.value;
  const btn = $('button[type="submit"]', f);
  btn.disabled = true;
  try {
    const body = { namaLengkap, kontak, passwordLama, passwordBaru };
    if (!isPmi()) body.unitRs = unitRs;
    const r = await api('/api/auth/profile', { method: 'POST', body });
    if (!r.ok) {
      $('#form-err').innerHTML = `<div class="form-err" role="alert">${esc(pesanErr(r))}</div>`;
      btn.disabled = false;
      return;
    }
    const namaLama = S.akun.namaLengkap;
    const unitLama = S.akun.unitRs;
    S.akun = r.data.akun;
    $('#modal-root').innerHTML = '';
    renderNav();
    const phSub = $('.page-head p');
    if (S.route === 'dashboard' && phSub) {
      phSub.textContent = `${S.akun.unitRs} · ${PERAN[S.akun.peran] || S.akun.peran}`;
    } else if (S.route === 'permintaan' && phSub) {
      phSub.innerHTML = `Otoritas unit: <b>${esc(S.akun.unitRs)}</b>. Setujui atau tolak permintaan untuk unit Anda, atau pantau jaringan PMI/BDRS lain.`;
    }
    const fd = $('form[data-form="dispatch"]');
    if (fd) {
      if (!fd.elements.rsTujuan.value.trim() || fd.elements.rsTujuan.value.trim() === unitLama) {
        fd.elements.rsTujuan.value = S.akun.unitRs;
      }
      if (!fd.elements.dokterPeminta.value.trim() || fd.elements.dokterPeminta.value.trim() === namaLama) {
        fd.elements.dokterPeminta.value = S.akun.namaLengkap;
      }
    }
    S.page?.update?.();
    updateChrome();
    toast('Profil petugas berhasil diperbarui.', 'ok', 'Profil Disimpan');
  } catch (err) {
    $('#form-err').innerHTML = `<div class="form-err">${esc(err.message)}</div>`;
    btn.disabled = false;
  }
}

/* ============================== Halaman: Dashboard ============================== */
function statDashboard() {
  if (isPmi()) {
    return [
      ['menungguKonfirmasi', 'Menunggu Konfirmasi', 'inbox', 'amber', 'route:permintaan'],
      ['ready', 'Stok Siap Aman', 'thermo', 'emerald', 'READY'],
      ['ditolak', 'Ditolak Suhu', 'warn', 'ruby', 'DITOLAK'],
      ['dalamKirim', 'Dalam Pengiriman', 'truck', 'navy', 'DALAM_KIRIM'],
    ];
  }
  return [
    ['ready', 'Stok Siap Aman', 'thermo', 'emerald', 'READY'],
    ['menungguKonfirmasi', 'Menunggu PMI/BDRS', 'clock', 'amber', 'route:logistik'],
    ['dalamKirim', 'Dalam Pengiriman', 'truck', 'amber', 'DALAM_KIRIM'],
    ['diterima', 'Diterima RS', 'hospital', 'navy', 'DITERIMA'],
  ];
}
function pageDashboard() {
  const aksiHead = isPmi()
    ? `<button class="btn btn-primary" data-act="go" data-to="permintaan">${ic('inbox')}Permintaan Masuk (e-Blangko)</button><button class="btn btn-ghost" data-act="tambahStok">${ic('plus')}Tambah Stok Baru</button>`
    : `<button class="btn btn-primary" data-act="go" data-to="dispatch">${ic('doc')}Ajukan e-Blangko Reguler</button><button class="btn btn-danger" data-act="goSos">${ic('siren')}SOS Code Red</button>`;
  const judulPanel = isPmi() ? `${ic('inbox')} Antrean e-Blangko &amp; Pengiriman Aktif` : `${ic('truck')} e-Blangko &amp; Pengiriman Aktif`;
  const linkPanel = isPmi() ? '<a href="#/permintaan">Kelola permintaan</a>' : '<a href="#/logistik">Lihat semua</a>';
  return {
    html: `<div class="page-head"><div><h1>Command Center</h1><p>${esc(S.akun.unitRs)} · ${esc(PERAN[S.akun.peran] || S.akun.peran)}</p></div>
        <div class="row">${aksiHead}</div></div>
      <div class="stats" id="stats"></div>
      <div class="grid-2"><section class="glass card"><div class="card-h"><h2>${judulPanel}</h2>${linkPanel}</div><div id="aktif"></div></section>${logPanel('Log Radar Validasi OOP &amp; Smart Dispatch')}</div>`,
    mount() { muatLog(); },
    update() {
      $('#stats').innerHTML = statDashboard().map(([k, t, i, w, st]) => {
        const val = isPmi() && k === 'menungguKonfirmasi' ? hitungMenungguUnitSaya() : (S.ring[k] ?? 0);
        return `<button class="glass stat" data-act="goStat" data-status="${st}"><span class="orb o-${w}">${ic(i)}</span><div><b>${val}</b><span>${t}</span></div></button>`;
      }).join('');
      const box = $('#aktif');
      if (!box) return;
      if (isPmi()) {
        const antre = S.permintaan.filter((r) => cocokUnitSaya(r.unitPengirim) && (r.statusPermintaan === REQ_ST.M || r.statusPermintaan === REQ_ST.K));
        box.innerHTML = antre.length ? antre.slice(0, 6).map((r) => `<div class="aktif-i">
            <div><div class="stk-row" style="margin-bottom:.25rem"><span class="id mono">${esc(r.idPermintaan)}</span>${r.sos ? stiker('sos') : ''}${stikerReq(r, true)}</div>
              <p><b>${esc(r.rsTujuan)} (${esc(r.ruanganAsal)})</b> · ${esc(r.infoPasokan)}</p>
              <p>Unit stok: ${esc(r.unitPengirim)} (${esc(r.idPasokan)}) · DPJP: ${esc(r.dokterPeminta)}</p></div>
            <div class="row">${r.statusPermintaan === REQ_ST.M
              ? `<button class="btn btn-ok btn-sm" data-act="setujuiReq" data-id="${esc(r.idPermintaan)}">${ic('check')}Setujui &amp; Kirim</button>`
              : `<button class="btn btn-ghost btn-sm" data-act="keSJ" data-id="${esc(r.idPermintaan)}">${ic('doc')}Surat Jalan</button>`}</div></div>`).join('')
          : kosong('Belum ada antrean untuk unit ini', 'e-Blangko yang ditujukan ke ' + S.akun.unitRs + ' akan otomatis muncul di sini.', '<button class="btn btn-primary" data-act="go" data-to="permintaan">Buka Permintaan Masuk</button>');
      } else {
        const aktif = S.permintaan.filter((r) => r.statusPermintaan === REQ_ST.M || r.statusPermintaan === REQ_ST.K);
        box.innerHTML = aktif.length ? aktif.slice(0, 6).map((r) => `<div class="aktif-i">
            <div><div class="stk-row" style="margin-bottom:.25rem"><span class="id mono">${esc(r.idPermintaan)}</span><span class="mono" style="font-size:.8rem;color:var(--ink-2)">${esc(r.idPasokan)}</span>${r.sos ? stiker('sos') : ''}${stikerReq(r, true)}</div>
              <p>${esc(r.infoPasokan)} · dari <b>${esc(r.unitPengirim)}</b></p>
              <p>Pasien: ${esc(r.inisialPasien)} (${esc(r.ruanganAsal)})${r.armada && r.armada !== '-' ? ' · ' + esc(r.armada) : ''}</p></div>
            <div class="row">${r.statusPermintaan === REQ_ST.K
              ? `<button class="btn btn-ok btn-sm" data-act="konfirmasi" data-id="${esc(r.idPasokan)}">${ic('check')}Konfirmasi Diterima RS</button>`
              : '<span class="mono" style="font-size:.76rem;color:var(--amber-d);font-weight:700">Menunggu PMI/BDRS</span>'}</div></div>`).join('')
          : kosong('Tidak ada pengiriman aktif', 'Ajukan e-Blangko di Smart Dispatch untuk memesan darah atau serum.', '<button class="btn btn-primary" data-act="go" data-to="dispatch">Buka Smart Dispatch</button>');
      }
    },
  };
}

/* ============================== Halaman: Manajemen Stok ============================== */
function pageStok() {
  const bolehTambah = isPmi();
  const statusOpsi = [
    ['', 'Semua status'],
    ['READY', 'Siap &amp; suhu aman'],
    ['DIBOOKING', 'Dibooking e-Blangko'],
    ['DALAM_KIRIM', 'Dalam pengiriman'],
    ['DITERIMA', 'Diterima RS'],
    ['RANTAI_PUTUS', 'Rantai dingin putus'],
    ['DITOLAK', 'Ditolak (suhu rusak)'],
  ];
  return {
    html: `<div class="page-head"><div><h1>Manajemen Stok BDRS &amp; UTD PMI</h1><p>${bolehTambah ? 'Kelola stok fisik, uji suhu rantai dingin 1–8°C, dan pantau status booking/pengiriman.' : 'Pantau ketersediaan stok darah &amp; serum aman di seluruh jaringan BDRS &amp; UTD PMI.'}</p></div>
        ${bolehTambah ? `<button class="btn btn-primary" data-act="tambahStok">${ic('plus')}Tambah Stok Baru</button>` : ''}</div>
      ${bolehTambah ? '' : `<div class="info-banner" role="note">${ic('info')}<span><b>Mode Lihat Saja (Read-Only):</b> Penambahan dan manajemen stok fisik merupakan wewenang khusus Petugas UTD PMI / BDRS. Untuk memesan stok, gunakan menu <b>Smart Dispatch (e-Blangko)</b>.</span></div>`}
      <div class="glass toolbar"><label class="search" style="max-width:320px">${ic('search')}<input type="search" data-input="sfQ" placeholder="Cari ID, golongan, serum, unit" value="${esc(S.sf.q)}" aria-label="Cari stok"></label>
        <select class="ctl" data-input="sfJenis" aria-label="Filter jenis"><option value="">Semua jenis</option><option value="DARAH" ${S.sf.jenis === 'DARAH' ? 'selected' : ''}>Darah</option><option value="SERUM" ${S.sf.jenis === 'SERUM' ? 'selected' : ''}>Serum anti-bisa</option></select>
        <select class="ctl" data-input="sfStatus" aria-label="Filter status">${statusOpsi.map(([v, t]) => `<option value="${v}" ${S.sf.status === v ? 'selected' : ''}>${t}</option>`).join('')}</select>
        <select class="ctl" data-input="sfUnit" id="sf-unit" aria-label="Filter unit"></select>
        <button class="btn btn-ghost btn-sm" data-act="sfReset">Reset filter</button><span id="sf-count" class="mono" style="margin-left:auto;color:var(--ink-2);font-size:.84rem"></span></div>
      <div class="split"><div class="tbl-col"><div class="glass tbl-wrap"><table class="tbl"><thead><tr><th>ID</th><th>Pasokan</th><th>Unit pengirim</th><th>Suhu</th><th>Rantai dingin</th><th>Status logistik</th></tr></thead><tbody id="tbody"></tbody></table></div><div id="stok-pager"></div></div>
        <aside class="glass detail" id="detail" aria-live="polite"></aside></div>`,
    update() { isiUnit(); renderTabelStok(); },
  };
}
function isiUnit() {
  const sel = $('#sf-unit');
  if (!sel) return;
  const units = [...new Set(S.stok.map((p) => p.unitPengirim))].sort();
  const sig = units.join('|');
  if (sel.dataset.sig === sig) return;
  sel.dataset.sig = sig;
  sel.innerHTML = '<option value="">Semua unit</option>' + units.map((u) => `<option value="${esc(u)}" ${u === S.sf.unit ? 'selected' : ''}>${esc(u)}</option>`).join('');
}
function renderTabelStok() {
  const tb = $('#tbody');
  if (!tb) return;
  const list = filterStok(S.stok, S.sf).sort(urutStok);
  const totalHal = Math.max(1, Math.ceil(list.length / PER_HAL));
  S.sf.hal = Math.min(Math.max(1, S.sf.hal || 1), totalHal);
  const awal = (S.sf.hal - 1) * PER_HAL;
  const halaman = list.slice(awal, awal + PER_HAL);
  $('#sf-count').textContent = list.length + ' / ' + S.stok.length + ' stok';
  if (!S.sel && halaman.length) S.sel = halaman[0].id;
  tb.innerHTML = halaman.length ? halaman.map((p) => {
    const prio = S.sos.aktif && p.kode === 'O-' && siap(p);
    return `<tr class="${p.id === S.sel ? 'sel' : ''} ${p.layakPakai ? '' : 'bad'} ${prio ? 'prio-row' : ''}" data-act="pilih" data-id="${esc(p.id)}" tabindex="0">
      <td class="id">${esc(p.id)}</td><td>${esc(p.info)}${prio ? '<small>' + stiker('prio') + '</small>' : ''}</td><td>${esc(p.unitPengirim)}<small>${esc(p.kontak)}</small></td>
      <td class="t ${p.layakPakai ? '' : 'bad'}">${fmtSuhu(p.suhu)} °C</td><td>${p.layakPakai ? stiker('aman') : stiker('rusak')}</td><td>${stikerStatus(p, true)}</td></tr>`;
  }).join('') : `<tr><td colspan="6">${kosong('Tidak ada stok yang cocok', 'Ubah kata kunci atau reset filter.')}</td></tr>`;
  renderPager($('#stok-pager'), 'stok', S.sf.hal, totalHal, awal + 1, Math.min(awal + PER_HAL, list.length), list.length);
  renderDetail();
}
function renderDetail() {
  const box = $('#detail');
  if (!box) return;
  const p = S.stok.find((x) => x.id === S.sel);
  if (!p) { box.innerHTML = kosong('Pilih baris stok', 'Klik salah satu baris tabel untuk melihat detail pasokan dan kontak unit pengirim.'); return; }
  const atr = Object.entries(p.atribut || {}).map(([k, v]) => `<div><dt>${esc(LABEL[k] || k)}</dt><dd>${esc(v)}</dd></div>`).join('');
  const adaOrder = p.statusLogistik !== ST.T;
  const bisaSJ = sudahDisetujui(p.statusLogistik);
  const bisaKonfirm = isRs() && p.statusLogistik === ST.K;
  box.innerHTML = `<div class="stk-row">${stiker('bdrs')}${p.layakPakai ? stiker('verif') : stiker('blokir')}</div>
    <h2 class="mono" style="font-family:var(--f-mono);font-size:1.3rem">${esc(p.id)}</h2><p class="lead">${esc(p.info)}</p>
    <dl>${atr}</dl>
    <div class="box"><h4>Rantai dingin</h4><div class="big-t"><b class="${p.layakPakai ? '' : 'bad'}" style="color:${p.layakPakai ? 'var(--emerald-d)' : 'var(--ruby)'}">${fmtSuhu(p.suhu)} °C</b>${gauge(p.suhu)}</div>
      ${p.suhuSaatTiba != null ? `<p style="margin-top:.35rem;font-size:.82rem;font-weight:600">Suhu saat tiba di RS: <span class="mono">${fmtSuhu(p.suhuSaatTiba)} °C</span></p>` : ''}
      <p style="margin-top:.45rem;font-size:.84rem;font-weight:600;color:${p.layakPakai ? 'var(--emerald-d)' : 'var(--ruby-d)'}">${p.layakPakai ? 'Suhu aman (1–8 °C). Layak didistribusikan.' : (p.statusLogistik === ST.P ? 'RANTAI DINGIN PUTUS DI JALAN: suhu tiba di luar 1–8 °C. Dilarang ditransfusikan.' : 'SUHU RUSAK: di luar 1–8 °C. Stok diblokir dari distribusi.')}</p></div>
    <div class="box"><h4>Unit pengirim</h4><p><b>${esc(p.unitPengirim)}</b></p><p style="margin:.3rem 0 .2rem">${ic('phone')} <a href="${telHref(p.kontak)}">${esc(p.kontak)}</a></p></div>
    <div class="box"><h4>Status logistik</h4>${stepper(p)}${adaOrder ? `<dl>${p.idPermintaanAktif && p.idPermintaanAktif !== '-' ? `<div><dt>No. e-Blangko</dt><dd class="mono">${esc(p.idPermintaanAktif)}</dd></div>` : ''}<div><dt>Tujuan</dt><dd>${esc(p.rsTujuan)}</dd></div><div><dt>Armada</dt><dd>${esc(p.armada)}</dd></div><div><dt>Mode</dt><dd>${p.sos ? 'SOS Code Red · ' + esc(p.infoPasien) : 'Reguler'}</dd></div></dl>` : '<p style="font-size:.85rem;color:var(--ink-2)">Belum ada permintaan/pengiriman untuk stok ini.</p>'}</div>
    <div class="row">${bisaKonfirm ? `<button class="btn btn-ok" data-act="konfirmasi" data-id="${esc(p.id)}">${ic('check')}Konfirmasi Diterima RS</button>` : ''}${bisaSJ ? `<button class="btn btn-ghost" data-act="keSJ" data-id="${esc(p.id)}">${ic('doc')}Surat Jalan</button>` : ''}</div>`;
}

/* ---------- Modal tambah stok (khusus PMI/BDRS) ---------- */
function bukaModalStok() {
  if (!isPmi()) { toast('Hanya Petugas UTD PMI / BDRS yang dapat menambah stok.', 'warn'); return; }
  const a = S.akun;
  $('#modal-root').innerHTML = `<div class="overlay" data-act="tutupModal"><div class="glass modal" role="dialog" aria-modal="true" aria-labelledby="m-judul">
    <div class="modal-h"><h2 id="m-judul">Tambah Stok Baru</h2><button class="x" data-act="tutupModalBtn" aria-label="Tutup">${ic('x')}</button></div>
    <form data-form="stok" novalidate><div id="form-err"></div>
      <div class="field"><span>Jenis pasokan</span><div class="seg" id="m-jenis"><button type="button" class="seg-b on" data-act="mJenis" data-v="DARAH">Kantung Darah</button><button type="button" class="seg-b" data-act="mJenis" data-v="SERUM">Serum Anti-Bisa</button></div></div>
      <div data-grp="DARAH"><div class="row-2"><div class="field"><label for="m-gol">Golongan darah</label><select id="m-gol" name="golonganDarah">${['A', 'B', 'AB', 'O'].map((g) => `<option>${g}</option>`).join('')}</select></div>
          <div class="field"><label for="m-rh">Rhesus</label><select id="m-rh" name="rhesus"><option value="+">Positif (+)</option><option value="-">Negatif (-)</option></select></div></div>
        <div class="row-2"><div class="field"><label for="m-vol">Volume (mL)</label><input id="m-vol" name="volumeMl" type="number" min="1" max="1000" value="350"></div>
          <div class="field"><label for="m-kom">Komponen</label><select id="m-kom" name="komponen"><option>Whole Blood</option><option>Packed Red Cell</option><option>Trombosit</option><option>Plasma</option></select></div></div></div>
      <div data-grp="SERUM" hidden><div class="row-2"><div class="field"><label for="m-tox">Jenis toksin</label><select id="m-tox" name="jenisToksin"><option>Neurotoksin</option><option>Hemotoksin</option></select></div>
          <div class="field"><label for="m-dos">Dosis (vial)</label><input id="m-dos" name="dosisVial" type="number" min="1" max="100" value="10"></div></div>
        <div class="field"><label for="m-ns">Nama serum</label><input id="m-ns" name="namaSerum" placeholder="ABU Polivalen (Biosave)"></div></div>
      <div class="row-2"><div class="field"><label for="m-unit">Unit penyedia (terkunci sesuai akun)</label><input id="m-unit" name="unitPengirim" value="${esc(a.unitRs)}" readonly required><span class="hint">Otomatis memakai unit PMI/BDRS akun yang login.</span></div>
        <div class="field"><label for="m-kon">Kontak pengirim / kurir</label><input id="m-kon" name="kontak" value="${esc(a.kontak)}" required></div></div>
      <div class="row-2"><div class="field"><label for="m-id">ID stok (opsional)</label><input id="m-id" name="id" placeholder="otomatis, mis. BLD-147"><span class="hint">Kosongkan agar dibuat otomatis.</span></div>
        <div class="field"><label for="m-suhu">Suhu penyimpanan (°C)</label><input id="m-suhu" name="suhu" type="number" step="0.1" value="3.5" required>
          <div class="quick"><button type="button" class="chip" data-act="suhuContoh" data-v="3.5">Contoh aman 3.5</button><button type="button" class="chip red" data-act="suhuContoh" data-v="11.5">Contoh rusak 11.5</button></div></div></div>
      <div class="suhu-live" id="suhu-live"></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-ghost" data-act="tutupModalBtn">Batal</button><button type="submit" class="btn btn-primary">${ic('plus')}Simpan Stok</button></div></form></div></div>`;
  suhuLive();
  $('#m-suhu').focus();
}
function suhuLive() {
  const el = $('#suhu-live'), inp = $('#m-suhu');
  if (!el || !inp) return;
  const v = parseFloat(inp.value);
  if (Number.isNaN(v)) { el.innerHTML = '<span>Masukkan suhu penyimpanan untuk melihat validasi rantai dingin.</span>'; return; }
  el.innerHTML = v >= 1 && v <= 8
    ? `${stiker('aman')}<span>${fmtSuhu(v)} °C berada di rentang aman 1.0–8.0 °C. Stok siap didistribusikan.</span>`
    : `${stiker('rusak')}<span>${fmtSuhu(v)} °C di luar 1.0–8.0 °C. Stok tetap tersimpan tetapi otomatis <b>diblokir</b> dari distribusi.</span>`;
}
async function doTambahStok(f) {
  const e = f.elements, jenis = $('#m-jenis .on').dataset.v;
  const body = { jenis, unitPengirim: S.akun.unitRs, kontak: e.kontak.value, suhu: e.suhu.value };
  if (e.id.value.trim()) body.id = e.id.value.trim();
  if (jenis === 'DARAH') Object.assign(body, { golonganDarah: e.golonganDarah.value, rhesus: e.rhesus.value, volumeMl: e.volumeMl.value, komponen: e.komponen.value });
  else Object.assign(body, { jenisToksin: e.jenisToksin.value, namaSerum: e.namaSerum.value, dosisVial: e.dosisVial.value });
  const btn = $('button[type="submit"]', f);
  btn.disabled = true;
  try {
    const r = await api('/api/stok', { method: 'POST', body });
    if (!r.ok) { $('#form-err').innerHTML = `<div class="form-err" role="alert">${esc(pesanErr(r))}</div>`; btn.disabled = false; return; }
    $('#modal-root').innerHTML = '';
    S.sel = r.data.data.id;
    if (r.data.peringatan) toast(r.data.data.id + ' disimpan, tetapi ditandai SUHU RUSAK. ' + r.data.peringatan, 'warn', 'Stok rusak diblokir');
    else toast(r.data.data.id + ' berhasil ditambahkan dan siap didistribusikan.', 'ok', 'Stok ditambahkan');
    await muatSemuaPetugas();
  } catch (err) { $('#form-err').innerHTML = `<div class="form-err">${esc(err.message)}</div>`; btn.disabled = false; }
}

/* ============================== Halaman: Smart Dispatch (e-Blangko) ============================== */
function pageDispatch() {
  const opsi = `<optgroup label="Kantung darah">${KODE_DARAH.map((k) => `<option>${k}</option>`).join('')}</optgroup><optgroup label="Serum anti-bisa"><option>Neurotoksin</option><option>Hemotoksin</option></optgroup>`;
  const ruangOpsi = RUANGAN_OPSI.map((r) => `<option value="${esc(r)}">${esc(r)}</option>`).join('');
  const diagList = DIAGNOSIS_OPSI.map((d) => `<option value="${esc(d)}"></option>`).join('');
  return {
    html: `<div class="page-head"><div><h1>Smart Dispatch (e-Blangko)</h1><p>Lengkapi e-Blangko permintaan transfusi/serum RS. Stok terpilih dikunci (DIBOOKING) sampai dikonfirmasi PMI/BDRS.</p></div></div>
      <div class="grid-2"><div><form class="glass card" data-form="dispatch" novalidate>
          <div class="demo-pills"><span>Isi Cepat Demo:</span>
            <button type="button" class="pill-demo sos" data-act="isiDemoBlangko" data-preset="sos_oneg">Contoh: Kecelakaan IGD (SOS O-)</button>
            <button type="button" class="pill-demo" data-act="isiDemoBlangko" data-preset="reg_aplus">Contoh: Operasi Bedah (Reguler A+)</button>
          </div>
          <div class="field"><span>Mode urgensi e-Blangko</span><div class="seg"><button type="button" class="seg-b on" data-act="mode" data-mode="reguler">Reguler</button><button type="button" class="seg-b sos" data-act="mode" data-mode="sos">Darurat SOS Code Red</button></div></div>
          <div class="row-2">
            <div class="field"><label for="d-rs">RS tujuan</label><input id="d-rs" name="rsTujuan" value="${esc(S.akun.unitRs)}" required></div>
            <div class="field"><label for="d-ruang">Ruangan asal</label><select id="d-ruang" name="ruanganAsal">${ruangOpsi}</select></div>
          </div>
          <div class="row-2">
            <div class="field"><label for="d-rm">No. RM &amp; Inisial Pasien</label><input id="d-rm" name="rmInisial" placeholder="mis. RM-2026-084 / Tn. R" required></div>
            <div class="field"><label for="d-dpjp">Dokter Peminta (DPJP)</label><input id="d-dpjp" name="dokterPeminta" value="${esc(S.akun.namaLengkap)}" required></div>
          </div>
          <div class="row-2">
            <div class="field"><label for="d-diag">Diagnosis / Indikasi</label><input id="d-diag" name="diagnosis" list="diag-opsi" placeholder="mis. Trauma Kecelakaan" value="Operasi Bedah" required><datalist id="diag-opsi">${diagList}</datalist></div>
            <div class="field"><label for="d-keb">Kebutuhan darah / serum</label><select id="d-keb" name="kebutuhan">${opsi}</select></div>
          </div>
          <div class="field"><span>Status Sampel Lab</span>
            <div class="seg sampel-seg" role="radiogroup" aria-label="Status Sampel Lab">
              <button type="button" class="seg-b on" data-act="setSampel" data-val="siap">Sampel Siap (Crossmatch)</button>
              <button type="button" class="seg-b sos" data-act="setSampel" data-val="darurat" id="btn-sampel-darurat">Darurat Tanpa Sampel (O-)</button>
            </div>
          </div>
          <label class="check off" id="chk-unknown"><input type="checkbox" name="unknown" disabled><span>Golongan darah belum diketahui (arahkan stok darurat O-)<br><small style="font-weight:500">Otomatis memilih Status Sampel Darurat Tanpa Sampel (O-) pada mode SOS Code Red.</small></span></label>
          <div class="field"><label for="d-unit">Unit Pengirim</label><select id="d-unit" name="idPasokan"></select><span class="hint" id="d-unit-hint"></span></div>
          <div class="row"><button class="btn btn-primary btn-lg" id="btn-kirim" type="submit"></button><button type="button" class="btn btn-ghost" data-act="resetDispatch">Reset Form</button></div></form>
        <div id="dispatch-hasil"></div></div>
        <div><section class="glass o-panel" id="o-panel"><div class="card-h"><h2 id="o-title">${ic('drop')} Stok Siaga</h2><div id="o-badge"></div></div><div id="o-list" class="o-list"></div></section>${logPanel('Log Radar Smart Dispatch')}</div></div>`,
    mount() { terapkanPrefill(); syncDispatch(); renderHasil(); muatLog(); },
    update() { isiUnitDispatch(); renderPanelSiaga(); },
  };
}
function terapkanPrefill() {
  const pf = S.dispatchPrefill;
  const f = $('form[data-form="dispatch"]');
  if (!pf || !f) return;
  S.dispatch.mode = pf.sos ? 'sos' : 'reguler';
  S.sos.aktif = !!pf.sos;
  if (pf.ruanganAsal) f.elements.ruanganAsal.value = pf.ruanganAsal;
  if (pf.rmInisial) f.elements.rmInisial.value = pf.rmInisial;
  if (pf.diagnosis) f.elements.diagnosis.value = pf.diagnosis;
  if (pf.kebutuhan && !pf.daruratGolDarah && [...f.elements.kebutuhan.options].some((o) => o.value === pf.kebutuhan)) {
    f.elements.kebutuhan.value = pf.kebutuhan;
  }
  f.elements.unknown.checked = !!(pf.sos && pf.daruratGolDarah);
  S.dispatchPrefill = null;
}
function cariStokDemoPusat(kode) {
  const targetKode = kode.toUpperCase();
  return S.stok.find((p) => siap(p)
    && p.kode.toUpperCase() === targetKode
    && (p.unitPengirim || '').trim().toLowerCase() === 'utd pmi kota pusat');
}
function isiPresetBlangko(preset) {
  const f = $('form[data-form="dispatch"]');
  if (!f) return;
  if (preset === 'sos_oneg') {
    S.dispatch.mode = 'sos';
    S.sos.aktif = true;
    f.elements.ruanganAsal.value = 'IGD';
    f.elements.rmInisial.value = 'RM-2026-084 / Tn. R';
    f.elements.dokterPeminta.value = S.akun.namaLengkap;
    f.elements.diagnosis.value = 'Trauma Kecelakaan';
    f.elements.unknown.checked = true;
    const pPusat = cariStokDemoPusat('O-');
    S.dispatch.unitId = pPusat ? pPusat.id : '';
    toast(pPusat
      ? `e-Blangko SOS O- diisikan & diarahkan ke ${pPusat.unitPengirim} (${pPusat.id}).`
      : 'e-Blangko contoh Kecelakaan IGD (SOS O-) diisikan.', 'info', 'Isi Cepat Demo');
  } else {
    S.dispatch.mode = 'reguler';
    S.sos.aktif = false;
    S.sos.info = '';
    f.elements.ruanganAsal.value = 'Ruang Operasi (OK)';
    f.elements.rmInisial.value = 'RM-2026-112 / Ny. S';
    f.elements.dokterPeminta.value = S.akun.namaLengkap;
    f.elements.diagnosis.value = 'Operasi Bedah';
    f.elements.kebutuhan.value = 'A+';
    f.elements.unknown.checked = false;
    const pPusat = cariStokDemoPusat('A+');
    S.dispatch.unitId = pPusat ? pPusat.id : '';
    toast(pPusat
      ? `e-Blangko Reguler A+ diisikan & diarahkan ke ${pPusat.unitPengirim} (${pPusat.id}).`
      : 'e-Blangko contoh Operasi Bedah (Reguler A+) diisikan.', 'info', 'Isi Cepat Demo');
  }
  syncDispatch();
}
function targetDispatch() {
  const f = $('form[data-form="dispatch"]');
  if (!f) return { sos: false, unk: false, target: 'O-' };
  const sos = S.dispatch.mode === 'sos';
  const unk = sos && f.elements.unknown.checked;
  return { sos, unk, target: unk ? 'O-' : f.elements.kebutuhan.value };
}
function syncDispatch() {
  const f = $('form[data-form="dispatch"]');
  if (!f) return;
  const sos = S.dispatch.mode === 'sos';
  $$('[data-act="mode"]', f).forEach((b) => b.classList.toggle('on', b.dataset.mode === S.dispatch.mode));
  const chk = f.elements.unknown;
  chk.disabled = !sos;
  if (!sos) chk.checked = false;
  $('#chk-unknown').classList.toggle('off', !sos);
  f.elements.kebutuhan.disabled = chk.checked;

  const btnDarurat = $('#btn-sampel-darurat');
  if (btnDarurat) btnDarurat.disabled = !sos;
  $$('[data-act="setSampel"]', f).forEach((b) => {
    const aktif = chk.checked ? b.dataset.val === 'darurat' : b.dataset.val === 'siap';
    b.classList.toggle('on', aktif);
  });

  isiUnitDispatch();
  renderPanelSiaga();
  const b = $('#btn-kirim');
  b.className = 'btn btn-lg ' + (sos ? 'btn-danger' : 'btn-primary');
  b.innerHTML = sos ? `${ic('siren')}Ajukan e-Blangko SOS Code Red` : `${ic('doc')}Ajukan e-Blangko Reguler`;
  updateRibbon();
}
function isiUnitDispatch() {
  const f = $('form[data-form="dispatch"]');
  const sel = $('#d-unit');
  if (!f || !sel) return;
  const { sos, unk, target } = targetDispatch();
  const tUp = target.toUpperCase();
  const cocok = S.stok.filter((p) => {
    if (!siap(p)) return false;
    if (p.kode.toUpperCase() === tUp) return true;
    return sos && !unk && BLOOD_RE.test(target) && p.kode === 'O-';
  }).sort((a, b) => (a.kode.toUpperCase() === tUp ? 0 : 1) - (b.kode.toUpperCase() === tUp ? 0 : 1) || a.suhu - b.suhu || a.id.localeCompare(b.id));

  const sig = target + '|' + sos + '|' + cocok.map((p) => `${p.id}:${p.suhu}`).join(',');
  if (sel.dataset.sig !== sig) {
    sel.dataset.sig = sig;
    let opts = '<option value="">Otomatis (Smart Dispatch — Pilih Unit Aman Terbaik)</option>';
    opts += cocok.map((p) => {
      const extra = p.kode.toUpperCase() !== tUp ? ' · Donor O-' : '';
      return `<option value="${esc(p.id)}">${esc(p.unitPengirim)} — ${esc(p.id)} (${fmtSuhu(p.suhu)}°C${extra})</option>`;
    }).join('');
    sel.innerHTML = opts;
  }
  if (S.dispatch.unitId && cocok.some((p) => p.id === S.dispatch.unitId)) {
    sel.value = S.dispatch.unitId;
  } else {
    S.dispatch.unitId = '';
    sel.value = '';
  }
  const hint = $('#d-unit-hint');
  if (hint) {
    hint.textContent = cocok.length
      ? `${cocok.length} stok TERSEDIA & suhu aman ditemukan untuk ${target}.`
      : `Belum ada stok TERSEDIA & suhu aman untuk ${target}.`;
  }
}
function renderPanelSiaga() {
  const box = $('#o-list');
  if (!box) return;
  const { sos, unk, target } = targetDispatch();
  const tUp = target.toUpperCase();
  const isDarah = BLOOD_RE.test(target);
  const isONeg = tUp === 'O-';

  const titleEl = $('#o-title');
  if (titleEl) {
    titleEl.innerHTML = isDarah
      ? `${ic('drop')} Stok Siaga: Darah ${esc(target)}${unk ? ' (Darurat)' : ''}`
      : `${ic('shield')} Stok Siaga: Serum ${esc(target)}`;
  }

  const siapList = S.stok.filter((p) => {
    if (!siap(p)) return false;
    if (p.kode.toUpperCase() === tUp) return true;
    return sos && !unk && isDarah && !isONeg && p.kode === 'O-';
  }).sort((a, b) => (a.kode.toUpperCase() === tUp ? 0 : 1) - (b.kode.toUpperCase() === tUp ? 0 : 1) || a.suhu - b.suhu || a.id.localeCompare(b.id));

  const statusOrder = (p) => (p.statusLogistik === ST.B ? 0 : p.statusLogistik === ST.K ? 1 : p.statusLogistik === ST.D ? 2 : 3);
  const nonSiapList = S.stok.filter((p) => p.kode.toUpperCase() === tUp && !siap(p))
    .sort((a, b) => statusOrder(a) - statusOrder(b) || a.id.localeCompare(b.id));

  const badgeEl = $('#o-badge');
  if (badgeEl) {
    badgeEl.innerHTML = isONeg
      ? stiker('prio')
      : (siapList.length ? stiker('verif', siapList.length + ' UNIT SIAP') : stiker('rusak', '0 UNIT SIAP'));
  }

  if (!siapList.length && !nonSiapList.length) {
    box.innerHTML = `<p style="color:var(--ink-2)">Belum ada stok terdaftar untuk ${esc(target)}.</p>`;
    return;
  }

  const siapHtml = siapList.map((p) => {
    const urgentCls = p.kode === 'O-' ? ' o-urgent' : '';
    const pickedCls = S.dispatch.unitId === p.id ? ' picked' : '';
    const sub = p.jenis === 'SERUM' && p.atribut?.namaSerum
      ? `${p.unitPengirim} · ${p.atribut.namaSerum}`
      : (p.kode.toUpperCase() !== tUp ? `${p.unitPengirim} · Donor O-` : p.unitPengirim);
    return `<div class="o-item ready pickable${urgentCls}${pickedCls}" data-act="pilihUnitSiaga" data-id="${esc(p.id)}" role="button" tabindex="0">
      <div class="o-top"><span class="id">${esc(p.id)}</span><span class="mono" style="font-size:.84rem;font-weight:600;color:var(--emerald-d)">${fmtSuhu(p.suhu)} °C</span></div>
      <small>${esc(sub)}</small>
      <div class="stk-row">${stiker('aman')}${stikerStatus(p, true)}</div>
    </div>`;
  }).join('');

  const nonSiapHtml = nonSiapList.length
    ? `<div class="o-sep">Terkunci / Tidak dapat dipilih (${nonSiapList.length})</div>` + nonSiapList.map((p) => {
      const infoBooking = p.statusLogistik === ST.B && p.idPermintaanAktif && p.idPermintaanAktif !== '-'
        ? ` · ${p.idPermintaanAktif} (${p.rsTujuan})`
        : (p.statusLogistik !== ST.T && p.rsTujuan && p.rsTujuan !== '-' ? ` · Tujuan: ${p.rsTujuan}` : '');
      return `<div class="o-item muted" aria-disabled="true">
        <div class="o-top"><span class="id">${esc(p.id)}</span><span class="mono" style="font-size:.84rem;font-weight:600;color:${p.layakPakai ? 'var(--ink-2)' : 'var(--ruby)'}">${fmtSuhu(p.suhu)} °C</span></div>
        <small>${esc(p.unitPengirim + infoBooking)}</small>
        <div class="stk-row">${p.layakPakai ? stiker('aman') : stiker('rusak')}${stikerStatus(p, true)}</div>
      </div>`;
    }).join('')
    : '';

  box.innerHTML = (siapHtml || `<p class="hint" style="margin:.2rem 0">Tidak ada unit siap kirim untuk ${esc(target)}.</p>`) + nonSiapHtml;
}
function renderHasil() {
  const box = $('#dispatch-hasil');
  if (!box) return;
  const h = S.dispatch.hasil;
  if (!h) { box.innerHTML = ''; return; }
  const d = h.data, p = d.pasokan, req = d.permintaan;
  if (h.ok && p) {
    box.innerHTML = `<div class="result ok"><div class="stk-row">${req ? stikerReq(req) : stiker('dibooking')}${req?.sos ? stiker('sos') : ''}</div>
      <h3>${esc(d.pesan)}</h3>
      <dl>
        ${req ? `<dt>No. e-Blangko</dt><dd class="mono"><b>${esc(req.idPermintaan)}</b></dd><dt>Pasien / Ruangan</dt><dd>${esc(req.noRmPasien)} / ${esc(req.inisialPasien)} (${esc(req.ruanganAsal)})</dd><dt>DPJP / Diagnosis</dt><dd>${esc(req.dokterPeminta)} · ${esc(req.diagnosis)}</dd>` : ''}
        <dt>Pasokan dikunci</dt><dd><span class="mono">${esc(p.id)}</span> · ${esc(p.info)}</dd>
        <dt>Unit penyedia</dt><dd>${esc(p.unitPengirim)}</dd>
        <dt>Kontak unit</dt><dd>${ic('phone')} <a href="${telHref(p.kontak)}">${esc(p.kontak)}</a></dd>
        <dt>Suhu unit</dt><dd class="mono">${fmtSuhu(p.suhu)} °C</dd>
        <dt>Status stok</dt><dd>${stikerStatus(p)}</dd>
      </dl>
      <p class="hint" style="margin-bottom:.75rem">Surat jalan resmi akan terbit setelah permintaan ini disetujui oleh Petugas UTD PMI / BDRS.</p>
      <div class="row"><button class="btn btn-primary btn-sm" data-act="go" data-to="logistik">${ic('truck')}Pantau di Pelacakan Logistik</button></div></div>`;
  } else {
    const saran = d.kode === 'TIDAK_ADA_STOK' && S.dispatch.mode === 'reguler' ? ' Bila kondisi darurat, gunakan mode Darurat SOS Code Red agar stok O- dapat dipakai.' : '';
    box.innerHTML = `<div class="result fail">${stiker('rusak', 'PENGAJUAN GAGAL')}<h3>${esc(pesanErr(h))}</h3><p style="font-size:.88rem;color:var(--ink-2)">${esc(saran.trim())}</p></div>`;
  }
}
async function doDispatch(f) {
  const sos = S.dispatch.mode === 'sos';
  const unk = sos && f.elements.unknown.checked;
  const rawRm = (f.elements.rmInisial?.value || '').trim();
  if (!rawRm) {
    toast('No. RM & Inisial Pasien pada e-Blangko wajib diisi.', 'warn', 'Lengkapi e-Blangko');
    f.elements.rmInisial?.focus();
    return;
  }
  let noRmPasien = '-';
  let inisialPasien = rawRm;
  if (rawRm.includes('/')) {
    const i = rawRm.indexOf('/');
    noRmPasien = rawRm.slice(0, i).trim() || '-';
    inisialPasien = rawRm.slice(i + 1).trim() || '-';
  }
  const body = {
    rsTujuan: f.elements.rsTujuan.value.trim(),
    ruanganAsal: f.elements.ruanganAsal.value,
    noRmPasien,
    inisialPasien,
    dokterPeminta: f.elements.dokterPeminta.value.trim(),
    diagnosis: f.elements.diagnosis.value.trim(),
    statusSampel: unk ? 'Darurat Tanpa Sampel (O-)' : 'Sampel Siap (Crossmatch)',
    kebutuhan: unk ? 'UNKNOWN' : f.elements.kebutuhan.value,
  };
  if (f.elements.idPasokan && f.elements.idPasokan.value) body.idPasokan = f.elements.idPasokan.value;
  if (sos) body.daruratGolDarah = unk;

  const btn = $('#btn-kirim');
  btn.disabled = true;
  try {
    const r = await api('/api/dispatch/' + (sos ? 'sos' : 'reguler'), { method: 'POST', body });
    S.dispatch.hasil = r;
    if (r.ok) {
      if (sos) { S.sos.aktif = true; S.sos.info = inisialPasien; }
      if (r.data.pasokan) S.sel = r.data.pasokan.id;
      S.dispatch.unitId = '';
      toast(r.data.pesan, 'ok', sos ? 'e-Blangko SOS dikirim' : 'e-Blangko dikirim');
    } else toast(pesanErr(r), r.status === 404 ? 'warn' : 'err', 'Permintaan tidak dapat diproses');
    renderHasil();
    await muatSemuaPetugas();
  } catch (e) { toast(e.message, 'err'); }
  btn.disabled = false;
  syncDispatch();
}

/* ============================== Halaman Baru: Permintaan Masuk e-Blangko (PMI/BDRS) ============================== */
function pagePermintaan() {
  return {
    html: `<div class="page-head"><div><h1>Permintaan Masuk (e-Blangko)</h1><p>Otoritas unit: <b>${esc(S.akun.unitRs)}</b>. Setujui atau tolak permintaan untuk unit Anda, atau pantau jaringan PMI/BDRS lain.</p></div>
        <div class="seg" role="group" aria-label="Filter unit PMI">
          <button type="button" class="seg-b ${S.pmiFilter === 'saya' ? 'on' : ''}" data-act="pmiFilter" data-v="saya">Hanya Unit Saya <span class="mono" data-pmic="unitSaya" style="margin-left:.35rem;padding:.08rem .45rem;border-radius:99px;background:#C82338;color:#fff;font-size:.72rem" hidden></span></button>
          <button type="button" class="seg-b ${S.pmiFilter === 'semua' ? 'on' : ''}" data-act="pmiFilter" data-v="semua">Semua Unit (Pantau Jaringan)</button>
        </div></div>
      <div class="glass toolbar" style="justify-content:space-between">
        <div class="seg" id="pmi-st-tabs">
          <button type="button" class="seg-b ${S.pmiStatus === '' ? 'on' : ''}" data-act="pmiStatus" data-v="">Semua <span class="mono" data-pmic="semua"></span></button>
          <button type="button" class="seg-b ${S.pmiStatus === 'MENUNGGU' ? 'on' : ''}" data-act="pmiStatus" data-v="MENUNGGU">Menunggu <span class="mono" data-pmic="menunggu"></span></button>
          <button type="button" class="seg-b ${S.pmiStatus === 'DIKIRIM' ? 'on' : ''}" data-act="pmiStatus" data-v="DIKIRIM">Dikirim <span class="mono" data-pmic="dikirim"></span></button>
          <button type="button" class="seg-b ${S.pmiStatus === 'SELESAI' ? 'on' : ''}" data-act="pmiStatus" data-v="SELESAI">Selesai / Ditolak</button>
        </div>
        <span class="mono" id="pmi-count" style="font-size:.84rem;color:var(--ink-2)"></span>
      </div>
      <div id="pmi-list" class="req-list"></div>`,
    update() { renderPermintaan(); },
  };
}
function renderPermintaan() {
  const box = $('#pmi-list');
  if (!box) return;
  $$('[data-act="pmiFilter"]').forEach((b) => b.classList.toggle('on', b.dataset.v === S.pmiFilter));
  $$('[data-act="pmiStatus"]').forEach((b) => b.classList.toggle('on', b.dataset.v === S.pmiStatus));

  const unitSayaMenunggu = hitungMenungguUnitSaya();
  const badgeUnit = $('[data-pmic="unitSaya"]');
  if (badgeUnit) {
    badgeUnit.textContent = unitSayaMenunggu;
    badgeUnit.hidden = !unitSayaMenunggu;
  }

  const base = S.pmiFilter === 'saya' ? S.permintaan.filter((r) => cocokUnitSaya(r.unitPengirim)) : S.permintaan;
  const menungguCnt = base.filter((r) => r.statusPermintaan === REQ_ST.M).length;
  const dikirimCnt = base.filter((r) => r.statusPermintaan === REQ_ST.K).length;
  $('[data-pmic="semua"]') && ($('[data-pmic="semua"]').textContent = base.length);
  $('[data-pmic="menunggu"]') && ($('[data-pmic="menunggu"]').textContent = menungguCnt);
  $('[data-pmic="dikirim"]') && ($('[data-pmic="dikirim"]').textContent = dikirimCnt);

  const list = base.filter((r) => {
    if (S.pmiStatus === 'MENUNGGU') return r.statusPermintaan === REQ_ST.M;
    if (S.pmiStatus === 'DIKIRIM') return r.statusPermintaan === REQ_ST.K;
    if (S.pmiStatus === 'SELESAI') return r.statusPermintaan === REQ_ST.D || r.statusPermintaan === REQ_ST.T || r.statusPermintaan === REQ_ST.P;
    return true;
  });
  $('#pmi-count') && ($('#pmi-count').textContent = `Menampilkan ${list.length} e-Blangko`);

  if (!list.length) {
    box.innerHTML = `<div class="glass card">${kosong('Belum ada e-Blangko yang cocok', S.pmiFilter === 'saya' ? 'Tidak ada permintaan untuk ' + S.akun.unitRs + ' saat ini. Pindah ke "Semua Unit (Pantau Jaringan)" untuk memantau unit lain.' : 'e-Blangko baru yang diajukan petugas RS/Lab akan muncul otomatis setiap 3 detik di sini.')}</div>`;
    return;
  }

  box.innerHTML = list.map((r) => {
    const p = S.stok.find((x) => x.id === r.idPasokan);
    const suhuStr = p ? `${fmtSuhu(p.suhu)} °C` : '-';
    const milikSaya = cocokUnitSaya(r.unitPengirim);
    const sosAktif = r.sos && r.statusPermintaan === REQ_ST.M;
    const isMenunggu = r.statusPermintaan === REQ_ST.M;
    const bisaSJ = r.statusPermintaan === REQ_ST.K || r.statusPermintaan === REQ_ST.D || r.statusPermintaan === REQ_ST.P;
    const aksiBar = milikSaya
      ? `${isMenunggu ? `<button type="button" class="btn btn-ok" data-act="setujuiReq" data-id="${esc(r.idPermintaan)}">${ic('truck')}Setujui &amp; Kirim Armada</button>
          <button type="button" class="btn btn-danger" data-act="tolakReq" data-id="${esc(r.idPermintaan)}">${ic('x')}Tolak Permintaan</button>` : ''}
        ${bisaSJ ? `<button type="button" class="btn btn-primary btn-sm" data-act="keSJ" data-id="${esc(r.idPermintaan)}">${ic('doc')}Pratinjau / Cetak Surat Jalan</button>` : ''}`
      : `<span class="badge-pantau">${ic('lock')}Otoritas ${esc(r.unitPengirim)} · Mode Pantau</span>${bisaSJ ? `<button type="button" class="btn btn-ghost btn-sm" data-act="keSJ" data-id="${esc(r.idPermintaan)}">${ic('doc')}Pratinjau Surat Jalan</button>` : ''}`;
    return `<article class="glass req-card ${sosAktif ? 'is-sos' : ''}">
      <div class="req-head">
        <div>
          <div class="stk-row">
            <span class="req-id">${esc(r.idPermintaan)}</span>
            ${r.sos ? stiker('sos', 'DARURAT SOS CODE RED') : stiker('reguler')}
            ${stikerReq(r)}
          </div>
          <p class="req-time" style="margin-top:.3rem">Diajukan: ${esc(r.waktuPengajuan)}${r.waktuDisetujui ? ' · Disetujui: ' + esc(r.waktuDisetujui) : ''}</p>
        </div>
        <div class="stk-row">
          <span class="mono" style="font-size:.84rem;font-weight:700;color:var(--ink)">${esc(r.idPasokan)}</span>
          ${p ? (p.layakPakai ? stiker('aman', 'SUHU ' + suhuStr) : stiker('rusak')) : ''}
        </div>
      </div>
      <dl class="req-meta">
        <div><dt>RS Pemohon &amp; Ruangan</dt><dd>${esc(r.rsTujuan)} · <b>${esc(r.ruanganAsal)}</b></dd></div>
        <div><dt>Pasien &amp; No. RM</dt><dd>${esc(r.inisialPasien)} <span class="mono">(${esc(r.noRmPasien)})</span></dd></div>
        <div><dt>Dokter Peminta (DPJP)</dt><dd>${esc(r.dokterPeminta)}</dd></div>
        <div><dt>Diagnosis / Indikasi</dt><dd>${esc(r.diagnosis)}</dd></div>
        <div><dt>Status Sampel Lab</dt><dd>${esc(r.statusSampel)}</dd></div>
        <div><dt>Stok &amp; Unit Penyedia</dt><dd>${esc(r.infoPasokan)} · ${esc(r.unitPengirim)}</dd></div>
      </dl>
      ${r.statusPermintaan === REQ_ST.T && r.alasanPenolakan && r.alasanPenolakan !== '-' ? `<div class="req-reject-note">Alasan Penolakan: ${esc(r.alasanPenolakan)}</div>` : ''}
      ${r.statusPermintaan === REQ_ST.P ? `<div class="alert-putus"><b>${ic('warn')} RANTAI DINGIN PUTUS DI JALAN (${fmtSuhu(r.suhuSaatTiba)} °C) — Dilarang Ditransfusikan</b></div>` : ''}
      <div class="row">${aksiBar}</div>
    </article>`;
  }).join('');
}
async function setujuiReq(idPermintaan, btn) {
  if (btn) btn.disabled = true;
  try {
    const r = await api('/api/permintaan/setujui', { method: 'POST', body: { idPermintaan } });
    if (r.ok) {
      toast(r.data.pesan + ' Surat jalan siap dicetak.', 'ok', 'Armada diberangkatkan');
      if (r.data.pasokan) S.sel = r.data.pasokan.id;
    } else toast(pesanErr(r), 'err', 'Gagal menyetujui');
    await muatSemuaPetugas();
  } catch (e) { toast(e.message, 'err'); }
  if (btn) btn.disabled = false;
}
function bukaModalTolak(idPermintaan) {
  const req = S.permintaan.find((x) => x.idPermintaan === idPermintaan);
  $('#modal-root').innerHTML = `<div class="overlay" data-act="tutupModal"><div class="glass modal" role="dialog" aria-modal="true" aria-labelledby="m-tolak-j">
    <div class="modal-h"><h2 id="m-tolak-j">Tolak Permintaan ${esc(idPermintaan)}</h2><button class="x" data-act="tutupModalBtn" aria-label="Tutup">${ic('x')}</button></div>
    <form data-form="tolakReq" novalidate><div id="form-err"></div>
      <input type="hidden" name="idPermintaan" value="${esc(idPermintaan)}">
      <p style="font-size:.88rem;color:var(--ink-2);margin-bottom:.8rem">Stok <b class="mono">${esc(req?.idPasokan || '-')}</b> akan dilepas kembali ke status <b>TERSEDIA</b> jika ditolak.</p>
      <div class="field"><label for="m-alasan">Alasan penolakan</label><textarea id="m-alasan" name="alasan" rows="3" placeholder="Tuliskan alasan penolakan fisik/logistik..." required></textarea>
        <div class="quick">
          <button type="button" class="chip" data-act="alasanContoh" data-v="Stok fisik baru terpakai darurat lokal">Stok terpakai darurat lokal</button>
          <button type="button" class="chip" data-act="alasanContoh" data-v="Hasil cek fisik kantung tidak memenuhi syarat">Kantung tidak layak fisik</button>
        </div>
      </div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-ghost" data-act="tutupModalBtn">Batal</button><button type="submit" class="btn btn-danger">${ic('x')}Tolak &amp; Lepas Stok</button></div>
    </form></div></div>`;
  $('#m-alasan').focus();
}
async function doTolakReq(f) {
  const idPermintaan = f.elements.idPermintaan.value;
  const alasan = f.elements.alasan.value.trim();
  const btn = $('button[type="submit"]', f);
  btn.disabled = true;
  try {
    const r = await api('/api/permintaan/tolak', { method: 'POST', body: { idPermintaan, alasan } });
    if (!r.ok) { $('#form-err').innerHTML = `<div class="form-err" role="alert">${esc(pesanErr(r))}</div>`; btn.disabled = false; return; }
    $('#modal-root').innerHTML = '';
    toast(r.data.pesan, 'warn', 'Permintaan ditolak');
    await muatSemuaPetugas();
  } catch (e) { $('#form-err').innerHTML = `<div class="form-err">${esc(e.message)}</div>`; btn.disabled = false; }
}

/* ============================== Halaman: Pelacakan Logistik & Cek Suhu Tiba ============================== */
function daftarEntriLogistik() {
  const dariReq = S.permintaan.map((r) => {
    const p = S.stok.find((x) => x.id === r.idPasokan);
    return { req: r, pasokan: p, idStok: r.idPasokan, idPermintaan: r.idPermintaan, status: r.statusPermintaan, info: r.infoPasokan, unitPengirim: r.unitPengirim, kontak: r.kontakPengirim, rsTujuan: r.rsTujuan, armada: r.armada, sos: r.sos, suhuAwal: p ? p.suhu : null, suhuSaatTiba: r.suhuSaatTiba ?? p?.suhuSaatTiba };
  });
  const linked = new Set(dariReq.map((x) => x.idStok));
  const ekstra = S.stok.filter((p) => p.statusLogistik !== ST.T && !linked.has(p.id)).map((p) => ({
    req: null, pasokan: p, idStok: p.id, idPermintaan: p.idPermintaanAktif, status: p.statusLogistik, info: p.info, unitPengirim: p.unitPengirim, kontak: p.kontak, rsTujuan: p.rsTujuan, armada: p.armada, sos: p.sos, suhuAwal: p.suhu, suhuSaatTiba: p.suhuSaatTiba,
  }));
  return dariReq.concat(ekstra);
}
function pageLogistik() {
  return {
    html: `<div class="page-head"><div><h1>Pelacakan Logistik &amp; Surat Jalan</h1><p>Pantau alur 4 tahap e-Blangko, verifikasi suhu saat tiba di RS, dan cetak surat jalan resmi 1 halaman A4.</p></div>
        <div class="seg" id="lg-tabs"><button class="seg-b" data-act="lgTab" data-v="aktif">Aktif <span class="mono" data-lgc="aktif"></span></button><button class="seg-b" data-act="lgTab" data-v="selesai">Selesai <span class="mono" data-lgc="selesai"></span></button><button class="seg-b" data-act="lgTab" data-v="semua">Semua</button></div></div>
      <div class="split split-logistik"><div id="lg-list"></div><aside id="sj-panel"></aside></div>`,
    mount() { if (S.params.id) { S.sj.id = S.params.id; lihatSJ(S.params.id); } },
    update() { renderLogistik(); },
  };
}
function renderLogistik() {
  const box = $('#lg-list');
  if (!box) return;
  const all = daftarEntriLogistik();
  const aktif = all.filter((x) => x.status === REQ_ST.M || x.status === REQ_ST.K);
  const selesai = all.filter((x) => x.status === REQ_ST.D || x.status === REQ_ST.P || x.status === REQ_ST.T);
  $('[data-lgc="aktif"]') && ($('[data-lgc="aktif"]').textContent = aktif.length);
  $('[data-lgc="selesai"]') && ($('[data-lgc="selesai"]').textContent = selesai.length);
  $$('#lg-tabs [data-act="lgTab"]').forEach((b) => b.classList.toggle('on', b.dataset.v === S.logtab));

  const list = S.logtab === 'aktif' ? aktif : S.logtab === 'selesai' ? selesai : aktif.concat(selesai);
  const kosongAksi = isRs()
    ? '<button class="btn btn-primary" data-act="go" data-to="dispatch">Buka Smart Dispatch (e-Blangko)</button>'
    : '<button class="btn btn-primary" data-act="go" data-to="permintaan">Lihat Permintaan Masuk</button>';
  box.innerHTML = list.length ? list.map((x) => {
    const r = x.req;
    const bisaKonfirm = isRs() && x.status === REQ_ST.K;
    const bisaSJ = sudahDisetujui(x.status);
    const kebGanti = r?.daruratGolDarah ? 'O-' : (r?.kebutuhan || x.pasokan?.kode || 'O-');
    return `<article class="glass ship">
      <header>
        <div class="stk-row"><span class="id">${esc(x.idPermintaan && x.idPermintaan !== '-' ? x.idPermintaan : x.idStok)}</span>${x.idPermintaan && x.idPermintaan !== '-' ? `<span class="mono" style="font-size:.82rem;color:var(--ink-2)">(${esc(x.idStok)})</span>` : ''}</div>
        <div class="stk-row">${x.sos ? stiker('sos') : ''}${r ? stikerReq(r) : stikerStatus(x.pasokan)}</div>
      </header>
      <h3>${esc(x.info)}</h3>
      ${r ? stepperReq(r) : stepper(x.pasokan)}
      <dl>
        <div><dt>Unit penyedia</dt><dd>${esc(x.unitPengirim)}</dd></div>
        <div><dt>Kontak penyedia</dt><dd>${ic('phone')} <a href="${telHref(x.kontak)}">${esc(x.kontak)}</a></dd></div>
        <div><dt>RS tujuan / Ruangan</dt><dd>${esc(x.rsTujuan)}${r ? ' · ' + esc(r.ruanganAsal) : ''}</dd></div>
        <div><dt>Armada</dt><dd>${esc(x.armada)}</dd></div>
        ${r ? `<div><dt>Pasien / DPJP</dt><dd>${esc(r.inisialPasien)} (${esc(r.noRmPasien)}) · ${esc(r.dokterPeminta)}</dd></div>` : ''}
        <div><dt>Suhu awal / tiba</dt><dd class="mono">${x.suhuAwal != null ? fmtSuhu(x.suhuAwal) + ' °C' : '-'}${x.suhuSaatTiba != null ? ' -> ' + fmtSuhu(x.suhuSaatTiba) + ' °C' : ''}</dd></div>
      </dl>
      ${x.status === REQ_ST.T && r?.alasanPenolakan ? `<div class="req-reject-note">Ditolak PMI/BDRS: ${esc(r.alasanPenolakan)}</div>` : ''}
      ${x.status === REQ_ST.P ? `<div class="alert-putus"><b>${ic('warn')} RANTAI DINGIN PUTUS DI JALAN — Dilarang Ditransfusikan</b><p>Suhu saat tiba tercatat <b class="mono">${fmtSuhu(x.suhuSaatTiba)} °C</b> (di luar batas aman 1.0–8.0 °C). Segera ajukan stok pengganti.</p>${isRs() ? `<div><button type="button" class="btn btn-danger btn-sm" data-act="gantiStok" data-keb="${esc(kebGanti)}" data-sos="${x.sos ? '1' : '0'}" data-rm="${esc(r ? r.noRmPasien + ' / ' + r.inisialPasien : '')}" data-ruang="${esc(r?.ruanganAsal || 'IGD')}" data-diag="${esc(r?.diagnosis || '')}">${ic('siren')}Ajukan Stok Pengganti</button></div>` : ''}</div>` : ''}
      <div class="row">
        ${bisaKonfirm ? `<button type="button" class="btn btn-ok" data-act="konfirmasi" data-id="${esc(x.idStok)}">${ic('check')}Konfirmasi Diterima RS</button>` : ''}
        ${bisaSJ ? `<button type="button" class="btn btn-ghost" data-act="lihatSJ" data-id="${esc(x.idPermintaan && x.idPermintaan !== '-' ? x.idPermintaan : x.idStok)}">${ic('doc')}Pratinjau Surat Jalan</button>` : `<span class="hint">${x.status === REQ_ST.M ? 'Surat jalan terbit setelah disetujui PMI/BDRS.' : ''}</span>`}
      </div>
    </article>`;
  }).join('') : `<div class="glass card">${kosong('Belum ada pengiriman', 'Pengiriman e-Blangko muncul di sini setelah diajukan.', kosongAksi)}</div>`;
  renderSJ();
}

/* ---------- Modal Cek Suhu Saat Tiba di RS ---------- */
function bukaModalKonfirmasi(idTarget) {
  if (!isRs()) { toast('Konfirmasi penerimaan barang dilakukan oleh Petugas RS / Laboratorium.', 'warn'); return; }
  const p = S.stok.find((x) => x.id === idTarget || x.idPermintaanAktif === idTarget);
  const req = S.permintaan.find((r) => r.idPasokan === (p?.id || idTarget) || r.idPermintaan === idTarget);
  const idKirim = p ? p.id : idTarget;
  $('#modal-root').innerHTML = `<div class="overlay" data-act="tutupModal"><div class="glass modal" role="dialog" aria-modal="true" aria-labelledby="m-tiba-j">
    <div class="modal-h"><h2 id="m-tiba-j">Konfirmasi Diterima RS &amp; Cek Suhu</h2><button class="x" data-act="tutupModalBtn" aria-label="Tutup">${ic('x')}</button></div>
    <form data-form="konfirmasiTiba" novalidate><div id="form-err"></div>
      <input type="hidden" name="idPasokan" value="${esc(idKirim)}">
      <p style="font-size:.88rem;color:var(--ink-2);margin-bottom:.85rem">Verifikasi suhu boks pendingin saat tiba di <b>${esc(req?.rsTujuan || p?.rsTujuan || S.akun.unitRs)}</b> untuk pasokan <b class="mono">${esc(idKirim)}</b>${req ? ` (${esc(req.idPermintaan)})` : ''}.</p>
      <div class="field"><label for="m-suhu-tiba">Suhu Saat Tiba di RS (°C)</label><input id="m-suhu-tiba" name="suhuSaatTiba" type="number" step="0.1" value="3.8" required>
        <div class="quick">
          <button type="button" class="chip" data-act="suhuTibaContoh" data-v="3.8">3.8°C — Aman</button>
          <button type="button" class="chip red" data-act="suhuTibaContoh" data-v="10.5">10.5°C — Rantai Dingin Putus</button>
        </div>
      </div>
      <div class="suhu-live" id="suhu-tiba-live"></div>
      <div class="row" style="justify-content:flex-end"><button type="button" class="btn btn-ghost" data-act="tutupModalBtn">Batal</button><button type="submit" class="btn btn-ok">${ic('check')}Simpan Konfirmasi</button></div>
    </form></div></div>`;
  suhuTibaLive();
  $('#m-suhu-tiba').focus();
}
function suhuTibaLive() {
  const el = $('#suhu-tiba-live'), inp = $('#m-suhu-tiba');
  if (!el || !inp) return;
  const v = parseFloat(inp.value);
  if (Number.isNaN(v)) { el.innerHTML = '<span>Masukkan hasil pembacaan termometer saat barang tiba.</span>'; return; }
  el.innerHTML = v >= 1 && v <= 8
    ? `${stiker('aman')}<span>${fmtSuhu(v)} °C aman (1.0–8.0 °C). Status akan tercatat <b>DITERIMA RS</b> dan siap dipakai.</span>`
    : `${stiker('putus')}<span>${fmtSuhu(v)} °C di luar 1.0–8.0 °C! Sistem akan menandai <b>RANTAI DINGIN PUTUS DI JALAN — Dilarang Ditransfusikan</b>.</span>`;
}
async function doKonfirmasiTiba(f) {
  const idPasokan = f.elements.idPasokan.value;
  const suhuSaatTiba = parseFloat(f.elements.suhuSaatTiba.value);
  const btn = $('button[type="submit"]', f);
  btn.disabled = true;
  try {
    const r = await api('/api/stok/konfirmasi', { method: 'POST', body: { idPasokan, suhuSaatTiba } });
    if (!r.ok) { $('#form-err').innerHTML = `<div class="form-err" role="alert">${esc(pesanErr(r))}</div>`; btn.disabled = false; return; }
    await muatSemuaPetugas();
    if (S.sj.id && (S.sj.id === idPasokan || S.sj.id === r.data.permintaan?.idPermintaan)) lihatSJ(S.sj.id);

    if (r.data.suhuAman) {
      $('#modal-root').innerHTML = '';
      toast(r.data.pesan, 'ok', 'Diterima RS');
    } else {
      const req = r.data.permintaan;
      const keb = req?.daruratGolDarah ? 'O-' : (req?.kebutuhan || r.data.pasokan?.kode || 'O-');
      $('#modal-root').innerHTML = `<div class="overlay" data-act="tutupModal"><div class="glass modal" role="dialog" aria-modal="true" aria-labelledby="m-putus-j">
        <div class="modal-h"><h2 id="m-putus-j" style="color:var(--ruby-d)">Peringatan Rantai Dingin Putus</h2><button class="x" data-act="tutupModalBtn" aria-label="Tutup">${ic('x')}</button></div>
        <div class="alert-putus"><b>${ic('warn')} RANTAI DINGIN PUTUS DI JALAN — Dilarang Ditransfusikan</b>
          <p>Pasokan <b class="mono">${esc(idPasokan)}</b> tiba dengan suhu <b class="mono">${fmtSuhu(suhuSaatTiba)} °C</b> (di luar rentang aman 1.0–8.0 °C). Sistem otomatis memblokir pasokan dan mencatat insiden di Surat Jalan.</p></div>
        <div class="row" style="justify-content:flex-end">
          <button type="button" class="btn btn-ghost" data-act="tutupModalBtn">Tutup</button>
          <button type="button" class="btn btn-danger" data-act="gantiStok" data-keb="${esc(keb)}" data-sos="1" data-rm="${esc(req ? req.noRmPasien + ' / ' + req.inisialPasien : '')}" data-ruang="${esc(req?.ruanganAsal || 'IGD')}" data-diag="${esc(req?.diagnosis || '')}">${ic('siren')}Ajukan Stok Pengganti</button>
        </div></div></div>`;
      toast('RANTAI DINGIN PUTUS DI JALAN (' + fmtSuhu(suhuSaatTiba) + ' °C) — Dilarang Ditransfusikan!', 'err', 'Rantai Dingin Putus');
    }
  } catch (e) { $('#form-err').innerHTML = `<div class="form-err">${esc(e.message)}</div>`; btn.disabled = false; }
}

/* ---------- Surat Jalan Resmi 1 Halaman A4 ---------- */
async function lihatSJ(id) {
  S.sj.id = id; S.sj.error = '';
  try {
    const r = await api('/api/surat-jalan?id=' + encodeURIComponent(id));
    if (r.ok) S.sj.data = r.data; else { S.sj.data = null; S.sj.error = pesanErr(r); }
  } catch (e) { S.sj.data = null; S.sj.error = e.message; }
  renderSJ();
}
function parseFieldSJ(isi, label) {
  const m = String(isi || '').match(new RegExp('^' + label + '\\s*:\\s*(.+)$', 'm'));
  return m ? m[1].trim() : '-';
}
function buatDokumenSJ(d) {
  const p = S.stok.find((x) => x.id === d.id);
  const req = S.permintaan.find((r) => r.idPermintaan === d.idPermintaan || r.idPasokan === d.id);
  const urgensi = parseFieldSJ(d.isi, 'Status Urgensi');
  const isSos = req ? !!req.sos : (p ? !!p.sos : urgensi.includes('SOS'));
  const waktuCetak = parseFieldSJ(d.isi, 'Waktu Cetak');
  const waktuKirim = parseFieldSJ(d.isi, 'Waktu Kirim');
  const waktuTerima = parseFieldSJ(d.isi, 'Waktu Diterima');
  const noBlangko = req?.idPermintaan || d.idPermintaan || parseFieldSJ(d.isi, 'No\\. e-Blangko');
  const ruangan = req?.ruanganAsal || parseFieldSJ(d.isi, 'Ruangan Asal');
  const noRm = req?.noRmPasien || parseFieldSJ(d.isi, 'No\\. RM Pasien');
  const pasien = req?.inisialPasien || (p && p.infoPasien !== '-' ? p.infoPasien : parseFieldSJ(d.isi, 'Inisial Pasien'));
  const dokter = req?.dokterPeminta || parseFieldSJ(d.isi, 'Dokter Peminta');
  const diagnosis = req?.diagnosis || parseFieldSJ(d.isi, 'Diagnosis');
  const sampel = req?.statusSampel || parseFieldSJ(d.isi, 'Status Sampel');
  const detail = p ? p.info : parseFieldSJ(d.isi, 'Detail Pasokan');
  const suhuAwal = p ? fmtSuhu(p.suhu) + ' °C' : parseFieldSJ(d.isi, 'Suhu Awal Unit').split('(')[0].trim();
  const suhuTibaNum = req?.suhuSaatTiba ?? p?.suhuSaatTiba;
  const suhuTibaStr = suhuTibaNum != null ? fmtSuhu(suhuTibaNum) + ' °C' : '-';
  const unitAsal = p ? p.unitPengirim : parseFieldSJ(d.isi, 'Unit Pengirim');
  const kontak = p ? p.kontak : parseFieldSJ(d.isi, 'Kontak Pengirim');
  const rsTujuan = p ? p.rsTujuan : parseFieldSJ(d.isi, 'RS Tujuan');
  const armada = p ? p.armada : parseFieldSJ(d.isi, 'Armada Kirim');
  const status = p ? p.statusLogistik : parseFieldSJ(d.isi, 'Status Kirim');
  const putus = status === ST.P || (suhuTibaNum != null && (suhuTibaNum < 1 || suhuTibaNum > 8));
  const stCls = putus ? 'putus' : (status === ST.D ? 'terima' : 'kirim');

  return `<article class="sj-doc" aria-label="Surat Jalan Distribusi Medis Darurat">
    <header class="sj-head">
      <div class="sj-brand">
        <svg viewBox="0 0 48 48" width="38" height="38" aria-hidden="true">
          <rect x="2" y="2" width="44" height="44" rx="13" fill="#5CC0E4" stroke="#ffffff" stroke-opacity=".65" stroke-width="1.5"/>
          <path d="M24 9.5c4.6 5.4 8.5 9.6 8.5 14.4a8.5 8.5 0 0 1-17 0c0-4.8 3.9-9 8.5-14.4z" fill="#ffffff"/>
          <path d="M24 17.5v12M18 23.5h12" stroke="#C82338" stroke-width="3.2" stroke-linecap="round"/>
        </svg>
        <div>
          <h3>SURAT JALAN DISTRIBUSI MEDIS &amp; E-BLANGKO</h3>
          <p>Sistem Koordinasi Rantai Dingin BDRS &amp; UTD PMI</p>
        </div>
      </div>
      <div class="sj-meta">
        <div class="sj-no">No. SJ-${esc(d.id)}${noBlangko && noBlangko !== '-' ? ' · ' + esc(noBlangko) : ''}</div>
        <div class="sj-time">Cetak: ${esc(waktuCetak)}</div>
        <span class="sj-urg ${isSos ? 'sos' : 'reg'}">${isSos ? 'DARURAT SOS CODE RED' : 'REGULER'}</span>
      </div>
    </header>
    <div class="sj-body">
      <div class="sj-strip ${putus ? 'bad' : ''}">
        <span class="sj-strip-t">${putus ? `PERINGATAN: Suhu tiba <span class="mono">${esc(suhuTibaStr)}</span> — RANTAI DINGIN PUTUS DI JALAN (DILARANG TRANSFUSI)` : `Rantai Dingin Awal: <span class="mono">${esc(suhuAwal)}</span>${suhuTibaNum != null ? ` · Tiba RS: <span class="mono">${esc(suhuTibaStr)}</span>` : ''} — TERVERIFIKASI AMAN 1.0–8.0 °C`}</span>
        <span class="sj-st ${stCls}">${esc(status)}</span>
      </div>
      <div class="sj-grid">
        <section class="sj-box">
          <h4>Data e-Blangko Pemohon RS</h4>
          <dl class="sj-dl">
            <div><dt>No. e-Blangko</dt><dd class="mono">${esc(noBlangko)}</dd></div>
            <div><dt>Ruangan Asal</dt><dd>${esc(ruangan)}</dd></div>
            <div><dt>RM / Pasien</dt><dd>${esc(noRm)} / ${esc(pasien)}</dd></div>
            <div><dt>Dokter (DPJP)</dt><dd>${esc(dokter)}</dd></div>
            <div><dt>Diagnosis</dt><dd>${esc(diagnosis)}</dd></div>
            <div><dt>Status Sampel</dt><dd>${esc(sampel)}</dd></div>
          </dl>
        </section>
        <section class="sj-box">
          <h4>Rute, Armada &amp; Rantai Dingin</h4>
          <dl class="sj-dl">
            <div><dt>Unit Pengirim</dt><dd>${esc(unitAsal)}</dd></div>
            <div><dt>Kontak Unit</dt><dd class="mono">${esc(kontak)}</dd></div>
            <div><dt>RS Tujuan</dt><dd>${esc(rsTujuan)}</dd></div>
            <div><dt>Armada Kirim</dt><dd>${esc(armada)}</dd></div>
            <div><dt>Waktu Kirim</dt><dd class="mono">${esc(waktuKirim)}</dd></div>
            <div><dt>Tiba / Suhu RS</dt><dd class="mono">${esc(waktuTerima)} · ${esc(suhuTibaStr)}</dd></div>
          </dl>
        </section>
      </div>
      <table class="sj-tbl">
        <thead><tr><th>Kode</th><th>Pasokan Medis</th><th>Suhu Awal</th><th>Suhu Tiba</th><th>Validasi Cold-Chain</th><th>Status Logistik</th></tr></thead>
        <tbody><tr><td class="mono"><b>${esc(d.id)}</b></td><td>${esc(detail)}</td><td class="mono">${esc(suhuAwal)}</td><td class="mono">${esc(suhuTibaStr)}</td><td style="color:${putus ? '#8F1527' : '#0F7352'};font-weight:700">${putus ? 'RANTAI PUTUS' : 'AMAN 1–8 °C'}</td><td><b>${esc(status)}</b></td></tr></tbody>
      </table>
      <div class="sj-signs">
        <div class="sj-sign"><b>Petugas UTD PMI / BDRS</b><div class="spc"></div><div class="ln">Nama / Tanggal</div></div>
        <div class="sj-sign"><b>Kurir / Armada Medis</b><div class="spc"></div><div class="ln">Nama / Tanggal</div></div>
        <div class="sj-sign"><b>Petugas Penerima RS/Lab</b><div class="spc"></div><div class="ln">Nama / Tanggal</div></div>
      </div>
      <footer class="sj-foot">
        <span class="sj-stamp">DOKUMEN SAH OTORITAS MEDIS TERPUSAT</span>
        <span class="mono">Arsip: ${esc(d.file || ('SuratJalan_' + d.id + '.txt'))}</span>
      </footer>
    </div>
  </article>`;
}
function renderSJ() {
  const box = $('#sj-panel');
  if (!box) return;
  const d = S.sj.data;
  const p = d ? S.stok.find((x) => x.id === d.id) : null;
  const req = d ? S.permintaan.find((r) => r.idPermintaan === d.idPermintaan || r.idPasokan === d.id) : null;
  const sig = d ? `${d.id}|${req?.statusPermintaan || p?.statusLogistik || ''}|${req?.suhuSaatTiba ?? p?.suhuSaatTiba ?? ''}|${d.file || ''}` : `empty|${S.sj.error || ''}`;
  if (box.dataset.sig === sig) return;
  box.dataset.sig = sig;
  box.innerHTML = d ? `<div class="glass card detail"><div class="card-h"><h2>${ic('doc')} Surat Jalan <span class="mono" style="font-family:var(--f-mono)">${esc(d.id)}</span></h2>${stiker('verif')}</div>
      <div class="sj-preview-wrap">${buatDokumenSJ(d)}</div>
      <p style="font-size:.78rem;color:var(--ink-3);margin:.6rem 0">Berkas .txt tersimpan di server: <span class="mono">${esc(d.file)}</span></p>
      <div class="row"><button class="btn btn-primary" data-act="cetakSJ">${ic('print')}Cetak / Simpan PDF</button><button class="btn btn-ghost" data-act="unduhSJ">${ic('download')}Unduh File .TXT</button><button class="btn btn-ghost" data-act="tutupSJ">Tutup</button></div></div>`
    : `<div class="glass card detail">${S.sj.error ? `<div class="form-err">${esc(S.sj.error)}</div>` : ''}${kosong('Pratinjau surat jalan', 'Klik "Pratinjau Surat Jalan" pada pengiriman yang sudah disetujui PMI/BDRS untuk melihat dokumen resmi, mencetak PDF 1 halaman A4, atau mengunduh file .txt.')}</div>`;
}

/* ============================== Aksi (delegasi event) ============================== */
const ACT = {
  go: (t) => { location.hash = '#/' + t.dataset.to; },
  goSos: () => { S.dispatch.mode = 'sos'; S.sos.aktif = true; if (S.route === 'dispatch') syncDispatch(); else location.hash = '#/dispatch'; updateRibbon(); },
  goStat: (t) => {
    const st = t.dataset.status || '';
    if (st.startsWith('route:')) { location.hash = '#/' + st.slice(6); return; }
    S.sf = { q: '', jenis: '', status: st, unit: '', hal: 1 };
    location.hash = '#/stok';
  },
  scrollTo: (t) => $('#' + t.dataset.to)?.scrollIntoView({ behavior: 'smooth', block: 'start' }),
  logout: async () => {
    try { await api('/api/auth/logout', { method: 'POST', body: {} }); } catch (e) { /* tetap keluar */ }
    clearToken();
    S.akun = null; S.sos = { aktif: false, info: '' }; S.dispatch = { mode: 'reguler', hasil: null, unitId: '' }; S.stok = []; S.permintaan = []; S.ring = {};
    toast('Anda telah keluar dari mode petugas.', 'info', 'Keluar');
    if (location.hash === '#/') route(); else location.hash = '#/';
  },
  demo: (t) => doDemo(t),
  pubKode: (t) => { const k = t.dataset.kode; S.pub.kode = S.pub.kode === k ? '' : k; S.pub.q = ''; S.pub.hal = 1; const i = $('[data-input="pubQ"]'); if (i) i.value = ''; cariPublik(); },
  pubJenis: (t) => { S.pub.jenis = t.dataset.v; S.pub.hal = 1; syncChips(); cariPublik(); },
  pubReset: () => { Object.assign(S.pub, { q: '', jenis: '', status: '', kode: '', hal: 1 }); $('[data-input="pubQ"]').value = ''; $('[data-input="pubStatus"]').value = ''; syncChips(); cariPublik(); },
  pilih: (t) => { S.sel = t.dataset.id; renderTabelStok(); },
  sfReset: () => { S.sf = { q: '', jenis: '', status: '', unit: '', hal: 1 }; route(); },
  pager: (t) => {
    const hal = parseInt(t.dataset.hal, 10) || 1;
    if (t.dataset.target === 'pub') { S.pub.hal = hal; renderPublik(); $('#radar')?.scrollIntoView({ behavior: 'smooth', block: 'start' }); }
    else { S.sf.hal = hal; renderTabelStok(); }
  },
  pilihUnitSiaga: (t) => {
    const id = t.dataset.id;
    const f = $('form[data-form="dispatch"]');
    if (!f) return;
    S.dispatch.unitId = id;
    isiUnitDispatch();
    renderPanelSiaga();
    const item = S.stok.find((p) => p.id === id);
    toast(`Unit ${item ? item.unitPengirim + ' (' + id + ')' : id} dipilih untuk e-Blangko.`, 'info', 'Unit dipilih');
  },
  isiDemoBlangko: (t) => isiPresetBlangko(t.dataset.preset),
  setSampel: (t) => {
    const f = $('form[data-form="dispatch"]');
    if (!f) return;
    if (t.dataset.val === 'darurat') {
      S.dispatch.mode = 'sos';
      S.sos.aktif = true;
      f.elements.unknown.checked = true;
    } else {
      f.elements.unknown.checked = false;
    }
    syncDispatch();
  },
  tambahStok: () => bukaModalStok(),
  tutupModal: (t, e) => { if (e.target === t) $('#modal-root').innerHTML = ''; },
  tutupModalBtn: () => { $('#modal-root').innerHTML = ''; },
  mJenis: (t) => { $$('#m-jenis .seg-b').forEach((b) => b.classList.toggle('on', b === t)); $$('[data-grp]').forEach((g) => { g.hidden = g.dataset.grp !== t.dataset.v; }); },
  suhuContoh: (t) => { $('#m-suhu').value = t.dataset.v; suhuLive(); },
  suhuTibaContoh: (t) => { $('#m-suhu-tiba').value = t.dataset.v; suhuTibaLive(); },
  alasanContoh: (t) => { $('#m-alasan').value = t.dataset.v; },
  setujuiReq: (t) => setujuiReq(t.dataset.id, t),
  tolakReq: (t) => bukaModalTolak(t.dataset.id),
  pmiFilter: (t) => { S.pmiFilter = t.dataset.v; renderPermintaan(); },
  pmiStatus: (t) => { S.pmiStatus = t.dataset.v; renderPermintaan(); },
  konfirmasi: (t) => bukaModalKonfirmasi(t.dataset.id),
  gantiStok: (t) => {
    $('#modal-root').innerHTML = '';
    S.dispatchPrefill = {
      sos: t.dataset.sos === '1',
      kebutuhan: t.dataset.keb || 'O-',
      daruratGolDarah: t.dataset.keb === 'O-',
      rmInisial: t.dataset.rm || '',
      ruanganAsal: t.dataset.ruang || 'IGD',
      diagnosis: t.dataset.diag || 'Trauma Kecelakaan',
    };
    S.dispatch.hasil = null;
    S.dispatch.unitId = '';
    location.hash = '#/dispatch';
  },
  keSJ: (t) => { S.sj = { id: t.dataset.id, data: null, error: '' }; location.hash = '#/logistik?id=' + encodeURIComponent(t.dataset.id); },
  lihatSJ: (t) => lihatSJ(t.dataset.id),
  lgTab: (t) => { S.logtab = t.dataset.v; renderLogistik(); },
  tutupSJ: () => { S.sj = { id: null, data: null, error: '' }; renderSJ(); },
  unduhSJ: () => {
    if (!S.sj.data) return;
    const a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob([S.sj.data.isi], { type: 'text/plain;charset=utf-8' }));
    a.download = S.sj.data.file || 'SuratJalan.txt';
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 500);
    toast('Berkas ' + a.download + ' diunduh.', 'ok', 'Surat jalan');
  },
  cetakSJ: () => {
    if (!S.sj.data) return;
    const pr = $('#print-root');
    if (pr) pr.innerHTML = buatDokumenSJ(S.sj.data);
    document.body.classList.add('print-sj');
    window.print();
  },
  mode: (t) => { S.dispatch.mode = t.dataset.mode; S.sos.aktif = t.dataset.mode === 'sos'; if (!S.sos.aktif) S.sos.info = ''; syncDispatch(); },
  sosOff: () => { S.sos = { aktif: false, info: '' }; S.dispatch.mode = 'reguler'; if (S.route === 'dispatch') syncDispatch(); else updateRibbon(); toast('Mode SOS dimatikan. Tampilan kembali normal.', 'info'); },
  resetDispatch: () => {
    S.sos = { aktif: false, info: '' }; S.dispatch = { mode: 'reguler', hasil: null, unitId: '' };
    const f = $('form[data-form="dispatch"]'); f.reset(); f.elements.rsTujuan.value = S.akun.unitRs; f.elements.dokterPeminta.value = S.akun.namaLengkap;
    syncDispatch(); renderHasil(); renderPanelSiaga(); toast('Formulir e-Blangko telah direset.', 'info', 'Reset');
  },
  clearLog: async () => {
    try { const r = await api('/api/logs/clear', { method: 'POST', body: {} }); if (r.ok) toast('Log radar dibersihkan.', 'ok'); } catch (e) { toast(e.message, 'err'); }
    muatLog();
  },
  bukaProfil: () => bukaModalProfil(),
};
const FORMS = { login: doLogin, register: doRegister, profil: doSimpanProfil, stok: doTambahStok, dispatch: doDispatch, tolakReq: doTolakReq, konfirmasiTiba: doKonfirmasiTiba };
const cariPublikTunda = debounce(cariPublik, 180);
const INPUTS = {
  pubQ: (v) => { S.pub.q = v; S.pub.hal = 1; if (BLOOD_RE.test(v.trim())) S.pub.kode = ''; syncChips(); cariPublikTunda(); },
  pubStatus: (v) => { S.pub.status = v; S.pub.hal = 1; cariPublik(); },
  sfQ: (v) => { S.sf.q = v; S.sf.hal = 1; renderTabelStok(); },
  sfJenis: (v) => { S.sf.jenis = v; S.sf.hal = 1; renderTabelStok(); },
  sfStatus: (v) => { S.sf.status = v; S.sf.hal = 1; renderTabelStok(); },
  sfUnit: (v) => { S.sf.unit = v; S.sf.hal = 1; renderTabelStok(); },
};

document.addEventListener('click', (e) => {
  const t = e.target.closest('[data-act]');
  if (t && ACT[t.dataset.act]) { ACT[t.dataset.act](t, e); }
});
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape' && $('#modal-root').innerHTML) $('#modal-root').innerHTML = '';
  if ((e.key === 'Enter' || e.key === ' ') && e.target.matches('tr[data-act="pilih"], [data-act="pilihUnitSiaga"]')) {
    e.preventDefault();
    ACT[e.target.dataset.act](e.target);
  }
});
document.addEventListener('input', (e) => {
  const k = e.target.dataset?.input;
  if (k && INPUTS[k]) INPUTS[k](e.target.value);
  if (e.target.id === 'm-suhu') suhuLive();
  if (e.target.id === 'm-suhu-tiba') suhuTibaLive();
});
document.addEventListener('change', (e) => {
  const k = e.target.dataset?.input;
  if (k && INPUTS[k] && e.target.tagName === 'SELECT') INPUTS[k](e.target.value);
  if (e.target.id === 'r-peran' || e.target.id === 'r-unit-select') syncPeranDaftar();
  if (e.target.name === 'unknown') syncDispatch();
  if (e.target.id === 'd-keb') { S.dispatch.unitId = ''; isiUnitDispatch(); renderPanelSiaga(); }
  if (e.target.id === 'd-unit') { S.dispatch.unitId = e.target.value; renderPanelSiaga(); }
});
document.addEventListener('submit', (e) => {
  const f = e.target.closest('form[data-form]');
  if (f) { e.preventDefault(); FORMS[f.dataset.form]?.(f); }
});
window.addEventListener('afterprint', () => {
  document.body.classList.remove('print-sj');
  const pr = $('#print-root');
  if (pr) pr.innerHTML = '';
});

/* ============================== Router & Auto-Refresh 3 Detik ============================== */
const PAGES = {
  '': pageHome, alur: pageHome, masuk: pageAuth, daftar: pageAuth,
  dashboard: pageDashboard, permintaan: pagePermintaan, stok: pageStok, dispatch: pageDispatch, logistik: pageLogistik,
};
const PETUGAS = new Set(['dashboard', 'permintaan', 'stok', 'dispatch', 'logistik']);

function route() {
  const [nama, qs] = location.hash.replace(/^#\/?/, '').split('?');
  S.route = nama in PAGES ? nama : '';
  S.params = Object.fromEntries(new URLSearchParams(qs || ''));
  if (PETUGAS.has(S.route) && !S.akun) { toast('Silakan masuk sebagai petugas terlebih dahulu.', 'warn', 'Akses petugas'); location.hash = '#/masuk'; return; }
  if ((S.route === 'masuk' || S.route === 'daftar') && S.akun) { location.hash = '#/dashboard'; return; }
  if (S.route === 'permintaan' && !isPmi()) { toast('Halaman Permintaan Masuk khusus Petugas UTD PMI / BDRS.', 'info'); location.hash = '#/dashboard'; return; }
  if (S.route === 'dispatch' && !isRs()) { toast('Pengajuan e-Blangko khusus Petugas RS / Laboratorium.', 'info'); location.hash = '#/permintaan'; return; }

  S.page = PAGES[S.route]();
  $('#app').innerHTML = PETUGAS.has(S.route) ? shell(S.route, S.page.html) : S.page.html;
  renderNav();
  S.page.mount?.();
  S.page.update?.();
  if (PETUGAS.has(S.route)) muatSemuaPetugas();
  updateChrome();
  if (S.route === 'alur') setTimeout(() => $('#alur')?.scrollIntoView({ behavior: 'smooth' }), 80);
  else window.scrollTo(0, 0);
}

async function refreshLatar() {
  if (document.hidden || S.polling) return;
  S.polling = true;
  try {
    if (PETUGAS.has(S.route) && S.akun) {
      await muatSemuaPetugas(true);
      if (S.route === 'logistik' && S.sj.id && S.sj.data) {
        const sjRes = await api('/api/surat-jalan?id=' + encodeURIComponent(S.sj.id));
        if (sjRes.ok) {
          const linkedReq = S.permintaan.find((r) => r.idPermintaan === sjRes.data.idPermintaan || r.idPasokan === sjRes.data.id);
          const sigBaru = `${sjRes.data.id}|${linkedReq?.statusPermintaan || ''}|${linkedReq?.suhuSaatTiba ?? ''}`;
          if (sigBaru !== S.sj.sig) { S.sj.sig = sigBaru; S.sj.data = sjRes.data; renderSJ(); }
        }
      }
    } else if (S.route === '' || S.route === 'alur') {
      await cariPublik(true);
    }
  } catch (e) { /* abaikan error sementara saat polling */ }
  S.polling = false;
}

async function boot() {
  pasangGradien();
  try {
    await Promise.race([
      Promise.all([document.fonts.load('700 11px "Plus Jakarta Sans"'), document.fonts.load('500 14px "IBM Plex Mono"'), document.fonts.load('800 20px "Bricolage Grotesque"')]),
      new Promise((r) => setTimeout(r, 1800)),
    ]);
  } catch (e) { /* lanjut dengan font cadangan */ }
  await muatMe();
  window.addEventListener('hashchange', route);
  route();
  setInterval(refreshLatar, 3000);
}
boot();
