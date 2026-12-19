import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../../theme";
import { PhoneFrameV160 } from "../PhoneFrameV160";

const TEXT_1 = "Indomaret 45k";
const TEXT_2 = "pinjemin Budi 50rb";

export const Act5QuickEntry: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });

  // Focal zoom 1.13x onto Ketik Cepat & Dibaca Sebagai chips (frames 65..295)
  const zoomIn = interpolate(frame, [62, 88], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomOut = interpolate(frame, [292, 318], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomFactor = zoomIn - zoomOut;
  const camScale = 1 + zoomFactor * 0.13;
  const camY = zoomFactor * 230;

  // Stage 1: Typing "Indomaret 45k" (72..120)
  // Stage 2: Typing "pinjemin Budi 50rb" (178..236)
  // Stage 3: Multi-line Paste 50 rows overlay (305..388)
  // Stage 4: WhatsApp Share to PIECER (394..469)
  const isStage2 = frame >= 174 && frame < 305;
  const isMultiPaste = frame >= 305 && frame < 394;
  const isWhatsAppShare = frame >= 394;

  const typed1 = TEXT_1.slice(
    0,
    Math.floor(interpolate(frame, [72, 118], [0, TEXT_1.length], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }))
  );
  const typed2 = TEXT_2.slice(
    0,
    Math.floor(interpolate(frame, [178, 234], [0, TEXT_2.length], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }))
  );

  const stage3Spring = spring({ frame: Math.max(0, frame - 305), fps, config: APPLE_SPRING });
  const stage4Spring = spring({ frame: Math.max(0, frame - 394), fps, config: APPLE_SPRING });

  const renderHighlightedText = () => {
    if (isWhatsAppShare) {
      return (
        <>
          <span style={{ color: PIECER_COLORS.white, fontWeight: 600 }}>Makan siang </span>
          <span style={{ color: PIECER_COLORS.coral, fontWeight: 700 }}>28rb </span>
          <span style={{ color: PIECER_COLORS.sky, fontWeight: 700 }}>BCA</span>
        </>
      );
    }
    if (isMultiPaste) {
      return (
        <span style={{ color: PIECER_COLORS.mint, fontWeight: 700 }}>
          4 baris transaksi ditempel...
        </span>
      );
    }
    if (!isStage2) {
      // "Indomaret" (mint) + " 45k" (coral)
      const brandPart = typed1.slice(0, 9);
      const amtPart = typed1.slice(9);
      return (
        <>
          <span style={{ color: PIECER_COLORS.mint, fontWeight: 700 }}>{brandPart}</span>
          <span style={{ color: PIECER_COLORS.coral, fontWeight: 700 }}>{amtPart}</span>
        </>
      );
    }
    // "pinjemin" (amber) + " Budi" (sky) + " 50rb" (coral)
    const p1 = typed2.slice(0, 8);
    const p2 = typed2.slice(8, 13);
    const p3 = typed2.slice(13);
    return (
      <>
        <span style={{ color: PIECER_COLORS.amber, fontWeight: 700 }}>{p1}</span>
        <span style={{ color: PIECER_COLORS.sky, fontWeight: 700 }}>{p2}</span>
        <span style={{ color: PIECER_COLORS.coral, fontWeight: 700 }}>{p3}</span>
      </>
    );
  };

  return (
    <AbsoluteFill style={{ fontFamily: FONT_SANS }}>
      <AbsoluteFill
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          transform: `translate3d(0, ${camY.toFixed(1)}px, 0) scale(${camScale.toFixed(4)})`,
          transformOrigin: "center center",
        }}
      >
        <div
          style={{
            transform: `translateY(${interpolate(enterSpring, [0, 1], [40, 0])}px)`,
            opacity: enterSpring,
          }}
        >
          <PhoneFrameV160 topBarTitle="Tambah Transaksi" showCloseIcon hideBottomNav>
            {/* Ketik Cepat Outlined Box (Screenshot 5) */}
            <div style={{ position: "relative", marginTop: 12, marginBottom: 16 }}>
              <div
                style={{
                  position: "absolute",
                  top: -11,
                  left: 20,
                  backgroundColor: PIECER_COLORS.ink,
                  padding: "0 8px",
                  fontSize: 16,
                  fontWeight: 600,
                  color: PIECER_COLORS.white,
                  zIndex: 2,
                }}
              >
                Ketik cepat
              </div>
              <div
                style={{
                  height: 84,
                  borderRadius: 20,
                  border: `2px solid ${PIECER_COLORS.white}`,
                  padding: "0 22px",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                }}
              >
                <span style={{ fontSize: 24, fontWeight: 500, color: PIECER_COLORS.white }}>
                  {(isStage2 ? typed2 : typed1).length > 0 ? (
                    renderHighlightedText()
                  ) : (
                    <span style={{ color: PIECER_COLORS.stone }}>ketik transaksi atau tempel...</span>
                  )}
                  {frame % 16 < 9 && !isMultiPaste && !isWhatsAppShare && (
                    <span style={{ color: PIECER_COLORS.mint }}>|</span>
                  )}
                </span>
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
                  <rect x="9" y="3" width="6" height="11" rx="3" stroke={PIECER_COLORS.white} strokeWidth="2" />
                  <path d="M5 11C5 14.87 8.13 18 12 18C15.87 18 19 14.87 19 11M12 18V21" stroke={PIECER_COLORS.white} strokeWidth="2" strokeLinecap="round" />
                </svg>
              </div>
            </div>

            {/* Saran dari riwayat */}
            <div style={{ fontSize: 16, color: PIECER_COLORS.stone, marginBottom: 8 }}>
              Saran dari riwayat
            </div>
            <div
              style={{
                padding: "11px 18px",
                borderRadius: 999,
                backgroundColor: PIECER_COLORS.charcoal,
                border: "1px solid rgba(255,255,255,0.1)",
                fontSize: 18,
                color: PIECER_COLORS.snow,
                marginBottom: 18,
                whiteSpace: "nowrap",
                overflow: "hidden",
              }}
            >
              {isStage2
                ? '"2 jeti" = Rp2.000.000  •  "setengah juta" = Rp500.000'
                : "GoFood ayam geprek 32k  •  KRL Sudirman 5k"}
            </div>

            {/* Dibaca sebagai + Info */}
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                marginBottom: 12,
              }}
            >
              <span style={{ fontSize: 18, color: PIECER_COLORS.stone }}>Dibaca sebagai</span>
              <div
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 8,
                  padding: "5px 12px",
                  borderRadius: 999,
                  backgroundColor: "rgba(255,255,255,0.08)",
                  fontSize: 15,
                  color: PIECER_COLORS.mist,
                  fontWeight: 600,
                }}
              >
                <span>i</span>
                <span>Kenapa dibaca begini</span>
              </div>
            </div>

            {/* Colored Chips (Screenshot 5) */}
            <div style={{ display: "flex", flexWrap: "wrap", gap: 10, marginBottom: 18 }}>
              <span
                style={{
                  padding: "8px 18px",
                  borderRadius: 999,
                  border: `1.5px solid ${PIECER_COLORS.coral}`,
                  backgroundColor: "rgba(248,113,113,0.12)",
                  color: PIECER_COLORS.coral,
                  fontSize: 18,
                  fontWeight: 700,
                }}
              >
                {isWhatsAppShare ? "Rp28.000" : isStage2 ? "Rp50.000" : "Rp45.000"}
              </span>
              <span
                style={{
                  padding: "8px 18px",
                  borderRadius: 999,
                  border: `1.5px solid ${isStage2 ? PIECER_COLORS.amber : PIECER_COLORS.mint}`,
                  backgroundColor: isStage2 ? "rgba(251,191,36,0.12)" : "rgba(52,211,153,0.12)",
                  color: isStage2 ? PIECER_COLORS.amber : PIECER_COLORS.mint,
                  fontSize: 18,
                  fontWeight: 700,
                }}
              >
                {isWhatsAppShare ? "Makan" : isStage2 ? "Piutang" : "Belanja (Indomaret)"}
              </span>
              <span
                style={{
                  padding: "8px 18px",
                  borderRadius: 999,
                  border: `1.5px solid ${PIECER_COLORS.sky}`,
                  backgroundColor: "rgba(96,165,250,0.12)",
                  color: PIECER_COLORS.sky,
                  fontSize: 18,
                  fontWeight: 700,
                }}
              >
                {isWhatsAppShare ? "BCA" : isStage2 ? "Kontak: Budi" : "Tunai"}
              </span>
              <span
                style={{
                  padding: "8px 18px",
                  borderRadius: 999,
                  border: `1.5px solid ${PIECER_COLORS.amber}`,
                  backgroundColor: "rgba(251,191,36,0.1)",
                  color: PIECER_COLORS.amber,
                  fontSize: 18,
                  fontWeight: 700,
                }}
              >
                17 Des 2026
              </span>
            </div>

            {/* Dynamic Feature Showcase Area (300+ Brands -> Multi-line Paste -> WhatsApp Share) */}
            {!isMultiPaste && !isWhatsAppShare && (
              <div
                style={{
                  borderRadius: 24,
                  backgroundColor: PIECER_COLORS.charcoal,
                  border: "1px solid rgba(255,255,255,0.1)",
                  padding: "22px 24px",
                  marginBottom: 18,
                }}
              >
                <div style={{ fontSize: 19, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 14 }}>
                  {isStage2 ? "Paham Bahasa Gaul & Hutang/Piutang" : "Kamus 300+ Merek & Tempat Lokal"}
                </div>
                <div style={{ display: "flex", flexWrap: "wrap", gap: 10 }}>
                  {(isStage2
                    ? ['"2 jeti" → Rp2jt', '"setengah juta" → Rp500rb', '"25rb x 3" → Rp75rb', '"jumat kemarin"']
                    : ["Indomaret", "Alfamart", "GoFood", "GrabBike", "KRL", "Fore Coffee", "ShopeePay"]
                  ).map((tag) => (
                    <span
                      key={tag}
                      style={{
                        padding: "8px 16px",
                        borderRadius: 12,
                        backgroundColor: PIECER_COLORS.graphite,
                        color: PIECER_COLORS.snow,
                        fontSize: 17,
                        fontWeight: 600,
                      }}
                    >
                      {tag}
                    </span>
                  ))}
                </div>
              </div>
            )}

            {/* Stage 3: Multi-Line Paste (up to 50 lines!) */}
            {isMultiPaste && (
              <div
                style={{
                  borderRadius: 26,
                  backgroundColor: PIECER_COLORS.charcoal,
                  border: `1.5px solid ${PIECER_COLORS.mint}`,
                  padding: "22px 24px",
                  marginBottom: 18,
                  opacity: stage3Spring,
                  transform: `translateY(${interpolate(stage3Spring, [0, 1], [24, 0])}px)`,
                }}
              >
                <div
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    marginBottom: 14,
                  }}
                >
                  <span style={{ fontSize: 21, fontWeight: 800, color: PIECER_COLORS.white }}>
                    Tempel Banyak Baris
                  </span>
                  <span
                    style={{
                      padding: "5px 14px",
                      borderRadius: 999,
                      backgroundColor: "rgba(52,211,153,0.16)",
                      color: PIECER_COLORS.mint,
                      fontSize: 16,
                      fontWeight: 700,
                    }}
                  >
                    Maks. 50 baris
                  </span>
                </div>
                {[
                  { txt: "1. kopi kenangan 22rb", res: "Jajan • Rp22.000" },
                  { txt: "2. gojek stasiun 18k", res: "Transport • Rp18.000" },
                  { txt: "3. indomaret 35rb", res: "Belanja • Rp35.000" },
                  { txt: "4. makan siang 25k x 2", res: "Makan • Rp50.000" },
                ].map((line, i) => (
                  <div
                    key={line.txt}
                    style={{
                      display: "flex",
                      justifyContent: "space-between",
                      alignItems: "center",
                      padding: "11px 14px",
                      borderRadius: 14,
                      backgroundColor: "rgba(255,255,255,0.04)",
                      marginBottom: i < 3 ? 8 : 0,
                    }}
                  >
                    <span style={{ fontSize: 17, color: PIECER_COLORS.snow, fontWeight: 600 }}>
                      {line.txt}
                    </span>
                    <span style={{ fontSize: 16, color: PIECER_COLORS.mint, fontWeight: 700 }}>
                      {line.res}
                    </span>
                  </div>
                ))}
              </div>
            )}

            {/* Stage 4: Share from WhatsApp / SMS to PIECER */}
            {isWhatsAppShare && (
              <div
                style={{
                  borderRadius: 26,
                  backgroundColor: PIECER_COLORS.charcoal,
                  border: "1.5px solid #25D366",
                  padding: "24px",
                  marginBottom: 18,
                  opacity: stage4Spring,
                  transform: `translateY(${interpolate(stage4Spring, [0, 1], [24, 0])}px)`,
                }}
              >
                <div style={{ display: "flex", alignItems: "center", gap: 14, marginBottom: 16 }}>
                  {/* Official WhatsApp full-color SVG */}
                  <svg width="42" height="42" viewBox="0 0 32 32" fill="none">
                    <circle cx="16" cy="16" r="15" fill="#25D366" />
                    <path
                      d="M16 7.5C11.3 7.5 7.5 11.3 7.5 16C7.5 17.6 7.95 19.1 8.75 20.4L7.7 24.2L11.6 23.2C12.85 23.9 14.38 24.35 16 24.35C20.7 24.35 24.5 20.55 24.5 15.85C24.5 11.15 20.7 7.5 16 7.5ZM20.1 19.2C19.9 19.75 18.95 20.25 18.45 20.32C18 20.38 17.45 20.42 16.82 20.22C16.42 20.09 15.9 19.92 15.25 19.64C12.55 18.48 10.8 15.72 10.65 15.52C10.5 15.32 9.55 14.06 9.55 12.74C9.55 11.42 10.22 10.78 10.48 10.5C10.74 10.22 11.04 10.15 11.22 10.15H11.75C11.92 10.15 12.16 10.08 12.39 10.64C12.63 11.22 13.2 12.58 13.27 12.72C13.34 12.86 13.39 13.03 13.29 13.22C13.19 13.41 13.14 13.53 12.99 13.7C12.84 13.87 12.68 14.08 12.55 14.21C12.4 14.36 12.24 14.52 12.42 14.82C12.6 15.12 13.21 16.12 14.12 16.93C15.29 17.97 16.27 18.3 16.57 18.45C16.87 18.6 17.05 18.58 17.23 18.38C17.41 18.18 18 17.48 18.21 17.17C18.42 16.86 18.63 16.91 18.92 17.02C19.21 17.13 20.56 17.79 20.86 17.94C21.16 18.09 21.36 18.16 21.43 18.28C21.5 18.4 21.5 18.98 20.1 19.2Z"
                      fill="#FFFFFF"
                    />
                  </svg>
                  <div>
                    <div style={{ fontSize: 21, fontWeight: 800, color: PIECER_COLORS.white }}>
                      Bagikan dari WhatsApp / SMS
                    </div>
                    <div style={{ fontSize: 16, color: PIECER_COLORS.stone }}>
                      Kirim teks langsung ke Ketik cepat PIECER
                    </div>
                  </div>
                </div>
                <div
                  style={{
                    padding: "14px 18px",
                    borderRadius: 16,
                    backgroundColor: "#14261B",
                    border: "1px solid rgba(37, 211, 102, 0.35)",
                    fontSize: 19,
                    color: PIECER_COLORS.white,
                    fontWeight: 600,
                    marginBottom: 12,
                  }}
                >
                  "Beli makan siang 28rb transfer BCA" → Masuk otomatis
                </div>
                <div style={{ fontSize: 16, color: PIECER_COLORS.mint, fontWeight: 600 }}>
                  Tanpa izin tambahan • Tetap patuh kunci PIN
                </div>
              </div>
            )}

            {/* Segmented Mode Selector + Amount + Simpan Button (Screenshot 5 bottom) */}
            <div style={{ marginTop: "auto" }}>
              <div style={{ display: "flex", gap: 10, marginBottom: 16 }}>
                {["Pengeluaran", "Pemasukan", "Transfer"].map((tab, idx) => (
                  <div
                    key={tab}
                    style={{
                      flex: 1,
                      height: 48,
                      borderRadius: 999,
                      backgroundColor: idx === 0 ? PIECER_COLORS.white : PIECER_COLORS.charcoal,
                      color: idx === 0 ? PIECER_COLORS.ink : PIECER_COLORS.mist,
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      fontSize: 18,
                      fontWeight: 700,
                    }}
                  >
                    {tab}
                  </div>
                ))}
              </div>
              <div
                style={{
                  textAlign: "center",
                  fontSize: 52,
                  fontWeight: 800,
                  color: PIECER_COLORS.coral,
                  marginBottom: 18,
                }}
              >
                {isStage2 ? "Rp50.000" : isWhatsAppShare ? "Rp28.000" : "Rp45.000"}
              </div>
              <div
                style={{
                  height: 76,
                  borderRadius: 22,
                  backgroundColor: PIECER_COLORS.white,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  fontSize: 22,
                  fontWeight: 800,
                  color: PIECER_COLORS.ink,
                }}
              >
                Simpan
              </div>
            </div>
          </PhoneFrameV160>
        </div>
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
