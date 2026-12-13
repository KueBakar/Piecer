---
name: antigravity-motion-reel
description: >-
  Skill interaktif end-to-end untuk membuat video motion graphics vertikal 9:16
  (1080x1920, 30fps) maupun landscape 16:9 ala Apple / Linear / PromptMotion
  menggunakan Google Antigravity (Gemini Argon & Gemini Neon), Remotion 4,
  ElevenLabs, dan Python SFX Auto-Sync 0.000s tanpa perlu Claude Pro. Begitu
  diaktifkan, agent WAJIB menanyakan tema, gaya visual, voiceover, audio, aset,
  dan CTA terlebih dahulu sebelum menulis kode, lalu mengeksekusi produksi
  lengkap hingga QA visual 12 frame, render final MP4, cover, dan caption.
---

# Antigravity AI Motion Reel Studio Skill (`SKILL.md`)

Instruksi agent lengkap untuk membangun video motion graphics berstandar studio dari nol sampai render final MP4, cover, dan caption menggunakan **Google Antigravity (Gemini Argon & Gemini Neon)** + **Remotion 4** + **Python SFX Auto-Sync**.

---

## FASE 0 (WAJIB): Wawancara Interaktif Otomatis Sebelum Menulis Kode

**ATURAN KERAS UNTUK AI AGENT**:
Setiap kali pengguna mengaktifkan skill ini (misalnya berkata *"bikin video motion"*, *"mulai project baru"*, atau hanya menyebut topik singkat), **JANGAN langsung membuat kode atau naskah**. Tanyakan dulu 6 hal di bawah ini dalam 1 pesan singkat yang rapi agar hasilnya 100% sesuai keinginan pengguna:

1. **Topik & Alur Cerita**: Mau bahas topik apa, pesan utama apa yang ingin disampaikan, dan apakah ada sudut pandang khusus (misal: tutorial tools, perbandingan produk, storytelling pengalaman, atau promo produk digital)?
2. **Tema Visual & Warna Stage**:
   - **Opsi A — Warm Editorial Studio** (`#F2EFE9` + drafting grid + softbox glow adaptif — ala PromptMotion / Apple)
   - **Opsi B — Clean White Studio** (`#F8FAFC` / `#FFFFFF` minimalis tajam — ala Linear)
   - **Opsi C — Obsidian Dark Tech** (`#090A0F` gelap kontras tinggi — ala Keynote / Vercel)
3. **Format & Target Durasi**:
   - Vertikal **9:16** (`1080x1920`, Reels / TikTok / Shorts) atau Landscape **16:9** (`1920x1080`, YouTube)?
   - Target durasi: pendek (`30–45 detik`), sedang (`60–75 detik`), atau storytelling (`80–100 detik`)?
4. **Pengisi Suara (Voiceover)**:
   - Pakai **ElevenLabs** (agent buatkan naskah energi tinggi + setting slider optimal, lalu menunggu user kirim file `.mp3`)?
   - Pakai **rekaman suara sendiri**?
   - Atau **tanpa voiceover** (full kinetic typography + SFX)?
5. **Preferensi Audio & Subtitle**:
   - **VO + SFX bersih tanpa BGM** (rekomendasi terbaik agar bebas pasang audio trending di IG/TikTok) atau ditambah BGM lembut?
   - Subtitle **1 baris wajib dengan highlight warna kata kunci** (default rekomendasi) atau tanpa subtitle?
6. **Aset Nyata, Branding & CTA**:
   - Aplikasi / logo resmi apa saja yang wajib tampil?
   - Apakah ada screenshot, screen recording, atau video referensi yang mau dimasukkan?
   - Nama akun/watermark (`@username`), CTA penutup (misal *"Komen AI di bawah!"* / *"Klik link di bio"*), dan apakah perlu sekalian dibuatkan **Cover + Caption IG/TikTok/YouTube**?

Setelah pengguna menjawab, rangkum rencana babak (Act 1 sampai penutup) secara singkat, minta konfirmasi, lalu jalankan Fase 1 sampai Fase 7 secara berurutan.

---

## FASE 1: Setup Proyek Remotion & Strategi 2 Model (Hemat Kuota Harian)

