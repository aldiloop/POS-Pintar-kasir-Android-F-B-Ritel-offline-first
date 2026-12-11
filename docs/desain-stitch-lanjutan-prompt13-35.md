# POS Pintar — Kode Desain Stitch Lanjutan (Prompt 13–35)
Isi file ini persis hasil ekspor Google Stitch (project "POS Pintar Design System"), tidak diubah sama sekali. Design system dan layar Prompt 0–12 ada di `desain-stitch-pos-pintar.md`.

## Prompt 13 — Bill Meja

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Bill Meja — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-32" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Daftar Meja">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <div class="flex flex-col min-w-0">
          <div class="flex items-center gap-gutter-sm">
            <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Bill Meja</h1>
            <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Meja 3</span>
          </div>
          <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Dibuka 19.30</span>
        </div>
      </div>

      <!-- Overflow Menu Trigger -->
      <div class="relative shrink-0">
        <button id="overflow-btn" type="button" aria-haspopup="true" aria-expanded="false" aria-controls="overflow-menu" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Menu lainnya">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">more_vert</span>
        </button>

        <!-- Overflow Dropdown Menu -->
        <div id="overflow-menu" role="menu" aria-labelledby="overflow-btn" class="hidden absolute right-0 top-full mt-gutter-xs w-56 bg-surface rounded-card border border-outline-variant shadow-lg py-gutter-xs z-30">
          <button type="button" role="menuitem" data-open-dialog="pindah-meja" class="w-full min-h-touch-min px-gutter-md flex items-center gap-gutter-sm text-left text-on-surface hover:bg-surface-container-low transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md text-on-surface-variant" aria-hidden="true">swap_horiz</span>
            <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Pindah Meja</span>
          </button>
          <button type="button" role="menuitem" data-open-dialog="gabung-bill" class="w-full min-h-touch-min px-gutter-md flex items-center gap-gutter-sm text-left text-on-surface hover:bg-surface-container-low transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md text-on-surface-variant" aria-hidden="true">call_merge</span>
            <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Gabung Bill</span>
          </button>
          <button type="button" role="menuitem" data-action="split-bill" class="w-full min-h-touch-min px-gutter-md flex items-center gap-gutter-sm text-left text-on-surface hover:bg-surface-container-low transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md text-on-surface-variant" aria-hidden="true">call_split</span>
            <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Split Bill</span>
          </button>
          <button type="button" role="menuitem" data-open-dialog="bagi-rata" class="w-full min-h-touch-min px-gutter-md flex items-center gap-gutter-sm text-left text-on-surface hover:bg-surface-container-low transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md text-on-surface-variant" aria-hidden="true">groups</span>
            <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Bagi Rata</span>
          </button>
          <div class="my-gutter-xs border-t border-outline-variant/60"></div>
          <button type="button" role="menuitem" data-action="batalkan-bill" class="w-full min-h-touch-min px-gutter-md flex items-center gap-gutter-sm text-left text-error hover:bg-error-container/40 transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md text-error" aria-hidden="true">cancel</span>
            <span class="font-label text-label-lg text-error" data-design-text-token="label-lg">Batalkan Bill</span>
          </button>
        </div>
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Quick Dialog Access Bar (so cashiers can jump straight to split/move/merge) -->
      <div class="flex flex-wrap items-center gap-gutter-sm">
        <button type="button" data-open-dialog="bagi-rata" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">groups</span>
          <span data-design-text-token="label-lg">Bagi Rata</span>
        </button>
        <button type="button" data-open-dialog="pindah-meja" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">swap_horiz</span>
          <span data-design-text-token="label-lg">Pindah Meja</span>
        </button>
        <button type="button" data-open-dialog="gabung-bill" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">call_merge</span>
          <span data-design-text-token="label-lg">Gabung Bill</span>
        </button>
      </div>

      <!-- Rounds Container -->
      <div id="rounds-container" class="flex flex-col gap-gutter-md">

        <!-- Ronde 1 (Locked / Sent to kitchen) -->
        <section aria-labelledby="ronde-1-title" class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <div class="flex items-center justify-between gap-gutter-sm pb-gutter-xs border-b border-outline-variant/60">
            <div class="flex items-center gap-gutter-sm">
              <h2 id="ronde-1-title" class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Ronde 1</h2>
              <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center gap-gutter-xs" data-design-text-token="label-md">
                <span class="material-symbols-outlined text-body-md" aria-hidden="true">lock</span>
                <span>Terkirim ke dapur</span>
              </span>
            </div>
            <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp102.000</span>
          </div>

          <!-- Locked Items -->
          <div class="flex flex-col gap-gutter-sm">
            <div class="flex items-center justify-between gap-gutter-sm">
              <div class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Roti Bakar</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">2 × Rp25.000</span>
              </div>
              <div class="flex items-center gap-gutter-sm shrink-0">
                <button type="button" data-locked-reduce="Roti Bakar" class="min-w-touch-min min-h-touch-min rounded-full bg-surface-container border border-outline-variant text-on-surface-variant inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Kurangi Roti Bakar (terkunci)">
                  <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
                </button>
                <span class="font-money text-money-md text-on-surface tabular-nums w-20 text-right" data-design-text-token="money-md">Rp50.000</span>
              </div>
            </div>

            <div class="flex items-center justify-between gap-gutter-sm">
              <div class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Es Kopi Susu</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">2 × Rp18.000</span>
              </div>
              <div class="flex items-center gap-gutter-sm shrink-0">
                <button type="button" data-locked-reduce="Es Kopi Susu" class="min-w-touch-min min-h-touch-min rounded-full bg-surface-container border border-outline-variant text-on-surface-variant inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Kurangi Es Kopi Susu (terkunci)">
                  <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
                </button>
                <span class="font-money text-money-md text-on-surface tabular-nums w-20 text-right" data-design-text-token="money-md">Rp36.000</span>
              </div>
            </div>

            <div class="flex items-center justify-between gap-gutter-sm">
              <div class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Mie Goreng</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">1 × Rp16.000</span>
              </div>
              <div class="flex items-center gap-gutter-sm shrink-0">
                <button type="button" data-locked-reduce="Mie Goreng" class="min-w-touch-min min-h-touch-min rounded-full bg-surface-container border border-outline-variant text-on-surface-variant inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Kurangi Mie Goreng (terkunci)">
                  <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
                </button>
                <span class="font-money text-money-md text-on-surface tabular-nums w-20 text-right" data-design-text-token="money-md">Rp16.000</span>
              </div>
            </div>
          </div>

          <!-- Sent-item reduction audit note -->
          <div id="locked-item-note" class="rounded-DEFAULT bg-secondary-container text-on-secondary-container p-gutter-sm flex items-start gap-gutter-sm">
            <span class="material-symbols-outlined text-title-md shrink-0 mt-0.5" aria-hidden="true">info</span>
            <p class="font-body text-body-md text-on-secondary-container text-pretty" data-design-text-token="body-md">Item ini sudah dikirim ke dapur. Pengurangan butuh PIN Manager dan tercatat di log audit.</p>
          </div>
        </section>

        <!-- Ronde 2 (Editable with - / + steppers) -->
        <section aria-labelledby="ronde-2-title" class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <div class="flex items-center justify-between gap-gutter-sm pb-gutter-xs border-b border-outline-variant/60">
            <div class="flex items-center gap-gutter-sm">
              <h2 id="ronde-2-title" class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Ronde 2</h2>
              <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md" data-design-text-token="label-md">Belum dikirim</span>
            </div>
            <span id="ronde-2-subtotal" class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp43.000</span>
          </div>

          <div id="ronde-2-items" class="flex flex-col gap-gutter-sm">
            <!-- Rendered by script -->
          </div>
        </section>

      </div>

      <!-- Empty State (shown when bill has 0 items) -->
      <section id="empty-state" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center justify-center text-center gap-gutter-sm">
        <span class="w-12 h-12 rounded-full bg-surface-container-low text-on-surface-variant flex items-center justify-center">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">receipt_long</span>
        </span>
        <p class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Belum ada pesanan di bill ini.</p>
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Ketuk Tambah Pesanan untuk mulai mencatat item meja.</p>
      </section>

      <!-- Round Actions -->
      <div class="grid grid-cols-2 gap-gutter-sm">
        <button id="tambah-pesanan-btn" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs hover:bg-primary-container/90 active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
          <span data-design-text-token="label-lg">Tambah Pesanan</span>
        </button>
        <button id="simpan-ronde-btn" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">restaurant</span>
          <span data-design-text-token="label-lg">Simpan Ronde</span>
        </button>
      </div>

      <!-- Void Approval Helper Text -->
      <div class="rounded-card bg-error-container/60 border border-error/20 px-gutter-md py-gutter-sm flex items-center gap-gutter-sm">
        <span class="material-symbols-outlined text-title-md text-on-error-container shrink-0" aria-hidden="true">shield_lock</span>
        <p class="font-body text-body-md text-on-error-container" data-design-text-token="body-md">Void butuh persetujuan Manager atau Owner.</p>
      </div>

    </main>

    <!-- Sticky Bottom Bar -->
    <footer class="fixed bottom-0 left-0 right-0 z-20 max-w-md mx-auto bg-surface border-t border-outline-variant px-page-margin py-gutter-md shadow-lg flex items-center justify-between gap-gutter-md">
      <div class="flex flex-col">
        <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Total berjalan</span>
        <span id="total-berjalan" class="font-total text-total-md text-primary tabular-nums" data-design-text-token="total-md">Rp145.000</span>
      </div>
      <button type="button" class="min-h-touch-min px-gutter-xl rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shadow-sm active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span data-design-text-token="label-lg">Bayar</span>
      </button>
    </footer>

    <!-- Dialog 1: Bagi Rata -->
    <div id="dialog-bagi-rata" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/45 flex items-center justify-center p-page-margin">
      <section role="dialog" aria-modal="true" aria-labelledby="bagi-rata-title" class="w-full bg-surface rounded-sheet border border-outline-variant shadow-xl p-gutter-md flex flex-col gap-gutter-md">
        <header class="flex items-center justify-between gap-gutter-sm">
          <h2 id="bagi-rata-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Bagi Rata</h2>
          <button type="button" data-close-dialog="dialog-bagi-rata" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup dialog Bagi Rata">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <!-- People Stepper -->
        <div class="bg-surface-container-low rounded-card p-gutter-sm flex items-center justify-between gap-gutter-sm">
          <span class="font-title text-title-md text-on-surface pl-gutter-xs" data-design-text-token="title-md">Jumlah orang</span>
          <div class="flex items-center gap-gutter-sm">
            <button id="split-minus" type="button" class="min-w-touch-min min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Kurangi orang">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
            </button>
            <span id="split-people-label" class="font-title text-title-md text-on-surface tabular-nums min-w-[72px] text-center" data-design-text-token="title-md">3 orang</span>
            <button id="split-plus" type="button" class="min-w-touch-min min-h-touch-min rounded-full bg-primary-container text-on-primary-container inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Tambah orang">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
            </button>
          </div>
        </div>

        <!-- Split Rows -->
        <div id="split-rows" class="flex flex-col gap-gutter-xs">
          <div class="flex items-center justify-between py-gutter-xs border-b border-outline-variant/50">
            <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Bagian 1: Rp48.334</span>
            <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp48.334</span>
          </div>
          <div class="flex items-center justify-between py-gutter-xs border-b border-outline-variant/50">
            <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Bagian 2: Rp48.333</span>
            <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp48.333</span>
          </div>
          <div class="flex items-center justify-between py-gutter-xs">
            <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Bagian 3: Rp48.333</span>
            <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp48.333</span>
          </div>
        </div>

        <p class="font-body text-body-md text-on-surface-variant bg-surface-container-low rounded-DEFAULT p-gutter-sm text-pretty" data-design-text-token="body-md">Sisa pembulatan jatuh di bagian pertama. Setiap bagian dibayar terpisah di checkout.</p>

        <div class="grid grid-cols-2 gap-gutter-sm">
          <button type="button" data-close-dialog="dialog-bagi-rata" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Batal</span>
          </button>
          <button type="button" data-close-dialog="dialog-bagi-rata" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Lanjut Checkout</span>
          </button>
        </div>
      </section>
    </div>

    <!-- Dialog 2: Gabung Bill -->
    <div id="dialog-gabung-bill" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/45 flex items-center justify-center p-page-margin">
      <section role="dialog" aria-modal="true" aria-labelledby="gabung-bill-title" class="w-full bg-surface rounded-sheet border border-outline-variant shadow-xl p-gutter-md flex flex-col gap-gutter-md">
        <header class="flex items-center justify-between gap-gutter-sm">
          <h2 id="gabung-bill-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Gabung Bill</h2>
          <button type="button" data-close-dialog="dialog-gabung-bill" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup dialog Gabung Bill">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="py-gutter-lg px-gutter-md bg-surface-container-low rounded-card flex flex-col items-center text-center gap-gutter-sm">
          <span class="w-12 h-12 rounded-full bg-surface text-on-surface-variant flex items-center justify-center border border-outline-variant">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">call_merge</span>
          </span>
          <p class="font-body text-body-md text-on-surface text-pretty" data-design-text-token="body-md">Tidak ada bill lain yang terbuka di outlet ini.</p>
        </div>

        <button type="button" data-close-dialog="dialog-gabung-bill" class="w-full min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center">
          <span data-design-text-token="label-lg">Tutup</span>
        </button>
      </section>
    </div>

    <!-- Dialog 3: Pindah Meja -->
    <div id="dialog-pindah-meja" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/45 flex items-center justify-center p-page-margin">
      <section role="dialog" aria-modal="true" aria-labelledby="pindah-meja-title" class="w-full bg-surface rounded-sheet border border-outline-variant shadow-xl p-gutter-md flex flex-col gap-gutter-md">
        <header class="flex items-center justify-between gap-gutter-sm">
          <div class="flex flex-col">
            <h2 id="pindah-meja-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Pindah Meja</h2>
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pilih meja tujuan</span>
          </div>
          <button type="button" data-close-dialog="dialog-pindah-meja" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup dialog Pindah Meja">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="grid grid-cols-2 gap-gutter-sm items-stretch">
          <button type="button" data-close-dialog="dialog-pindah-meja" class="h-full min-h-touch-min bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col items-start gap-gutter-xs text-left hover:border-primary active:scale-95 transition-transform duration-state-change">
            <div class="w-full flex items-center justify-between">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Meja 2</span>
              <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">table_restaurant</span>
            </div>
            <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">Kosong</span>
          </button>

          <button type="button" data-close-dialog="dialog-pindah-meja" class="h-full min-h-touch-min bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col items-start gap-gutter-xs text-left hover:border-primary active:scale-95 transition-transform duration-state-change">
            <div class="w-full flex items-center justify-between">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Meja 5</span>
              <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">table_restaurant</span>
            </div>
            <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">Kosong</span>
          </button>

          <button type="button" data-close-dialog="dialog-pindah-meja" class="h-full min-h-touch-min bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col items-start gap-gutter-xs text-left hover:border-primary active:scale-95 transition-transform duration-state-change">
            <div class="w-full flex items-center justify-between">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Meja 6</span>
              <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">table_restaurant</span>
            </div>
            <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">Kosong</span>
          </button>

          <button type="button" data-close-dialog="dialog-pindah-meja" class="h-full min-h-touch-min bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col items-start gap-gutter-xs text-left hover:border-primary active:scale-95 transition-transform duration-state-change">
            <div class="w-full flex items-center justify-between">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Meja 8</span>
              <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">table_restaurant</span>
            </div>
            <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">Kosong</span>
          </button>
        </div>

        <button type="button" data-close-dialog="dialog-pindah-meja" class="w-full min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
          <span data-design-text-token="label-lg">Batal</span>
        </button>
      </section>
    </div>

  </div>

  <script>
    (function () {
      const ronde1Total = 102000;
      const ronde2Items = [
        { id: 'r2-1', name: 'Roti Bakar', price: 25000, qty: 1 },
        { id: 'r2-2', name: 'Es Kopi Susu', price: 18000, qty: 1 }
      ];

      function formatRp(num) {
        return 'Rp' + num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      const ronde2Container = document.getElementById('ronde-2-items');
      const ronde2SubtotalEl = document.getElementById('ronde-2-subtotal');
      const totalBerjalanEl = document.getElementById('total-berjalan');

      function getGrandTotal() {
        const r2 = ronde2Items.reduce((sum, item) => sum + item.price * item.qty, 0);
        return ronde1Total + r2;
      }

      function renderRonde2() {
        ronde2Container.innerHTML = '';
        let r2Subtotal = 0;

        ronde2Items.forEach((item, idx) => {
          const lineTotal = item.price * item.qty;
          r2Subtotal += lineTotal;

          const row = document.createElement('div');
          row.className = 'flex items-center justify-between gap-gutter-sm';
          row.innerHTML = `
            <div class="flex flex-col min-w-0">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${item.name}</span>
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">${item.qty} × ${formatRp(item.price)}</span>
            </div>
            <div class="flex items-center gap-gutter-xs shrink-0">
              <button
                type="button"
                data-step="minus"
                data-idx="${idx}"
                class="min-w-touch-min min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change"
                aria-label="Kurangi ${item.name}"
              >
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
              </button>
              <span class="font-money text-money-md text-on-surface tabular-nums w-6 text-center" data-design-text-token="money-md">${item.qty}</span>
              <button
                type="button"
                data-step="plus"
                data-idx="${idx}"
                class="min-w-touch-min min-h-touch-min rounded-full bg-primary-container text-on-primary-container inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change"
                aria-label="Tambah ${item.name}"
              >
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
              </button>
            </div>
          `;
          ronde2Container.appendChild(row);
        });

        ronde2SubtotalEl.textContent = formatRp(r2Subtotal);
        totalBerjalanEl.textContent = formatRp(ronde1Total + r2Subtotal);
        renderSplitRows();
      }

      ronde2Container.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-step]');
        if (!btn) return;
        const idx = Number(btn.getAttribute('data-idx'));
        const step = btn.getAttribute('data-step');
        if (step === 'plus') {
          ronde2Items[idx].qty += 1;
        } else if (step === 'minus' && ronde2Items[idx].qty > 0) {
          ronde2Items[idx].qty -= 1;
        }
        renderRonde2();
      });

      // Overflow menu toggle
      const overflowBtn = document.getElementById('overflow-btn');
      const overflowMenu = document.getElementById('overflow-menu');

      overflowBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        const isHidden = overflowMenu.classList.contains('hidden');
        overflowMenu.classList.toggle('hidden', !isHidden);
        overflowBtn.setAttribute('aria-expanded', isHidden ? 'true' : 'false');
      });

      document.addEventListener('click', () => {
        overflowMenu.classList.add('hidden');
        overflowBtn.setAttribute('aria-expanded', 'false');
      });

      // Dialog open/close
      function openDialog(id) {
        overflowMenu.classList.add('hidden');
        overflowBtn.setAttribute('aria-expanded', 'false');
        const el = document.getElementById(id);
        if (el) el.classList.remove('hidden');
      }

      document.querySelectorAll('[data-open-dialog]').forEach(btn => {
        btn.addEventListener('click', (e) => {
          e.stopPropagation();
          const target = btn.getAttribute('data-open-dialog');
          openDialog('dialog-' + target);
        });
      });

      document.querySelectorAll('[data-close-dialog]').forEach(btn => {
        btn.addEventListener('click', () => {
          const target = btn.getAttribute('data-close-dialog');
          const el = document.getElementById(target);
          if (el) el.classList.add('hidden');
        });
      });

      // Bagi Rata stepper
      let splitPeople = 3;
      const splitPeopleLabel = document.getElementById('split-people-label');
      const splitRows = document.getElementById('split-rows');

      function renderSplitRows() {
        const total = getGrandTotal();
        const base = Math.floor(total / splitPeople);
        const remainder = total - base * splitPeople;
        splitPeopleLabel.textContent = splitPeople + ' orang';
        splitRows.innerHTML = '';

        for (let i = 1; i <= splitPeople; i++) {
          const share = i === 1 ? base + remainder : base;
          const row = document.createElement('div');
          row.className = 'flex items-center justify-between py-gutter-xs' + (i < splitPeople ? ' border-b border-outline-variant/50' : '');
          row.innerHTML = `
            <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Bagian ${i}: ${formatRp(share)}</span>
            <span class="font-money text-money-md ${i === 1 ? 'text-primary' : 'text-on-surface'} tabular-nums" data-design-text-token="money-md">${formatRp(share)}</span>
          `;
          splitRows.appendChild(row);
        }
      }

      document.getElementById('split-minus').addEventListener('click', () => {
        if (splitPeople > 2) {
          splitPeople -= 1;
          renderSplitRows();
        }
      });

      document.getElementById('split-plus').addEventListener('click', () => {
        if (splitPeople < 10) {
          splitPeople += 1;
          renderSplitRows();
        }
      });

      // Locked item reduce button pulse feedback
      const lockedNote = document.getElementById('locked-item-note');
      document.querySelectorAll('[data-locked-reduce]').forEach(btn => {
        btn.addEventListener('click', () => {
          lockedNote.classList.add('ring-2', 'ring-secondary');
          setTimeout(() => lockedNote.classList.remove('ring-2', 'ring-secondary'), 400);
        });
      });

      renderRonde2();
    })();
  </script>


</body></html>
```

## Prompt 14 — Tambah Produk

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Tambah Produk — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-36" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Produk">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 id="page-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Tambah Produk</h1>
      </div>

      <!-- Toggle Tambah / Ubah Produk variant -->
      <button id="toggle-edit-mode" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-primary font-label text-label-md inline-flex items-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change shrink-0">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">edit</span>
        <span id="toggle-edit-label" data-design-text-token="label-md">Ubah Produk</span>
      </button>
    </header>

    <!-- Scrollable Form -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Segmented Control: Jenis produk -->
      <section class="flex flex-col gap-gutter-xs">
        <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Jenis produk</span>
        <div role="tablist" aria-label="Jenis produk" class="grid grid-cols-2 gap-gutter-xs p-gutter-xs rounded-full bg-surface-container border border-outline-variant">
          <button id="seg-ritel" role="tab" type="button" aria-selected="true" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">inventory_2</span>
            <span data-design-text-token="label-lg">Ritel</span>
          </button>
          <button id="seg-fnb" role="tab" type="button" aria-selected="false" class="min-h-touch-min px-gutter-md rounded-full text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">restaurant</span>
            <span data-design-text-token="label-lg">Menu F&amp;B</span>
          </button>
        </div>
      </section>

      <!-- Basic Details Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">
        <!-- Nama produk -->
        <div class="flex flex-col gap-gutter-xs">
          <label for="input-nama" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama produk</label>
          <input id="input-nama" type="text" value="Roti Bakar Cokelat" placeholder="Contoh: Roti Bakar Cokelat" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
          <p id="nama-error" class="hidden font-body text-body-md text-error flex items-center gap-gutter-xs" data-design-text-token="body-md">
            <span class="material-symbols-outlined text-title-md shrink-0" aria-hidden="true">error</span>
            <span>Nama produk wajib diisi minimal 2 karakter.</span>
          </p>
        </div>

        <!-- Kategori dropdown -->
        <div class="flex flex-col gap-gutter-xs">
          <label for="input-kategori" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Kategori</label>
          <select id="input-kategori" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
            <option value="Makanan" selected>Makanan</option>
            <option value="Minuman">Minuman</option>
            <option value="Jasa">Jasa</option>
            <option value="Lainnya">Lainnya</option>
          </select>
        </div>
      </section>

      <!-- Pricing & Margin Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">

        <!-- Menu F&B Info Card (hidden in Ritel mode) -->
        <div id="fnb-info-card" class="hidden rounded-card bg-tertiary-container text-on-tertiary-container p-gutter-md flex flex-col gap-gutter-sm">
          <div class="flex items-start gap-gutter-sm">
            <span class="material-symbols-outlined text-title-lg shrink-0" aria-hidden="true">calculate</span>
            <p class="font-body text-body-md text-on-tertiary-container text-pretty" data-design-text-token="body-md">Modal menu bisa dihitung otomatis dari resep, tenaga kerja, dan overhead.</p>
          </div>
          <div class="flex items-center justify-between gap-gutter-sm pt-gutter-xs border-t border-on-tertiary-container/15">
            <span class="font-label text-label-md text-on-tertiary-container tabular-nums" data-design-text-token="label-md">Modal per porsi (dari resep): Rp8.500</span>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface text-tertiary font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-lg">Atur resep &amp; HPP</span>
            </button>
          </div>
        </div>

        <!-- Cost Price Field -->
        <div class="flex flex-col gap-gutter-xs">
          <label id="label-modal" for="input-modal" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Harga beli / modal per pcs (Rp)</label>
          <input id="input-modal" type="number" inputmode="numeric" value="18000" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        </div>

        <!-- Selling Price Field -->
        <div class="flex flex-col gap-gutter-xs">
          <label for="input-jual" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Harga jual (Rp)</label>
          <input id="input-jual" type="number" inputmode="numeric" value="25000" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          <p id="jual-error" class="hidden font-body text-body-md text-error flex items-center gap-gutter-xs" data-design-text-token="body-md">
            <span class="material-symbols-outlined text-title-md shrink-0" aria-hidden="true">error</span>
            <span>Harga jual harus lebih besar dari Rp0.</span>
          </p>
        </div>

        <!-- Live Profit Chip -->
        <div id="profit-chip" class="rounded-DEFAULT bg-primary-container text-on-primary-container px-gutter-md py-gutter-sm flex items-center gap-gutter-sm">
          <span id="profit-icon" class="material-symbols-outlined text-title-md shrink-0" aria-hidden="true">trending_up</span>
          <span id="profit-text" class="font-label text-label-lg tabular-nums" data-design-text-token="label-lg">Untung Rp7.000 per pcs • margin 28%</span>
        </div>

        <!-- Quick Margin Chips -->
        <div class="flex flex-col gap-gutter-xs">
          <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Hitung harga jual dari untung:</span>
          <div class="grid grid-cols-4 gap-gutter-xs">
            <button type="button" data-margin="10" class="min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-lg">10%</span>
            </button>
            <button type="button" data-margin="20" class="min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-lg">20%</span>
            </button>
            <button type="button" data-margin="30" class="min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-lg">30%</span>
            </button>
            <button type="button" data-margin="40" class="min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-lg">40%</span>
            </button>
          </div>
        </div>
      </section>

      <!-- Stock Tracking Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">
        <div class="flex items-center justify-between gap-gutter-sm">
          <label for="switch-stok" class="font-title text-title-md text-on-surface cursor-pointer" data-design-text-token="title-md">Lacak stok produk ini</label>
          <button id="switch-stok" type="button" role="switch" aria-checked="true" class="min-w-touch-min min-h-touch-min inline-flex items-center justify-end" aria-label="Lacak stok produk ini">
            <span id="switch-track" class="w-12 h-7 rounded-full bg-primary p-1 flex items-center justify-end transition-colors duration-state-change">
              <span class="w-5 h-5 rounded-full bg-on-primary shadow-sm"></span>
            </span>
          </button>
        </div>

        <div id="stok-fields" class="grid grid-cols-2 gap-gutter-sm">
          <div class="flex flex-col gap-gutter-xs">
            <label for="input-stok-sekarang" class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Stok sekarang</label>
            <input id="input-stok-sekarang" type="number" inputmode="numeric" value="37" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
          <div class="flex flex-col gap-gutter-xs">
            <label for="input-stok-min" class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Stok minimum (peringatan)</label>
            <input id="input-stok-min" type="number" inputmode="numeric" value="10" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
        </div>
      </section>

      <!-- Collapsible Barcode & SKU -->
      <section class="bg-surface rounded-card border border-outline-variant shadow-sm overflow-hidden">
        <button id="barcode-toggle" type="button" aria-expanded="true" aria-controls="barcode-panel" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm text-left hover:bg-surface-container-low transition-colors duration-state-change">
          <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Barcode &amp; SKU</span>
          <span id="barcode-chevron" class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">expand_less</span>
        </button>

        <div id="barcode-panel" class="px-gutter-md pb-gutter-md pt-gutter-xs border-t border-outline-variant/60 flex flex-col gap-gutter-md">
          <div class="flex flex-col gap-gutter-xs">
            <label for="input-barcode" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Barcode (opsional)</label>
            <div class="flex items-center gap-gutter-sm">
              <input id="input-barcode" type="text" placeholder="8992761139012" class="flex-1 min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
              <button type="button" class="min-w-touch-min min-h-touch-min rounded-DEFAULT bg-surface-container-low border border-outline-variant text-primary inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Scan barcode">
                <span class="material-symbols-outlined text-title-lg" aria-hidden="true">qr_code_scanner</span>
              </button>
            </div>
          </div>

          <div class="flex flex-col gap-gutter-xs">
            <label for="input-sku" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">SKU (opsional)</label>
            <input id="input-sku" type="text" placeholder="RT-BKR-01" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
        </div>
      </section>

      <!-- State Preview Strip (Normal / Error Validasi / Loading) -->
      <section class="bg-surface-container-low rounded-card border border-outline-variant p-gutter-sm flex flex-col gap-gutter-xs">
        <span class="font-label text-label-md text-on-surface-variant px-gutter-xs" data-design-text-token="label-md">Pratinjau status formulir</span>
        <div class="grid grid-cols-3 gap-gutter-xs">
          <button type="button" data-preview-state="normal" class="min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center">
            <span data-design-text-token="label-md">Normal</span>
          </button>
          <button type="button" data-preview-state="error" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-error font-label text-label-md inline-flex items-center justify-center">
            <span data-design-text-token="label-md">Error validasi</span>
          </button>
          <button type="button" data-preview-state="loading" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center">
            <span data-design-text-token="label-md">Menyimpan</span>
          </button>
        </div>
      </section>

    </main>

    <!-- Sticky Bottom Save Bar -->
    <footer class="fixed bottom-0 left-0 right-0 z-20 max-w-md mx-auto bg-surface border-t border-outline-variant px-page-margin py-gutter-sm shadow-lg flex flex-col gap-gutter-xs">
      <button id="btn-simpan" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span id="simpan-spinner" class="hidden material-symbols-outlined text-title-md animate-spin" aria-hidden="true">progress_activity</span>
        <span id="simpan-label" data-design-text-token="label-lg">Simpan</span>
      </button>
      <button id="btn-simpan-resep" type="button" class="w-full min-h-touch-min px-gutter-md rounded-full text-primary font-label text-label-lg inline-flex items-center justify-center hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
        <span data-design-text-token="label-lg">Simpan &amp; atur resep</span>
      </button>
    </footer>

  </div>

  <script>
    (function () {
      let productType = 'ritel';
      let isEditMode = false;
      let trackStock = true;
      let barcodeOpen = true;

      const pageTitle = document.getElementById('page-title');
      const toggleEditBtn = document.getElementById('toggle-edit-mode');
      const toggleEditLabel = document.getElementById('toggle-edit-label');

      const segRitel = document.getElementById('seg-ritel');
      const segFnb = document.getElementById('seg-fnb');
      const fnbInfoCard = document.getElementById('fnb-info-card');
      const labelModal = document.getElementById('label-modal');

      const inputNama = document.getElementById('input-nama');
      const namaError = document.getElementById('nama-error');
      const inputModal = document.getElementById('input-modal');
      const inputJual = document.getElementById('input-jual');
      const jualError = document.getElementById('jual-error');

      const profitChip = document.getElementById('profit-chip');
      const profitIcon = document.getElementById('profit-icon');
      const profitText = document.getElementById('profit-text');

      const switchStok = document.getElementById('switch-stok');
      const switchTrack = document.getElementById('switch-track');
      const stokFields = document.getElementById('stok-fields');

      const barcodeToggle = document.getElementById('barcode-toggle');
      const barcodePanel = document.getElementById('barcode-panel');
      const barcodeChevron = document.getElementById('barcode-chevron');

      const btnSimpan = document.getElementById('btn-simpan');
      const simpanSpinner = document.getElementById('simpan-spinner');
      const simpanLabel = document.getElementById('simpan-label');

      function formatRp(num) {
        return 'Rp' + Math.abs(Math.round(num)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function updateProfitChip() {
        const modal = Number(inputModal.value) || 0;
        const jual = Number(inputJual.value) || 0;
        const diff = jual - modal;
        const unit = productType === 'fnb' ? 'porsi' : 'pcs';

        if (diff >= 0) {
          const margin = jual > 0 ? Math.round((diff / jual) * 100) : 0;
          profitChip.className = 'rounded-DEFAULT bg-primary-container text-on-primary-container px-gutter-md py-gutter-sm flex items-center gap-gutter-sm';
          profitIcon.textContent = 'trending_up';
          profitText.textContent = `Untung ${formatRp(diff)} per ${unit} • margin ${margin}%`;
        } else {
          profitChip.className = 'rounded-DEFAULT bg-error-container text-on-error-container px-gutter-md py-gutter-sm flex items-center gap-gutter-sm';
          profitIcon.textContent = 'trending_down';
          profitText.textContent = `Rugi ${formatRp(diff)} per ${unit}`;
        }
      }

      function setProductType(type) {
        productType = type;
        const isFnb = type === 'fnb';
        segRitel.setAttribute('aria-selected', isFnb ? 'false' : 'true');
        segFnb.setAttribute('aria-selected', isFnb ? 'true' : 'false');

        segRitel.className = !isFnb
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change';

        segFnb.className = isFnb
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change';

        fnbInfoCard.classList.toggle('hidden', !isFnb);
        labelModal.textContent = isFnb ? 'Modal per porsi (Rp)' : 'Harga beli / modal per pcs (Rp)';
        if (isFnb && inputModal.value === '18000') {
          inputModal.value = '8500';
        } else if (!isFnb && inputModal.value === '8500') {
          inputModal.value = '18000';
        }
        updateProfitChip();
      }

      segRitel.addEventListener('click', () => setProductType('ritel'));
      segFnb.addEventListener('click', () => setProductType('fnb'));

      toggleEditBtn.addEventListener('click', () => {
        isEditMode = !isEditMode;
        pageTitle.textContent = isEditMode ? 'Ubah Produk' : 'Tambah Produk';
        toggleEditLabel.textContent = isEditMode ? 'Tambah Produk' : 'Ubah Produk';
      });

      inputModal.addEventListener('input', updateProfitChip);
      inputJual.addEventListener('input', updateProfitChip);

      document.querySelectorAll('[data-margin]').forEach(btn => {
        btn.addEventListener('click', () => {
          const pct = Number(btn.getAttribute('data-margin'));
          const modal = Number(inputModal.value) || 0;
          const jual = Math.round(modal * (1 + pct / 100));
          inputJual.value = jual;
          updateProfitChip();
        });
      });

      switchStok.addEventListener('click', () => {
        trackStock = !trackStock;
        switchStok.setAttribute('aria-checked', trackStock ? 'true' : 'false');
        switchTrack.className = trackStock
          ? 'w-12 h-7 rounded-full bg-primary p-1 flex items-center justify-end transition-colors duration-state-change'
          : 'w-12 h-7 rounded-full bg-outline p-1 flex items-center justify-start transition-colors duration-state-change';
        stokFields.classList.toggle('hidden', !trackStock);
      });

      barcodeToggle.addEventListener('click', () => {
        barcodeOpen = !barcodeOpen;
        barcodeToggle.setAttribute('aria-expanded', barcodeOpen ? 'true' : 'false');
        barcodePanel.classList.toggle('hidden', !barcodeOpen);
        barcodeChevron.textContent = barcodeOpen ? 'expand_less' : 'expand_more';
      });

      function setFormState(state) {
        const isError = state === 'error';
        const isLoading = state === 'loading';

        namaError.classList.toggle('hidden', !isError);
        jualError.classList.toggle('hidden', !isError);

        inputNama.className = isError
          ? 'w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border-2 border-error text-on-surface font-body text-body-lg focus:border-error focus:ring-1 focus:ring-error'
          : 'w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary';

        inputJual.className = isError
          ? 'w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border-2 border-error text-on-surface font-money text-money-md tabular-nums focus:border-error focus:ring-1 focus:ring-error'
          : 'w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary';

        simpanSpinner.classList.toggle('hidden', !isLoading);
        simpanLabel.textContent = isLoading ? 'Menyimpan…' : 'Simpan';
        btnSimpan.disabled = isLoading;
        btnSimpan.className = isLoading
          ? 'w-full min-h-touch-min px-gutter-lg rounded-full bg-primary/80 text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm cursor-wait'
          : 'w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm active:scale-95 transition-transform duration-state-change';

        if (isError) {
          inputJual.value = '17000';
          updateProfitChip();
        } else if (state === 'normal') {
          if (inputJual.value === '17000') inputJual.value = '25000';
          updateProfitChip();
        }
      }

      document.querySelectorAll('[data-preview-state]').forEach(btn => {
        btn.addEventListener('click', () => {
          const st = btn.getAttribute('data-preview-state');
          setFormState(st);
          document.querySelectorAll('[data-preview-state]').forEach(b => {
            const active = b === btn;
            b.className = active
              ? 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center'
              : 'min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center';
          });
        });
      });

      btnSimpan.addEventListener('click', () => {
        if (!inputNama.value.trim() || Number(inputJual.value) <= 0) {
          setFormState('error');
          return;
        }
        setFormState('loading');
        setTimeout(() => setFormState('normal'), 1200);
      });

      updateProfitChip();
    })();
  </script>


</body></html>
```

