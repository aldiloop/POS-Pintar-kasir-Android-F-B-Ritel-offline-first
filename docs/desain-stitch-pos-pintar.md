# POS Pintar — Semua Kode dari Google Stitch
Isi file ini persis hasil ekspor Google Stitch (project "POS Pintar Design System"), tidak diubah sama sekali. Layar Design System diekspor Stitch sebagai Markdown, 12 layar lain sebagai HTML.

## 00-design-system

````markdown
---
name: "POS Pintar"
description: "Material 3 design system for POS Pintar, an Android portrait point-of-sale app for Indonesian small F&B and retail shops."
---

## Overview

POS Pintar is a calm, high-contrast Android point-of-sale system built for busy cashiers in Indonesian small F&B stalls (*warung*, *kedai kopi*) and retail shops (*toko kelontong*). Designed for **portrait phone** one-handed operation, the interface prioritizes thumb-reach ergonomics, unmistakable touch targets (minimum `48dp`), and instant visual scanning of Indonesian Rupiah totals.

The visual style follows **Corporate / Modern (Material 3)** with a clean, airy off-white canvas (`#F6FBF5`), crisp white elevated cards (`#FFFFFF`) separated by subtle `1dp` borders or soft ambient shadows rather than flat grey fills, and a grounded deep green primary (`#1B6C4A`) that signals reliability and completed transactions. All UI copy is written in clear, everyday **Bahasa Indonesia**.

## Colors

The palette anchors on deep green `#1B6C4A` for primary actions and active navigation states (`#A6F2C6` pill container), reserving warm orange `#8A5100` (`#FFDCBE` container) strictly for highlights, low-stock warnings, and pending-order badges—never for navigation. Tertiary slate blue (`#3A6473`) supports secondary informational tags such as HPP (Harga Pokok Penjualan) and margin insights, while `#BA1A1A` (`#FFDAD6` container) handles errors and destructive confirmations.

- **Primary (`#1B6C4A`):** Primary CTA buttons, active states, and confirmed payment indicators. Paired with white (`#FFFFFF`) text.
- **Primary Container (`#A6F2C6`):** Active bottom-navigation pill indicator, selected category chips, and positive confirmation banners. Paired with `#002113`.
- **Secondary (`#8A5100` / `#FFDCBE`):** Highlights, discounts, pending/draft badges, and low-stock warnings only. Never used on navigation items.
- **Tertiary (`#3A6473` / `#BEE9FB`):** HPP cost indicators, profit margin badges, and secondary analytical callouts.
- **Background & Surfaces (`#F6FBF5` / `#FFFFFF`):** Soft mint-tinted off-white canvas with crisp white cards (`#FFFFFF`) defined by `1dp` `#DBE5DC` / `#BFC9C0` borders or soft elevation.

```yaml
colors:
  primary: "#1B6C4A"
  on-primary: "#FFFFFF"
  primary-container: "#A6F2C6"
  on-primary-container: "#002113"
  secondary: "#8A5100"
  on-secondary: "#FFFFFF"
  secondary-container: "#FFDCBE"
  on-secondary-container: "#2C1600"
  tertiary: "#3A6473"
  on-tertiary: "#FFFFFF"
  tertiary-container: "#BEE9FB"
  on-tertiary-container: "#001F28"
  error: "#BA1A1A"
  on-error: "#FFFFFF"
  error-container: "#FFDAD6"
  on-error-container: "#410002"
  background: "#F6FBF5"
  on-background: "#181D1A"
  surface: "#FFFFFF"
  on-surface: "#181D1A"
  surface-variant: "#DBE5DC"
  on-surface-variant: "#3F4942"
  surface-container-low: "#F1F5EF"
  surface-container: "#EBEFEA"
  surface-container-high: "#E6E9E4"
  outline: "#6F7A72"
  outline-variant: "#BFC9C0"
  inverse-surface: "#2D312E"
  inverse-on-surface: "#EEF2EC"
```

## Typography

**Roboto** is used across the entire system for maximum Android legibility, fast number recognition, and clean Bahasa Indonesia rendering. All monetary amounts (`Rp12.000`) use bold weight and **tabular figures** (`font-variant-numeric: tabular-nums`) so columns of prices, subtotals, and change align vertically without jitter. Large checkout totals scale between `28sp` and `32sp`.

```yaml
typography:
  total-lg:
    fontFamily: "Roboto"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.5px
    fontFeature: '"tnum" 1'
  total-md:
    fontFamily: "Roboto"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.25px
    fontFeature: '"tnum" 1'
  headline-sm:
    fontFamily: "Roboto"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Roboto"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-md:
    fontFamily: "Roboto"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0.15px
  money-md:
    fontFamily: "Roboto"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: 0px
    fontFeature: '"tnum" 1'
  body-lg:
    fontFamily: "Roboto"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0.15px
  body-md:
    fontFamily: "Roboto"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.25px
  label-lg:
    fontFamily: "Roboto"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Roboto"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.4px
  label-sm:
    fontFamily: "Roboto"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.5px
```

## Layout & Spacing

Designed for **Android portrait phone** (`360dp–412dp` width) with a strict **8dp spacing grid** (`4dp` half-step for micro-adjustments) and **16dp screen padding**.

- **One-Handed Thumb Reach:** Primary actions (e.g., *Bayar*, *Simpan Produk*, *Tambah ke Keranjang*) are anchored in the bottom action zone or bottom sheet, within effortless thumb reach above the 5-item bottom navigation bar.
- **Bottom Navigation (5 items):** Fixed 5-destination Material 3 navigation bar: **Kasir**, **Produk**, **HPP**, **Kelola**, **Akun**. The active destination uses a `#A6F2C6` (`primary-container`) pill indicator with `#002113` icon/label—never orange.
- **Minimum Touch Target:** Every interactive control (buttons, list rows, quantity steppers, nav items, chips) enforces a minimum `48dp × 48dp` (`48px`) hit area.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  page-margin: 16px
  touch-min: 48px
```

## Elevation & Depth

POS Pintar avoids flat grey fills on cards. Instead, content cards sit on crisp `#FFFFFF` surfaces over the `#F6FBF5` background, separated by **low-contrast `1dp` outlines** (`#BFC9C0` / `#DBE5DC`) or **soft ambient shadows** (`0 2px 8px rgba(24, 29, 26, 0.06)`). Bottom sheets, floating checkout bars, and the bottom navigation bar use higher surface elevation (`0 -2px 12px rgba(24, 29, 26, 0.08)`) so the cashier's eye immediately locks onto the active action layer.

## Shapes

Material 3 rounded geometry balances warmth with precision:
- **Cards (`12dp`):** Product tiles, order summary cards, HPP breakdown cards, and metric blocks.
- **Sheets & Modals (`16dp`):** Top-rounded (`16dp`) modal bottom sheets for payment, cart review, and quick quantity edits.
- **Primary Buttons (`full` / pill):** Fully rounded (`9999px`) primary and secondary CTA buttons for unmistakable thumb targets.