### A. Jika Pengguna Belum Punya Proyek Remotion
Bantu inisialisasi proyek Remotion 4 bersih secara otomatis:
```bash
npx create-video@latest motion-studio --blank
cd motion-studio
npm install
```
Pastikan folder aset berikut tersedia:
- `public/logos/` — logo resmi SVG/PNG full-color
- `public/fonts/fonts.css` — `Plus Jakarta Sans`, `Instrument Serif`, `JetBrains Mono`
- `public/studio_audio/` — koleksi SFX whoosh, click, pop, keyboard typing
- `public/clips/` — urutan gambar 30fps jika menyisipkan cuplikan video nyata

### B. Pembagian Tugas Model di Google Antigravity
Agar tidak boros limit harian:
- **Gemini Argon**: menyusun naskah, membuat kerangka `<Sequence>`, membangun layout awal komponen UI, dan revisi teks/warna cepat.
- **Gemini Neon**: menyelaraskan koordinat piksel kursor mouse, matematika focal zoom, menulis script audio Python peak-aligned, dan audit QA visual final.

---

## FASE 2: Naskah Voiceover & Analisis Jeda Otomatis

### A. Aturan Naskah Voiceover Energi Tinggi (ElevenLabs / Rekam Sendiri)
- **Dilarang memakai elipsis (`...`)** di naskah ElevenLabs karena membuat intonasi melambat dan terdengar mengantuk.
- Gunakan kalimat pendek, tanda seru (`!`), tanda tanya retoris (`?!`), dan em-dash (`—`).
- Struktur 8–10 babak:
  1. **Hook 3 detik pertama** (masalah nyata / visual viral yang bikin berhenti scroll).
  2. **Konflik / Benchmark** (kenapa cara lama ribet atau mahal).
  3. **Solusi / Plot Twist** (tampilkan aplikasi/workflow nyata).
  4. **Proses / Bukti Nyata** (3–4 micro-scene cepat, jangan tahan 1 layar statis lebih dari 5 detik).
  5. **Perbandingan / Hasil Akhir** (bukti real output).
  6. **Pesan Inti + CTA Jelas** (komen kata kunci / link bio).
- Rekomendasi slider ElevenLabs:
  - **Speed**: `1.08` – `1.12`
  - **Stability**: `35%` – `40%`
  - **Style Exaggeration**: `35%` – `45%`

### B. Deteksi Jeda Suara (Sinkronisasi Frame `30fps`)
Setelah pengguna mengunggah file `.mp3`, ubah ke WAV `48000 Hz` mono lalu deteksi semua jeda bicara (`RMS < 0.015`, durasi `> 0.22s`) untuk menentukan frame cut eksak:

```python
import wave, numpy as np

with wave.open("vo.wav", "rb") as w:
    sr = w.getframerate()
    data = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(np.float32) / 32768.0

win = int(0.05 * sr)
rms = np.array([np.sqrt(np.mean(data[i:i+win]**2)) for i in range(0, len(data)-win, win)])
silent = rms < 0.015
# Catat titik tengah setiap jeda -> exact_cut_frame = int(round(mid_sec * 30))
```

---

## FASE 3: Standar Visual Anti AI Slop (Non-Negotiable)

Agent WAJIB menerapkan 5 hukum desain berikut:

1. **Persistent Full-Bleed Studio Backdrop (Dipisah dari Kamera)**:
   - Render latar studio dalam komponen terpisah (`PersistentStudioBackdrop`) dengan ukuran diperlebar (`inset: -220px`) dan gerak **parallax `0.25x`–`0.32x`** terhadap kamera.
   - Lapisan wajib: ambient radial glow adaptif per babak + dual architectural grid (`48px` + `192px`) + dot-matrix `96px` + diagonal softbox light wash + optical rings + edge ruler ticks + soft vignette.
   - Dengan memisah backdrop dari layer kamera, zoom `0.95x` hingga `1.32x` maupun transisi whip tidak pernah memunculkan pinggiran kosong.

2. **Nol Elemen Mengambang & Nol Emoji UI**:
   - **DILARANG** memakai `Math.sin()` untuk membuat kartu/ikon melayang naik-turun.
   - **DILARANG** memiringkan kartu (`rotate(-4deg)`) seperti stiker acak.
   - **DILARANG** menaruh emoji (`🔥`, `⚡`, `⚠️`, `✅`) di dalam UI atau badge.
   - Gunakan pegas teredam solid: `const APPLE_SPRING = { damping: 22, stiffness: 170, mass: 0.95 };`.

