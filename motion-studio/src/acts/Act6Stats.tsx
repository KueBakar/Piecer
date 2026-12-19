import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { PhoneFrame } from "../components/PhoneFrame";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../theme";

export const Act6Stats: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });
  const chartProg = interpolate(frame, [75, 175], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  // Focal zoom 1.12x onto Donut Chart
  const zoomIn = interpolate(frame, [80, 106], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomOut = interpolate(frame, [240, 266], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const camScale = 1 + (zoomIn - zoomOut) * 0.12;
  const camY = -(zoomIn - zoomOut) * 120;

  const r = 86;
  const circ = 2 * Math.PI * r;
  const segments = [
    { label: "Tagihan", val: "Rp1.025.000", pct: 50, color: PIECER_COLORS.coral },
    { label: "Belanja", val: "Rp470.000", pct: 23, color: PIECER_COLORS.amber },
    { label: "Jajan", val: "Rp370.000", pct: 18, color: PIECER_COLORS.mint },
    { label: "Infaq Jumaat", val: "Rp185.000", pct: 9, color: PIECER_COLORS.white },
  ];

  let accPct = 0;

  return (
    <AbsoluteFill
      style={{
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        fontFamily: FONT_SANS,
        transform: `translate3d(0, ${camY.toFixed(1)}px, 0) scale(${camScale.toFixed(4)})`,
      }}
    >
      <div
        style={{
          transform: `translateY(${interpolate(enterSpring, [0, 1], [40, 0])}px)`,
          opacity: enterSpring,
        }}
      >
        <PhoneFrame activeTab="statistik">
          <div style={{ fontSize: 34, fontWeight: 800, color: PIECER_COLORS.white, marginBottom: 22 }}>
            Statistik
          </div>

          {/* Period Pills */}
          <div style={{ display: "flex", gap: 14, marginBottom: 24 }}>
            {["Minggu ini", "Bulan ini", "Tahun ini"].map((p, idx) => (
              <div
                key={p}
                style={{
                  padding: "12px 24px",
                  borderRadius: 999,
                  backgroundColor: idx === 1 ? PIECER_COLORS.white : PIECER_COLORS.charcoal,
                  border: "1px solid rgba(255,255,255,0.08)",
                  color: idx === 1 ? PIECER_COLORS.ink : PIECER_COLORS.mist,
                  fontSize: 19,
                  fontWeight: 700,
                }}
              >
                {p}
              </div>
            ))}
          </div>

          {/* Month selector */}
          <div
            style={{
              height: 82,
              borderRadius: 26,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.08)",
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              padding: "0 34px",
              marginBottom: 20,
              fontSize: 22,
              fontWeight: 700,
              color: PIECER_COLORS.white,
            }}
          >
            <span style={{ color: PIECER_COLORS.stone }}>‹</span>
            <span>Des 2026</span>
            <span style={{ color: PIECER_COLORS.stone }}>›</span>
          </div>

          {/* Selisih Periode Ini */}
          <div
            style={{
              borderRadius: 30,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.08)",
              padding: "28px 30px",
              marginBottom: 20,
            }}
          >
            <div style={{ fontSize: 19, color: PIECER_COLORS.stone, marginBottom: 8 }}>
              Selisih Periode Ini
            </div>
            <div style={{ fontSize: 52, fontWeight: 800, color: PIECER_COLORS.mint, marginBottom: 22 }}>
              +Rp1.450.000
            </div>
            <div style={{ display: "flex", justifyContent: "space-between", marginBottom: 16 }}>
              <div>
                <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginBottom: 4 }}>
                  Pemasukan
                </div>
                <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.mint }}>
                  Rp3.500.000
                </div>
              </div>
              <div>
                <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginBottom: 4 }}>
                  Pengeluaran
                </div>
                <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.coral }}>
                  Rp2.050.000
                </div>
              </div>
            </div>
            <div style={{ fontSize: 18, color: PIECER_COLORS.mint, fontWeight: 600 }}>
              ↓ 18% lebih hemat dibanding bulan lalu
            </div>
          </div>

          {/* Pengeluaran per Kategori */}
          <div
            style={{
              borderRadius: 30,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.08)",
              padding: "28px 30px",
              flex: 1,
            }}
          >
            <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 24 }}>
              Pengeluaran per Kategori
            </div>
            <div style={{ display: "flex", alignItems: "center", gap: 28 }}>
              <div style={{ position: "relative", width: 220, height: 220, flexShrink: 0 }}>
                <svg width="220" height="220" viewBox="0 0 220 220">
                  {segments.map((seg) => {
                    const segLen = (seg.pct / 100) * circ * chartProg;
                    const rot = (accPct / 100) * 360 - 90;
                    accPct += seg.pct;
                    return (
                      <circle
                        key={seg.label}
                        cx="110"
                        cy="110"
                        r={r}
                        fill="none"
                        stroke={seg.color}
                        strokeWidth="26"
                        strokeDasharray={`${segLen} ${circ}`}
                        transform={`rotate(${rot} 110 110)`}
                      />
                    );
                  })}
                </svg>
                <div
                  style={{
                    position: "absolute",
                    inset: 0,
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    justifyContent: "center",
                  }}
                >
                  <span style={{ fontSize: 15, color: PIECER_COLORS.stone }}>Total</span>
                  <span style={{ fontSize: 18, fontWeight: 800, color: PIECER_COLORS.white }}>
                    Rp2.050.000
                  </span>
                </div>
              </div>

              <div style={{ flex: 1, display: "flex", flexDirection: "column", gap: 16 }}>
                {segments.map((seg) => (
                  <div
                    key={seg.label}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "space-between",
                      fontSize: 18,
                    }}
                  >
                    <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                      <div
                        style={{
                          width: 12,
                          height: 12,
                          borderRadius: "50%",
                          backgroundColor: seg.color,
                        }}
                      />
                      <span style={{ color: PIECER_COLORS.mist, fontWeight: 600 }}>
                        {seg.label}
                      </span>
                    </div>
                    <span style={{ color: PIECER_COLORS.stone, fontWeight: 600 }}>
                      {seg.pct}%
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </PhoneFrame>
      </div>
    </AbsoluteFill>
  );
};