## Prompt 15 — Scan barcode

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Scan barcode — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
    @keyframes scanSweep {
      0% { transform: translateY(16px); }
      50% { transform: translateY(224px); }
      100% { transform: translateY(16px); }
    }
    .scan-line-anim {
      animation: scanSweep 2.4s ease-in-out infinite;
    }
  </style>
</head>
<body class="bg-inverse-surface text-inverse-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-inverse-surface flex flex-col relative justify-between overflow-hidden" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="relative z-20 bg-inverse-surface/90 px-page-margin pt-gutter-sm pb-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline/30">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-inverse-on-surface hover:bg-surface/10 inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kasir">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-inverse-on-surface" data-design-text-token="title-lg">Scan barcode</h1>
      </div>

      <!-- Torch Toggle Button -->
      <button id="torch-btn" type="button" aria-pressed="false" class="min-w-touch-min min-h-touch-min rounded-full bg-surface/15 text-inverse-on-surface hover:bg-surface/25 inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Nyalakan lampu senter">
        <span id="torch-icon" class="material-symbols-outlined text-title-lg" aria-hidden="true">flashlight_off</span>
      </button>
    </header>

    <!-- Main Camera Viewfinder Area -->
    <main class="flex-1 flex flex-col items-center justify-center px-page-margin py-gutter-md gap-gutter-md relative">

      <!-- Viewfinder State (Active Camera) -->
      <div id="viewfinder-active" class="w-full flex flex-col items-center gap-gutter-md">
        <!-- Rounded Square Scan Frame with Green Corner Brackets & Animated Scan Line -->
        <div class="relative w-64 h-64 rounded-sheet bg-on-surface/40 border border-outline/40 flex items-center justify-center overflow-hidden">
          <!-- Subtle simulated barcode target inside frame -->
          <div class="flex flex-col items-center gap-gutter-xs opacity-60" aria-hidden="true">
            <svg width="136" height="56" viewBox="0 0 136 56" fill="none" xmlns="http://www.w3.org/2000/svg">
              <rect x="4" y="4" width="4" height="44" fill="#EEF2EC"></rect>
              <rect x="12" y="4" width="2" height="44" fill="#EEF2EC"></rect>
              <rect x="18" y="4" width="6" height="44" fill="#EEF2EC"></rect>
              <rect x="28" y="4" width="2" height="44" fill="#EEF2EC"></rect>
              <rect x="34" y="4" width="4" height="44" fill="#EEF2EC"></rect>
              <rect x="44" y="4" width="6" height="44" fill="#EEF2EC"></rect>
              <rect x="54" y="4" width="2" height="44" fill="#EEF2EC"></rect>
              <rect x="60" y="4" width="4" height="44" fill="#EEF2EC"></rect>
              <rect x="68" y="4" width="2" height="44" fill="#EEF2EC"></rect>
              <rect x="76" y="4" width="6" height="44" fill="#EEF2EC"></rect>
              <rect x="86" y="4" width="4" height="44" fill="#EEF2EC"></rect>
              <rect x="94" y="4" width="2" height="44" fill="#EEF2EC"></rect>
              <rect x="102" y="4" width="4" height="44" fill="#EEF2EC"></rect>
              <rect x="110" y="4" width="6" height="44" fill="#EEF2EC"></rect>
              <rect x="120" y="4" width="2" height="44" fill="#EEF2EC"></rect>
              <rect x="128" y="4" width="4" height="44" fill="#EEF2EC"></rect>
            </svg>
            <span class="font-label text-label-md text-inverse-on-surface tabular-nums" data-design-text-token="label-md">8992761139012</span>
          </div>

          <!-- Green Corner Brackets -->
          <span class="absolute top-0 left-0 w-9 h-9 border-t-4 border-l-4 border-primary-container rounded-tl-sheet pointer-events-none" aria-hidden="true"></span>
          <span class="absolute top-0 right-0 w-9 h-9 border-t-4 border-r-4 border-primary-container rounded-tr-sheet pointer-events-none" aria-hidden="true"></span>
          <span class="absolute bottom-0 left-0 w-9 h-9 border-b-4 border-l-4 border-primary-container rounded-bl-sheet pointer-events-none" aria-hidden="true"></span>
          <span class="absolute bottom-0 right-0 w-9 h-9 border-b-4 border-r-4 border-primary-container rounded-br-sheet pointer-events-none" aria-hidden="true"></span>

          <!-- Thin Animated Scan Line -->
          <div class="scan-line-anim absolute top-0 left-4 right-4 h-0.5 bg-primary-container shadow-sm pointer-events-none" aria-hidden="true"></div>
        </div>

        <p class="font-body text-body-md text-inverse-on-surface text-center" data-design-text-token="body-md">Arahkan kamera ke barcode produk</p>

        <!-- Success Toast -->
        <div id="success-toast" class="w-full bg-primary-container text-on-primary-container rounded-card p-gutter-sm shadow-lg flex items-center justify-between gap-gutter-sm">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <span class="material-symbols-outlined text-title-lg text-on-primary-container shrink-0" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">check_circle</span>
            <span class="font-label text-label-lg text-on-primary-container text-pretty" data-design-text-token="label-lg">Es Kopi Susu ditambahkan ke keranjang.</span>
          </div>
          <button id="toast-tambah-btn" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg shrink-0 active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="label-lg">Tambah</span>
          </button>
        </div>
      </div>

      <!-- Camera Permission Request State -->
      <section id="permission-request" class="hidden w-full bg-surface text-on-surface rounded-sheet p-gutter-lg shadow-xl flex flex-col items-center text-center gap-gutter-md">
        <span class="w-14 h-14 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
          <span class="material-symbols-outlined text-headline-sm" aria-hidden="true">photo_camera</span>
        </span>
        <div class="flex flex-col gap-gutter-xs">
          <h2 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Izin Kamera Diperlukan</h2>
          <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Kamera dipakai untuk scan barcode produk. Izin ini hanya dipakai saat scan.</p>
        </div>
        <button id="allow-camera-btn" type="button" class="w-full min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change">
          <span data-design-text-token="label-lg">Izinkan kamera untuk scan barcode.</span>
        </button>
      </section>

      <!-- Camera Permission Denied State -->
      <section id="permission-denied" class="hidden w-full bg-surface text-on-surface rounded-sheet p-gutter-lg shadow-xl flex flex-col items-center text-center gap-gutter-md">
        <span class="w-14 h-14 rounded-full bg-error-container text-on-error-container flex items-center justify-center">
          <span class="material-symbols-outlined text-headline-sm" aria-hidden="true">no_photography</span>
        </span>
        <div class="flex flex-col gap-gutter-xs">
          <h2 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Akses Kamera Ditolak</h2>
          <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Izin kamera ditolak. Anda masih bisa mengetik barcode secara manual.</p>
        </div>
        <button type="button" class="w-full min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change">
          <span data-design-text-token="label-lg">Buka Pengaturan HP</span>
        </button>
      </section>

      <!-- State Switcher Pills (for testing scanner states) -->
      <div class="w-full flex flex-wrap items-center justify-center gap-gutter-xs pt-gutter-xs">
        <button type="button" data-scan-state="active" class="min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center">
          <span data-design-text-token="label-md">Scan aktif</span>
        </button>
        <button type="button" data-scan-state="unknown" class="min-h-touch-min px-gutter-sm rounded-full bg-surface text-on-surface font-label text-label-md inline-flex items-center justify-center">
          <span data-design-text-token="label-md">Barcode baru</span>
        </button>
        <button type="button" data-scan-state="ask-perm" class="min-h-touch-min px-gutter-sm rounded-full bg-surface text-on-surface font-label text-label-md inline-flex items-center justify-center">
          <span data-design-text-token="label-md">Izin kamera</span>
        </button>
        <button type="button" data-scan-state="denied-perm" class="min-h-touch-min px-gutter-sm rounded-full bg-surface text-on-surface font-label text-label-md inline-flex items-center justify-center">
          <span data-design-text-token="label-md">Izin ditolak</span>
        </button>
      </div>

    </main>

    <!-- Bottom Panel -->
    <footer class="relative z-20 bg-surface text-on-surface rounded-t-sheet border-t border-outline-variant px-page-margin py-gutter-md shadow-lg flex flex-col items-center">
      <button id="open-manual-btn" type="button" class="w-full min-h-touch-min px-gutter-md rounded-full text-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">keyboard</span>
        <span data-design-text-token="label-lg">Masukkan barcode manual</span>
      </button>
    </footer>

    <!-- Dialog 1: Unknown Barcode -->
    <div id="dialog-unknown" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/65 flex items-center justify-center p-page-margin">
      <section role="dialog" aria-modal="true" aria-labelledby="unknown-title" class="w-full bg-surface text-on-surface rounded-sheet border border-outline-variant shadow-xl p-gutter-md flex flex-col gap-gutter-md">
        <div class="flex items-start gap-gutter-sm">
          <span class="w-10 h-10 rounded-full bg-secondary-container text-on-secondary-container flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">qr_code_2</span>
          </span>
          <div class="flex flex-col gap-gutter-xs">
            <h2 id="unknown-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Barcode tidak dikenal</h2>
            <p class="font-body text-body-md text-on-surface-variant text-pretty tabular-nums" data-design-text-token="body-md">Barcode 8991234567890 belum terdaftar sebagai produk.</p>
          </div>
        </div>
        <div class="flex flex-col gap-gutter-sm">
          <button type="button" data-close-dialog="dialog-unknown" class="w-full min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Tambah sebagai produk baru</span>
          </button>
          <button type="button" data-close-dialog="dialog-unknown" class="w-full min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Tutup</span>
          </button>
        </div>
      </section>
    </div>

    <!-- Dialog 2: Manual Barcode Entry -->
    <div id="dialog-manual" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/65 flex items-center justify-center p-page-margin">
      <section role="dialog" aria-modal="true" aria-labelledby="manual-title" class="w-full bg-surface text-on-surface rounded-sheet border border-outline-variant shadow-xl p-gutter-md flex flex-col gap-gutter-md">
        <header class="flex items-center justify-between gap-gutter-sm">
          <h2 id="manual-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Masukkan barcode manual</h2>
          <button type="button" data-close-dialog="dialog-manual" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup dialog barcode manual">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="flex flex-col gap-gutter-xs">
          <label for="manual-barcode-input" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Barcode</label>
          <input id="manual-barcode-input" type="text" inputmode="numeric" placeholder="Contoh: 8991234567890" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        </div>

        <div class="grid grid-cols-2 gap-gutter-sm">
          <button type="button" data-close-dialog="dialog-manual" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Batal</span>
          </button>
          <button id="manual-submit-btn" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Cari Produk</span>
          </button>
        </div>
      </section>
    </div>

  </div>

  <script>
    (function () {
      let torchOn = false;
      const torchBtn = document.getElementById('torch-btn');
      const torchIcon = document.getElementById('torch-icon');

      torchBtn.addEventListener('click', () => {
        torchOn = !torchOn;
        torchBtn.setAttribute('aria-pressed', torchOn ? 'true' : 'false');
        torchIcon.textContent = torchOn ? 'flashlight_on' : 'flashlight_off';
        torchBtn.className = torchOn
          ? 'min-w-touch-min min-h-touch-min rounded-full bg-primary-container text-on-primary-container inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change'
          : 'min-w-touch-min min-h-touch-min rounded-full bg-surface/15 text-inverse-on-surface hover:bg-surface/25 inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change';
      });

      const viewfinderActive = document.getElementById('viewfinder-active');
      const permRequest = document.getElementById('permission-request');
      const permDenied = document.getElementById('permission-denied');
      const dialogUnknown = document.getElementById('dialog-unknown');
      const dialogManual = document.getElementById('dialog-manual');

      function setScannerState(state) {
        viewfinderActive.classList.toggle('hidden', state === 'ask-perm' || state === 'denied-perm');
        permRequest.classList.toggle('hidden', state !== 'ask-perm');
        permDenied.classList.toggle('hidden', state !== 'denied-perm');
        dialogUnknown.classList.toggle('hidden', state !== 'unknown');

        document.querySelectorAll('[data-scan-state]').forEach(b => {
          const active = b.getAttribute('data-scan-state') === state;
          b.className = active
            ? 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center'
            : 'min-h-touch-min px-gutter-sm rounded-full bg-surface text-on-surface font-label text-label-md inline-flex items-center justify-center';
        });
      }

      document.querySelectorAll('[data-scan-state]').forEach(btn => {
        btn.addEventListener('click', () => {
          setScannerState(btn.getAttribute('data-scan-state'));
        });
      });

      document.getElementById('allow-camera-btn').addEventListener('click', () => {
        setScannerState('active');
      });

      document.getElementById('open-manual-btn').addEventListener('click', () => {
        dialogManual.classList.remove('hidden');
      });

      document.getElementById('manual-submit-btn').addEventListener('click', () => {
        dialogManual.classList.add('hidden');
        setScannerState('unknown');
      });

      document.querySelectorAll('[data-close-dialog]').forEach(btn => {
        btn.addEventListener('click', () => {
          const id = btn.getAttribute('data-close-dialog');
          const el = document.getElementById(id);
          if (el) el.classList.add('hidden');
          if (id === 'dialog-unknown') setScannerState('active');
        });
      });

      let qty = 1;
      document.getElementById('toast-tambah-btn').addEventListener('click', () => {
        qty += 1;
        document.querySelector('#success-toast span.font-label.text-label-lg').textContent =
          `Es Kopi Susu (${qty}×) ditambahkan ke keranjang.`;
      });
    })();
  </script>


</body></html>
```

## Prompt 16 — Pilih / tambah pelanggan

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Pilih / tambah pelanggan — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative overflow-hidden" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Underlying Cart Screen (Dimmed behind sheet) -->
    <div aria-hidden="true" class="flex-1 flex flex-col px-page-margin pt-gutter-md gap-gutter-md opacity-40 pointer-events-none select-none">
      <header class="flex items-center justify-between">
        <div class="flex items-center gap-gutter-sm">
          <span class="material-symbols-outlined text-title-lg text-on-surface">arrow_back</span>
          <span class="font-title text-title-lg text-on-surface">Keranjang</span>
        </div>
        <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md">3 item</span>
      </header>

      <div class="bg-surface rounded-card border border-outline-variant p-gutter-md flex flex-col gap-gutter-sm">
        <div class="flex items-center justify-between">
          <span class="font-title text-title-md text-on-surface">Roti Bakar</span>
          <span class="font-money text-money-md text-on-surface tabular-nums">Rp25.000</span>
        </div>
        <div class="flex items-center justify-between">
          <span class="font-title text-title-md text-on-surface">Es Teh Manis</span>
          <span class="font-money text-money-md text-on-surface tabular-nums">Rp6.000</span>
        </div>
        <div class="flex items-center justify-between">
          <span class="font-title text-title-md text-on-surface">Potong Rambut</span>
          <span class="font-money text-money-md text-on-surface tabular-nums">Rp12.000</span>
        </div>
      </div>

      <div class="bg-surface rounded-card border border-outline-variant p-gutter-md flex items-center justify-between">
        <span class="font-title text-title-md text-on-surface">Total</span>
        <span class="font-total text-total-md text-primary tabular-nums">Rp47.300</span>
      </div>
    </div>

    <!-- Scrim + Bottom Sheet Overlay -->
    <div class="fixed inset-0 z-30 max-w-md mx-auto bg-inverse-surface/45 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="sheet-title" class="bg-surface rounded-t-sheet border-t border-outline-variant shadow-xl flex flex-col max-h-[751px] overflow-hidden" data-stitch-vh="max-h-[751px]===max-h-[85vh]">
        <!-- Drag Handle -->
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center shrink-0">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <!-- Sheet Header -->
        <header class="px-page-margin pb-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline-variant/60 shrink-0">
          <h1 id="sheet-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Pilih / tambah pelanggan</h1>
          <button type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <!-- Sheet Body -->
        <div class="px-page-margin py-gutter-md flex flex-col gap-gutter-md overflow-y-auto">

          <!-- Search Field -->
          <div class="relative">
            <span class="material-symbols-outlined text-title-md text-on-surface-variant absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" aria-hidden="true">search</span>
            <input id="customer-search" type="search" placeholder="Cari nama atau nomor HP" aria-label="Cari nama atau nomor HP" class="w-full min-h-touch-min pl-10 pr-gutter-md rounded-full bg-surface-container-low border border-outline-variant text-on-surface font-body text-body-md focus:border-primary focus:ring-1 focus:ring-primary">
          </div>

          <!-- Customer List -->
          <div id="customer-list" class="flex flex-col divide-y divide-outline-variant/50">
            <!-- Rendered by script -->
          </div>

          <!-- Empty State -->
          <div id="customer-empty" class="hidden py-gutter-lg px-gutter-md bg-surface-container-low rounded-card flex flex-col items-center text-center gap-gutter-xs">
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">person_search</span>
            <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pelanggan tidak ditemukan.</p>
          </div>

          <!-- Add New Customer Trigger Button -->
          <button id="toggle-add-btn" type="button" class="w-full min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
            <span data-design-text-token="label-lg">+ Tambah pelanggan baru</span>
          </button>

          <!-- Inline Add Customer Form -->
          <form id="inline-add-form" class="hidden bg-surface-container-low rounded-card border border-outline-variant p-gutter-md flex flex-col gap-gutter-md">
            <div class="flex items-center justify-between gap-gutter-sm">
              <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Pelanggan baru</h2>
              <button id="cancel-add-btn" type="button" class="min-h-touch-min px-gutter-sm text-on-surface-variant font-label text-label-md">
                <span data-design-text-token="label-md">Batal</span>
              </button>
            </div>

            <div class="flex flex-col gap-gutter-xs">
              <label for="new-customer-name" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama pelanggan</label>
              <input id="new-customer-name" type="text" placeholder="Contoh: Rina Marlina" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
            </div>

            <div class="flex flex-col gap-gutter-xs">
              <label for="new-customer-phone" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nomor HP (opsional)</label>
              <input id="new-customer-phone" type="tel" inputmode="tel" placeholder="0812-xxxx-xxxx" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
              <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Isi nomor HP agar bisa ditagih lewat WhatsApp.</p>
            </div>

            <button id="save-select-btn" type="submit" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
              <span data-design-text-token="label-lg">Simpan &amp; pilih</span>
            </button>
          </form>

        </div>
      </section>
    </div>

  </div>

  <script>
    (function () {
      const customers = [
        { initials: 'BW', name: 'Budi Wijaya', phone: '0812-3456-7890', points: '120 poin', selected: true },
        { initials: 'SR', name: 'Sari Rahmawati', phone: '0813-9876-5432', points: '85 poin', selected: false },
        { initials: 'DH', name: 'Dedi Hartono', phone: '0857-2211-3344', points: '40 poin', selected: false },
        { initials: 'AN', name: 'Anisa Putri', phone: '0819-4455-6677', points: '210 poin', selected: false }
      ];

      const listEl = document.getElementById('customer-list');
      const emptyEl = document.getElementById('customer-empty');
      const searchInput = document.getElementById('customer-search');
      const toggleAddBtn = document.getElementById('toggle-add-btn');
      const inlineForm = document.getElementById('inline-add-form');
      const cancelAddBtn = document.getElementById('cancel-add-btn');
      const nameInput = document.getElementById('new-customer-name');
      const phoneInput = document.getElementById('new-customer-phone');

      function renderList(query) {
        const q = (query || '').trim().toLowerCase();
        const filtered = customers.filter(c =>
          c.name.toLowerCase().includes(q) || c.phone.toLowerCase().includes(q)
        );

        listEl.innerHTML = '';
        emptyEl.classList.toggle('hidden', filtered.length > 0);

        filtered.forEach((c) => {
          const row = document.createElement('button');
          row.type = 'button';
          row.className = 'w-full min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm text-left hover:bg-surface-container-low px-gutter-xs rounded-DEFAULT transition-colors duration-state-change';

          row.innerHTML = `
            <div class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-10 h-10 rounded-full bg-primary-container text-on-primary-container font-title text-title-md flex items-center justify-center shrink-0" data-design-text-token="title-md">${c.initials}</span>
              <div class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${c.name}</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">${c.phone}</span>
              </div>
            </div>
            <span class="px-gutter-sm py-0.5 rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md shrink-0 tabular-nums" data-design-text-token="label-md">${c.points}</span>
          `;

          row.addEventListener('click', () => {
            customers.forEach(item => { item.selected = (item === c); });
            renderList(searchInput.value);
          });
          listEl.appendChild(row);
        });
      }

      searchInput.addEventListener('input', () => {
        renderList(searchInput.value);
      });

      toggleAddBtn.addEventListener('click', () => {
        inlineForm.classList.remove('hidden');
        toggleAddBtn.classList.add('hidden');
        nameInput.focus();
      });

      cancelAddBtn.addEventListener('click', () => {
        inlineForm.classList.add('hidden');
        toggleAddBtn.classList.remove('hidden');
      });

      inlineForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const name = nameInput.value.trim();
        if (!name) return;
        const phone = phoneInput.value.trim() || 'Tanpa nomor HP';
        const parts = name.split(/\s+/);
        const initials = (parts[0][0] + (parts[1] ? parts[1][0] : '')).toUpperCase();
        customers.unshift({ initials, name, phone, points: '0 poin', selected: true });
        nameInput.value = '';
        phoneInput.value = '';
        inlineForm.classList.add('hidden');
        toggleAddBtn.classList.remove('hidden');
        renderList(searchInput.value);
      });

      renderList('');
    })();
  </script>


</body></html>
```

