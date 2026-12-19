import { PIECER_COLORS } from "../theme";

export const V160_FPS = 30;
export const V160_TOTAL_FRAMES = 2560; // 85.33s (VO ends at 84.50s / f2535)

// Contiguous zero-overlap timeline aligned to exact voiceover pause midpoints
export const V160_S = {
  a1: { from: 0, dur: 227 },     // 0..227     (0.00s - 7.57s)   Hook: PIECER v1.6.0 Rilis
  a2: { from: 227, dur: 419 },   // 227..646   (7.57s - 21.53s)  Navigasi Pil Melayang
  a3: { from: 646, dur: 388 },   // 646..1034  (21.53s - 34.47s) Home: Tumpukan Kartu Dompet
  a4: { from: 1034, dur: 465 },  // 1034..1499 (34.47s - 49.97s) Layar Sukses Setelah Mencatat
  a5: { from: 1499, dur: 469 },  // 1499..1968 (49.97s - 65.60s) Ketik Cepat Makin Pintar
  a6: { from: 1968, dur: 286 },  // 1968..2254 (65.60s - 75.13s) Pengingat Berulang & 8 Insight Baru
  a7: { from: 2254, dur: 306 },  // 2254..2560 (75.13s - 85.33s) Penutup & CTA Komen "Uang"
} as const;

export interface SubtitleCue {
  from: number;
  to: number;
  before: string;
  highlight: string;
  after: string;
  highlightColor?: string;
}

// 1-line clauses <= 38 chars synced to exact speech windows
export const V160_SUBTITLES: SubtitleCue[] = [
  // Act 1 (0..227)
  { from: 2, to: 76, before: "PIECER ", highlight: "v1.6.0", after: " resmi rilis!", highlightColor: PIECER_COLORS.mint },
  { from: 85, to: 152, before: "Update ini bikin ", highlight: "nyatet keuangan", after: "", highlightColor: PIECER_COLORS.white },
  { from: 152, to: 218, before: "jauh lebih ", highlight: "cepat & mulus.", after: "", highlightColor: PIECER_COLORS.mint },

  // Act 2 (227..646)
  { from: 236, to: 326, before: "Pertama, navigasi ", highlight: "pil melayang!", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 338, to: 428, before: "4 tab ikon + ", highlight: "tombol (+)", after: " di kanan.", highlightColor: PIECER_COLORS.white },
  { from: 438, to: 528, before: "Indikator bisa ditarik ", highlight: "kayak knob,", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 536, to: 638, before: "transisi ringan, ngebut di ", highlight: "HP lama.", after: "", highlightColor: PIECER_COLORS.mint },

  // Act 3 (646..1034)
  { from: 654, to: 748, before: "Di Home ada ", highlight: "tumpukan kartu dompet.", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 758, to: 822, before: "Lihat total ", highlight: "semua dompet,", after: "", highlightColor: PIECER_COLORS.white },
  { from: 828, to: 938, before: "geser ke kartu ", highlight: "OVO", after: " atau Tunai,", highlightColor: PIECER_COLORS.mint },
  { from: 944, to: 1026, before: "dengan saldo ", highlight: "menghitung naik.", after: "", highlightColor: PIECER_COLORS.mint },

  // Act 4 (1034..1499)
  { from: 1042, to: 1172, before: "Layar sukses ", highlight: "tampil beda", after: " tiap jenis:", highlightColor: PIECER_COLORS.white },
  { from: 1182, to: 1232, before: "", highlight: "Merah Coral", after: " buat pengeluaran,", highlightColor: PIECER_COLORS.coral },
  { from: 1238, to: 1284, before: "", highlight: "Hijau Mint", after: " buat pemasukan,", highlightColor: PIECER_COLORS.mint },
  { from: 1290, to: 1344, before: "dan ", highlight: "Biru Muda", after: " buat transfer.", highlightColor: PIECER_COLORS.sky },
  { from: 1356, to: 1410, before: "Salah input? ", highlight: "Tenang!", after: "", highlightColor: PIECER_COLORS.amber },
  { from: 1410, to: 1492, before: "Ada tombol ", highlight: "Batalkan (8 detik).", after: "", highlightColor: PIECER_COLORS.coral },

  // Act 5 (1499..1968)
  { from: 1507, to: 1564, before: "Ketik cepatnya ", highlight: "makin pintar!", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 1572, to: 1670, before: "Kenal ", highlight: "300+ merek", after: " (Indomaret, GoFood),", highlightColor: PIECER_COLORS.mint },
  { from: 1678, to: 1742, before: "paham bahasa gaul ", highlight: "\"2 jeti\",", after: "", highlightColor: PIECER_COLORS.amber },
  { from: 1742, to: 1796, before: "hingga ", highlight: "\"pinjemin Budi 50rb\".", after: "", highlightColor: PIECER_COLORS.sky },
  { from: 1804, to: 1890, before: "Bisa tempel ", highlight: "50 baris sekaligus,", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 1896, to: 1962, before: "atau bagikan langsung dari ", highlight: "WhatsApp.", after: "", highlightColor: PIECER_COLORS.mint },

  // Act 6 (1968..2254)
  { from: 1975, to: 2086, before: "Pengingat berulang ", highlight: "5x sehari", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 2088, to: 2134, before: "lengkap dengan ", highlight: "tombol tunda.", after: "", highlightColor: PIECER_COLORS.white },
  { from: 2142, to: 2248, before: "Plus ", highlight: "8 insight baru", after: " pantau belanjamu.", highlightColor: PIECER_COLORS.mint },

  // Act 7 (2254..2560)
  { from: 2262, to: 2332, before: "Semua fitur ini ", highlight: "100% gratis,", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 2336, to: 2392, before: "", highlight: "offline,", after: " dan tanpa iklan.", highlightColor: PIECER_COLORS.white },
  { from: 2398, to: 2472, before: "Mau cobain? ", highlight: "Komen \"Uang\"", after: " di bawah,", highlightColor: PIECER_COLORS.mint },
  { from: 2472, to: 2545, before: "nanti aku kirim ", highlight: "link downloadnya!", after: "", highlightColor: PIECER_COLORS.mint },
];