3. **Real Software UI (Bukan Kartu Template AI)**:
   - Setiap aplikasi/website yang dibahas harus dibuat menyerupai tampilan asli:
     - **Browser**: jendela Chrome macOS (`#FF5F56`, `#FFBD2E`, `#27C93F`), address bar dengan ikon Chrome, tab asli, dan tata letak halaman nyata.
     - **IDE**: Activity Bar kiri, Explorer tree, tab editor TSX ber-syntax highlight, panel Agent, dropdown pemilih model, dan status bar `#007ACC`.
     - **Audio / Video Editor**: window Premiere Pro / NLE lengkap dengan timecode aktif, tombol track `M`/`S`, klip bernama file nyata, waveform transien deterministik (bukan sinus seragam), playhead berjalan, dan Master VU meter.
     - **Sosial Media**: comment bottom sheet asli + input bar berkedip + tombol kirim `↑` + push notification banner iOS asli di atas.

4. **Ikon Resmi Full-Color Only**:
   - Gunakan SVG/PNG full-color resmi (Instagram gradient, TikTok 3D cyan-magenta-putih, YouTube merah-putih, Premiere Pro `Pr`, Remotion, VS Code, Chrome, Figma, Gemini, Claude, Antigravity 4-warna) — jangan pakai ikon outline hitam polos untuk aplikasi populer.

5. **Subtitle 1 Baris Wajib + Highlight Kata Kunci**:
   - Bagi transkrip menjadi klausa pendek (**maksimal 38–40 karakter per baris**).
   - Wajib pakai `whiteSpace: "nowrap"`, `fontSize: 28`, pill gelap `rgba(20, 20, 19, 0.93)`, posisi `bottom: 122px`, dan beri warna kontras pada 1 kata kunci penting.
   - Letakkan komponen subtitle **di luar wrapper zoom kamera** agar tidak ikut terpotong saat zoom.

---

## FASE 4: Transisi Nol-Tumpuk, Focal Zoom Tegas, & Kursor Sinkron

### A. Timeline Contiguous Nol-Overlap (`ActWhipLayer`)
Jangan pernah menumpuk `<Sequence>` ketika menggunakan backdrop transparan agar dua babak tidak bertabrakan di layar. Setiap babak selesai tepat di frame babak berikutnya dimulai:

```tsx
const S = {
  a1: { from: 0,   dur: 264 }, // 0..264
  a2: { from: 264, dur: 170 }, // 264..434
  a3: { from: 434, dur: 296 }, // 434..730
};

const easeOutExpo = (t: number) => {
  const c = Math.max(0, Math.min(1, t));
  return c === 1 ? 1 : 1 - Math.pow(2, -10 * c);
};
const easeInExpo = (t: number) => {
  const c = Math.max(0, Math.min(1, t));
  return c === 0 ? 0 : Math.pow(2, 10 * c - 10);
};

const ActWhipLayer: React.FC<{
  dur: number;
  enter?: "whip-left" | "whip-up" | "zoom-punch" | "none";
  exit?: "whip-left" | "whip-up" | "zoom-punch" | "none";
  children: React.ReactNode;
}> = ({ dur, enter = "whip-left", exit = "whip-left", children }) => {
  const f = useCurrentFrame();
  const inFrames = 10;
  const outFrames = 7;

  let tx = 0, ty = 0, sc = 1, blurPx = 0;

  if (enter !== "none" && f < inFrames) {
    const rem = 1 - easeOutExpo(f / inFrames);
    if (enter === "whip-left")  tx += rem * 920;
    if (enter === "whip-up")    ty += rem * 960;
    if (enter === "zoom-punch") sc *= 0.84 + (1 - rem) * 0.16;
    blurPx = Math.max(blurPx, rem * 11);
  }
  if (exit !== "none" && f > dur - outFrames) {
    const outE = easeInExpo((f - (dur - outFrames)) / outFrames);
    if (exit === "whip-left")  tx -= outE * 980;
    if (exit === "whip-up")    ty -= outE * 980;
    if (exit === "zoom-punch") sc *= 1 + outE * 0.22;
    blurPx = Math.max(blurPx, outE * 12);
  }

  const opIn = enter === "none" ? 1 : Math.min(1, f / 3);
  const opOut = exit === "none" ? 1 : Math.min(1, (dur - f) / 2.5);

  return (
    <AbsoluteFill
      style={{
        opacity: Math.min(opIn, opOut),
        transform: `translate3d(${tx.toFixed(1)}px, ${ty.toFixed(1)}px, 0) scale(${sc.toFixed(4)})`,
        filter: blurPx > 0.4 ? `blur(${blurPx.toFixed(1)}px)` : undefined,
      }}
    >
      {children}
    </AbsoluteFill>
  );
};
```