## Prompt 17 — Varian Es Kopi Susu

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Varian Es Kopi Susu — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative overflow-hidden" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Underlying Kasir Screen (Dimmed behind sheet) -->
    <div aria-hidden="true" class="flex-1 flex flex-col px-page-margin pt-gutter-md gap-gutter-md opacity-40 pointer-events-none select-none">
      <header class="flex items-center justify-between">
        <div class="flex flex-col">
          <span class="font-title text-title-lg text-on-surface">aldi store</span>
          <span class="font-body text-body-md text-on-surface-variant">Shift Pagi • Kasir</span>
        </div>
        <span class="px-gutter-md py-gutter-xs rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface">Scan</span>
      </header>
      <div class="h-12 rounded-full bg-surface border border-outline-variant px-gutter-md flex items-center text-on-surface-variant font-body text-body-md">
        Cari nama, SKU, atau barcode
      </div>
      <div class="grid grid-cols-3 gap-gutter-sm">
        <div class="h-32 rounded-card bg-surface border border-outline-variant p-gutter-sm"></div>
        <div class="h-32 rounded-card bg-surface border border-outline-variant p-gutter-sm"></div>
        <div class="h-32 rounded-card bg-surface border border-outline-variant p-gutter-sm"></div>
      </div>
    </div>

    <!-- Scrim + Bottom Sheet Overlay -->
    <div class="fixed inset-0 z-30 max-w-md mx-auto bg-inverse-surface/45 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="product-sheet-title" class="bg-surface rounded-t-sheet border-t border-outline-variant shadow-xl flex flex-col max-h-[777px] overflow-hidden" data-stitch-vh="max-h-[777px]===max-h-[88vh]">
        <!-- Drag Handle -->
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center shrink-0">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <!-- Product Header -->
        <header class="px-page-margin pb-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline-variant/60 shrink-0">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <img src="https://lh3.googleusercontent.com/aida/ALJJyrD0aXYRTQNE7mwjVt4410ue8zAuZC7O5YEM6AGoeYJ5---QPqHEkhuIpPy6DHIuHkCfvU37b-XxCJtSnjvWmQsl3Uhd9eqX7_pAa72JmRT0pv56XhaBP6SPdY2o1JGeC4WhmLkpEwpLzRrrs3EEePdSdz25LzcLf-AZmyvEmbcMWd17pTa-XwU4RC0vDmNex1xBbVXEn7TP1seouWd5T-vcUOSLKxOE3fo4b8zV3q6dHH3zMnBs" alt="Es Kopi Susu" class="w-12 h-12 rounded-card object-cover border border-outline-variant shrink-0" data-stitch-original-src="5a57c2b99a32bd9a===../../images/es_kopi_susu.jpg">
            <div class="flex flex-col min-w-0">
              <h1 id="product-sheet-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Es Kopi Susu</h1>
              <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp18.000</span>
            </div>
          </div>
          <button type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center shrink-0" aria-label="Tutup pilihan varian">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <!-- Scrollable Modifier Groups -->
        <div class="px-page-margin py-gutter-md flex flex-col gap-gutter-lg overflow-y-auto">

          <!-- Validation Error Banner (shown when required group is empty) -->
          <div id="validation-banner" class="hidden rounded-card bg-error-container text-on-error-container px-gutter-md py-gutter-sm flex items-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-md shrink-0" aria-hidden="true">error</span>
            <p class="font-label text-label-lg text-on-error-container" data-design-text-token="label-lg">Lengkapi pilihan bertanda *.</p>
          </div>

          <!-- Group 1: Ukuran * (Single Choice, Required) -->
          <fieldset class="flex flex-col gap-gutter-xs">
            <div class="flex items-center justify-between gap-gutter-sm">
              <legend class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Ukuran *</legend>
              <button id="reset-ukuran-btn" type="button" class="min-h-touch-min px-gutter-sm font-label text-label-md text-on-surface-variant hover:text-primary">
                <span data-design-text-token="label-md">Kosongkan</span>
              </button>
            </div>

            <div class="flex flex-col divide-y divide-outline-variant/50 bg-surface rounded-card border border-outline-variant px-gutter-md">
              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="radio" name="ukuran" value="0" checked class="w-5 h-5 text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Reguler</span>
                </span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">+Rp0</span>
              </label>

              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="radio" name="ukuran" value="3000" class="w-5 h-5 text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Large</span>
                </span>
                <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">+Rp3.000</span>
              </label>
            </div>
          </fieldset>

          <!-- Group 2: Gula (Single Choice) -->
          <fieldset class="flex flex-col gap-gutter-xs">
            <legend class="font-title text-title-md text-on-surface pb-gutter-xs" data-design-text-token="title-md">Gula</legend>
            <div class="flex flex-col divide-y divide-outline-variant/50 bg-surface rounded-card border border-outline-variant px-gutter-md">
              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="radio" name="gula" value="Normal" checked class="w-5 h-5 text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Normal</span>
                </span>
              </label>
              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="radio" name="gula" value="Sedikit Gula" class="w-5 h-5 text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Sedikit Gula</span>
                </span>
              </label>
              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="radio" name="gula" value="Tanpa Gula" class="w-5 h-5 text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Tanpa Gula</span>
                </span>
              </label>
            </div>
          </fieldset>

          <!-- Group 3: Topping (maks 2) (Multi Choice, Checkboxes with +Rp3.000) -->
          <fieldset class="flex flex-col gap-gutter-xs">
            <legend class="font-title text-title-md text-on-surface pb-gutter-xs" data-design-text-token="title-md">Topping (maks 2)</legend>
            <div class="flex flex-col divide-y divide-outline-variant/50 bg-surface rounded-card border border-outline-variant px-gutter-md">
              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="checkbox" name="topping" value="3000" checked class="w-5 h-5 rounded-sm text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Cincau</span>
                </span>
                <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">+Rp3.000</span>
              </label>

              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="checkbox" name="topping" value="3000" class="w-5 h-5 rounded-sm text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Espresso Shot</span>
                </span>
                <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">+Rp3.000</span>
              </label>

              <label class="min-h-touch-min py-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer">
                <span class="flex items-center gap-gutter-sm">
                  <input type="checkbox" name="topping" value="3000" class="w-5 h-5 rounded-sm text-primary border-outline focus:ring-primary">
                  <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Krim Keju</span>
                </span>
                <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">+Rp3.000</span>
              </label>
            </div>
          </fieldset>

        </div>

        <!-- Sticky Bottom Bar: Quantity Stepper + Add Button -->
        <footer class="bg-surface border-t border-outline-variant px-page-margin py-gutter-md shadow-lg flex items-center justify-between gap-gutter-sm shrink-0">
          <!-- Quantity Stepper -->
          <div class="flex items-center gap-gutter-xs shrink-0">
            <button id="qty-minus" type="button" class="min-w-touch-min min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Kurangi jumlah">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
            </button>
            <span id="qty-value" class="font-money text-money-md text-on-surface tabular-nums w-6 text-center" data-design-text-token="money-md">1</span>
            <button id="qty-plus" type="button" class="min-w-touch-min min-h-touch-min rounded-full bg-primary-container text-on-primary-container inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Tambah jumlah">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
            </button>
          </div>

          <!-- Sticky Add Button -->
          <button id="add-to-cart-btn" type="button" class="flex-1 min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm active:scale-95 transition-transform duration-state-change tabular-nums" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
            <span id="add-btn-label" data-design-text-token="label-lg">Tambah • Rp21.000</span>
          </button>
        </footer>

      </section>
    </div>

  </div>

  <script>
    (function () {
      const basePrice = 18000;
      let qty = 1;

      const qtyValueEl = document.getElementById('qty-value');
      const addBtn = document.getElementById('add-to-cart-btn');
      const addBtnLabel = document.getElementById('add-btn-label');
      const validationBanner = document.getElementById('validation-banner');
      const toppingInputs = Array.from(document.querySelectorAll('input[name="topping"]'));
      const ukuranInputs = Array.from(document.querySelectorAll('input[name="ukuran"]'));

      function formatRp(num) {
        return 'Rp' + num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function updateTotal() {
        const selectedUkuran = document.querySelector('input[name="ukuran"]:checked');
        const ukuranAddon = selectedUkuran ? Number(selectedUkuran.value) : 0;
        const toppingAddon = toppingInputs
          .filter(cb => cb.checked)
          .reduce((sum, cb) => sum + Number(cb.value), 0);

        const unitTotal = basePrice + ukuranAddon + toppingAddon;
        const grandTotal = unitTotal * qty;
        addBtnLabel.textContent = 'Tambah • ' + formatRp(grandTotal);

        if (selectedUkuran) {
          validationBanner.classList.add('hidden');
        }
      }

      ukuranInputs.forEach(radio => {
        radio.addEventListener('change', updateTotal);
      });

      toppingInputs.forEach(cb => {
        cb.addEventListener('change', () => {
          const checkedCount = toppingInputs.filter(item => item.checked).length;
          if (checkedCount > 2) {
            cb.checked = false;
          }
          updateTotal();
        });
      });

      document.getElementById('qty-minus').addEventListener('click', () => {
        if (qty > 1) {
          qty -= 1;
          qtyValueEl.textContent = qty;
          updateTotal();
        }
      });

      document.getElementById('qty-plus').addEventListener('click', () => {
        qty += 1;
        qtyValueEl.textContent = qty;
        updateTotal();
      });

      document.getElementById('reset-ukuran-btn').addEventListener('click', () => {
        ukuranInputs.forEach(r => { r.checked = false; });
        updateTotal();
      });

      addBtn.addEventListener('click', () => {
        const selectedUkuran = document.querySelector('input[name="ukuran"]:checked');
        if (!selectedUkuran) {
          validationBanner.classList.remove('hidden');
          return;
        }
        validationBanner.classList.add('hidden');
      });

      updateTotal();
    })();
  </script>


</body></html>
```

## Prompt 18 — Item cepat

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Item cepat — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative overflow-hidden" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Underlying Kasir Screen (Dimmed behind sheet) -->
    <div aria-hidden="true" class="flex-1 flex flex-col px-page-margin pt-gutter-md gap-gutter-md opacity-40 pointer-events-none select-none">
      <header class="flex items-center justify-between">
        <div class="flex flex-col">
          <span class="font-title text-title-lg text-on-surface">aldi store</span>
          <span class="font-body text-body-md text-on-surface-variant">Shift Pagi • Kasir</span>
        </div>
        <span class="px-gutter-md py-gutter-xs rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface">Scan</span>
      </header>

      <div class="flex items-center gap-gutter-sm">
        <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md">+ Item Cepat</span>
        <span class="px-gutter-md py-gutter-xs rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface">Favorit</span>
        <span class="px-gutter-md py-gutter-xs rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface">Semua</span>
      </div>

      <div class="grid grid-cols-3 gap-gutter-sm">
        <div class="h-32 rounded-card bg-surface border border-outline-variant p-gutter-sm"></div>
        <div class="h-32 rounded-card bg-surface border border-outline-variant p-gutter-sm"></div>
        <div class="h-32 rounded-card bg-surface border border-outline-variant p-gutter-sm"></div>
      </div>
    </div>

    <!-- Scrim + Bottom Sheet Overlay -->
    <div class="fixed inset-0 z-30 max-w-md mx-auto bg-inverse-surface/45 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="quick-item-title" class="bg-surface rounded-t-sheet border-t border-outline-variant shadow-xl flex flex-col overflow-hidden">
        <!-- Drag Handle -->
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <!-- Sheet Header -->
        <header class="px-page-margin pb-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline-variant/60">
          <h1 id="quick-item-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Item cepat</h1>
          <button type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup Item cepat">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <!-- Sheet Body -->
        <form id="quick-item-form" class="px-page-margin py-gutter-md flex flex-col gap-gutter-md">

          <!-- Info Banner -->
          <div class="rounded-card bg-surface-container-low border border-outline-variant p-gutter-sm flex items-start gap-gutter-sm">
            <span class="material-symbols-outlined text-title-md text-on-surface-variant shrink-0 mt-0.5" aria-hidden="true">info</span>
            <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Untuk barang/jasa yang belum ada di daftar produk. Tidak disimpan sebagai produk dan stok tidak dikurangi.</p>
          </div>

          <!-- Nama item -->
          <div class="flex flex-col gap-gutter-xs">
            <label for="quick-name" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama item</label>
            <input id="quick-name" type="text" placeholder="Contoh: Jasa Bungkus Kado" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
          </div>

          <!-- Harga (Rp) with large digits -->
          <div class="flex flex-col gap-gutter-xs">
            <label for="quick-price" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Harga (Rp)</label>
            <div class="relative flex items-center">
              <span class="absolute left-gutter-md font-total text-total-md text-on-surface-variant pointer-events-none" data-design-text-token="total-md">Rp</span>
              <input id="quick-price" type="number" inputmode="numeric" placeholder="0" class="w-full min-h-touch-min pl-14 pr-gutter-md py-gutter-sm rounded-DEFAULT bg-surface border border-outline text-on-surface font-total text-total-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
            </div>
          </div>

          <!-- Jumlah with - / + stepper -->
          <div class="bg-surface-container-low rounded-card border border-outline-variant p-gutter-sm flex items-center justify-between gap-gutter-sm">
            <span class="font-title text-title-md text-on-surface pl-gutter-xs" data-design-text-token="title-md">Jumlah</span>
            <div class="flex items-center gap-gutter-sm">
              <button id="qty-minus" type="button" class="min-w-touch-min min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Kurangi jumlah">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
              </button>
              <span id="qty-value" class="font-money text-money-md text-on-surface tabular-nums w-8 text-center" data-design-text-token="money-md">1</span>
              <button id="qty-plus" type="button" class="min-w-touch-min min-h-touch-min rounded-full bg-primary-container text-on-primary-container inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" aria-label="Tambah jumlah">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
              </button>
            </div>
          </div>

          <!-- Primary Button: Tambah (disabled until name and price are filled) -->
          <button id="submit-btn" type="submit" disabled class="w-full min-h-touch-min px-gutter-lg rounded-full bg-surface-container border border-outline-variant text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center cursor-not-allowed transition-colors duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
            <span data-design-text-token="label-lg">Tambah</span>
          </button>

        </form>
      </section>
    </div>

  </div>

  <script>
    (function () {
      let qty = 1;
      const nameInput = document.getElementById('quick-name');
      const priceInput = document.getElementById('quick-price');
      const qtyEl = document.getElementById('qty-value');
      const submitBtn = document.getElementById('submit-btn');

      function updateSubmitState() {
        const hasName = nameInput.value.trim().length > 0;
        const hasPrice = Number(priceInput.value) > 0;
        const valid = hasName && hasPrice;

        submitBtn.disabled = !valid;
        submitBtn.className = valid
          ? 'w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm active:scale-95 transition-transform duration-state-change'
          : 'w-full min-h-touch-min px-gutter-lg rounded-full bg-surface-container border border-outline-variant text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center cursor-not-allowed transition-colors duration-state-change';
      }

      nameInput.addEventListener('input', updateSubmitState);
      priceInput.addEventListener('input', updateSubmitState);

      document.getElementById('qty-minus').addEventListener('click', () => {
        if (qty > 1) {
          qty -= 1;
          qtyEl.textContent = qty;
        }
      });

      document.getElementById('qty-plus').addEventListener('click', () => {
        qty += 1;
        qtyEl.textContent = qty;
      });

      document.getElementById('quick-item-form').addEventListener('submit', (e) => {
        e.preventDefault();
      });

      updateSubmitState();
    })();
  </script>


</body></html>
```

## Prompt 19 — Konfirmasi Pembayaran QRIS

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Konfirmasi Pembayaran QRIS — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Underlying Payment Screen (Dimmed behind dialog) -->
    <div aria-hidden="true" class="flex-1 flex flex-col px-page-margin pt-gutter-md gap-gutter-md opacity-40 pointer-events-none select-none">
      <header class="flex items-center gap-gutter-sm">
        <span class="material-symbols-outlined text-title-lg text-on-surface">arrow_back</span>
        <span class="font-title text-title-lg text-on-surface">Pembayaran</span>
      </header>
      <div class="h-48 rounded-card bg-surface border border-outline-variant"></div>
      <div class="h-24 rounded-card bg-surface border border-outline-variant"></div>
    </div>

    <!-- Scrim + Centered Scrollable Dialog -->
    <div class="fixed inset-0 z-30 max-w-md mx-auto bg-inverse-surface/50 flex items-center justify-center p-page-margin">
      <section role="dialog" aria-modal="true" aria-labelledby="confirm-dialog-title" class="w-full max-h-[813px] bg-surface rounded-sheet border border-outline-variant shadow-xl flex flex-col overflow-hidden" data-stitch-vh="max-h-[813px]===max-h-[92vh]">
        <!-- Dialog Header -->
        <header class="px-gutter-md pt-gutter-md pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm shrink-0">
          <h1 id="confirm-dialog-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Konfirmasi Pembayaran QRIS</h1>
          <button type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center shrink-0" aria-label="Tutup dialog">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <!-- Scrollable Dialog Body -->
        <div class="px-gutter-md py-gutter-md flex flex-col gap-gutter-md overflow-y-auto">

          <!-- Variant Switcher (QRIS | Kartu Debit/Kredit | E-Wallet) -->
          <div role="tablist" aria-label="Metode pembayaran" class="grid grid-cols-3 gap-gutter-xs p-gutter-xs rounded-full bg-surface-container border border-outline-variant">
            <button type="button" role="tab" aria-selected="true" data-variant="qris" class="min-h-touch-min px-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center">
              <span data-design-text-token="label-md">QRIS</span>
            </button>
            <button type="button" role="tab" aria-selected="false" data-variant="kartu" class="min-h-touch-min px-gutter-xs rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center text-center">
              <span data-design-text-token="label-md">Kartu Debit/Kredit</span>
            </button>
            <button type="button" role="tab" aria-selected="false" data-variant="ewallet" class="min-h-touch-min px-gutter-xs rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center text-center">
              <span data-design-text-token="label-md">E-Wallet</span>
            </button>
          </div>

          <!-- Large Amount at Top + Limit Toggle -->
          <div class="flex items-center justify-between gap-gutter-sm bg-surface-container-low rounded-card p-gutter-md">
            <div class="flex flex-col">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Nominal pembayaran</span>
              <span id="confirm-amount" class="font-total text-total-lg text-on-surface tabular-nums" data-design-text-token="total-lg">Rp6.000</span>
            </div>
            <button id="toggle-limit-btn" type="button" aria-pressed="false" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center gap-gutter-xs shrink-0">
              <span class="material-symbols-outlined text-title-md text-secondary" aria-hidden="true">speed</span>
              <span id="toggle-limit-label" data-design-text-token="label-md">Uji batas</span>
            </button>
          </div>

          <!-- Orange Warning Banner -->
          <div class="rounded-card bg-secondary-container text-on-secondary-container p-gutter-sm flex items-center gap-gutter-sm border border-secondary/20">
            <span class="material-symbols-outlined text-title-lg text-secondary shrink-0" aria-hidden="true">warning</span>
            <span class="font-label text-label-lg text-on-secondary-container" data-design-text-token="label-lg">BELUM TERVERIFIKASI GATEWAY — CEK MUTASI</span>
          </div>

          <!-- Reference / Card / E-Wallet Fields -->
          <div class="flex flex-col gap-gutter-md">
            <div class="flex flex-col gap-gutter-xs">
              <label for="input-ref" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nomor referensi / bukti bayar</label>
              <input id="input-ref" type="text" placeholder="Contoh: REF-20261211-0842" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
            </div>

            <div id="field-last4" class="flex flex-col gap-gutter-xs">
              <label for="input-last4" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">4 digit terakhir kartu / HP</label>
              <input id="input-last4" type="text" inputmode="numeric" maxlength="4" placeholder="1234" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
            </div>

            <div id="field-ewallet" class="hidden flex-col gap-gutter-xs">
              <label for="input-ewallet" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama e-wallet (mis. GoPay)</label>
              <input id="input-ewallet" type="text" placeholder="GoPay / OVO / DANA / ShopeePay" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
            </div>
          </div>

          <!-- Radio List: Alasan konfirmasi -->
          <fieldset class="flex flex-col gap-gutter-xs">
            <legend class="font-label text-label-lg text-on-surface pb-gutter-xs" data-design-text-token="label-lg">Alasan konfirmasi</legend>
            <div class="flex flex-col divide-y divide-outline-variant/50 rounded-card border border-outline-variant px-gutter-md">
              <label class="min-h-touch-min py-gutter-xs flex items-center gap-gutter-sm cursor-pointer">
                <input type="radio" name="alasan" value="mutasi" checked class="w-5 h-5 text-primary border-outline focus:ring-primary">
                <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Mutasi rekening sudah masuk</span>
              </label>
              <label class="min-h-touch-min py-gutter-xs flex items-center gap-gutter-sm cursor-pointer">
                <input type="radio" name="alasan" value="edc" class="w-5 h-5 text-primary border-outline focus:ring-primary">
                <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Struk EDC / bukti transfer sesuai</span>
              </label>
              <label class="min-h-touch-min py-gutter-xs flex items-center gap-gutter-sm cursor-pointer">
                <input type="radio" name="alasan" value="lainnya" class="w-5 h-5 text-primary border-outline focus:ring-primary">
                <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Alasan lainnya (wajib diisi)</span>
              </label>
            </div>

            <div id="other-reason-wrap" class="hidden pt-gutter-xs">
              <input id="input-other-reason" type="text" placeholder="Alasan lainnya (wajib diisi)" aria-label="Alasan lainnya (wajib diisi)" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-md focus:border-primary focus:ring-1 focus:ring-primary">
            </div>
          </fieldset>

          <!-- Above-Limit Warning Card + Manager/Owner PIN -->
          <div id="above-limit-card" class="hidden rounded-card bg-error-container text-on-error-container p-gutter-md flex flex-col gap-gutter-sm border border-error/25">
            <div class="flex items-start gap-gutter-sm">
              <span class="material-symbols-outlined text-title-md text-on-error-container shrink-0 mt-0.5" aria-hidden="true">lock</span>
              <p class="font-label text-label-lg text-on-error-container text-pretty" data-design-text-token="label-lg">Di atas batas nominal — butuh PIN Manager atau Owner.</p>
            </div>
            <div class="flex flex-col gap-gutter-xs">
              <label for="input-manager-pin" class="font-label text-label-md text-on-error-container" data-design-text-token="label-md">PIN Manager / Owner</label>
              <input id="input-manager-pin" type="password" inputmode="numeric" maxlength="6" placeholder="••••••" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-error text-on-surface font-body text-body-lg tabular-nums focus:border-error focus:ring-1 focus:ring-error">
            </div>
          </div>

        </div>

        <!-- Dialog Actions (Double-tap protected) -->
        <footer class="px-gutter-md py-gutter-md border-t border-outline-variant bg-surface flex flex-col gap-gutter-xs shrink-0">
          <button id="confirm-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
            <span id="confirm-spinner" class="hidden material-symbols-outlined text-title-md animate-spin" aria-hidden="true">progress_activity</span>
            <span id="confirm-label" data-design-text-token="label-lg">Konfirmasi Diterima</span>
          </button>
          <button type="button" class="w-full min-h-touch-min px-gutter-md rounded-full text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center hover:bg-surface-container-low">
            <span data-design-text-token="label-lg">Batal</span>
          </button>
        </footer>

      </section>
    </div>

  </div>

  <script>
    (function () {
      const dialogTitle = document.getElementById('confirm-dialog-title');
      const fieldEwallet = document.getElementById('field-ewallet');
      const variantBtns = document.querySelectorAll('[data-variant]');

      const titles = {
        qris: 'Konfirmasi Pembayaran QRIS',
        kartu: 'Konfirmasi Kartu Debit/Kredit',
        ewallet: 'Konfirmasi Pembayaran E-Wallet'
      };

      variantBtns.forEach(btn => {
        btn.addEventListener('click', () => {
          const v = btn.getAttribute('data-variant');
          dialogTitle.textContent = titles[v];
          fieldEwallet.classList.toggle('hidden', v !== 'ewallet');
          fieldEwallet.classList.toggle('flex', v === 'ewallet');

          variantBtns.forEach(b => {
            const active = b === btn;
            b.setAttribute('aria-selected', active ? 'true' : 'false');
            b.className = active
              ? 'min-h-touch-min px-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center'
              : 'min-h-touch-min px-gutter-xs rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center text-center';
          });
        });
      });

      // Alasan lainnya toggle
      const otherWrap = document.getElementById('other-reason-wrap');
      document.querySelectorAll('input[name="alasan"]').forEach(radio => {
        radio.addEventListener('change', () => {
          otherWrap.classList.toggle('hidden', radio.value !== 'lainnya');
        });
      });

      // Above-limit toggle
      let aboveLimit = false;
      const toggleLimitBtn = document.getElementById('toggle-limit-btn');
      const toggleLimitLabel = document.getElementById('toggle-limit-label');
      const confirmAmount = document.getElementById('confirm-amount');
      const aboveLimitCard = document.getElementById('above-limit-card');

      toggleLimitBtn.addEventListener('click', () => {
        aboveLimit = !aboveLimit;
        toggleLimitBtn.setAttribute('aria-pressed', aboveLimit ? 'true' : 'false');
        confirmAmount.textContent = aboveLimit ? 'Rp2.500.000' : 'Rp6.000';
        toggleLimitLabel.textContent = aboveLimit ? 'Rp6.000' : 'Uji batas';
        aboveLimitCard.classList.toggle('hidden', !aboveLimit);
      });

      // Double-tap protection on Konfirmasi Diterima
      let submitting = false;
      const confirmBtn = document.getElementById('confirm-btn');
      const confirmSpinner = document.getElementById('confirm-spinner');
      const confirmLabel = document.getElementById('confirm-label');

      confirmBtn.addEventListener('click', () => {
        if (submitting) return;
        submitting = true;
        confirmBtn.disabled = true;
        confirmSpinner.classList.remove('hidden');
        confirmLabel.textContent = 'Memproses…';
        confirmBtn.className = 'w-full min-h-touch-min px-gutter-lg rounded-full bg-primary/80 text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm cursor-wait';

        setTimeout(() => {
          submitting = false;
          confirmBtn.disabled = false;
          confirmSpinner.classList.add('hidden');
          confirmLabel.textContent = 'Konfirmasi Diterima';
          confirmBtn.className = 'w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm active:scale-95 transition-transform duration-state-change';
        }, 1500);
      });
    })();
  </script>


</body></html>
```

## Prompt 20 — Perlu Cek Mutasi

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Perlu Cek Mutasi — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex flex-col gap-gutter-sm">
      <div class="flex items-center justify-between gap-gutter-sm">
        <div class="flex items-center gap-gutter-sm min-w-0">
          <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
          </button>
          <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Perlu Cek Mutasi</h1>
        </div>
        <span class="px-gutter-sm py-0.5 rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Manager / Owner</span>
      </div>

      <!-- Tabs -->
      <div role="tablist" aria-label="Kategori tinjauan pembayaran" class="grid grid-cols-2 gap-gutter-sm">
        <button id="tab-mutasi" role="tab" type="button" aria-selected="true" aria-controls="panel-mutasi" class="min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change">
          <span data-design-text-token="label-md">Cek Mutasi (2)</span>
        </button>
        <button id="tab-tinjau" role="tab" type="button" aria-selected="false" aria-controls="panel-tinjau" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change">
          <span data-design-text-token="label-md">Pembayaran perlu ditinjau</span>
        </button>
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Tab Panel 1: Perlu Cek Mutasi -->
      <section id="panel-mutasi" role="tabpanel" aria-labelledby="tab-mutasi" class="flex flex-col gap-gutter-md">
        <div id="mutasi-list" class="flex flex-col gap-gutter-md">
          <!-- Rendered by script -->
        </div>

        <!-- Empty State -->
        <div id="mutasi-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-sm">
          <span class="w-12 h-12 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">check_circle</span>
          </span>
          <p class="font-title text-title-md text-on-surface text-pretty" data-design-text-token="title-md">Tidak ada transaksi yang perlu dicek mutasinya.</p>
        </div>
      </section>

      <!-- Tab Panel 2: Pembayaran perlu ditinjau -->
      <section id="panel-tinjau" role="tabpanel" aria-labelledby="tab-tinjau" class="hidden flex flex-col gap-gutter-md">
        <div id="tinjau-list" class="flex flex-col gap-gutter-md">
          <!-- Rendered by script -->
        </div>
      </section>

    </main>

    <!-- Confirmation Dialog (for Pembayaran perlu ditinjau actions) -->
    <div id="confirm-dialog" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/50 flex items-center justify-center p-page-margin">
      <section role="dialog" aria-modal="true" aria-labelledby="dialog-title" class="w-full bg-surface rounded-sheet border border-outline-variant shadow-xl p-gutter-md flex flex-col gap-gutter-md">
        <header class="flex items-center justify-between gap-gutter-sm">
          <h2 id="dialog-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Konfirmasi Tindakan</h2>
          <button type="button" id="dialog-close" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup dialog">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <p id="dialog-body" class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Pastikan tindakan ini sudah sesuai dengan bukti mutasi.</p>

        <div class="grid grid-cols-2 gap-gutter-sm">
          <button type="button" id="dialog-cancel" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Batal</span>
          </button>
          <button type="button" id="dialog-confirm" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Ya, Konfirmasi</span>
          </button>
        </div>
      </section>
    </div>

  </div>

  <script>
    (function () {
      const mutasiItems = [
        { id: 'm1', receipt: '#STR-20261211-0142', time: '19.42', amount: 'Rp45.300', method: 'QRIS' },
        { id: 'm2', receipt: '#STR-20261211-0138', time: '19.15', amount: 'Rp120.000', method: 'Transfer Bank' }
      ];

      const tinjauItems = [
        {
          id: 't1',
          receipt: '#STR-20261211-0129',
          time: '18.50',
          amount: 'Rp25.000',
          reason: 'Uang QRIS sudah diterima, tetapi stok barang kurang.'
        },
        {
          id: 't2',
          receipt: '#STR-20261211-0124',
          time: '18.22',
          amount: 'Rp18.000',
          reason: 'Uang QRIS sudah diterima, tetapi bahan baku kurang.'
        },
        {
          id: 't3',
          receipt: '#STR-20261211-0118',
          time: '17.55',
          amount: 'Rp32.000',
          reason: 'Uang QRIS sudah diterima, tetapi shift kasir belum dibuka atau sudah ditutup.'
        },
        {
          id: 't4',
          receipt: '#STR-20261211-0110',
          time: '17.10',
          amount: 'Rp50.000',
          reason: 'Pembayaran ganda: QRIS masuk untuk transaksi yang sudah lunas atau dibatalkan.'
        }
      ];

      const tabMutasi = document.getElementById('tab-mutasi');
      const tabTinjau = document.getElementById('tab-tinjau');
      const panelMutasi = document.getElementById('panel-mutasi');
      const panelTinjau = document.getElementById('panel-tinjau');

      const mutasiList = document.getElementById('mutasi-list');
      const mutasiEmpty = document.getElementById('mutasi-empty');
      const tinjauList = document.getElementById('tinjau-list');

      const confirmDialog = document.getElementById('confirm-dialog');
      const dialogTitle = document.getElementById('dialog-title');
      const dialogBody = document.getElementById('dialog-body');
      let pendingAction = null;

      function renderMutasi() {
        mutasiList.innerHTML = '';
        mutasiEmpty.classList.toggle('hidden', mutasiItems.length > 0);
        tabMutasi.querySelector('span').textContent = `Cek Mutasi (${mutasiItems.length})`;

        mutasiItems.forEach((item, idx) => {
          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';
          card.setAttribute('data-component-id', 'card-elevated');
          card.setAttribute('data-component-type', 'card');
          card.setAttribute('data-component-variant', 'elevated');

          card.innerHTML = `
            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-title text-title-md text-on-surface tabular-nums" data-design-text-token="title-md">${item.receipt}</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">${item.time} • ${item.method}</span>
              </div>
              <span class="font-money text-money-md text-on-surface tabular-nums shrink-0" data-design-text-token="money-md">${item.amount}</span>
            </div>

            <div class="rounded-DEFAULT bg-error-container text-on-error-container px-gutter-sm py-gutter-xs flex items-center gap-gutter-xs">
              <span class="material-symbols-outlined text-title-md shrink-0" aria-hidden="true">warning</span>
              <span class="font-label text-label-md text-on-error-container" data-design-text-token="label-md">BELUM TERVERIFIKASI GATEWAY — CEK MUTASI</span>
            </div>

            <div class="grid grid-cols-2 gap-gutter-sm pt-gutter-xs">
              <button
                type="button"
                data-mutasi-action="ok"
                data-idx="${idx}"
                class="min-h-touch-min px-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-md inline-flex items-center justify-center text-center active:scale-95 transition-transform duration-state-change"
              >
                <span data-design-text-token="label-md">Sudah dicek di mutasi</span>
              </button>
              <button
                type="button"
                data-mutasi-action="missing"
                data-idx="${idx}"
                class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-error text-error font-label text-label-md inline-flex items-center justify-center text-center active:scale-95 transition-transform duration-state-change"
              >
                <span data-design-text-token="label-md">Tidak ditemukan</span>
              </button>
            </div>
          `;
          mutasiList.appendChild(card);
        });
      }

      mutasiList.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-mutasi-action]');
        if (!btn) return;
        const idx = Number(btn.getAttribute('data-idx'));
        mutasiItems.splice(idx, 1);
        renderMutasi();
      });

      function renderTinjau() {
        tinjauList.innerHTML = '';
        tinjauItems.forEach((item, idx) => {
          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';
          card.innerHTML = `
            <div class="flex items-center justify-between gap-gutter-sm">
              <span class="font-title text-title-md text-on-surface tabular-nums" data-design-text-token="title-md">${item.receipt}</span>
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">${item.time}</span>
            </div>

            <p class="font-body text-body-md text-on-surface text-pretty bg-secondary-container/60 text-on-secondary-container rounded-DEFAULT p-gutter-sm" data-design-text-token="body-md">${item.reason}</p>

            <div class="flex items-center justify-between py-gutter-xs border-b border-outline-variant/60">
              <span class="font-label text-label-lg text-on-surface tabular-nums" data-design-text-token="label-lg">Uang diterima: ${item.amount}</span>
            </div>

            <div class="grid grid-cols-2 gap-gutter-sm pt-gutter-xs">
              <button
                type="button"
                data-tinjau-action="continue"
                data-idx="${idx}"
                class="min-h-touch-min px-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-md inline-flex items-center justify-center text-center active:scale-95 transition-transform duration-state-change"
              >
                <span data-design-text-token="label-md">Lanjutkan penjualan</span>
              </button>
              <button
                type="button"
                data-tinjau-action="refund"
                data-idx="${idx}"
                class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center text-center active:scale-95 transition-transform duration-state-change"
              >
                <span data-design-text-token="label-md">Uang sudah dikembalikan</span>
              </button>
            </div>
          `;
          tinjauList.appendChild(card);
        });
      }

      tinjauList.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-tinjau-action]');
        if (!btn) return;
        const idx = Number(btn.getAttribute('data-idx'));
        const action = btn.getAttribute('data-tinjau-action');
        const item = tinjauItems[idx];

        pendingAction = () => {
          tinjauItems.splice(idx, 1);
          renderTinjau();
        };

        if (action === 'continue') {
          dialogTitle.textContent = 'Lanjutkan penjualan?';
          dialogBody.textContent = `Transaksi ${item.receipt} (${item.amount}) akan diproses dan diselesaikan.`;
        } else {
          dialogTitle.textContent = 'Konfirmasi pengembalian dana?';
          dialogBody.textContent = `Pastikan dana sebesar ${item.amount} untuk ${item.receipt} sudah dikembalikan ke pelanggan.`;
        }
        confirmDialog.classList.remove('hidden');
      });

      function closeDialog() {
        confirmDialog.classList.add('hidden');
        pendingAction = null;
      }

      document.getElementById('dialog-close').addEventListener('click', closeDialog);
      document.getElementById('dialog-cancel').addEventListener('click', closeDialog);
      document.getElementById('dialog-confirm').addEventListener('click', () => {
        if (pendingAction) pendingAction();
        closeDialog();
      });

      function switchTab(active) {
        const isMutasi = active === 'mutasi';
        tabMutasi.setAttribute('aria-selected', isMutasi ? 'true' : 'false');
        tabTinjau.setAttribute('aria-selected', isMutasi ? 'false' : 'true');

        tabMutasi.className = isMutasi
          ? 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change';

        tabTinjau.className = !isMutasi
          ? 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change';

        panelMutasi.classList.toggle('hidden', !isMutasi);
        panelTinjau.classList.toggle('hidden', isMutasi);
      }

      tabMutasi.addEventListener('click', () => switchTab('mutasi'));
      tabTinjau.addEventListener('click', () => switchTab('tinjau'));

      renderMutasi();
      renderTinjau();
    })();
  </script>


</body></html>
```

## Prompt 21 — Shift & Kasir

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Shift &amp; Kasir — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex flex-col gap-gutter-sm">
      <div class="flex items-center justify-between gap-gutter-sm">
        <div class="flex items-center gap-gutter-sm min-w-0">
          <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
          </button>
          <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Shift &amp; Kasir</h1>
        </div>
        <span class="px-gutter-sm py-0.5 rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Owner / Manager</span>
      </div>

      <!-- Main Tabs: Shift | Karyawan -->
      <div role="tablist" aria-label="Tab Shift dan Karyawan" class="grid grid-cols-2 gap-gutter-sm">
        <button id="tab-shift" role="tab" type="button" aria-selected="true" aria-controls="panel-shift" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Shift</span>
        </button>
        <button id="tab-karyawan" role="tab" type="button" aria-selected="false" aria-controls="panel-karyawan" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Karyawan</span>
        </button>
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- TAB 1: SHIFT -->
      <section id="panel-shift" role="tabpanel" aria-labelledby="tab-shift" class="flex flex-col gap-gutter-md">

        <!-- Shift State Toggle (Open vs No Open Shift) -->
        <div class="grid grid-cols-2 gap-gutter-xs p-gutter-xs rounded-full bg-surface-container border border-outline-variant">
          <button type="button" id="state-open-btn" class="min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center">
            <span data-design-text-token="label-md">Shift Terbuka</span>
          </button>
          <button type="button" id="state-closed-btn" class="min-h-touch-min px-gutter-sm rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center">
            <span data-design-text-token="label-md">Belum Buka Shift</span>
          </button>
        </div>

        <!-- VIEW A: NO OPEN SHIFT -->
        <div id="shift-closed-view" class="hidden flex-col gap-gutter-md">
          <div class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">
            <div class="rounded-card bg-secondary-container text-on-secondary-container p-gutter-sm flex items-start gap-gutter-sm">
              <span class="material-symbols-outlined text-title-md shrink-0 mt-0.5" aria-hidden="true">schedule</span>
              <p class="font-body text-body-md text-on-secondary-container text-pretty" data-design-text-token="body-md">Tidak ada shift terbuka. Buka shift dulu sebelum kasir.</p>
            </div>

            <div class="flex flex-col gap-gutter-xs">
              <label for="input-modal-awal" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Modal awal di laci (Rp)</label>
              <input id="input-modal-awal" type="number" inputmode="numeric" value="200000" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
            </div>

            <button id="btn-buka-shift" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-lg">Buka Shift</span>
            </button>
          </div>

          <!-- Auto-open switch + reminder settings -->
          <div class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">
            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col gap-gutter-xs">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Buka shift otomatis</span>
                <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Shift otomatis terbuka dengan modal awal terakhir saat kasir mulai transaksi.</p>
              </div>
              <button id="switch-auto-shift" type="button" role="switch" aria-checked="false" class="min-w-touch-min min-h-touch-min inline-flex items-center justify-end shrink-0" aria-label="Buka shift otomatis">
                <span id="auto-shift-track" class="w-12 h-7 rounded-full bg-outline p-1 flex items-center justify-start transition-colors duration-state-change">
                  <span class="w-5 h-5 rounded-full bg-surface shadow-sm"></span>
                </span>
              </button>
            </div>

            <div class="pt-gutter-sm border-t border-outline-variant/60 flex flex-col gap-gutter-sm">
              <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Pengingat tutup shift: jam 21.00</span>
              <div class="flex items-center gap-gutter-sm">
                <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-primary font-label text-label-md inline-flex items-center justify-center">
                  <span data-design-text-token="label-md">Atur jam</span>
                </button>
                <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center justify-center">
                  <span data-design-text-token="label-md">Matikan pengingat</span>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- VIEW B: SHIFT OPEN -->
        <div id="shift-open-view" class="flex flex-col gap-gutter-md">

          <!-- Open Shift Header -->
          <div class="bg-primary-container text-on-primary-container rounded-card p-gutter-md flex items-center justify-between gap-gutter-sm">
            <div class="flex flex-col">
              <span class="font-title text-title-md text-on-primary-container tabular-nums" data-design-text-token="title-md">Shift terbuka sejak 08.00</span>
              <span class="font-body text-body-md text-on-primary-container tabular-nums" data-design-text-token="body-md">12 transaksi di shift ini</span>
            </div>
            <span class="material-symbols-outlined text-headline-sm text-on-primary-container shrink-0" aria-hidden="true">point_of_sale</span>
          </div>

          <!-- Shift Summary Grid -->
          <div class="grid grid-cols-2 gap-gutter-sm">
            <div class="bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col justify-between gap-gutter-xs">
              <div class="flex items-center justify-between gap-gutter-xs">
                <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Modal awal</span>
                <button type="button" class="min-h-touch-min px-gutter-xs font-label text-label-md text-primary">
                  <span data-design-text-token="label-md">Ubah</span>
                </button>
              </div>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp200.000</span>
            </div>

            <div class="bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col justify-between gap-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Penjualan shift ini</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp645.000</span>
            </div>

            <div class="bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col justify-between gap-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Penjualan tunai</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp380.000</span>
            </div>

            <div class="bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col justify-between gap-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Kas masuk</span>
              <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp50.000</span>
            </div>

            <div class="bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col justify-between gap-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Kas keluar</span>
              <span class="font-money text-money-md text-error tabular-nums" data-design-text-token="money-md">Rp25.000</span>
            </div>

            <div class="bg-surface rounded-card border border-outline-variant p-gutter-sm flex flex-col justify-between gap-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Retur/void tunai</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp0</span>
            </div>
          </div>

          <!-- Kas Seharusnya Card -->
          <div class="bg-surface rounded-card border border-primary/40 p-gutter-md shadow-sm flex items-center justify-between gap-gutter-sm">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Kas seharusnya</span>
            <span class="font-total text-total-md text-primary tabular-nums" data-design-text-token="total-md">Rp605.000</span>
          </div>

          <!-- Shift Action Buttons -->
          <div class="grid grid-cols-2 gap-gutter-sm">
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center text-center active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-md">Catat Kas Masuk/Keluar</span>
            </button>
            <button id="open-close-shift-btn" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm active:scale-95 transition-transform duration-state-change">
              <span data-design-text-token="label-lg">Tutup Kasir</span>
            </button>
          </div>

          <!-- Riwayat shift -->
          <section class="flex flex-col gap-gutter-sm pt-gutter-xs">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Riwayat shift</h2>
            <div class="bg-surface rounded-card border border-outline-variant divide-y divide-outline-variant/60">
              <div class="p-gutter-md flex items-center justify-between gap-gutter-sm">
                <div class="flex flex-col">
                  <span class="font-title text-title-md text-on-surface tabular-nums" data-design-text-token="title-md">Kemarin • 08.00–21.05</span>
                  <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Kasir: agus • 28 transaksi</span>
                </div>
                <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Pas</span>
              </div>
              <div class="p-gutter-md flex items-center justify-between gap-gutter-sm">
                <div class="flex flex-col">
                  <span class="font-title text-title-md text-on-surface tabular-nums" data-design-text-token="title-md">9 Des • 08.00–21.12</span>
                  <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Kasir: Siti • 24 transaksi</span>
                </div>
                <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md shrink-0 tabular-nums" data-design-text-token="label-md">Kurang Rp5.000</span>
              </div>
            </div>
          </section>
        </div>
      </section>

      <!-- TAB 2: KARYAWAN (Owner / Manager only) -->
      <section id="panel-karyawan" role="tabpanel" aria-labelledby="tab-karyawan" class="hidden flex flex-col gap-gutter-md">
        <button id="open-add-emp-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shadow-sm active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">person_add</span>
          <span data-design-text-token="label-lg">Tambah Karyawan</span>
        </button>

        <!-- Add Employee Inline Form -->
        <form id="add-emp-form" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Karyawan baru</h2>
          <div class="flex flex-col gap-gutter-xs">
            <label for="emp-name" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama karyawan</label>
            <input id="emp-name" type="text" placeholder="Contoh: Rina" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
          <div class="flex flex-col gap-gutter-xs">
            <label for="emp-pin" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">PIN (4–6 digit, bukan 1234/0000)</label>
            <input id="emp-pin" type="password" inputmode="numeric" maxlength="6" placeholder="••••••" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
          <div class="grid grid-cols-2 gap-gutter-sm">
            <button type="button" id="cancel-emp-btn" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg">
              <span data-design-text-token="label-lg">Batal</span>
            </button>
            <button type="submit" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg">
              <span data-design-text-token="label-lg">Simpan</span>
            </button>
          </div>
        </form>

        <!-- Employee List -->
        <div id="emp-list" class="flex flex-col gap-gutter-sm">
          <!-- Rendered by script -->
        </div>

        <!-- Employee Empty State -->
        <div id="emp-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">group_off</span>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Belum ada karyawan.</p>
        </div>
      </section>

    </main>

    <!-- Close Shift Bottom Sheet -->
    <div id="close-shift-backdrop" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/50 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="close-shift-title" class="bg-surface rounded-t-sheet border-t border-outline-variant shadow-xl flex flex-col max-h-[795px] overflow-hidden" data-stitch-vh="max-h-[795px]===max-h-[90vh]">
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center shrink-0">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <header class="px-page-margin pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm shrink-0">
          <h2 id="close-shift-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Tutup Kasir</h2>
          <button type="button" id="close-shift-x" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="px-page-margin py-gutter-md flex flex-col gap-gutter-md overflow-y-auto">
          <!-- Kas akhir di laci -->
          <div class="flex flex-col gap-gutter-xs">
            <label for="input-kas-akhir" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Kas akhir di laci (Rp, hitung uangnya)</label>
            <input id="input-kas-akhir" type="number" inputmode="numeric" value="605000" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-total text-total-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </div>

          <!-- Expandable Hitung per pecahan uang -->
          <div class="rounded-card border border-outline-variant overflow-hidden">
            <button id="denom-toggle" type="button" aria-expanded="false" class="w-full min-h-touch-min px-gutter-md py-gutter-sm bg-surface-container-low flex items-center justify-between gap-gutter-sm text-left">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Hitung per pecahan uang</span>
              <span id="denom-chevron" class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">expand_more</span>
            </button>

            <div id="denom-panel" class="hidden p-gutter-md flex flex-col gap-gutter-sm border-t border-outline-variant/60">
              <div class="grid grid-cols-2 gap-gutter-sm items-center">
                <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Rp100.000</span>
                <input type="number" min="0" value="0" data-denom="100000" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
                <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Rp50.000</span>
                <input type="number" min="0" value="0" data-denom="50000" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
                <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Rp20.000</span>
                <input type="number" min="0" value="0" data-denom="20000" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
                <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Rp10.000</span>
                <input type="number" min="0" value="0" data-denom="10000" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
                <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Rp5.000</span>
                <input type="number" min="0" value="0" data-denom="5000" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
                <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Rp2.000</span>
                <input type="number" min="0" value="0" data-denom="2000" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
                <span class="font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">Rp1.000</span>
                <input type="number" min="0" value="0" data-denom="1000" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
                <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Koin (Rp)</span>
                <input type="number" min="0" value="0" data-denom="1" class="denom-input min-h-touch-min px-gutter-sm rounded-DEFAULT border border-outline text-on-surface font-money text-money-md tabular-nums">
              </div>
              <div class="pt-gutter-xs border-t border-outline-variant/60 flex items-center justify-between">
                <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Total uang di laci</span>
                <span id="denom-total" class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp0</span>
              </div>
            </div>
          </div>

          <!-- Result Card: Selisih -->
          <div id="selisih-card" class="rounded-card bg-primary-container text-on-primary-container p-gutter-md flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-primary-container" data-design-text-token="label-md">Selisih</span>
            <span id="selisih-text" class="font-title text-title-md text-on-primary-container tabular-nums" data-design-text-token="title-md">Pas, tidak ada selisih.</span>
          </div>

          <!-- Print / Share Summary Buttons -->
          <div class="grid grid-cols-2 gap-gutter-sm">
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md inline-flex items-center justify-center gap-gutter-xs">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">print</span>
              <span data-design-text-token="label-md">Cetak ringkasan</span>
            </button>
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-md inline-flex items-center justify-center gap-gutter-xs">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">share</span>
              <span data-design-text-token="label-md">Bagikan Ringkasan</span>
            </button>
          </div>
        </div>
      </section>
    </div>

  </div>

  <script>
    (function () {
      const expectedCash = 605000;
      const tabShift = document.getElementById('tab-shift');
      const tabKaryawan = document.getElementById('tab-karyawan');
      const panelShift = document.getElementById('panel-shift');
      const panelKaryawan = document.getElementById('panel-karyawan');

      function setMainTab(tab) {
        const isShift = tab === 'shift';
        tabShift.setAttribute('aria-selected', isShift ? 'true' : 'false');
        tabKaryawan.setAttribute('aria-selected', isShift ? 'false' : 'true');
        tabShift.className = isShift
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        tabKaryawan.className = !isShift
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        panelShift.classList.toggle('hidden', !isShift);
        panelKaryawan.classList.toggle('hidden', isShift);
      }

      tabShift.addEventListener('click', () => setMainTab('shift'));
      tabKaryawan.addEventListener('click', () => setMainTab('karyawan'));

      // Shift Open / Closed toggle
      const stateOpenBtn = document.getElementById('state-open-btn');
      const stateClosedBtn = document.getElementById('state-closed-btn');
      const shiftOpenView = document.getElementById('shift-open-view');
      const shiftClosedView = document.getElementById('shift-closed-view');

      function setShiftState(open) {
        shiftOpenView.classList.toggle('hidden', !open);
        shiftClosedView.classList.toggle('hidden', open);
        shiftClosedView.classList.toggle('flex', !open);
        stateOpenBtn.className = open
          ? 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center'
          : 'min-h-touch-min px-gutter-sm rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center';
        stateClosedBtn.className = !open
          ? 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center'
          : 'min-h-touch-min px-gutter-sm rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center';
      }

      stateOpenBtn.addEventListener('click', () => setShiftState(true));
      stateClosedBtn.addEventListener('click', () => setShiftState(false));
      document.getElementById('btn-buka-shift').addEventListener('click', () => setShiftState(true));

      // Auto-shift switch
      let autoShift = false;
      const switchAuto = document.getElementById('switch-auto-shift');
      const autoTrack = document.getElementById('auto-shift-track');
      switchAuto.addEventListener('click', () => {
        autoShift = !autoShift;
        switchAuto.setAttribute('aria-checked', autoShift ? 'true' : 'false');
        autoTrack.className = autoShift
          ? 'w-12 h-7 rounded-full bg-primary p-1 flex items-center justify-end transition-colors duration-state-change'
          : 'w-12 h-7 rounded-full bg-outline p-1 flex items-center justify-start transition-colors duration-state-change';
      });

      // Close Shift Sheet
      const closeBackdrop = document.getElementById('close-shift-backdrop');
      document.getElementById('open-close-shift-btn').addEventListener('click', () => {
        closeBackdrop.classList.remove('hidden');
      });
      document.getElementById('close-shift-x').addEventListener('click', () => {
        closeBackdrop.classList.add('hidden');
      });

      function formatRp(num) {
        return 'Rp' + Math.abs(Math.round(num)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      const inputKasAkhir = document.getElementById('input-kas-akhir');
      const selisihCard = document.getElementById('selisih-card');
      const selisihText = document.getElementById('selisih-text');

      function updateSelisih() {
        const actual = Number(inputKasAkhir.value) || 0;
        const diff = actual - expectedCash;
        if (diff === 0) {
          selisihCard.className = 'rounded-card bg-primary-container text-on-primary-container p-gutter-md flex flex-col gap-gutter-xs';
          selisihText.textContent = 'Pas, tidak ada selisih.';
        } else if (diff < 0) {
          selisihCard.className = 'rounded-card bg-secondary-container text-on-secondary-container p-gutter-md flex flex-col gap-gutter-xs';
          selisihText.textContent = `Kurang ${formatRp(diff)} dari seharusnya.`;
        } else {
          selisihCard.className = 'rounded-card bg-secondary-container text-on-secondary-container p-gutter-md flex flex-col gap-gutter-xs';
          selisihText.textContent = `Lebih ${formatRp(diff)} dari seharusnya.`;
        }
      }

      inputKasAkhir.addEventListener('input', updateSelisih);

      // Denomination calculator
      const denomToggle = document.getElementById('denom-toggle');
      const denomPanel = document.getElementById('denom-panel');
      const denomChevron = document.getElementById('denom-chevron');
      const denomTotalEl = document.getElementById('denom-total');

      denomToggle.addEventListener('click', () => {
        const open = denomPanel.classList.contains('hidden');
        denomPanel.classList.toggle('hidden', !open);
        denomToggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        denomChevron.textContent = open ? 'expand_less' : 'expand_more';
      });

      document.querySelectorAll('.denom-input').forEach(inp => {
        inp.addEventListener('input', () => {
          let sum = 0;
          document.querySelectorAll('.denom-input').forEach(el => {
            sum += (Number(el.value) || 0) * Number(el.getAttribute('data-denom'));
          });
          denomTotalEl.textContent = formatRp(sum);
          inputKasAkhir.value = sum;
          updateSelisih();
        });
      });

      // Karyawan tab
      const employees = [
        { name: 'Aldi', role: 'Pemilik', active: true },
        { name: 'agus', role: 'Kasir', active: true },
        { name: 'Siti', role: 'Kasir', active: false }
      ];

      const empList = document.getElementById('emp-list');
      const empEmpty = document.getElementById('emp-empty');
      const addEmpForm = document.getElementById('add-emp-form');

      function renderEmployees() {
        empList.innerHTML = '';
        empEmpty.classList.toggle('hidden', employees.length > 0);
        employees.forEach((emp, idx) => {
          const card = document.createElement('div');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';
          card.innerHTML = `
            <div class="flex items-center justify-between gap-gutter-sm">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${emp.name}</span>
              <div class="flex items-center gap-gutter-xs">
                <span class="px-gutter-sm py-0.5 rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md" data-design-text-token="label-md">${emp.role}</span>
                ${!emp.active ? '<span class="px-gutter-sm py-0.5 rounded-full bg-error-container text-on-error-container font-label text-label-md" data-design-text-token="label-md">Nonaktif</span>' : ''}
              </div>
            </div>
            <div class="grid grid-cols-2 gap-gutter-sm">
              <button type="button" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md">
                <span data-design-text-token="label-md">Reset PIN</span>
              </button>
              <button type="button" data-toggle-emp="${idx}" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-error font-label text-label-md">
                <span data-design-text-token="label-md">${emp.active ? 'Nonaktifkan' : 'Aktifkan'}</span>
              </button>
            </div>
          `;
          empList.appendChild(card);
        });
      }

      empList.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-toggle-emp]');
        if (!btn) return;
        const idx = Number(btn.getAttribute('data-toggle-emp'));
        employees[idx].active = !employees[idx].active;
        renderEmployees();
      });

      document.getElementById('open-add-emp-btn').addEventListener('click', () => {
        addEmpForm.classList.remove('hidden');
      });
      document.getElementById('cancel-emp-btn').addEventListener('click', () => {
        addEmpForm.classList.add('hidden');
      });
      addEmpForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const name = document.getElementById('emp-name').value.trim();
        if (!name) return;
        employees.push({ name, role: 'Kasir', active: true });
        document.getElementById('emp-name').value = '';
        document.getElementById('emp-pin').value = '';
        addEmpForm.classList.add('hidden');
        renderEmployees();
      });

      renderEmployees();
      updateSelisih();
    })();
  </script>


