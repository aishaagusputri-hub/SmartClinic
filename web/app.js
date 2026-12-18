(() => {
  'use strict';

  const appEl = document.getElementById('app');
  const overlayEl = document.getElementById('overlay');
  const toastEl = document.getElementById('toast');

  const NAV = [
    { id: 'dashboard', label: 'Dashboard' },
    { id: 'patients', label: 'Data Pasien' },
    { id: 'doctors', label: 'Data Dokter' },
    { id: 'appointments', label: 'Appointment' },
    { id: 'queues', label: 'Antrean Pasien' },
    { id: 'payments', label: 'Pembayaran' },
    { id: 'reports', label: 'Laporan Klinik' },
  ];

  const PAGES = {
    dashboard: {
      num: '01', label: 'Dashboard',
      sub: 'Ringkasan seluruh data klinik dan appointment terbaru.',
      domain: 'Domain: Patient · Doctor · Appointment · QueueManager · PaymentRecord',
    },
    patients: {
      num: '02', label: 'Data Pasien',
      sub: 'Temukan pasien, buka detail, atau tambahkan pasien sebelum membuat appointment.',
      domain: 'Domain: Patient (turunan Person) · riwayat dari Appointment',
    },
    doctors: {
      num: '03', label: 'Data Dokter',
      sub: 'Lihat dokter, spesialisasi, dan waktu praktik sebelum memilih jadwal.',
      domain: 'Domain: Doctor (turunan Person) · ketersediaan digunakan pada Appointment',
    },
    appointments: {
      num: '04', label: 'Appointment',
      sub: 'Kelola appointment dari pembuatan hingga pembatalan atau penyelesaian.',
      domain: 'Domain: Appointment → Patient · Doctor · MedicalService',
    },
    queues: {
      num: '05', label: 'Antrean Pasien',
      sub: 'Catat kedatangan dan panggil pasien berdasarkan urutan antrean.',
      domain: 'Domain: QueueManager · Appointment',
    },
    payments: {
      num: '06', label: 'Pembayaran',
      sub: 'Lihat biaya layanan, catat metode pembayaran, dan tandai transaksi lunas.',
      domain: 'Domain: PaymentRecord → Appointment → MedicalService',
    },
    reports: {
      num: '07', label: 'Laporan Klinik',
      sub: 'Ringkasan seluruh data klinik, tanpa filter periode yang belum diimplementasikan.',
      domain: 'Domain: ClinicReport · interface DapatDilaporkan',
    },
  };

  const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];
  const MONTHS_LONG = ['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'];
  const FALLBACK_FEES = { 'Konsultasi': 150000, 'Pemeriksaan Lab': 200000 };

  const state = {
    view: 'dashboard',
    summary: null,
    patients: null,
    doctors: null,
    appointments: null,
    queues: null,
    payments: null,
    reports: null,
    search: '',
    focusSearch: false,
    error: '',
    form: {},
    detail: null,
  };

  const auth = {
    token: (() => {
      try { return localStorage.getItem('smartclinic.token') || ''; } catch (error) { return ''; }
    })(),
    user: null,
    error: '',
  };

  let lastRenderedView = null;

  // --------------------------------------------------------------- helpers

  const esc = (value) => String(value == null ? '' : value)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');

  const money = (value) => 'Rp' + Number(value || 0).toLocaleString('id-ID');
  const pad3 = (value) => String(value).padStart(3, '0');

  function splitSchedule(value) {
    const raw = String(value || '').trim();
    const [date = '', time = ''] = raw.split(' ');
    return { date, time: time.slice(0, 5) };
  }

  function dateLabel(value) {
    const { date } = splitSchedule(value);
    if (!date) return '';
    const [year, month, day] = date.split('-');
    if (!month) return date;
    return `${Number(day)} ${MONTHS[Number(month) - 1]} ${year}`;
  }

  function longDate(value) {
    const { date } = splitSchedule(value);
    if (!date) return '';
    const [year, month, day] = date.split('-');
    return `${Number(day)} ${MONTHS_LONG[Number(month) - 1]} ${year}`;
  }

  function timeLabel(value) {
    const { time } = splitSchedule(value);
    return time.replace(':', '.');
  }

  function nowTime() {
    const now = new Date();
    return `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
  }

  function nowDate() {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
  }

  function fees() {
    return (state.summary && state.summary.fees) || FALLBACK_FEES;
  }

  function paymentMethods() {
    return (state.summary && state.summary.paymentMethods) || ['CASH', 'QRIS', 'TRANSFER', 'DEBIT'];
  }

  function feeOf(service) {
    return Number(fees()[service] || 0);
  }

  const ICONS = {
    logo: `<svg viewBox="0 0 14 14" aria-hidden="true"><rect x="5.6" y="0" width="2.8" height="14" rx="1" fill="#fff"/><rect x="0" y="5.6" width="14" height="2.8" rx="1" fill="#fff"/></svg>`,
    home: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5 10.5 12 3.2l8.5 7.3V20a1 1 0 0 1-1 1h-5v-6h-5v6h-5a1 1 0 0 1-1-1z"/></svg>`,
    users: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="7.2" r="3"/><path d="M3.5 20c0-3.1 2.5-5.4 5.5-5.4s5.5 2.3 5.5 5.4"/><circle cx="17.4" cy="8.4" r="2.3"/><path d="M15.8 14.4c2.7.3 4.7 2.3 4.7 5"/></svg>`,
    doctor: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M6.5 3v5.2a2.8 2.8 0 0 0 5.6 0V3"/><path d="M6.5 3H5v5.2A4.3 4.3 0 0 0 9.3 12.5"/><path d="M12.1 3h1.5v5.2a4.3 4.3 0 0 1-4.3 4.3"/><path d="M9.3 12.5V15a4.5 4.5 0 0 0 9 0v-2.6"/><circle cx="18.3" cy="10.4" r="2"/></svg>`,
    calendar: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="3.5" y="5" width="17" height="15.5" rx="2"/><path d="M3.5 9.8h17"/><path d="M8 3.2V6M16 3.2V6"/></svg>`,
    queue: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="4.5" width="4" height="4" rx="1"/><rect x="4" y="15" width="4" height="4" rx="1"/><path d="M11 6.5h9M11 17h9"/></svg>`,
    wallet: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="3.5" y="6" width="17" height="14" rx="2"/><path d="M3.5 10.2h17"/><path d="M15.8 15.2h2"/></svg>`,
    chart: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="3.5" y="3.5" width="17" height="17" rx="2"/><path d="M7.8 16v-3.6M12 16V8.4M16.2 16v-5"/></svg>`,
    search: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"><circle cx="10.8" cy="10.8" r="6.4"/><path d="m15.6 15.6 4.4 4.4"/></svg>`,
    eye: `<svg class="icon-eye" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M2.5 12s3.5-6.2 9.5-6.2S21.5 12 21.5 12 18 18.2 12 18.2 2.5 12 2.5 12Z"/><circle cx="12" cy="12" r="2.8"/></svg>`,
    eyeOff: `<svg class="icon-eye-off" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M4 4l16 16"/><path d="M9.9 5.9A9.3 9.3 0 0 1 12 5.6c6 0 9.5 6.2 9.5 6.2a17 17 0 0 1-3.2 3.9"/><path d="M6.3 7.4A17 17 0 0 0 2.5 12S6 18.2 12 18.2a9.6 9.6 0 0 0 3.5-.7"/><path d="M10.2 10.2a2.8 2.8 0 0 0 3.9 3.9"/></svg>`,
    logout: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 3.5h4A1.5 1.5 0 0 1 20 5v14a1.5 1.5 0 0 1-1.5 1.5h-4"/><path d="M10 8l-4 4 4 4"/><path d="M6 12h9"/></svg>`,
  };

  function icon(name) {
    return ICONS[name] || '';
  }

  function pill(label, tone) {
    return `<span class="pill${tone && tone !== 'purple' ? ' ' + tone : ''}">${esc(label)}</span>`;
  }

  function apptStatus(appointment) {
    if (appointment.queueStatus === 'WAITING') return pill('Menunggu', 'amber');
    if (appointment.queueStatus === 'CALLED') return pill('Dipanggil');
    if (appointment.status === 'COMPLETED') return pill('Selesai', 'green');
    if (appointment.status === 'CANCELLED') return pill('Dibatalkan', 'neutral');
    return pill('Terjadwal');
  }

  function emptyRow(text, cols) {
    return `<div class="empty-row" style="--cols:${cols}">${esc(text)}</div>`;
  }

  function actionButton(label, action, id, extra) {
    return `<button class="btn" data-act="${action}"${id ? ` data-id="${esc(id)}"` : ''}${extra || ''}>${esc(label)}</button>`;
  }

  // ------------------------------------------------------------------- api

  async function request(path, options) {
    const config = Object.assign({}, options);
    config.headers = Object.assign({}, options && options.headers);
    if (auth.token) config.headers.Authorization = 'Bearer ' + auth.token;
    let response;
    try {
      response = await fetch(path, config);
    } catch (error) {
      throw new Error('Tidak dapat menghubungi server. Jalankan ApiServer lalu muat ulang halaman.');
    }
    const raw = await response.text();
    let data = null;
    try { data = raw ? JSON.parse(raw) : null; } catch (error) { data = null; }
    if (response.status === 401) {
      storeToken('');
      auth.user = null;
      const message = (data && data.error) || 'Sesi berakhir. Silakan login kembali.';
      renderLogin(message);
      throw new Error(message);
    }
    if (!response.ok) {
      throw new Error((data && data.error) || 'Permintaan gagal (' + response.status + ').');
    }
    return data;
  }

  function get(path) {
    return request(path);
  }

  function post(path, data) {
    return request(path, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: new URLSearchParams(data).toString(),
    });
  }

  async function loadView() {
    state.error = '';
    try {
      const view = state.view;
      const pageRequest = (() => {
        switch (view) {
          case 'patients':
            return get('/api/patients?q=' + encodeURIComponent(state.search));
          case 'doctors':
            return get('/api/doctors');
          case 'appointments':
            return get('/api/appointments');
          case 'queues':
          case 'called':
            return get('/api/queues');
          case 'payments':
            return get('/api/payments');
          case 'reports':
            return Promise.all([get('/api/reports'), get('/api/payments')]);
          default:
            return Promise.resolve(null);
        }
      })();
      const [summary, data] = await Promise.all([get('/api/summary'), pageRequest]);
      state.summary = summary;
      if (view === 'patients') state.patients = data;
      else if (view === 'doctors') state.doctors = data;
      else if (view === 'appointments') state.appointments = data;
      else if (view === 'queues' || view === 'called') state.queues = data;
      else if (view === 'payments') state.payments = data;
      else if (view === 'reports') {
        state.reports = data[0];
        state.payments = data[1];
      }
    } catch (error) {
      state.error = error.message;
    }
  }

  let loadSeq = 0;

  async function reload() {
    const seq = ++loadSeq;
    await loadView();
    if (seq !== loadSeq) return;
    state.loading = false;
    render();
  }

  // --------------------------------------------------------------- render

  function navItem(item) {
    const active = state.view === item.id || (item.id === 'queues' && state.view === 'called');
    return `<button class="nav-item${active ? ' is-active' : ''}" data-act="goto" data-view="${item.id}">
      ${icon(item.id === 'dashboard' ? 'home' : item.id === 'patients' ? 'users' : item.id === 'doctors' ? 'doctor' : item.id === 'appointments' ? 'calendar' : item.id === 'queues' ? 'queue' : item.id === 'payments' ? 'wallet' : 'chart')}
      <span>${esc(item.label)}</span>
    </button>`;
  }

  function header(page) {
    return `<header class="page-header">
      <div class="page-heading">
        <div class="page-title">${esc(page.label)}</div>
        <div class="page-sub">${esc(page.sub)}</div>
      </div>
      <div class="page-meta">Data ilustrasi · 4 Des 2026</div>
    </header>`;
  }

  function band(label, strong, text) {
    return `<footer class="band">
      <div class="band-label">SMARTCLINIC&nbsp; / &nbsp;${esc(label.toUpperCase())}</div>
      <div class="band-strong">${esc(strong)}</div>
      <div class="band-text">${esc(text)}</div>
    </footer>`;
  }

  function shell(inner, page) {
    const user = auth.user || { name: 'Admin Klinik', email: '' };
    const initials = String(user.name || 'A').split(' ').filter(Boolean)
      .map((part) => part.charAt(0)).slice(0, 2).join('').toUpperCase();
    return `<aside class="sidebar">
      <div class="brand"><div class="brand-mark">${icon('logo')}</div><div class="brand-name">SmartClinic</div></div>
      <div class="brand-sub">Sistem Manajemen Klinik</div>
      <nav class="nav">${NAV.map(navItem).join('')}</nav>
      <div class="nav-spacer"></div>
      <div class="side-account">
        <div class="side-avatar">${esc(initials)}</div>
        <div class="side-user">
          <div class="side-user-name">${esc(user.name)}</div>
          <div class="side-user-mail">${esc(user.email || 'Masuk sebagai admin')}</div>
        </div>
      </div>
      <button class="btn side-link side-logout" data-act="logout">${icon('logout')} Keluar</button>
    </aside>
    <main class="workspace">
      ${header(page)}
      <div class="page-body">${inner}</div>
      ${band(page.label, page.domain, 'Nilai, status, dan data contoh perlu dicocokkan dengan class Java')}
    </main>`;
  }

  function errorPanel() {
    return `<section class="card">
      <div class="card-title">Data belum dapat dimuat</div>
      <div class="card-sub">${esc(state.error)}</div>
      <div><button class="btn btn-primary" data-act="reload">Coba lagi</button></div>
    </section>`;
  }

  // ---------------------------------------------------------------- views

  function metric(label, value, note, actionLabel, view, iconName, tone) {
    return `<section class="card metric">
      <div class="metric-label">${esc(label)}</div>
      <div class="metric-value">${esc(value)}</div>
      <div class="metric-note">${esc(note)}</div>
      <div class="metric-icon${tone ? ' ' + tone : ''}">${icon(iconName)}</div>
      <button class="btn" data-act="goto" data-view="${view}">${esc(actionLabel)}</button>
    </section>`;
  }

  function viewDashboard(summary) {
    const recent = summary.recent || [];
    const rows = recent.map((appointment) => `<div class="tr tbody-row" style="--cols:minmax(0,1.15fr) minmax(0,1.4fr) minmax(0,1fr) minmax(0,.9fr) 144px">
      <div class="cell">${esc(appointment.id)} · ${esc(appointment.patientName)}</div>
      <div class="cell cell-stack"><span>${esc(appointment.doctorName)}</span><span>${esc(appointment.service)}</span></div>
      <div class="cell cell-stack"><span>${esc(dateLabel(appointment.schedule))}</span><span>${esc(timeLabel(appointment.schedule))}</span></div>
      <div class="cell">${apptStatus(appointment)}</div>
      <div class="cell table-actions">${appointment.queueStatus
        ? actionButton('Lihat antrean', 'goto', null, ' data-view="queues"')
        : actionButton('Detail', 'open-appt', appointment.id)}</div>
    </div>`).join('');

    return `<div class="metric-grid">
      ${metric('Total pasien', summary.totalPatients, 'Pasien terdaftar', 'Lihat data', 'patients', 'users', '')}
      ${metric('Total dokter', summary.totalDoctors, 'Dokter terdaftar', 'Lihat data', 'doctors', 'doctor', '')}
      ${metric('Appointment', summary.totalAppointments, 'Seluruh appointment', 'Lihat data', 'appointments', 'calendar', 'amber')}
    </div>
    <div class="metric-grid two">
      ${metric('Dalam antrean', summary.queueWaiting, 'Pasien menunggu', 'Lihat rincian', 'queues', 'queue', '')}
      ${metric('Pendapatan', money(summary.revenue), 'Hanya transaksi lunas', 'Lihat rincian', 'reports', 'wallet', 'green')}
    </div>
    <section class="card">
      <div class="card-title">Appointment terbaru</div>
      <div class="table">
        <div class="tr thead" style="--cols:minmax(0,1.15fr) minmax(0,1.4fr) minmax(0,1fr) minmax(0,.9fr) 144px">
          <div class="cell">Appointment / pasien</div>
          <div class="cell">Dokter / layanan</div>
          <div class="cell">Waktu</div>
          <div class="cell">Status</div>
          <div class="cell">Aksi</div>
        </div>
        ${rows || emptyRow('Belum ada appointment.', '')}
      </div>
    </section>`;
  }

  function viewPatients() {
    const patients = state.patients || [];
    const rows = patients.map((patient) => `<div class="tr tbody-row" style="--cols:minmax(0,1fr) minmax(0,3fr) 144px">
      <div class="cell">${esc(patient.id)}</div>
      <div class="cell">${esc(patient.name)}</div>
      <div class="cell table-actions">${actionButton('Detail & riwayat', 'open-patient', patient.id)}</div>
    </div>`).join('');

    return `<div class="toolbar">
      <label class="search">${icon('search')}<input id="patient-search" type="text" placeholder="Cari nama / ID pasien…" value="${esc(state.search)}" autocomplete="off"></label>
      <button class="btn btn-primary" data-act="open-add-patient">Tambah pasien</button>
    </div>
    <section class="card">
      <div class="card-title">Daftar pasien</div>
      <div class="card-sub">${patients.length} pasien terdaftar · nama dan ID sebagai identitas minimum</div>
      <div class="table">
        <div class="tr thead" style="--cols:minmax(0,1fr) minmax(0,3fr) 144px">
          <div class="cell">ID pasien</div>
          <div class="cell">Nama pasien</div>
          <div class="cell">Aksi</div>
        </div>
        ${rows || `<div class="empty-row">Pasien tidak ditemukan.</div>`}
      </div>
    </section>
    <section class="card">
      <div class="card-title">Dari pasien ke pelayanan</div>
      <div class="card-text">Tambah pasien → simpan → buka detail pasien → buat appointment. Riwayat kunjungan mengikuti appointment selesai.</div>
      <div class="card-sub">Pencarian menyaring nama / ID. Bila tidak ditemukan: “Pasien tidak ditemukan”.</div>
    </section>`;
  }

  function viewDoctors() {
    const doctors = state.doctors || [];
    const cols = 'minmax(0,1.2fr) minmax(0,1fr) minmax(0,1.5fr) 216px';
    const rows = doctors.map((doctor) => {
      const schedule = String(doctor.schedule || '').split('\n').filter(Boolean);
      return `<div class="tr tbody-row" style="--cols:${cols}">
        <div class="cell">${esc(doctor.id)} · ${esc(doctor.name)}</div>
        <div class="cell">${esc(doctor.specialization)}</div>
        <div class="cell cell-stack">${schedule.map((line) => `<span>${esc(line)}</span>`).join('')}</div>
        <div class="cell table-actions compact">${actionButton('Detail jadwal', 'open-doctor', doctor.id)}${actionButton('Hapus', 'open-delete-doctor', doctor.id)}</div>
      </div>`;
    }).join('');

    return `<div class="toolbar">
      <div class="toolbar-label lg">${doctors.length} dokter terdaftar</div>
      <button class="btn btn-primary" data-act="open-add-doctor">Tambah dokter</button>
    </div>
    <section class="card">
      <div class="card-title">Daftar dokter</div>
      <div class="table">
        <div class="tr thead" style="--cols:${cols}">
          <div class="cell">ID / dokter</div>
          <div class="cell">Spesialisasi</div>
          <div class="cell">Jadwal praktik</div>
          <div class="cell">Aksi</div>
        </div>
        ${rows || emptyRow('Belum ada dokter terdaftar.', '')}
      </div>
    </section>
    <section class="card">
      <div class="card-title">Pilih jadwal melalui appointment</div>
      <div class="card-text">Detail jadwal hanya untuk melihat jadwal praktik. Ketersediaan diperiksa saat membuat appointment.</div>
      <div><button class="btn btn-primary" data-act="new-appt">Buat appointment</button></div>
    </section>`;
  }

  function sortedAppointments() {
    return (state.appointments || []).slice().sort((a, b) => String(b.schedule).localeCompare(String(a.schedule)));
  }

  function appointmentAction(appointment) {
    if (appointment.status === 'COMPLETED') {
      return appointment.paid ? actionButton('Lihat pembayaran', 'goto', null, ' data-view="payments"') : actionButton('Pembayaran', 'open-payment-pick', appointment.id);
    }
    if (appointment.queueStatus === 'WAITING' || appointment.queueStatus === 'CALLED') {
      return actionButton('Lihat antrean', 'goto', null, ' data-view="queues"');
    }
    return actionButton('Detail', 'open-appt', appointment.id);
  }

  function viewAppointments() {
    const appointments = sortedAppointments();
    const rows = appointments.map((appointment) => `<div class="tr tbody-row" style="--cols:minmax(0,1.1fr) minmax(0,1.35fr) minmax(0,1fr) minmax(0,.85fr) 144px">
      <div class="cell cell-stack"><span>${esc(appointment.id)}</span><span>${esc(appointment.patientName)}</span></div>
      <div class="cell cell-stack"><span>${esc(appointment.doctorName)}</span><span>${esc(appointment.service)}</span></div>
      <div class="cell cell-stack"><span>${esc(dateLabel(appointment.schedule))}</span><span>${esc(timeLabel(appointment.schedule))}</span></div>
      <div class="cell">${apptStatus(appointment)}</div>
      <div class="cell table-actions">${appointmentAction(appointment)}</div>
    </div>`).join('');

    return `<div class="toolbar">
      <div class="toolbar-label">${appointments.length} appointment · seluruh status</div>
      <button class="btn btn-primary" data-act="new-appt">Buat appointment</button>
    </div>
    <section class="card">
      <div class="card-title">Daftar appointment</div>
      <div class="table">
        <div class="tr thead" style="--cols:minmax(0,1.1fr) minmax(0,1.35fr) minmax(0,1fr) minmax(0,.85fr) 144px">
          <div class="cell">ID / pasien</div>
          <div class="cell">Dokter / layanan</div>
          <div class="cell">Tanggal / waktu</div>
          <div class="cell">Status</div>
          <div class="cell">Aksi</div>
        </div>
        ${rows || emptyRow('Belum ada appointment.', '')}
      </div>
    </section>
    <div class="page-note">Aturan UI: appointment dibatalkan tidak masuk alur antrean / penyelesaian.</div>`;
  }

  function viewQueues() {
    const queues = state.queues || { waiting: [], current: null };
    const waiting = queues.waiting || [];
    const current = queues.current;
    const cols = 'minmax(0,.8fr) minmax(0,.7fr) minmax(0,1.8fr) minmax(0,1.4fr) 96px 144px';
    const rows = waiting.map((queue) => `<div class="tr tbody-row" style="--cols:${cols}">
      <div class="cell">${esc(pad3(queue.id))}</div>
      <div class="cell">${esc(queue.position)}</div>
      <div class="cell cell-stack"><span>${esc(queue.patientName)}</span><span class="cell-muted">${esc(queue.appointmentId || queue.patientId)}</span></div>
      <div class="cell">${esc(queue.doctorName || '—')}</div>
      <div class="cell">${pill('Menunggu', 'amber')}</div>
      <div class="cell table-actions">${actionButton('Hapus', 'open-delete-queue', queue.id)}</div>
    </div>`).join('');

    const currentCard = current
      ? `<div class="big-call-number">${esc(pad3(current.id))}</div>
         <div class="big-call-name">${esc(current.patientName)}</div>
         <div class="big-call-meta">${esc(current.appointmentId || '')} · ${esc(current.doctorName || '—')}</div>
         <div class="big-call-time">Panggilan aktif</div>
         <div style="display:flex;gap:8px;flex-wrap:wrap">
           <button class="btn btn-primary" data-act="open-complete" data-id="${esc(current.appointmentId || '')}">Selesaikan appointment</button>
           <button class="btn" data-act="open-delete-queue" data-id="${esc(current.id)}">Hapus antrean</button>
         </div>`
      : `<div class="big-call-name" style="font-size:24px">Belum ada pasien dipanggil</div>
         <div class="card-sub">Panggil berikutnya mengambil pasien pada posisi pertama daftar tunggu.</div>`;

    return `<div class="toolbar">
      <div class="toolbar-label lg">${waiting.length} pasien menunggu</div>
      <button class="btn" data-act="open-queue-add">Tambah pasien</button>
      <button class="btn btn-primary" data-act="call-next"${waiting.length ? '' : ' disabled'}>Panggil berikutnya</button>
    </div>
    <section class="card">
      <div class="card-title">Panggilan saat ini</div>
      ${currentCard}
    </section>
    <section class="card">
      <div class="card-title">Daftar tunggu</div>
      <div class="card-sub">Nomor antrean adalah nomor kedatangan; posisi menunjukkan urutan panggilan.</div>
      <div class="table">
        <div class="tr thead" style="--cols:${cols}">
          <div class="cell">Nomor</div>
          <div class="cell">Posisi</div>
          <div class="cell">Pasien / appointment</div>
          <div class="cell">Dokter</div>
          <div class="cell">Status</div>
          <div class="cell">Aksi</div>
        </div>
        ${rows || emptyRow('Antrean kosong.', '')}
      </div>
      <div class="page-note">Keadaan kosong: “Antrean kosong”; Panggil berikutnya tidak aktif.</div>
    </section>`;
  }

  function viewCalled() {
    const current = state.queues && state.queues.current;
    if (!current) {
      return `<div class="card"><div class="card-title">Belum ada pasien dipanggil</div>
        <div><button class="btn btn-primary" data-act="goto" data-view="queues">Kembali ke antrean</button></div></div>`;
    }
    return `<div class="called-head">
      <div class="called-head-label">SmartClinic / Antrean Pasien</div>
      <button class="btn" data-act="goto" data-view="queues">Kembali ke antrean</button>
    </div>
    <div class="called-title">Pasien dipanggil</div>
    <div class="called-sub">State setelah Panggil berikutnya · QueueManager mengambil urutan pertama daftar tunggu.</div>
    <section class="big-call">
      <div class="big-call-number">${esc(pad3(current.id))}</div>
      <div class="big-call-name">${esc(current.patientName)}</div>
      <div class="big-call-meta">${esc(current.appointmentId || '')} · ${esc(current.doctorName || '—')}</div>
      <div class="big-call-time">Panggilan aktif</div>
      <div style="display:flex;gap:8px;flex-wrap:wrap">
        <button class="btn btn-primary" data-act="open-complete" data-id="${esc(current.appointmentId || '')}">Selesaikan appointment</button>
        <button class="btn" data-act="open-delete-queue" data-id="${esc(current.id)}">Hapus antrean</button>
      </div>
    </section>
    <div class="info-panel">
      <div class="info-panel-title lg">Alur berikutnya</div>
      <div class="info-panel-text sm">Selesaikan setelah pelayanan → catat pembayaran → tandai lunas. Daftar tunggu diperbarui.</div>
    </div>`;
  }

  function paymentAction(entry, paid) {
    return paid ? actionButton('Rincian', 'payment-details', entry.appointmentId) : actionButton('Bayar', 'open-payment', entry.appointmentId);
  }

  function viewPayments() {
    const payments = state.payments || { paid: [], unpaid: [], paidTotal: 0, unpaidTotal: 0 };
    const entries = []
      .concat((payments.unpaid || []).map((entry) => ({ entry, paid: false })))
      .concat((payments.paid || []).map((entry) => ({ entry, paid: true })))
      .sort((a, b) => String(b.entry.schedule).localeCompare(String(a.entry.schedule)));

    const rows = entries.map(({ entry, paid }) => `<div class="tr tbody-row" style="--cols:minmax(0,1.2fr) minmax(0,1.2fr) minmax(0,1fr) minmax(0,.85fr) 144px">
      <div class="cell">${esc(entry.appointmentId)} · ${esc(entry.patientName)}</div>
      <div class="cell">${esc(entry.service)}</div>
      <div class="cell">${money(entry.amount)}</div>
      <div class="cell">${paid ? pill('Lunas', 'green') : pill('Belum lunas', 'amber')}</div>
      <div class="cell table-actions">${paymentAction(entry, paid)}</div>
    </div>`).join('');

    return `<div class="metric-grid two">
      <section class="card">
        <div class="card-title">Belum lunas</div>
        <div class="metric-value" style="font-size:30px">${money(payments.unpaidTotal)}</div>
        <div class="card-sub">${(payments.unpaid || []).length} appointment selesai</div>
      </section>
      <section class="card">
        <div class="card-title">Sudah lunas</div>
        <div class="metric-value" style="font-size:30px">${money(payments.paidTotal)}</div>
        <div class="card-sub">${(payments.paid || []).length} transaksi · masuk pendapatan</div>
      </section>
    </div>
    <section class="card">
      <div class="card-title">Daftar pembayaran</div>
      <div class="table">
        <div class="tr thead" style="--cols:minmax(0,1.2fr) minmax(0,1.2fr) minmax(0,1fr) minmax(0,.85fr) 144px">
          <div class="cell">Appointment / pasien</div>
          <div class="cell">Layanan</div>
          <div class="cell">Biaya otomatis</div>
          <div class="cell">Status</div>
          <div class="cell">Aksi</div>
        </div>
        ${rows || emptyRow('Belum ada appointment selesai.', '')}
      </div>
    </section>
    <section class="card">
      <div class="card-title">Alur pembayaran</div>
      <div class="card-text">Pilih appointment selesai → biaya diambil dari layanan → pilih metode → tandai lunas.</div>
      <div><button class="btn btn-primary" data-act="open-payment">Pilih appointment</button></div>
    </section>`;
  }

  function viewReports() {
    const report = state.reports;
    if (!report) return '';
    const payments = state.payments || { paid: [], unpaid: [] };
    const firstPaid = (payments.paid || [])[0];
    const firstUnpaid = (payments.unpaid || [])[0];

    return `<div class="metric-grid">
      ${metric('Pasien unik', report.uniquePatients, 'ID pasien berbeda dari data pasien', 'Lihat data', 'patients', 'users', '')}
      ${metric('Total appointment', report.totalAppointments, 'Seluruh data Appointment', 'Lihat data', 'appointments', 'calendar', 'amber')}
      ${metric('Pendapatan lunas', money(report.revenue), 'Hanya PaymentRecord berstatus lunas', 'Lihat rincian', 'payments', 'wallet', 'green')}
    </div>
    <section class="card">
      <div class="card-title">Dasar perhitungan</div>
      <div class="table">
        <div class="tr thead" style="--cols:minmax(0,1fr) minmax(0,1.2fr) minmax(0,1.8fr)">
          <div class="cell">Metrik</div>
          <div class="cell">Sumber</div>
          <div class="cell">Aturan</div>
        </div>
        <div class="tr tbody-row" style="--cols:minmax(0,1fr) minmax(0,1.2fr) minmax(0,1.8fr)">
          <div class="cell">Pasien unik</div><div class="cell">Patient</div>
          <div class="cell">Hitung ID pasien berbeda; jangan hitung kunjungan berulang.</div>
        </div>
        <div class="tr tbody-row" style="--cols:minmax(0,1fr) minmax(0,1.2fr) minmax(0,1.8fr)">
          <div class="cell">Total appointment</div><div class="cell">Appointment</div>
          <div class="cell">Hitung seluruh appointment; pembatalan tetap sebagai data.</div>
        </div>
        <div class="tr tbody-row" style="--cols:minmax(0,1fr) minmax(0,1.2fr) minmax(0,1.8fr)">
          <div class="cell">Pendapatan</div><div class="cell">PaymentRecord</div>
          <div class="cell">Jumlah nominal transaksi lunas; ${firstUnpaid ? esc(firstUnpaid.patientId) : 'transaksi belum lunas'} belum dihitung.</div>
        </div>
      </div>
    </section>
    <section class="card">
      <div class="card-title">Transaksi lunas yang dihitung</div>
      ${(report.transactions || []).map((transaction) => `<div class="report-strong">${esc(transaction.patientId)} · ${esc(transaction.patientName)} · ${esc(transaction.service)} · ${money(transaction.amount)}</div>`).join('') || `<div class="card-sub">Belum ada transaksi lunas.</div>`}
      ${firstUnpaid ? `<div class="report-note">${esc(firstUnpaid.patientId)} · ${esc(firstUnpaid.patientName)} · ${esc(firstUnpaid.service)} · ${money(firstUnpaid.amount)} belum lunas, tidak dihitung.</div>` : ''}
      <div><button class="btn" data-act="goto" data-view="payments">Lihat pembayaran</button></div>
    </section>`;
  }

  function storeToken(token) {
    auth.token = token || '';
    try {
      if (token) localStorage.setItem('smartclinic.token', token);
      else localStorage.removeItem('smartclinic.token');
    } catch (error) {
      // penyimpanan lokal tidak tersedia; sesi tetap berlaku selama halaman terbuka
    }
  }

  function renderLogin(message) {
    if (message) auth.error = message;
    document.title = 'Login · SmartClinic';
    appEl.innerHTML = `<main class="login">
      <section class="login-panel">
        <div class="login-brand">
          <div class="brand-mark">${icon('logo')}</div>
          <div class="login-brand-text">
            <div class="brand-name">SmartClinic</div>
            <div class="brand-sub">Sistem Manajemen Klinik</div>
          </div>
        </div>
        <form class="login-form" id="login-form" novalidate>
          <div class="login-head">Login</div>
          <div class="login-sub">Masuk untuk mengelola pasien, jadwal, antrean, dan pembayaran klinik.</div>
          <label class="field">
            <span class="field-label">Email</span>
            <input class="input" id="login-email" type="email" placeholder="admin@smartclinic.id" autocomplete="username" spellcheck="false">
          </label>
          <label class="field">
            <span class="field-label">Password</span>
            <span class="password-field">
              <input class="input" id="login-password" type="password" placeholder="Masukkan password" autocomplete="current-password">
              <button type="button" class="password-toggle" data-act="toggle-password" aria-label="Tampilkan password" aria-pressed="false">${icon('eye')}${icon('eyeOff')}</button>
            </span>
          </label>
          <div class="login-error" id="login-error"${auth.error ? '' : ' hidden'}>${esc(auth.error)}</div>
          <button class="btn btn-primary login-submit" type="submit">Login</button>
          <div class="login-hint">Akun demo · admin@smartclinic.id / admin123</div>
        </form>
        <div class="login-foot">© 2026 SmartClinic · Sistem Manajemen Klinik</div>
      </section>
      <section class="login-art" aria-hidden="true">
        <img src="assets/login-illustration.jpg" alt="">
      </section>
    </main>`;
    const email = document.getElementById('login-email');
    if (email) email.focus();
  }

  async function loginRequest(email, password) {
    let response;
    try {
      response = await fetch('/api/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: new URLSearchParams({ email, password }).toString(),
      });
    } catch (error) {
      throw new Error('Tidak dapat menghubungi server. Jalankan ApiServer lalu coba lagi.');
    }
    const raw = await response.text();
    let data = null;
    try { data = raw ? JSON.parse(raw) : null; } catch (error) { data = null; }
    if (!response.ok) throw new Error((data && data.error) || 'Login gagal (' + response.status + ').');
    return data;
  }

  let loggingIn = false;

  async function submitLogin() {
    if (loggingIn) return;
    const emailInput = document.getElementById('login-email');
    const passwordInput = document.getElementById('login-password');
    const errorEl = document.getElementById('login-error');
    const email = emailInput ? emailInput.value.trim() : '';
    const password = passwordInput ? passwordInput.value : '';
    const fail = (message, target) => {
      if (errorEl) { errorEl.textContent = message; errorEl.hidden = false; }
      if (target) target.focus();
    };
    if (!email) { fail('Email wajib diisi.', emailInput); return; }
    if (!password) { fail('Password wajib diisi.', passwordInput); return; }
    const button = document.querySelector('.login-submit');
    loggingIn = true;
    if (button) { button.disabled = true; button.textContent = 'Memeriksa…'; }
    try {
      const data = await loginRequest(email, password);
      auth.error = '';
      storeToken(data.token);
      auth.user = data.user || { name: 'Admin Klinik', email };
      state.view = 'dashboard';
      lastRenderedView = null;
      history.replaceState(null, '', '#dashboard');
      await reload();
    } catch (error) {
      if (button) { button.disabled = false; button.textContent = 'Login'; }
      fail(error.message, passwordInput);
    } finally {
      loggingIn = false;
    }
  }

  function render() {
    if (!auth.user) {
      renderLogin();
      return;
    }
    const pageLabel = state.view === 'called' ? 'Antrean Pasien' : (PAGES[state.view] || PAGES.dashboard).label;
    document.title = pageLabel + ' · SmartClinic';
    const entered = state.view !== lastRenderedView;
    if (state.error) {
      lastRenderedView = state.view;
      appEl.innerHTML = shell(errorPanel(), PAGES[state.view] || PAGES.dashboard);
      applyEnter(entered);
      return;
    }
    if (state.loading) {
      const loadingCard = `<section class="card"><div class="card-title">Memuat data…</div></section>`;
      if (state.view === 'called') {
        appEl.innerHTML = `<main class="workspace"><div class="called-page">${loadingCard}</div></main>`;
      } else {
        appEl.innerHTML = shell(loadingCard, PAGES[state.view] || PAGES.dashboard);
      }
      return;
    }
    lastRenderedView = state.view;
    if (state.view === 'called') {
      const page = PAGES.queues;
      appEl.innerHTML = `<main class="workspace"><div class="called-page">${viewCalled()}</div></main>`;
      applyEnter(entered);
      return;
    }
    const page = PAGES[state.view] || PAGES.dashboard;
    let body = '';
    if (state.view === 'dashboard') body = state.summary ? viewDashboard(state.summary) : '';
    if (state.view === 'patients') body = viewPatients();
    if (state.view === 'doctors') body = viewDoctors();
    if (state.view === 'appointments') body = viewAppointments();
    if (state.view === 'queues') body = viewQueues();
    if (state.view === 'payments') body = viewPayments();
    if (state.view === 'reports') body = viewReports();
    appEl.innerHTML = shell(body, page);
    applyEnter(entered);
    if (state.focusSearch) {
      state.focusSearch = false;
      const input = document.getElementById('patient-search');
      if (input) {
        input.focus();
        input.setSelectionRange(input.value.length, input.value.length);
      }
    }
  }

  // --------------------------------------------------------------- dialogs

  function applyEnter(active) {
    if (!active) return;
    const target = appEl.querySelector('.page-body, .called-page');
    if (target) target.classList.add('page-enter');
  }

  function openDialog(html, width) {
    overlayEl.classList.remove('is-closing');
    overlayEl.innerHTML = `<div class="dialog" style="width:${width || 720}px">${html}</div>`;
    overlayEl.hidden = false;
    const dialog = overlayEl.firstElementChild;
    dialog.style.animation = 'none';
    void dialog.offsetWidth;
    dialog.style.animation = '';
    const first = overlayEl.querySelector('input, select, button');
    if (first) first.focus();
  }

  function closeDialog() {
    if (overlayEl.hidden || overlayEl.classList.contains('is-closing')) return;
    overlayEl.classList.add('is-closing');
    window.setTimeout(() => {
      if (!overlayEl.classList.contains('is-closing')) return;
      overlayEl.classList.remove('is-closing');
      overlayEl.hidden = true;
      overlayEl.innerHTML = '';
      state.detail = null;
    }, 160);
  }

  function dialogHead(title, subtitle) {
    return `<div class="dialog-head"><div class="dialog-title">${esc(title)}</div>
      <button class="btn" data-act="close">Tutup</button></div>
      ${subtitle ? `<div class="dialog-sub">${esc(subtitle)}</div>` : ''}`;
  }

  function openAddPatient() {
    state.form = { name: '' };
    openDialog(`${dialogHead('Tambah pasien', 'Patient ← Person · hanya identitas minimum; atribut lain mengikuti class Java.')}
      <div class="field">
        <div class="field-label">Nama pasien *</div>
        <input class="input" data-field="name" placeholder="Masukkan nama pasien" value="">
        <div class="field-help">Wajib diisi. ID ditampilkan sesuai mekanisme pada class, tidak diisi manual.</div>
      </div>
      <div class="info-panel">
        <div class="info-panel-title">Validasi field</div>
        <div class="info-panel-text">Nama kosong → “Nama pasien wajib diisi”. Pertahankan isi form ketika validasi gagal.</div>
      </div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Batal</button>
        <button class="btn btn-primary" data-act="save-patient">Simpan pasien</button>
      </div>
      <div class="dialog-note">Simpan menambahkan pasien ke data klinik; detail pasien dapat dibuka dari tabel.</div>`);
  }

  function openAddDoctor() {
    openDialog(`${dialogHead('Tambah dokter', 'Isi identitas dokter dan jadwal praktik.')}
      <div class="field">
        <div class="field-label">Nama dokter *</div>
        <input class="input" data-field="name" placeholder="Contoh: dr. Andi" value="">
        <div class="field-help">Wajib diisi. ID dokter dibuat otomatis.</div>
      </div>
      <div class="field">
        <div class="field-label">Spesialisasi</div>
        <input class="input" data-field="specialization" placeholder="Contoh: Umum" value="">
      </div>
      <div class="field">
        <div class="field-label">Hari praktik</div>
        <input class="input" data-field="days" placeholder="Contoh: Senin–Jumat" value="">
      </div>
      <div class="field">
        <div class="field-label">Jam praktik</div>
        <input class="input" data-field="hours" placeholder="Contoh: 08.00–12.00" value="">
        <div class="field-help">Dipakai saat validasi jadwal appointment. Kosongkan bila belum diatur.</div>
      </div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Batal</button>
        <button class="btn btn-primary" data-act="save-doctor">Simpan dokter</button>
      </div>`, 720);
  }

  function openDeleteDoctor(id) {
    const doctor = (state.doctors || []).find((row) => String(row.id) === String(id));
    const title = doctor ? `${doctor.id} · ${doctor.name}` : 'Dokter ' + id;
    openDialog(`${dialogHead('Hapus dokter?', title)}
      <div class="info-panel">
        <div class="info-panel-title lg">Dokter akan dihapus</div>
        <div class="info-panel-text ink">Data dokter dihapus dari daftar dan database. Dokter yang masih punya appointment aktif tidak bisa dihapus.</div>
      </div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Batal</button>
        <button class="btn btn-primary" data-act="confirm-delete-doctor" data-id="${esc(id)}">Ya, hapus</button>
      </div>`, 560);
  }

  async function openPatient(id) {
    const data = await get('/api/patients/detail?id=' + encodeURIComponent(id));
    const patient = data.patient;
    const appointments = data.appointments || [];
    const history = appointments.filter((item) => item.status === 'COMPLETED')
      .sort((a, b) => String(b.schedule).localeCompare(String(a.schedule)));
    const upcoming = appointments.filter((item) => item.status === 'SCHEDULED')
      .sort((a, b) => String(a.schedule).localeCompare(String(b.schedule)));

    const historyHtml = history.map((item) => {
      const payment = item.payment;
      const payLine = payment
        ? `Pembayaran: lunas · ${money(payment.amount)}`
        : `Pembayaran: belum lunas · ${money(feeOf(item.service))}`;
      return `<div class="history">
        <div class="history-title">${esc(item.id)} · ${esc(dateLabel(item.schedule))} · ${esc(timeLabel(item.schedule))}</div>
        <div class="history-text">${esc(item.doctorName)} · ${esc(item.service)} · Selesai
${esc(payLine)}</div>
      </div>`;
    }).join('') || `<div class="dialog-note">Belum ada riwayat kunjungan.</div>`;

    const upcomingHtml = upcoming.map((item) => `<div class="history">
      <div class="history-title">${esc(item.id)} · ${esc(dateLabel(item.schedule))} · ${esc(timeLabel(item.schedule))}</div>
      <div class="history-text">${esc(item.doctorName)} · ${esc(item.service)} · Terjadwal
Belum menjadi riwayat kunjungan</div>
    </div>`).join('') || `<div class="dialog-note">Tidak ada appointment mendatang.</div>`;

    openDialog(`${dialogHead('Detail pasien', `${patient.id} · ${patient.name}`)}
      <div class="identity"><div>ID pasien
${esc(patient.id)}</div><div>Nama pasien
${esc(patient.name)}</div></div>
      <div class="card-title">Riwayat kunjungan</div>
      ${historyHtml}
      <div class="card-title">Appointment mendatang</div>
      ${upcomingHtml}
      <div class="dialog-actions">
        <button class="btn" data-act="close">Tutup</button>
        <button class="btn btn-primary" data-act="new-appt" data-patient="${esc(patient.id)}">Buat appointment</button>
      </div>`, 880);
  }

  async function openDoctor(id) {
    const data = await get('/api/doctors/detail?id=' + encodeURIComponent(id));
    const doctor = data.doctor;
    const appointments = (data.appointments || []).filter((item) => item.status !== 'CANCELLED')
      .sort((a, b) => String(a.schedule).localeCompare(String(b.schedule)));
    const schedule = String(doctor.schedule || '').split('\n').filter(Boolean);
    const slotDate = appointments.length ? splitSchedule(appointments[appointments.length - 1].schedule).date : '';
    const slots = appointments.filter((item) => splitSchedule(item.schedule).date === slotDate);

    openDialog(`${dialogHead('Detail jadwal dokter', `${doctor.id} · ${doctor.name} · Spesialisasi ${doctor.specialization}`)}
      <div class="card-title">Jadwal praktik</div>
      <div class="history">
        <div class="history-title">${esc(schedule[0] || 'Belum diatur')}</div>
        <div class="history-text">${esc(schedule[1] || '')}${schedule[1] ? ' · ' : ''}data jadwal ilustratif</div>
      </div>
      <div class="card-title">${slotDate ? 'Appointment pada ' + esc(longDate(slotDate)) : 'Appointment dokter'}</div>
      ${slots.map((item) => `<div class="history">
        <div class="history-title">${esc(timeLabel(item.schedule))} · ${esc(item.id)} · ${esc(item.patientName)}</div>
        <div class="history-text">${esc(item.service)} · ${esc(item.status === 'COMPLETED' ? 'appointment selesai' : 'waktu sudah dipakai oleh appointment')}</div>
      </div>`).join('') || `<div class="dialog-note">Belum ada appointment untuk dokter ini.</div>`}
      <div class="dialog-note">Jadwal praktik bukan jaminan slot tersedia. Validasi kembali pada saat membuat appointment.</div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Tutup</button>
        <button class="btn btn-primary" data-act="new-appt" data-doctor="${esc(doctor.id)}">Buat appointment</button>
      </div>`, 800);
  }

  async function ensureDirectory() {
    const [patients, doctors] = await Promise.all([
      state.patients ? Promise.resolve(state.patients) : get('/api/patients'),
      state.doctors ? Promise.resolve(state.doctors) : get('/api/doctors'),
    ]);
    state.patients = patients;
    state.doctors = doctors;
    return { patients, doctors };
  }

  async function openAppointmentForm(preset) {
    const { patients, doctors } = await ensureDirectory();
    const form = state.form = {
      patientId: (preset && preset.patientId) || (patients[0] && patients[0].id) || '',
      doctorId: (preset && preset.doctorId) || (doctors[0] && doctors[0].id) || '',
      service: 'Konsultasi',
      date: nowDate(),
      time: nowTime(),
      check: null,
    };
    renderApptForm(patients, doctors, form);
  }

  function renderApptForm(patients, doctors, form) {
    const options = (rows, selected, label) => rows.map((row) =>
      `<option value="${esc(row.id)}"${row.id === selected ? ' selected' : ''}>${esc(label(row))}</option>`).join('');

    let panel = `<div class="info-panel">
      <div class="info-panel-title">Jadwal belum divalidasi</div>
      <div class="info-panel-text">Pilih pasien, dokter, layanan, tanggal, dan waktu, lalu validasi.</div>
    </div>`;

    let actions = `<button class="btn" data-act="close">Batal</button>
      <button class="btn btn-primary" data-act="validate-appt">Validasi jadwal</button>
      <button class="btn is-disabled" disabled>Simpan appointment</button>
      <button class="btn" data-act="demo-conflict">Lihat contoh jadwal bentrok</button>`;

    if (form.check && form.check.available) {
      panel = `<div class="info-panel">
        <div class="info-panel-title">Jadwal tersedia · contoh sebelum simpan</div>
        <div class="info-panel-text">${esc(form.check.message)}</div>
      </div>`;
      actions = `<button class="btn" data-act="reset-appt">Ubah pilihan</button>
        <button class="btn btn-primary" data-act="save-appt">Simpan appointment</button>`;
    } else if (form.check && !form.check.available) {
      panel = `<div class="info-panel">
        <div class="info-panel-title">Jadwal tidak tersedia</div>
        <div class="info-panel-text">${esc(form.check.message)}</div>
      </div>`;
      actions = `<button class="btn btn-primary" data-act="reset-appt">Ubah dokter / waktu</button>
        <button class="btn is-disabled" disabled>Simpan appointment</button>`;
    }

    openDialog(`${dialogHead('Buat appointment', 'Appointment · Patient · Doctor · MedicalService')}
      <div class="field">
        <div class="field-label">Pasien *</div>
        <select class="select" data-field="patientId" data-rerender="appt">${options(patients, form.patientId, (row) => `${row.id} · ${row.name}`)}</select>
        <div class="field-help">Pilih pasien terdaftar. Pasien belum ada? Tambahkan melalui Data Pasien.</div>
      </div>
      <div class="field-row">
        <div class="field">
          <div class="field-label">Dokter *</div>
          <select class="select" data-field="doctorId" data-rerender="appt">${options(doctors, form.doctorId, (row) => `${row.id} · ${row.name}`)}</select>
        </div>
        <div class="field">
          <div class="field-label">Layanan *</div>
          <select class="select" data-field="service" data-rerender="appt">
            ${Object.keys(fees()).map((name) => `<option value="${esc(name)}"${name === form.service ? ' selected' : ''}>${esc(name)}</option>`).join('')}
          </select>
          <div class="field-help">Opsi: ${esc(Object.keys(fees()).join(' / '))}</div>
        </div>
      </div>
      <div class="field-row">
        <div class="field">
          <div class="field-label">Tanggal *</div>
          <input class="input" type="date" data-field="date" data-rerender="appt" value="${esc(form.date)}">
        </div>
        <div class="field">
          <div class="field-label">Waktu *</div>
          <input class="input" type="time" data-field="time" data-rerender="appt" value="${esc(form.time)}">
        </div>
      </div>
      ${panel}
      <div class="dialog-actions">${actions}</div>
      <div class="dialog-note">Field bertanda * wajib. Validasi memeriksa jam praktik dokter dan bentrok jadwal.</div>`, 800);
  }

  async function renderApptFromState() {
    const { patients, doctors } = await ensureDirectory();
    renderApptForm(patients, doctors, state.form);
  }

  async function openQueueAdd() {
    const [appointments, queues] = await Promise.all([
      get('/api/appointments'),
      get('/api/queues'),
    ]);
    const queued = new Set((queues.all || []).filter((row) => row.status !== 'DONE').map((row) => row.appointmentId));
    const options = appointments.filter((item) => item.status === 'SCHEDULED' && !queued.has(item.id));
    state.form = {
      appointmentId: options[0] ? options[0].id : '',
      patientId: options[0] ? options[0].patientId : '',
    };
    renderQueueAdd(options, queues);
  }

  function renderQueueAdd(options, queues) {
    const selected = options.find((item) => item.id === state.form.appointmentId) || options[0] || null;
    state.form.patientId = selected ? selected.patientId : '';
    const nextNumber = pad3((queues.waiting || []).length + 1);
    const nextPosition = (queues.waiting || []).length + 1;

    openDialog(`${dialogHead('Tambah pasien ke antrean', 'QueueManager · gunakan appointment pasien yang telah datang.')}
      <div class="field">
        <div class="field-label">Appointment pasien *</div>
        <select class="select" data-field="appointmentId" data-rerender="queue">
          ${options.length ? options.map((item) => `<option value="${esc(item.id)}"${selected && item.id === selected.id ? ' selected' : ''}>${esc(item.id)} · ${esc(item.patientName)}</option>`).join('') : '<option value="">Tidak ada appointment tersedia</option>'}
        </select>
        <div class="field-help">Pilihan contoh: appointment terjadwal yang belum berada dalam antrean.</div>
      </div>
      <div class="info-panel">
        <div class="info-panel-title lg">Ringkasan kedatangan</div>
        <div class="info-panel-text ink">${selected ? `${esc(selected.doctorName)} · ${esc(selected.service)} · ${esc(longDate(selected.schedule))} · ${esc(timeLabel(selected.schedule))}<br>Nomor berikutnya: ${esc(nextNumber)} · posisi ${esc(nextPosition)}` : 'Belum ada appointment terjadwal.'}</div>
      </div>
      <div class="dialog-note">Nomor dan posisi berasal dari QueueManager. Pasien yang sudah mengantre tidak dapat ditambahkan kembali.</div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Batal</button>
        <button class="btn btn-primary" data-act="add-queue"${options.length ? '' : ' disabled'}>Tambahkan ke antrean</button>
      </div>`, 720);
  }

  async function openPayment(appointmentId) {
    const payments = await get('/api/payments');
    state.payments = payments;
    const unpaid = payments.unpaid || [];
    const selected = unpaid.find((item) => item.appointmentId === appointmentId) || unpaid[0] || null;
    state.form = { appointmentId: selected ? selected.appointmentId : '', method: (payments.methods || paymentMethods())[0] || 'CASH' };
    renderPaymentDialog(unpaid, payments.methods || paymentMethods());
  }

  function renderPaymentDialog(unpaid, methods) {
    const selected = unpaid.find((item) => item.appointmentId === state.form.appointmentId) || unpaid[0] || null;
    const method = state.form.method || methods[0];
    openDialog(`${dialogHead('Catat pembayaran', 'PaymentRecord · biaya bersumber dari layanan pada appointment.')}
      <div class="field">
        <div class="field-label">Pilih appointment selesai *</div>
        <select class="select" data-field="appointmentId" data-rerender="payment">
          ${unpaid.length ? unpaid.map((item) => `<option value="${esc(item.appointmentId)}"${selected && item.appointmentId === selected.appointmentId ? ' selected' : ''}>${esc(item.appointmentId)} · ${esc(item.patientName)}</option>`).join('') : '<option value="">Tidak ada appointment belum lunas</option>'}
        </select>
        <div class="field-help">Hanya appointment yang belum lunas; transaksi lunas tidak dicatat ulang.</div>
      </div>
      <div class="info-panel">
        <div class="info-panel-title lg">Rincian biaya otomatis</div>
        <div class="info-panel-text ink">${selected ? `${esc(selected.service)}<br>Biaya: ${money(selected.amount)} · tidak dapat diubah di form pembayaran` : 'Belum ada appointment selesai yang perlu dibayar.'}</div>
      </div>
      <div class="field">
        <div class="field-label">Metode pembayaran *</div>
        <select class="select" data-field="method" data-rerender="payment">
          ${methods.map((name) => `<option value="${esc(name)}"${name === method ? ' selected' : ''}>${esc(name)}</option>`).join('')}
        </select>
        <div class="field-help">Gunakan hanya metode yang didukung PaymentRecord.</div>
      </div>
      <div class="dialog-note">Appointment dan metode wajib dipilih. Tandai lunas hanya aktif setelah keduanya terisi.</div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Batal</button>
        <button class="btn btn-primary" data-act="save-payment"${selected ? '' : ' disabled'}>Tandai lunas</button>
      </div>`, 800);
  }

  function openAppointmentDetail(id) {
    const appointment = (state.appointments || []).find((item) => item.id === id) ||
      (state.summary && (state.summary.recent || []).find((item) => item.id === id));
    if (!appointment) return;
    const paid = appointment.paid || false;
    const cancelled = appointment.status === 'CANCELLED';
    const completed = appointment.status === 'COMPLETED';
    openDialog(`${dialogHead('Detail appointment', `${appointment.id} · ${appointment.patientName} · ${appointment.doctorName}`)}
      <div class="identity"><div>Layanan
${esc(appointment.service)}</div><div>Status
${esc(appointment.status === 'COMPLETED' ? 'Selesai' : appointment.status === 'CANCELLED' ? 'Dibatalkan' : appointment.queueStatus === 'WAITING' ? 'Menunggu' : 'Terjadwal')}</div></div>
      <div class="history">
        <div class="history-title">${esc(longDate(appointment.schedule))} · ${esc(timeLabel(appointment.schedule))}</div>
        <div class="history-text">${esc(appointment.doctorName)} · ${esc(appointment.service)}${paid ? '\nPembayaran: lunas' : ''}</div>
      </div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Tutup</button>
        ${cancelled || completed ? '' : `<button class="btn" data-act="open-cancel" data-id="${esc(appointment.id)}">Batalkan</button>`}
        ${cancelled || completed ? '' : `<button class="btn btn-primary" data-act="open-complete" data-id="${esc(appointment.id)}">Selesaikan</button>`}
      </div>`, 720);
  }

  function openCancel(id) {
    const appointment = findAppointment(id);
    if (!appointment) return;
    openDialog(`${dialogHead('Batalkan appointment?', `${appointment.id} · ${appointment.patientName} · ${appointment.doctorName}`)}
      <div class="info-panel">
        <div class="info-panel-title lg">${esc(longDate(appointment.schedule))} · ${esc(timeLabel(appointment.schedule))}</div>
        <div class="info-panel-text ink">${esc(appointment.service)} · status saat ini ${esc(appointment.status === 'SCHEDULED' ? 'Terjadwal' : appointment.status)}</div>
      </div>
      <div class="dialog-text">Konfirmasi mengubah status menjadi Dibatalkan. Appointment tidak dilanjutkan ke antrean atau pembayaran.</div>
      <div class="dialog-actions">
        <button class="btn" data-act="back-appt" data-id="${esc(appointment.id)}">Kembali</button>
        <button class="btn btn-primary" data-act="confirm-cancel" data-id="${esc(appointment.id)}">Ya, batalkan</button>
      </div>`, 720);
  }

  function findAppointment(id) {
    const pool = [].concat(state.appointments || [], (state.summary && state.summary.recent) || []);
    return pool.find((item) => item.id === id) || null;
  }

  async function openComplete(id) {
    let appointment = findAppointment(id);
    if (id && !appointment) {
      const list = await get('/api/appointments');
      appointment = (list || []).find((item) => item.id === id) || null;
    }
    const queue = ((state.queues && state.queues.all) || []).find((row) => row.appointmentId === id);
    const patientName = queue ? queue.patientName : '';
    if (!id || !appointment) {
      openDialog(`${dialogHead('Selesaikan appointment?', patientName || 'Pasien sudah dipanggil')}
        <div class="info-panel">
          <div class="info-panel-title lg">Antrean belum terhubung ke appointment</div>
          <div class="info-panel-text ink">${esc(patientName || 'Pasien')} sudah dipanggil, tetapi data antrean ini tidak punya appointment. Daftarkan pasien lewat appointment agar bisa diselesaikan dan dibayar.</div>
        </div>
        <div class="dialog-actions">
          <button class="btn" data-act="close">Kembali</button>
        </div>`, 720);
      return;
    }
    openDialog(`${dialogHead('Selesaikan appointment?', `${appointment.id} · ${appointment.patientName} · ${appointment.doctorName}`)}
      <div class="info-panel">
        <div class="info-panel-title lg">Pasien sudah dipanggil</div>
        <div class="info-panel-text ink">${esc(appointment.service)} · ${esc(longDate(appointment.schedule))} · ${esc(timeLabel(appointment.schedule))}</div>
      </div>
      <div class="dialog-text">Selesaikan setelah pelayanan berakhir. Appointment ditandai Selesai, lalu lanjut ke pembayaran.</div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Kembali</button>
        <button class="btn btn-primary" data-act="complete-appt" data-id="${esc(appointment.id)}">Selesai &amp; lanjut pembayaran</button>
      </div>`, 720);
  }

  function openDeleteQueue(id) {
    const queue = ((state.queues && state.queues.all) || []).find((row) => String(row.id) === String(id));
    const title = queue ? `${pad3(queue.id)} · ${queue.patientName}` : 'Antrean ' + pad3(id);
    openDialog(`${dialogHead('Hapus antrean?', title)}
      <div class="info-panel">
        <div class="info-panel-title lg">Antrean akan dihapus</div>
        <div class="info-panel-text ink">Data antrean dihapus dari daftar dan database. Nomor antrean lain tetap; posisi menyesuaikan.</div>
      </div>
      <div class="dialog-actions">
        <button class="btn" data-act="close">Batal</button>
        <button class="btn btn-primary" data-act="confirm-delete-queue" data-id="${esc(id)}">Ya, hapus</button>
      </div>`, 560);
  }

  function openPaymentDetails(appointmentId) {
    const entry = ((state.payments && state.payments.paid) || []).find((item) => item.appointmentId === appointmentId);
    if (!entry) return;
    openDialog(`${dialogHead('Rincian pembayaran', `${entry.appointmentId} · ${entry.patientName}`)}
      <div class="history">
        <div class="history-title">${esc(entry.service)} · ${money(entry.amount)}</div>
        <div class="history-text">Status: Lunas
Metode: ${esc(entry.method || '—')}
${esc(longDate(entry.schedule))} · ${esc(timeLabel(entry.schedule))}</div>
      </div>
      <div class="dialog-actions"><button class="btn" data-act="close">Tutup</button></div>`, 720);
  }

  function openPaymentSuccess(entry, before) {
    const after = Number(before || 0) + Number(entry.amount || 0);
    openDialog(`${dialogHead('Pembayaran ditandai lunas')}
      <div class="history">
        <div class="history-title">${esc(entry.appointmentId)} · ${esc(entry.patientName)}</div>
        <div class="history-text">${esc(entry.service)} · ${money(entry.amount)}
Status: Lunas
Metode: ${esc(entry.method || '—')}</div>
      </div>
      <div class="info-panel">
        <div class="info-panel-title lg">Dampak pada laporan</div>
        <div class="info-panel-text ink">Pendapatan sebelum: ${money(before)}
Transaksi baru: ${money(entry.amount)}
Pendapatan setelah: ${money(after)}</div>
      </div>
      <div class="dialog-actions">
        <button class="btn" data-act="goto" data-view="payments">Lihat pembayaran</button>
        <button class="btn btn-primary" data-act="goto" data-view="reports">Lihat laporan</button>
      </div>
      <div class="dialog-note">Tidak ada cetak struk, ekspor, atau pengiriman pesan.</div>`, 800);
  }

  // -------------------------------------------------------------- handlers

  function toast(message, isError) {
    toastEl.textContent = message;
    toastEl.className = 'toast' + (isError ? ' error' : '');
    toastEl.hidden = false;
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => { toastEl.hidden = true; }, 3600);
  }

  async function navigate(view) {
    if (view !== 'called') {
      state.view = view;
      if (location.hash.slice(1) !== view) history.replaceState(null, '', '#' + view);
    } else {
      state.view = 'called';
      if (location.hash.slice(1) !== 'dipanggil') history.replaceState(null, '', '#dipanggil');
    }
    closeDialog();
    state.loading = true;
    render();
    await reload();
  }

  async function boot() {
    if (auth.token) {
      try {
        const session = await get('/api/session');
        auth.user = session.user || session;
      } catch (error) {
        renderLogin(error.message);
        return;
      }
    }
    if (!auth.user) {
      renderLogin();
      return;
    }
    const hash = location.hash.slice(1);
    if (NAV.some((item) => item.id === hash)) state.view = hash;
    if (hash === 'dipanggil') state.view = 'called';
    await reload();
  }

  document.addEventListener('click', async (event) => {
    const target = event.target.closest('[data-act]');
    if (!target) return;
    const act = target.dataset.act;
    const id = target.dataset.id;
    try {
      switch (act) {
        case 'goto':
          await navigate(target.dataset.view);
          break;
        case 'toggle-password': {
          const input = document.getElementById('login-password');
          if (!input) break;
          const visible = input.type === 'password';
          input.type = visible ? 'text' : 'password';
          const wrapper = input.closest('.password-field');
          if (wrapper) wrapper.classList.toggle('is-visible', visible);
          target.setAttribute('aria-pressed', visible ? 'true' : 'false');
          target.setAttribute('aria-label', visible ? 'Sembunyikan password' : 'Tampilkan password');
          input.focus();
          break;
        }
        case 'logout': {
          try { await post('/api/logout', {}); } catch (error) { /* sesi lokal tetap dihapus */ }
          storeToken('');
          auth.user = null;
          state.view = 'dashboard';
          state.summary = null;
          lastRenderedView = null;
          history.replaceState(null, '', '#login');
          renderLogin();
          break;
        }
        case 'reload':
          await reload();
          break;
        case 'close':
          closeDialog();
          break;
        case 'open-add-patient':
          openAddPatient();
          break;
        case 'save-patient': {
          const nameInput = overlayEl.querySelector('[data-field="name"]');
          const name = (nameInput ? nameInput.value : state.form.name || '').trim();
          if (!name) {
            toast('Nama pasien wajib diisi.', true);
            const input = overlayEl.querySelector('[data-field="name"]');
            if (input) input.focus();
            return;
          }
          await post('/api/patients', { name });
          closeDialog();
          toast('Pasien berhasil ditambahkan.');
          await reload();
          break;
        }
        case 'open-add-doctor':
          openAddDoctor();
          break;
        case 'save-doctor': {
          const valueOf = (field) => {
            const input = overlayEl.querySelector(`[data-field="${field}"]`);
            return (input ? input.value : '').trim();
          };
          const name = valueOf('name');
          if (!name) {
            toast('Nama dokter wajib diisi.', true);
            const input = overlayEl.querySelector('[data-field="name"]');
            if (input) input.focus();
            return;
          }
          const schedule = [valueOf('days'), valueOf('hours')].filter(Boolean).join('\n');
          await post('/api/doctors', {
            name, specialization: valueOf('specialization'), schedule, available: 'true',
          });
          closeDialog();
          toast('Dokter berhasil ditambahkan.');
          await reload();
          break;
        }
        case 'open-delete-doctor':
          openDeleteDoctor(id);
          break;
        case 'confirm-delete-doctor':
          await post('/api/doctors/delete', { id });
          closeDialog();
          toast('Dokter berhasil dihapus.');
          await reload();
          break;
        case 'open-patient':
          await openPatient(id);
          break;
        case 'open-doctor':
          await openDoctor(id);
          break;
        case 'new-appt':
          await openAppointmentForm({ patientId: target.dataset.patient, doctorId: target.dataset.doctor });
          break;
        case 'validate-appt': {
          const form = state.form;
          if (!form.patientId || !form.doctorId || !form.date || !form.time) {
            toast('Lengkapi pasien, dokter, tanggal, dan waktu.', true);
            return;
          }
          form.check = await post('/api/appointments/validate', {
            doctorId: form.doctorId, date: form.date, time: form.time,
          });
          await renderApptFromState();
          break;
        }
        case 'demo-conflict': {
          state.form.date = '2026-12-04';
          state.form.time = '09:30';
          state.form.check = await post('/api/appointments/validate', {
            doctorId: state.form.doctorId, date: '2026-12-04', time: '09:30',
          });
          await renderApptFromState();
          break;
        }
        case 'reset-appt':
          state.form.check = null;
          await renderApptFromState();
          break;
        case 'save-appt': {
          const form = state.form;
          const appointment = await post('/api/appointments', {
            patientId: form.patientId, doctorId: form.doctorId, service: form.service,
            date: form.date, time: form.time,
          });
          closeDialog();
          toast('Appointment ' + appointment.id + ' tersimpan dan masuk antrean.');
          await reload();
          break;
        }
        case 'open-appt':
          openAppointmentDetail(id);
          break;
        case 'open-cancel':
          openCancel(id);
          break;
        case 'back-appt':
          openAppointmentDetail(id);
          break;
        case 'confirm-cancel':
          await post('/api/appointments/status', { id, status: 'CANCELLED' });
          closeDialog();
          toast('Appointment dibatalkan.');
          await reload();
          break;
        case 'open-complete':
          await openComplete(id);
          break;
        case 'complete-appt': {
          await post('/api/appointments/status', { id, status: 'COMPLETED' });
          closeDialog();
          toast('Appointment selesai. Lanjut catat pembayaran.');
          await loadView();
          await openPayment();
          break;
        }
        case 'call-next': {
          const called = await post('/api/queues/call', {});
          state.view = 'called';
          history.replaceState(null, '', '#dipanggil');
          toast('Memanggil nomor ' + pad3(called.id) + ' · ' + called.patientName);
          await reload();
          break;
        }
        case 'open-queue-add':
          await openQueueAdd();
          break;
        case 'add-queue': {
          const queue = await post('/api/queues', {
            patientId: state.form.patientId || '',
            appointmentId: state.form.appointmentId,
          });
          closeDialog();
          toast('Antrean ' + pad3(queue.id) + ' ditambahkan.');
          await reload();
          break;
        }
        case 'open-delete-queue':
          openDeleteQueue(id);
          break;
        case 'confirm-delete-queue': {
          await post('/api/queues/delete', { id });
          closeDialog();
          toast('Antrean ' + pad3(id) + ' dihapus.');
          await reload();
          break;
        }
        case 'open-payment':
          await openPayment(id);
          break;
        case 'open-payment-pick':
          await openPayment(id);
          break;
        case 'save-payment': {
          const before = Number((state.summary && state.summary.revenue) || 0);
          const payment = await post('/api/payments', {
            appointmentId: state.form.appointmentId, method: state.form.method,
          });
          await loadView();
          openPaymentSuccess(payment, before);
          break;
        }
        case 'payment-details':
          openPaymentDetails(id);
          break;
        default:
          break;
      }
    } catch (error) {
      toast(error.message, true);
    }
  });

  document.addEventListener('submit', async (event) => {
    if (event.target.id !== 'login-form') return;
    event.preventDefault();
    await submitLogin();
  });

  let searchTimer = null;
  document.addEventListener('input', (event) => {
    if (event.target.id !== 'patient-search') return;
    const value = event.target.value;
    clearTimeout(searchTimer);
    searchTimer = setTimeout(async () => {
      state.search = value;
      state.focusSearch = true;
      await loadView();
      render();
    }, 220);
  });

  document.addEventListener('change', async (event) => {
    const field = event.target.closest('[data-field]');
    if (!field) return;
    const key = field.dataset.field;
    state.form[key] = field.value;
    const rerender = field.dataset.rerender;
    if (!rerender) return;
    if (rerender === 'appt') {
      state.form.check = null;
      await renderApptFromState();
    }
    if (rerender === 'queue') {
      const [appointments, queues] = await Promise.all([get('/api/appointments'), get('/api/queues')]);
      const queued = new Set((queues.all || []).filter((row) => row.status !== 'DONE').map((row) => row.appointmentId));
      const options = appointments.filter((item) => item.status === 'SCHEDULED' && !queued.has(item.id));
      const picked = options.find((item) => item.id === state.form.appointmentId) || options[0] || null;
      state.form.patientId = picked ? picked.patientId : '';
      renderQueueAdd(options, queues);
    }
    if (rerender === 'payment') {
      const payments = state.payments || await get('/api/payments');
      renderPaymentDialog(payments.unpaid || [], payments.methods || paymentMethods());
    }
  });

  overlayEl.addEventListener('click', (event) => {
    if (event.target === overlayEl) closeDialog();
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && !overlayEl.hidden) closeDialog();
  });

  window.addEventListener('hashchange', async () => {
    if (!auth.user) return;
    const hash = location.hash.slice(1);
    if (hash === 'dipanggil') state.view = 'called';
    else if (NAV.some((item) => item.id === hash)) state.view = hash;
    await reload();
  });

  boot();
})();
