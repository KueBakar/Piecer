import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { ClickRipple, MouseCursor } from "../../components/CursorAndRipple";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../../theme";
import { PhoneFrameV160 } from "../PhoneFrameV160";

interface SuccessMode {
  title: string;
  amount: string;
  accent: string;
  glow: string;
  rows: Array<{ label: string; value: string }>;
  balanceText: string;
  deltaText: string;
  isTransfer?: boolean;
}

const MODES: SuccessMode[] = [
  {
    title: "Pengeluaran dicatat",
    amount: "-Rp1.000",
    accent: PIECER_COLORS.coral,
    glow: "rgba(248, 113, 113, 0.22)",
    rows: [
      { label: "Kategori", value: "Jajan" },
      { label: "Dompet", value: "Cash" },
      { label: "Tanggal", value: "17 Des 2026" },
      { label: "Catatan", value: "Beli permen" },
    ],
    balanceText: "Saldo Cash sekarang Rp1.000",
    deltaText: "-Rp1.000",
  },
  {
    title: "Pemasukan dicatat",
    amount: "Rp2.788.000",
    accent: PIECER_COLORS.mint,
    glow: "rgba(52, 211, 153, 0.22)",
    rows: [
      { label: "Kategori", value: "Hadiah" },
      { label: "Dompet", value: "Tunai" },
      { label: "Tanggal", value: "17 Des 2026" },
    ],
    balanceText: "Saldo Tunai sekarang Rp2.863.000",
    deltaText: "+Rp2.788.000",
  },
  {
    title: "Transfer berhasil",
    amount: "Rp75.000",
    accent: PIECER_COLORS.sky,
    glow: "rgba(96, 165, 250, 0.24)",
    rows: [
      { label: "Dompet", value: "OVO → Tunai" },
      { label: "Tanggal", value: "17 Des 2026" },
    ],
    balanceText: "Saldo Tunai sekarang Rp75.000",
    deltaText: "+Rp75.000",
    isTransfer: true,
  },
];