</body></html>
```

## Prompt 22 — Pelanggan & Promo

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Pelanggan &amp; Promo — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex flex-col gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Pelanggan &amp; Promo</h1>
      </div>

      <!-- Tabs: Pelanggan | Promo & Voucher -->
      <div role="tablist" aria-label="Pelanggan dan Promo" class="grid grid-cols-2 gap-gutter-sm">
        <button id="tab-pelanggan" role="tab" type="button" aria-selected="true" aria-controls="panel-pelanggan" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Pelanggan</span>
        </button>
        <button id="tab-promo" role="tab" type="button" aria-selected="false" aria-controls="panel-promo" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Promo &amp; Voucher</span>
        </button>
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- TAB 1: PELANGGAN -->
      <section id="panel-pelanggan" role="tabpanel" aria-labelledby="tab-pelanggan" class="flex flex-col gap-gutter-md">
        <!-- Search -->
        <div class="relative">
          <span class="material-symbols-outlined text-title-md text-on-surface-variant absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" aria-hidden="true">search</span>
          <input id="search-pelanggan" type="search" placeholder="Cari pelanggan…" aria-label="Cari pelanggan" class="w-full min-h-touch-min pl-10 pr-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-body text-body-md focus:border-primary focus:ring-1 focus:ring-primary">
        </div>

        <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shadow-sm active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">person_add</span>
          <span data-design-text-token="label-lg">Tambah Pelanggan</span>
        </button>

        <!-- Customer List -->
        <div id="pelanggan-list" class="flex flex-col gap-gutter-sm">
          <!-- Rendered by script -->
        </div>

        <!-- Empty State -->
        <div id="pelanggan-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">person_search</span>
          <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Belum ada pelanggan. Cari nama atau nomor HP.</p>
        </div>
      </section>

      <!-- TAB 2: PROMO & VOUCHER -->
      <section id="panel-promo" role="tabpanel" aria-labelledby="tab-promo" class="hidden flex flex-col gap-gutter-lg">

        <!-- Section: Beli 1 Gratis 1 -->
        <section class="flex flex-col gap-gutter-sm">
          <div class="flex items-center justify-between gap-gutter-sm">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Beli 1 Gratis 1</h2>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center gap-gutter-xs active:scale-95 transition-transform duration-state-change">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
              <span data-design-text-token="label-md">Tambah Promo</span>
            </button>
          </div>

          <div id="b1g1-list" class="flex flex-col gap-gutter-sm">
            <!-- Rendered by script -->
          </div>

          <div id="b1g1-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">local_offer</span>
            <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Belum ada promo Beli 1 Gratis 1.</p>
          </div>
        </section>

        <!-- Section: Voucher -->
        <section class="flex flex-col gap-gutter-sm">
          <div class="flex items-center justify-between gap-gutter-sm">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Voucher</h2>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center gap-gutter-xs active:scale-95 transition-transform duration-state-change">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
              <span data-design-text-token="label-md">Tambah Voucher</span>
            </button>
          </div>

          <div id="voucher-list" class="flex flex-col gap-gutter-sm">
            <!-- Rendered by script -->
          </div>

          <div id="voucher-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">confirmation_number</span>
            <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Belum ada voucher.</p>
          </div>
        </section>

      </section>

    </main>

    <!-- Points History Detail Sheet -->
    <div id="detail-sheet-backdrop" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/50 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="detail-customer-name" class="bg-surface rounded-t-sheet border-t border-outline-variant shadow-xl flex flex-col max-h-[707px] overflow-hidden" data-stitch-vh="max-h-[707px]===max-h-[80vh]">
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center shrink-0">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <header class="px-page-margin pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
          <div class="flex flex-col">
            <h2 id="detail-customer-name" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Budi Wijaya</h2>
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Riwayat poin pelanggan</span>
          </div>
          <button type="button" id="close-detail-btn" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup detail poin">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="px-page-margin py-gutter-md flex flex-col gap-gutter-sm overflow-y-auto">
          <div class="bg-surface-container-low rounded-card p-gutter-md flex items-center justify-between">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Dapat poin</span>
            <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">+25 poin</span>
          </div>
          <div class="bg-surface-container-low rounded-card p-gutter-md flex items-center justify-between">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Tukar poin</span>
            <span class="font-money text-money-md text-secondary tabular-nums" data-design-text-token="money-md">−50 poin</span>
          </div>
          <div class="bg-surface-container-low rounded-card p-gutter-md flex items-center justify-between">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Pembatalan poin</span>
            <span class="font-money text-money-md text-error tabular-nums" data-design-text-token="money-md">−10 poin</span>
          </div>
        </div>
      </section>
    </div>

  </div>

  <script>
    (function () {
      const customers = [
        { initials: 'BW', name: 'Budi Wijaya', phone: '0812-3456-7890', points: 'Poin 120' },
        { initials: 'SR', name: 'Sari Rahmawati', phone: '0813-9876-5432', points: 'Poin 85' },
        { initials: 'DH', name: 'Dedi Hartono', phone: '0857-2211-3344', points: 'Poin 40' }
      ];

      const promos = [
        { title: 'Roti Bakar', desc: 'Beli 1 Gratis 1 setiap Jumat', active: true },
        { title: 'Es Kopi Susu', desc: 'Beli 1 Gratis 1 jam 14.00–17.00', active: false }
      ];

      const vouchers = [
        { code: 'HEMAT10', value: 'Diskon Rp10.000', used: 3, max: 10 },
        { code: 'NGOPI5', value: 'Diskon Rp5.000', used: 7, max: 20 }
      ];

      const tabPelanggan = document.getElementById('tab-pelanggan');
      const tabPromo = document.getElementById('tab-promo');
      const panelPelanggan = document.getElementById('panel-pelanggan');
      const panelPromo = document.getElementById('panel-promo');

      function switchTab(tab) {
        const isPel = tab === 'pelanggan';
        tabPelanggan.setAttribute('aria-selected', isPel ? 'true' : 'false');
        tabPromo.setAttribute('aria-selected', isPel ? 'false' : 'true');
        tabPelanggan.className = isPel
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        tabPromo.className = !isPel
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        panelPelanggan.classList.toggle('hidden', !isPel);
        panelPromo.classList.toggle('hidden', isPel);
      }

      tabPelanggan.addEventListener('click', () => switchTab('pelanggan'));
      tabPromo.addEventListener('click', () => switchTab('promo'));

      // Customers
      const pelangganList = document.getElementById('pelanggan-list');
      const pelangganEmpty = document.getElementById('pelanggan-empty');
      const searchInput = document.getElementById('search-pelanggan');
      const detailBackdrop = document.getElementById('detail-sheet-backdrop');
      const detailName = document.getElementById('detail-customer-name');

      function renderCustomers() {
        const q = searchInput.value.trim().toLowerCase();
        const filtered = customers.filter(c =>
          c.name.toLowerCase().includes(q) || c.phone.toLowerCase().includes(q)
        );
        pelangganList.innerHTML = '';
        pelangganEmpty.classList.toggle('hidden', filtered.length > 0);

        filtered.forEach((c) => {
          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';
          card.innerHTML = `
            <div class="flex items-center justify-between gap-gutter-sm">
              <div class="flex items-center gap-gutter-sm min-w-0">
                <span class="w-10 h-10 rounded-full bg-primary-container text-on-primary-container font-title text-title-md flex items-center justify-center shrink-0" data-design-text-token="title-md">${c.initials}</span>
                <div class="flex flex-col min-w-0">
                  <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${c.name}</span>
                  <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">${c.phone}</span>
                </div>
              </div>
              <span class="px-gutter-sm py-0.5 rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md shrink-0 tabular-nums" data-design-text-token="label-md">${c.points}</span>
            </div>
            <div class="flex items-center justify-between gap-gutter-sm pt-gutter-xs border-t border-outline-variant/60">
              <button type="button" data-detail-name="${c.name}" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-primary font-label text-label-md inline-flex items-center justify-center">
                <span data-design-text-token="label-md">Detail</span>
              </button>
              <button type="button" data-remove-cust="${c.phone}" class="min-h-touch-min px-gutter-sm rounded-full text-error font-label text-label-md inline-flex items-center justify-center">
                <span data-design-text-token="label-md">Nonaktifkan pelanggan</span>
              </button>
            </div>
          `;
          pelangganList.appendChild(card);
        });
      }

      searchInput.addEventListener('input', renderCustomers);
      pelangganList.addEventListener('click', (e) => {
        const det = e.target.closest('[data-detail-name]');
        if (det) {
          detailName.textContent = det.getAttribute('data-detail-name');
          detailBackdrop.classList.remove('hidden');
          return;
        }
        const rem = e.target.closest('[data-remove-cust]');
        if (rem) {
          const phone = rem.getAttribute('data-remove-cust');
          const idx = customers.findIndex(x => x.phone === phone);
          if (idx >= 0) customers.splice(idx, 1);
          renderCustomers();
        }
      });

      document.getElementById('close-detail-btn').addEventListener('click', () => {
        detailBackdrop.classList.add('hidden');
      });

      // Promos
      const b1g1List = document.getElementById('b1g1-list');
      const b1g1Empty = document.getElementById('b1g1-empty');

      function renderPromos() {
        b1g1List.innerHTML = '';
        b1g1Empty.classList.toggle('hidden', promos.length > 0);
        promos.forEach((p, idx) => {
          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';
          card.innerHTML = `
            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${p.title}</span>
                <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">${p.desc}</span>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked="${p.active ? 'true' : 'false'}"
                data-toggle-promo="${idx}"
                class="min-w-touch-min min-h-touch-min inline-flex items-center justify-end shrink-0"
                aria-label="Promo aktif"
              >
                <span class="w-12 h-7 rounded-full ${p.active ? 'bg-primary justify-end' : 'bg-outline justify-start'} p-1 flex items-center transition-colors duration-state-change">
                  <span class="w-5 h-5 rounded-full bg-surface shadow-sm"></span>
                </span>
              </button>
            </div>
            <div class="flex items-center justify-between pt-gutter-xs border-t border-outline-variant/60">
              <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Promo aktif</span>
              <button type="button" data-del-promo="${idx}" class="min-h-touch-min px-gutter-sm text-error font-label text-label-md">
                <span data-design-text-token="label-md">Hapus promo</span>
              </button>
            </div>
          `;
          b1g1List.appendChild(card);
        });
      }

      b1g1List.addEventListener('click', (e) => {
        const tog = e.target.closest('[data-toggle-promo]');
        if (tog) {
          const idx = Number(tog.getAttribute('data-toggle-promo'));
          promos[idx].active = !promos[idx].active;
          renderPromos();
          return;
        }
        const del = e.target.closest('[data-del-promo]');
        if (del) {
          promos.splice(Number(del.getAttribute('data-del-promo')), 1);
          renderPromos();
        }
      });

      // Vouchers
      const voucherList = document.getElementById('voucher-list');
      const voucherEmpty = document.getElementById('voucher-empty');

      function renderVouchers() {
        voucherList.innerHTML = '';
        voucherEmpty.classList.toggle('hidden', vouchers.length > 0);
        vouchers.forEach((v, idx) => {
          const pct = Math.round((v.used / v.max) * 100);
          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';
          card.innerHTML = `
            <div class="flex items-center justify-between gap-gutter-sm">
              <span class="px-gutter-sm py-0.5 rounded-DEFAULT bg-secondary-container text-on-secondary-container font-title text-title-md tabular-nums" data-design-text-token="title-md">${v.code}</span>
              <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">${v.value}</span>
            </div>
            <div class="flex flex-col gap-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Terpakai ${v.used} dari ${v.max}</span>
              <div class="w-full h-2 rounded-full bg-surface-container overflow-hidden">
                <div class="h-full bg-primary rounded-full" style="width: ${pct}%"></div>
              </div>
            </div>
            <div class="flex justify-end pt-gutter-xs border-t border-outline-variant/60">
              <button type="button" data-del-voucher="${idx}" class="min-h-touch-min px-gutter-sm text-error font-label text-label-md">
                <span data-design-text-token="label-md">Hapus voucher</span>
              </button>
            </div>
          `;
          voucherList.appendChild(card);
        });
      }

      voucherList.addEventListener('click', (e) => {
        const del = e.target.closest('[data-del-voucher]');
        if (del) {
          vouchers.splice(Number(del.getAttribute('data-del-voucher')), 1);
          renderVouchers();
        }
      });

      renderCustomers();
      renderPromos();
      renderVouchers();
    })();
  </script>


</body></html>
```

## Prompt 23 — Piutang

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Piutang — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center gap-gutter-sm">
      <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
      </button>
      <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Piutang</h1>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Header Card: Uang di Luar (belum dibayar) -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-xs" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Uang di Luar (belum dibayar)</span>
        <span id="total-outstanding" class="font-total text-total-lg text-secondary tabular-nums" data-design-text-token="total-lg">Rp285.000</span>
      </section>

      <!-- Filter Chips: Belum lunas | Lunas -->
      <div role="tablist" aria-label="Filter status piutang" class="grid grid-cols-2 gap-gutter-sm">
        <button id="filter-unpaid" role="tab" type="button" aria-selected="true" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Belum lunas</span>
        </button>
        <button id="filter-paid" role="tab" type="button" aria-selected="false" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Lunas</span>
        </button>
      </div>

      <!-- Piutang List -->
      <div id="piutang-list" class="flex flex-col gap-gutter-sm">
        <!-- Rendered by script -->
      </div>

      <!-- Empty State -->
      <div id="piutang-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
        <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">receipt_long</span>
        <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Tidak ada data.</p>
      </div>

    </main>

    <!-- Cicil Bottom Sheet -->
    <div id="cicil-sheet-backdrop" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/50 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="cicil-title" class="bg-surface rounded-t-sheet border-t border-outline-variant shadow-xl flex flex-col overflow-hidden">
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <header class="px-page-margin pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
          <div class="flex flex-col">
            <h2 id="cicil-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Catat Cicilan</h2>
            <span id="cicil-customer" class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Budi Wijaya • Sisa hutang: Rp100.000</span>
          </div>
          <button type="button" id="close-cicil-btn" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup sheet cicilan">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="px-page-margin py-gutter-md flex flex-col gap-gutter-md">
          <div class="flex flex-col gap-gutter-xs">
            <label for="input-cicil" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Jumlah dibayar</label>
            <div class="relative flex items-center">
              <span class="absolute left-gutter-md font-total text-total-md text-on-surface-variant pointer-events-none" data-design-text-token="total-md">Rp</span>
              <input id="input-cicil" type="number" inputmode="numeric" value="50000" class="w-full min-h-touch-min pl-14 pr-gutter-md py-gutter-sm rounded-DEFAULT bg-surface border border-outline text-on-surface font-total text-total-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
            </div>
          </div>

          <div class="flex items-center gap-gutter-sm">
            <button type="button" id="preset-cicil-50" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center tabular-nums">
              <span data-design-text-token="label-md">Cicilan Rp50.000</span>
            </button>
          </div>

          <div class="grid grid-cols-2 gap-gutter-sm pt-gutter-xs">
            <button type="button" id="btn-simpan-cicil" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
              <span data-design-text-token="label-lg">Simpan</span>
            </button>
            <button type="button" id="btn-lunasi" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm">
              <span data-design-text-token="label-lg">Lunasi</span>
            </button>
          </div>
        </div>
      </section>
    </div>

  </div>

  <script>
    (function () {
      const records = [
        {
          id: 'p1',
          name: 'Budi Wijaya',
          statusType: 'due',
          statusLabel: 'Jatuh tempo 20 Des',
          total: 150000,
          remaining: 100000,
          paid: false
        },
        {
          id: 'p2',
          name: 'Dedi Hartono',
          statusType: 'overdue',
          statusLabel: 'Lewat jatuh tempo 3 hari',
          total: 225000,
          remaining: 185000,
          paid: false
        },
        {
          id: 'p3',
          name: 'Sari Rahmawati',
          statusType: 'paid',
          statusLabel: 'Lunas 12 Des',
          total: 90000,
          remaining: 0,
          paid: true
        }
      ];

      let activeFilter = 'unpaid';
      let activeRecordId = null;

      const listEl = document.getElementById('piutang-list');
      const emptyEl = document.getElementById('piutang-empty');
      const totalEl = document.getElementById('total-outstanding');
      const filterUnpaid = document.getElementById('filter-unpaid');
      const filterPaid = document.getElementById('filter-paid');

      const sheetBackdrop = document.getElementById('cicil-sheet-backdrop');
      const cicilCustomer = document.getElementById('cicil-customer');
      const inputCicil = document.getElementById('input-cicil');

      function formatRp(num) {
        return 'Rp' + num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function badgeClass(type) {
        if (type === 'due') return 'bg-secondary-container text-on-secondary-container';
        if (type === 'overdue') return 'bg-error-container text-on-error-container';
        return 'bg-primary-container text-on-primary-container';
      }

      function render() {
        const unpaidSum = records.filter(r => !r.paid).reduce((s, r) => s + r.remaining, 0);
        totalEl.textContent = formatRp(unpaidSum);

        const filtered = records.filter(r => (activeFilter === 'unpaid' ? !r.paid : r.paid));
        listEl.innerHTML = '';
        emptyEl.classList.toggle('hidden', filtered.length > 0);

        filtered.forEach(r => {
          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';

          const actionsHtml = !r.paid ? `
            <div class="grid grid-cols-2 gap-gutter-sm pt-gutter-xs border-t border-outline-variant/60">
              <button type="button" data-cicil-id="${r.id}" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center">
                <span data-design-text-token="label-lg">Cicil</span>
              </button>
              <button type="button" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-primary font-label text-label-md inline-flex items-center justify-center gap-gutter-xs">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">chat</span>
                <span data-design-text-token="label-md">Tagih via WA</span>
              </button>
            </div>
          ` : '';

          card.innerHTML = `
            <div class="flex items-start justify-between gap-gutter-sm">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${r.name}</span>
              <span class="px-gutter-sm py-0.5 rounded-full ${badgeClass(r.statusType)} font-label text-label-md shrink-0" data-design-text-token="label-md">${r.statusLabel}</span>
            </div>
            <div class="flex items-baseline justify-between gap-gutter-sm">
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">tagihan ${formatRp(r.total)}</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Sisa hutang: ${formatRp(r.remaining)}</span>
            </div>
            ${actionsHtml}
          `;
          listEl.appendChild(card);
        });
      }

      filterUnpaid.addEventListener('click', () => {
        activeFilter = 'unpaid';
        filterUnpaid.setAttribute('aria-selected', 'true');
        filterPaid.setAttribute('aria-selected', 'false');
        filterUnpaid.className = 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        filterPaid.className = 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        render();
      });

      filterPaid.addEventListener('click', () => {
        activeFilter = 'paid';
        filterUnpaid.setAttribute('aria-selected', 'false');
        filterPaid.setAttribute('aria-selected', 'true');
        filterPaid.className = 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        filterUnpaid.className = 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        render();
      });

      listEl.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-cicil-id]');
        if (!btn) return;
        activeRecordId = btn.getAttribute('data-cicil-id');
        const rec = records.find(r => r.id === activeRecordId);
        if (!rec) return;
        cicilCustomer.textContent = `${rec.name} • Sisa hutang: ${formatRp(rec.remaining)}`;
        inputCicil.value = Math.min(50000, rec.remaining);
        sheetBackdrop.classList.remove('hidden');
      });

      document.getElementById('close-cicil-btn').addEventListener('click', () => {
        sheetBackdrop.classList.add('hidden');
      });

      document.getElementById('preset-cicil-50').addEventListener('click', () => {
        inputCicil.value = 50000;
      });

      document.getElementById('btn-simpan-cicil').addEventListener('click', () => {
        const rec = records.find(r => r.id === activeRecordId);
        if (!rec) return;
        const pay = Math.max(0, Number(inputCicil.value) || 0);
        rec.remaining = Math.max(0, rec.remaining - pay);
        if (rec.remaining === 0) {
          rec.paid = true;
          rec.statusType = 'paid';
          rec.statusLabel = 'Lunas 12 Des';
        }
        sheetBackdrop.classList.add('hidden');
        render();
      });

      document.getElementById('btn-lunasi').addEventListener('click', () => {
        const rec = records.find(r => r.id === activeRecordId);
        if (!rec) return;
        rec.remaining = 0;
        rec.paid = true;
        rec.statusType = 'paid';
        rec.statusLabel = 'Lunas 12 Des';
        sheetBackdrop.classList.add('hidden');
        render();
      });

      render();
    })();
  </script>


