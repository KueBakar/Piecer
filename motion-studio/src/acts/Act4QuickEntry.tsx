import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { ClickRipple, MouseCursor } from "../components/CursorAndRipple";
import { PhoneFrame } from "../components/PhoneFrame";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../theme";

const FULL_TEXT = "makan malam 25k gopay";

export const Act4QuickEntry: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });
  const typedCount = Math.floor(
    interpolate(frame, [68, 158], [0, FULL_TEXT.length], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
    })
  );
  const typedText = FULL_TEXT.slice(0, typedCount);

  // Voice highlight (local 208..265)
  const micActive = frame >= 208 && frame <= 265;
  const autoFilled = frame >= 160;
  const clickFrame = 336;
  const saved = frame >= clickFrame + 2;

  // Focal zoom 1.12x onto Ketik Cepat & Nominal, then zoom back to 1.0x for Simpan click
  const zoomIn = interpolate(frame, [60, 84], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomOut = interpolate(frame, [285, 310], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const camScale = 1 + (zoomIn - zoomOut) * 0.12;
  const camY = (zoomIn - zoomOut) * 190;

  // Cursor glides to Simpan button at (540, 1595) before clickFrame=336
  const cursorOpacity = interpolate(frame, [295, 305], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const cursorX = interpolate(frame, [295, 326], [760, 540], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });
  const cursorY = interpolate(frame, [295, 326], [1560, 1356], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  const numpad = [
    ["1", "2", "3"],
    ["4", "5", "6"],
    ["7", "8", "9"],
    ["000", "0", "⌫"],
  ];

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
          <PhoneFrame topBarTitle="Tambah Transaksi" showCloseIcon hideBottomNav>
            {/* Ketik Cepat Outlined Box */}
            <div style={{ position: "relative", marginTop: 10, marginBottom: 14 }}>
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
                  height: 82,
                  borderRadius: 20,
                  border: `2px solid ${micActive ? PIECER_COLORS.mint : PIECER_COLORS.white}`,
                  padding: "0 22px",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  backgroundColor: micActive ? "rgba(52, 211, 153, 0.06)" : "transparent",
                }}
              >
                <span style={{ fontSize: 23, fontWeight: 500, color: PIECER_COLORS.white }}>
                  {typedText || (
                    <span style={{ color: PIECER_COLORS.stone }}>
                      ketik transaksi atau ucapkan...
                    </span>
                  )}
                  {frame >= 65 && frame < 165 && frame % 16 < 9 && (
                    <span style={{ color: PIECER_COLORS.mint }}>|</span>
                  )}
                </span>

                {/* Mic icon */}
                <div
                  style={{
                    width: 48,
                    height: 48,
                    borderRadius: "50%",
                    backgroundColor: micActive ? "rgba(52, 211, 153, 0.2)" : "transparent",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                  }}
                >
                  <svg width="26" height="26" viewBox="0 0 24 24" fill="none">
                    <rect
                      x="9"
                      y="2"
                      width="6"
                      height="11"
                      rx="3"
                      stroke={micActive ? PIECER_COLORS.mint : PIECER_COLORS.white}
                      strokeWidth="2.2"
                    />
                    <path
                      d="M5 10C5 13.866 8.134 17 12 17C15.866 17 19 13.866 19 10M12 17V21M8 21H16"
                      stroke={micActive ? PIECER_COLORS.mint : PIECER_COLORS.white}
                      strokeWidth="2.2"
                      strokeLinecap="round"
                    />
                  </svg>
                </div>
              </div>
            </div>

            {/* Info pill */}
            <div
              style={{
                padding: "14px 20px",
                borderRadius: 16,
                backgroundColor: PIECER_COLORS.charcoal,
                color: autoFilled ? PIECER_COLORS.mint : PIECER_COLORS.mist,
                fontSize: 18,
                fontWeight: 500,
                marginBottom: 22,
              }}
            >
              {autoFilled
                ? "Terdeteksi otomatis: Jajan • Rp25.000 • GoPay"
                : "Ketik nominal & dompet, otomatis terisi"}
            </div>

            {/* Segmented Control */}
            <div style={{ display: "flex", gap: 12, marginBottom: 34 }}>
              {["Pengeluaran", "Pemasukan", "Transfer"].map((tab, idx) => (
                <div
                  key={tab}
                  style={{
                    flex: 1,
                    height: 50,
                    borderRadius: 999,
                    backgroundColor: idx === 0 ? PIECER_COLORS.white : PIECER_COLORS.charcoal,
                    border: "1px solid rgba(255,255,255,0.08)",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontSize: 19,
                    fontWeight: 700,
                    color: idx === 0 ? PIECER_COLORS.ink : PIECER_COLORS.mist,
                  }}
                >
                  {tab}
                </div>
              ))}
            </div>

            {/* Nominal */}
            <div
              style={{
                textAlign: "center",
                fontSize: 64,
                fontWeight: 800,
                color: PIECER_COLORS.coral,
                marginBottom: 30,
                letterSpacing: "-0.02em",
              }}
            >
              {autoFilled ? "Rp25.000" : "Rp0"}
            </div>

            {/* Kategori */}
            <div style={{ fontSize: 18, color: PIECER_COLORS.stone, marginBottom: 12 }}>
              Kategori
            </div>
            <div style={{ display: "flex", gap: 12, marginBottom: 24 }}>
              {["Jajan", "Belanja", "Tagihan", "Hiburan"].map((kat, idx) => {
                const active = autoFilled && idx === 0;
                return (
                  <div
                    key={kat}
                    style={{
                      padding: "12px 22px",
                      borderRadius: 999,
                      backgroundColor: active ? PIECER_COLORS.white : PIECER_COLORS.charcoal,
                      border: "1px solid rgba(255,255,255,0.1)",
                      color: active ? PIECER_COLORS.ink : PIECER_COLORS.mist,
                      fontSize: 19,
                      fontWeight: 700,
                    }}
                  >
                    {kat}
                  </div>
                );
              })}
            </div>

            {/* Dompet */}
            <div style={{ fontSize: 18, color: PIECER_COLORS.stone, marginBottom: 12 }}>
              Dompet
            </div>
            <div style={{ display: "flex", gap: 12, marginBottom: 26 }}>
              {["Cash", "GoPay"].map((w, idx) => {
                const active = autoFilled && idx === 1;
                return (
                  <div
                    key={w}
                    style={{
                      padding: "12px 26px",
                      borderRadius: 999,
                      backgroundColor: active ? PIECER_COLORS.white : PIECER_COLORS.charcoal,
                      border: "1px solid rgba(255,255,255,0.1)",
                      color: active ? PIECER_COLORS.ink : PIECER_COLORS.mist,
                      fontSize: 19,
                      fontWeight: 700,
                    }}
                  >
                    {w}
                  </div>
                );
              })}
            </div>

            {/* Numpad */}
            <div style={{ display: "flex", flexDirection: "column", gap: 12, marginBottom: 24 }}>
              {numpad.map((row, rIdx) => (
                <div key={rIdx} style={{ display: "flex", gap: 12 }}>
                  {row.map((key) => (
                    <div
                      key={key}
                      style={{
                        flex: 1,
                        height: 84,
                        borderRadius: 22,
                        backgroundColor: PIECER_COLORS.charcoal,
                        border: "1px solid rgba(255,255,255,0.06)",
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        fontSize: 28,
                        fontWeight: 700,
                        color: PIECER_COLORS.white,
                      }}
                    >
                      {key}
                    </div>
                  ))}
                </div>
              ))}
            </div>

            {/* Simpan Button */}
            <div
              style={{
                height: 76,
                borderRadius: 24,
                backgroundColor: saved ? PIECER_COLORS.mint : PIECER_COLORS.white,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontSize: 24,
                fontWeight: 800,
                color: PIECER_COLORS.ink,
                transform:
                  frame >= clickFrame && frame <= clickFrame + 6 ? "scale(0.97)" : "scale(1)",
              }}
            >
              {saved ? "Tersimpan!" : "Simpan"}
            </div>
          </PhoneFrame>
        </div>
      </AbsoluteFill>

      {/* Cursor & Ripple outside zoom wrapper so coordinates stay screen-exact */}
      <ClickRipple x={540} y={1356} clickFrame={clickFrame} />
      <MouseCursor x={cursorX} y={cursorY} clickFrame={clickFrame} opacity={cursorOpacity} />
    </AbsoluteFill>
  );
};
