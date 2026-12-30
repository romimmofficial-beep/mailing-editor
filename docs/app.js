(function () {
  'use strict';

  const STORAGE_KEY = 'suratmasal_web_v1';
  const E = window.SuratEngine;

  function sampleProjects() {
    const now = Date.now();
    return [
      {
        id: 'tpl_undangan',
        title: 'Surat Undangan Rapat',
        category: 'Undangan',
        letterheadTitle: 'PT NUSANTARA KREASI MANDIRI',
        letterheadSubtitle: 'Divisi Operasional & Komunikasi Korporat',
        letterheadAddress: 'Jl. Jenderal Sudirman Kav. 45, Jakarta Selatan 12930 • Telp. (021) 555-0192',
        bodyTemplate: `Nomor     : {{nomor_surat}}
Perihal   : Undangan Rapat Koordinasi
Lampiran  : -

Kepada Yth.
{{nama_penerima}}
{{jabatan}} — {{instansi}}
Di tempat

Dengan hormat,

Sehubungan dengan penyusunan rencana kerja triwulan berikutnya, kami mengundang Bapak/Ibu untuk menghadiri rapat koordinasi yang akan dilaksanakan pada:

Hari / Tanggal : {{hari_tanggal}}
Waktu          : {{waktu}}
Tempat         : {{tempat}}
Agenda         : {{agenda}}

Mengingat pentingnya agenda tersebut, kami berharap Bapak/Ibu dapat hadir tepat pada waktunya.

Demikian surat undangan ini kami sampaikan. Atas perhatian dan kehadirannya, kami ucapkan terima kasih.

Hormat kami,
Sekretaris Perusahaan
PT Nusantara Kreasi Mandiri`,
        fontStyle: 'serif',
        sourceFileName: 'template_undangan_rapat.docx',
        updatedAt: now,
        fields: [
          { key: 'nomor_surat', label: 'Nomor Surat', sampleValue: '042/UND/NKM/XII/2026' },
          { key: 'nama_penerima', label: 'Nama Penerima', sampleValue: 'Budi Santoso' },
          { key: 'jabatan', label: 'Jabatan', sampleValue: 'Manajer Pemasaran' },
          { key: 'instansi', label: 'Instansi', sampleValue: 'CV Maju Bersama' },
          { key: 'hari_tanggal', label: 'Hari / Tanggal', sampleValue: 'Selasa, 12 Januari 2027' },
          { key: 'waktu', label: 'Waktu', sampleValue: '09.30 WIB - selesai' },
          { key: 'tempat', label: 'Tempat', sampleValue: 'Ruang Rapat Garuda Lt. 4' },
          { key: 'agenda', label: 'Agenda', sampleValue: 'Evaluasi Distribusi Q4 & Target Q1' }
        ],
        rows: [
          {
            nomor_surat: '042/UND/NKM/XII/2026', nama_penerima: 'Budi Santoso', jabatan: 'Manajer Pemasaran',
            instansi: 'CV Maju Bersama', hari_tanggal: 'Selasa, 12 Januari 2027',
            waktu: '09.30 WIB - selesai', tempat: 'Ruang Rapat Garuda Lt. 4',
            agenda: 'Evaluasi Distribusi Q4 & Target Q1'
          },
          {
            nomor_surat: '043/UND/NKM/XII/2026', nama_penerima: 'Siti Rahmawati', jabatan: 'Kepala Pengadaan',
            instansi: 'PT Sinar Abadi Logistik', hari_tanggal: 'Selasa, 12 Januari 2027',
            waktu: '09.30 WIB - selesai', tempat: 'Ruang Rapat Garuda Lt. 4',
            agenda: 'Evaluasi Distribusi Q4 & Target Q1'
          },
          {
            nomor_surat: '044/UND/NKM/XII/2026', nama_penerima: 'Hendra Wijaya', jabatan: 'Direktur Operasional',
            instansi: 'Koperasi Karya Sejahtera', hari_tanggal: 'Selasa, 12 Januari 2027',
            waktu: '09.30 WIB - selesai', tempat: 'Ruang Rapat Garuda Lt. 4',
            agenda: 'Evaluasi Distribusi Q4 & Target Q1'
          }
        ]
      },
      {
        id: 'tpl_skk',
        title: 'Surat Keterangan Kerja',
        category: 'Kepegawaian',
        letterheadTitle: 'PT ARTHA DIGITAL INDONESIA',
        letterheadSubtitle: 'Human Capital & General Affairs',
        letterheadAddress: 'Jl. Asia Afrika No. 120, Bandung 40261 • hr@arthadigital.co.id',
        bodyTemplate: `SURAT KETERANGAN KERJA
Nomor: {{nomor_surat}}

Yang bertanda tangan di bawah ini menerangkan bahwa:

Nama Lengkap    : {{nama_karyawan}}
NIK / ID Pegawai: {{nik}}
Jabatan         : {{jabatan}}
Divisi          : {{divisi}}
Tanggal Masuk   : {{tanggal_masuk}}

Adalah benar karyawan aktif yang bekerja di PT Artha Digital Indonesia dan menunjukkan kinerja serta dedikasi yang baik selama masa kerja.

Surat keterangan ini diterbitkan untuk keperluan {{keperluan}}.

Bandung, {{tanggal_surat}}

Hormat kami,
Kepala Divisi HRD`,
        fontStyle: 'serif',
        sourceFileName: 'surat_keterangan_kerja.docx',
        updatedAt: now - 3600000,
        fields: [
          { key: 'nomor_surat', label: 'Nomor Surat', sampleValue: '118/HRD/SKK/XII/2026' },
          { key: 'nama_karyawan', label: 'Nama Karyawan', sampleValue: 'Rina Kartika' },
          { key: 'nik', label: 'NIK', sampleValue: 'ADI-2023-089' },
          { key: 'jabatan', label: 'Jabatan', sampleValue: 'Analis Keuangan Senior' },
          { key: 'divisi', label: 'Divisi', sampleValue: 'Finance & Accounting' },
          { key: 'tanggal_masuk', label: 'Tanggal Masuk', sampleValue: '15 Maret 2023' },
          { key: 'keperluan', label: 'Keperluan', sampleValue: 'Pengajuan KPR Bank Mandiri' },
          { key: 'tanggal_surat', label: 'Tanggal Surat', sampleValue: '30 Desember 2026' }
        ],
        rows: [
          {
            nomor_surat: '118/HRD/SKK/XII/2026', nama_karyawan: 'Rina Kartika', nik: 'ADI-2023-089',
            jabatan: 'Analis Keuangan Senior', divisi: 'Finance & Accounting',
            tanggal_masuk: '15 Maret 2023', keperluan: 'Pengajuan KPR Bank Mandiri',
            tanggal_surat: '30 Desember 2026'
          },
          {
            nomor_surat: '119/HRD/SKK/XII/2026', nama_karyawan: 'Dimas Pratama', nik: 'ADI-2024-014',
            jabatan: 'Software Engineer', divisi: 'Product Engineering',
            tanggal_masuk: '02 Februari 2024', keperluan: 'Pembuatan Visa Kunjungan Jepang',
            tanggal_surat: '30 Desember 2026'
          }
        ]
      }
    ];
  }

  // ---------- App State ----------
  let state = loadState();

  function loadState() {
    try {
      const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null');
      if (saved && Array.isArray(saved.projects) && saved.projects.length > 0) {
        return {
          tab: 'templates',
          projects: saved.projects,
          activeId: saved.activeId || saved.projects[0].id,
          search: '',
          dataMode: 'manual',
          showLetterhead: false,
          previewIdx: 0,
          highlightPreview: true,
          pendingImport: null
        };
      }
    } catch (_) {}
    const init = sampleProjects();
    return {
      tab: 'templates',
      projects: init,
      activeId: init[0].id,
      search: '',
      dataMode: 'manual',
      showLetterhead: false,
      previewIdx: 0,
      highlightPreview: true,
      pendingImport: null
    };
  }

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({
        projects: state.projects,
        activeId: state.activeId
      }));
    } catch (_) {}
  }

  function activeProject() {
    return state.projects.find((p) => p.id === state.activeId) || state.projects[0];
  }

  function escHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function safeSlug(str) {
    return String(str ?? 'surat').toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_+|_+$/g, '').slice(0, 36) || 'surat';
  }

  function triggerDownload(data, fileName, mimeType) {
    const blob = data instanceof Blob ? data : new Blob([data], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  let toastTimer = null;
  function showToast(msg) {
    const root = document.getElementById('toast-root');
    root.innerHTML = `<div class="toast">${escHtml(msg)}</div>`;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { root.innerHTML = ''; }, 3200);
  }

  function closeModal() {
    document.getElementById('modal-root').innerHTML = '';
  }

  function openModal(title, bodyHtml, actionsHtml) {
    document.getElementById('modal-root').innerHTML = `
      <div class="modal-backdrop" id="modal-bg">
        <div class="modal" role="dialog" aria-modal="true">
          <h3>${escHtml(title)}</h3>
          <div>${bodyHtml}</div>
          <div class="modal-actions">${actionsHtml}</div>
        </div>
      </div>`;
    document.getElementById('modal-bg').addEventListener('click', (e) => {
      if (e.target.id === 'modal-bg') closeModal();
    });
  }

  // ---------- Rich Editor Serialization (blue pills <-> {{key}}) ----------
  function templateToEditorHtml(template, fields) {
    const labelMap = new Map(fields.map((f) => [f.key, f.label]));
    return escHtml(template).replace(/\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\}/g, (_, raw) => {
      const key = E.sanitizeKey(raw);
      const label = labelMap.get(key) || E.keyToLabel(key);
      return `<span class="var-pill" contenteditable="false" data-key="${escHtml(key)}">${escHtml(label)}</span>`;
    });
  }

  function editorNodeToTemplate(root) {
    let out = '';
    function walk(node) {
      if (node.nodeType === 3) {
        out += node.nodeValue;
      } else if (node.nodeType === 1) {
        if (node.classList && node.classList.contains('var-pill')) {
          out += `{{${node.dataset.key}}}`;
        } else if (node.tagName === 'BR') {
          out += '\n';
        } else if (node.tagName === 'DIV' || node.tagName === 'P') {
          if (out.length > 0 && !out.endsWith('\n')) out += '\n';
          node.childNodes.forEach(walk);
        } else {
          node.childNodes.forEach(walk);
        }
      }
    }
    root.childNodes.forEach(walk);
    return out;
  }

  function htmlWithPills(html, fields) {
    const labelMap = new Map(fields.map((f) => [f.key, f.label]));
    return String(html ?? '').replace(/(<span class="var-pill"[\s\S]*?<\/span>|<[^>]+>)|(\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\})/g, (full, tag, tok, raw) => {
      if (tag) return tag;
      const key = E.sanitizeKey(raw);
      const label = labelMap.get(key) || E.keyToLabel(key);
      return `<span class="var-pill" contenteditable="false" data-key="${escHtml(key)}">${escHtml(label)}</span>`;
    });
  }

  function editorNodeToRichHtml(root) {
    const clone = root.cloneNode(true);
    clone.querySelectorAll('.var-pill').forEach((pill) => {
      const key = pill.dataset.key || 'kolom';
      pill.replaceWith(document.createTextNode(`{{${key}}}`));
    });
    return clone.innerHTML;
  }

  function mergedLetterHtml(project, row, highlightValues) {
    const labelMap = new Map(project.fields.map((f) => [f.key, f.label]));
    const useRich = Boolean(project.htmlContent && project.htmlContent.trim());
    const source = useRich ? project.htmlContent : escHtml(project.bodyTemplate);

    return source.replace(/(<[^>]+>)|(\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\})/g, (full, tag, tok, raw) => {
      if (tag) return tag;
      const key = E.sanitizeKey(raw);
      const val = row && row[key] != null ? String(row[key]).trim() : '';
      if (val) {
        return highlightValues ? `<span class="merged-val">${escHtml(val)}</span>` : escHtml(val);
      }
      const lbl = labelMap.get(key) || E.keyToLabel(key);
      return `<span class="merged-missing">[${escHtml(lbl)}]</span>`;
    });
  }

  // ---------- Sidebar Update ----------
  function updateSidebar() {
    const p = activeProject();
    document.querySelectorAll('.nav-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.tab === state.tab);
    });
    document.getElementById('pill-templates').textContent = state.projects.length;
    document.getElementById('pill-fields').textContent = p ? p.fields.length : 0;
    document.getElementById('pill-rows').textContent = p ? p.rows.length : 0;
    document.getElementById('active-name').textContent = p ? p.title : '-';
    document.getElementById('active-meta').textContent = p ? `${p.fields.length} kolom • ${p.rows.length} baris` : '-';
  }

  // ---------- Render Router ----------
  function render() {
    updateSidebar();
    const main = document.getElementById('main-content');
    if (state.tab === 'templates') renderTemplates(main);
    else if (state.tab === 'editor') renderEditor(main);
    else if (state.tab === 'data') renderData(main);
    else if (state.tab === 'preview') renderPreview(main);
  }

  // ---------- Screen 1: Templates ----------
  function renderTemplates(container) {
    const q = state.search.trim().toLowerCase();
    const list = q
      ? state.projects.filter((p) =>
          p.title.toLowerCase().includes(q) ||
          p.category.toLowerCase().includes(q) ||
          p.fields.some((f) => f.label.toLowerCase().includes(q)))
      : state.projects;

    const totalFields = state.projects.reduce((s, p) => s + p.fields.length, 0);
    const totalRows = state.projects.reduce((s, p) => s + p.rows.length, 0);

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">SuratMasal Web</h1>
          <p class="page-sub">Editor surat massal &amp; integrasi database Excel langsung di browser.</p>
        </div>
      </div>

      <section class="hero-card">
        <div>
          <span class="hero-badge">DOCX • TXT • HTML → XLSX • PDF • ZIP</span>
          <h2 class="hero-title">Mulai Surat Massal Baru</h2>
          <p class="hero-desc">Upload template surat Anda, blok redaksi dan tandai warna <strong>biru</strong> untuk otomatis menjadi kolom Excel dinamis. Isi data manual atau import file Excel/CSV, lalu pratinjau &amp; unduh sekaligus.</p>
          <div class="btn-row">
            <button class="btn btn-primary" id="btn-upload-tpl">Upload Template (.docx / .txt)</button>
            <button class="btn btn-outline" id="btn-new-tpl">+ Buat Template Baru</button>
          </div>
        </div>
        <div class="hero-visual">
          <div class="hero-flow"><span class="mini-chip-blue">1. Blok Biru</span> → Tag dinamis di dalam surat</div>
          <div class="hero-flow"><span class="mini-chip-green">2. Format .XLSX</span> → Kolom Excel otomatis dibuat</div>
          <div class="hero-flow"><span class="mini-chip-blue">3. Input / Import</span> → Ketik manual atau unggah Excel</div>
          <div class="hero-flow"><span class="mini-chip-green">4. Cetak / ZIP</span> → PDF A4 massal &amp; ZIP DOCX</div>
        </div>
      </section>

      <div class="stats-row">
        <div class="stat-tile"><div class="stat-icon" style="background:var(--blue-bg);color:var(--blue)">📄</div><div><div class="stat-val">${state.projects.length}</div><div class="stat-lbl">Template Surat</div></div></div>
        <div class="stat-tile"><div class="stat-icon" style="background:var(--blue-soft);color:var(--blue-deep)">🔷</div><div><div class="stat-val">${totalFields}</div><div class="stat-lbl">Kolom Dinamis Biru</div></div></div>
        <div class="stat-tile"><div class="stat-icon" style="background:var(--green-soft);color:var(--green)">📊</div><div><div class="stat-val">${totalRows}</div><div class="stat-lbl">Total Data Surat</div></div></div>
      </div>

      <div class="page-header" style="margin-bottom:10px;">
        <h3 style="margin:0;font-size:16px;">Koleksi Template Anda</h3>
        <input class="input" id="tpl-search" style="max-width:280px;" placeholder="Cari nama surat atau kolom..." value="${escHtml(state.search)}" />
      </div>

      <div class="templates-grid">
        ${list.map((p) => `
          <article class="tpl-card ${p.id === state.activeId ? 'active' : ''}">
            <div class="tpl-head">
              <div>
                <div class="btn-row" style="gap:6px;">
                  <span class="mini-chip-blue">${escHtml(p.category)}</span>
                  ${p.id === state.activeId ? '<span class="mini-chip-green">Aktif</span>' : ''}
                </div>
                <div class="tpl-title">${escHtml(p.title)}</div>
                <div class="tpl-meta">${escHtml(p.sourceFileName || 'Template')} • ${p.fields.length} kolom • ${p.rows.length} baris</div>
              </div>
              <div style="display:flex;gap:2px;">
                <button class="btn-ghost" title="Duplikasi" data-dup="${escHtml(p.id)}">📋</button>
                <button class="btn-danger-ghost" title="Hapus" data-del="${escHtml(p.id)}">🗑</button>
              </div>
            </div>
            <div class="chip-wrap">
              ${p.fields.slice(0, 5).map((f) => `<span class="mini-chip-blue">${escHtml(f.label)}</span>`).join('')}
              ${p.fields.length > 5 ? `<span class="mini-chip-green">+${p.fields.length - 5} lagi</span>` : ''}
            </div>
            <div class="tpl-actions">
              <button data-open="${escHtml(p.id)}" data-goto="editor">✏️ Editor</button>
              <button data-open="${escHtml(p.id)}" data-goto="data">📊 ${p.rows.length} Data</button>
              <button data-open="${escHtml(p.id)}" data-goto="preview">👁 Pratinjau</button>
            </div>
          </article>
        `).join('')}
      </div>
    `;

    document.getElementById('btn-upload-tpl').onclick = () => document.getElementById('template-file-input').click();
    document.getElementById('btn-new-tpl').onclick = createBlankTemplate;
    document.getElementById('tpl-search').oninput = (e) => {
      state.search = e.target.value;
      renderTemplates(container);
      const inp = document.getElementById('tpl-search');
      inp.focus();
      inp.setSelectionRange(inp.value.length, inp.value.length);
    };

    container.querySelectorAll('[data-open]').forEach((btn) => {
      btn.onclick = () => {
        state.activeId = btn.dataset.open;
        state.tab = btn.dataset.goto;
        state.previewIdx = 0;
        state.pendingImport = null;
        saveState();
        render();
      };
    });
    container.querySelectorAll('[data-dup]').forEach((btn) => {
      btn.onclick = () => {
        const src = state.projects.find((p) => p.id === btn.dataset.dup);
        if (!src) return;
        const copy = JSON.parse(JSON.stringify(src));
        copy.id = 'tpl_' + Date.now();
        copy.title = src.title + ' (Salinan)';
        copy.updatedAt = Date.now();
        state.projects.unshift(copy);
        state.activeId = copy.id;
        saveState();
        render();
        showToast('Template berhasil diduplikasi');
      };
    });
    container.querySelectorAll('[data-del]').forEach((btn) => {
      btn.onclick = () => {
        if (state.projects.length <= 1) {
          showToast('Minimal harus ada 1 template tersimpan');
          return;
        }
        const target = state.projects.find((p) => p.id === btn.dataset.del);
        if (!target) return;
        state.projects = state.projects.filter((p) => p.id !== target.id);
        if (state.activeId === target.id) state.activeId = state.projects[0].id;
        saveState();
        render();
        showToast(`Template "${target.title}" dihapus`);
      };
    });
  }

  function createBlankTemplate() {
    const id = 'tpl_' + Date.now();
    const project = {
      id,
      title: 'Template Surat Baru',
      category: 'Umum',
      letterheadTitle: 'NAMA INSTANSI / PERUSAHAAN',
      letterheadSubtitle: 'Divisi Administrasi',
      letterheadAddress: 'Alamat Lengkap • Telepon • Email',
      fontStyle: 'serif',
      sourceFileName: 'template_baru.txt',
      updatedAt: Date.now(),
      bodyTemplate: `Nomor   : {{nomor_surat}}\nPerihal : Pemberitahuan\n\nKepada Yth.\n{{nama_penerima}}\nDi tempat\n\nDengan hormat,\n\nMelalui surat ini kami sampaikan informasi terkait {{perihal_surat}} pada tanggal {{tanggal}}.\n\nHormat kami,\nPengirim`,
      fields: [
        { key: 'nomor_surat', label: 'Nomor Surat', sampleValue: '001/SRT/2026' },
        { key: 'nama_penerima', label: 'Nama Penerima', sampleValue: 'Ahmad Fauzi' },
        { key: 'perihal_surat', label: 'Perihal Surat', sampleValue: 'Koordinasi Proyek' },
        { key: 'tanggal', label: 'Tanggal', sampleValue: '30 Desember 2026' }
      ],
      rows: [
        { nomor_surat: '001/SRT/2026', nama_penerima: 'Ahmad Fauzi', perihal_surat: 'Koordinasi Proyek', tanggal: '30 Desember 2026' }
      ]
    };
    state.projects.unshift(project);
    state.activeId = id;
    state.tab = 'editor';
    saveState();
    render();
    showToast('Template baru dibuat. Blok teks lalu klik Tandai Biru.');
  }

  // ---------- Screen 2: Interactive MS Word-Style Office Editor ----------
  function renderEditor(container) {
    const p = activeProject();
    if (!p) return;
    const isExactDocx = Boolean(p.originalDocxBase64);
    const hasRichHtml = Boolean(p.htmlContent && p.htmlContent.trim());
    const initialEditorHtml = hasRichHtml
      ? htmlWithPills(p.htmlContent, p.fields)
      : templateToEditorHtml(p.bodyTemplate, p.fields);

    container.innerHTML = `
      <div class="page-header" style="margin-bottom:12px;">
        <div style="flex:1;min-width:240px;">
          <label class="label">Judul Template</label>
          <input class="input" id="ed-title" value="${escHtml(p.title)}" />
        </div>
        <div class="btn-row" style="align-self:flex-end;">
          ${isExactDocx ? '<span class="exact-badge">✓ Format DOCX Asli Terjaga</span>' : ''}
          <button class="btn btn-outline" id="ed-upload">Upload File Baru</button>
          ${!hasRichHtml ? `<button class="btn btn-outline-blue" id="ed-letterhead-toggle">Kop &amp; Font</button>` : ''}
        </div>
      </div>

      ${state.showLetterhead && !hasRichHtml ? `
      <div class="card" style="margin-bottom:12px;">
        <div style="font-size:13.5px;font-weight:700;">Pengaturan Kop Surat &amp; Huruf</div>
        <div class="letterhead-grid">
          <div><label class="label">Nama Instansi / Perusahaan</label><input class="input" id="lh-title" value="${escHtml(p.letterheadTitle)}" /></div>
          <div><label class="label">Divisi / Subjudul</label><input class="input" id="lh-sub" value="${escHtml(p.letterheadSubtitle)}" /></div>
          <div><label class="label">Alamat &amp; Kontak</label><input class="input" id="lh-addr" value="${escHtml(p.letterheadAddress)}" /></div>
        </div>
      </div>` : ''}

      <!-- MS Word / Office Formatting Ribbon -->
      <div class="office-ribbon" role="toolbar" aria-label="Toolbar Format Office">
        <div class="ribbon-row">
          <button class="rb-btn" data-cmd="undo" title="Urungkan (Undo)">↩</button>
          <button class="rb-btn" data-cmd="redo" title="Ulangi (Redo)">↪</button>
          <span class="ribbon-sep"></span>
          <select class="rb-select" id="rb-style" title="Gaya Paragraf">
            <option value="P">Normal</option>
            <option value="H1">Judul (H1)</option>
            <option value="H2">Subjudul (H2)</option>
            <option value="H3">Heading 3</option>
          </select>
          <select class="rb-select" id="rb-font" title="Jenis Huruf">
            <option value="Times New Roman, serif">Times New Roman</option>
            <option value="Lora, Georgia, serif">Lora (Serif)</option>
            <option value="Georgia, serif">Georgia</option>
            <option value="Calibri, Arial, sans-serif">Calibri</option>
            <option value="Arial, sans-serif">Arial</option>
            <option value="Plus Jakarta Sans, sans-serif">Plus Jakarta Sans</option>
            <option value="Courier New, monospace">Courier New</option>
          </select>
          <select class="rb-select" id="rb-size" title="Ukuran Huruf">
            <option value="1">8 pt</option>
            <option value="2">10 pt</option>
            <option value="3" selected>12 pt</option>
            <option value="4">14 pt</option>
            <option value="5">18 pt</option>
            <option value="6">24 pt</option>
            <option value="7">32 pt</option>
          </select>
          <span class="ribbon-sep"></span>
          <button class="rb-btn" data-cmd="bold" title="Tebal (Bold)"><strong>B</strong></button>
          <button class="rb-btn" data-cmd="italic" title="Miring (Italic)"><em>I</em></button>
          <button class="rb-btn" data-cmd="underline" title="Garis Bawah (Underline)"><u>U</u></button>
          <button class="rb-btn" data-cmd="strikeThrough" title="Coret (Strikethrough)"><s>S</s></button>
          <span class="ribbon-sep"></span>
          <label class="rb-color" title="Warna Teks">A <input type="color" id="rb-fg" value="#0f172a" /></label>
          <label class="rb-color" title="Warna Stabilo / Sorotan">🖍 <input type="color" id="rb-bg" value="#fef08a" /></label>
        </div>
        <div class="ribbon-row">
          <button class="rb-btn" data-cmd="justifyLeft" title="Rata Kiri">⬅</button>
          <button class="rb-btn" data-cmd="justifyCenter" title="Rata Tengah">⬌</button>
          <button class="rb-btn" data-cmd="justifyRight" title="Rata Kanan">➡</button>
          <button class="rb-btn" data-cmd="justifyFull" title="Rata Kiri-Kanan (Justify)">☰</button>
          <span class="ribbon-sep"></span>
          <button class="rb-btn" data-cmd="insertUnorderedList" title="Daftar Poin">• List</button>
          <button class="rb-btn" data-cmd="insertOrderedList" title="Daftar Nomor">1. List</button>
          <button class="rb-btn" data-cmd="outdent" title="Kurangi Indent">⇤</button>
          <button class="rb-btn" data-cmd="indent" title="Tambah Indent">⇥</button>
          <span class="ribbon-sep"></span>
          <select class="rb-select" id="rb-leading" title="Spasi Baris">
            <option value="1.15">Spasi 1.15</option>
            <option value="1.0">Spasi 1.0</option>
            <option value="1.5" selected>Spasi 1.5</option>
            <option value="2.0">Spasi 2.0</option>
          </select>
          <button class="rb-btn" id="rb-insert-table" title="Sisipkan Tabel">⊞ Tabel</button>
          <button class="rb-btn" data-cmd="insertHorizontalRule" title="Sisipkan Garis Horizontal">― Garis</button>
          <button class="rb-btn" data-cmd="removeFormat" title="Hapus Format">Tx</button>
          <span class="ribbon-sep"></span>
          <button class="btn btn-primary" id="btn-mark-blue" style="min-height:32px;padding:0 12px;font-size:12.5px;">Tandai Biru</button>
          <button class="btn btn-outline-blue" id="btn-auto-detect" style="min-height:32px;padding:0 10px;font-size:12px;">Auto Deteksi</button>
          <button class="btn btn-outline" id="btn-add-col" style="min-height:32px;padding:0 10px;font-size:12px;">+ Kolom</button>
        </div>
      </div>

      <div class="chips-bar">
        <span style="font-size:12px;font-weight:700;color:var(--ink-2);margin-right:4px;">Kolom Excel (${p.fields.length}):</span>
        ${p.fields.map((f) => `
          <span class="field-chip" data-insert="${escHtml(f.key)}" title="Klik untuk sisipkan ke posisi kursor">
            <span>${escHtml(f.label)}</span>
            <button class="chip-edit" data-edit-col="${escHtml(f.key)}" title="Kelola kolom">✎</button>
          </span>
        `).join('')}
      </div>

      <div class="paper-editor-shell">
        <div class="paper-sheet" style="${p.pageMargin ? `padding:${escHtml(p.pageMargin)};` : ''}">
          ${!hasRichHtml && p.letterheadTitle ? `
            <div class="kop">
              <div class="kop-title">${escHtml(p.letterheadTitle)}</div>
              ${p.letterheadSubtitle ? `<div class="kop-sub">${escHtml(p.letterheadSubtitle)}</div>` : ''}
              ${p.letterheadAddress ? `<div class="kop-addr">${escHtml(p.letterheadAddress)}</div>` : ''}
              <hr class="kop-rule" /><hr class="kop-rule-thin" />
            </div>` : ''}
          <div class="rich-editor ${p.fontStyle}" id="rich-editor" contenteditable="true" spellcheck="false">${initialEditorHtml}</div>
        </div>
      </div>

      <div class="btn-row" style="justify-content:space-between;margin-top:16px;align-items:center;">
        <span style="font-size:12px;color:var(--ink-2);">
          ${isExactDocx ? '💡 Ekspor <strong>DOCX / ZIP DOCX</strong> tetap menjaga logo, tabel, margin &amp; gaya asli file yang Anda upload.' : '💡 Blok kata di dalam surat lalu klik <strong>Tandai Biru</strong> untuk menjadikannya kolom Excel otomatis.'}
        </span>
        <button class="btn btn-primary" id="ed-next-data">Lanjut ke Data Massal (${p.fields.length} Kolom) →</button>
      </div>
    `;

    const editorEl = document.getElementById('rich-editor');
    let savedRange = null;
    const captureSelection = () => {
      const sel = window.getSelection();
      if (sel && sel.rangeCount > 0 && editorEl.contains(sel.anchorNode)) {
        savedRange = sel.getRangeAt(0).cloneRange();
      }
    };
    const restoreSelection = () => {
      editorEl.focus();
      if (savedRange) {
        const sel = window.getSelection();
        sel.removeAllRanges();
        sel.addRange(savedRange);
      }
    };
    const syncEditor = () => {
      p.bodyTemplate = editorNodeToTemplate(editorEl);
      p.htmlContent = editorNodeToRichHtml(editorEl);
      p.updatedAt = Date.now();
      saveState();
    };

    editorEl.addEventListener('mouseup', captureSelection);
    editorEl.addEventListener('keyup', captureSelection);
    editorEl.addEventListener('input', syncEditor);

    // Wire Office Ribbon commands
    container.querySelectorAll('[data-cmd]').forEach((btn) => {
      btn.addEventListener('mousedown', (e) => e.preventDefault());
      btn.onclick = () => {
        restoreSelection();
        document.execCommand(btn.dataset.cmd, false, null);
        syncEditor();
      };
    });

    document.getElementById('rb-style').onchange = (e) => {
      restoreSelection();
      document.execCommand('formatBlock', false, e.target.value);
      syncEditor();
    };
    document.getElementById('rb-font').onchange = (e) => {
      restoreSelection();
      document.execCommand('fontName', false, e.target.value);
      syncEditor();
    };
    document.getElementById('rb-size').onchange = (e) => {
      restoreSelection();
      document.execCommand('fontSize', false, e.target.value);
      syncEditor();
    };
    document.getElementById('rb-fg').oninput = (e) => {
      restoreSelection();
      document.execCommand('foreColor', false, e.target.value);
      syncEditor();
    };
    document.getElementById('rb-bg').oninput = (e) => {
      restoreSelection();
      document.execCommand('hiliteColor', false, e.target.value);
      syncEditor();
    };
    document.getElementById('rb-leading').onchange = (e) => {
      editorEl.style.lineHeight = e.target.value;
      syncEditor();
    };
    document.getElementById('rb-insert-table').onclick = () => {
      openModal(
        'Sisipkan Tabel',
        `<div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
          <div><label class="label">Jumlah Baris</label><input class="input" type="number" id="tbl-rows" min="1" max="20" value="3" /></div>
          <div><label class="label">Jumlah Kolom</label><input class="input" type="number" id="tbl-cols" min="1" max="10" value="3" /></div>
        </div>`,
        `<button class="btn btn-outline" id="m-cancel">Batal</button><button class="btn btn-primary" id="m-ok">Sisipkan</button>`
      );
      document.getElementById('m-cancel').onclick = closeModal;
      document.getElementById('m-ok').onclick = () => {
        const rows = Math.max(1, Math.min(20, parseInt(document.getElementById('tbl-rows').value || '3', 10)));
        const cols = Math.max(1, Math.min(10, parseInt(document.getElementById('tbl-cols').value || '3', 10)));
        let tbl = '<table class="doc-table" style="width:100%;border-collapse:collapse;margin:8pt 0;">';
        for (let r = 0; r < rows; r++) {
          tbl += '<tr>';
          for (let c = 0; c < cols; c++) {
            tbl += `<td style="border:1px solid #cbd5e1;padding:6px 8px;">${r === 0 ? `<strong>Kolom ${c + 1}</strong>` : '&nbsp;'}</td>`;
          }
          tbl += '</tr>';
        }
        tbl += '</table><p><br/></p>';
        restoreSelection();
        document.execCommand('insertHTML', false, tbl);
        syncEditor();
        closeModal();
      };
    };

    document.getElementById('ed-title').oninput = (e) => { p.title = e.target.value; saveState(); updateSidebar(); };
    document.getElementById('ed-upload').onclick = () => document.getElementById('template-file-input').click();
    const lhToggle = document.getElementById('ed-letterhead-toggle');
    if (lhToggle) lhToggle.onclick = () => { state.showLetterhead = !state.showLetterhead; renderEditor(container); };

    if (state.showLetterhead && !hasRichHtml) {
      document.getElementById('lh-title').oninput = (e) => { p.letterheadTitle = e.target.value; saveState(); };
      document.getElementById('lh-sub').oninput = (e) => { p.letterheadSubtitle = e.target.value; saveState(); };
      document.getElementById('lh-addr').oninput = (e) => { p.letterheadAddress = e.target.value; saveState(); };
    }

    document.getElementById('btn-mark-blue').onclick = () => {
      const selectedText = savedRange ? savedRange.toString().trim() : '';
      openModal(
        'Tandai Redaksi Biru',
        `<p style="font-size:12.5px;color:var(--ink-2);margin:0 0 12px;">Teks yang ditandai akan diblok warna biru dan otomatis menjadi kolom di file Excel.</p>
         <label class="label">Nama Kolom Excel</label>
         <input class="input" id="m-col-label" placeholder="Contoh: Nama Penerima" value="${escHtml(selectedText.length <= 32 ? selectedText : '')}" />
         <label class="label" style="margin-top:10px;">Nilai Contoh (Opsional)</label>
         <input class="input" id="m-col-sample" value="${escHtml(selectedText)}" />`,
        `<button class="btn btn-outline" id="m-cancel">Batal</button>
         <button class="btn btn-primary" id="m-ok">Tandai Biru</button>`
      );
      document.getElementById('m-cancel').onclick = closeModal;
      document.getElementById('m-col-label').focus();
      document.getElementById('m-ok').onclick = () => {
        const label = document.getElementById('m-col-label').value.trim();
        const sample = document.getElementById('m-col-sample').value.trim();
        if (!label) return;
        const key = E.sanitizeKey(label);
        const existing = p.fields.find((f) => f.key === key);
        if (existing) { existing.label = label; if (sample) existing.sampleValue = sample; }
        else p.fields.push({ key, label, sampleValue: sample });

        // Track exact original text so original DOCX cloning also replaces it cleanly!
        if (selectedText) {
          p.exactReplacements = p.exactReplacements || [];
          if (!p.exactReplacements.some((r) => r.originalText === selectedText)) {
            p.exactReplacements.push({ originalText: selectedText, fieldKey: key });
          }
        }
        if (sample && p.rows.length > 0 && !p.rows[0][key]) p.rows[0][key] = sample;

        const pill = document.createElement('span');
        pill.className = 'var-pill';
        pill.setAttribute('contenteditable', 'false');
        pill.dataset.key = key;
        pill.textContent = label;

        if (savedRange && editorEl.contains(savedRange.commonAncestorContainer)) {
          savedRange.deleteContents();
          savedRange.insertNode(pill);
          savedRange.setStartAfter(pill);
          savedRange.collapse(true);
        } else {
          editorEl.appendChild(document.createTextNode(' '));
          editorEl.appendChild(pill);
        }
        syncEditor();
        closeModal();
        renderEditor(container);
        showToast(`Kolom "${label}" ditandai biru & ditambahkan ke Excel`);
      };
    };

    document.getElementById('btn-auto-detect').onclick = () => {
      syncEditor();
      const auto = E.autoDetectPlaceholders(p.bodyTemplate);
      p.bodyTemplate = auto.body;
      let added = 0;
      auto.fields.forEach((f) => {
        if (!p.fields.some((x) => x.key === f.key)) { p.fields.push(f); added++; }
      });
      if (p.htmlContent) {
        const fmap = new Map(p.fields.map((f) => [f.key, f]));
        p.htmlContent = p.htmlContent.replace(/(<[^>]+>)|(\{(?!\{)\s*([a-zA-Z0-9_\- ]+?)\s*\}(?!\})|\[\s*([a-zA-Z0-9_\- ]{2,40}?)\s*\])/g, (full, tag, tok, g1, g2) => {
          if (tag) return tag;
          const k = E.sanitizeKey(g1 || g2);
          return fmap.has(k) ? `{{${k}}}` : full;
        });
      }
      saveState();
      renderEditor(container);
      showToast(added > 0 ? `${added} placeholder otomatis ditandai biru!` : 'Semua placeholder sudah ditandai biru.');
    };

    document.getElementById('btn-add-col').onclick = () => {
      openModal(
        'Tambah Kolom Excel Baru',
        `<label class="label">Nama Kolom</label><input class="input" id="m-new-lbl" placeholder="Contoh: Kota Tujuan" />
         <label class="label" style="margin-top:10px;">Nilai Contoh (Opsional)</label><input class="input" id="m-new-sample" />`,
        `<button class="btn btn-outline" id="m-cancel">Batal</button><button class="btn btn-primary" id="m-ok">Tambah</button>`
      );
      document.getElementById('m-cancel').onclick = closeModal;
      document.getElementById('m-new-lbl').focus();
      document.getElementById('m-ok').onclick = () => {
        const label = document.getElementById('m-new-lbl').value.trim();
        if (!label) return;
        const key = E.sanitizeKey(label);
        if (!p.fields.some((f) => f.key === key)) {
          p.fields.push({ key, label, sampleValue: document.getElementById('m-new-sample').value.trim() });
        }
        saveState();
        closeModal();
        renderEditor(container);
        showToast(`Kolom "${label}" siap disisipkan`);
      };
    };

    container.querySelectorAll('[data-insert]').forEach((chip) => {
      chip.onclick = (e) => {
        if (e.target.dataset.editCol) return;
        const key = chip.dataset.insert;
        const f = p.fields.find((x) => x.key === key);
        if (!f) return;
        const pill = document.createElement('span');
        pill.className = 'var-pill';
        pill.setAttribute('contenteditable', 'false');
        pill.dataset.key = key;
        pill.textContent = f.label;
        if (savedRange && editorEl.contains(savedRange.commonAncestorContainer)) {
          savedRange.insertNode(pill);
          savedRange.setStartAfter(pill);
          savedRange.collapse(true);
        } else {
          editorEl.appendChild(pill);
        }
        p.bodyTemplate = editorNodeToTemplate(editorEl);
        saveState();
        showToast(`Sisipkan {{${key}}}`);
      };
    });

    container.querySelectorAll('[data-edit-col]').forEach((btn) => {
      btn.onclick = (e) => {
        e.stopPropagation();
        const key = btn.dataset.editCol;
        const field = p.fields.find((x) => x.key === key);
        if (!field) return;
        openModal(
          'Kelola Kolom Biru',
          `<label class="label">Nama Kolom Excel</label><input class="input" id="m-ren-lbl" value="${escHtml(field.label)}" />`,
          `<button class="btn btn-danger-ghost" id="m-del" style="margin-right:auto">Hapus</button>
           <button class="btn btn-outline" id="m-cancel">Batal</button>
           <button class="btn btn-primary" id="m-ok">Simpan</button>`
        );
        document.getElementById('m-cancel').onclick = closeModal;
        document.getElementById('m-del').onclick = () => {
          p.fields = p.fields.filter((f) => f.key !== key);
          saveState();
          closeModal();
          renderEditor(container);
          showToast('Kolom dihapus');
        };
        document.getElementById('m-ok').onclick = () => {
          const newLabel = document.getElementById('m-ren-lbl').value.trim();
          if (!newLabel) return;
          const newKey = E.sanitizeKey(newLabel);
          field.label = newLabel;
          if (newKey !== key) {
            field.key = newKey;
            p.bodyTemplate = p.bodyTemplate.replaceAll(`{{${key}}}`, `{{${newKey}}}`);
            p.rows = p.rows.map((r) => {
              const nr = { ...r };
              if (nr[key] !== undefined && !nr[newKey]) nr[newKey] = nr[key];
              delete nr[key];
              return nr;
            });
          }
          saveState();
          closeModal();
          renderEditor(container);
          showToast(`Kolom diperbarui menjadi "${newLabel}"`);
        };
      };
    });

    document.getElementById('ed-next-data').onclick = () => { state.tab = 'data'; render(); };
  }

  // ---------- Screen 3: Bulk Data & Excel Integration ----------
  function renderData(container) {
    const p = activeProject();
    if (!p) return;
    const slug = safeSlug(p.title);
    const missingTotal = p.rows.reduce((sum, r) => sum + p.fields.filter((f) => !String(r[f.key] ?? '').trim()).length, 0);

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Data Massal &amp; Excel</h1>
          <p class="page-sub">Template aktif: <strong>${escHtml(p.title)}</strong> (${p.fields.length} kolom dinamis)</p>
        </div>
      </div>

      <section class="excel-banner">
        <div class="excel-banner-head">
          <div>
            <div style="font-size:15.5px;font-weight:800;color:var(--green-dark);">📊 Format Excel Otomatis Siap Diunduh</div>
            <div style="font-size:12.5px;color:#065f46;margin-top:2px;">Kolom disesuaikan otomatis dengan blok biru di template surat. Isi di Excel lalu unggah kembali!</div>
          </div>
          <div class="btn-row">
            <button class="btn btn-green" id="btn-export-xlsx">Export .XLSX</button>
            <button class="btn btn-outline-green" id="btn-export-csv">Export CSV</button>
          </div>
        </div>
        <div class="excel-cols-preview">
          ${p.fields.map((f, i) => `<span class="mini-chip-green">${E.colIndexToLetter(i)}: ${escHtml(f.label)}</span>`).join('')}
        </div>
      </section>

      <div class="segmented">
        <button class="${state.dataMode === 'manual' ? 'active' : ''}" id="mode-manual">Ketik Manual (${p.rows.length})</button>
        <button class="${state.dataMode === 'import' ? 'active' : ''}" id="mode-import">Import File Excel / CSV</button>
      </div>

      ${state.dataMode === 'import' ? renderImportPanel(p) : `
      <div class="card">
        <div class="page-header" style="margin-bottom:12px;">
          <div class="btn-row">
            <strong style="font-size:15px;">Tabel Data Penerima</strong>
            ${missingTotal > 0 ? `<span class="mini-chip-blue" style="background:var(--amber-soft);color:var(--amber);border-color:var(--amber-border);">⚠ ${missingTotal} sel kosong</span>` : ''}
          </div>
          <div class="btn-row">
            <button class="btn btn-outline-blue" id="btn-add-row">+ Tambah Baris</button>
            ${p.rows.length ? '<button class="btn btn-danger-ghost" id="btn-clear-rows">Kosongkan</button>' : ''}
          </div>
        </div>

        <div class="grid-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="width:44px;text-align:center;">#</th>
                ${p.fields.map((f) => `<th>${escHtml(f.label)}</th>`).join('')}
                <th style="width:92px;text-align:center;">Aksi</th>
              </tr>
            </thead>
            <tbody>
              ${p.rows.length === 0 ? `<tr><td colspan="${p.fields.length + 2}" style="text-align:center;padding:28px;color:var(--ink-3);">Belum ada data. Klik <strong>+ Tambah Baris</strong> atau pilih tab <strong>Import File Excel / CSV</strong>.</td></tr>` :
                p.rows.map((r, rIdx) => `
                  <tr>
                    <td style="text-align:center;font-weight:700;color:var(--blue-deep);">${rIdx + 1}</td>
                    ${p.fields.map((f) => {
                      const val = r[f.key] ?? '';
                      return `<td><input class="cell-input ${!String(val).trim() ? 'empty-cell' : ''}" data-r="${rIdx}" data-k="${escHtml(f.key)}" value="${escHtml(val)}" placeholder="Kosong..." /></td>`;
                    }).join('')}
                    <td style="text-align:center;white-space:nowrap;">
                      <button class="btn-ghost" title="Duplikasi" data-dup-row="${rIdx}">📋</button>
                      <button class="btn-danger-ghost" title="Hapus" data-del-row="${rIdx}">🗑</button>
                    </td>
                  </tr>
                `).join('')}
            </tbody>
          </table>
        </div>

        <div class="btn-row" style="justify-content:flex-end;margin-top:14px;">
          <button class="btn btn-primary" id="btn-go-preview">Pratinjau &amp; Unduh →</button>
        </div>
      </div>`}
    `;

    document.getElementById('btn-export-xlsx').onclick = () => {
      const bytes = E.buildXlsxBytes(p.fields, p.rows, true);
      triggerDownload(bytes, `format_${slug}.xlsx`, 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet');
      showToast(`Format Excel format_${slug}.xlsx diunduh`);
    };
    document.getElementById('btn-export-csv').onclick = () => {
      const csv = E.buildCsvString(p.fields, p.rows, true, ';');
      triggerDownload(csv, `format_${slug}.csv`, 'text/csv;charset=utf-8');
      showToast(`Format CSV format_${slug}.csv diunduh`);
    };
    document.getElementById('mode-manual').onclick = () => { state.dataMode = 'manual'; renderData(container); };
    document.getElementById('mode-import').onclick = () => { state.dataMode = 'import'; renderData(container); };

    if (state.dataMode === 'import') {
      bindImportEvents(p, container);
    } else {
      document.getElementById('btn-add-row').onclick = () => {
        const empty = {};
        p.fields.forEach((f) => { empty[f.key] = ''; });
        p.rows.push(empty);
        saveState();
        renderData(container);
      };
      const clr = document.getElementById('btn-clear-rows');
      if (clr) clr.onclick = () => { p.rows = []; saveState(); renderData(container); showToast('Semua baris dikosongkan'); };
      document.getElementById('btn-go-preview').onclick = () => { state.tab = 'preview'; state.previewIdx = 0; render(); };

      container.querySelectorAll('.cell-input').forEach((inp) => {
        inp.oninput = (e) => {
          const r = parseInt(inp.dataset.r, 10);
          const k = inp.dataset.k;
          p.rows[r][k] = e.target.value;
          inp.classList.toggle('empty-cell', !e.target.value.trim());
          saveState();
        };
      });
      container.querySelectorAll('[data-dup-row]').forEach((btn) => {
        btn.onclick = () => {
          const idx = parseInt(btn.dataset.dupRow, 10);
          p.rows.splice(idx + 1, 0, { ...p.rows[idx] });
          saveState();
          renderData(container);
        };
      });
      container.querySelectorAll('[data-del-row]').forEach((btn) => {
        btn.onclick = () => {
          const idx = parseInt(btn.dataset.delRow, 10);
          p.rows.splice(idx, 1);
          saveState();
          renderData(container);
        };
      });
    }
  }

  function renderImportPanel(p) {
    const pend = state.pendingImport;
    if (!pend) {
      return `
        <div class="dropzone" id="excel-dropzone">
          <div style="font-size:38px;margin-bottom:8px;">📤</div>
          <div style="font-size:16px;font-weight:800;color:var(--blue-deep);">Tarik &amp; Lepas atau Pilih File Excel / CSV</div>
          <p style="font-size:13px;color:var(--ink-2);max-width:460px;margin:8px auto 16px;">Mendukung <strong>.XLSX</strong> (Excel/Google Sheets), <strong>.CSV</strong> (koma/titik koma), dan <strong>.TSV</strong>. Header otomatis dicocokkan dengan kolom biru template.</p>
          <button class="btn btn-primary" id="btn-pick-sheet">Telusuri File</button>
        </div>`;
    }
    const matched = Object.values(pend.mapping).filter((v) => v !== null && v !== undefined).length;
    return `
      <div class="card">
        <div class="page-header" style="margin-bottom:10px;">
          <div>
            <div style="font-size:15px;font-weight:800;">✅ ${escHtml(pend.sheet.fileName)}</div>
            <div style="font-size:12.5px;color:var(--green-dark);">${pend.sheet.rows.length} baris ditemukan • ${matched}/${p.fields.length} kolom cocok otomatis</div>
          </div>
          <button class="btn btn-ghost" id="btn-cancel-imp">Batalkan</button>
        </div>
        <div style="font-size:12.5px;font-weight:700;margin-bottom:8px;">Pemetaan Kolom (Template Biru ← File Excel)</div>
        ${p.fields.map((f) => {
          const cur = pend.mapping[f.key];
          return `
            <div class="mapping-row">
              <span class="mini-chip-blue" style="padding:9px 10px;">${escHtml(f.label)}</span>
              <span style="text-align:center;color:var(--ink-3);">←</span>
              <select class="select" data-map-key="${escHtml(f.key)}">
                <option value="">— Lewati kolom ini —</option>
                ${pend.sheet.headers.map((h, i) => `<option value="${i}" ${cur === i ? 'selected' : ''}>${E.colIndexToLetter(i)}: ${escHtml(h)}</option>`).join('')}
              </select>
            </div>`;
        }).join('')}
        <div class="btn-row" style="justify-content:flex-end;margin-top:16px;">
          <button class="btn btn-outline" id="btn-imp-append">Tambahkan ke Data Lama</button>
          <button class="btn btn-primary" id="btn-imp-replace">Ganti Semua Data</button>
        </div>
      </div>`;
  }

  function bindImportEvents(p, container) {
    const pick = () => document.getElementById('spreadsheet-file-input').click();
    const dz = document.getElementById('excel-dropzone');
    if (dz) {
      dz.onclick = pick;
      document.getElementById('btn-pick-sheet').onclick = (e) => { e.stopPropagation(); pick(); };
      dz.ondragover = (e) => { e.preventDefault(); dz.classList.add('drag'); };
      dz.ondragleave = () => dz.classList.remove('drag');
      dz.ondrop = (e) => {
        e.preventDefault();
        dz.classList.remove('drag');
        if (e.dataTransfer.files[0]) handleSpreadsheetFile(e.dataTransfer.files[0]);
      };
      return;
    }
    document.getElementById('btn-cancel-imp').onclick = () => { state.pendingImport = null; renderData(container); };
    container.querySelectorAll('[data-map-key]').forEach((sel) => {
      sel.onchange = () => {
        state.pendingImport.mapping[sel.dataset.mapKey] = sel.value === '' ? null : parseInt(sel.value, 10);
      };
    });
    const apply = (replace) => {
      const pend = state.pendingImport;
      const mapped = pend.sheet.rows.map((row) => {
        const obj = {};
        p.fields.forEach((f) => {
          const ci = pend.mapping[f.key];
          obj[f.key] = (ci !== null && ci !== undefined) ? (row[ci] ?? '') : '';
        });
        return obj;
      });
      p.rows = replace ? mapped : [...p.rows, ...mapped];
      state.pendingImport = null;
      state.dataMode = 'manual';
      state.previewIdx = 0;
      saveState();
      render();
      showToast(`${mapped.length} baris berhasil diimpor!`);
    };
    document.getElementById('btn-imp-append').onclick = () => apply(false);
    document.getElementById('btn-imp-replace').onclick = () => apply(true);
  }

  // ---------- Screen 4: Live A4 Preview & Print/ZIP Export ----------
  function renderPreview(container) {
    const p = activeProject();
    if (!p) return;
    const total = p.rows.length;
    const idx = Math.max(0, Math.min(state.previewIdx, Math.max(0, total - 1)));
    const row = p.rows[idx] || {};
    const slug = safeSlug(p.title);
    const primaryKey = (p.fields.find((f) => /nama|penerima|pic/.test(f.key)) || p.fields[0])?.key;
    const missing = total > 0 ? p.fields.filter((f) => !String(row[f.key] ?? '').trim()).length : 0;

    container.innerHTML = `
      <div class="page-header">
        <div>
          <h1 class="page-title">Pratinjau A4 &amp; Unduh</h1>
          <p class="page-sub">${total === 0 ? 'Mode template (belum ada baris data)' : `${total} surat siap dicetak ke PDF atau diunduh sebagai ZIP DOCX.`}</p>
        </div>
        <div class="btn-row">
          <button class="btn btn-primary" id="btn-print-pdf">Cetak / Simpan Semua PDF</button>
          <button class="btn btn-green" id="btn-zip-docx">Unduh ZIP DOCX</button>
          <button class="btn btn-outline" id="btn-one-docx">1 DOCX</button>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <div class="pager-bar">
          <div class="btn-row">
            <button class="btn btn-outline" id="pv-prev" ${idx <= 0 ? 'disabled' : ''}>← Sebelumnya</button>
            <select class="select" id="pv-select" style="width:auto;min-width:200px;" ${total === 0 ? 'disabled' : ''}>
              ${total === 0 ? '<option>Mode Template</option>' : p.rows.map((r, i) => {
                const nm = (primaryKey && r[primaryKey]) ? r[primaryKey] : `Penerima #${i + 1}`;
                return `<option value="${i}" ${i === idx ? 'selected' : ''}>${i + 1}/${total} — ${escHtml(nm)}</option>`;
              }).join('')}
            </select>
            <button class="btn btn-outline" id="pv-next" ${idx >= total - 1 ? 'disabled' : ''}>Berikutnya →</button>
          </div>
          <div class="btn-row">
            <button class="btn ${state.highlightPreview ? 'btn-outline-blue' : 'btn-outline'}" id="pv-hl-toggle">
              ${state.highlightPreview ? '🔷 Sorot Biru Aktif' : 'Tampilan Bersih'}
            </button>
            ${total > 0 && missing === 0 ? '<span class="mini-chip-green">✓ Lengkap</span>' : ''}
            ${missing > 0 ? `<span class="mini-chip-blue" style="background:var(--amber-soft);color:var(--amber);border-color:var(--amber-border);">⚠ ${missing} kosong</span>` : ''}
          </div>
        </div>
      </div>

      <div class="paper-editor-shell">
        <div class="paper-sheet" style="${p.pageMargin ? `padding:${escHtml(p.pageMargin)};` : ''}">
          ${!p.htmlContent && p.letterheadTitle ? `
            <div class="kop">
              <div class="kop-title">${escHtml(p.letterheadTitle)}</div>
              ${p.letterheadSubtitle ? `<div class="kop-sub">${escHtml(p.letterheadSubtitle)}</div>` : ''}
              ${p.letterheadAddress ? `<div class="kop-addr">${escHtml(p.letterheadAddress)}</div>` : ''}
              <hr class="kop-rule" /><hr class="kop-rule-thin" />
            </div>` : ''}
          <div class="preview-body ${p.fontStyle}">${mergedLetterHtml(p, row, state.highlightPreview)}</div>
          <div class="preview-footer">${escHtml(p.title)} • Pratinjau A4 • Halaman ${total === 0 ? 1 : idx + 1} dari ${Math.max(1, total)}</div>
        </div>
      </div>
    `;

    document.getElementById('pv-prev').onclick = () => { state.previewIdx = Math.max(0, idx - 1); renderPreview(container); };
    document.getElementById('pv-next').onclick = () => { state.previewIdx = Math.min(total - 1, idx + 1); renderPreview(container); };
    document.getElementById('pv-select').onchange = (e) => { state.previewIdx = parseInt(e.target.value, 10); renderPreview(container); };
    document.getElementById('pv-hl-toggle').onclick = () => { state.highlightPreview = !state.highlightPreview; renderPreview(container); };

    document.getElementById('btn-one-docx').onclick = async () => {
      try {
        const bytes = await E.buildDocxBytesSmart(p, row);
        triggerDownload(bytes, `${slug}_${idx + 1}.docx`, 'application/vnd.openxmlformats-officedocument.wordprocessingml.document');
        showToast(p.originalDocxBase64 ? `Surat #${idx + 1} (.docx asli) diunduh` : `Surat #${idx + 1} (.docx) diunduh`);
      } catch (err) {
        showToast('Gagal mengekspor DOCX: ' + (err.message || err));
      }
    };

    document.getElementById('btn-zip-docx').onclick = async () => {
      try {
        const bytes = await E.buildBulkDocxZipSmart(p);
        triggerDownload(bytes, `${slug}_massal_docx.zip`, 'application/zip');
        showToast(`Arsip ZIP (${Math.max(1, total)} file DOCX) diunduh`);
      } catch (err) {
        showToast('Gagal membuat ZIP DOCX: ' + (err.message || err));
      }
    };

    document.getElementById('btn-print-pdf').onclick = () => {
      const printArea = document.getElementById('print-area');
      const rows = p.rows.length > 0 ? p.rows : [{}];
      printArea.innerHTML = rows.map((r, i) => `
        <div class="print-page">
          ${!p.htmlContent && p.letterheadTitle ? `
            <div class="kop">
              <div class="kop-title">${escHtml(p.letterheadTitle)}</div>
              ${p.letterheadSubtitle ? `<div class="kop-sub">${escHtml(p.letterheadSubtitle)}</div>` : ''}
              ${p.letterheadAddress ? `<div class="kop-addr">${escHtml(p.letterheadAddress)}</div>` : ''}
              <hr class="kop-rule" /><hr class="kop-rule-thin" />
            </div>` : ''}
          <div class="preview-body ${p.fontStyle}">${mergedLetterHtml(p, r, false)}</div>
          <div class="preview-footer">${escHtml(p.title)} • Halaman ${i + 1} dari ${rows.length}</div>
        </div>
      `).join('');
      window.print();
    };
  }

  // ---------- Global File Handlers ----------
  async function handleTemplateFile(file) {
    try {
      const buf = await file.arrayBuffer();
      const imported = await E.importTemplateFile(file.name, buf);
      const id = 'tpl_' + Date.now();
      const project = {
        id,
        title: imported.title,
        category: 'Import',
        letterheadTitle: '',
        letterheadSubtitle: '',
        letterheadAddress: '',
        fontStyle: 'serif',
        sourceFileName: imported.fileName,
        updatedAt: Date.now(),
        bodyTemplate: imported.bodyTemplate,
        htmlContent: imported.htmlContent || '',
        originalDocxBase64: imported.originalDocxBase64 || null,
        exactReplacements: imported.exactReplacements || [],
        pageMargin: imported.pageMargin || null,
        useExactDocx: Boolean(imported.originalDocxBase64),
        fields: imported.detectedFields.length > 0 ? imported.detectedFields : [{ key: 'nama_penerima', label: 'Nama Penerima', sampleValue: '' }],
        rows: []
      };
      state.projects.unshift(project);
      state.activeId = id;
      state.tab = 'editor';
      state.previewIdx = 0;
      saveState();
      render();
      const info = imported.blueHighlightedCount > 0
        ? `${imported.blueHighlightedCount} blok biru & ${imported.detectedFields.length} kolom terdeteksi`
        : `${imported.detectedFields.length} kolom otomatis terdeteksi`;
      showToast(`Berhasil memuat ${file.name} (${info})`);
    } catch (err) {
      showToast('Gagal membaca template: ' + (err.message || 'format tidak didukung'));
    }
  }

  async function handleSpreadsheetFile(file) {
    const p = activeProject();
    if (!p) return;
    try {
      const buf = await file.arrayBuffer();
      const sheet = await E.readSpreadsheetFile(file.name, buf);
      if (sheet.headers.length === 0) {
        showToast('File Excel/CSV kosong atau tidak memiliki header.');
        return;
      }
      const mapping = {};
      p.fields.forEach((f) => {
        const fk = E.sanitizeKey(f.key);
        const fl = E.sanitizeKey(f.label);
        let idx = sheet.headers.findIndex((h) => {
          const hk = E.sanitizeKey(h);
          return hk === fk || hk === fl;
        });
        if (idx < 0) {
          idx = sheet.headers.findIndex((h) => {
            const hk = E.sanitizeKey(h);
            return hk.includes(fk) || fk.includes(hk) || hk.includes(fl) || fl.includes(hk);
          });
        }
        mapping[f.key] = idx >= 0 ? idx : null;
      });
      state.pendingImport = { sheet, mapping };
      state.dataMode = 'import';
      render();
      const matched = Object.values(mapping).filter((v) => v !== null).length;
      showToast(`${sheet.rows.length} baris dibaca • ${matched}/${p.fields.length} kolom cocok otomatis`);
    } catch (err) {
      showToast('Gagal membaca Excel/CSV: ' + (err.message || 'format tidak didukung'));
    }
  }

  // ---------- Wire Global Listeners ----------
  document.querySelectorAll('.nav-btn').forEach((btn) => {
    btn.onclick = () => {
      state.tab = btn.dataset.tab;
      render();
    };
  });

  document.getElementById('template-file-input').onchange = (e) => {
    if (e.target.files[0]) handleTemplateFile(e.target.files[0]);
    e.target.value = '';
  };

  document.getElementById('spreadsheet-file-input').onchange = (e) => {
    if (e.target.files[0]) handleSpreadsheetFile(e.target.files[0]);
    e.target.value = '';
  };

  // Boot!
  render();
})();