</body></html>
```

## Prompt 23 — Piutang (Tablet)

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Piutang (Tablet) — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[1024px] max-w-4xl mx-auto bg-background flex flex-col" data-stitch-vh="min-h-[1024px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-gutter-lg pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-md">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Piutang</h1>
      </div>

      <!-- Filter Chips -->
      <div role="tablist" aria-label="Filter status piutang" class="flex items-center gap-gutter-sm">
        <button id="t-filter-unpaid" role="tab" type="button" aria-selected="true" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center">
          <span data-design-text-token="label-lg">Belum lunas</span>
        </button>
        <button id="t-filter-paid" role="tab" type="button" aria-selected="false" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
          <span data-design-text-token="label-lg">Lunas</span>
        </button>
      </div>
    </header>

    <!-- Two-Column Tablet Master-Detail Layout -->
    <main class="flex-1 px-gutter-lg py-gutter-md grid grid-cols-12 gap-gutter-lg items-start">

      <!-- Left Column: Summary + List -->
      <section class="col-span-6 flex flex-col gap-gutter-md">
        <div class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-xs">
          <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Uang di Luar (belum dibayar)</span>
          <span id="t-total-outstanding" class="font-total text-total-lg text-secondary tabular-nums" data-design-text-token="total-lg">Rp285.000</span>
        </div>

        <div id="t-list" class="flex flex-col gap-gutter-sm">
          <!-- Rendered by script -->
        </div>

        <div id="t-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">receipt_long</span>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Tidak ada data.</p>
        </div>
      </section>

      <!-- Right Column: Detail / Cicil Panel -->
      <section class="col-span-6 bg-surface rounded-card border border-outline-variant p-gutter-lg shadow-sm min-h-[420px] flex flex-col justify-center">
        <!-- Empty Selection Prompt -->
        <div id="t-detail-empty" class="flex flex-col items-center text-center gap-gutter-sm py-gutter-xl">
          <span class="w-14 h-14 rounded-full bg-surface-container-low text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-headline-sm" aria-hidden="true">payments</span>
          </span>
          <p class="font-title text-title-md text-on-surface-variant text-pretty" data-design-text-token="title-md">Pilih kasbon di kiri untuk mencatat cicilan</p>
        </div>

        <!-- Active Cicil Detail Form -->
        <div id="t-detail-form" class="hidden flex-col gap-gutter-md">
          <div class="flex items-start justify-between gap-gutter-sm pb-gutter-sm border-b border-outline-variant/60">
            <div class="flex flex-col">
              <h2 id="t-detail-name" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Budi Wijaya</h2>
              <span id="t-detail-sub" class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">tagihan Rp150.000 • Sisa hutang: Rp100.000</span>
            </div>
          </div>

          <div class="flex flex-col gap-gutter-xs">
            <label for="t-input-cicil" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Jumlah dibayar</label>
            <div class="relative flex items-center">
              <span class="absolute left-gutter-md font-total text-total-md text-on-surface-variant pointer-events-none" data-design-text-token="total-md">Rp</span>
              <input id="t-input-cicil" type="number" inputmode="numeric" value="50000" class="w-full min-h-touch-min pl-14 pr-gutter-md py-gutter-sm rounded-DEFAULT bg-surface border border-outline text-on-surface font-total text-total-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
            </div>
          </div>

          <div class="flex items-center gap-gutter-sm">
            <button type="button" id="t-preset-50" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center tabular-nums">
              <span data-design-text-token="label-md">Cicilan Rp50.000</span>
            </button>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-primary font-label text-label-md inline-flex items-center gap-gutter-xs">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">chat</span>
              <span data-design-text-token="label-md">Tagih via WA</span>
            </button>
          </div>

          <div class="grid grid-cols-2 gap-gutter-sm pt-gutter-sm">
            <button type="button" id="t-btn-simpan" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
              <span data-design-text-token="label-lg">Simpan</span>
            </button>
            <button type="button" id="t-btn-lunasi" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm">
              <span data-design-text-token="label-lg">Lunasi</span>
            </button>
          </div>
        </div>
      </section>

    </main>

  </div>

  <script>
    (function () {
      const records = [
        { id: 'p1', name: 'Budi Wijaya', statusType: 'due', statusLabel: 'Jatuh tempo 20 Des', total: 150000, remaining: 100000, paid: false },
        { id: 'p2', name: 'Dedi Hartono', statusType: 'overdue', statusLabel: 'Lewat jatuh tempo 3 hari', total: 225000, remaining: 185000, paid: false },
        { id: 'p3', name: 'Sari Rahmawati', statusType: 'paid', statusLabel: 'Lunas 12 Des', total: 90000, remaining: 0, paid: true }
      ];

      let activeFilter = 'unpaid';
      let selectedId = null;

      const listEl = document.getElementById('t-list');
      const emptyEl = document.getElementById('t-empty');
      const totalEl = document.getElementById('t-total-outstanding');
      const detailEmpty = document.getElementById('t-detail-empty');
      const detailForm = document.getElementById('t-detail-form');
      const detailName = document.getElementById('t-detail-name');
      const detailSub = document.getElementById('t-detail-sub');
      const inputCicil = document.getElementById('t-input-cicil');

      function formatRp(num) {
        return 'Rp' + num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function badgeClass(type) {
        if (type === 'due') return 'bg-secondary-container text-on-secondary-container';
        if (type === 'overdue') return 'bg-error-container text-on-error-container';
        return 'bg-primary-container text-on-primary-container';
      }

      function render() {
        const unpaidSum = records.filter(r => !r.paid).reduce((s, r) => s + r.remaining, 0);
        totalEl.textContent = formatRp(unpaidSum);

        const filtered = records.filter(r => (activeFilter === 'unpaid' ? !r.paid : r.paid));
        listEl.innerHTML = '';
        emptyEl.classList.toggle('hidden', filtered.length > 0);

        filtered.forEach(r => {
          const card = document.createElement('button');
          card.type = 'button';
          card.className = 'w-full bg-surface rounded-card border ' +
            (selectedId === r.id ? 'border-primary ring-1 ring-primary' : 'border-outline-variant') +
            ' p-gutter-md shadow-sm flex flex-col gap-gutter-xs text-left';

          card.innerHTML = `
            <div class="w-full flex items-center justify-between gap-gutter-sm">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${r.name}</span>
              <span class="px-gutter-sm py-0.5 rounded-full ${badgeClass(r.statusType)} font-label text-label-md shrink-0" data-design-text-token="label-md">${r.statusLabel}</span>
            </div>
            <div class="w-full flex items-baseline justify-between gap-gutter-sm">
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">tagihan ${formatRp(r.total)}</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Sisa hutang: ${formatRp(r.remaining)}</span>
            </div>
          `;
          card.addEventListener('click', () => {
            if (r.paid) return;
            selectedId = r.id;
            detailEmpty.classList.add('hidden');
            detailForm.classList.remove('hidden');
            detailForm.classList.add('flex');
            detailName.textContent = r.name;
            detailSub.textContent = `tagihan ${formatRp(r.total)} • Sisa hutang: ${formatRp(r.remaining)}`;
            inputCicil.value = Math.min(50000, r.remaining);
            render();
          });
          listEl.appendChild(card);
        });
      }

      document.getElementById('t-filter-unpaid').addEventListener('click', () => {
        activeFilter = 'unpaid';
        document.getElementById('t-filter-unpaid').className = 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center';
        document.getElementById('t-filter-paid').className = 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center';
        render();
      });

      document.getElementById('t-filter-paid').addEventListener('click', () => {
        activeFilter = 'paid';
        document.getElementById('t-filter-paid').className = 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center';
        document.getElementById('t-filter-unpaid').className = 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center';
        render();
      });

      document.getElementById('t-preset-50').addEventListener('click', () => {
        inputCicil.value = 50000;
      });

      document.getElementById('t-btn-simpan').addEventListener('click', () => {
        const rec = records.find(r => r.id === selectedId);
        if (!rec) return;
        rec.remaining = Math.max(0, rec.remaining - (Number(inputCicil.value) || 0));
        if (rec.remaining === 0) {
          rec.paid = true;
          rec.statusType = 'paid';
          rec.statusLabel = 'Lunas 12 Des';
        }
        detailSub.textContent = `tagihan ${formatRp(rec.total)} • Sisa hutang: ${formatRp(rec.remaining)}`;
        render();
      });

      document.getElementById('t-btn-lunasi').addEventListener('click', () => {
        const rec = records.find(r => r.id === selectedId);
        if (!rec) return;
        rec.remaining = 0;
        rec.paid = true;
        rec.statusType = 'paid';
        rec.statusLabel = 'Lunas 12 Des';
        detailForm.classList.add('hidden');
        detailEmpty.classList.remove('hidden');
        selectedId = null;
        render();
      });

      render();
    })();
  </script>


</body></html>
```

## Prompt 24 — Supplier & Pembelian

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Supplier &amp; Pembelian — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex flex-col gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Supplier &amp; Pembelian</h1>
      </div>

      <!-- Tabs: Supplier | Purchase Order -->
      <div role="tablist" aria-label="Supplier dan Purchase Order" class="grid grid-cols-2 gap-gutter-sm">
        <button id="tab-supplier" role="tab" type="button" aria-selected="true" aria-controls="panel-supplier" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Supplier</span>
        </button>
        <button id="tab-po" role="tab" type="button" aria-selected="false" aria-controls="panel-po" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Purchase Order</span>
        </button>
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- TAB 1: SUPPLIER -->
      <section id="panel-supplier" role="tabpanel" aria-labelledby="tab-supplier" class="flex flex-col gap-gutter-md">
        <button id="open-add-sup-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shadow-sm active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">add_business</span>
          <span data-design-text-token="label-lg">Tambah Supplier</span>
        </button>

        <!-- Add Supplier Form -->
        <form id="add-sup-form" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Supplier baru</h2>
          <div class="flex flex-col gap-gutter-xs">
            <label for="sup-name" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama supplier</label>
            <input id="sup-name" type="text" placeholder="Contoh: PT Sumber Pangan Jaya" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
          <div class="flex flex-col gap-gutter-xs">
            <label for="sup-phone" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Telepon (opsional)</label>
            <input id="sup-phone" type="tel" inputmode="tel" placeholder="0812-xxxx-xxxx" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
          <div class="flex flex-col gap-gutter-xs">
            <label for="sup-address" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Alamat (opsional)</label>
            <input id="sup-address" type="text" placeholder="Jl. Raya Pasar Minggu No. 14" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
          </div>
          <div class="grid grid-cols-2 gap-gutter-sm">
            <button type="button" id="cancel-sup-btn" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg">
              <span data-design-text-token="label-lg">Batal</span>
            </button>
            <button type="submit" class="min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg">
              <span data-design-text-token="label-lg">Simpan</span>
            </button>
          </div>
        </form>

        <!-- Supplier List -->
        <div id="sup-list" class="flex flex-col gap-gutter-sm">
          <!-- Rendered by script -->
        </div>

        <!-- Supplier Empty State -->
        <div id="sup-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">storefront</span>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Belum ada supplier.</p>
        </div>
      </section>

      <!-- TAB 2: PURCHASE ORDER -->
      <section id="panel-po" role="tabpanel" aria-labelledby="tab-po" class="hidden flex flex-col gap-gutter-md">
        <button id="open-create-po-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shadow-sm active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">post_add</span>
          <span data-design-text-token="label-lg">Buat PO</span>
        </button>

        <!-- PO List -->
        <div id="po-list" class="flex flex-col gap-gutter-sm">
          <!-- Rendered by script -->
        </div>

        <!-- PO Empty State -->
        <div id="po-empty" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">receipt_long</span>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Belum ada purchase order.</p>
        </div>
      </section>

    </main>

    <!-- Create PO Sheet -->
    <div id="create-po-backdrop" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/50 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="create-po-title" class="bg-surface rounded-t-sheet border-t border-outline-variant shadow-xl flex flex-col max-h-[777px] overflow-hidden" data-stitch-vh="max-h-[777px]===max-h-[88vh]">
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center shrink-0">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <header class="px-page-margin pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm shrink-0">
          <h2 id="create-po-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Buat PO</h2>
          <button type="button" id="close-po-btn" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup Buat PO">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="px-page-margin py-gutter-md flex flex-col gap-gutter-md overflow-y-auto">
          <div class="flex flex-col gap-gutter-xs">
            <label for="po-supplier-select" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Pilih Supplier</label>
            <select id="po-supplier-select" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-lg focus:border-primary focus:ring-1 focus:ring-primary">
              <option value="PT Sumber Pangan Jaya">PT Sumber Pangan Jaya</option>
              <option value="CV Kopi Nusantara">CV Kopi Nusantara</option>
            </select>
          </div>

          <div class="flex items-center justify-between">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Daftar Item</span>
            <button type="button" id="add-po-item-btn" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center gap-gutter-xs">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
              <span data-design-text-token="label-md">Tambah item</span>
            </button>
          </div>

          <div id="po-form-items" class="flex flex-col gap-gutter-sm">
            <!-- Rendered by script -->
          </div>

          <div class="bg-surface-container-low rounded-card p-gutter-md flex items-center justify-between">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Total PO</span>
            <span id="po-form-total" class="font-total text-total-md text-primary tabular-nums" data-design-text-token="total-md">Rp1.250.000</span>
          </div>

          <button type="button" id="save-po-btn" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm">
            <span data-design-text-token="label-lg">Simpan PO</span>
          </button>
        </div>
      </section>
    </div>

  </div>

  <script>
    (function () {
      const suppliers = [
        { name: 'PT Sumber Pangan Jaya', phone: '0812-8899-7766', address: 'Jl. Raya Pasar Minggu No. 14' },
        { name: 'CV Kopi Nusantara', phone: '0811-2233-4455', address: 'Jl. Kemang Selatan No. 8' }
      ];

      const pos = [
        { number: 'PO-20261211-01', supplier: 'PT Sumber Pangan Jaya', total: 1250000, status: 'Draf' },
        { number: 'PO-20261210-04', supplier: 'CV Kopi Nusantara', total: 850000, status: 'Dipesan' },
        { number: 'PO-20261208-02', supplier: 'PT Sumber Pangan Jaya', total: 420000, status: 'Diterima' },
        { number: 'PO-20261205-01', supplier: 'CV Kopi Nusantara', total: 310000, status: 'Dibatalkan' }
      ];

      const poFormItems = [
        { product: 'Biji Kopi Arabika 1kg', qty: 5, price: 150000 },
        { product: 'Roti Tawar Tebal', qty: 20, price: 25000 }
      ];

      function formatRp(num) {
        return 'Rp' + num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      const tabSup = document.getElementById('tab-supplier');
      const tabPo = document.getElementById('tab-po');
      const panelSup = document.getElementById('panel-supplier');
      const panelPo = document.getElementById('panel-po');

      function switchTab(tab) {
        const isSup = tab === 'supplier';
        tabSup.setAttribute('aria-selected', isSup ? 'true' : 'false');
        tabPo.setAttribute('aria-selected', isSup ? 'false' : 'true');
        tabSup.className = isSup
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        tabPo.className = !isSup
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';
        panelSup.classList.toggle('hidden', !isSup);
        panelPo.classList.toggle('hidden', isSup);
      }

      tabSup.addEventListener('click', () => switchTab('supplier'));
      tabPo.addEventListener('click', () => switchTab('po'));

      // Suppliers
      const supList = document.getElementById('sup-list');
      const supEmpty = document.getElementById('sup-empty');
      const addSupForm = document.getElementById('add-sup-form');

      function renderSuppliers() {
        supList.innerHTML = '';
        supEmpty.classList.toggle('hidden', suppliers.length > 0);
        suppliers.forEach(s => {
          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-xs';
          card.innerHTML = `
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${s.name}</span>
            <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">${s.phone}</span>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">${s.address}</span>
          `;
          supList.appendChild(card);
        });
      }

      document.getElementById('open-add-sup-btn').addEventListener('click', () => {
        addSupForm.classList.remove('hidden');
      });
      document.getElementById('cancel-sup-btn').addEventListener('click', () => {
        addSupForm.classList.add('hidden');
      });
      addSupForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const name = document.getElementById('sup-name').value.trim();
        if (!name) return;
        suppliers.unshift({
          name,
          phone: document.getElementById('sup-phone').value.trim() || '—',
          address: document.getElementById('sup-address').value.trim() || '—'
        });
        document.getElementById('sup-name').value = '';
        document.getElementById('sup-phone').value = '';
        document.getElementById('sup-address').value = '';
        addSupForm.classList.add('hidden');
        renderSuppliers();
      });

      // POs
      const poList = document.getElementById('po-list');
      const poEmpty = document.getElementById('po-empty');

      function statusChipClass(st) {
        if (st === 'Draf') return 'bg-surface-container-high text-on-surface-variant';
        if (st === 'Dipesan') return 'bg-tertiary-container text-on-tertiary-container';
        if (st === 'Diterima') return 'bg-primary-container text-on-primary-container';
        return 'bg-error-container text-on-error-container';
      }

      function renderPOs() {
        poList.innerHTML = '';
        poEmpty.classList.toggle('hidden', pos.length > 0);
        pos.forEach((po, idx) => {
          let actionBtns = `
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-md">
              <span data-design-text-token="label-md">Bagikan PO</span>
            </button>
          `;
          if (po.status === 'Draf') {
            actionBtns += `
              <button type="button" data-po-status="Dipesan" data-idx="${idx}" class="min-h-touch-min px-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-md">
                <span data-design-text-token="label-md">Tandai Dipesan</span>
              </button>
              <button type="button" data-po-status="Dibatalkan" data-idx="${idx}" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-error text-error font-label text-label-md">
                <span data-design-text-token="label-md">Batalkan PO</span>
              </button>
            `;
          } else if (po.status === 'Dipesan') {
            actionBtns += `
              <button type="button" data-po-status="Diterima" data-idx="${idx}" class="min-h-touch-min px-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-md">
                <span data-design-text-token="label-md">Terima Barang</span>
              </button>
              <button type="button" data-po-status="Dibatalkan" data-idx="${idx}" class="min-h-touch-min px-gutter-sm rounded-full bg-surface border border-error text-error font-label text-label-md">
                <span data-design-text-token="label-md">Batalkan PO</span>
              </button>
            `;
          }

          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';
          card.innerHTML = `
            <div class="flex items-center justify-between gap-gutter-sm">
              <span class="font-title text-title-md text-on-surface tabular-nums" data-design-text-token="title-md">${po.number}</span>
              <span class="px-gutter-sm py-0.5 rounded-full ${statusChipClass(po.status)} font-label text-label-md shrink-0" data-design-text-token="label-md">${po.status}</span>
            </div>
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">${po.supplier}</span>
            <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Total PO ${formatRp(po.total)}</span>
            <div class="flex flex-wrap items-center gap-gutter-xs pt-gutter-xs border-t border-outline-variant/60">
              ${actionBtns}
            </div>
          `;
          poList.appendChild(card);
        });
      }

      poList.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-po-status]');
        if (!btn) return;
        const idx = Number(btn.getAttribute('data-idx'));
        pos[idx].status = btn.getAttribute('data-po-status');
        renderPOs();
      });

      // Create PO Sheet
      const poBackdrop = document.getElementById('create-po-backdrop');
      const poFormItemsEl = document.getElementById('po-form-items');
      const poFormTotalEl = document.getElementById('po-form-total');

      function renderPoFormItems() {
        poFormItemsEl.innerHTML = '';
        let total = 0;
        poFormItems.forEach((item) => {
          total += item.qty * item.price;
          const row = document.createElement('div');
          row.className = 'bg-surface-container-low rounded-card p-gutter-sm flex items-center justify-between gap-gutter-sm';
          row.innerHTML = `
            <div class="flex flex-col">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${item.product}</span>
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">${item.qty} × ${formatRp(item.price)}</span>
            </div>
            <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">${formatRp(item.qty * item.price)}</span>
          `;
          poFormItemsEl.appendChild(row);
        });
        poFormTotalEl.textContent = formatRp(total);
      }

      document.getElementById('open-create-po-btn').addEventListener('click', () => {
        renderPoFormItems();
        poBackdrop.classList.remove('hidden');
      });
      document.getElementById('close-po-btn').addEventListener('click', () => {
        poBackdrop.classList.add('hidden');
      });
      document.getElementById('add-po-item-btn').addEventListener('click', () => {
        poFormItems.push({ product: 'Gula Aren Cair 1L', qty: 2, price: 45000 });
        renderPoFormItems();
      });
      document.getElementById('save-po-btn').addEventListener('click', () => {
        const supplier = document.getElementById('po-supplier-select').value;
        const total = poFormItems.reduce((s, it) => s + it.qty * it.price, 0);
        pos.unshift({
          number: 'PO-20261211-0' + (pos.length + 1),
          supplier,
          total,
          status: 'Draf'
        });
        poBackdrop.classList.add('hidden');
        renderPOs();
      });

      renderSuppliers();
      renderPOs();
    })();
  </script>


</body></html>
```

## Prompt 25 — Laporan Pajak

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Laporan Pajak — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <div class="flex flex-col min-w-0">
          <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Laporan Pajak</h1>
          <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Perkiraan PPh Final UMKM 0,5% • Tahun 2026</span>
        </div>
      </div>
      <span class="px-gutter-sm py-0.5 rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Owner</span>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Segmented Control: Orang Pribadi | Badan (CV/PT/Koperasi) -->
      <div role="tablist" aria-label="Jenis wajib pajak" class="grid grid-cols-2 gap-gutter-xs p-gutter-xs rounded-full bg-surface-container border border-outline-variant">
        <button id="seg-pribadi" role="tab" type="button" aria-selected="true" class="min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change">
          <span data-design-text-token="label-md">Orang Pribadi</span>
        </button>
        <button id="seg-badan" role="tab" type="button" aria-selected="false" class="min-h-touch-min px-gutter-sm rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change">
          <span data-design-text-token="label-md">Badan (CV/PT/Koperasi)</span>
        </button>
      </div>

      <!-- Other Business Revenue Field -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-xs">
        <label for="input-omzet-lain" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Omzet dari usaha lain (di luar aplikasi), setahun</label>
        <div class="relative flex items-center">
          <span class="absolute left-gutter-md font-money text-money-md text-on-surface-variant pointer-events-none" data-design-text-token="money-md">Rp</span>
          <input id="input-omzet-lain" type="number" inputmode="numeric" value="120000000" class="w-full min-h-touch-min pl-12 pr-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        </div>
      </section>

      <!-- Warning Banner when passed Rp500 juta -->
      <section id="threshold-warning" class="rounded-card bg-secondary-container text-on-secondary-container p-gutter-md border border-secondary/25 flex items-start gap-gutter-sm">
        <span class="material-symbols-outlined text-title-lg text-secondary shrink-0 mt-0.5" aria-hidden="true">warning</span>
        <p class="font-body text-body-md text-on-secondary-container text-pretty" data-design-text-token="body-md">Omzet melewati Rp500 juta pada bulan Agustus. Mulai September, selisih omzet di atas Rp500 juta dikenakan PPh Final 0,5%.</p>
      </section>

      <!-- Summary Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex flex-col gap-gutter-sm">
          <div class="flex items-center justify-between gap-gutter-sm">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Omzet dari aplikasi (Jan–sekarang)</span>
            <span class="font-money text-money-md text-on-surface tabular-nums shrink-0" data-design-text-token="money-md">Rp420.000.000</span>
          </div>
          <div class="flex items-center justify-between gap-gutter-sm">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Omzet usaha lain</span>
            <span id="summary-omzet-lain" class="font-money text-money-md text-on-surface tabular-nums shrink-0" data-design-text-token="money-md">Rp120.000.000</span>
          </div>
          <div class="pt-gutter-sm border-t border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Total omzet kumulatif</span>
            <span id="summary-omzet-total" class="font-money text-money-md text-primary tabular-nums shrink-0" data-design-text-token="money-md">Rp540.000.000</span>
          </div>
        </div>

        <!-- Progress Bar toward Rp500 juta threshold with marker -->
        <div id="threshold-block" class="flex flex-col gap-gutter-xs pt-gutter-xs">
          <div class="flex items-center justify-between gap-gutter-sm">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Batas bebas pajak Rp500 juta</span>
            <span id="threshold-pct" class="font-label text-label-md text-secondary tabular-nums" data-design-text-token="label-md">108%</span>
          </div>
          <div class="relative w-full h-3 rounded-full bg-surface-container overflow-visible">
            <div id="threshold-bar" class="h-full rounded-full bg-secondary" style="width: 100%"></div>
            <!-- Rp500 juta marker at 85% visual scale -->
            <div class="absolute top-1/2 -translate-y-1/2 left-[85%] w-0.5 h-5 bg-on-surface" aria-hidden="true"></div>
          </div>
          <div class="flex justify-end pr-[8%]">
            <span class="font-label text-label-sm text-on-surface-variant tabular-nums" data-design-text-token="label-sm">Marker Rp500 jt</span>
          </div>
        </div>

        <!-- PPh Estimate in Large Bold -->
        <div class="rounded-card bg-primary-container text-on-primary-container p-gutter-md flex flex-col gap-gutter-xs">
          <span id="pph-caption" class="font-label text-label-md text-on-primary-container" data-design-text-token="label-md">Perkiraan PPh Final 0,5% (kena pajak Rp40.000.000)</span>
          <span id="pph-estimate" class="font-total text-total-lg text-on-primary-container tabular-nums" data-design-text-token="total-lg">Rp200.000</span>
        </div>
      </section>

      <!-- Disclaimer Card -->
      <section class="rounded-card bg-surface-container-low border border-outline-variant p-gutter-md flex items-start gap-gutter-sm">
        <span class="material-symbols-outlined text-title-md text-on-surface-variant shrink-0 mt-0.5" aria-hidden="true">info</span>
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Perhitungan ini hanya perkiraan untuk membantu pencatatan dan bukan merupakan nasihat pajak resmi. Pastikan kembali nominal pelaporan bersama konsultan pajak atau melalui DJP Online.</p>
      </section>

    </main>

  </div>

  <script>
    (function () {
      const appRevenue = 420000000;
      const threshold = 500000000;
      let taxType = 'pribadi';

      const segPribadi = document.getElementById('seg-pribadi');
      const segBadan = document.getElementById('seg-badan');
      const inputOmzetLain = document.getElementById('input-omzet-lain');
      const summaryLain = document.getElementById('summary-omzet-lain');
      const summaryTotal = document.getElementById('summary-omzet-total');
      const thresholdWarning = document.getElementById('threshold-warning');
      const thresholdBlock = document.getElementById('threshold-block');
      const thresholdPct = document.getElementById('threshold-pct');
      const thresholdBar = document.getElementById('threshold-bar');
      const pphCaption = document.getElementById('pph-caption');
      const pphEstimate = document.getElementById('pph-estimate');

      function formatRp(num) {
        return 'Rp' + Math.round(num).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function updateTax() {
        const other = Math.max(0, Number(inputOmzetLain.value) || 0);
        const total = appRevenue + other;
        summaryLain.textContent = formatRp(other);
        summaryTotal.textContent = formatRp(total);

        if (taxType === 'pribadi') {
          thresholdBlock.classList.remove('hidden');
          const pct = Math.round((total / threshold) * 100);
          thresholdPct.textContent = pct + '%';
          const barWidth = Math.min(100, Math.round((total / threshold) * 85));
          thresholdBar.style.width = barWidth + '%';

          const passed = total > threshold;
          thresholdWarning.classList.toggle('hidden', !passed);
          thresholdBar.className = passed ? 'h-full rounded-full bg-secondary' : 'h-full rounded-full bg-primary';

          const taxable = Math.max(0, total - threshold);
          const tax = taxable * 0.005;
          pphCaption.textContent = passed
            ? `Perkiraan PPh Final 0,5% (kena pajak ${formatRp(taxable)})`
            : 'Perkiraan PPh Final 0,5% (di bawah batas Rp500 jt)';
          pphEstimate.textContent = formatRp(tax);
        } else {
          thresholdBlock.classList.add('hidden');
          thresholdWarning.classList.add('hidden');
          const tax = total * 0.005;
          pphCaption.textContent = 'Perkiraan PPh Final 0,5% (Badan — dari total omzet)';
          pphEstimate.textContent = formatRp(tax);
        }
      }

      segPribadi.addEventListener('click', () => {
        taxType = 'pribadi';
        segPribadi.setAttribute('aria-selected', 'true');
        segBadan.setAttribute('aria-selected', 'false');
        segPribadi.className = 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change';
        segBadan.className = 'min-h-touch-min px-gutter-sm rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change';
        updateTax();
      });

      segBadan.addEventListener('click', () => {
        taxType = 'badan';
        segPribadi.setAttribute('aria-selected', 'false');
        segBadan.setAttribute('aria-selected', 'true');
        segBadan.className = 'min-h-touch-min px-gutter-sm rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change';
        segPribadi.className = 'min-h-touch-min px-gutter-sm rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center text-center transition-colors duration-state-change';
        updateTax();
      });

      inputOmzetLain.addEventListener('input', updateTax);
      updateTax();
    })();
  </script>


</body></html>
```