### B. Focal Zoom Tegas & Rumus Anti-Clipping
Hindari zoom lemah `1.03x`–`1.05x` yang nyaris tidak terlihat. Gunakan `easeInOutQuart` cepat selama `18–26 frame`:
- **Kartu lebar penuh (`960px`)**: zoom aman tanpa memotong sisi kartu adalah **`1.11x`** (`960 × 1.11 = 1065px < 1080px`).
- **Macro zoom dramatis (`1.22x`–`1.32x`)**: pusatkan pada modul yang lebih ramping (misal dropdown `maxWidth: 820px` -> `820 × 1.22 = 1000px`), atau geser `x` agar kolom yang tidak fokus keluar penuh dari frame.

### C. Kursor Mouse Sinkron Piksel + Click Ripple
- Pastikan ujung panah SVG tepat pada `(x, y)` (`left: x - 6, top: y - 3`).
- Kursor harus **sampai dulu** di pusat tombol sebelum frame klik `T`.
- Pada tepat frame `T`: kursor menekan (`scale: 1 → 0.88 → 1`), `ClickRipple` memancar di `(x, y)`, status tombol berubah, dan SFX klik dipicu di frame global `T`.

---

## FASE 5: Pipeline Audio Auto-Sync SFX `0.000s` (Python)

Agar video terasa hidup dan tidak membosankan (target ~120–160 event bersih untuk durasi 85 detik):
1. **Air Whoosh Low-Passed** (11-sample Hanning) di setiap cut transisi + micro-swoosh di dorongan zoom besar.
2. **Icon Pop Cascade** (pitch naik bertahap `0.98x → 1.04x → 1.10x` + stereo panning kiri-kanan) di setiap deretan ikon/thumbnail yang muncul satu per satu.
3. **Keyboard Typing Bursts** (4–6 potongan ketukan keyboard asli `42ms`) di setiap animasi mengetik terminal/komentar + klik `Enter`.
4. **Crisp Click & Velvety Glass Chime** di setiap klik kursor, konfirmasi, dan notifikasi DM.
5. **Dilarang**: SFX harp, gitar listrik, ledakan, atau suara tebasan tajam.

```python
import numpy as np

SR = 48000
FPS = 30.0

def pitch_shift(clip, ratio):
    n_out = max(64, int(len(clip) / ratio))
    idx = np.linspace(0, len(clip) - 1, n_out)
    i0 = np.floor(idx).astype(int)
    i1 = np.minimum(i0 + 1, len(clip) - 1)
    frac = (idx - i0)[:, None]
    out = clip[i0] * (1.0 - frac) + clip[i1] * frac
    return out.astype(np.float32), int(np.argmax(np.mean(np.abs(out), axis=1)))

def place(buf, frame_num, clip, peak_idx, gain=0.78, pan=0.0):
    target = int((frame_num / FPS) * SR)
    start = target - peak_idx
    c0, i0 = max(0, -start), max(0, start)
    L = min(len(clip) - c0, len(buf) - i0)
    if L <= 0:
        return
    seg = clip[c0:c0 + L].copy() * gain
    seg[:, 0] *= np.sqrt(0.5 * (1.0 - pan)) * 1.414
    seg[:, 1] *= np.sqrt(0.5 * (1.0 + pan)) * 1.414
    buf[i0:i0 + L] += seg

def place_icon_cascade(buf, frames, pop_clip, base_pitch=0.98, step=0.06, gain=0.82):
    n = len(frames)
    for idx, fr in enumerate(frames):
        pc, pp = pitch_shift(pop_clip, base_pitch + idx * step)
        pan = ((idx / max(1, n - 1)) - 0.5) * 0.36 if n > 1 else 0.0
        place(buf, fr, pc, pp, gain=gain, pan=pan)

def place_typing_burst(buf, start_f, count, keys, step=3.8, gain=0.80):
    for i in range(count):
        k_clip, _ = keys[i % len(keys)]
        kc, kp = pitch_shift(k_clip, 0.96 + ((i * 7) % 5) * 0.025)
        place(buf, start_f + i * step + (i % 3) * 0.35, kc, kp, gain=gain)
```

Target mastering final (`48kHz stereo`, tanpa BGM): soft-knee `np.tanh(mix * 1.04) * 0.94` dengan **RMS `-15.5 dBFS`** dan **Peak `-1.7 dBFS`**.

---

## FASE 6: Optimasi Klip 30fps, QA Visual 12 Frame, & Render Final