```yaml
rounded:
  sm: 4px
  DEFAULT: 8px
  card: 12px
  sheet: 16px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp and immediate so busy cashiers are never slowed down. Tap feedback on product cards and numpad keys lands in `100ms`, while bottom sheets and payment confirmation dialogs enter smoothly in `220ms` with Material 3 emphasized deceleration. Decorative looping animations are avoided.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  sheet-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  sheet-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Language:** 100% **Bahasa Indonesia**, natural and concise for Indonesian UMKM cashiers and shop owners.
- **Tone:** Calm, helpful, direct. Avoid technical jargon or English loanwords when clear Indonesian exists (e.g., use *Kasir*, *Bayar*, *Kembalian*, *Stok Menipis*, *Harga Modal*, *Laba Bersih*).
- **Capitalisation:** Sentence case for headings, labels, and helper text; concise action verbs for buttons (*Bayar Sekarang*, *Simpan*, *Tambah Produk*, *Cetak Struk*).
- **Currency & Numbers:** Always format Indonesian Rupiah without space after `Rp` and with period thousand separators: `Rp12.000`, `Rp150.500`, `Rp0`. Never use `IDR` or `,00` decimals unless fractional sen is required.
- **Empty & Error States:** State what is missing and offer one clear next step (e.g., *"Keranjang masih kosong. Ketuk produk untuk mulai transaksi."* or *"Pembayaran kurang Rp5.000."*).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
````

## 1-kasir_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Kasir — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
    .no-scrollbar::-webkit-scrollbar { display: none; }
    .no-scrollbar { -ms-overflow-style: none; scrollbar-width: none; }
    @keyframes bumpUp {
      0% { opacity: 0; transform: translateY(6px) scale(0.9); }
      30% { opacity: 1; transform: translateY(-4px) scale(1.05); }
      100% { opacity: 0; transform: translateY(-16px) scale(1); }
    }
    .animate-bump {
      animation: bumpUp 550ms ease-out forwards;
    }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-36" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-md pb-gutter-sm flex flex-col gap-gutter-sm border-b border-outline-variant/50">
      <div class="flex items-center justify-between gap-gutter-sm">
        <div class="flex flex-col gap-gutter-xs min-w-0">
          <h1 class="font-title text-title-lg text-on-surface truncate" data-design-text-token="title-lg">aldi store</h1>
          <div class="inline-flex items-center gap-gutter-xs self-start px-gutter-sm py-gutter-xs rounded-full bg-surface border border-outline-variant">
            <span class="w-2 h-2 rounded-full bg-primary shrink-0" aria-hidden="true"></span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Shift Pagi • Kasir</span>
          </div>
        </div>

        <div class="flex items-center gap-gutter-xs shrink-0">
          <button type="button" class="min-w-touch-min min-h-touch-min px-gutter-xs rounded-card bg-surface border border-outline-variant flex flex-col items-center justify-center gap-gutter-xs text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Scan barcode">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">qr_code_scanner</span>
            <span class="font-label text-label-sm text-on-surface-variant leading-none" data-design-text-token="label-sm">Scan</span>
          </button>

          <button type="button" class="relative min-w-touch-min min-h-touch-min px-gutter-xs rounded-card bg-surface border border-outline-variant flex flex-col items-center justify-center gap-gutter-xs text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Pesanan ditahan, 2 pesanan">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">pause_circle</span>
            <span class="font-label text-label-sm text-on-surface-variant leading-none" data-design-text-token="label-sm">Ditahan</span>
            <span class="absolute -top-1 -right-1 min-w-5 h-5 px-1 rounded-full bg-secondary text-on-secondary font-label text-label-sm flex items-center justify-center tabular-nums" data-design-text-token="label-sm">2</span>
          </button>

          <button type="button" class="min-w-touch-min min-h-touch-min px-gutter-xs rounded-card bg-surface border border-outline-variant flex flex-col items-center justify-center gap-gutter-xs text-on-surface hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Riwayat transaksi">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">history</span>
            <span class="font-label text-label-sm text-on-surface-variant leading-none" data-design-text-token="label-sm">Riwayat</span>
          </button>
        </div>
      </div>

      <!-- Search Field -->
      <div class="min-h-touch-min w-full rounded-full bg-surface border border-outline-variant px-gutter-md flex items-center gap-gutter-sm shadow-sm focus-within:border-primary focus-within:ring-1 focus-within:ring-primary" data-component-id="input-field-icon" data-component-type="input-field" data-component-variant="with-icon">
        <span class="material-symbols-outlined text-on-surface-variant text-title-lg shrink-0" aria-hidden="true">search</span>
        <input id="search-input" type="search" placeholder="Cari nama, SKU, atau barcode" aria-label="Cari nama, SKU, atau barcode" class="w-full border-0 bg-transparent p-0 font-body text-body-md text-on-surface placeholder:text-on-surface-variant focus:ring-0">
        <button id="clear-search-btn" type="button" class="hidden min-w-touch-min min-h-touch-min -mr-gutter-sm flex items-center justify-center text-on-surface-variant hover:text-on-surface rounded-full" aria-label="Hapus pencarian">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">close</span>
        </button>
      </div>

      <!-- Horizontal Scrollable Category Chips -->
      <div data-component-id="tabs-horizontal" data-component-type="tabs" data-component-variant="horizontal">
        <div id="category-chips" role="tablist" aria-label="Kategori produk" class="flex items-center gap-gutter-sm overflow-x-auto no-scrollbar py-gutter-xs">
          <button role="tab" data-category="favorit" aria-selected="false" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 transition-colors duration-state-change">
            <span class="material-symbols-outlined text-title-md text-secondary" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">star</span>
            <span data-design-text-token="label-lg">Favorit</span>
          </button>
          <button role="tab" data-category="semua" aria-selected="true" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 transition-colors duration-state-change">
            <span data-design-text-token="label-lg">Semua</span>
          </button>
          <button role="tab" data-category="Makanan" aria-selected="false" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 transition-colors duration-state-change">
            <span data-design-text-token="label-lg">Makanan</span>
          </button>
          <button role="tab" data-category="Minuman" aria-selected="false" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 transition-colors duration-state-change">
            <span data-design-text-token="label-lg">Minuman</span>
          </button>
          <button role="tab" data-category="Jasa" aria-selected="false" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 transition-colors duration-state-change">
            <span data-design-text-token="label-lg">Jasa</span>
          </button>
        </div>
      </div>
    </header>

    <!-- Main Product Grid -->
    <main class="flex-1 px-page-margin pt-gutter-md">
      <div id="product-grid" class="grid grid-cols-3 gap-gutter-sm items-stretch">
        <!-- Product cards rendered by script -->
      </div>

      <!-- Empty State: Search -->
      <section id="empty-search" class="hidden py-gutter-xl px-gutter-md text-center flex flex-col items-center gap-gutter-sm">
        <span class="material-symbols-outlined text-total-lg text-on-surface-variant" aria-hidden="true">search_off</span>
        <p class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Tidak ada produk yang cocok.</p>
        <button id="reset-filter-btn" type="button" class="min-h-touch-min px-gutter-lg rounded-full bg-primary-container text-on-primary-container font-label text-label-lg" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
          <span data-design-text-token="label-lg">Tampilkan Semua</span>
        </button>
      </section>

      <!-- Empty State: No Products -->
      <section id="empty-catalog" class="hidden py-gutter-xl px-gutter-md text-center flex flex-col items-center gap-gutter-sm">
        <span class="material-symbols-outlined text-total-lg text-on-surface-variant" aria-hidden="true">inventory_2</span>
        <p class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Belum ada produk. Tambahkan produk di menu Produk.</p>
      </section>
    </main>

    <!-- Floating Cart Bar + Bottom Navigation -->
    <div class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto flex flex-col">
      <!-- Floating Cart Bar -->
      <div id="floating-cart-wrap" class="px-page-margin pb-gutter-sm">
        <button id="floating-cart-bar" type="button" class="w-full min-h-touch-min px-gutter-md py-gutter-sm rounded-full bg-primary text-on-primary shadow-md flex items-center justify-between gap-gutter-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span class="flex items-center gap-gutter-sm min-w-0">
            <span class="material-symbols-outlined text-title-lg shrink-0" aria-hidden="true">shopping_cart</span>
            <span id="cart-count-label" class="font-label text-label-lg shrink-0" data-design-text-token="label-lg">3 item</span>
            <span class="text-on-primary/60" aria-hidden="true">•</span>
            <span id="cart-total-label" class="font-money text-money-md tabular-nums truncate" data-design-text-token="money-md">Rp49.000</span>
          </span>
          <span class="inline-flex items-center gap-gutter-xs font-label text-label-lg shrink-0" data-design-text-token="label-lg">
            <span>Lihat keranjang</span>
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">chevron_right</span>
          </span>
        </button>
      </div>

      <!-- Bottom Navigation (5 items) -->
      <nav aria-label="Navigasi utama" class="bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs shadow-sm" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
        <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
          <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">point_of_sale</span>
            </span>
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Kasir</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">inventory_2</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">calculate</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">storefront</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kelola</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">account_circle</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Akun</span>
          </button>
        </div>
      </nav>
    </div>

  </div>

  <script data-stitch-original-script="25286369df780775===../../images/roti_bakar.jpg|||2beb378e983e0265===../../images/es_kopi_susu.jpg|||7c0a11076bbcaf5a===../../images/mie_goreng.jpg|||8c14ce1d351d87e4===../../images/es_teh_manis.jpg">
    (function () {
      const products = [
        { id: 'p1', name: 'Roti Bakar', sku: 'MKN-01', category: 'Makanan', price: 25000, stock: 37, photo: 'https://lh3.googleusercontent.com/aida/ALJJyrCBfcyUwxA1H9oLL_F0lJGWnMzgkiKUdzIs4eT0Q1x7iRDPZDy5HOb2589scu8bnxNYiakYwU98cCFEvTEe7c_mvO_tY7ewgXT85gNdf6rXkDxYerK32vsXLa9yAIlmtLVSWqzv1E0dHKX8EjnrXG9_ZAJ-hcvUoD2y0sOidBbJ9vO0GVOLDVbVcdK8IcyWyjHI0GHorm3qFGOHysTOxeZwheiB6eW462NscTWfMyH1MWvPJQ', favorite: true, promo: false, initial: 'RB', tone: 'bg-primary-container text-on-primary-container' },
        { id: 'p2', name: 'Potong Rambut', sku: 'JAS-01', category: 'Jasa', price: 12000, stock: null, photo: null, favorite: true, promo: false, initial: 'PR', tone: 'bg-tertiary-container text-on-tertiary-container' },
        { id: 'p3', name: 'Es Kopi Susu', sku: 'MNM-01', category: 'Minuman', price: 18000, stock: 24, photo: 'https://lh3.googleusercontent.com/aida/ALJJyrCDKd4xIwfR4Xswh8SuV8lSzZPcrKDSWqS51FUeRpH2je-9GZfKjg8LYOB-eURJrT2uRvEj_6B3cXzcncoBFWCrX6cf9E1VnUpLcbmBM3QpNj4w56__xvoZ20NGS6nb0L_zXYlubUyIitfHsox6RUYuJOQZGHMAd2GR08ZPSpeSeBuIVam-ynftsoOcdEQ3jt8bHZ48uRVprTLXQ_ed-nccNpfG253nW6qSBeNPvfN9cxq5X7FK', favorite: true, promo: true, initial: 'EK', tone: 'bg-primary-container text-on-primary-container' },
        { id: 'p4', name: 'Mie Goreng Telur', sku: 'MKN-02', category: 'Makanan', price: 16000, stock: 19, photo: 'https://lh3.googleusercontent.com/aida/ALJJyrDbng05Hak1_lUQbF8kD0qOdC2Ewm2BlLGXPRVgDvQBBb2x5hY7H_0BleUuGNrqEVLMhfW2WfyQMprsCprEuPW8erma7MwZE86LsEV6dsjXNsXd7M50BKHAfbrjybSQI_-BnW4dyQ4Yjo3o62UmTiKmcHxkZqf-Y-nLVd_9-6c426D92zJYGnzQClZ2d6Qj3aXv0OzNASutD1kK68mCivp4tE7yr8KyY2TFYE5_2hMHmeCZGg', favorite: false, promo: false, initial: 'MG', tone: 'bg-secondary-container text-on-secondary-container' },
        { id: 'p5', name: 'Es Teh Manis', sku: 'MNM-02', category: 'Minuman', price: 6000, stock: 52, photo: 'https://lh3.googleusercontent.com/aida/ALJJyrDZPXGrrYbCx_UhoDXm9966T_wTdIRKm6oA1KpeUWtl06xnDw42tTBSL-GJeHZCTfgfI2RXs_FE0xPpmeL3K-oHj4eXd2mVyoF7ymFvHDl2KYg7dgBTz2aHb_AMH45c1tKobiFc4X4NEwllQcegy8wkla078Y3S7PpmVTGRZ-QF7GnbME1HUm19hkTxOCRX1AWQQa7IVxPvLrMzFN3QvmNy__LJF6yxAIpd-M01OgQeLKvPdFs', favorite: true, promo: true, initial: 'ET', tone: 'bg-primary-container text-on-primary-container' },
        { id: 'p6', name: 'Air Mineral 600ml', sku: 'MNM-03', category: 'Minuman', price: 4000, stock: 0, photo: null, favorite: false, promo: false, initial: 'AM', tone: 'bg-surface-container-high text-on-surface-variant' },
        { id: 'p7', name: 'Cuci Kilat', sku: 'JAS-02', category: 'Jasa', price: 15000, stock: null, photo: null, favorite: false, promo: false, initial: 'CK', tone: 'bg-tertiary-container text-on-tertiary-container' },
        { id: 'p8', name: 'Pisang Keju', sku: 'MKN-03', category: 'Makanan', price: 14000, stock: 12, photo: null, favorite: false, promo: false, initial: 'PK', tone: 'bg-primary-container text-on-primary-container' },
        { id: 'p9', name: 'Kopi Tubruk', sku: 'MNM-04', category: 'Minuman', price: 8000, stock: 41, photo: null, favorite: false, promo: false, initial: 'KT', tone: 'bg-tertiary-container text-on-tertiary-container' }
      ];

      // Pre-populated cart: 1x Roti Bakar (25.000) + 2x Potong Rambut (24.000) = 3 item, Rp49.000
      const cart = { p1: 1, p2: 2 };
      let activeCategory = 'semua';
      let searchQuery = '';

      const gridEl = document.getElementById('product-grid');
      const emptySearchEl = document.getElementById('empty-search');
      const searchInput = document.getElementById('search-input');
      const clearBtn = document.getElementById('clear-search-btn');
      const resetFilterBtn = document.getElementById('reset-filter-btn');
      const chipsContainer = document.getElementById('category-chips');
      const cartWrap = document.getElementById('floating-cart-wrap');
      const cartCountLabel = document.getElementById('cart-count-label');
      const cartTotalLabel = document.getElementById('cart-total-label');

      function formatRupiah(amount) {
        return 'Rp' + amount.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function updateCartBar() {
        let totalItems = 0;
        let totalPrice = 0;
        for (const [id, qty] of Object.entries(cart)) {
          const item = products.find(p => p.id === id);
          if (item && qty > 0) {
            totalItems += qty;
            totalPrice += item.price * qty;
          }
        }
        if (totalItems > 0) {
          cartWrap.classList.remove('hidden');
          cartCountLabel.textContent = totalItems + ' item';
          cartTotalLabel.textContent = formatRupiah(totalPrice);
        } else {
          cartWrap.classList.add('hidden');
        }
      }

      function renderProducts() {
        const q = searchQuery.trim().toLowerCase();
        const filtered = products.filter(p => {
          const matchCategory =
            activeCategory === 'semua' ||
            (activeCategory === 'favorit' && p.favorite) ||
            p.category === activeCategory;
          const matchQuery =
            !q ||
            p.name.toLowerCase().includes(q) ||
            p.sku.toLowerCase().includes(q);
          return matchCategory && matchQuery;
        });

        gridEl.innerHTML = '';
        if (filtered.length === 0) {
          emptySearchEl.classList.remove('hidden');
          return;
        }
        emptySearchEl.classList.add('hidden');

        filtered.forEach(p => {
          const isOut = p.stock === 0;
          const qty = cart[p.id] || 0;

          const card = document.createElement('button');
          card.type = 'button';
          card.disabled = isOut;
          card.setAttribute('data-component-id', 'card-interactive-2');
          card.setAttribute('data-component-type', 'card');
          card.setAttribute('data-component-variant', 'interactive');
          card.className = isOut
            ? 'relative h-full bg-surface-container rounded-card border border-outline-variant p-gutter-xs flex flex-col gap-gutter-xs text-left cursor-not-allowed'
            : 'relative h-full bg-surface rounded-card border border-outline-variant p-gutter-xs shadow-sm flex flex-col gap-gutter-xs text-left hover:border-primary active:scale-95 transition-transform duration-state-change';

          const mediaHtml = p.photo
            ? `<div class="relative aspect-square w-full rounded overflow-hidden bg-surface-container-low ${isOut ? 'grayscale opacity-65' : ''}">
                 <img src="${p.photo}" alt="${p.name}" class="w-full h-full object-cover">
               </div>`
            : `<div class="relative aspect-square w-full rounded ${isOut ? 'bg-surface-container-high text-on-surface' : p.tone} flex items-center justify-center">
                 <span class="font-title text-title-lg" data-design-text-token="title-lg">${p.initial}</span>
               </div>`;

          const promoBadge = p.promo && !isOut
            ? `<span class="absolute top-gutter-sm left-gutter-sm z-10 px-gutter-xs py-0.5 rounded bg-secondary text-on-secondary font-label text-label-sm" data-design-text-token="label-sm">B1G1</span>`
            : '';

          const qtyBadge = qty > 0 && !isOut
            ? `<span class="qty-badge absolute top-gutter-sm right-gutter-sm z-10 min-w-6 h-6 px-1.5 rounded-full bg-primary text-on-primary font-label text-label-md flex items-center justify-center tabular-nums shadow-sm" data-design-text-token="label-md">${qty}</span>`
            : '';

          const outBadge = isOut
            ? `<span class="absolute top-gutter-sm right-gutter-sm z-10 px-gutter-xs py-0.5 rounded bg-error-container text-on-error-container font-label text-label-sm" data-design-text-token="label-sm">Habis</span>`
            : '';

          const priceClass = isOut ? 'text-on-surface-variant' : 'text-primary';
          const stockLine = isOut
            ? `<span class="font-label text-label-sm text-error" data-design-text-token="label-sm">Stok habis</span>`
            : p.stock !== null
              ? `<span class="font-label text-label-sm text-on-surface-variant tabular-nums" data-design-text-token="label-sm">Stok ${p.stock}</span>`
              : `<span class="font-label text-label-sm text-on-surface-variant" data-design-text-token="label-sm">Jasa</span>`;

          card.innerHTML = `
            ${promoBadge}
            ${qtyBadge}
            ${outBadge}
            ${mediaHtml}
            <div class="flex flex-col flex-1 justify-between gap-gutter-xs px-gutter-xs pb-gutter-xs">
              <h2 class="font-title text-label-lg ${isOut ? 'text-on-surface-variant' : 'text-on-surface'} line-clamp-2 leading-tight" data-design-text-token="label-lg">${p.name}</h2>
              <div class="flex flex-col">
                <span class="font-money text-body-md font-bold ${priceClass} tabular-nums" data-design-text-token="body-md">${formatRupiah(p.price)}</span>
                ${stockLine}
              </div>
            </div>
          `;

          if (!isOut) {
            card.addEventListener('click', () => {
              cart[p.id] = (cart[p.id] || 0) + 1;
              updateCartBar();
              renderProducts();
              const updatedCard = gridEl.querySelector(`[data-id="${p.id}"]`);
              if (updatedCard) {
                const bump = document.createElement('span');
                bump.textContent = '+1';
                bump.className = 'animate-bump pointer-events-none absolute top-gutter-sm right-gutter-md z-20 px-gutter-xs py-0.5 rounded-full bg-primary text-on-primary font-label text-label-md';
                updatedCard.appendChild(bump);
                setTimeout(() => bump.remove(), 600);
              }
            });
          }
          card.setAttribute('data-id', p.id);
          gridEl.appendChild(card);
        });
      }

      chipsContainer.addEventListener('click', (e) => {
        const btn = e.target.closest('button[data-category]');
        if (!btn) return;
        activeCategory = btn.getAttribute('data-category');
        chipsContainer.querySelectorAll('button[data-category]').forEach(chip => {
          const isSelected = chip === btn;
          chip.setAttribute('aria-selected', isSelected ? 'true' : 'false');
          chip.className = isSelected
            ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 transition-colors duration-state-change'
            : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs shrink-0 transition-colors duration-state-change';
        });
        renderProducts();
      });

      searchInput.addEventListener('input', () => {
        searchQuery = searchInput.value;
        clearBtn.classList.toggle('hidden', !searchQuery);
        renderProducts();
      });

      clearBtn.addEventListener('click', () => {
        searchInput.value = '';
        searchQuery = '';
        clearBtn.classList.add('hidden');
        searchInput.focus();
        renderProducts();
      });

      resetFilterBtn.addEventListener('click', () => {
        searchInput.value = '';
        searchQuery = '';
        clearBtn.classList.add('hidden');
        activeCategory = 'semua';
        const semuaBtn = chipsContainer.querySelector('[data-category="semua"]');
        if (semuaBtn) semuaBtn.click();
      });

      updateCartBar();
      renderProducts();
    })();
  </script>


</body></html>
```