## Prompt 26 — Impor Produk

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Impor Produk — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center gap-gutter-sm">
      <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Produk">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
      </button>
      <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Impor Produk</h1>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Intro & Action Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex flex-col gap-gutter-xs">
          <p class="font-body text-body-lg text-on-surface text-pretty" data-design-text-token="body-lg">Tambahkan banyak produk sekaligus dari file CSV</p>
          <span class="self-start px-gutter-sm py-0.5 rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md" data-design-text-token="label-md">Wajib: nama dan harga_jual</span>
        </div>

        <div class="flex flex-col gap-gutter-sm">
          <button type="button" class="w-full min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">download</span>
            <span data-design-text-token="label-lg">Download Template CSV</span>
          </button>

          <button id="pick-file-btn" type="button" class="w-full min-h-touch-min px-gutter-md rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shadow-sm active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">upload_file</span>
            <span data-design-text-token="label-lg">Pilih File CSV/XLSX</span>
          </button>
        </div>
      </section>

      <!-- State Switcher Pills -->
      <div class="grid grid-cols-3 gap-gutter-xs p-gutter-xs rounded-full bg-surface-container border border-outline-variant">
        <button type="button" data-import-state="checking" class="min-h-touch-min px-gutter-xs rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center">
          <span data-design-text-token="label-md">Memeriksa</span>
        </button>
        <button type="button" data-import-state="preview" class="min-h-touch-min px-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center">
          <span data-design-text-token="label-md">Pratinjau</span>
        </button>
        <button type="button" data-import-state="success" class="min-h-touch-min px-gutter-xs rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center">
          <span data-design-text-token="label-md">Selesai</span>
        </button>
      </div>

      <!-- STATE 1: Checking File with Progress -->
      <section id="state-checking" class="hidden bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <div class="flex items-center gap-gutter-sm">
          <span class="material-symbols-outlined text-title-lg text-primary animate-spin shrink-0" aria-hidden="true">progress_activity</span>
          <div class="flex flex-col">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Memeriksa file…</span>
            <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">produk_toko.csv • 12 dari 14 baris</span>
          </div>
        </div>
        <div class="w-full h-2.5 rounded-full bg-surface-container overflow-hidden">
          <div class="h-full bg-primary rounded-full" style="width: 75%"></div>
        </div>
      </section>

      <!-- STATE 2: Preview Table with Error Rows Highlighted Red -->
      <section id="state-preview" class="flex flex-col gap-gutter-md">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Pratinjau File</h2>
          <span class="px-gutter-sm py-0.5 rounded-full bg-error-container text-on-error-container font-label text-label-md tabular-nums" data-design-text-token="label-md">2 baris error</span>
        </div>

        <div class="bg-surface rounded-card border border-outline-variant shadow-sm overflow-x-auto">
          <table class="w-full text-left border-collapse">
            <thead>
              <tr class="bg-surface-container-low border-b border-outline-variant">
                <th class="px-gutter-sm py-gutter-sm font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">#</th>
                <th class="px-gutter-sm py-gutter-sm font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">nama</th>
                <th class="px-gutter-sm py-gutter-sm font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">harga_jual</th>
                <th class="px-gutter-sm py-gutter-sm font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Status</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-outline-variant/60">
              <tr>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">1</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface" data-design-text-token="body-md">Roti Bakar</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">25000</td>
                <td class="px-gutter-sm py-gutter-sm">
                  <span class="px-gutter-xs py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-sm" data-design-text-token="label-sm">Valid</span>
                </td>
              </tr>
              <tr>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">2</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface" data-design-text-token="body-md">Es Kopi Susu</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">18000</td>
                <td class="px-gutter-sm py-gutter-sm">
                  <span class="px-gutter-xs py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-sm" data-design-text-token="label-sm">Valid</span>
                </td>
              </tr>
              <!-- Error Row 1 -->
              <tr class="bg-error-container text-on-error-container">
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-error-container tabular-nums" data-design-text-token="body-md">3</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-error-container" data-design-text-token="body-md">Mie Goreng</td>
                <td class="px-gutter-sm py-gutter-sm font-label text-label-md text-on-error-container" data-design-text-token="label-md">(kosong)</td>
                <td class="px-gutter-sm py-gutter-sm font-label text-label-sm text-on-error-container" data-design-text-token="label-sm">Harga wajib</td>
              </tr>
              <!-- Error Row 2 -->
              <tr class="bg-error-container text-on-error-container">
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-error-container tabular-nums" data-design-text-token="body-md">4</td>
                <td class="px-gutter-sm py-gutter-sm font-label text-label-md text-on-error-container" data-design-text-token="label-md">(kosong)</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-error-container tabular-nums" data-design-text-token="body-md">12000</td>
                <td class="px-gutter-sm py-gutter-sm font-label text-label-sm text-on-error-container" data-design-text-token="label-sm">Nama wajib</td>
              </tr>
              <tr>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">5</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface" data-design-text-token="body-md">Air Mineral</td>
                <td class="px-gutter-sm py-gutter-sm font-body text-body-md text-on-surface tabular-nums" data-design-text-token="body-md">4000</td>
                <td class="px-gutter-sm py-gutter-sm">
                  <span class="px-gutter-xs py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-sm" data-design-text-token="label-sm">Valid</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <button id="confirm-import-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm active:scale-95 transition-transform duration-state-change tabular-nums">
          <span data-design-text-token="label-lg">Impor 12 Produk Valid</span>
        </button>
      </section>

      <!-- STATE 3: Success -->
      <section id="state-success" class="hidden bg-primary-container text-on-primary-container rounded-card p-gutter-lg flex flex-col items-center text-center gap-gutter-sm">
        <span class="w-12 h-12 rounded-full bg-primary text-on-primary flex items-center justify-center">
          <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">check_circle</span>
        </span>
        <p class="font-title text-title-md text-on-primary-container tabular-nums" data-design-text-token="title-md">12 produk berhasil diimpor.</p>
        <button type="button" class="min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center mt-gutter-xs">
          <span data-design-text-token="label-lg">Lihat Daftar Produk</span>
        </button>
      </section>

    </main>

  </div>

  <script>
    (function () {
      const stateChecking = document.getElementById('state-checking');
      const statePreview = document.getElementById('state-preview');
      const stateSuccess = document.getElementById('state-success');
      const stateBtns = document.querySelectorAll('[data-import-state]');

      function setState(st) {
        stateChecking.classList.toggle('hidden', st !== 'checking');
        statePreview.classList.toggle('hidden', st !== 'preview');
        stateSuccess.classList.toggle('hidden', st !== 'success');

        stateBtns.forEach(b => {
          const active = b.getAttribute('data-import-state') === st;
          b.className = active
            ? 'min-h-touch-min px-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center'
            : 'min-h-touch-min px-gutter-xs rounded-full text-on-surface-variant font-label text-label-md inline-flex items-center justify-center';
        });
      }

      stateBtns.forEach(btn => {
        btn.addEventListener('click', () => setState(btn.getAttribute('data-import-state')));
      });

      document.getElementById('pick-file-btn').addEventListener('click', () => {
        setState('checking');
        setTimeout(() => setState('preview'), 900);
      });

      document.getElementById('confirm-import-btn').addEventListener('click', () => {
        setState('success');
      });
    })();
  </script>


</body></html>
```

## Prompt 27 — Stock Opname

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Stock Opname — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-28" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex flex-col gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Produk">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <div class="flex flex-col">
          <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Stock Opname</h1>
          <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Hitung stok fisik di rak, ketik jumlahnya.</span>
        </div>
      </div>

      <!-- Search -->
      <div class="relative">
        <span class="material-symbols-outlined text-title-md text-on-surface-variant absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" aria-hidden="true">search</span>
        <input id="opname-search" type="search" placeholder="Cari produk" aria-label="Cari produk" class="w-full min-h-touch-min pl-10 pr-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-body text-body-md focus:border-primary focus:ring-1 focus:ring-primary">
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Product Opname Rows -->
      <div id="opname-list" class="flex flex-col gap-gutter-sm">
        <!-- Rendered by script -->
      </div>

      <!-- Large Difference Warning Banner + Owner PIN -->
      <section id="large-diff-banner" class="rounded-card bg-error-container text-on-error-container p-gutter-md border border-error/25 flex flex-col gap-gutter-sm">
        <div class="flex items-start gap-gutter-sm">
          <span class="material-symbols-outlined text-title-lg text-on-error-container shrink-0 mt-0.5" aria-hidden="true">warning</span>
          <p class="font-label text-label-lg text-on-error-container text-pretty" data-design-text-token="label-lg">Ada selisih besar: butuh PIN Pemilik saat disimpan.</p>
        </div>
        <div class="flex flex-col gap-gutter-xs">
          <label for="owner-pin-input" class="font-label text-label-md text-on-error-container" data-design-text-token="label-md">PIN Pemilik</label>
          <input id="owner-pin-input" type="password" inputmode="numeric" maxlength="6" placeholder="••••••" class="w-full min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-error text-on-surface font-body text-body-lg tabular-nums focus:border-error focus:ring-1 focus:ring-error">
        </div>
      </section>

    </main>

    <!-- Sticky Bottom Save Button -->
    <footer class="fixed bottom-0 left-0 right-0 z-20 max-w-md mx-auto bg-surface border-t border-outline-variant px-page-margin py-gutter-md shadow-lg">
      <button id="save-opname-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm active:scale-95 transition-transform duration-state-change tabular-nums" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span id="save-opname-label" data-design-text-token="label-lg">Simpan opname (3 produk)</span>
      </button>
    </footer>

  </div>

  <script>
    (function () {
      const items = [
        { id: 'o1', name: 'Roti Bakar', systemQty: 37, physicalQty: 37, reason: '' },
        { id: 'o2', name: 'Es Kopi Susu', systemQty: 24, physicalQty: 22, reason: '' },
        { id: 'o3', name: 'Mie Goreng', systemQty: 18, physicalQty: 8, reason: '' }
      ];

      const listEl = document.getElementById('opname-list');
      const searchInput = document.getElementById('opname-search');
      const largeDiffBanner = document.getElementById('large-diff-banner');
      const saveLabel = document.getElementById('save-opname-label');

      function getDiffBadge(diff) {
        if (diff === 0) {
          return {
            cls: 'bg-primary-container text-on-primary-container',
            text: '0'
          };
        }
        if (Math.abs(diff) >= 5) {
          return {
            cls: 'bg-error-container text-on-error-container',
            text: `${diff > 0 ? '+' : '−'}${Math.abs(diff)} (Besar)`
          };
        }
        return {
          cls: 'bg-secondary-container text-on-secondary-container',
          text: `${diff > 0 ? '+' : '−'}${Math.abs(diff)}`
        };
      }

      function updateLargeDiffBanner() {
        const hasLarge = items.some(it => Math.abs(it.physicalQty - it.systemQty) >= 5);
        largeDiffBanner.classList.toggle('hidden', !hasLarge);
      }

      function render() {
        const q = searchInput.value.trim().toLowerCase();
        const filtered = items.filter(it => it.name.toLowerCase().includes(q));
        listEl.innerHTML = '';
        saveLabel.textContent = `Simpan opname (${items.length} produk)`;

        filtered.forEach((it) => {
          const diff = it.physicalQty - it.systemQty;
          const badge = getDiffBadge(diff);
          const hasDiff = diff !== 0;

          const card = document.createElement('article');
          card.className = 'bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm';

          const reasonHtml = hasDiff ? `
            <div class="flex flex-col gap-gutter-xs pt-gutter-xs border-t border-outline-variant/60">
              <label class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Alasan (wajib)</label>
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pilih alasan untuk setiap produk yang berselisih</span>
              <select
                data-reason-id="${it.id}"
                class="w-full min-h-touch-min pl-gutter-md pr-10 rounded-DEFAULT bg-surface border border-outline text-on-surface font-body text-body-md focus:border-primary focus:ring-1 focus:ring-primary"
              >
                <option value="" ${it.reason === '' ? 'selected' : ''}>Pilih alasan…</option>
                <option value="rusak" ${it.reason === 'rusak' ? 'selected' : ''}>Barang rusak / kedaluwarsa</option>
                <option value="hitung" ${it.reason === 'hitung' ? 'selected' : ''}>Salah hitung sebelumnya</option>
                <option value="hilang" ${it.reason === 'hilang' ? 'selected' : ''}>Hilang / susut</option>
                <option value="internal" ${it.reason === 'internal' ? 'selected' : ''}>Pemakaian internal</option>
              </select>
            </div>
          ` : '';

          card.innerHTML = `
            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${it.name}</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Sistem: ${it.systemQty} pcs</span>
              </div>
              <span data-badge-id="${it.id}" class="px-gutter-sm py-0.5 rounded-full ${badge.cls} font-label text-label-md shrink-0 tabular-nums" data-design-text-token="label-md">${badge.text}</span>
            </div>

            <div class="flex items-center justify-between gap-gutter-sm">
              <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Stok fisik</span>
              <input
                type="number"
                inputmode="numeric"
                min="0"
                value="${it.physicalQty}"
                data-qty-id="${it.id}"
                aria-label="Stok fisik ${it.name}"
                class="w-28 min-h-touch-min px-gutter-md rounded-DEFAULT bg-surface border border-outline text-on-surface font-money text-money-md text-right tabular-nums focus:border-primary focus:ring-1 focus:ring-primary"
              >
            </div>
            ${reasonHtml}
          `;
          listEl.appendChild(card);
        });

        updateLargeDiffBanner();
      }

      listEl.addEventListener('change', (e) => {
        const qtyInput = e.target.closest('[data-qty-id]');
        if (qtyInput) {
          const id = qtyInput.getAttribute('data-qty-id');
          const item = items.find(x => x.id === id);
          if (item) {
            item.physicalQty = Math.max(0, Number(qtyInput.value) || 0);
            render();
          }
          return;
        }
        const reasonSel = e.target.closest('[data-reason-id]');
        if (reasonSel) {
          const id = reasonSel.getAttribute('data-reason-id');
          const item = items.find(x => x.id === id);
          if (item) item.reason = reasonSel.value;
        }
      });

      searchInput.addEventListener('input', render);

      render();
    })();
  </script>


</body></html>
```

## Prompt 28 — Pengaturan

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Pengaturan — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center gap-gutter-sm">
      <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
      </button>
      <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Pengaturan</h1>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Card 1: Tampilan -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Tampilan</h2>
        <div class="flex items-center justify-between gap-gutter-sm">
          <div class="flex items-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">dark_mode</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Tema Gelap</span>
          </div>
          <button id="switch-tema-gelap" type="button" role="switch" aria-checked="false" class="min-w-touch-min min-h-touch-min inline-flex items-center justify-end" aria-label="Tema Gelap">
            <span id="tema-track" class="w-12 h-7 rounded-full bg-outline p-1 flex items-center justify-start transition-colors duration-state-change">
              <span class="w-5 h-5 rounded-full bg-surface shadow-sm"></span>
            </span>
          </button>
        </div>
      </section>

      <!-- Card 2: Jenis usaha -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Jenis usaha</h2>
        <div class="grid grid-cols-2 gap-gutter-sm items-stretch">
          <button type="button" data-biz="ritel" aria-pressed="false" class="h-full min-h-touch-min rounded-card border border-outline-variant bg-surface p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change">
            <div class="w-full flex items-center justify-between gap-gutter-xs">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Ritel</span>
              <span class="material-symbols-outlined text-title-md text-on-surface-variant" aria-hidden="true">shopping_bag</span>
            </div>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Toko kelontong, minimarket, toko kosmetik</span>
          </button>

          <button type="button" data-biz="fnb" aria-pressed="true" class="h-full min-h-touch-min rounded-card border-2 border-primary bg-primary-container/30 p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change">
            <div class="w-full flex items-center justify-between gap-gutter-xs">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">F&amp;B</span>
              <span class="material-symbols-outlined text-title-md text-primary" aria-hidden="true">restaurant</span>
            </div>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Warung makan, kafe, kedai kopi</span>
          </button>
        </div>
        <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Mengganti jenis usaha tidak menghapus data.</p>
      </section>

      <!-- Card 3: Perangkat & Pembayaran -->
      <section class="bg-surface rounded-card border border-outline-variant shadow-sm overflow-hidden flex flex-col">
        <div class="px-gutter-md pt-gutter-md pb-gutter-xs">
          <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Perangkat &amp; Pembayaran</h2>
        </div>

        <button type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low border-b border-outline-variant/50 text-left">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">print</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Printer</span>
          </div>
          <div class="flex items-center gap-gutter-xs shrink-0">
            <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">POS-58B</span>
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">chevron_right</span>
          </div>
        </button>

        <button type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">payments</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Pembayaran</span>
          </div>
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">chevron_right</span>
        </button>
      </section>

      <!-- Card 4: Sinkronisasi -->
      <section class="bg-surface rounded-card border border-outline-variant shadow-sm overflow-hidden flex flex-col">
        <div class="px-gutter-md pt-gutter-md pb-gutter-xs flex items-center justify-between">
          <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Sinkronisasi</h2>
        </div>

        <div class="px-gutter-md py-gutter-sm flex flex-col gap-gutter-xs border-b border-outline-variant/50">
          <div class="flex items-center justify-between">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Menunggu dikirim: 3</span>
            <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md tabular-nums" data-design-text-token="label-md">3</span>
          </div>
          <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Terakhir terkirim: 10.30</span>
        </div>

        <button type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">sync</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Sinkronisasi antar perangkat</span>
          </div>
          <div class="flex items-center gap-gutter-xs shrink-0">
            <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">Aktif</span>
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">chevron_right</span>
          </div>
        </button>
      </section>

      <!-- Card 5: Keamanan & Data -->
      <section class="bg-surface rounded-card border border-outline-variant shadow-sm overflow-hidden flex flex-col">
        <div class="px-gutter-md pt-gutter-md pb-gutter-xs">
          <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Keamanan &amp; Data</h2>
        </div>

        <button type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low border-b border-outline-variant/50 text-left">
          <div class="flex items-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">cloud_upload</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Backup &amp; Pulihkan</span>
          </div>
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">chevron_right</span>
        </button>

        <button type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low border-b border-outline-variant/50 text-left">
          <div class="flex items-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">shield</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Keamanan</span>
          </div>
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">chevron_right</span>
        </button>

        <button type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low border-b border-outline-variant/50 text-left">
          <div class="flex items-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">pin</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Ganti PIN</span>
          </div>
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">chevron_right</span>
        </button>

        <button type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left">
          <div class="flex items-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">help</span>
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Bantuan</span>
          </div>
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">chevron_right</span>
        </button>
      </section>

      <!-- Card 6: Data demo (demo build only) -->
      <section class="bg-surface-container-low rounded-card border border-outline-variant p-gutter-md flex flex-col gap-gutter-sm">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Data demo</h2>
          <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md" data-design-text-token="label-md">Khusus build demo</span>
        </div>
        <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Muat ulang atau hapus contoh data toko untuk pengujian.</p>
        <button type="button" class="w-full min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
          <span data-design-text-token="label-lg">Reset Data Demo</span>
        </button>
      </section>

    </main>

  </div>

  <script>
    (function () {
      let darkTheme = false;
      const switchTema = document.getElementById('switch-tema-gelap');
      const temaTrack = document.getElementById('tema-track');

      switchTema.addEventListener('click', () => {
        darkTheme = !darkTheme;
        switchTema.setAttribute('aria-checked', darkTheme ? 'true' : 'false');
        temaTrack.className = darkTheme
          ? 'w-12 h-7 rounded-full bg-primary p-1 flex items-center justify-end transition-colors duration-state-change'
          : 'w-12 h-7 rounded-full bg-outline p-1 flex items-center justify-start transition-colors duration-state-change';
      });

      const bizBtns = document.querySelectorAll('[data-biz]');
      bizBtns.forEach(btn => {
        btn.addEventListener('click', () => {
          bizBtns.forEach(b => {
            const active = b === btn;
            b.setAttribute('aria-pressed', active ? 'true' : 'false');
            b.className = active
              ? 'h-full min-h-touch-min rounded-card border-2 border-primary bg-primary-container/30 p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change'
              : 'h-full min-h-touch-min rounded-card border border-outline-variant bg-surface p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change';
          });
        });
      });
    })();
  </script>


</body></html>
```

## Prompt 29 — Printer

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Printer — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Pengaturan">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Printer</h1>
      </div>
      <button type="button" id="btn-refresh" class="min-w-touch-min min-h-touch-min -mr-gutter-sm rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Muat ulang daftar printer">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">refresh</span>
      </button>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Info Text -->
      <div class="flex items-start gap-gutter-sm px-gutter-sm">
        <span class="material-symbols-outlined text-title-md text-primary shrink-0 mt-0.5" aria-hidden="true">bluetooth</span>
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
          Pilih printer thermal Bluetooth (58mm atau 80mm) yang sudah dipasangkan di pengaturan HP untuk mencetak struk transaksi.
        </p>
      </div>

      <!-- State Preview Switcher (for testing all Bluetooth & empty states) -->
      <section aria-label="Simulasi kondisi Bluetooth" class="flex flex-wrap gap-gutter-xs">
        <button type="button" data-state="ready" class="state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Terhubung</span>
        </button>
        <button type="button" data-state="empty" class="state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Kosong</span>
        </button>
        <button type="button" data-state="bt-off" class="state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">BT Mati</span>
        </button>
        <button type="button" data-state="denied" class="state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Izin Ditolak</span>
        </button>
        <button type="button" data-state="unsupported" class="state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Tidak Didukung</span>
        </button>
      </section>

      <!-- Error Banners -->
      <section id="error-banner-off" class="hidden rounded-card bg-error-container text-on-error-container p-gutter-md flex items-start gap-gutter-sm" role="alert">
        <span class="material-symbols-outlined text-title-lg text-error shrink-0" aria-hidden="true">bluetooth_disabled</span>
        <div class="flex-1 flex flex-col gap-gutter-xs">
          <p class="font-title text-title-md text-on-error-container" data-design-text-token="title-md">Bluetooth mati. Nyalakan Bluetooth dulu.</p>
          <p class="font-body text-body-md text-on-error-container text-pretty" data-design-text-token="body-md">Aktifkan Bluetooth di pengaturan HP agar aplikasi bisa mencari printer thermal.</p>
        </div>
      </section>

      <section id="error-banner-denied" class="hidden rounded-card bg-error-container text-on-error-container p-gutter-md flex items-start gap-gutter-sm" role="alert">
        <span class="material-symbols-outlined text-title-lg text-error shrink-0" aria-hidden="true">block</span>
        <div class="flex-1 flex flex-col gap-gutter-xs">
          <p class="font-title text-title-md text-on-error-container" data-design-text-token="title-md">Izin Bluetooth ditolak.</p>
          <p class="font-body text-body-md text-on-error-container text-pretty" data-design-text-token="body-md">Buka Pengaturan Aplikasi dan izinkan akses Perangkat Terdekat untuk menghubungkan printer.</p>
        </div>
      </section>

      <section id="error-banner-unsupported" class="hidden rounded-card bg-error-container text-on-error-container p-gutter-md flex items-start gap-gutter-sm" role="alert">
        <span class="material-symbols-outlined text-title-lg text-error shrink-0" aria-hidden="true">devices</span>
        <div class="flex-1 flex flex-col gap-gutter-xs">
          <p class="font-title text-title-md text-on-error-container" data-design-text-token="title-md">HP ini tidak mendukung Bluetooth.</p>
          <p class="font-body text-body-md text-on-error-container text-pretty" data-design-text-token="body-md">Gunakan perangkat Android yang memiliki fitur Bluetooth untuk mencetak struk secara nirkabel.</p>
        </div>
      </section>

      <!-- Selected Printer Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex items-center justify-between gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center gap-gutter-sm min-w-0">
          <div id="selected-icon-wrap" class="w-11 h-11 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">print</span>
          </div>
          <div class="min-w-0 flex flex-col">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Status printer</span>
            <p id="selected-printer-label" class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Printer terpilih: RPP02N</p>
          </div>
        </div>
        <span id="selected-status-chip" class="px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Siap</span>
      </section>

      <!-- Paired Printers List -->
      <section class="bg-surface rounded-card border border-outline-variant shadow-sm overflow-hidden flex flex-col">
        <div class="px-gutter-md pt-gutter-md pb-gutter-xs flex items-center justify-between gap-gutter-sm">
          <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Printer yang sudah dipasangkan</h2>
          <span id="printer-count" class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">3 perangkat</span>
        </div>

        <!-- Paired List Items -->
        <div id="printer-list" role="radiogroup" aria-label="Printer yang sudah dipasangkan" class="flex flex-col divide-y divide-outline-variant/50">
          <button type="button" role="radio" aria-checked="true" data-printer="RPP02N" class="printer-row w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left transition-colors duration-state-change">
            <div class="flex items-center gap-gutter-sm min-w-0">
              <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">print</span>
              <div class="min-w-0 flex flex-col">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">RPP02N</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">00:11:22:33:44:55 • 58mm</span>
              </div>
            </div>
            <span class="radio-icon material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">radio_button_checked</span>
          </button>

          <button type="button" role="radio" aria-checked="false" data-printer="POS-58B" class="printer-row w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left transition-colors duration-state-change">
            <div class="flex items-center gap-gutter-sm min-w-0">
              <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">print</span>
              <div class="min-w-0 flex flex-col">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">POS-58B</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">66:32:9A:1B:4C:08 • 58mm</span>
              </div>
            </div>
            <span class="radio-icon material-symbols-outlined text-title-lg text-outline shrink-0" aria-hidden="true">radio_button_unchecked</span>
          </button>

          <button type="button" role="radio" aria-checked="false" data-printer="Epson TM-P20" class="printer-row w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left transition-colors duration-state-change">
            <div class="flex items-center gap-gutter-sm min-w-0">
              <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">print</span>
              <div class="min-w-0 flex flex-col">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Epson TM-P20</span>
                <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">A4:07:B6:11:90:2E • 80mm</span>
              </div>
            </div>
            <span class="radio-icon material-symbols-outlined text-title-lg text-outline shrink-0" aria-hidden="true">radio_button_unchecked</span>
          </button>
        </div>

        <!-- Empty State -->
        <div id="printer-empty" class="hidden px-gutter-md py-gutter-lg flex flex-col items-center text-center gap-gutter-xs">
          <span class="material-symbols-outlined text-headline-sm text-outline" aria-hidden="true">print_disabled</span>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Belum ada printer yang dipasangkan.</p>
        </div>
      </section>

      <!-- Actions: Tes cetak + Panduan Koneksi Bluetooth -->
      <section class="flex flex-col gap-gutter-sm pt-gutter-xs">
        <button id="btn-test-print" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">receipt_long</span>
          <span data-design-text-token="label-lg">Tes cetak</span>
        </button>

        <button id="btn-guide" type="button" class="w-full min-h-touch-min px-gutter-md rounded-full text-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs hover:bg-primary-container/30 transition-colors duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">help_outline</span>
          <span class="underline underline-offset-4" data-design-text-token="label-lg">Panduan Koneksi Bluetooth</span>
        </button>
      </section>

      <!-- Test Print Feedback Toast -->
      <div id="test-print-toast" class="hidden rounded-card bg-inverse-surface text-inverse-on-surface px-gutter-md py-gutter-sm flex items-center gap-gutter-sm shadow-sm" role="status">
        <span class="material-symbols-outlined text-title-md text-primary-container shrink-0" aria-hidden="true">check_circle</span>
        <span id="test-print-toast-text" class="font-body text-body-md text-inverse-on-surface" data-design-text-token="body-md">Struk uji coba dikirim ke RPP02N.</span>
      </div>

    </main>

    <!-- Bottom Sheet: Panduan Koneksi Bluetooth -->
    <div id="guide-backdrop" class="hidden fixed inset-0 z-30 bg-on-background/40 flex items-end justify-center">
      <div class="w-full max-w-md bg-surface rounded-t-sheet border-t border-outline-variant p-gutter-md flex flex-col gap-gutter-md shadow-lg" role="dialog" aria-modal="true" aria-labelledby="guide-title">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 id="guide-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Panduan Koneksi Bluetooth</h2>
          <button id="btn-close-guide" type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-sm rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Tutup panduan">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </div>

        <ol class="flex flex-col gap-gutter-sm font-body text-body-md text-on-surface-variant list-decimal pl-gutter-md">
          <li data-design-text-token="body-md">Nyalakan printer thermal Bluetooth dan pastikan lampu indikator menyala.</li>
          <li data-design-text-token="body-md">Buka Pengaturan Bluetooth di HP Android Anda, lalu pasangkan (pair) perangkat printer. Jika diminta PIN, masukkan 0000 atau 1234.</li>
          <li data-design-text-token="body-md">Kembali ke layar ini, ketuk ikon muat ulang di kanan atas, lalu pilih nama printer dan tekan Tes cetak.</li>
        </ol>

        <button id="btn-done-guide" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span data-design-text-token="label-lg">Mengerti</span>
        </button>
      </div>
    </div>

  </div>

  <script>
    (function () {
      var stateChips = document.querySelectorAll('.state-chip');
      var printerRows = document.querySelectorAll('.printer-row');
      var printerList = document.getElementById('printer-list');
      var printerEmpty = document.getElementById('printer-empty');
      var printerCount = document.getElementById('printer-count');
      var selectedLabel = document.getElementById('selected-printer-label');
      var selectedChip = document.getElementById('selected-status-chip');
      var selectedIconWrap = document.getElementById('selected-icon-wrap');
      var btnTestPrint = document.getElementById('btn-test-print');
      var toast = document.getElementById('test-print-toast');
      var toastText = document.getElementById('test-print-toast-text');

      var bannerOff = document.getElementById('error-banner-off');
      var bannerDenied = document.getElementById('error-banner-denied');
      var bannerUnsupported = document.getElementById('error-banner-unsupported');

      var guideBackdrop = document.getElementById('guide-backdrop');
      var btnGuide = document.getElementById('btn-guide');
      var btnCloseGuide = document.getElementById('btn-close-guide');
      var btnDoneGuide = document.getElementById('btn-done-guide');

      var currentPrinter = 'RPP02N';
      var currentState = 'ready';

      function updateSelectedCard() {
        var hasPrinter = currentState === 'ready' && currentPrinter;
        if (hasPrinter) {
          selectedLabel.textContent = 'Printer terpilih: ' + currentPrinter;
          selectedChip.textContent = 'Siap';
          selectedChip.className = 'px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0';
          selectedIconWrap.className = 'w-11 h-11 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0';
          btnTestPrint.disabled = false;
          btnTestPrint.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change';
        } else {
          selectedLabel.textContent = 'Printer terpilih: Belum dipilih';
          selectedChip.textContent = 'Belum dipilih';
          selectedChip.className = 'px-gutter-sm py-gutter-xs rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-md shrink-0';
          selectedIconWrap.className = 'w-11 h-11 rounded-full bg-surface-container-high text-on-surface-variant flex items-center justify-center shrink-0';
          btnTestPrint.disabled = true;
          btnTestPrint.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm opacity-60 cursor-not-allowed';
        }
      }

      function applyState(state) {
        currentState = state;
        toast.classList.add('hidden');
        bannerOff.classList.add('hidden');
        bannerDenied.classList.add('hidden');
        bannerUnsupported.classList.add('hidden');

        stateChips.forEach(function (chip) {
          var active = chip.getAttribute('data-state') === state;
          if (active) {
            chip.className = 'state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center';
          } else {
            chip.className = 'state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center';
          }
        });

        if (state === 'ready') {
          printerList.classList.remove('hidden');
          printerEmpty.classList.add('hidden');
          printerCount.textContent = '3 perangkat';
        } else {
          printerList.classList.add('hidden');
          printerEmpty.classList.remove('hidden');
          printerCount.textContent = '0 perangkat';
        }

        if (state === 'bt-off') bannerOff.classList.remove('hidden');
        if (state === 'denied') bannerDenied.classList.remove('hidden');
        if (state === 'unsupported') bannerUnsupported.classList.remove('hidden');

        updateSelectedCard();
      }

      stateChips.forEach(function (chip) {
        chip.addEventListener('click', function () {
          applyState(chip.getAttribute('data-state'));
        });
      });

      printerRows.forEach(function (row) {
        row.addEventListener('click', function () {
          currentPrinter = row.getAttribute('data-printer');
          printerRows.forEach(function (r) {
            var isSelected = r === row;
            r.setAttribute('aria-checked', String(isSelected));
            var icon = r.querySelector('.radio-icon');
            var leadIcon = r.querySelector('.material-symbols-outlined');
            if (isSelected) {
              icon.textContent = 'radio_button_checked';
              icon.className = 'radio-icon material-symbols-outlined text-title-lg text-primary shrink-0';
              leadIcon.className = 'material-symbols-outlined text-title-lg text-primary shrink-0';
            } else {
              icon.textContent = 'radio_button_unchecked';
              icon.className = 'radio-icon material-symbols-outlined text-title-lg text-outline shrink-0';
              leadIcon.className = 'material-symbols-outlined text-title-lg text-on-surface-variant shrink-0';
            }
          });
          updateSelectedCard();
        });
      });

      btnTestPrint.addEventListener('click', function () {
        if (btnTestPrint.disabled) return;
        toastText.textContent = 'Struk uji coba dikirim ke ' + currentPrinter + '.';
        toast.classList.remove('hidden');
      });

      btnGuide.addEventListener('click', function () {
        guideBackdrop.classList.remove('hidden');
      });

      function closeGuide() {
        guideBackdrop.classList.add('hidden');
      }

      btnCloseGuide.addEventListener('click', closeGuide);
      btnDoneGuide.addEventListener('click', closeGuide);
      guideBackdrop.addEventListener('click', function (e) {
        if (e.target === guideBackdrop) closeGuide();
      });

      applyState('ready');
    })();
  </script>


</body></html>
```

