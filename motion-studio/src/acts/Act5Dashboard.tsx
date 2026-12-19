import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { PhoneFrame } from "../components/PhoneFrame";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../theme";

export const Act5Dashboard: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });
  const ringProgress = interpolate(frame, [95, 195], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  // Focal zoom 1.12x onto Boleh Jajan & Pieces (frames 90..250)
  const zoomIn = interpolate(frame, [85, 110], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomOut = interpolate(frame, [245, 270], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const camScale = 1 + (zoomIn - zoomOut) * 0.12;
  const camY = -(zoomIn - zoomOut) * 90;

  const circumference = 2 * Math.PI * 58;
  const strokeDashoffset = circumference * (1 - 0.78 * ringProgress);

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
        <PhoneFrame activeTab="home">
          {/* Greeting row */}
          <div
            style={{
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              marginTop: 8,
              marginBottom: 24,
            }}
          >
            <span style={{ fontSize: 34, fontWeight: 800, color: PIECER_COLORS.white }}>
              Selamat malam
            </span>
            <div
              style={{
                width: 58,
                height: 58,
                borderRadius: "50%",
                backgroundColor: PIECER_COLORS.charcoal,
                border: "1px solid rgba(255,255,255,0.1)",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
              }}
            >
              <svg width="26" height="26" viewBox="0 0 24 24" fill="none">
                <path
                  d="M2 12C4.5 7 8 5 12 5C16 5 19.5 7 22 12C19.5 17 16 19 12 19C8 19 4.5 17 2 12Z"
                  stroke={PIECER_COLORS.white}
                  strokeWidth="2"
                />
                <circle cx="12" cy="12" r="3" fill={PIECER_COLORS.white} />
              </svg>
            </div>
          </div>

          {/* Card 1: Total Saldo */}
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
              Total Saldo
            </div>
            <div
              style={{
                fontSize: 54,
                fontWeight: 800,
                color: PIECER_COLORS.white,
                marginBottom: 26,
                letterSpacing: "-0.02em",
              }}
            >
              Rp1.450.000
            </div>
            <div style={{ display: "flex", justifyContent: "space-between" }}>
              <div>
                <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginBottom: 6 }}>
                  Pemasukan bulan ini
                </div>
                <div style={{ fontSize: 26, fontWeight: 700, color: PIECER_COLORS.mint }}>
                  Rp3.500.000
                </div>
              </div>
              <div>
                <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginBottom: 6 }}>
                  Pengeluaran bulan ini
                </div>
                <div style={{ fontSize: 26, fontWeight: 700, color: PIECER_COLORS.coral }}>
                  Rp2.050.000
                </div>
              </div>
            </div>
          </div>

          {/* Card 2: Boleh Jajan Hari Ini */}
          <div
            style={{
              borderRadius: 30,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.08)",
              padding: "28px 30px",
              marginBottom: 20,
            }}
          >
            <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 10 }}>
              Boleh Jajan Hari Ini
            </div>
            <div
              style={{
                fontSize: 48,
                fontWeight: 800,
                color: PIECER_COLORS.mint,
                marginBottom: 8,
              }}
            >
              Rp53.700
            </div>
            <div style={{ fontSize: 18, color: PIECER_COLORS.stone }}>
              27 hari tersisa bulan ini
            </div>
          </div>

          {/* Card 3: Pieces */}
          <div
            style={{
              borderRadius: 30,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.08)",
              padding: "28px 30px",
              marginBottom: 24,
              display: "flex",
              alignItems: "center",
              gap: 32,
            }}
          >
            <svg width="144" height="144" viewBox="0 0 144 144" style={{ flexShrink: 0 }}>
              <circle
                cx="72"
                cy="72"
                r="58"
                fill="none"
                stroke={PIECER_COLORS.graphite}
                strokeWidth="16"
              />
              <circle
                cx="72"
                cy="72"
                r="58"
                fill="none"
                stroke={PIECER_COLORS.mint}
                strokeWidth="16"
                strokeLinecap="round"
                strokeDasharray={circumference}
                strokeDashoffset={strokeDashoffset}
                transform="rotate(-90 72 72)"
              />
            </svg>
            <div style={{ flex: 1 }}>
              <div style={{ fontSize: 26, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 14 }}>
                Pieces
              </div>
              <div style={{ display: "flex", justifyContent: "space-between", marginBottom: 8 }}>
                <span style={{ fontSize: 20, color: PIECER_COLORS.stone }}>Keinginan</span>
                <span style={{ fontSize: 20, fontWeight: 700, color: PIECER_COLORS.coral }}>
                  Rp320.000
                </span>
              </div>
              <div style={{ display: "flex", justifyContent: "space-between" }}>
                <span style={{ fontSize: 20, color: PIECER_COLORS.stone }}>Tabungan</span>
                <span style={{ fontSize: 20, fontWeight: 700, color: PIECER_COLORS.mint }}>
                  Rp1.130.000
                </span>
              </div>
            </div>
          </div>

          {/* Insight */}
          <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 14 }}>
            Insight
          </div>
          <div
            style={{
              borderRadius: 26,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.08)",
              padding: "22px 26px",
            }}
          >
            <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginBottom: 6 }}>
              Catatan Rutin
            </div>
            <div style={{ fontSize: 21, fontWeight: 600, color: PIECER_COLORS.snow, lineHeight: 1.35 }}>
              Kamu sudah mencatat transaksi 7 hari berturut-turut.
            </div>
          </div>
        </PhoneFrame>
      </div>
    </AbsoluteFill>
  );
};