## 2-keranjang_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Keranjang — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
  <!-- Dimmed Kasir Backdrop + Bottom Sheet -->
  <div class="min-h-[884px] max-w-md mx-auto bg-inverse-surface/45 flex flex-col justify-end relative" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Subtle top preview of Kasir behind scrim -->
    <div class="px-page-margin pt-gutter-md pb-gutter-sm flex items-center justify-between text-on-primary/80 pointer-events-none select-none" aria-hidden="true">
      <div class="flex flex-col">
        <span class="font-title text-title-md">aldi store</span>
        <span class="font-label text-label-md">Shift Pagi • Kasir</span>
      </div>
      <span class="font-label text-label-md">3 item</span>
    </div>

    <!-- Modal Bottom Sheet (16dp top corners) -->
    <section role="dialog" aria-modal="true" aria-labelledby="sheet-title" class="bg-background rounded-t-sheet shadow-xl flex flex-col max-h-[795px] overflow-hidden" data-stitch-vh="max-h-[795px]===max-h-[90vh]">
      <!-- Drag Handle -->
      <div class="pt-gutter-sm pb-gutter-xs flex justify-center">
        <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
      </div>

      <!-- Sheet Header -->
      <header class="px-page-margin pb-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline-variant/60">
        <div class="flex items-center gap-gutter-sm">
          <h1 id="sheet-title" class="font-headline text-headline-sm text-on-surface" data-design-text-token="headline-sm">Keranjang</h1>
          <span id="header-item-badge" class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md tabular-nums" data-design-text-token="label-md">4 pcs</span>
        </div>
        <button type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Tutup keranjang">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
        </button>
      </header>

      <!-- Scrollable Cart Items -->
      <div id="cart-items-scroll" class="flex-1 overflow-y-auto px-page-margin py-gutter-md flex flex-col gap-gutter-sm">
        <div id="cart-list" class="flex flex-col gap-gutter-sm">
          <!-- Rendered by script -->
        </div>

        <!-- Empty State (shown when all items removed) -->
        <div id="empty-cart-state" class="hidden py-gutter-xl px-gutter-md flex flex-col items-center text-center gap-gutter-md">
          <div class="w-24 h-24 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-total-lg" aria-hidden="true">shopping_bag</span>
          </div>
          <div class="flex flex-col gap-gutter-xs">
            <h2 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Keranjang masih kosong</h2>
            <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Ketuk produk di halaman Kasir untuk mulai mencatat transaksi.</p>
          </div>
          <button id="start-add-btn" type="button" class="min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">add_shopping_cart</span>
            <span data-design-text-token="label-lg">Mulai Tambah Produk</span>
          </button>
        </div>
      </div>

      <!-- Summary & Bottom Actions -->
      <footer id="cart-footer" class="bg-surface border-t border-outline-variant px-page-margin pt-gutter-md pb-gutter-lg flex flex-col gap-gutter-md shadow-sm">
        <!-- Breakdown -->
        <div class="flex flex-col gap-gutter-xs">
          <div class="flex items-center justify-between">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Subtotal</span>
            <span id="summary-subtotal" class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp43.000</span>
          </div>
          <div class="flex items-center justify-between">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Diskon</span>
            <span id="summary-discount" class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">−Rp0</span>
          </div>
          <div class="flex items-center justify-between">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pajak (10%)</span>
            <span id="summary-tax" class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp4.300</span>
          </div>
          <div class="pt-gutter-sm mt-gutter-xs border-t border-outline-variant/60 flex items-baseline justify-between">
            <span class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Total</span>
            <span id="summary-total" class="font-total text-total-md text-primary tabular-nums" data-design-text-token="total-md">Rp47.300</span>
          </div>
        </div>

        <!-- Action Buttons (within thumb reach) -->
        <div class="grid grid-cols-1 gap-gutter-sm">
          <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
            <span data-design-text-token="label-lg">Lanjut ke Checkout</span>
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">arrow_forward</span>
          </button>

          <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-surface border border-outline-variant text-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
            <span data-design-text-token="label-lg">Simpan &amp; lanjut jualan</span>
          </button>
        </div>
      </footer>
    </section>

  </div>

  <script data-stitch-original-script="25286369df780775===../../images/roti_bakar.jpg|||8c14ce1d351d87e4===../../images/es_teh_manis.jpg">
    (function () {
      const initialItems = [
        { id: 'c1', name: 'Roti Bakar', price: 25000, qty: 1, photo: 'https://lh3.googleusercontent.com/aida/ALJJyrCBfcyUwxA1H9oLL_F0lJGWnMzgkiKUdzIs4eT0Q1x7iRDPZDy5HOb2589scu8bnxNYiakYwU98cCFEvTEe7c_mvO_tY7ewgXT85gNdf6rXkDxYerK32vsXLa9yAIlmtLVSWqzv1E0dHKX8EjnrXG9_ZAJ-hcvUoD2y0sOidBbJ9vO0GVOLDVbVcdK8IcyWyjHI0GHorm3qFGOHysTOxeZwheiB6eW462NscTWfMyH1MWvPJQ', initial: 'RB', swiped: false },
        { id: 'c2', name: 'Es Teh Manis', price: 6000, qty: 2, photo: 'https://lh3.googleusercontent.com/aida/ALJJyrDZPXGrrYbCx_UhoDXm9966T_wTdIRKm6oA1KpeUWtl06xnDw42tTBSL-GJeHZCTfgfI2RXs_FE0xPpmeL3K-oHj4eXd2mVyoF7ymFvHDl2KYg7dgBTz2aHb_AMH45c1tKobiFc4X4NEwllQcegy8wkla078Y3S7PpmVTGRZ-QF7GnbME1HUm19hkTxOCRX1AWQQa7IVxPvLrMzFN3QvmNy__LJF6yxAIpd-M01OgQeLKvPdFs', initial: 'ET', swiped: false },
        { id: 'c3', name: 'Potong Rambut', price: 12000, qty: 1, photo: null, initial: 'PR', swiped: true }
      ];

      let items = initialItems.map(item => ({ ...item }));
      let hasEdited = false;

      const listEl = document.getElementById('cart-list');
      const emptyEl = document.getElementById('empty-cart-state');
      const footerEl = document.getElementById('cart-footer');
      const badgeEl = document.getElementById('header-item-badge');
      const subtotalEl = document.getElementById('summary-subtotal');
      const discountEl = document.getElementById('summary-discount');
      const taxEl = document.getElementById('summary-tax');
      const totalEl = document.getElementById('summary-total');
      const startAddBtn = document.getElementById('start-add-btn');

      function formatRupiah(amount) {
        return 'Rp' + Math.round(amount).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function updateSummary() {
        const totalQty = items.reduce((sum, i) => sum + i.qty, 0);
        badgeEl.textContent = totalQty + ' pcs';

        if (!hasEdited && items.length === 3) {
          subtotalEl.textContent = 'Rp43.000';
          discountEl.textContent = '−Rp0';
          taxEl.textContent = 'Rp4.300';
          totalEl.textContent = 'Rp47.300';
          return;
        }

        const sub = items.reduce((sum, i) => sum + i.price * i.qty, 0);
        const tax = Math.round(sub * 0.1);
        const total = sub + tax;
        subtotalEl.textContent = formatRupiah(sub);
        discountEl.textContent = '−Rp0';
        taxEl.textContent = formatRupiah(tax);
        totalEl.textContent = formatRupiah(total);
      }

      function renderCart() {
        listEl.innerHTML = '';

        if (items.length === 0) {
          emptyEl.classList.remove('hidden');
          footerEl.classList.add('hidden');
          badgeEl.classList.add('hidden');
          return;
        }

        emptyEl.classList.add('hidden');
        footerEl.classList.remove('hidden');
        badgeEl.classList.remove('hidden');

        items.forEach(item => {
          const wrapper = document.createElement('div');
          wrapper.className = 'relative rounded-card overflow-hidden border border-outline-variant bg-error';

          // Red swipe-reveal Hapus action underneath
          const deleteBg = document.createElement('button');
          deleteBg.type = 'button';
          deleteBg.className = 'absolute inset-y-0 right-0 w-24 bg-error text-on-error font-label text-label-md flex flex-col items-center justify-center gap-gutter-xs';
          deleteBg.setAttribute('aria-label', 'Hapus ' + item.name);
          deleteBg.innerHTML = `
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">delete</span>
            <span class="font-label text-label-md" data-design-text-token="label-md">Hapus</span>
          `;
          deleteBg.addEventListener('click', () => {
            hasEdited = true;
            items = items.filter(i => i.id !== item.id);
            renderCart();
          });

          // Foreground white card row
          const row = document.createElement('article');
          row.setAttribute('data-component-id', 'card-elevated');
          row.setAttribute('data-component-type', 'card');
          row.setAttribute('data-component-variant', 'elevated');
          row.className = 'relative z-10 bg-surface p-gutter-sm flex items-center justify-between gap-gutter-sm transition-transform duration-state-change ease-state-change ' + (item.swiped ? '-translate-x-24' : 'translate-x-0');

          const thumbHtml = item.photo
            ? `<img src="${item.photo}" alt="${item.name}" class="w-12 h-12 rounded object-cover shrink-0 bg-surface-container-low">`
            : `<div class="w-12 h-12 rounded bg-tertiary-container text-on-tertiary-container flex items-center justify-center shrink-0 font-title text-title-md">
                 <span data-design-text-token="title-md">${item.initial}</span>
               </div>`;

          row.innerHTML = `
            <div class="flex items-center gap-gutter-sm min-w-0 flex-1">
              ${thumbHtml}
              <div class="flex flex-col min-w-0">
                <h2 class="font-title text-title-md text-on-surface truncate" data-design-text-token="title-md">${item.name}</h2>
                <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">${formatRupiah(item.price)}</span>
              </div>
            </div>
            <div class="flex items-center gap-gutter-xs shrink-0">
              <button
                type="button"
                data-action="dec"
                aria-label="Kurangi ${item.name}"
                class="min-w-touch-min min-h-touch-min rounded-full flex items-center justify-center"
              >
                <span class="w-8 h-8 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
                  <span class="material-symbols-outlined text-title-md" aria-hidden="true">remove</span>
                </span>
              </button>
              <span class="min-w-6 text-center font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">${item.qty}</span>
              <button
                type="button"
                data-action="inc"
                aria-label="Tambah ${item.name}"
                class="min-w-touch-min min-h-touch-min rounded-full flex items-center justify-center"
              >
                <span class="w-8 h-8 rounded-full bg-primary text-on-primary flex items-center justify-center">
                  <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
                </span>
              </button>
            </div>
          `;

          row.querySelector('[data-action="dec"]').addEventListener('click', () => {
            hasEdited = true;
            if (item.qty > 1) {
              item.qty -= 1;
            } else {
              items = items.filter(i => i.id !== item.id);
            }
            renderCart();
          });

          row.querySelector('[data-action="inc"]').addEventListener('click', () => {
            hasEdited = true;
            item.qty += 1;
            renderCart();
          });

          // Pointer/touch swipe-left support
          let startX = null;
          row.addEventListener('pointerdown', (e) => {
            if (e.target.closest('button')) return;
            startX = e.clientX;
          });
          row.addEventListener('pointerup', (e) => {
            if (startX === null) return;
            const dx = e.clientX - startX;
            startX = null;
            if (dx < -32) {
              item.swiped = true;
              renderCart();
            } else if (dx > 32) {
              item.swiped = false;
              renderCart();
            }
          });

          wrapper.appendChild(deleteBg);
          wrapper.appendChild(row);
          listEl.appendChild(wrapper);
        });

        updateSummary();
      }

      startAddBtn.addEventListener('click', () => {
        items = initialItems.map(item => ({ ...item, swiped: false }));
        hasEdited = false;
        renderCart();
      });

      renderCart();
    })();
  </script>


</body></html>
```

## 3-checkout_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Checkout — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-56" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar + Stepper -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-md flex flex-col gap-gutter-sm border-b border-outline-variant/60">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Keranjang">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Checkout</h1>
      </div>

      <!-- Steps Indicator: 1 Keranjang ✓ — 2 Checkout — 3 Bayar -->
      <nav aria-label="Tahap pembayaran" class="flex items-center justify-between gap-gutter-xs bg-surface rounded-card border border-outline-variant px-gutter-sm py-gutter-sm">
        <div class="flex items-center gap-gutter-xs shrink-0">
          <span class="w-5 h-5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md inline-flex items-center justify-center">
            <span class="material-symbols-outlined text-label-md" aria-hidden="true">check</span>
          </span>
          <span class="font-label text-label-md text-primary" data-design-text-token="label-md">1 Keranjang</span>
        </div>

        <span class="flex-1 h-px bg-primary" aria-hidden="true"></span>

        <div class="flex items-center gap-gutter-xs shrink-0">
          <span class="w-5 h-5 rounded-full bg-primary text-on-primary font-label text-label-md inline-flex items-center justify-center tabular-nums" data-design-text-token="label-md">2</span>
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Checkout</span>
        </div>

        <span class="flex-1 h-px bg-outline-variant" aria-hidden="true"></span>

        <div class="flex items-center gap-gutter-xs shrink-0">
          <span class="w-5 h-5 rounded-full bg-surface-container text-on-surface-variant font-label text-label-md inline-flex items-center justify-center tabular-nums" data-design-text-token="label-md">3</span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Bayar</span>
        </div>
      </nav>
    </header>

    <!-- Main Form Sections -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Customer Section -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center justify-between gap-gutter-sm">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Pelanggan (opsional)</h2>

          <!-- Member Toggle -->
          <button id="member-toggle" type="button" role="switch" aria-checked="false" class="min-h-touch-min px-gutter-sm -mr-gutter-sm inline-flex items-center gap-gutter-sm rounded-full">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Member</span>
            <span id="member-track" class="w-11 h-6 rounded-full bg-surface-container-high border border-outline-variant p-0.5 flex items-center transition-colors duration-state-change">
              <span id="member-thumb" class="w-5 h-5 rounded-full bg-outline transition-transform duration-state-change translate-x-0"></span>
            </span>
          </button>
        </div>

        <label class="w-full flex flex-col gap-gutter-xs" data-component-id="input-field-icon" data-component-type="input-field" data-component-variant="with-icon">
          <span class="sr-only font-label text-label-md text-on-surface" data-design-text-token="label-md">Nama pelanggan atau nomor WhatsApp</span>
          <div class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md flex items-center gap-gutter-sm focus-within:border-primary focus-within:ring-1 focus-within:ring-primary">
            <span class="material-symbols-outlined text-on-surface-variant text-title-lg shrink-0" aria-hidden="true">person_search</span>
            <input type="text" placeholder="Nama pelanggan atau nomor WhatsApp" class="w-full border-0 bg-transparent p-0 font-body text-body-md text-on-surface placeholder:text-on-surface-variant focus:ring-0">
          </div>
        </label>
      </section>

      <!-- Discount Section -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center justify-between gap-gutter-sm">
          <div class="flex items-center gap-gutter-sm">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Diskon</h2>
            <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md tabular-nums" data-design-text-token="label-md">−Rp2.000</span>
          </div>
          <button id="add-discount-btn" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center gap-gutter-xs active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">sell</span>
            <span data-design-text-token="label-lg">Tambah Diskon</span>
          </button>
        </div>

        <!-- Discount Options -->
        <div id="discount-options" class="grid grid-cols-2 gap-gutter-sm">
          <button type="button" data-discount-mode="item" aria-pressed="false" class="min-h-touch-min px-gutter-sm py-gutter-xs rounded-card bg-surface border border-outline-variant text-on-surface font-label text-label-md text-center transition-colors duration-state-change">
            <span data-design-text-token="label-md">Diskon per item</span>
          </button>
          <button type="button" data-discount-mode="total" aria-pressed="true" class="min-h-touch-min px-gutter-sm py-gutter-xs rounded-card bg-primary-container border border-primary text-on-primary-container font-label text-label-md text-center transition-colors duration-state-change">
            <span data-design-text-token="label-md">Diskon total (Rp atau %)</span>
          </button>
        </div>

        <!-- Quick Discount Amount Pills -->
        <div class="flex items-center gap-gutter-sm overflow-x-auto py-gutter-xs">
          <button type="button" data-disc="0" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface shrink-0 tabular-nums">
            <span data-design-text-token="label-md">Tanpa diskon</span>
          </button>
          <button type="button" data-disc="2000" class="min-h-touch-min px-gutter-md rounded-full bg-secondary-container border border-secondary font-label text-label-md text-on-secondary-container shrink-0 tabular-nums">
            <span data-design-text-token="label-md">Rp2.000</span>
          </button>
          <button type="button" data-disc="5000" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface shrink-0 tabular-nums">
            <span data-design-text-token="label-md">Rp5.000</span>
          </button>
          <button type="button" data-disc="4730" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface shrink-0 tabular-nums">
            <span data-design-text-token="label-md">10%</span>
          </button>
        </div>

        <!-- Summary inside Discount Card -->
        <div class="pt-gutter-sm border-t border-outline-variant/60 flex flex-col gap-gutter-xs">
          <div class="flex items-center justify-between">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Total sebelum diskon</span>
            <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp47.300</span>
          </div>
          <div class="flex items-center justify-between">
            <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Diskon diterapkan</span>
            <span id="discount-applied-label" class="font-money text-money-md text-secondary tabular-nums" data-design-text-token="money-md">−Rp2.000</span>
          </div>
          <div class="flex items-center justify-between">
            <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Total setelah diskon</span>
            <span id="after-discount-label" class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp45.300</span>
          </div>
        </div>
      </section>

      <!-- Order Note Section -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-xs" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <label class="w-full flex flex-col gap-gutter-xs" data-component-id="input-field-text" data-component-type="input-field" data-component-variant="text">
          <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Catatan pesanan (opsional)</span>
          <input type="text" placeholder="Contoh: Pedas sedang, tanpa es" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-body text-body-md text-on-surface placeholder:text-on-surface-variant focus:border-primary focus:ring-1 focus:ring-primary">
        </label>
      </section>

    </main>

    <!-- Bottom Action Dock + Bottom Navigation -->
    <div class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto flex flex-col">
      <!-- Total Bayar + Primary CTA -->
      <div class="bg-surface border-t border-outline-variant px-page-margin pt-gutter-sm pb-gutter-sm flex flex-col gap-gutter-sm shadow-md">
        <div class="flex items-baseline justify-between gap-gutter-sm">
          <span class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Total Bayar</span>
          <span id="total-bayar-label" class="font-total text-total-lg text-primary tabular-nums" data-design-text-token="total-lg">Rp45.300</span>
        </div>
        <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span data-design-text-token="label-lg">Pilih Metode Pembayaran</span>
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">arrow_forward</span>
        </button>
      </div>

      <!-- Bottom Navigation (5 items, Kasir active) -->
      <nav aria-label="Navigasi utama" class="bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
        <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
          <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">point_of_sale</span>
            </span>
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Kasir</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">inventory_2</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">calculate</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">storefront</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kelola</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">account_circle</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Akun</span>
          </button>
        </div>
      </nav>
    </div>

  </div>

  <script>
    (function () {
      const baseTotal = 47300;
      let isMember = false;
      let discount = 2000;

      const memberBtn = document.getElementById('member-toggle');
      const memberTrack = document.getElementById('member-track');
      const memberThumb = document.getElementById('member-thumb');
      const discountAppliedEl = document.getElementById('discount-applied-label');
      const afterDiscountEl = document.getElementById('after-discount-label');
      const totalBayarEl = document.getElementById('total-bayar-label');

      function formatRupiah(amount) {
        return 'Rp' + Math.max(0, Math.round(amount)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function updateTotals() {
        const finalTotal = Math.max(0, baseTotal - discount);
        discountAppliedEl.textContent = discount > 0 ? '−' + formatRupiah(discount) : '−Rp0';
        afterDiscountEl.textContent = formatRupiah(finalTotal);
        totalBayarEl.textContent = formatRupiah(finalTotal);
      }

      memberBtn.addEventListener('click', () => {
        isMember = !isMember;
        memberBtn.setAttribute('aria-checked', isMember ? 'true' : 'false');
        if (isMember) {
          memberTrack.classList.remove('bg-surface-container-high', 'border-outline-variant');
          memberTrack.classList.add('bg-primary', 'border-primary');
          memberThumb.classList.remove('bg-outline', 'translate-x-0');
          memberThumb.classList.add('bg-on-primary', 'translate-x-5');
        } else {
          memberTrack.classList.add('bg-surface-container-high', 'border-outline-variant');
          memberTrack.classList.remove('bg-primary', 'border-primary');
          memberThumb.classList.add('bg-outline', 'translate-x-0');
          memberThumb.classList.remove('bg-on-primary', 'translate-x-5');
        }
      });

      document.querySelectorAll('[data-discount-mode]').forEach(btn => {
        btn.addEventListener('click', () => {
          document.querySelectorAll('[data-discount-mode]').forEach(b => {
            const active = b === btn;
            b.setAttribute('aria-pressed', active ? 'true' : 'false');
            b.className = active
              ? 'min-h-touch-min px-gutter-sm py-gutter-xs rounded-card bg-primary-container border border-primary text-on-primary-container font-label text-label-md text-center transition-colors duration-state-change'
              : 'min-h-touch-min px-gutter-sm py-gutter-xs rounded-card bg-surface border border-outline-variant text-on-surface font-label text-label-md text-center transition-colors duration-state-change';
          });
        });
      });

      document.querySelectorAll('[data-disc]').forEach(btn => {
        btn.addEventListener('click', () => {
          discount = Number(btn.getAttribute('data-disc')) || 0;
          document.querySelectorAll('[data-disc]').forEach(b => {
            const active = b === btn;
            b.className = active
              ? 'min-h-touch-min px-gutter-md rounded-full bg-secondary-container border border-secondary font-label text-label-md text-on-secondary-container shrink-0 tabular-nums'
              : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface shrink-0 tabular-nums';
          });
          updateTotals();
        });
      });

      updateTotals();
    })();
  </script>


</body></html>
```

## 4-pembayaran_qris_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Pembayaran QRIS — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col justify-between pb-36" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline-variant/60">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Checkout">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Pembayaran</h1>
      </div>

      <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md inline-flex items-center gap-gutter-xs" data-design-text-token="label-md">
        <span class="material-symbols-outlined text-label-md" aria-hidden="true">wifi_off</span>
        <span>Offline</span>
      </span>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Big Amount at Top + Method Chips -->
      <section class="flex flex-col items-center text-center gap-gutter-sm">
        <div class="flex flex-col items-center gap-gutter-xs">
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Total Bayar</span>
          <p class="font-total text-total-lg text-primary tabular-nums" data-design-text-token="total-lg">Rp45.300</p>
        </div>

        <!-- Payment Method Chips -->
        <div role="tablist" aria-label="Metode pembayaran" class="flex items-center justify-center gap-gutter-sm">
          <button role="tab" aria-selected="true" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center gap-gutter-xs">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">qr_code_2</span>
            <span data-design-text-token="label-lg">QRIS</span>
          </button>
          <button role="tab" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">payments</span>
            <span data-design-text-token="label-lg">Tunai</span>
          </button>
          <button role="tab" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center gap-gutter-xs">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">account_balance</span>
            <span data-design-text-token="label-lg">Transfer</span>
          </button>
        </div>
      </section>

      <!-- Offline Warning Banner (Secondary Orange Container) -->
      <aside role="alert" class="rounded-card bg-secondary-container border border-secondary/30 p-gutter-sm flex items-start gap-gutter-sm">
        <span class="material-symbols-outlined text-title-lg text-secondary shrink-0 mt-0.5" aria-hidden="true">warning</span>
        <p class="font-body text-body-md text-on-secondary-container text-pretty" data-design-text-token="body-md">
          Perangkat offline — pembayaran QRIS tidak bisa diverifikasi otomatis. Minta pelanggan menunjukkan bukti pembayaran sebelum menyelesaikan transaksi.
        </p>
      </aside>

      <!-- Center QR Code Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col items-center text-center gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="w-full flex items-center justify-between px-gutter-xs">
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">QRIS Nasional</span>
          <span class="font-label text-label-md text-primary" data-design-text-token="label-md">Berlaku 05:00</span>
        </div>

        <!-- QR Code with Centered Logo -->
        <div class="relative w-52 h-52 p-gutter-sm rounded-card bg-surface border border-outline-variant flex items-center justify-center">
          <svg viewBox="0 0 21 21" class="w-full h-full" role="img" aria-label="Kode QR Pembayaran QRIS ALDI STORE">
            <rect width="21" height="21" fill="#FFFFFF"></rect>
            <!-- Top-left finder -->
            <path d="M0,0 h7 v7 h-7 z M1,1 v5 h5 v-5 z M2,2 h3 v3 h-3 z" fill="#181D1A" fill-rule="evenodd"></path>
            <!-- Top-right finder -->
            <path d="M14,0 h7 v7 h-7 z M15,1 v5 h5 v-5 z M16,2 h3 v3 h-3 z" fill="#181D1A" fill-rule="evenodd"></path>
            <!-- Bottom-left finder -->
            <path d="M0,14 h7 v7 h-7 z M1,15 v5 h5 v-5 z M2,16 h3 v3 h-3 z" fill="#181D1A" fill-rule="evenodd"></path>
            <!-- Timing & data modules -->
            <path d="M8,0 h1 v1 h-1 z M10,0 h2 v1 h-2 z M8,2 h2 v1 h-2 z M11,2 h2 v1 h-2 z M9,4 h1 v2 h-1 z M12,4 h1 v1 h-1 z M8,6 h1 v1 h-1 z M10,6 h1 v1 h-1 z M12,6 h1 v1 h-1 z
                     M0,8 h1 v1 h-1 z M2,8 h2 v1 h-2 z M5,8 h2 v1 h-2 z M14,8 h2 v1 h-2 z M18,8 h3 v1 h-3 z
                     M1,10 h2 v1 h-2 z M4,10 h1 v2 h-1 z M6,10 h1 v1 h-1 z M15,10 h1 v2 h-1 z M17,10 h2 v1 h-2 z M20,10 h1 v1 h-1 z
                     M0,12 h2 v1 h-2 z M3,12 h1 v1 h-1 z M6,12 h1 v1 h-1 z M14,12 h1 v1 h-1 z M16,12 h3 v1 h-3 z
                     M8,14 h2 v1 h-2 z M11,14 h2 v1 h-2 z M14,14 h3 v1 h-3 z M19,14 h2 v1 h-2 z
                     M8,16 h1 v2 h-1 z M10,16 h3 v1 h-3 z M14,16 h1 v3 h-1 z M16,16 h2 v2 h-2 z M19,16 h1 v1 h-1 z
                     M9,18 h2 v1 h-2 z M12,18 h1 v2 h-1 z M17,18 h2 v1 h-2 z M20,18 h1 v3 h-1 z
                     M8,20 h3 v1 h-3 z M14,20 h2 v1 h-2 z M18,20 h1 v1 h-1 z" fill="#181D1A"></path>
          </svg>
          <!-- Center Logo Badge -->
          <div class="absolute w-10 h-10 rounded-card bg-surface border border-outline-variant shadow-sm flex items-center justify-center">
            <span class="w-8 h-8 rounded bg-primary text-on-primary flex items-center justify-center">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">storefront</span>
            </span>
          </div>
        </div>

        <!-- Merchant Name & NMID -->
        <div class="flex flex-col items-center gap-gutter-xs">
          <h2 class="font-title text-title-md text-on-surface tracking-wide" data-design-text-token="title-md">ALDI STORE</h2>
          <p class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">NMID: ID1024088912345</p>
        </div>

        <!-- Status Text -->
        <div id="qris-status-pill" class="px-gutter-md py-gutter-xs rounded-full bg-surface-container-low inline-flex items-center gap-gutter-xs">
          <span class="material-symbols-outlined text-title-md text-tertiary" aria-hidden="true">hourglass_top</span>
          <span id="qris-status-text" class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Menunggu pembayaran…</span>
        </div>
      </section>

    </main>

    <!-- Bottom Action Buttons (within thumb reach) -->
    <footer class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto bg-surface border-t border-outline-variant px-page-margin pt-gutter-sm pb-gutter-md flex flex-col gap-gutter-xs shadow-md">
      <button id="check-status-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">refresh</span>
        <span data-design-text-token="label-lg">Periksa Status</span>
      </button>

      <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-transparent text-error font-label text-label-lg inline-flex items-center justify-center hover:bg-error-container/40 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="tertiary">
        <span data-design-text-token="label-lg">Batalkan</span>
      </button>
    </footer>

  </div>

  <script>
    (function () {
      const checkBtn = document.getElementById('check-status-btn');
      const statusText = document.getElementById('qris-status-text');
      const statusPill = document.getElementById('qris-status-pill');

      checkBtn.addEventListener('click', () => {
        statusText.textContent = 'Pembayaran diterima! Memproses struk…';
        statusText.className = 'font-body text-body-md text-on-primary-container';
        statusPill.className = 'px-gutter-md py-gutter-xs rounded-full bg-primary-container inline-flex items-center gap-gutter-xs';
      });
    })();
  </script>


</body></html>
```

## 5-struk_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Struk — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col justify-between pb-48" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Main Scrollable Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Small Pembayaran Berhasil Banner -->
      <div role="status" class="rounded-card bg-primary-container text-on-primary-container px-gutter-md py-gutter-sm flex items-center justify-center gap-gutter-sm shadow-sm">
        <span class="material-symbols-outlined text-title-lg text-primary" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">check_circle</span>
        <span class="font-title text-title-md text-on-primary-container" data-design-text-token="title-md">Pembayaran Berhasil</span>
      </div>

      <!-- Printed Receipt Card with Torn Top & Bottom Edges -->
      <article class="flex flex-col drop-shadow-sm" aria-label="Struk transaksi">
        <!-- Torn Top Edge -->
        <svg viewBox="0 0 360 12" preserveAspectRatio="none" class="w-full h-3 block" aria-hidden="true">
          <path d="M0,12 L10,2 L20,12 L30,2 L40,12 L50,2 L60,12 L70,2 L80,12 L90,2 L100,12 L110,2 L120,12 L130,2 L140,12 L150,2 L160,12 L170,2 L180,12 L190,2 L200,12 L210,2 L220,12 L230,2 L240,12 L250,2 L260,12 L270,2 L280,12 L290,2 L300,12 L310,2 L320,12 L330,2 L340,12 L350,2 L360,12 Z" fill="#FFFFFF" stroke="#BFC9C0" stroke-width="1"></path>
          <rect x="0" y="11" width="360" height="2" fill="#FFFFFF"></rect>
        </svg>

        <!-- Receipt Paper Body -->
        <div class="bg-surface border-x border-outline-variant px-gutter-md py-gutter-sm flex flex-col gap-gutter-sm">

          <!-- Store Header -->
          <header class="flex flex-col items-center text-center gap-gutter-xs pb-gutter-sm border-b border-dashed border-outline-variant">
            <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">aldi store</h1>
            <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Jl. Merdeka No. 42, Bandung</p>
            <div class="w-full pt-gutter-xs flex flex-col gap-gutter-xs text-left">
              <div class="flex items-center justify-between">
                <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Tanggal</span>
                <span class="font-label text-label-md text-on-surface tabular-nums" data-design-text-token="label-md">11 Des 2026, 07:15</span>
              </div>
              <div class="flex items-center justify-between">
                <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
                <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">agus</span>
              </div>
              <div class="flex items-center justify-between">
                <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">No. Struk</span>
                <span class="font-label text-label-md text-on-surface tabular-nums" data-design-text-token="label-md">#POS-261211-042</span>
              </div>
            </div>
          </header>

          <!-- Item Lines -->
          <section class="flex flex-col gap-gutter-sm pb-gutter-sm border-b border-dashed border-outline-variant">
            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Roti Bakar</span>
                <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">1 × Rp25.000</span>
              </div>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp25.000</span>
            </div>

            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Es Teh Manis</span>
                <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">2 × Rp6.000</span>
              </div>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp12.000</span>
            </div>

            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-body text-body-md text-on-surface" data-design-text-token="body-md">Potong Rambut</span>
                <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">1 × Rp12.000</span>
              </div>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp12.000</span>
            </div>
          </section>

          <!-- Summary -->
          <section class="flex flex-col gap-gutter-xs pb-gutter-sm border-b border-dashed border-outline-variant">
            <div class="flex items-center justify-between">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Subtotal</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp43.000</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Diskon</span>
              <span class="font-money text-money-md text-secondary tabular-nums" data-design-text-token="money-md">−Rp2.000</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pajak (10%)</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp4.100</span>
            </div>
            <div class="pt-gutter-xs flex items-baseline justify-between">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Total</span>
              <span class="font-total text-total-md text-on-surface tabular-nums" data-design-text-token="total-md">Rp45.100</span>
            </div>
          </section>

          <!-- Payment Section -->
          <section class="flex flex-col gap-gutter-xs pb-gutter-xs">
            <div class="flex items-center justify-between">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Tunai</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp50.000</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Kembalian</span>
              <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp4.900</span>
            </div>
          </section>

          <p class="pt-gutter-xs border-t border-dashed border-outline-variant text-center font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">
            Terima kasih telah berbelanja di aldi store
          </p>
        </div>

        <!-- Torn Bottom Edge -->
        <svg viewBox="0 0 360 12" preserveAspectRatio="none" class="w-full h-3 block" aria-hidden="true">
          <path d="M0,0 L10,10 L20,0 L30,10 L40,0 L50,10 L60,0 L70,10 L80,0 L90,10 L100,0 L110,10 L120,0 L130,10 L140,0 L150,10 L160,0 L170,10 L180,0 L190,10 L200,0 L210,10 L220,0 L230,10 L240,0 L250,10 L260,0 L270,10 L280,0 L290,10 L300,0 L310,10 L320,0 L330,10 L340,0 L350,10 L360,0 Z" fill="#FFFFFF" stroke="#BFC9C0" stroke-width="1"></path>
          <rect x="0" y="0" width="360" height="2" fill="#FFFFFF"></rect>
        </svg>
      </article>

    </main>

    <!-- Bottom Action Buttons (within thumb reach) -->
    <footer class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto bg-surface border-t border-outline-variant px-page-margin pt-gutter-sm pb-gutter-md flex flex-col gap-gutter-xs shadow-md">
      <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">print</span>
        <span data-design-text-token="label-lg">Cetak Struk</span>
      </button>

      <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
        <span class="material-symbols-outlined text-title-md" aria-hidden="true">share</span>
        <span data-design-text-token="label-lg">Bagikan (WhatsApp)</span>
      </button>

      <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-transparent text-on-surface-variant font-label text-label-lg inline-flex items-center justify-center hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="tertiary">
        <span data-design-text-token="label-lg">Selesai</span>
      </button>
    </footer>

  </div>


</body></html>
```

## 6-login_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Login — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
  <div class="min-h-[884px] max-w-md mx-auto bg-background px-page-margin py-gutter-lg flex flex-col justify-between gap-gutter-md" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top Brand Header -->
    <header class="flex flex-col items-center text-center gap-gutter-xs pt-gutter-xs">
      <div class="w-16 h-16 rounded-sheet bg-primary text-on-primary shadow-sm flex items-center justify-center">
        <span class="material-symbols-outlined text-total-lg" aria-hidden="true">point_of_sale</span>
      </div>
      <h1 class="font-headline text-headline-sm text-primary" data-design-text-token="headline-sm">POS Pintar</h1>
      <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Kasir &amp; Manajemen Toko</p>
    </header>

    <!-- Account Picker + PIN Pad -->
    <main class="flex-1 flex flex-col gap-gutter-md">

      <!-- Pilih Pengguna Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Pilih Pengguna</h2>

        <div id="account-list" role="radiogroup" aria-label="Daftar akun pengguna" class="flex flex-col gap-gutter-xs">
          <button type="button" role="radio" aria-checked="false" data-user="Aldi" data-role="Pemilik" class="min-h-touch-min w-full px-gutter-sm py-gutter-xs rounded-card bg-surface border border-outline-variant flex items-center justify-between gap-gutter-sm text-left transition-colors duration-state-change">
            <span class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-10 h-10 rounded-full bg-tertiary-container text-on-tertiary-container font-title text-title-md flex items-center justify-center shrink-0">A</span>
              <span class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface truncate" data-design-text-token="title-md">Aldi</span>
                <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Pemilik</span>
              </span>
            </span>
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">chevron_right</span>
          </button>

          <button type="button" role="radio" aria-checked="true" data-user="agus" data-role="Kasir" class="min-h-touch-min w-full px-gutter-sm py-gutter-xs rounded-card bg-primary-container border border-primary flex items-center justify-between gap-gutter-sm text-left transition-colors duration-state-change">
            <span class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-10 h-10 rounded-full bg-primary text-on-primary font-title text-title-md flex items-center justify-center shrink-0">a</span>
              <span class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-primary-container truncate" data-design-text-token="title-md">agus</span>
                <span class="font-label text-label-md text-on-primary-container" data-design-text-token="label-md">Kasir</span>
              </span>
            </span>
            <span class="material-symbols-outlined text-title-lg text-on-primary-container" aria-hidden="true">check_circle</span>
          </button>

          <button type="button" role="radio" aria-checked="false" data-user="Siti" data-role="Kasir" class="min-h-touch-min w-full px-gutter-sm py-gutter-xs rounded-card bg-surface border border-outline-variant flex items-center justify-between gap-gutter-sm text-left transition-colors duration-state-change">
            <span class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-10 h-10 rounded-full bg-secondary-container text-on-secondary-container font-title text-title-md flex items-center justify-center shrink-0">S</span>
              <span class="flex flex-col min-w-0">
                <span class="font-title text-title-md text-on-surface truncate" data-design-text-token="title-md">Siti</span>
                <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
              </span>
            </span>
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">chevron_right</span>
          </button>
        </div>
      </section>

      <!-- PIN Pad Card -->
      <section id="pin-section" class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col items-center gap-gutter-md" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex flex-col items-center gap-gutter-xs text-center">
          <p id="pin-prompt" class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Masukkan PIN untuk agus (Kasir)</p>
          <p class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">4–6 digit angka</p>
        </div>

        <!-- Masked PIN Dots (6 slots) -->
        <div id="pin-dots" class="flex items-center justify-center gap-gutter-sm py-gutter-xs" aria-label="PIN tersembunyi">
          <span class="w-4 h-4 rounded-full border-2 border-primary bg-primary"></span>
          <span class="w-4 h-4 rounded-full border-2 border-primary bg-primary"></span>
          <span class="w-4 h-4 rounded-full border-2 border-primary bg-primary"></span>
          <span class="w-4 h-4 rounded-full border-2 border-primary bg-primary"></span>
          <span class="w-4 h-4 rounded-full border-2 border-outline-variant bg-transparent"></span>
          <span class="w-4 h-4 rounded-full border-2 border-outline-variant bg-transparent"></span>
        </div>

        <!-- Error / Lockout Alert (hidden until triggered) -->
        <div id="pin-error" role="alert" class="hidden w-full rounded-card bg-error-container text-on-error-container px-gutter-sm py-gutter-xs flex items-center justify-center gap-gutter-xs text-center">
          <span class="material-symbols-outlined text-title-md shrink-0" aria-hidden="true">lock_clock</span>
          <span id="pin-error-text" class="font-label text-label-md" data-design-text-token="label-md">Akun terkunci 15 menit</span>
        </div>

        <!-- Numeric Keypad 1-9, 0, Backspace -->
        <div id="keypad" class="w-full max-w-xs grid grid-cols-3 gap-gutter-sm">
          <button type="button" data-key="1" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">1</button>
          <button type="button" data-key="2" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">2</button>
          <button type="button" data-key="3" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">3</button>
          <button type="button" data-key="4" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">4</button>
          <button type="button" data-key="5" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">5</button>
          <button type="button" data-key="6" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">6</button>
          <button type="button" data-key="7" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">7</button>
          <button type="button" data-key="8" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">8</button>
          <button type="button" data-key="9" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">9</button>
          <div aria-hidden="true"></div>
          <button type="button" data-key="0" class="min-h-touch-min rounded-full bg-surface-container-low border border-outline-variant font-title text-title-lg text-on-surface hover:bg-primary-container active:scale-95 transition-transform duration-state-change tabular-nums">0</button>
          <button type="button" id="backspace-btn" aria-label="Hapus digit" class="min-h-touch-min rounded-full bg-surface border border-outline-variant text-on-surface-variant hover:bg-surface-container-low flex items-center justify-center active:scale-95 transition-transform duration-state-change">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">backspace</span>
          </button>
        </div>

        <!-- Primary Button Masuk -->
        <button id="login-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span data-design-text-token="label-lg">Masuk</span>
        </button>
      </section>

      <!-- Lupa PIN Owner Link & Recovery Card -->
      <div class="flex flex-col items-center gap-gutter-sm">
        <button id="forgot-pin-btn" type="button" class="min-h-touch-min px-gutter-md rounded-full text-primary font-label text-label-lg hover:bg-primary-container/40">
          <span data-design-text-token="label-lg">Lupa PIN Owner?</span>
        </button>

        <section id="recovery-card" class="hidden w-full bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm">
          <h3 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Pemulihan PIN Pemilik</h3>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pilih metode verifikasi untuk mengatur ulang PIN Owner:</p>
          <div class="grid grid-cols-1 gap-gutter-xs">
            <button type="button" class="min-h-touch-min px-gutter-md rounded-card bg-surface-container-low border border-outline-variant flex items-center gap-gutter-sm text-left hover:border-primary">
              <span class="material-symbols-outlined text-title-lg text-primary" aria-hidden="true">help_outline</span>
              <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Jawab Pertanyaan Keamanan</span>
            </button>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-card bg-surface-container-low border border-outline-variant flex items-center gap-gutter-sm text-left hover:border-primary">
              <span class="material-symbols-outlined text-title-lg text-primary" aria-hidden="true">sms</span>
              <span class="font-label text-label-lg text-on-surface" data-design-text-token="label-lg">Kirim Kode ke Nomor HP Pemilik</span>
            </button>
          </div>
        </section>
      </div>

    </main>
  </div>

  <script>
    (function () {
      let selectedUser = 'agus';
      let selectedRole = 'Kasir';
      let pin = '1234';
      let wrongAttempts = 0;
      let isLocked = false;

      const accountButtons = document.querySelectorAll('#account-list button[data-user]');
      const pinPrompt = document.getElementById('pin-prompt');
      const pinDots = document.getElementById('pin-dots').children;
      const pinError = document.getElementById('pin-error');
      const pinErrorText = document.getElementById('pin-error-text');
      const loginBtn = document.getElementById('login-btn');
      const forgotBtn = document.getElementById('forgot-pin-btn');
      const recoveryCard = document.getElementById('recovery-card');

      function renderDots() {
        for (let i = 0; i < 6; i++) {
          pinDots[i].className = i < pin.length
            ? 'w-4 h-4 rounded-full border-2 border-primary bg-primary'
            : 'w-4 h-4 rounded-full border-2 border-outline-variant bg-transparent';
        }
      }

      accountButtons.forEach(btn => {
        btn.addEventListener('click', () => {
          selectedUser = btn.getAttribute('data-user');
          selectedRole = btn.getAttribute('data-role');
          pin = '';
          wrongAttempts = 0;
          isLocked = false;
          pinError.classList.add('hidden');
          loginBtn.disabled = false;
          pinPrompt.textContent = `Masukkan PIN untuk ${selectedUser} (${selectedRole})`;

          accountButtons.forEach(b => {
            const active = b === btn;
            b.setAttribute('aria-checked', active ? 'true' : 'false');
            b.className = active
              ? 'min-h-touch-min w-full px-gutter-sm py-gutter-xs rounded-card bg-primary-container border border-primary flex items-center justify-between gap-gutter-sm text-left transition-colors duration-state-change'
              : 'min-h-touch-min w-full px-gutter-sm py-gutter-xs rounded-card bg-surface border border-outline-variant flex items-center justify-between gap-gutter-sm text-left transition-colors duration-state-change';
          });
          renderDots();
        });
      });

      document.querySelectorAll('#keypad button[data-key]').forEach(btn => {
        btn.addEventListener('click', () => {
          if (isLocked || pin.length >= 6) return;
          pin += btn.getAttribute('data-key');
          pinError.classList.add('hidden');
          renderDots();
        });
      });

      document.getElementById('backspace-btn').addEventListener('click', () => {
        if (isLocked || pin.length === 0) return;
        pin = pin.slice(0, -1);
        renderDots();
      });

      loginBtn.addEventListener('click', () => {
        if (isLocked) return;
        if (pin.length < 4) {
          pinErrorText.textContent = 'PIN minimal 4 digit.';
          pinError.classList.remove('hidden');
          return;
        }
        if (pin !== '1234') {
          wrongAttempts += 1;
          pin = '';
          renderDots();
          if (wrongAttempts >= 5) {
            isLocked = true;
            loginBtn.disabled = true;
            pinErrorText.textContent = 'Akun terkunci 15 menit';
          } else {
            pinErrorText.textContent = `PIN salah (${wrongAttempts}/5 percobaan)`;
          }
          pinError.classList.remove('hidden');
        } else {
          pinError.classList.add('hidden');
        }
      });

      forgotBtn.addEventListener('click', () => {
        recoveryCard.classList.toggle('hidden');
      });

      renderDots();
    })();
  </script>


</body></html>
```

## 7-daftar_meja_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Daftar Meja — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm flex flex-col gap-gutter-sm border-b border-outline-variant/60">
      <div class="flex items-center justify-between gap-gutter-sm">
        <div class="flex items-center gap-gutter-sm">
          <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
          </button>
          <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Daftar Meja</h1>
        </div>

        <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-primary font-label text-label-lg inline-flex items-center gap-gutter-xs hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">edit_square</span>
          <span data-design-text-token="label-lg">Edit Layout</span>
        </button>
      </div>

      <!-- Floor Tabs -->
      <div role="tablist" aria-label="Pilih lantai" class="grid grid-cols-2 gap-gutter-sm">
        <button role="tab" data-floor="1" aria-selected="true" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Lantai 1</span>
        </button>
        <button role="tab" data-floor="2" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Lantai 2</span>
        </button>
      </div>
    </header>

    <!-- Table Grid -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">
      <!-- Status Legend -->
      <div class="flex flex-wrap items-center gap-gutter-sm">
        <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">Kosong</span>
        <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md" data-design-text-token="label-md">Terisi</span>
        <span class="px-gutter-sm py-0.5 rounded-full bg-error-container text-on-error-container font-label text-label-md" data-design-text-token="label-md">Butuh dibersihkan</span>
      </div>

      <div id="table-grid" class="grid grid-cols-2 gap-gutter-sm items-stretch">
        <!-- Rendered by script -->
      </div>
    </main>

    <!-- Bill Meja Bottom Sheet (opened when tapping a table) -->
    <div id="bill-sheet-backdrop" class="hidden fixed inset-0 z-40 max-w-md mx-auto bg-inverse-surface/45 flex flex-col justify-end">
      <section role="dialog" aria-modal="true" aria-labelledby="bill-table-title" class="bg-background rounded-t-sheet shadow-xl flex flex-col max-h-[751px] overflow-hidden" data-stitch-vh="max-h-[751px]===max-h-[85vh]">
        <div class="pt-gutter-sm pb-gutter-xs flex justify-center">
          <span class="w-9 h-1 rounded-full bg-outline-variant" aria-hidden="true"></span>
        </div>

        <header class="px-page-margin pb-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline-variant/60">
          <div class="flex items-center gap-gutter-sm">
            <h2 id="bill-table-title" class="font-headline text-headline-sm text-on-surface" data-design-text-token="headline-sm">Meja 1</h2>
            <span class="px-gutter-sm py-0.5 rounded-full bg-secondary-container text-on-secondary-container font-label text-label-md" data-design-text-token="label-md">Bill Meja</span>
          </div>
          <button id="close-bill-btn" type="button" class="min-w-touch-min min-h-touch-min -mr-gutter-xs rounded-full text-on-surface-variant hover:bg-surface-container-low inline-flex items-center justify-center" aria-label="Tutup Bill Meja">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
        </header>

        <div class="px-page-margin py-gutter-md flex flex-col gap-gutter-sm overflow-y-auto">
          <div id="bill-items" class="bg-surface rounded-card border border-outline-variant p-gutter-md flex flex-col gap-gutter-sm">
            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Es Teh Manis</span>
                <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">2 × Rp6.000</span>
              </div>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp12.000</span>
            </div>
            <div class="flex items-start justify-between gap-gutter-sm">
              <div class="flex flex-col">
                <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Mie Goreng</span>
                <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">1 × Rp16.000</span>
              </div>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp16.000</span>
            </div>
          </div>

          <!-- Bill Summary -->
          <div class="bg-surface rounded-card border border-outline-variant p-gutter-md flex flex-col gap-gutter-xs">
            <div class="flex items-center justify-between">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Subtotal</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp28.000</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pajak (10%)</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp2.800</span>
            </div>
            <div class="pt-gutter-sm mt-gutter-xs border-t border-outline-variant/60 flex items-baseline justify-between">
              <span class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Total</span>
              <span class="font-total text-total-md text-primary tabular-nums" data-design-text-token="total-md">Rp30.800</span>
            </div>
          </div>
        </div>

        <!-- Bill Actions -->
        <footer class="bg-surface border-t border-outline-variant px-page-margin py-gutter-md flex flex-col gap-gutter-sm">
          <div class="grid grid-cols-2 gap-gutter-sm">
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">add</span>
              <span data-design-text-token="label-lg">Tambah Item</span>
            </button>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">swap_horiz</span>
              <span data-design-text-token="label-lg">Pindah Meja</span>
            </button>
          </div>
          <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
            <span data-design-text-token="label-lg">Bayar</span>
          </button>
        </footer>
      </section>
    </div>

    <!-- Bottom Navigation (5 items, Kelola active) -->
    <nav aria-label="Navigasi utama" class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs shadow-sm" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
      <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">point_of_sale</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">inventory_2</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">calculate</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
        </button>
        <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">storefront</span>
          </span>
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Kelola</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">account_circle</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Akun</span>
        </button>
      </div>
    </nav>

  </div>

  <script>
    (function () {
      const floors = {
        '1': [
          { name: 'Meja 1', seats: '4 kursi', status: 'occupied', label: 'Terisi • Rp85.000' },
          { name: 'Meja 2', seats: '2 kursi', status: 'empty', label: 'Kosong' },
          { name: 'Meja 3', seats: '4 kursi', status: 'dirty', label: 'Butuh dibersihkan' },
          { name: 'Meja 4', seats: '6 kursi', status: 'occupied', label: 'Terisi • Rp142.000' },
          { name: 'Meja 5', seats: '2 kursi', status: 'empty', label: 'Kosong' }
        ],
        '2': [
          { name: 'Meja 6', seats: '4 kursi', status: 'empty', label: 'Kosong' },
          { name: 'Meja 7', seats: '4 kursi', status: 'occupied', label: 'Terisi • Rp64.000' },
          { name: 'Meja 8', seats: '6 kursi', status: 'empty', label: 'Kosong' },
          { name: 'Meja 9', seats: '2 kursi', status: 'dirty', label: 'Butuh dibersihkan' }
        ]
      };

      let activeFloor = '1';
      const gridEl = document.getElementById('table-grid');
      const billBackdrop = document.getElementById('bill-sheet-backdrop');
      const billTitle = document.getElementById('bill-table-title');
      const closeBillBtn = document.getElementById('close-bill-btn');

      function getBadgeStyle(status) {
        if (status === 'empty') return 'bg-primary-container text-on-primary-container';
        if (status === 'occupied') return 'bg-secondary-container text-on-secondary-container';
        return 'bg-error-container text-on-error-container';
      }

      function getIcon(status) {
        if (status === 'empty') return 'table_restaurant';
        if (status === 'occupied') return 'receipt_long';
        return 'cleaning_services';
      }

      function renderTables() {
        gridEl.innerHTML = '';
        floors[activeFloor].forEach(t => {
          const card = document.createElement('button');
          card.type = 'button';
          card.setAttribute('data-component-id', 'card-interactive-2');
          card.setAttribute('data-component-type', 'card');
          card.setAttribute('data-component-variant', 'interactive');
          card.className = 'h-full bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col justify-between gap-gutter-sm text-left hover:border-primary active:scale-95 transition-transform duration-state-change';

          card.innerHTML = `
            <div class="flex items-center justify-between gap-gutter-xs">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">${t.name}</span>
              <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">${getIcon(t.status)}</span>
            </div>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">${t.seats}</span>
            <span class="self-start px-gutter-sm py-0.5 rounded-full ${getBadgeStyle(t.status)} font-label text-label-md tabular-nums" data-design-text-token="label-md">${t.label}</span>
          `;

          card.addEventListener('click', () => {
            billTitle.textContent = t.name;
            billBackdrop.classList.remove('hidden');
          });
          gridEl.appendChild(card);
        });
      }

      document.querySelectorAll('[data-floor]').forEach(btn => {
        btn.addEventListener('click', () => {
          activeFloor = btn.getAttribute('data-floor');
          document.querySelectorAll('[data-floor]').forEach(b => {
            const active = b === btn;
            b.setAttribute('aria-selected', active ? 'true' : 'false');
            b.className = active
              ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change'
              : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs transition-colors duration-state-change';
          });
          renderTables();
        });
      });

      closeBillBtn.addEventListener('click', () => {
        billBackdrop.classList.add('hidden');
      });

      billBackdrop.addEventListener('click', (e) => {
        if (e.target === billBackdrop) billBackdrop.classList.add('hidden');
      });

      renderTables();
    })();
  </script>


</body></html>
```

## 8-produk_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Produk — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
    .no-scrollbar::-webkit-scrollbar { display: none; }
    .no-scrollbar { -ms-overflow-style: none; scrollbar-width: none; }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-40" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top Header + Search + Category Chips -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-md pb-gutter-sm flex flex-col gap-gutter-sm border-b border-outline-variant/60">
      <div class="flex items-center justify-between gap-gutter-sm">
        <h1 class="font-headline text-headline-sm text-on-surface" data-design-text-token="headline-sm">Produk</h1>
        <span id="product-count-pill" class="px-gutter-sm py-0.5 rounded-full bg-surface border border-outline-variant font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">4 produk</span>
      </div>

      <!-- Search Field -->
      <div class="min-h-touch-min w-full rounded-full bg-surface border border-outline-variant px-gutter-md flex items-center gap-gutter-sm shadow-sm focus-within:border-primary focus-within:ring-1 focus-within:ring-primary" data-component-id="input-field-icon" data-component-type="input-field" data-component-variant="with-icon">
        <span class="material-symbols-outlined text-on-surface-variant text-title-lg shrink-0" aria-hidden="true">search</span>
        <input id="product-search" type="search" placeholder="Cari produk…" aria-label="Cari produk" class="w-full border-0 bg-transparent p-0 font-body text-body-md text-on-surface placeholder:text-on-surface-variant focus:ring-0">
        <button id="clear-product-search" type="button" class="hidden min-w-touch-min min-h-touch-min -mr-gutter-sm flex items-center justify-center text-on-surface-variant hover:text-on-surface rounded-full" aria-label="Hapus pencarian">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">close</span>
        </button>
      </div>

      <!-- Horizontal Scrollable Category Chips -->
      <div id="product-categories" role="tablist" aria-label="Kategori produk" class="flex items-center gap-gutter-sm overflow-x-auto no-scrollbar py-gutter-xs">
        <button role="tab" data-category="Semua" aria-selected="true" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Semua</span>
        </button>
        <button role="tab" data-category="Makanan" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Makanan</span>
        </button>
        <button role="tab" data-category="Minuman" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Minuman</span>
        </button>
        <button role="tab" data-category="Jasa" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Jasa</span>
        </button>
        <button role="tab" data-category="Lainnya" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Lainnya</span>
        </button>
      </div>
    </header>

    <!-- Product List -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-sm">
      <div id="product-list" class="flex flex-col gap-gutter-sm">
        <!-- Rendered by script -->
      </div>
    </main>

    <!-- Bottom CTA + Bottom Navigation -->
    <div class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto flex flex-col">
      <!-- Tambah Produk Button -->
      <div class="px-page-margin pb-gutter-sm">
        <button id="add-product-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-md hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span data-design-text-token="label-lg">＋ Tambah Produk</span>
        </button>
      </div>

      <!-- Bottom Navigation (5 items, Produk active) -->
      <nav aria-label="Navigasi utama" class="bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs shadow-sm" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
        <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">point_of_sale</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
          </button>
          <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">inventory_2</span>
            </span>
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Produk</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">calculate</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">storefront</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kelola</span>
          </button>
          <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
            <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
              <span class="material-symbols-outlined text-title-lg" aria-hidden="true">account_circle</span>
            </span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Akun</span>
          </button>
        </div>
      </nav>
    </div>

    <!-- Full-Screen Edit Produk Modal Form -->
    <div id="edit-modal" class="hidden fixed inset-0 z-50 max-w-md mx-auto bg-background flex flex-col">
      <header class="px-page-margin py-gutter-sm flex items-center justify-between gap-gutter-sm border-b border-outline-variant bg-surface">
        <div class="flex items-center gap-gutter-sm">
          <button id="close-edit-btn" type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface inline-flex items-center justify-center" aria-label="Tutup form">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">close</span>
          </button>
          <h2 id="edit-modal-title" class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Edit Produk</h2>
        </div>
      </header>

      <form id="edit-product-form" class="flex-1 overflow-y-auto px-page-margin py-gutter-md flex flex-col gap-gutter-md">
        <!-- Foto Produk Upload Placeholder -->
        <div class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Foto Produk</span>
          <button type="button" class="min-h-24 w-full rounded-card border border-dashed border-outline-variant bg-surface p-gutter-md flex flex-col items-center justify-center gap-gutter-xs text-on-surface-variant hover:border-primary">
            <span class="material-symbols-outlined text-title-lg text-primary" aria-hidden="true">add_photo_alternate</span>
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Ketuk untuk unggah foto produk</span>
          </button>
        </div>

        <label class="flex flex-col gap-gutter-xs" data-component-id="input-field-text" data-component-type="input-field" data-component-variant="text">
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Nama Produk</span>
          <input id="field-name" type="text" required class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
        </label>

        <div class="grid grid-cols-2 gap-gutter-sm">
          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Harga Jual (Rp)</span>
            <input id="field-price" type="number" inputmode="numeric" required class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-money text-money-md text-on-surface tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </label>
          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Harga Beli (Rp)</span>
            <input id="field-cost" type="number" inputmode="numeric" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-money text-money-md text-on-surface tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </label>
        </div>

        <div class="grid grid-cols-2 gap-gutter-sm">
          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Kategori</span>
            <select id="field-category" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
              <option value="Makanan">Makanan</option>
              <option value="Minuman">Minuman</option>
              <option value="Jasa">Jasa</option>
              <option value="Lainnya">Lainnya</option>
            </select>
          </label>
          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Barcode/SKU</span>
            <input id="field-sku" type="text" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
          </label>
        </div>

        <div class="grid grid-cols-2 gap-gutter-sm">
          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Stok</span>
            <input id="field-stock" type="number" inputmode="numeric" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-money text-money-md text-on-surface tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </label>
          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Satuan</span>
            <input id="field-unit" type="text" placeholder="pcs / porsi" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
          </label>
        </div>

        <div class="pt-gutter-md flex flex-col gap-gutter-sm">
          <button type="submit" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm">
            <span data-design-text-token="label-lg">Simpan</span>
          </button>
          <button id="cancel-edit-btn" type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center">
            <span data-design-text-token="label-lg">Batal</span>
          </button>
        </div>
      </form>
    </div>

  </div>

  <script data-stitch-original-script="25286369df780775===../../images/roti_bakar.jpg|||00876a65a3bd3b5a===../../images/es_kopi_susu.jpg">
    (function () {
      let products = [
        { id: 'pr1', name: 'Roti Bakar', category: 'Makanan', price: 25000, cost: 14000, sku: 'MKN-01', stock: 37, unit: 'porsi', photo: 'https://lh3.googleusercontent.com/aida/ALJJyrCBfcyUwxA1H9oLL_F0lJGWnMzgkiKUdzIs4eT0Q1x7iRDPZDy5HOb2589scu8bnxNYiakYwU98cCFEvTEe7c_mvO_tY7ewgXT85gNdf6rXkDxYerK32vsXLa9yAIlmtLVSWqzv1E0dHKX8EjnrXG9_ZAJ-hcvUoD2y0sOidBbJ9vO0GVOLDVbVcdK8IcyWyjHI0GHorm3qFGOHysTOxeZwheiB6eW462NscTWfMyH1MWvPJQ', initial: 'RB', swiped: false },
        { id: 'pr2', name: 'Es Kopi Susu', category: 'Minuman', price: 18000, cost: 9500, sku: 'MNM-01', stock: 24, unit: 'gelas', photo: 'https://lh3.googleusercontent.com/aida/ALJJyrBfFWBDQp954D9Oq1mOz16ZM2qjciRP0KOrCOQVQQSp8Ip3m0paKoenOXgqOz0e6sbLPWTjjLGrP7GT-wUqAAXRCbsQuJ1HmFFSKBYzwMP5MJ450q-SdMjWHEISwg9njwwy-YsS9Msq8tUwVAUGlzL4SITuPXjROHyf1_EmHn4q1ZCwXgwZH-gxyv9KgAEGEqZDf5z2P_jsE2E1yY8BuRTt0rrfcIjtXye_TYdZ4riNDezr6TUL', initial: 'EK', swiped: true },
        { id: 'pr3', name: 'Potong Rambut', category: 'Jasa', price: 12000, cost: 0, sku: 'JAS-01', stock: null, unit: 'layanan', photo: null, initial: 'PR', swiped: false },
        { id: 'pr4', name: 'Air Mineral 600ml', category: 'Minuman', price: 4000, cost: 2500, sku: 'MNM-03', stock: 0, unit: 'botol', photo: null, initial: 'AM', swiped: false }
      ];

      let activeCategory = 'Semua';
      let searchQuery = '';
      let editingId = null;

      const listEl = document.getElementById('product-list');
      const countPill = document.getElementById('product-count-pill');
      const searchInput = document.getElementById('product-search');
      const clearSearchBtn = document.getElementById('clear-product-search');
      const editModal = document.getElementById('edit-modal');
      const editModalTitle = document.getElementById('edit-modal-title');
      const formEl = document.getElementById('edit-product-form');

      function formatRupiah(amount) {
        return 'Rp' + Math.round(amount).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
      }

      function openEditModal(product) {
        editingId = product ? product.id : null;
        editModalTitle.textContent = product ? 'Edit Produk' : 'Tambah Produk';
        document.getElementById('field-name').value = product ? product.name : '';
        document.getElementById('field-price').value = product ? product.price : '';
        document.getElementById('field-cost').value = product ? product.cost : '';
        document.getElementById('field-category').value = product ? product.category : 'Makanan';
        document.getElementById('field-sku').value = product ? product.sku : '';
        document.getElementById('field-stock').value = product && product.stock !== null ? product.stock : '';
        document.getElementById('field-unit').value = product ? product.unit : 'pcs';
        editModal.classList.remove('hidden');
      }

      function closeEditModal() {
        editModal.classList.add('hidden');
      }

      function renderList() {
        const q = searchQuery.trim().toLowerCase();
        const filtered = products.filter(p => {
          const matchCat = activeCategory === 'Semua' || p.category === activeCategory;
          const matchQ = !q || p.name.toLowerCase().includes(q) || p.sku.toLowerCase().includes(q);
          return matchCat && matchQ;
        });

        countPill.textContent = filtered.length + ' produk';
        listEl.innerHTML = '';

        filtered.forEach(p => {
          const wrapper = document.createElement('div');
          wrapper.className = 'relative rounded-card overflow-hidden border border-outline-variant bg-surface-container';

          // Swipe-left actions: Edit & Hapus
          const actionsBg = document.createElement('div');
          actionsBg.className = 'absolute inset-y-0 right-0 w-36 flex';
          actionsBg.innerHTML = `
            <button type="button" data-action="edit" class="flex-1 bg-tertiary text-on-tertiary font-label text-label-md flex flex-col items-center justify-center gap-gutter-xs" aria-label="Edit ${p.name}">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">edit</span>
              <span class="font-label text-label-md" data-design-text-token="label-md">Edit</span>
            </button>
            <button type="button" data-action="delete" class="flex-1 bg-error text-on-error font-label text-label-md flex flex-col items-center justify-center gap-gutter-xs" aria-label="Hapus ${p.name}">
              <span class="material-symbols-outlined text-title-md" aria-hidden="true">delete</span>
              <span class="font-label text-label-md" data-design-text-token="label-md">Hapus</span>
            </button>
          `;

          actionsBg.querySelector('[data-action="edit"]').addEventListener('click', () => openEditModal(p));
          actionsBg.querySelector('[data-action="delete"]').addEventListener('click', () => {
            products = products.filter(item => item.id !== p.id);
            renderList();
          });

          const row = document.createElement('article');
          row.setAttribute('data-component-id', 'card-interactive-2');
          row.setAttribute('data-component-type', 'card');
          row.setAttribute('data-component-variant', 'interactive');
          row.className = 'relative z-10 bg-surface p-gutter-sm flex items-center justify-between gap-gutter-sm cursor-pointer transition-transform duration-state-change ease-state-change ' + (p.swiped ? '-translate-x-36' : 'translate-x-0');

          const thumbHtml = p.photo
            ? `<img src="${p.photo}" alt="${p.name}" class="w-12 h-12 rounded object-cover shrink-0 bg-surface-container-low">`
            : `<div class="w-12 h-12 rounded bg-tertiary-container text-on-tertiary-container flex items-center justify-center shrink-0 font-title text-title-md">
                 <span data-design-text-token="title-md">${p.initial}</span>
               </div>`;

          let stockBadge = '';
          if (p.stock === 0) {
            stockBadge = `<span class="font-label text-label-md text-error" data-design-text-token="label-md">Stok 0 (Habis)</span>`;
          } else if (p.stock === null) {
            stockBadge = `<span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Stok —</span>`;
          } else {
            stockBadge = `<span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">Stok ${p.stock}</span>`;
          }

          row.innerHTML = `
            <div class="flex items-center gap-gutter-sm min-w-0 flex-1">
              ${thumbHtml}
              <div class="flex flex-col min-w-0">
                <h2 class="font-title text-title-md text-on-surface truncate" data-design-text-token="title-md">${p.name}</h2>
                <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">${formatRupiah(p.price)}</span>
              </div>
            </div>
            <div class="flex items-center gap-gutter-xs shrink-0">
              ${stockBadge}
              <span class="material-symbols-outlined text-title-md text-on-surface-variant" aria-hidden="true">chevron_right</span>
            </div>
          `;

          row.addEventListener('click', () => openEditModal(p));

          wrapper.appendChild(actionsBg);
          wrapper.appendChild(row);
          listEl.appendChild(wrapper);
        });
      }

      document.querySelectorAll('#product-categories button[data-category]').forEach(btn => {
        btn.addEventListener('click', () => {
          activeCategory = btn.getAttribute('data-category');
          document.querySelectorAll('#product-categories button[data-category]').forEach(b => {
            const active = b === btn;
            b.setAttribute('aria-selected', active ? 'true' : 'false');
            b.className = active
              ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg shrink-0'
              : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0';
          });
          renderList();
        });
      });

      searchInput.addEventListener('input', () => {
        searchQuery = searchInput.value;
        clearSearchBtn.classList.toggle('hidden', !searchQuery);
        renderList();
      });

      clearSearchBtn.addEventListener('click', () => {
        searchInput.value = '';
        searchQuery = '';
        clearSearchBtn.classList.add('hidden');
        renderList();
      });

      document.getElementById('add-product-btn').addEventListener('click', () => openEditModal(null));
      document.getElementById('close-edit-btn').addEventListener('click', closeEditModal);
      document.getElementById('cancel-edit-btn').addEventListener('click', closeEditModal);

      formEl.addEventListener('submit', (e) => {
        e.preventDefault();
        closeEditModal();
      });

      renderList();
    })();
  </script>


</body></html>
```

## 9-kelola_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Kelola — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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

    <!-- Top Header -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-md pb-gutter-sm flex flex-col gap-gutter-xs border-b border-outline-variant/60">
      <h1 class="font-headline text-headline-sm text-on-surface" data-design-text-token="headline-sm">Kelola</h1>
      <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Pengaturan &amp; Manajemen Toko</p>
    </header>

    <!-- 4-Column Icon Grid (13 items in exact order) -->
    <main class="flex-1 px-page-margin pt-gutter-md">
      <div class="grid grid-cols-4 gap-gutter-sm items-stretch">
        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-primary-container text-primary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">bar_chart</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Laporan</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-tertiary-container text-tertiary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">verified</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Cek mutasi &amp; tinjauan bayar</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-secondary-container text-secondary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">receipt_long</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Laporan Pajak</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-primary-container text-primary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">shopping_bag</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Supplier &amp; PO</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-tertiary-container text-tertiary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">group</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Shift &amp; Karyawan</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-error-container text-error flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">wallet</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Piutang</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-primary-container text-primary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">store</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Outlet</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-tertiary-container text-tertiary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" aria-hidden="true">sync</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Sinkronisasi antar perangkat</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-secondary-container text-secondary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">person</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Pelanggan</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-error-container text-error flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">local_offer</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Promo &amp; Voucher</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-primary-container text-primary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">restaurant</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Bill Meja</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-tertiary-container text-tertiary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">edit_square</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Kelola Meja</span>
        </button>

        <button type="button" class="h-full bg-surface rounded-card border border-outline-variant shadow-sm p-gutter-xs py-gutter-sm flex flex-col items-center justify-start gap-gutter-xs text-center hover:border-primary active:scale-95 transition-transform duration-state-change">
          <span class="w-12 h-12 rounded-card bg-primary-container text-primary flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-total-md" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">backup</span>
          </span>
          <span class="font-label text-label-md text-on-surface leading-tight" data-design-text-token="label-md">Backup &amp; Pulihkan</span>
        </button>
      </div>
    </main>

    <!-- Bottom Navigation (5 items, Kelola active) -->
    <nav aria-label="Navigasi utama" class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs shadow-sm" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
      <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">point_of_sale</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">inventory_2</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">calculate</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
        </button>
        <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">storefront</span>
          </span>
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Kelola</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">account_circle</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Akun</span>
        </button>
      </div>
    </nav>

  </div>


</body></html>
```

## 10-akun_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Akun — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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

    <!-- Top Header -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-md pb-gutter-sm border-b border-outline-variant/60">
      <h1 class="font-headline text-headline-sm text-on-surface" data-design-text-token="headline-sm">Akun</h1>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Profile Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md" data-component-id="card-action" data-component-type="card" data-component-variant="action">
        <div class="flex items-center gap-gutter-md">
          <div class="w-16 h-16 rounded-full bg-primary text-on-primary flex items-center justify-center shrink-0">
            <span class="font-headline text-headline-sm" data-design-text-token="headline-sm">A</span>
          </div>
          <div class="flex flex-col gap-gutter-xs min-w-0 flex-1">
            <div class="flex items-center gap-gutter-sm flex-wrap">
              <h2 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Aldi</h2>
              <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md" data-design-text-token="label-md">Pemilik</span>
            </div>
            <p class="font-body text-body-md text-on-surface-variant truncate" data-design-text-token="body-md">aldi@example.com</p>
          </div>
        </div>

        <footer class="pt-gutter-xs border-t border-outline-variant/60 flex justify-end">
          <button type="button" class="min-h-touch-min px-gutter-lg rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-xs hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
            <span class="material-symbols-outlined text-title-md" aria-hidden="true">edit</span>
            <span data-design-text-token="label-lg">Edit Profil</span>
          </button>
        </footer>
      </section>

      <!-- Preferences List -->
      <section class="flex flex-col gap-gutter-xs">
        <h2 class="px-gutter-xs font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Preferensi</h2>
        <div class="bg-surface rounded-card border border-outline-variant shadow-sm divide-y divide-outline-variant/60 overflow-hidden" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <!-- Mode Gelap Toggle -->
          <div class="min-h-touch-min px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm">
            <span class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-9 h-9 rounded-full bg-surface-container text-on-surface-variant flex items-center justify-center shrink-0">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">dark_mode</span>
              </span>
              <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Mode Gelap</span>
            </span>
            <button id="dark-mode-toggle" type="button" role="switch" aria-checked="false" aria-label="Aktifkan Mode Gelap" class="min-w-touch-min min-h-touch-min inline-flex items-center justify-end">
              <span id="dark-track" class="w-11 h-6 rounded-full bg-surface-container-high border border-outline-variant p-0.5 flex items-center transition-colors duration-state-change">
                <span id="dark-thumb" class="w-5 h-5 rounded-full bg-outline transition-transform duration-state-change translate-x-0"></span>
              </span>
            </button>
          </div>

          <!-- Bahasa -->
          <button type="button" class="min-h-touch-min w-full px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm text-left hover:bg-surface-container-low active:bg-surface-container transition-colors duration-state-change">
            <span class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-9 h-9 rounded-full bg-primary-container text-on-primary-container flex items-center justify-center shrink-0">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">language</span>
              </span>
              <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Bahasa</span>
            </span>
            <span class="flex items-center gap-gutter-xs shrink-0">
              <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Indonesia</span>
              <span class="material-symbols-outlined text-title-lg text-on-surface-variant" aria-hidden="true">chevron_right</span>
            </span>
          </button>
        </div>
      </section>

      <!-- Keamanan Section -->
      <section class="flex flex-col gap-gutter-xs">
        <h2 class="px-gutter-xs font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Keamanan</h2>
        <div class="bg-surface rounded-card border border-outline-variant shadow-sm divide-y divide-outline-variant/60 overflow-hidden" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <button type="button" class="min-h-touch-min w-full px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm text-left hover:bg-surface-container-low active:bg-surface-container transition-colors duration-state-change">
            <span class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-9 h-9 rounded-full bg-tertiary-container text-on-tertiary-container flex items-center justify-center shrink-0">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">key</span>
              </span>
              <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Ganti PIN</span>
            </span>
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">chevron_right</span>
          </button>

          <button type="button" class="min-h-touch-min w-full px-gutter-md py-gutter-sm flex items-center justify-between gap-gutter-sm text-left hover:bg-surface-container-low active:bg-surface-container transition-colors duration-state-change">
            <span class="flex items-center gap-gutter-sm min-w-0">
              <span class="w-9 h-9 rounded-full bg-tertiary-container text-on-tertiary-container flex items-center justify-center shrink-0">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">lock</span>
              </span>
              <span class="font-body text-body-lg text-on-surface" data-design-text-token="body-lg">Kunci Layar</span>
            </span>
            <span class="material-symbols-outlined text-title-lg text-on-surface-variant shrink-0" aria-hidden="true">chevron_right</span>
          </button>
        </div>
      </section>

      <!-- Destructive Action: Keluar -->
      <button type="button" class="min-h-touch-min w-full rounded-card bg-surface border border-outline-variant px-gutter-md py-gutter-sm shadow-sm flex items-center justify-center gap-gutter-sm text-error hover:bg-error-container/30 active:scale-95 transition-transform duration-state-change">
        <span class="material-symbols-outlined text-title-lg" aria-hidden="true">logout</span>
        <span class="font-label text-label-lg" data-design-text-token="label-lg">Keluar</span>
      </button>

    </main>

    <!-- Bottom Navigation (5 items, Akun active) -->
    <nav aria-label="Navigasi utama" class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs shadow-sm" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
      <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">point_of_sale</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">inventory_2</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">calculate</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">storefront</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kelola</span>
        </button>
        <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">account_circle</span>
          </span>
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Akun</span>
        </button>
      </div>
    </nav>

  </div>

  <script>
    (function () {
      let darkEnabled = false;
      const toggleBtn = document.getElementById('dark-mode-toggle');
      const track = document.getElementById('dark-track');
      const thumb = document.getElementById('dark-thumb');

      toggleBtn.addEventListener('click', () => {
        darkEnabled = !darkEnabled;
        toggleBtn.setAttribute('aria-checked', darkEnabled ? 'true' : 'false');
        if (darkEnabled) {
          track.classList.remove('bg-surface-container-high', 'border-outline-variant');
          track.classList.add('bg-primary', 'border-primary');
          thumb.classList.remove('bg-outline', 'translate-x-0');
          thumb.classList.add('bg-on-primary', 'translate-x-5');
        } else {
          track.classList.add('bg-surface-container-high', 'border-outline-variant');
          track.classList.remove('bg-primary', 'border-primary');
          thumb.classList.add('bg-outline', 'translate-x-0');
          thumb.classList.remove('bg-on-primary', 'translate-x-5');
        }
      });
    })();
  </script>


</body></html>
```

## 11-hpp_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>HPP — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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

    <!-- Top Header + Tabs -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-md pb-gutter-sm flex flex-col gap-gutter-sm border-b border-outline-variant/60">
      <div class="flex items-center justify-between gap-gutter-sm">
        <div class="flex flex-col">
          <h1 class="font-headline text-headline-sm text-on-surface" data-design-text-token="headline-sm">HPP</h1>
          <p class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Harga Pokok Penjualan</p>
        </div>
      </div>

      <!-- Tabs: Hitung HPP (active) & Bahan Baku -->
      <div role="tablist" aria-label="Menu HPP" class="grid grid-cols-2 gap-gutter-sm">
        <button id="tab-hitung-btn" role="tab" aria-selected="true" aria-controls="panel-hitung" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Hitung HPP</span>
        </button>
        <button id="tab-bahan-btn" role="tab" aria-selected="false" aria-controls="panel-bahan" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change">
          <span data-design-text-token="label-lg">Bahan Baku</span>
        </button>
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Panel 1: Hitung HPP -->
      <section id="panel-hitung" role="tabpanel" aria-labelledby="tab-hitung-btn" class="flex flex-col gap-gutter-md">

        <!-- Product & Batch Size Card -->
        <div class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm grid grid-cols-2 gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Pilih Produk</span>
            <select class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-sm font-body text-body-md text-on-surface focus:border-primary focus:ring-1 focus:ring-primary">
              <option selected>Roti Bakar</option>
              <option>Es Kopi Susu</option>
              <option>Mie Goreng</option>
            </select>
          </label>

          <label class="flex flex-col gap-gutter-xs">
            <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Jumlah Produksi</span>
            <input type="number" value="10" inputmode="numeric" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-md font-money text-money-md text-on-surface tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
          </label>
        </div>

        <!-- Bahan Baku Chips Card -->
        <div class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <div class="flex items-center justify-between gap-gutter-sm">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Bahan Baku</h2>
            <button type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center gap-gutter-xs">
              <span data-design-text-token="label-lg">+ Tambah Bahan</span>
            </button>
          </div>

          <div id="ingredient-chips" class="flex flex-wrap gap-gutter-xs">
            <span class="min-h-touch-min pl-gutter-md pr-gutter-xs rounded-full bg-surface-container-low border border-outline-variant inline-flex items-center gap-gutter-xs">
              <span class="font-label text-label-md text-on-surface tabular-nums" data-design-text-token="label-md">Tepung Terigu 500g Rp6.500</span>
              <button type="button" class="w-7 h-7 rounded-full hover:bg-surface-container-high inline-flex items-center justify-center text-on-surface-variant" aria-label="Hapus Tepung Terigu">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">close</span>
              </button>
            </span>

            <span class="min-h-touch-min pl-gutter-md pr-gutter-xs rounded-full bg-surface-container-low border border-outline-variant inline-flex items-center gap-gutter-xs">
              <span class="font-label text-label-md text-on-surface tabular-nums" data-design-text-token="label-md">Gula 100g Rp1.200</span>
              <button type="button" class="w-7 h-7 rounded-full hover:bg-surface-container-high inline-flex items-center justify-center text-on-surface-variant" aria-label="Hapus Gula">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">close</span>
              </button>
            </span>

            <span class="min-h-touch-min pl-gutter-md pr-gutter-xs rounded-full bg-surface-container-low border border-outline-variant inline-flex items-center gap-gutter-xs">
              <span class="font-label text-label-md text-on-surface tabular-nums" data-design-text-token="label-md">Cokelat 50g Rp2.000</span>
              <button type="button" class="w-7 h-7 rounded-full hover:bg-surface-container-high inline-flex items-center justify-center text-on-surface-variant" aria-label="Hapus Cokelat">
                <span class="material-symbols-outlined text-title-md" aria-hidden="true">close</span>
              </button>
            </span>
          </div>

          <!-- Tenaga Kerja & Overhead Rows -->
          <div class="pt-gutter-sm border-t border-outline-variant/60 flex flex-col gap-gutter-xs">
            <div class="flex items-center justify-between py-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Tenaga Kerja</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp5.000</span>
            </div>
            <div class="flex items-center justify-between py-gutter-xs">
              <span class="font-body text-body-md text-on-surface-variant" data-design-text-token="body-md">Overhead</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp2.000</span>
            </div>
          </div>
        </div>

        <!-- Result Card with Donut Chart & Bar Chart -->
        <div class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-md" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <div class="flex items-baseline justify-between gap-gutter-sm">
            <div class="flex flex-col">
              <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP per Porsi:</span>
              <span class="font-total text-total-md text-primary tabular-nums" data-design-text-token="total-md">Rp12.500</span>
            </div>
            <div class="flex flex-col text-right">
              <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP Total:</span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">Rp125.000</span>
            </div>
          </div>

          <!-- Donut Chart: Bahan 62% • Tenaga 25% • Overhead 13% -->
          <div class="flex items-center gap-gutter-md pt-gutter-sm border-t border-outline-variant/60">
            <svg viewBox="0 0 36 36" class="w-20 h-20 shrink-0 -rotate-90" role="img" aria-label="Komposisi HPP: Bahan 62%, Tenaga 25%, Overhead 13%">
              <circle cx="18" cy="18" r="14" fill="none" stroke="#EBEFEA" stroke-width="5"></circle>
              <!-- Bahan 62% -->
              <circle cx="18" cy="18" r="14" fill="none" stroke="#1B6C4A" stroke-width="5" stroke-dasharray="54.5 88" stroke-dashoffset="0"></circle>
              <!-- Tenaga 25% -->
              <circle cx="18" cy="18" r="14" fill="none" stroke="#3A6473" stroke-width="5" stroke-dasharray="22 88" stroke-dashoffset="-54.5"></circle>
              <!-- Overhead 13% -->
              <circle cx="18" cy="18" r="14" fill="none" stroke="#8A5100" stroke-width="5" stroke-dasharray="11.5 88" stroke-dashoffset="-76.5"></circle>
            </svg>
            <div class="flex flex-col gap-gutter-xs">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Komposisi Biaya</span>
              <p class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">Bahan 62% • Tenaga 25% • Overhead 13%</p>
            </div>
          </div>

          <!-- Bar Chart: Harga Jual vs HPP -->
          <div class="flex flex-col gap-gutter-xs pt-gutter-sm border-t border-outline-variant/60">
            <div class="flex items-center justify-between">
              <span class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Harga Jual vs HPP</span>
              <span class="px-gutter-sm py-0.5 rounded-full bg-primary-container text-on-primary-container font-label text-label-md tabular-nums" data-design-text-token="label-md">Margin 50%</span>
            </div>

            <div class="flex flex-col gap-gutter-xs pt-gutter-xs">
              <div class="flex items-center justify-between">
                <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Harga Jual</span>
                <span class="font-money text-money-md text-primary tabular-nums" data-design-text-token="money-md">Rp25.000</span>
              </div>
              <div class="w-full h-3 rounded-full bg-surface-container overflow-hidden">
                <div class="h-full w-full rounded-full bg-primary"></div>
              </div>

              <div class="flex items-center justify-between pt-gutter-xs">
                <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
                <span class="font-money text-money-md text-tertiary tabular-nums" data-design-text-token="money-md">Rp12.500</span>
              </div>
              <div class="w-full h-3 rounded-full bg-surface-container overflow-hidden">
                <div class="h-full w-1/2 rounded-full bg-tertiary"></div>
              </div>
            </div>
          </div>
        </div>

      </section>

      <!-- Panel 2: Bahan Baku -->
      <section id="panel-bahan" role="tabpanel" aria-labelledby="tab-bahan-btn" class="hidden flex flex-col gap-gutter-sm">
        <article class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex items-center justify-between gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <div class="flex flex-col">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Tepung Terigu — Stok 2kg</h2>
            <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">Rp13.000 / kg</span>
          </div>
          <div class="flex items-center gap-gutter-xs shrink-0">
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full text-tertiary font-label text-label-md">
              <span data-design-text-token="label-md">Edit</span>
            </button>
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full text-error font-label text-label-md">
              <span data-design-text-token="label-md">Hapus</span>
            </button>
          </div>
        </article>

        <article class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex items-center justify-between gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <div class="flex flex-col">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Gula — Stok 1kg</h2>
            <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">Rp12.000 / kg</span>
          </div>
          <div class="flex items-center gap-gutter-xs shrink-0">
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full text-tertiary font-label text-label-md">
              <span data-design-text-token="label-md">Edit</span>
            </button>
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full text-error font-label text-label-md">
              <span data-design-text-token="label-md">Hapus</span>
            </button>
          </div>
        </article>

        <article class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex items-center justify-between gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <div class="flex flex-col">
            <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Cokelat — Stok 500g</h2>
            <span class="font-label text-label-md text-on-surface-variant tabular-nums" data-design-text-token="label-md">Rp40.000 / kg</span>
          </div>
          <div class="flex items-center gap-gutter-xs shrink-0">
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full text-tertiary font-label text-label-md">
              <span data-design-text-token="label-md">Edit</span>
            </button>
            <button type="button" class="min-h-touch-min px-gutter-sm rounded-full text-error font-label text-label-md">
              <span data-design-text-token="label-md">Hapus</span>
            </button>
          </div>
        </article>

        <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center shadow-sm mt-gutter-sm" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span data-design-text-token="label-lg">+ Tambah Bahan</span>
        </button>
      </section>

    </main>

    <!-- Bottom Navigation (5 items, HPP active) -->
    <nav aria-label="Navigasi utama" class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs shadow-sm" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
      <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">point_of_sale</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">inventory_2</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk</span>
        </button>
        <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">calculate</span>
          </span>
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">HPP</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">storefront</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kelola</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">account_circle</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Akun</span>
        </button>
      </div>
    </nav>

  </div>

  <script>
    (function () {
      const tabHitung = document.getElementById('tab-hitung-btn');
      const tabBahan = document.getElementById('tab-bahan-btn');
      const panelHitung = document.getElementById('panel-hitung');
      const panelBahan = document.getElementById('panel-bahan');

      function selectTab(isHitung) {
        tabHitung.setAttribute('aria-selected', isHitung ? 'true' : 'false');
        tabBahan.setAttribute('aria-selected', isHitung ? 'false' : 'true');

        tabHitung.className = isHitung
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';

        tabBahan.className = !isHitung
          ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change'
          : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center transition-colors duration-state-change';

        panelHitung.classList.toggle('hidden', !isHitung);
        panelBahan.classList.toggle('hidden', isHitung);
      }

      tabHitung.addEventListener('click', () => selectTab(true));
      tabBahan.addEventListener('click', () => selectTab(false));

      document.querySelectorAll('#ingredient-chips button').forEach(btn => {
        btn.addEventListener('click', () => {
          const chip = btn.parentElement;
          if (chip) chip.remove();
        });
      });
    })();
  </script>


</body></html>
```

## 12-laporan_pos_pintar

```html
<!DOCTYPE html><html lang="id"><head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Laporan — POS Pintar</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">/** @type {import('tailwindcss').Config} */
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
    .no-scrollbar::-webkit-scrollbar { display: none; }
    .no-scrollbar { -ms-overflow-style: none; scrollbar-width: none; }
  </style>
</head>
<body class="bg-background text-on-surface font-body antialiased">
  <div class="min-h-[884px] max-w-md mx-auto bg-background flex flex-col relative pb-28" data-stitch-vh="min-h-[884px]===min-h-screen">

    <!-- Top App Bar + Date Range Picker -->
    <header class="sticky top-0 z-20 bg-background px-page-margin pt-gutter-sm pb-gutter-sm flex flex-col gap-gutter-sm border-b border-outline-variant/60">
      <div class="flex items-center gap-gutter-sm">
        <button type="button" class="min-w-touch-min min-h-touch-min -ml-gutter-sm rounded-full text-on-surface hover:bg-surface-container-low inline-flex items-center justify-center active:scale-95 transition-transform duration-state-change" data-component-id="button-icon" data-component-type="button" data-component-variant="icon" aria-label="Kembali ke Kelola">
          <span class="material-symbols-outlined text-title-lg" aria-hidden="true">arrow_back</span>
        </button>
        <h1 class="font-title text-title-lg text-on-surface" data-design-text-token="title-lg">Laporan</h1>
      </div>

      <!-- Date Range Chips -->
      <div id="range-chips" role="tablist" aria-label="Rentang tanggal laporan" class="flex items-center gap-gutter-sm overflow-x-auto no-scrollbar py-gutter-xs">
        <button role="tab" data-range="today" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Hari Ini</span>
        </button>
        <button role="tab" data-range="7d" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">7 Hari Terakhir</span>
        </button>
        <button role="tab" data-range="month" aria-selected="true" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Bulan Ini</span>
        </button>
        <button role="tab" data-range="custom" aria-selected="false" type="button" class="min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0">
          <span data-design-text-token="label-lg">Kustom</span>
        </button>
      </div>

      <!-- Custom Date Fields (Dari & Sampai) -->
      <div id="custom-date-fields" class="hidden grid grid-cols-2 gap-gutter-sm pt-gutter-xs">
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Dari</span>
          <input type="date" value="2026-12-01" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-sm font-body text-body-md text-on-surface tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        </label>
        <label class="flex flex-col gap-gutter-xs">
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Sampai</span>
          <input type="date" value="2026-12-11" class="min-h-touch-min w-full rounded bg-surface border border-outline-variant px-gutter-sm font-body text-body-md text-on-surface tabular-nums focus:border-primary focus:ring-1 focus:ring-primary">
        </label>
      </div>
    </header>

    <!-- Main Content -->
    <main class="flex-1 px-page-margin pt-gutter-md flex flex-col gap-gutter-md">

      <!-- Hero Summary Card: Total Penjualan -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-xs" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Total Penjualan</span>
        <p class="font-total text-total-lg text-primary tabular-nums" data-design-text-token="total-lg">Rp12.450.000</p>
      </section>

      <!-- 2-Column Metrics -->
      <section class="grid grid-cols-2 gap-gutter-sm items-stretch">
        <article class="h-full bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col justify-between gap-gutter-xs" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Jumlah Transaksi</span>
          <p class="font-headline text-headline-sm text-on-surface tabular-nums" data-design-text-token="headline-sm">328</p>
        </article>

        <article class="h-full bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col justify-between gap-gutter-xs" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Rata-rata per Transaksi</span>
          <p class="font-headline text-headline-sm text-on-surface tabular-nums" data-design-text-token="headline-sm">Rp38.000</p>
        </article>
      </section>

      <!-- Top Product Card -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex items-center justify-between gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center gap-gutter-sm min-w-0">
          <span class="w-10 h-10 rounded-full bg-secondary-container text-on-secondary-container flex items-center justify-center shrink-0">
            <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">star</span>
          </span>
          <div class="flex flex-col min-w-0">
            <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk Terlaris</span>
            <p class="font-title text-title-md text-on-surface truncate" data-design-text-token="title-md">Roti Bakar (120 terjual)</p>
          </div>
        </div>
      </section>

      <!-- Line Chart: Penjualan Harian -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <div class="flex items-center justify-between">
          <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Penjualan Harian</h2>
          <span class="font-label text-label-md text-primary" data-design-text-token="label-md">7 hari terakhir</span>
        </div>

        <svg viewBox="0 0 320 110" class="w-full h-28" role="img" aria-label="Grafik garis Penjualan Harian">
          <line x1="12" y1="20" x2="308" y2="20" stroke="#EBEFEA" stroke-width="1"></line>
          <line x1="12" y1="55" x2="308" y2="55" stroke="#EBEFEA" stroke-width="1"></line>
          <line x1="12" y1="90" x2="308" y2="90" stroke="#DBE5DC" stroke-width="1"></line>
          <polygon points="16,78 64,62 112,68 160,42 208,48 256,24 304,30 304,90 16,90" fill="#A6F2C6" fill-opacity="0.45"></polygon>
          <polyline fill="none" stroke="#1B6C4A" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" points="16,78 64,62 112,68 160,42 208,48 256,24 304,30"></polyline>
          <circle cx="16" cy="78" r="3.5" fill="#1B6C4A"></circle>
          <circle cx="64" cy="62" r="3.5" fill="#1B6C4A"></circle>
          <circle cx="112" cy="68" r="3.5" fill="#1B6C4A"></circle>
          <circle cx="160" cy="42" r="3.5" fill="#1B6C4A"></circle>
          <circle cx="208" cy="48" r="3.5" fill="#1B6C4A"></circle>
          <circle cx="256" cy="24" r="3.5" fill="#1B6C4A"></circle>
          <circle cx="304" cy="30" r="3.5" fill="#1B6C4A"></circle>
        </svg>

        <div class="grid grid-cols-7 text-center font-label text-label-md text-on-surface-variant">
          <span data-design-text-token="label-md">Sen</span>
          <span data-design-text-token="label-md">Sel</span>
          <span data-design-text-token="label-md">Rab</span>
          <span data-design-text-token="label-md">Kam</span>
          <span data-design-text-token="label-md">Jum</span>
          <span data-design-text-token="label-md">Sab</span>
          <span data-design-text-token="label-md">Min</span>
        </div>
      </section>

      <!-- Donut Chart: Penjualan per Kategori -->
      <section class="bg-surface rounded-card border border-outline-variant p-gutter-md shadow-sm flex flex-col gap-gutter-sm" data-component-id="card-elevated" data-component-type="card" data-component-variant="elevated">
        <h2 class="font-title text-title-md text-on-surface" data-design-text-token="title-md">Penjualan per Kategori</h2>

        <div class="flex items-center gap-gutter-md">
          <svg viewBox="0 0 36 36" class="w-24 h-24 shrink-0 -rotate-90" role="img" aria-label="Penjualan per Kategori: Makanan 45%, Minuman 30%, Jasa 25%">
            <circle cx="18" cy="18" r="14" fill="none" stroke="#EBEFEA" stroke-width="5"></circle>
            <!-- Makanan 45% (39.6 of 88) -->
            <circle cx="18" cy="18" r="14" fill="none" stroke="#1B6C4A" stroke-width="5" stroke-dasharray="39.6 88" stroke-dashoffset="0"></circle>
            <!-- Minuman 30% (26.4 of 88) -->
            <circle cx="18" cy="18" r="14" fill="none" stroke="#3A6473" stroke-width="5" stroke-dasharray="26.4 88" stroke-dashoffset="-39.6"></circle>
            <!-- Jasa 25% (22.0 of 88) -->
            <circle cx="18" cy="18" r="14" fill="none" stroke="#8A5100" stroke-width="5" stroke-dasharray="22.0 88" stroke-dashoffset="-66.0"></circle>
          </svg>

          <div class="flex-1 flex flex-col gap-gutter-xs">
            <div class="flex items-center justify-between">
              <span class="inline-flex items-center gap-gutter-xs font-body text-body-md text-on-surface">
                <span class="w-2.5 h-2.5 rounded-full bg-primary" aria-hidden="true"></span>
                <span data-design-text-token="body-md">Makanan</span>
              </span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">45%</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="inline-flex items-center gap-gutter-xs font-body text-body-md text-on-surface">
                <span class="w-2.5 h-2.5 rounded-full bg-tertiary" aria-hidden="true"></span>
                <span data-design-text-token="body-md">Minuman</span>
              </span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">30%</span>
            </div>
            <div class="flex items-center justify-between">
              <span class="inline-flex items-center gap-gutter-xs font-body text-body-md text-on-surface">
                <span class="w-2.5 h-2.5 rounded-full bg-secondary" aria-hidden="true"></span>
                <span data-design-text-token="body-md">Jasa</span>
              </span>
              <span class="font-money text-money-md text-on-surface tabular-nums" data-design-text-token="money-md">25%</span>
            </div>
          </div>
        </div>
      </section>

      <!-- Export & Share Actions -->
      <section class="flex flex-col gap-gutter-sm">
        <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary text-on-primary font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm shadow-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-primary" data-component-type="button" data-component-variant="primary">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">picture_as_pdf</span>
          <span data-design-text-token="label-lg">Unduh Laporan (PDF)</span>
        </button>

        <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-primary-container text-on-primary-container font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm hover:opacity-95 active:scale-95 transition-transform duration-state-change" data-component-id="button-with-icon" data-component-type="button" data-component-variant="with-icon">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">share</span>
          <span data-design-text-token="label-lg">Bagikan (WhatsApp)</span>
        </button>

        <button type="button" class="w-full min-h-touch-min px-gutter-lg rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg inline-flex items-center justify-center gap-gutter-sm hover:bg-surface-container-low active:scale-95 transition-transform duration-state-change">
          <span class="material-symbols-outlined text-title-md" aria-hidden="true">table_view</span>
          <span data-design-text-token="label-lg">Ekspor CSV (tidak terenkripsi)</span>
        </button>

        <aside role="alert" class="rounded-card bg-secondary-container border border-secondary/30 p-gutter-sm flex items-start gap-gutter-sm">
          <span class="material-symbols-outlined text-title-lg text-secondary shrink-0" aria-hidden="true">warning</span>
          <p class="font-body text-body-md text-on-secondary-container" data-design-text-token="body-md">
            File CSV tidak terenkripsi — jangan dibagikan ke orang lain.
          </p>
        </aside>
      </section>

    </main>

    <!-- Bottom Navigation (5 items, Kelola active) -->
    <nav aria-label="Navigasi utama" class="fixed bottom-0 left-0 right-0 z-30 max-w-md mx-auto bg-surface border-t border-outline-variant px-gutter-sm py-gutter-xs shadow-sm" data-component-id="tabs-with-icon" data-component-type="tabs" data-component-variant="with-icon">
      <div role="tablist" class="grid grid-cols-5 gap-gutter-xs">
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">point_of_sale</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Kasir</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">inventory_2</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Produk</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">calculate</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">HPP</span>
        </button>
        <button role="tab" aria-selected="true" tabindex="0" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full bg-primary-container text-on-primary-container flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" style="font-variation-settings: &#39;FILL&#39; 1;" aria-hidden="true">storefront</span>
          </span>
          <span class="font-label text-label-md text-on-surface" data-design-text-token="label-md">Kelola</span>
        </button>
        <button role="tab" aria-selected="false" tabindex="-1" class="min-h-touch-min flex flex-col items-center justify-center gap-gutter-xs py-gutter-xs">
          <span class="px-gutter-md py-gutter-xs rounded-full text-on-surface-variant flex items-center justify-center">
            <span class="material-symbols-outlined text-title-lg" aria-hidden="true">account_circle</span>
          </span>
          <span class="font-label text-label-md text-on-surface-variant" data-design-text-token="label-md">Akun</span>
        </button>
      </div>
    </nav>

  </div>

  <script>
    (function () {
      const customFields = document.getElementById('custom-date-fields');
      document.querySelectorAll('#range-chips button[data-range]').forEach(btn => {
        btn.addEventListener('click', () => {
          const range = btn.getAttribute('data-range');
          document.querySelectorAll('#range-chips button[data-range]').forEach(b => {
            const active = b === btn;
            b.setAttribute('aria-selected', active ? 'true' : 'false');
            b.className = active
              ? 'min-h-touch-min px-gutter-md rounded-full bg-primary-container text-on-primary-container font-label text-label-lg shrink-0'
              : 'min-h-touch-min px-gutter-md rounded-full bg-surface border border-outline-variant text-on-surface font-label text-label-lg shrink-0';
          });
          customFields.classList.toggle('hidden', range !== 'custom');
        });
      });
    })();
  </script>


</body></html>
```