## Prompt 30 — Pembayaran

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Pembayaran — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Pengaturan">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Pembayaran</h1>
      </div>
      <span class="px-gutter-sm py-gutter-xs rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md inline-flex items-center gap-gutter-xs shrink-0">
        <span class="material-symbols-outlined text-label-lg" aria-hidden="true">lock</span>
        <span data-design-text-token="label-md">Khusus Pemilik</span>
      </span>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Section: Penyedia gateway -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Penyedia gateway</h2>
        <div class="grid grid-cols-2 gap-gutter-sm items-stretch">
          <button type="button" data-gateway="midtrans" aria-pressed="true" class="gateway-card h-full min-h-touch-min rounded-card border-2 border-primary bg-primary-container/30 p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change">
            <div class="w-full flex items-center justify-between gap-gutter-xs">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Midtrans</span>
              <span class="gateway-check material-symbols-outlined text-title-md text-primary" aria-hidden="true">check_circle</span>
            </div>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">QRIS, GoPay, Kartu</span>
          </button>

          <button type="button" data-gateway="xendit" aria-pressed="false" class="gateway-card h-full min-h-touch-min rounded-card border border-outline-variant bg-surface p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change">
            <div class="w-full flex items-center justify-between gap-gutter-xs">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Xendit</span>
              <span class="gateway-check material-symbols-outlined text-title-md text-outline" aria-hidden="true">radio_button_unchecked</span>
            </div>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">QRIS, E-Wallet, VA</span>
          </button>
        </div>
      </section>

      <!-- Switch: Mode sandbox (uji coba) -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex items-center justify-between gap-gutter-sm">
        <div class="flex items-start gap-gutter-sm min-w-0">
          <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0 mt-0.5" aria-hidden="true">science</span>
          <div class="flex flex-col gap-gutter-xs min-w-0">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Mode sandbox (uji coba)</span>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">Transaksi uji coba tidak memotong saldo asli.</span>
          </div>
        </div>
        <button id="switch-sandbox" type="button" role="switch" aria-checked="false" class="min-w-touch-min min-h-touch-min inline-flex items-center justify-end shrink-0" aria-label="Mode sandbox (uji coba)">
          <span id="sandbox-track" class="w-12 h-7 rounded-full bg-outline p-1 flex items-center justify-start transition-colors duration-state-change">
            <span class="w-5 h-5 rounded-full bg-surface shadow-sm"></span>
          </span>
        </button>
      </section>

      <!-- Secure API Key Field -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <div class="flex items-center justify-between gap-gutter-sm flex-wrap">
          <label id="key-label" for="api-key-input" class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Server Key Midtrans</label>
          <span class="px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center gap-gutter-xs">
            <span class="material-symbols-outlined text-label-lg" aria-hidden="true">verified_user</span>
            <span data-design-text-token="label-md">Kunci tersimpan ••••a1b2</span>
          </span>
        </div>

        <div class="relative flex items-center">
          <input id="api-key-input" type="password" value="SB-Mid-server-9x7kQ2mP4zR8a1b2" autocomplete="off" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface pl-gutter-md pr-12 font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
          <button id="btn-toggle-key" type="button" class="absolute right-0 min-w-touch-min min-h-touch-min inline-flex items-center justify-center text-on-surface-variant hover:text-on-surface rounded-full" aria-label="Tampilkan atau sembunyikan kunci">
            <span id="eye-icon" class="material-symbols-outlined text-title-lg" aria-hidden="true">visibility</span>
          </button>
        </div>

        <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">
          Kosongkan jika tidak ingin mengubah kunci yang sudah tersimpan.
        </p>
      </section>

      <!-- Orange Security Warning Card -->
      <section class="rounded-card bg-secondary-container text-on-secondary-container p-gutter-md flex items-start gap-gutter-sm" role="note">
        <span class="material-symbols-outlined text-title-lg text-secondary shrink-0" aria-hidden="true">warning</span>
        <div class="flex flex-col gap-gutter-xs min-w-0">
          <p class="font-title text-title-md text-on-secondary-container" data-design-text-token="title-md">Peringatan keamanan</p>
          <p class="font-body text-body-md text-on-secondary-container text-pretty" data-design-text-token="body-md">
            Kunci ini memberi akses langsung ke akun pembayaran toko Anda. Jangan bagikan kepada kasir atau pihak lain.
          </p>
        </div>
      </section>

      <!-- Tes Koneksi Button & Result -->
      <section class="flex flex-col gap-gutter-sm">
        <button id="btn-test-conn" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">sync_alt</span>
          <span data-design-text-token="label-lg">Tes Koneksi</span>
        </button>

        <!-- Success Result -->
        <div id="result-success" class="rounded-card bg-primary-container text-on-primary-container p-gutter-md flex items-start gap-gutter-sm" role="status">
          <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">check_circle</span>
          <div class="flex flex-col gap-gutter-xs min-w-0">
            <p class="font-title text-title-md text-on-primary-container" data-design-text-token="title-md">Koneksi berhasil</p>
            <p id="result-success-desc" class="font-body text-body-md text-on-primary-container text-pretty" data-design-text-token="body-md">Gateway Midtrans terhubung dan siap menerima pembayaran QRIS.</p>
          </div>
        </div>

        <!-- Error Result (toggled when testing invalid key) -->
        <div id="result-error" class="hidden rounded-card bg-error-container text-on-error-container p-gutter-md flex items-start gap-gutter-sm" role="alert">
          <span class="material-symbols-outlined text-title-lg text-error shrink-0" aria-hidden="true">error</span>
          <div class="flex flex-col gap-gutter-xs min-w-0">
            <p class="font-title text-title-md text-on-error-container" data-design-text-token="title-md">Koneksi gagal</p>
            <p id="result-error-desc" class="font-body text-body-md text-on-error-container text-pretty" data-design-text-token="body-md">Server Key tidak valid atau mode sandbox tidak sesuai. Periksa kembali kunci Anda.</p>
          </div>
        </div>
      </section>

    </main>
  </div>

  <script>
    (function () {
      var gatewayCards = document.querySelectorAll('.gateway-card');
      var keyLabel = document.getElementById('key-label');
      var apiKeyInput = document.getElementById('api-key-input');
      var btnToggleKey = document.getElementById('btn-toggle-key');
      var eyeIcon = document.getElementById('eye-icon');
      var switchSandbox = document.getElementById('switch-sandbox');
      var sandboxTrack = document.getElementById('sandbox-track');
      var btnTestConn = document.getElementById('btn-test-conn');
      var resultSuccess = document.getElementById('result-success');
      var resultSuccessDesc = document.getElementById('result-success-desc');
      var resultError = document.getElementById('result-error');
      var resultErrorDesc = document.getElementById('result-error-desc');

      var activeGateway = 'midtrans';
      var isSandbox = false;
      var testToggle = true;

      gatewayCards.forEach(function (card) {
        card.addEventListener('click', function () {
          activeGateway = card.getAttribute('data-gateway');
          gatewayCards.forEach(function (c) {
            var selected = c === card;
            c.setAttribute('aria-pressed', String(selected));
            var check = c.querySelector('.gateway-check');
            if (selected) {
              c.className = 'gateway-card h-full min-h-touch-min rounded-card border-2 border-primary bg-primary-container/30 p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change';
              check.textContent = 'check_circle';
              check.className = 'gateway-check material-symbols-outlined text-title-md text-primary';
            } else {
              c.className = 'gateway-card h-full min-h-touch-min rounded-card border border-outline-variant bg-surface p-gutter-sm flex flex-col items-start gap-gutter-xs text-left transition-colors duration-state-change';
              check.textContent = 'radio_button_unchecked';
              check.className = 'gateway-check material-symbols-outlined text-title-md text-outline';
            }
          });

          if (activeGateway === 'midtrans') {
            keyLabel.textContent = 'Server Key Midtrans';
            apiKeyInput.value = 'SB-Mid-server-9x7kQ2mP4zR8a1b2';
          } else {
            keyLabel.textContent = 'Secret Key Xendit';
            apiKeyInput.value = 'xnd_development_7pL9mK2qW5zR8a1b2';
          }
          resultSuccessDesc.textContent = 'Gateway ' + (activeGateway === 'midtrans' ? 'Midtrans' : 'Xendit') + ' terhubung dan siap menerima pembayaran QRIS.';
        });
      });

      switchSandbox.addEventListener('click', function () {
        isSandbox = !isSandbox;
        switchSandbox.setAttribute('aria-checked', String(isSandbox));
        if (isSandbox) {
          sandboxTrack.className = 'w-12 h-7 rounded-full bg-primary p-1 flex items-center justify-end transition-colors duration-state-change';
        } else {
          sandboxTrack.className = 'w-12 h-7 rounded-full bg-outline p-1 flex items-center justify-start transition-colors duration-state-change';
        }
      });

      btnToggleKey.addEventListener('click', function () {
        var isHidden = apiKeyInput.type === 'password';
        apiKeyInput.type = isHidden ? 'text' : 'password';
        eyeIcon.textContent = isHidden ? 'visibility_off' : 'visibility';
      });

      btnTestConn.addEventListener('click', function () {
        var keyVal = apiKeyInput.value.trim();
        if (!keyVal) {
          resultSuccess.classList.add('hidden');
          resultError.classList.remove('hidden');
          resultErrorDesc.textContent = (activeGateway === 'midtrans' ? 'Server Key Midtrans' : 'Secret Key Xendit') + ' wajib diisi sebelum mengetes koneksi.';
          return;
        }
        testToggle = !testToggle;
        if (testToggle) {
          resultError.classList.add('hidden');
          resultSuccess.classList.remove('hidden');
          resultSuccessDesc.textContent = 'Gateway ' + (activeGateway === 'midtrans' ? 'Midtrans' : 'Xendit') + (isSandbox ? ' (Mode Sandbox)' : '') + ' terhubung dan siap menerima pembayaran QRIS.';
        } else {
          resultSuccess.classList.add('hidden');
          resultError.classList.remove('hidden');
          resultErrorDesc.textContent = (activeGateway === 'midtrans' ? 'Server Key Midtrans' : 'Secret Key Xendit') + ' tidak valid atau mode sandbox tidak sesuai.';
        }
      });
    })();
  </script>


</body></html>
```

## Prompt 31 — Sinkronisasi antar perangkat

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Sinkronisasi antar perangkat — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Pengaturan">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface text-balance" data-design-text-token="title-lg">Sinkronisasi antar perangkat</h1>
      </div>
      <button id="btn-sync-now" type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-sm rounded-full text-primary hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Sinkronkan sekarang">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">sync</span>
      </button>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- State Switcher (Aktif / Belum aktif) -->
      <section aria-label="Simulasi status sinkronisasi" class="flex flex-wrap gap-gutter-sm">
        <button type="button" data-sync-state="active" class="sync-state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Aktif</span>
        </button>
        <button type="button" data-sync-state="inactive" class="sync-state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Belum aktif</span>
        </button>
      </section>

      <!-- Status Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center justify-between gap-gutter-sm">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <div id="sync-icon-wrap" class="w-11 h-11 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">cloud_sync</span>
            </div>
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Status sinkronisasi</h2>
          </div>
          <span id="sync-status-chip" class="px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Aktif</span>
        </div>

        <div class="grid grid-cols-1 gap-gutter-sm pt-gutter-xs border-t border-outline-variant/50">
          <div class="flex items-center justify-between gap-gutter-sm">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Menunggu dikirim:</span>
            <span id="pending-count" class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">3</span>
          </div>
          <div class="flex items-center justify-between gap-gutter-sm">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Terakhir terkirim:</span>
            <span id="last-sent-time" class="font-title text-title-md text-on-surface tabular-nums" data-design-text-token="title-md">10.30</span>
          </div>
        </div>
      </section>

      <!-- Rejected Section: Ditolak server -->
      <section id="rejected-section" class="bg-surface rounded-card border border-error/40 p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <div class="flex items-center justify-between gap-gutter-sm">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <span class="material-symbols-outlined text-title-lg text-error shrink-0" aria-hidden="true">cloud_off</span>
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Ditolak server</h2>
          </div>
          <span id="rejected-count-chip" class="px-gutter-sm py-gutter-xs rounded-full bg-error-container text-on-error-container font-label text-label-md tabular-nums shrink-0" data-design-text-token="label-md">2 perubahan</span>
        </div>

        <div class="rounded bg-error-container text-on-error-container p-gutter-sm flex flex-col gap-gutter-xs">
          <p id="rejected-reason" class="font-body text-body-md text-on-error-container text-pretty" data-design-text-token="body-md">
            Alasan terakhir: Stok produk Es Kopi Susu bentrok dengan perubahan di perangkat Kasir 2.
          </p>
        </div>

        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
          Perubahan yang ditolak tidak dikirim ulang otomatis.
        </p>

        <button id="btn-resend-rejected" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full border border-error text-error font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm hover:bg-error-container/30 active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">replay</span>
          <span data-design-text-token="label-lg">Kirim ulang yang ditolak</span>
        </button>
      </section>

      <!-- Action: Buat Backup -->
      <section class="pt-gutter-xs flex flex-col gap-gutter-sm">
        <button id="btn-backup" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">backup</span>
          <span data-design-text-token="label-lg">Buat Backup</span>
        </button>
      </section>

      <!-- Feedback Toast -->
      <div id="sync-toast" class="hidden rounded-card bg-inverse-surface text-inverse-on-surface px-gutter-md py-gutter-sm flex items-center gap-gutter-sm shadow-sm" role="status">
        <span class="material-symbols-outlined text-title-md text-primary-container shrink-0" aria-hidden="true">check_circle</span>
        <span id="sync-toast-text" class="font-body text-body-md text-inverse-on-surface" data-design-text-token="body-md">Backup data toko berhasil dibuat.</span>
      </div>

    </main>
  </div>

  <script>
    (function () {
      var stateChips = document.querySelectorAll('.sync-state-chip');
      var syncStatusChip = document.getElementById('sync-status-chip');
      var syncIconWrap = document.getElementById('sync-icon-wrap');
      var pendingCount = document.getElementById('pending-count');
      var lastSentTime = document.getElementById('last-sent-time');
      var rejectedSection = document.getElementById('rejected-section');
      var rejectedCountChip = document.getElementById('rejected-count-chip');
      var btnResend = document.getElementById('btn-resend-rejected');
      var btnBackup = document.getElementById('btn-backup');
      var btnSyncNow = document.getElementById('btn-sync-now');
      var toast = document.getElementById('sync-toast');
      var toastText = document.getElementById('sync-toast-text');

      function showToast(msg) {
        toastText.textContent = msg;
        toast.classList.remove('hidden');
      }

      function applyState(state) {
        toast.classList.add('hidden');
        stateChips.forEach(function (chip) {
          var isActive = chip.getAttribute('data-sync-state') === state;
          if (isActive) {
            chip.className = 'sync-state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center';
          } else {
            chip.className = 'sync-state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center';
          }
        });

        if (state === 'active') {
          syncStatusChip.textContent = 'Aktif';
          syncStatusChip.className = 'px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0';
          syncIconWrap.className = 'w-11 h-11 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0';
          pendingCount.textContent = '3';
          lastSentTime.textContent = '10.30';
          rejectedSection.classList.remove('hidden');
          rejectedCountChip.textContent = '2 perubahan';
          btnResend.disabled = false;
          btnResend.classList.remove('opacity-60', 'cursor-not-allowed');
        } else {
          syncStatusChip.textContent = 'Belum aktif';
          syncStatusChip.className = 'px-gutter-sm py-gutter-xs rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-md shrink-0';
          syncIconWrap.className = 'w-11 h-11 rounded-full bg-surface-container-high text-on-surface-variant flex items-center justify-center shrink-0';
          pendingCount.textContent = '0';
          lastSentTime.textContent = 'Belum pernah';
          rejectedSection.classList.remove('hidden');
          rejectedCountChip.textContent = '0 perubahan';
          btnResend.disabled = true;
          btnResend.classList.add('opacity-60', 'cursor-not-allowed');
        }
      }

      stateChips.forEach(function (chip) {
        chip.addEventListener('click', function () {
          applyState(chip.getAttribute('data-sync-state'));
        });
      });

      btnResend.addEventListener('click', function () {
        if (btnResend.disabled) return;
        rejectedCountChip.textContent = '0 perubahan';
        btnResend.disabled = true;
        btnResend.classList.add('opacity-60', 'cursor-not-allowed');
        showToast('Perubahan yang ditolak dikirim ulang ke server.');
      });

      btnBackup.addEventListener('click', function () {
        showToast('Backup data toko berhasil dibuat.');
      });

      btnSyncNow.addEventListener('click', function () {
        pendingCount.textContent = '0';
        lastSentTime.textContent = '13.15';
        showToast('Semua data berhasil disinkronkan.');
      });

      applyState('active');
    })();
  </script>


</body></html>
```

## Prompt 32 — Backup & Pulihkan

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Backup &amp; Pulihkan — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center gap-gutter-sm">
      <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Pengaturan">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
      </button>
      <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Backup &amp; Pulihkan</h1>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- State Switcher -->
      <section aria-label="Simulasi riwayat backup" class="flex flex-wrap gap-gutter-sm">
        <button type="button" data-backup-state="has-backup" class="backup-state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Sudah pernah</span>
        </button>
        <button type="button" data-backup-state="never" class="backup-state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Belum pernah</span>
        </button>
      </section>

      <!-- Status Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center gap-gutter-sm">
          <div id="backup-icon-wrap" class="w-11 h-11 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">backup</span>
          </div>
          <div class="flex flex-col min-w-0">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Status cadangan data</span>
            <p id="backup-last-date" class="font-title text-title-md text-on-surface tabular-nums" data-design-text-token="title-md">Backup terakhir: 11 Des 2026</p>
          </div>
        </div>

        <div class="pt-gutter-sm border-t border-outline-variant/50 flex items-center justify-between gap-gutter-sm">
          <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Transaksi sejak backup terakhir:</span>
          <span id="tx-since-backup" class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">18</span>
        </div>
      </section>

      <!-- Action Buttons -->
      <section class="flex flex-col gap-gutter-sm">
        <button id="btn-open-backup" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">cloud_upload</span>
          <span data-design-text-token="label-lg">Buat Backup</span>
        </button>

        <button id="btn-open-restore" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full border border-outline-variant bg-surface text-on-surface font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">restore</span>
          <span data-design-text-token="label-lg">Pulihkan dari file backup</span>
        </button>
      </section>

      <!-- Info Note -->
      <section class="rounded-card bg-surface-container-low p-gutter-md flex items-start gap-gutter-sm">
        <span class="material-symbols-outlined text-title-md text-on-surface-variant shrink-0 mt-0.5" aria-hidden="true">info</span>
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
          File backup terenkripsi dengan kata sandi Anda. Simpan file di Google Drive, WhatsApp pribadi, atau penyimpanan aman lainnya.
        </p>
      </section>

    </main>

    <!-- Backup Dialog -->
    <div id="backup-dialog" class="hidden fixed inset-0 z-30 bg-on-background/40 flex items-center justify-center p-page-margin">
      <div class="w-full max-w-md bg-surface rounded-sheet border border-outline-variant p-gutter-md shadow-lg flex flex-col gap-gutter-md" role="dialog" aria-modal="true" aria-labelledby="backup-dialog-title">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 id="backup-dialog-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Buat Backup</h2>
          <button type="button" class="close-dialog min-w-touch-min min-h-touch-min -mr-gutter-sm rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </div>

        <!-- Step 1: Password -->
        <div id="backup-step-form" class="flex flex-col gap-gutter-sm">
          <label for="backup-password" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Kata sandi enkripsi</label>
          <input id="backup-password" type="password" placeholder="Masukkan kata sandi" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
          <p id="backup-strength-hint" class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">
            Minimal 8 karakter untuk mengamankan data toko.
          </p>
          <button id="btn-start-backup" type="button" disabled class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center opacity-60 cursor-not-allowed mt-gutter-xs">
            <span data-design-text-token="label-lg">Buat Backup</span>
          </button>
        </div>

        <!-- Step 2: Progress -->
        <div id="backup-step-progress" class="hidden flex flex-col gap-gutter-sm py-gutter-sm">
          <div class="flex items-center justify-between gap-gutter-sm">
            <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Membuat backup…</span>
            <span class="font-label text-label-md text-primary tabular-nums" data-design-text-token="label-md">75%</span>
          </div>
          <div class="w-full h-2 rounded-full bg-surface-container-high overflow-hidden">
            <div class="h-full w-3/4 rounded-full bg-primary"></div>
          </div>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Mengenkripsi produk, transaksi, dan data pelanggan…</p>
        </div>

        <!-- Step 3: Share -->
        <div id="backup-step-done" class="hidden flex flex-col gap-gutter-sm">
          <div class="rounded-card bg-primary-container text-on-primary-container p-gutter-md flex items-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">check_circle</span>
            <p class="font-body text-body-md text-on-primary-container" data-design-text-token="body-md">File backup berhasil dibuat (pos-pintar-11des2026.posbak).</p>
          </div>
          <button id="btn-share-backup" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">share</span>
            <span data-design-text-token="label-lg">Bagikan file backup</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Restore Dialog (Destructive) -->
    <div id="restore-dialog" class="hidden fixed inset-0 z-30 bg-on-background/40 flex items-center justify-center p-page-margin">
      <div class="w-full max-w-md bg-surface rounded-sheet border border-outline-variant p-gutter-md shadow-lg flex flex-col gap-gutter-md" role="dialog" aria-modal="true" aria-labelledby="restore-dialog-title">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 id="restore-dialog-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Pulihkan dari file backup</h2>
          <button type="button" class="close-dialog min-w-touch-min min-h-touch-min -mr-gutter-sm rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </div>

        <!-- Red Warning -->
        <div class="rounded-card bg-error-container text-on-error-container p-gutter-md flex items-start gap-gutter-sm" role="alert">
          <span class="material-symbols-outlined text-title-lg text-error shrink-0" aria-hidden="true">warning</span>
          <p class="font-body text-body-md text-on-error-container text-pretty" data-design-text-token="body-md">
            Pemulihan akan mengganti seluruh data di HP ini dengan isi file backup. Data saat ini yang belum di-backup akan hilang permanen.
          </p>
        </div>

        <!-- File Picker -->
        <div class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">File backup</span>
          <button id="btn-pick-file" type="button" class="w-full min-h-touch-min px-gutter-md rounded border border-outline-variant bg-surface-container-low flex items-center justify-between gap-gutter-sm text-left">
            <span id="picked-file-name" class="font-body text-body-md text-on-surface truncate" data-design-text-token="body-md">pos-pintar-11des2026.posbak</span>
            <span class="font-label text-label-md text-primary shrink-0" data-design-text-token="label-md">Pilih file</span>
          </button>
        </div>

        <!-- Password -->
        <div class="flex flex-col gap-gutter-xs">
          <label for="restore-password" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Kata sandi backup</label>
          <input id="restore-password" type="password" placeholder="Masukkan kata sandi file" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
        </div>

        <!-- Confirm PULIHKAN -->
        <div class="flex flex-col gap-gutter-xs">
          <label for="restore-confirm-input" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Ketik PULIHKAN untuk konfirmasi</label>
          <input id="restore-confirm-input" type="text" placeholder="PULIHKAN" autocomplete="off" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-body text-body-md text-on-surface focus:border-error focus:ring-1 focus:ring-error">
        </div>

        <button id="btn-confirm-restore" type="button" disabled class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center opacity-60 cursor-not-allowed">
          <span data-design-text-token="label-lg">Pulihkan Data Sekarang</span>
        </button>
      </div>
    </div>

  </div>

  <script>
    (function () {
      var stateChips = document.querySelectorAll('.backup-state-chip');
      var lastDateEl = document.getElementById('backup-last-date');
      var txSinceEl = document.getElementById('tx-since-backup');

      var backupDialog = document.getElementById('backup-dialog');
      var restoreDialog = document.getElementById('restore-dialog');
      var btnOpenBackup = document.getElementById('btn-open-backup');
      var btnOpenRestore = document.getElementById('btn-open-restore');

      var backupPassword = document.getElementById('backup-password');
      var strengthHint = document.getElementById('backup-strength-hint');
      var btnStartBackup = document.getElementById('btn-start-backup');
      var stepForm = document.getElementById('backup-step-form');
      var stepProgress = document.getElementById('backup-step-progress');
      var stepDone = document.getElementById('backup-step-done');
      var btnShareBackup = document.getElementById('btn-share-backup');

      var restoreConfirmInput = document.getElementById('restore-confirm-input');
      var btnConfirmRestore = document.getElementById('btn-confirm-restore');

      stateChips.forEach(function (chip) {
        chip.addEventListener('click', function () {
          var state = chip.getAttribute('data-backup-state');
          stateChips.forEach(function (c) {
            var active = c === chip;
            c.className = active
              ? 'backup-state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center'
              : 'backup-state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center';
          });
          if (state === 'has-backup') {
            lastDateEl.textContent = 'Backup terakhir: 11 Des 2026';
            txSinceEl.textContent = '18';
          } else {
            lastDateEl.textContent = 'Backup terakhir: Belum pernah backup';
            txSinceEl.textContent = '18';
          }
        });
      });

      btnOpenBackup.addEventListener('click', function () {
        stepForm.classList.remove('hidden');
        stepProgress.classList.add('hidden');
        stepDone.classList.add('hidden');
        backupPassword.value = '';
        backupDialog.classList.remove('hidden');
      });

      btnOpenRestore.addEventListener('click', function () {
        restoreConfirmInput.value = '';
        btnConfirmRestore.disabled = true;
        btnConfirmRestore.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center opacity-60 cursor-not-allowed';
        restoreDialog.classList.remove('hidden');
      });

      document.querySelectorAll('.close-dialog').forEach(function (btn) {
        btn.addEventListener('click', function () {
          backupDialog.classList.add('hidden');
          restoreDialog.classList.add('hidden');
        });
      });

      backupPassword.addEventListener('input', function () {
        var len = backupPassword.value.length;
        if (len >= 8) {
          strengthHint.textContent = 'Kata sandi kuat (minimal 8 karakter terpenuhi).';
          strengthHint.className = 'font-body text-body-md text-primary';
          btnStartBackup.disabled = false;
          btnStartBackup.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center mt-gutter-xs';
        } else {
          strengthHint.textContent = 'Minimal 8 karakter untuk mengamankan data toko.';
          strengthHint.className = 'font-body text-body-md text-secondary';
          btnStartBackup.disabled = true;
          btnStartBackup.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center opacity-60 cursor-not-allowed mt-gutter-xs';
        }
      });

      btnStartBackup.addEventListener('click', function () {
        if (btnStartBackup.disabled) return;
        stepForm.classList.add('hidden');
        stepProgress.classList.remove('hidden');
        setTimeout(function () {
          stepProgress.classList.add('hidden');
          stepDone.classList.remove('hidden');
        }, 700);
      });

      btnShareBackup.addEventListener('click', function () {
        backupDialog.classList.add('hidden');
        lastDateEl.textContent = 'Backup terakhir: 11 Des 2026';
        txSinceEl.textContent = '0';
      });

      restoreConfirmInput.addEventListener('input', function () {
        var ok = restoreConfirmInput.value.trim() === 'PULIHKAN';
        btnConfirmRestore.disabled = !ok;
        if (ok) {
          btnConfirmRestore.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-error text-on-error font-label text-label-lg inline-flex items-center justify-center';
        } else {
          btnConfirmRestore.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center opacity-60 cursor-not-allowed';
        }
      });

      btnConfirmRestore.addEventListener('click', function () {
        if (btnConfirmRestore.disabled) return;
        restoreDialog.classList.add('hidden');
      });
    })();
  </script>


</body></html>
```

## Prompt 33 — Outlet Dashboard Owner

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Outlet — Dashboard Owner — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Outlet</h1>
      </div>
      <span class="px-gutter-sm py-gutter-xs rounded-full bg-tertiary-container text-on-tertiary-container font-label text-label-md inline-flex items-center gap-gutter-xs shrink-0">
        <span class="material-symbols-outlined text-label-lg" aria-hidden="true">storefront</span>
        <span data-design-text-token="label-md">Dashboard Owner</span>
      </span>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Total gabungan semua outlet -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Total gabungan semua outlet</h2>
          <span class="px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Hari ini</span>
        </div>

        <div class="grid grid-cols-2 gap-gutter-sm items-stretch">
          <div class="rounded bg-surface-container-low p-gutter-sm flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Omzet</span>
            <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp4.850.000</span>
          </div>
          <div class="rounded bg-surface-container-low p-gutter-sm flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Laba kotor</span>
            <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp1.940.000</span>
          </div>
          <div class="rounded bg-surface-container-low p-gutter-sm flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Laba bersih</span>
            <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp1.420.000</span>
          </div>
          <div class="rounded bg-surface-container-low p-gutter-sm flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Jumlah transaksi</span>
            <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">148</span>
          </div>
        </div>
      </section>

      <!-- Section Label -->
      <div class="flex items-center justify-between px-gutter-xs">
        <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Daftar outlet (3)</h2>
      </div>

      <!-- Outlet Cards -->
      <div id="outlet-list" class="flex flex-col gap-gutter-md">

        <!-- Outlet 1 -->
        <article class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-action" data-component-type="card" data-component-variant="action">
          <div class="flex items-start justify-between gap-gutter-sm">
            <div class="flex flex-col gap-gutter-xs min-w-0">
              <h3 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Kedai Utama — Kemang</h3>
              <p class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Omzet Rp2.450.000 • 76 transaksi</p>
            </div>
            <span class="px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Aktif</span>
          </div>

          <!-- Orange Low Stock Warning -->
          <div class="rounded bg-secondary-container text-on-secondary-container px-gutter-sm py-gutter-xs flex items-center gap-gutter-xs">
            <span class="material-symbols-outlined text-label-lg text-secondary shrink-0" aria-hidden="true">warning</span>
            <span class="font-label text-label-md text-on-secondary-container" data-design-text-token="label-md">5 produk di bawah stok minimum.</span>
          </div>

          <footer class="pt-gutter-xs border-t border-outline-variant/50 flex items-center justify-between gap-gutter-sm">
            <div class="flex items-center gap-gutter-xs text-on-surface-variant min-w-0">
              <span class="material-symbols-outlined text-label-lg text-primary shrink-0" aria-hidden="true">cloud_done</span>
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Sinkron terakhir: 10.30</span>
            </div>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shrink-0">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">bar_chart</span>
              <span data-design-text-token="label-lg">Laporan</span>
            </button>
          </footer>
        </article>

        <!-- Outlet 2 -->
        <article class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-action" data-component-type="card" data-component-variant="action">
          <div class="flex items-start justify-between gap-gutter-sm">
            <div class="flex flex-col gap-gutter-xs min-w-0">
              <h3 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Cabang Tebet</h3>
              <p class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Omzet Rp1.680.000 • 51 transaksi</p>
            </div>
            <span class="px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Aktif</span>
          </div>

          <div class="rounded bg-secondary-container text-on-secondary-container px-gutter-sm py-gutter-xs flex items-center gap-gutter-xs">
            <span class="material-symbols-outlined text-label-lg text-secondary shrink-0" aria-hidden="true">warning</span>
            <span class="font-label text-label-md text-on-secondary-container" data-design-text-token="label-md">2 produk di bawah stok minimum.</span>
          </div>

          <footer class="pt-gutter-xs border-t border-outline-variant/50 flex items-center justify-between gap-gutter-sm">
            <div class="flex items-center gap-gutter-xs text-on-surface-variant min-w-0">
              <span class="material-symbols-outlined text-label-lg text-primary shrink-0" aria-hidden="true">cloud_done</span>
              <span class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Sinkron terakhir: 10.18</span>
            </div>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shrink-0">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">bar_chart</span>
              <span data-design-text-token="label-lg">Laporan</span>
            </button>
          </footer>
        </article>

        <!-- Outlet 3 -->
        <article class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-action" data-component-type="card" data-component-variant="action">
          <div class="flex items-start justify-between gap-gutter-sm">
            <div class="flex flex-col gap-gutter-xs min-w-0">
              <h3 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Booth Sudirman</h3>
              <p class="font-body text-body-md text-on-surface-variant tabular-nums" data-design-text-token="body-md">Omzet Rp720.000 • 21 transaksi</p>
            </div>
            <span class="px-gutter-sm py-gutter-xs rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-md shrink-0" data-design-text-token="label-md">Offline</span>
          </div>

          <footer class="pt-gutter-xs border-t border-outline-variant/50 flex items-center justify-between gap-gutter-sm">
            <div class="flex items-center gap-gutter-xs text-on-surface-variant min-w-0">
              <span class="material-symbols-outlined text-label-lg text-outline shrink-0" aria-hidden="true">cloud_off</span>
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Belum pernah terkirim</span>
            </div>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs shrink-0">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">bar_chart</span>
              <span data-design-text-token="label-lg">Laporan</span>
            </button>
          </footer>
        </article>

      </div>

      <!-- Button: Tambah Outlet -->
      <section class="pt-gutter-xs">
        <button id="btn-add-outlet" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">add_business</span>
          <span data-design-text-token="label-lg">Tambah Outlet</span>
        </button>
      </section>

    </main>

    <!-- Bottom Sheet: Tambah Outlet -->
    <div id="add-outlet-sheet" class="hidden fixed inset-0 z-30 bg-on-background/40 flex items-end justify-center">
      <div class="w-full max-w-md bg-surface rounded-t-sheet border-t border-outline-variant p-gutter-md flex flex-col gap-gutter-md shadow-lg" role="dialog" aria-modal="true" aria-labelledby="add-outlet-title">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 id="add-outlet-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Tambah Outlet</h2>
          <button id="btn-close-sheet" type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-sm rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </div>

        <div class="flex flex-col gap-gutter-xs">
          <label for="outlet-name-input" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama outlet</label>
          <input id="outlet-name-input" type="text" placeholder="Contoh: Cabang Blok M" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
        </div>

        <div class="flex flex-col gap-gutter-xs">
          <label for="outlet-addr-input" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Alamat (opsional)</label>
          <input id="outlet-addr-input" type="text" placeholder="Jl. Melawai No. 12" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
        </div>

        <button id="btn-save-outlet" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center">
          <span data-design-text-token="label-lg">Simpan Outlet</span>
        </button>
      </div>
    </div>

  </div>

  <script>
    (function () {
      var btnAddOutlet = document.getElementById('btn-add-outlet');
      var sheet = document.getElementById('add-outlet-sheet');
      var btnCloseSheet = document.getElementById('btn-close-sheet');
      var btnSaveOutlet = document.getElementById('btn-save-outlet');

      btnAddOutlet.addEventListener('click', function () {
        sheet.classList.remove('hidden');
      });

      function closeSheet() {
        sheet.classList.add('hidden');
      }

      btnCloseSheet.addEventListener('click', closeSheet);
      btnSaveOutlet.addEventListener('click', closeSheet);
      sheet.addEventListener('click', function (e) {
        if (e.target === sheet) closeSheet();
      });
    })();
  </script>


</body></html>
```