export const Act4SuccessScreen: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });

  // Mode timeline:
  // 0..198   -> Coral (Pengeluaran)
  // 198..252 -> Mint (Pemasukan)
  // 252..465 -> Sky Blue (Transfer) + Batalkan demo
  const modeIdx = frame < 198 ? 0 : frame < 252 ? 1 : 2;
  const mode = MODES[modeIdx];

  // Pie-assembling-to-check animation on entry (frames 8..46)
  const pieAssemble = interpolate(frame, [8, 30], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });
  const checkReveal = interpolate(frame, [30, 44], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  // Countdown bar at top (30s auto-close) & Batalkan (8 -> 5)
  const countdownSec = Math.max(1, 8 - Math.floor(frame / 48));
  const cancelClickFrame = 418;
  const canceled = frame >= cancelClickFrame + 2;

  // Focal zoom 1.18x down to bottom buttons (frames 325..465)
  const zoomIn = interpolate(frame, [325, 355], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const camScale = 1 + zoomIn * 0.18;
  const camY = -zoomIn * 430;

  // Cursor glides to Batalkan button at (726, 1655) inside 1080x1920 stage
  const cursorOp =
    frame >= 376 && frame < 458
      ? Math.min(
          interpolate(frame, [376, 386], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }),
          interpolate(frame, [446, 458], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })
        )
      : 0;
  const cursorX = interpolate(frame, [376, 410], [540, 726], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });
  const cursorY = interpolate(frame, [376, 410], [1420, 1655], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  // Top progress fill
  const topBarPct = interpolate(frame, [0, 465], [96, 68], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  const topPillOpacity = Math.min(
    enterSpring,
    interpolate(frame, [315, 330], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })
  );

  return (
    <AbsoluteFill style={{ fontFamily: FONT_SANS }}>
      {/* Top Stage Context Pill (fades cleanly before bottom zoom) */}
      <div
        style={{
          position: "absolute",
          top: 96,
          left: 0,
          right: 0,
          display: "flex",
          justifyContent: "center",
          zIndex: 40,
          opacity: topPillOpacity,
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 12,
            padding: "11px 24px",
            borderRadius: 999,
            backgroundColor: "rgba(28, 28, 30, 0.92)",
            border: `1.5px solid ${mode.accent}`,
          }}
        >
          <span
            style={{
              width: 10,
              height: 10,
              borderRadius: "50%",
              backgroundColor: mode.accent,
            }}
          />
          <span style={{ fontSize: 21, fontWeight: 700, color: PIECER_COLORS.white }}>
            {frame < 325
              ? `Layar Sukses • Aksen ${modeIdx === 0 ? "Coral" : modeIdx === 1 ? "Mint" : "Biru Muda"}`
              : "Batalkan dalam 8 Detik • Mode Lengkap / Ringkas"}
          </span>
        </div>
      </div>

      {/* Camera Wrapper */}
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
          <PhoneFrameV160 hideBottomNav hideTopBar>
            {/* Accent Radial Backdrop Inside Phone */}
            <div
              style={{
                position: "absolute",
                inset: 0,
                background: `radial-gradient(circle at 50% 18%, ${mode.glow} 0%, transparent 56%)`,
                pointerEvents: "none",
              }}
            />

            {/* Top Countdown Bar (30s auto-close) */}
            <div
              style={{
                height: 6,
                borderRadius: 999,
                backgroundColor: "rgba(255,255,255,0.12)",
                overflow: "hidden",
                marginTop: 8,
                marginBottom: 80,
                zIndex: 2,
              }}
            >
              <div
                style={{
                  width: `${topBarPct}%`,
                  height: "100%",
                  backgroundColor: mode.accent,
                  borderRadius: 999,
                }}
              />
            </div>

            {/* Center Pie-to-Checkmark Ring (Screenshots 4, 9, 10) */}
            <div
              style={{
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                zIndex: 2,
              }}
            >
              <div
                style={{
                  width: 170,
                  height: 170,
                  borderRadius: "50%",
                  backgroundColor: "rgba(255,255,255,0.03)",
                  border: `4px solid ${mode.accent}`,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  marginBottom: 44,
                  position: "relative",
                }}
              >
                {/* Pie assembly arc before checkmark */}
                {checkReveal < 0.85 && (
                  <svg
                    width="110"
                    height="110"
                    viewBox="0 0 100 100"
                    style={{
                      position: "absolute",
                      opacity: 1 - checkReveal,
                      transform: `scale(${0.7 + pieAssemble * 0.3})`,
                    }}
                  >
                    <path
                      d="M50 50 L50 12 A38 38 0 0 1 88 50 Z"
                      fill={mode.accent}
                      transform={`translate(${(1 - pieAssemble) * 10}, ${-(1 - pieAssemble) * 10})`}
                    />
                    <path
                      d="M50 50 L88 50 A38 38 0 1 1 50 12 Z"
                      fill="rgba(255,255,255,0.22)"
                      transform={`translate(${-(1 - pieAssemble) * 8}, ${(1 - pieAssemble) * 8})`}
                    />
                  </svg>
                )}

                {/* Checkmark */}
                <svg
                  width="74"
                  height="74"
                  viewBox="0 0 24 24"
                  fill="none"
                  style={{
                    opacity: frame < 30 ? 0 : checkReveal,
                    transform: `scale(${0.75 + checkReveal * 0.25})`,
                  }}
                >
                  <path
                    d="M5 13L9.5 17.5L19 7.5"
                    stroke={mode.accent}
                    strokeWidth="2.8"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
              </div>

              {/* Title + Amount */}
              <div style={{ fontSize: 24, fontWeight: 600, color: PIECER_COLORS.snow, marginBottom: 14 }}>
                {mode.title}
              </div>
              <div
                style={{
                  fontSize: 64,
                  fontWeight: 800,
                  color: mode.accent,
                  letterSpacing: "-0.02em",
                  marginBottom: 34,
                }}
              >
                {mode.amount}
              </div>

              {/* Transfer Flow Pill (for Transfer mode) */}
              {mode.isTransfer && (
                <div
                  style={{
                    width: "100%",
                    borderRadius: 24,
                    backgroundColor: "rgba(255,255,255,0.04)",
                    border: "1px solid rgba(255,255,255,0.1)",
                    padding: "16px 22px",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    marginBottom: 18,
                  }}
                >
                  <div
                    style={{
                      padding: "10px 44px",
                      borderRadius: 999,
                      backgroundColor: PIECER_COLORS.charcoal,
                      fontSize: 20,
                      fontWeight: 700,
                      color: PIECER_COLORS.white,
                    }}
                  >
                    OVO
                  </div>
                  <div style={{ flex: 1, height: 2, backgroundColor: "rgba(255,255,255,0.2)", margin: "0 16px" }} />
                  <div
                    style={{
                      padding: "10px 44px",
                      borderRadius: 999,
                      backgroundColor: "rgba(96, 165, 250, 0.16)",
                      border: `1.5px solid ${PIECER_COLORS.sky}`,
                      fontSize: 20,
                      fontWeight: 700,
                      color: PIECER_COLORS.sky,
                    }}
                  >
                    Tunai
                  </div>
                </div>
              )}

              {/* Details Card */}
              <div
                style={{
                  width: "100%",
                  borderRadius: 28,
                  backgroundColor: "rgba(28, 28, 30, 0.85)",
                  border: "1px solid rgba(255,255,255,0.1)",
                  padding: "24px 28px",
                  display: "flex",
                  flexDirection: "column",
                  gap: 16,
                  marginBottom: 24,
                }}
              >
                {mode.rows.map((r) => (
                  <div
                    key={r.label}
                    style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}
                  >
                    <span style={{ fontSize: 20, color: PIECER_COLORS.stone }}>{r.label}</span>
                    <span style={{ fontSize: 20, fontWeight: 600, color: PIECER_COLORS.white }}>{r.value}</span>
                  </div>
                ))}
              </div>

              {/* Updated Balance Pill */}
              <div
                style={{
                  display: "inline-flex",
                  alignItems: "center",
                  gap: 12,
                  padding: "12px 22px",
                  borderRadius: 999,
                  backgroundColor: "rgba(28, 28, 30, 0.9)",
                  border: "1px solid rgba(255,255,255,0.1)",
                }}
              >
                <span style={{ fontSize: 19, color: PIECER_COLORS.snow, fontWeight: 500 }}>
                  {mode.balanceText}
                </span>
                <span
                  style={{
                    fontSize: 17,
                    fontWeight: 700,
                    color: mode.accent,
                    backgroundColor: "rgba(255,255,255,0.06)",
                    padding: "4px 12px",
                    borderRadius: 999,
                  }}
                >
                  {mode.deltaText}
                </span>
              </div>

              {/* Undo confirmation toast when Batalkan tapped */}
              {canceled && (
                <div
                  style={{
                    marginTop: 22,
                    padding: "14px 22px",
                    borderRadius: 18,
                    backgroundColor: "rgba(248, 113, 113, 0.16)",
                    border: `1.5px solid ${PIECER_COLORS.coral}`,
                    color: PIECER_COLORS.white,
                    fontSize: 19,
                    fontWeight: 700,
                    textAlign: "center",
                  }}
                >
                  Dibatalkan! Saldo & Pieces otomatis kembali
                </div>
              )}
            </div>

            {/* Bottom Action Buttons (exact match to Screenshots 4, 9, 10) */}
            <div
              style={{
                marginTop: "auto",
                display: "flex",
                flexDirection: "column",
                gap: 14,
                zIndex: 2,
              }}
            >
              <div
                style={{
                  height: 82,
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
                Selesai
              </div>
              <div style={{ display: "flex", gap: 14 }}>
                <div
                  style={{
                    flex: 1,
                    height: 82,
                    borderRadius: 22,
                    backgroundColor: PIECER_COLORS.charcoal,
                    border: "1px solid rgba(255,255,255,0.12)",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontSize: 21,
                    fontWeight: 700,
                    color: PIECER_COLORS.white,
                  }}
                >
                  Catat lagi
                </div>
                <div
                  style={{
                    flex: 1,
                    height: 82,
                    borderRadius: 22,
                    backgroundColor: canceled ? "rgba(248,113,113,0.22)" : PIECER_COLORS.charcoal,
                    border: `1.5px solid ${canceled ? PIECER_COLORS.coral : mode.accent}`,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    gap: 12,
                  }}
                >
                  {/* Circular Countdown Ring */}
                  <svg width="30" height="30" viewBox="0 0 36 36">
                    <circle
                      cx="18"
                      cy="18"
                      r="14"
                      fill="none"
                      stroke="rgba(255,255,255,0.15)"
                      strokeWidth="3.5"
                    />
                    <circle
                      cx="18"
                      cy="18"
                      r="14"
                      fill="none"
                      stroke={mode.accent}
                      strokeWidth="3.5"
                      strokeDasharray="88"
                      strokeDashoffset={88 * (1 - countdownSec / 8)}
                      strokeLinecap="round"
                      transform="rotate(-90 18 18)"
                    />
                  </svg>
                  <span style={{ fontSize: 21, fontWeight: 700, color: PIECER_COLORS.white }}>
                    {canceled ? "Dibatalkan" : `Batalkan (${countdownSec})`}
                  </span>
                </div>
              </div>
            </div>
          </PhoneFrameV160>
        </div>

        {/* Synchronized Click Ripple & Mouse Cursor */}
        <ClickRipple x={726} y={1655} clickFrame={cancelClickFrame} color={PIECER_COLORS.coral} />
        {cursorOp > 0 && (
          <MouseCursor x={cursorX} y={cursorY} clickFrame={cancelClickFrame} opacity={cursorOp} />
        )}
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