### A. Anti-Crash Video Referensi di Remotion
Jika memasukkan cuplikan MP4 ke dalam Remotion, ekstrak dulu menjadi urutan JPG `30fps` memakai FFmpeg lalu render dengan `<Img>` (jauh lebih cepat dan bebas error `<OffthreadVideo>`):
```bash
ffmpeg -i clip.mp4 -vf "fps=30,scale=540:-2" -q:v 3 public/seq_clip/f_%03d.jpg
```

### B. Script QA Visual 12 Frame Single-Bundle (`render_qa.mjs`)
WAJIB render dan inspeksi 12 frame kunci (semua frame klik mouse, 2 frame sebelum/sesudah cut transisi, dan semua puncak zoom) sebelum render penuh:

```js
import path from "path";
import { createRequire } from "module";

const require = createRequire(path.resolve("package.json"));
const { bundle } = require("@remotion/bundler");
const { selectComposition, renderStill } = require("@remotion/renderer");

const QA_FRAMES = [48, 352, 614, 642, 684, 1105, 1174, 1330, 1450, 1600, 2236, 2280];
const serveUrl = await bundle({ entryPoint: path.resolve("src/index.tsx"), publicDir: path.resolve("public") });
const comp = await selectComposition({ serveUrl, id: "MainComp" });

for (const fr of QA_FRAMES) {
  await renderStill({ composition: comp, serveUrl, output: `qa_${fr}.png`, frame: fr });
}
```

### C. Checklist Revisi 10 Poin Sebelum Render Final
- [ ] Nol transisi bertumpuk di semua batas cut babak.
- [ ] Semua titik klik kursor tepat di tengah tombol dan sinkron dengan ripple + SFX.
- [ ] Efek zoom terasa tegas (`1.11x`–`1.32x`) tanpa memotong teks secara nanggung.
- [ ] Background parallax mulus tanpa garis tepi kosong.
- [ ] Semua ikon resmi full-color dan tajam.
- [ ] Semua UI software terlihat autentik, bukan kartu template AI.
- [ ] Subtitle 1 baris bersih dengan highlight kata kunci.
- [ ] SFX ketikan aktif di setiap animasi mengetik.
- [ ] SFX pop berjenjang aktif di setiap deretan ikon dan thumbnail.
- [ ] Audio bersih (`Peak <= -1.5 dBFS`, sinkron `0.000s`, bebas BGM).

### D. Perintah Render Final
```bash
npx remotion render MainComp "OUTPUT_FINAL.mp4" --concurrency=6 --crf=18
```

---

## FASE 7: Paket Publikasi Otomatis (Cover Grid-Safe + Caption)

Setelah MP4 final disetujui pengguna, agent otomatis menawarkan dan membuatkan:
1. **Cover Grid-Safe (`1080x1920`)** — seluruh elemen inti terkunci di kotak tengah `940x1000` agar rapi baik di feed `9:16`, crop profil `4:5`, maupun `1:1` (pilihan tema Obsidian Dark atau Clean White).
2. **Caption khusus Instagram Reels, TikTok, dan YouTube Shorts** + template balasan komentar dan Auto-DM yang sinkron dengan CTA di akhir video.

---

## Bonus: 5 Prompt Siap Copy-Paste Setelah Install `SKILL.md`

1. **Mulai dari Nol (Auto-Wawancara)**:
   > *"Gunakan skill `antigravity-motion-reel`. Ayo mulai bikin video motion baru — tanya aku dulu soal tema, voiceover, dan detailnya."*
2. **Perbaiki Tampilan AI Slop**:
   > *"Audit TSX ini sesuai skill `antigravity-motion-reel`: hapus semua animasi ngambang `Math.sin`, ganti kartu generik jadi UI aplikasi asli, dan pakai ikon resmi full-color."*
3. **Bereskan Transisi Bertumpuk**:
   > *"Ubah semua `<Sequence>` menjadi contiguous nol-overlap dan pakai `ActWhipLayer` di atas `PersistentStudioBackdrop`."*
4. **Sinkronkan Kursor Mouse**:
   > *"Kunci koordinat piksel kursor tepat di pusat tombol, pastikan kursor tiba sebelum klik & ripple, lalu render frame kliknya pakai `render_qa.mjs` untuk dicek."*
5. **Perkaya SFX Ketikan & Pop Ikon**:
   > *"Tambahkan typing burst keyboard di semua animasi ketik, ascending icon pop cascade di setiap ikon muncul, dan micro-swoosh di tiap puncak zoom pada `mix_sfx.py`."*