## Prompt 34 — Onboarding Langkah 1

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Onboarding Langkah 1 — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col justify-between p-page-margin pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <div class="flex flex-col gap-gutter-lg pt-gutter-sm">
      <!-- Progress Indicator -->
      <header class="flex flex-col gap-gutter-sm">
        <div class="flex items-center justify-between gap-gutter-sm">
          <span class="font-label text-label-md text-primary" data-design-text-token="label-md">Langkah 1 dari 3</span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">POS Pintar</span>
        </div>
        <div class="grid grid-cols-3 gap-gutter-xs" role="progressbar" aria-valuenow="1" aria-valuemin="1" aria-valuemax="3">
          <div class="h-1.5 rounded-full bg-primary"></div>
          <div class="h-1.5 rounded-full bg-surface-container-high"></div>
          <div class="h-1.5 rounded-full bg-surface-container-high"></div>
        </div>
      </header>

      <!-- Step Heading -->
      <div class="flex flex-col gap-gutter-xs">
        <h1 class="font-headline text-headline-sm text-on-surface text-balance" data-design-text-token="headline-sm">Apa jenis usaha Anda?</h1>
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
          Kami akan menyesuaikan tampilan kasir dan fitur sesuai kebutuhan usaha Anda.
        </p>
      </div>

      <!-- Two Large Selectable Cards -->
      <div class="flex flex-col gap-gutter-md">
        <button type="button" data-biz-type="ritel" aria-pressed="false" class="biz-card w-full min-h-touch-min rounded-card border border-outline-variant bg-surface p-gutter-md shadow-sm flex items-start gap-gutter-md text-left transition-colors duration-state-change">
          <div class="biz-icon-wrap w-12 h-12 rounded-card bg-surface-container-low text-on-surface-variant flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-headline-sm" aria-hidden="true">shopping_bag</span>
          </div>
          <div class="flex-1 flex flex-col gap-gutter-xs min-w-0">
            <div class="flex items-center justify-between gap-gutter-sm">
              <span class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Ritel</span>
              <span class="biz-radio material-symbols-outlined text-title-lg text-outline shrink-0" aria-hidden="true">radio_button_unchecked</span>
            </div>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
              Toko kelontong, minimarket, toko kosmetik
            </span>
          </div>
        </button>

        <button type="button" data-biz-type="fnb" aria-pressed="true" class="biz-card w-full min-h-touch-min rounded-card border-2 border-primary bg-primary-container/30 p-gutter-md shadow-sm flex items-start gap-gutter-md text-left transition-colors duration-state-change">
          <div class="biz-icon-wrap w-12 h-12 rounded-card bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-headline-sm" aria-hidden="true">restaurant</span>
          </div>
          <div class="flex-1 flex flex-col gap-gutter-xs min-w-0">
            <div class="flex items-center justify-between gap-gutter-sm">
              <span class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">F&amp;B</span>
              <span class="biz-radio material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">check_circle</span>
            </div>
            <span class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
              Warung makan, kafe, kedai kopi
            </span>
          </div>
        </button>
      </div>

      <!-- Helper Note -->
      <div class="flex items-center gap-gutter-xs px-gutter-xs">
        <span class="material-symbols-outlined text-label-lg text-on-surface-variant shrink-0" aria-hidden="true">info</span>
        <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">
          Jenis usaha bisa diganti nanti di Pengaturan
        </p>
      </div>
    </div>

    <!-- Bottom Actions -->
    <footer class="flex flex-col gap-gutter-sm pt-gutter-lg">
      <button type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span data-design-text-token="label-lg">Lanjut</span>
      </button>

      <button type="button" class="w-full min-h-touch-min px-gutter-md rounded-full text-primary font-label text-label-lg inline-flex items-center justify-center hover:bg-primary-container/30 transition-colors duration-state-change">
        <span class="underline underline-offset-4" data-design-text-token="label-lg">Sudah punya file backup? Pulihkan</span>
      </button>
    </footer>

  </div>

  <script>
    (function () {
      var cards = document.querySelectorAll('.biz-card');
      cards.forEach(function (card) {
        card.addEventListener('click', function () {
          cards.forEach(function (c) {
            var selected = c === card;
            c.setAttribute('aria-pressed', String(selected));
            var iconWrap = c.querySelector('.biz-icon-wrap');
            var radio = c.querySelector('.biz-radio');
            if (selected) {
              c.className = 'biz-card w-full min-h-touch-min rounded-card border-2 border-primary bg-primary-container/30 p-gutter-md shadow-sm flex items-start gap-gutter-md text-left transition-colors duration-state-change';
              iconWrap.className = 'biz-icon-wrap w-12 h-12 rounded-card bg-primary-container text-on-primary-container flex items-center justify-center shrink-0';
              radio.textContent = 'check_circle';
              radio.className = 'biz-radio material-symbols-outlined text-title-lg text-primary shrink-0';
            } else {
              c.className = 'biz-card w-full min-h-touch-min rounded-card border border-outline-variant bg-surface p-gutter-md shadow-sm flex items-start gap-gutter-md text-left transition-colors duration-state-change';
              iconWrap.className = 'biz-icon-wrap w-12 h-12 rounded-card bg-surface-container-low text-on-surface-variant flex items-center justify-center shrink-0';
              radio.textContent = 'radio_button_unchecked';
              radio.className = 'biz-radio material-symbols-outlined text-title-lg text-outline shrink-0';
            }
          });
        });
      });
    })();
  </script>


</body></html>
```

## Prompt 34 — Onboarding Langkah 2

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Onboarding Langkah 2 — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col justify-between p-page-margin pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <div class="flex flex-col gap-gutter-lg pt-gutter-sm">
      <!-- Progress Indicator + Back -->
      <header class="flex flex-col gap-gutter-sm">
        <div class="flex items-center justify-between gap-gutter-sm">
          <div class="flex items-center gap-gutter-xs">
            <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Langkah 1">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
            </button>
            <span class="font-label text-label-md text-primary" data-design-text-token="label-md">Langkah 2 dari 3</span>
          </div>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">POS Pintar</span>
        </div>
        <div class="grid grid-cols-3 gap-gutter-xs" role="progressbar" aria-valuenow="2" aria-valuemin="1" aria-valuemax="3">
          <div class="h-1.5 rounded-full bg-primary"></div>
          <div class="h-1.5 rounded-full bg-primary"></div>
          <div class="h-1.5 rounded-full bg-surface-container-high"></div>
        </div>
      </header>

      <!-- Step Heading -->
      <div class="flex flex-col gap-gutter-xs">
        <h1 class="font-headline text-headline-sm text-on-surface text-balance" data-design-text-token="headline-sm">Apa nama usaha Anda?</h1>
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
          Nama usaha akan dicetak di bagian atas struk belanja pelanggan.
        </p>
      </div>

      <!-- Single Field Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <label for="business-name-input" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Nama usaha</label>
        <input id="business-name-input" type="text" value="Kedai Kopi Nusantara" placeholder="Contoh: Warung Mbak Sari" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-body text-body-lg text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
        <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">
          Anda dapat mengubah nama usaha kapan saja di menu Pengaturan.
        </p>
      </section>
    </div>

    <!-- Bottom Action -->
    <footer class="pt-gutter-lg">
      <button type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span data-design-text-token="label-lg">Lanjut</span>
      </button>
    </footer>

  </div>


</body></html>
```

## Prompt 34 — Onboarding Langkah 3

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Onboarding Langkah 3 — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col justify-between p-page-margin pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <div class="flex flex-col gap-gutter-md pt-gutter-sm">
      <!-- Progress Indicator + Back -->
      <header class="flex flex-col gap-gutter-sm">
        <div class="flex items-center justify-between gap-gutter-sm">
          <div class="flex items-center gap-gutter-xs">
            <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Langkah 2">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
            </button>
            <span class="font-label text-label-md text-primary" data-design-text-token="label-md">Langkah 3 dari 3</span>
          </div>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">POS Pintar</span>
        </div>
        <div class="grid grid-cols-3 gap-gutter-xs" role="progressbar" aria-valuenow="3" aria-valuemin="1" aria-valuemax="3">
          <div class="h-1.5 rounded-full bg-primary"></div>
          <div class="h-1.5 rounded-full bg-primary"></div>
          <div class="h-1.5 rounded-full bg-primary"></div>
        </div>
      </header>

      <!-- Step Heading -->
      <div class="flex flex-col gap-gutter-xs">
        <h1 class="font-headline text-headline-sm text-on-surface text-balance" data-design-text-token="headline-sm">Amankan akun Owner</h1>
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
          Buat PIN Owner dan simpan kode pemulihan satu kali Anda.
        </p>
      </div>

      <!-- PIN Owner Creation Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <label for="owner-pin-input" class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Buat PIN Owner</label>
        <input id="owner-pin-input" type="password" inputmode="numeric" maxlength="6" value="482910" placeholder="4–6 angka" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-money text-money-md text-on-surface tracking-widest tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        <p id="pin-hint" class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">
          Masukkan 4–6 angka, bukan 1234 atau 0000.
        </p>
      </section>

      <!-- One-Time Recovery Code Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Kode pemulihan</h2>
          <span class="px-gutter-sm py-gutter-xs rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md shrink-0" data-design-text-token="label-md">Sekali tampil</span>
        </div>

        <!-- Bold Warning -->
        <div class="rounded bg-secondary-container text-on-secondary-container p-gutter-sm flex items-start gap-gutter-sm" role="alert">
          <span class="material-symbols-outlined text-title-lg text-secondary shrink-0" aria-hidden="true">warning</span>
          <p class="font-title text-title-md text-on-secondary-container text-pretty" data-design-text-token="title-md">
            Kode ini hanya ditampilkan satu kali. Catat atau simpan sekarang sebelum selesai.
          </p>
        </div>

        <!-- Code Box -->
        <div class="rounded-card bg-surface-container-low border border-outline-variant p-gutter-md flex items-center justify-center">
          <span id="recovery-code" class="font-total text-headline-sm text-primary tracking-wider tabular-nums" data-design-text-token="headline-sm">POSP-8492-K7M3</span>
        </div>

        <!-- Copy / Share Buttons -->
        <div class="grid grid-cols-2 gap-gutter-sm">
          <button id="btn-copy-code" type="button" class="min-h-touch-min px-gutter-md rounded-full border border-outline-variant bg-surface text-on-surface font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs hover:bg-surface-container-low">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">content_copy</span>
            <span id="copy-label" data-design-text-token="label-lg">Salin</span>
          </button>

          <button id="btn-share-code" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">share</span>
            <span data-design-text-token="label-lg">Bagikan</span>
          </button>
        </div>
      </section>
    </div>

    <!-- Bottom Action: Selesai -->
    <footer class="pt-gutter-lg">
      <button id="btn-finish" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">check</span>
        <span data-design-text-token="label-lg">Selesai</span>
      </button>
    </footer>

  </div>

  <script>
    (function () {
      var pinInput = document.getElementById('owner-pin-input');
      var pinHint = document.getElementById('pin-hint');
      var btnCopy = document.getElementById('btn-copy-code');
      var copyLabel = document.getElementById('copy-label');

      pinInput.addEventListener('input', function () {
        var val = pinInput.value.replace(/\D/g, '');
        pinInput.value = val;
        if (val === '1234' || val === '0000' || val === '123456' || val === '000000') {
          pinHint.textContent = 'PIN terlalu mudah ditebak (bukan 1234 atau 0000).';
          pinHint.className = 'font-body text-body-md text-error';
        } else if (val.length >= 4 && val.length <= 6) {
          pinHint.textContent = 'PIN Owner valid (' + val.length + ' angka).';
          pinHint.className = 'font-body text-body-md text-primary';
        } else {
          pinHint.textContent = 'Masukkan 4–6 angka, bukan 1234 atau 0000.';
          pinHint.className = 'font-body text-body-md text-on-surface-variant';
        }
      });

      btnCopy.addEventListener('click', function () {
        copyLabel.textContent = 'Tersalin';
        setTimeout(function () {
          copyLabel.textContent = 'Salin';
        }, 1500);
      });
    })();
  </script>


</body></html>
```

## Prompt 35 — Ganti PIN

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Ganti PIN — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center justify-between gap-gutter-sm">
      <div class="flex items-center gap-gutter-sm min-w-0">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Pengaturan">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Ganti PIN</h1>
      </div>
      <span id="step-badge" class="px-gutter-sm py-gutter-xs rounded-full bg-primary-container text-on-primary-container font-label text-label-md tabular-nums shrink-0" data-design-text-token="label-md">Langkah 1/3</span>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col justify-between gap-gutter-md">

      <!-- State Switcher Chips -->
      <section aria-label="Pilih langkah ganti PIN" class="flex flex-wrap gap-gutter-xs">
        <button type="button" data-pin-step="1" class="pin-step-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">1. PIN saat ini</span>
        </button>
        <button type="button" data-pin-step="2" class="pin-step-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">2. PIN baru</span>
        </button>
        <button type="button" data-pin-step="3" class="pin-step-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">3. Ulangi</span>
        </button>
        <button type="button" data-pin-step="success" class="pin-step-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Berhasil</span>
        </button>
      </section>

      <!-- Keypad Entry View -->
      <section id="pin-entry-view" class="flex-1 flex flex-col justify-between gap-gutter-lg">
        <!-- Prompt & Dots -->
        <div class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col items-center text-center gap-gutter-md">
          <div class="flex flex-col gap-gutter-xs">
            <h2 id="pin-prompt-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Masukkan PIN saat ini</h2>
            <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">PIN 4–6 digit, bukan 1234 atau 0000.</p>
          </div>

          <!-- PIN Dots (6 slots) -->
          <div id="pin-dots" class="flex items-center justify-center gap-gutter-md py-gutter-sm" aria-label="Indikator PIN">
            <span class="pin-dot w-4 h-4 rounded-full bg-primary"></span>
            <span class="pin-dot w-4 h-4 rounded-full bg-primary"></span>
            <span class="pin-dot w-4 h-4 rounded-full bg-primary"></span>
            <span class="pin-dot w-4 h-4 rounded-full bg-primary"></span>
            <span class="pin-dot w-4 h-4 rounded-full border-2 border-outline-variant bg-surface"></span>
            <span class="pin-dot w-4 h-4 rounded-full border-2 border-outline-variant bg-surface"></span>
          </div>

          <p id="pin-error-msg" class="hidden font-body text-body-md text-error" data-design-text-token="body-md">PIN terlalu mudah ditebak (bukan 1234 atau 0000).</p>
        </div>

        <!-- Numeric Keypad -->
        <div class="grid grid-cols-3 gap-gutter-sm">
          <button type="button" data-key="1" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">1</span>
          </button>
          <button type="button" data-key="2" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">2</span>
          </button>
          <button type="button" data-key="3" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">3</span>
          </button>
          <button type="button" data-key="4" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">4</span>
          </button>
          <button type="button" data-key="5" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">5</span>
          </button>
          <button type="button" data-key="6" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">6</span>
          </button>
          <button type="button" data-key="7" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">7</span>
          </button>
          <button type="button" data-key="8" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">8</span>
          </button>
          <button type="button" data-key="9" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">9</span>
          </button>
          <button id="btn-backspace" type="button" class="min-h-touch-min h-14 rounded-card bg-surface-container-low border border-outline-variant text-on-surface-variant inline-flex items-center justify-center hover:bg-surface-container active:scale-95 transition-transform duration-state-change" aria-label="Hapus digit">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">backspace</span>
          </button>
          <button type="button" data-key="0" class="keypad-btn min-h-touch-min h-14 rounded-card bg-surface border border-outline-variant font-headline text-headline-sm text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
            <span data-design-text-token="headline-sm">0</span>
          </button>
          <button id="btn-next-pin" type="button" class="min-h-touch-min h-14 rounded-card bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center hover:opacity-95 active:scale-95 transition-transform duration-state-change" aria-label="Lanjut">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_forward</span>
          </button>
        </div>
      </section>

      <!-- Success State View -->
      <section id="pin-success-view" class="hidden flex-1 flex flex-col justify-between gap-gutter-lg pt-gutter-lg">
        <div class="bg-surface rounded-card border border-outline-variant p-gutter-lg shadow-sm flex flex-col items-center text-center gap-gutter-md">
          <div class="w-16 h-16 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-total-lg text-primary" aria-hidden="true">check_circle</span>
          </div>
          <div class="flex flex-col gap-gutter-xs">
            <h2 class="font-headline text-headline-sm text-on-surface" data-design-text-token="headline-sm">PIN berhasil diganti</h2>
            <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
              Gunakan PIN baru Anda saat masuk atau membuka akses Owner.
            </p>
          </div>
        </div>

        <button id="btn-finish-pin" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span data-design-text-token="label-lg">Selesai</span>
        </button>
      </section>

    </main>
  </div>

  <script>
    (function () {
      var stepChips = document.querySelectorAll('.pin-step-chip');
      var stepBadge = document.getElementById('step-badge');
      var entryView = document.getElementById('pin-entry-view');
      var successView = document.getElementById('pin-success-view');
      var promptTitle = document.getElementById('pin-prompt-title');
      var dots = document.querySelectorAll('.pin-dot');
      var errorMsg = document.getElementById('pin-error-msg');
      var btnBackspace = document.getElementById('btn-backspace');
      var btnNext = document.getElementById('btn-next-pin');

      var currentStep = '1';
      var currentPin = '4829';

      var titles = {
        '1': 'Masukkan PIN saat ini',
        '2': 'Masukkan PIN baru',
        '3': 'Ulangi PIN baru'
      };

      function renderDots() {
        dots.forEach(function (dot, i) {
          if (i < currentPin.length) {
            dot.className = 'pin-dot w-4 h-4 rounded-full bg-primary';
          } else {
            dot.className = 'pin-dot w-4 h-4 rounded-full border-2 border-outline-variant bg-surface';
          }
        });
      }

      function applyStep(step) {
        currentStep = step;
        errorMsg.classList.add('hidden');
        stepChips.forEach(function (chip) {
          var active = chip.getAttribute('data-pin-step') === step;
          chip.className = active
            ? 'pin-step-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center'
            : 'pin-step-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center';
        });

        if (step === 'success') {
          entryView.classList.add('hidden');
          successView.classList.remove('hidden');
          stepBadge.textContent = 'Selesai';
        } else {
          successView.classList.add('hidden');
          entryView.classList.remove('hidden');
          promptTitle.textContent = titles[step];
          stepBadge.textContent = 'Langkah ' + step + '/3';
          currentPin = step === '1' ? '4829' : '';
          renderDots();
        }
      }

      stepChips.forEach(function (chip) {
        chip.addEventListener('click', function () {
          applyStep(chip.getAttribute('data-pin-step'));
        });
      });

      document.querySelectorAll('.keypad-btn').forEach(function (btn) {
        btn.addEventListener('click', function () {
          if (currentPin.length < 6) {
            currentPin += btn.getAttribute('data-key');
            errorMsg.classList.add('hidden');
            renderDots();
          }
        });
      });

      btnBackspace.addEventListener('click', function () {
        if (currentPin.length > 0) {
          currentPin = currentPin.slice(0, -1);
          errorMsg.classList.add('hidden');
          renderDots();
        }
      });

      btnNext.addEventListener('click', function () {
        if (currentPin.length < 4) {
          errorMsg.textContent = 'PIN minimal 4 digit.';
          errorMsg.classList.remove('hidden');
          return;
        }
        if (currentPin === '1234' || currentPin === '0000' || currentPin === '123456' || currentPin === '000000') {
          errorMsg.textContent = 'PIN terlalu mudah ditebak (bukan 1234 atau 0000).';
          errorMsg.classList.remove('hidden');
          return;
        }
        if (currentStep === '1') applyStep('2');
        else if (currentStep === '2') applyStep('3');
        else if (currentStep === '3') applyStep('success');
      });
    })();
  </script>


</body></html>
```

## Prompt 35 — Lupa PIN Owner

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Lupa PIN Owner — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config" data-stitch-original-src="4ae09a3fb49c3e80===../../tailwind.config.js">/** @type {import('tailwindcss').Config} */
globalThis.tailwind = globalThis.tailwind || {};
globalThis.tailwind.config = {
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        'primary': '#1B6C4A',
        'on-primary': '#FFFFFF',
        'primary-container': '#A6F2C6',
        'on-primary-container': '#002113',
        'secondary': '#8A5100',
        'on-secondary': '#FFFFFF',
        'secondary-container': '#FFDCBE',
        'on-secondary-container': '#2C1600',
        'tertiary': '#3A6473',
        'on-tertiary': '#FFFFFF',
        'tertiary-container': '#BEE9FB',
        'on-tertiary-container': '#001F28',
        'error': '#BA1A1A',
        'on-error': '#FFFFFF',
        'error-container': '#FFDAD6',
        'on-error-container': '#410002',
        'background': '#F6FBF5',
        'on-background': '#181D1A',
        'surface': '#FFFFFF',
        'on-surface': '#181D1A',
        'surface-variant': '#DBE5DC',
        'on-surface-variant': '#3F4942',
        'surface-container-low': '#F1F5EF',
        'surface-container': '#EBEFEA',
        'surface-container-high': '#E6E9E4',
        'outline': '#6F7A72',
        'outline-variant': '#BFC9C0',
        'inverse-surface': '#2D312E',
        'inverse-on-surface': '#EEF2EC',
      },
      borderRadius: {
        'sm': '4px',
        'DEFAULT': '8px',
        'card': '12px',
        'sheet': '16px',
        'full': '9999px',
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '16px',
        'gutter-lg': '24px',
        'gutter-xl': '32px',
        'page-margin': '16px',
        'touch-min': '48px',
      },
      fontFamily: {
        'total': ['"Roboto"', 'sans-serif'],
        'headline': ['"Roboto"', 'sans-serif'],
        'title': ['"Roboto"', 'sans-serif'],
        'money': ['"Roboto"', 'sans-serif'],
        'body': ['"Roboto"', 'sans-serif'],
        'label': ['"Roboto"', 'sans-serif'],
      },
      fontSize: {
        'total-lg': ['32px', { lineHeight: '40px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'total-md': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-sm': ['24px', { lineHeight: '32px', letterSpacing: '0px', fontWeight: '700' }],
        'title-lg': ['20px', { lineHeight: '28px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '600' }],
        'money-md': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '700' }],
        'body-lg': ['16px', { lineHeight: '24px', letterSpacing: '0.15px', fontWeight: '400' }],
        'body-md': ['14px', { lineHeight: '20px', letterSpacing: '0.25px', fontWeight: '400' }],
        'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-md': ['12px', { lineHeight: '16px', letterSpacing: '0.4px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.5px', fontWeight: '500' }],
      },
      transitionDuration: {
        'state-change': '100ms',
        'sheet-enter': '220ms',
        'sheet-exit': '150ms',
      },
      transitionDelay: {
        'state-change': '0ms',
        'sheet-enter': '0ms',
        'sheet-exit': '0ms',
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'sheet-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'sheet-exit': 'cubic-bezier(0.3, 0, 1, 1)',
      },
    },
  },
};
if (typeof module !== 'undefined') module.exports = globalThis.tailwind.config;
</script>
  <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&amp;display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons {
      display: inline-block;
      width: 1em;
      height: 1em;
      line-height: 1 !important;
      box-sizing: content-box;
      overflow: hidden;
      white-space: nowrap;
      direction: ltr;
      vertical-align: middle;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-gutter-xl" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm border-b border-outline-variant/60 flex items-center gap-gutter-sm">
      <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change shrink-0" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Login">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
      </button>
      <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Lupa PIN Owner</h1>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- State Switcher (Normal / Terkunci) -->
      <section aria-label="Simulasi kondisi pemulihan" class="flex flex-wrap gap-gutter-sm">
        <button type="button" data-lock-state="normal" class="lock-state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Normal</span>
        </button>
        <button type="button" data-lock-state="locked" class="lock-state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center">
          <span data-design-text-token="label-md">Terkunci (salah berkali-kali)</span>
        </button>
      </section>

      <!-- Lockout Banner with Countdown -->
      <section id="lockout-banner" class="hidden rounded-card bg-error-container text-on-error-container p-gutter-md flex items-start gap-gutter-sm" role="alert">
        <span class="material-symbols-outlined text-title-lg text-error shrink-0" aria-hidden="true">lock_clock</span>
        <div class="flex flex-col gap-gutter-xs min-w-0">
          <p class="font-title text-title-md text-on-error-container" data-design-text-token="title-md">Terlalu banyak percobaan salah</p>
          <p id="lockout-countdown" class="font-body text-body-md text-on-error-container tabular-nums" data-design-text-token="body-md">
            Coba lagi dalam 04:59.
          </p>
        </div>
      </section>

      <!-- Step 1: Pilih akun Owner -->
      <section class="bg-surface rounded-card border border-outline-variant shadow-sm overflow-hidden flex flex-col">
        <div class="px-gutter-md pt-gutter-md pb-gutter-xs">
          <h2 class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">1. Pilih akun Owner</h2>
        </div>

        <div role="radiogroup" aria-label="Pilih akun Owner" class="flex flex-col divide-y divide-outline-variant/50">
          <button type="button" role="radio" aria-checked="true" class="owner-row w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left">
            <div class="flex items-center gap-gutter-sm min-w-0">
              <div class="w-10 h-10 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center font-title text-title-md shrink-0">
                <span data-design-text-token="title-md">BS</span>
              </div>
              <div class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Budi Santoso</span>
                <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pemilik Utama</span>
              </div>
            </div>
            <span class="owner-radio material-symbols-outlined text-title-lg text-primary shrink-0" aria-hidden="true">radio_button_checked</span>
          </button>

          <button type="button" role="radio" aria-checked="false" class="owner-row w-full min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm hover:bg-surface-container-low text-left">
            <div class="flex items-center gap-gutter-sm min-w-0">
              <div class="w-10 h-10 rounded-full bg-surface-container-high text-on-surface-variant flex items-center justify-center font-title text-title-md shrink-0">
                <span data-design-text-token="title-md">SD</span>
              </div>
              <div class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Sari Dewi</span>
                <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pemilik 2</span>
              </div>
            </div>
            <span class="owner-radio material-symbols-outlined text-title-lg text-outline shrink-0" aria-hidden="true">radio_button_unchecked</span>
          </button>
        </div>
      </section>

      <!-- Step 2: 12-Character Recovery Code -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <label for="recovery-code-input" class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">2. Kode pemulihan (12 karakter)</label>
        <input id="recovery-code-input" type="text" maxlength="14" placeholder="POSP-8492-K7M3" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-money text-money-md text-on-surface tracking-wider uppercase tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        <p class="font-body text-body-md text-on-surface-variant text-pretty" data-design-text-token="body-md">
          Masukkan 12 karakter kode pemulihan yang disimpan saat pertama kali mendaftar.
        </p>
      </section>

      <!-- Step 3: Set New PIN -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
        <label for="new-owner-pin" class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">3. Buat PIN Owner baru</label>
        <input id="new-owner-pin" type="password" inputmode="numeric" maxlength="6" placeholder="4–6 digit" class="w-full min-h-touch-min rounded border border-outline-variant bg-surface px-gutter-md font-money text-money-md text-on-surface tracking-widest tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">
          PIN 4–6 digit, bukan 1234 atau 0000.
        </p>
      </section>

      <!-- Submit Button -->
      <section class="pt-gutter-xs">
        <button id="btn-reset-pin" type="button" class="w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span data-design-text-token="label-lg">Simpan PIN Baru</span>
        </button>
      </section>

    </main>
  </div>

  <script>
    (function () {
      var lockChips = document.querySelectorAll('.lock-state-chip');
      var lockoutBanner = document.getElementById('lockout-banner');
      var lockoutCountdown = document.getElementById('lockout-countdown');
      var recoveryInput = document.getElementById('recovery-code-input');
      var newPinInput = document.getElementById('new-owner-pin');
      var btnReset = document.getElementById('btn-reset-pin');
      var ownerRows = document.querySelectorAll('.owner-row');

      var timer = null;
      var secondsLeft = 299;

      function formatTime(sec) {
        var m = String(Math.floor(sec / 60)).padStart(2, '0');
        var s = String(sec % 60).padStart(2, '0');
        return m + ':' + s;
      }

      function applyLockState(state) {
        lockChips.forEach(function (chip) {
          var active = chip.getAttribute('data-lock-state') === state;
          chip.className = active
            ? 'lock-state-chip min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center'
            : 'lock-state-chip min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface-variant font-label text-label-md inline-flex items-center';
        });

        if (timer) {
          clearInterval(timer);
          timer = null;
        }

        if (state === 'locked') {
          lockoutBanner.classList.remove('hidden');
          secondsLeft = 299;
          lockoutCountdown.textContent = 'Coba lagi dalam ' + formatTime(secondsLeft) + '.';
          recoveryInput.disabled = true;
          newPinInput.disabled = true;
          btnReset.disabled = true;
          btnReset.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-surface-container-high text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center opacity-60 cursor-not-allowed';

          timer = setInterval(function () {
            if (secondsLeft > 0) {
              secondsLeft -= 1;
              lockoutCountdown.textContent = 'Coba lagi dalam ' + formatTime(secondsLeft) + '.';
            }
          }, 1000);
        } else {
          lockoutBanner.classList.add('hidden');
          recoveryInput.disabled = false;
          newPinInput.disabled = false;
          btnReset.disabled = false;
          btnReset.className = 'w-full min-h-touch-min px-gutter-lg py-gutter-sm rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change ease-state-change';
        }
      }

      lockChips.forEach(function (chip) {
        chip.addEventListener('click', function () {
          applyLockState(chip.getAttribute('data-lock-state'));
        });
      });

      ownerRows.forEach(function (row) {
        row.addEventListener('click', function () {
          ownerRows.forEach(function (r) {
            var selected = r === row;
            r.setAttribute('aria-checked', String(selected));
            var radio = r.querySelector('.owner-radio');
            if (selected) {
              radio.textContent = 'radio_button_checked';
              radio.className = 'owner-radio material-symbols-outlined text-title-lg text-primary shrink-0';
            } else {
              radio.textContent = 'radio_button_unchecked';
              radio.className = 'owner-radio material-symbols-outlined text-title-lg text-outline shrink-0';
            }
          });
        });
      });
    })();
  </script>


</body></html>
```
