import { PIECER_COLORS } from "../theme";

export const FPS = 30;
export const TOTAL_FRAMES = 1830;

// Contiguous zero-overlap timeline aligned to exact voiceover pause midpoints
export const S = {
  a1: { from: 0, dur: 188 },     // 0..188     (0.00s - 6.27s)  Hook: Login & Iklan
  a2: { from: 188, dur: 162 },   // 188..350   (6.27s - 11.67s) Konflik: Kirim ke server
  a3: { from: 350, dur: 342 },   // 350..692   (11.67s - 23.07s) Reveal PIECER
  a4: { from: 692, dur: 377 },   // 692..1069  (23.07s - 35.63s) Tambah Transaksi & Ketik Cepat
  a5: { from: 1069, dur: 283 },  // 1069..1352 (35.63s - 45.07s) Home: Saldo, Boleh Jajan, Pieces
  a6: { from: 1352, dur: 276 },  // 1352..1628 (45.07s - 54.27s) Statistik & Kategori
  a7: { from: 1628, dur: 202 },  // 1628..1830 (54.27s - 61.00s) Closing & CTA
} as const;

export interface SubtitleCue {
  from: number;
  to: number;
  before: string;
  highlight: string;
  after: string;
  highlightColor?: string;
}

export const SUBTITLE_CUES: SubtitleCue[] = [
  { from: 2, to: 60, before: "Mau catat ", highlight: "pengeluaran", after: " aja,", highlightColor: PIECER_COLORS.coral },
  { from: 64, to: 122, before: "tapi baru buka ", highlight: "aplikasi,", after: "", highlightColor: PIECER_COLORS.white },
  { from: 122, to: 186, before: "langsung disuruh ", highlight: "login & iklan?!", after: "", highlightColor: PIECER_COLORS.coral },
  { from: 192, to: 230, before: "", highlight: "Ribet banget!", after: "", highlightColor: PIECER_COLORS.coral },
  { from: 236, to: 294, before: "Kenapa data ", highlight: "keuangan pribadi", after: "", highlightColor: PIECER_COLORS.amber },
  { from: 294, to: 348, before: "harus dikirim ke ", highlight: "server", after: " segala?", highlightColor: PIECER_COLORS.coral },
  { from: 354, to: 405, before: "Kenalin, ", highlight: "PIECER!", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 410, to: 520, before: "Pencatat keuangan ", highlight: "100% gratis,", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 520, to: 616, before: "", highlight: "offline-first,", after: " tanpa iklan & akun.", highlightColor: PIECER_COLORS.mint },
  { from: 622, to: 688, before: "Datamu tinggal di ", highlight: "HP-mu.", after: "", highlightColor: PIECER_COLORS.white },
  { from: 696, to: 758, before: "Catat transaksi ", highlight: "secepat kilat!", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 760, to: 825, before: "Tinggal ", highlight: "ketik cepat,", after: "", highlightColor: PIECER_COLORS.white },
  { from: 825, to: 894, before: "misal ", highlight: "makan malam 25k gopay.", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 900, to: 974, before: "Atau ngomong aja pakai ", highlight: "suara,", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 976, to: 1066, before: "nominal & dompet ", highlight: "terisi otomatis.", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 1074, to: 1164, before: "Di Home, langsung tahu ", highlight: "Total Saldo,", after: "", highlightColor: PIECER_COLORS.white },
  { from: 1166, to: 1220, before: "batas ", highlight: "Boleh Jajan", after: " hari ini,", highlightColor: PIECER_COLORS.mint },
  { from: 1222, to: 1350, before: "sampai ", highlight: "Pieces", after: " buat pisahin tabungan.", highlightColor: PIECER_COLORS.mint },
  { from: 1356, to: 1446, before: "Evaluasi bulanan? Buka ", highlight: "Statistik!", after: "", highlightColor: PIECER_COLORS.white },
  { from: 1450, to: 1545, before: "Semua ", highlight: "pemasukan & pengeluaran", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 1545, to: 1626, before: "kelihatan jelas dalam ", highlight: "sekejap.", after: "", highlightColor: PIECER_COLORS.white },
  { from: 1632, to: 1710, before: "Rapikan keuanganmu ", highlight: "tanpa drama.", after: "", highlightColor: PIECER_COLORS.mint },
  { from: 1714, to: 1762, before: "Download ", highlight: "PIECER", after: " sekarang!", highlightColor: PIECER_COLORS.white },
  { from: 1766, to: 1824, before: "Klik ", highlight: "link di komentar!", after: "", highlightColor: PIECER_COLORS.mint },
];
