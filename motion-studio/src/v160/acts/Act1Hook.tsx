import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../../theme";
import { PhoneFrameV160 } from "../PhoneFrameV160";

export const Act1Hook: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const badgeSpring = spring({ frame, fps, config: APPLE_SPRING });
  const titleSpring = spring({ frame: Math.max(0, frame - 6), fps, config: APPLE_SPRING });
  const phoneSpring = spring({ frame: Math.max(0, frame - 78), fps, config: APPLE_SPRING });

  const highlights = [
    { label: "Pil Melayang", color: PIECER_COLORS.white, delay: 20 },
    { label: "Kartu Dompet", color: PIECER_COLORS.mint, delay: 34 },
    { label: "Ketik Pintar", color: PIECER_COLORS.sky, delay: 48 },
  ];

  // Smooth zoom push once the phone enters
  const zoomT = interpolate(frame, [95, 220], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.cubic),
  });
  const phoneScale = 0.82 + zoomT * 0.06;
  const phoneY = interpolate(phoneSpring, [0, 1], [340, 260]);

  return (
    <AbsoluteFill
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        fontFamily: FONT_SANS,
        paddingTop: 150,
      }}
    >
      {/* Top Version Badge (No logo icon, clean typography) */}
      <div
        style={{
          padding: "10px 26px",
          borderRadius: 999,
          backgroundColor: "rgba(52, 211, 153, 0.14)",
          border: "1.5px solid rgba(52, 211, 153, 0.42)",
          color: PIECER_COLORS.mint,
          fontSize: 22,
          fontWeight: 800,
          letterSpacing: "0.08em",
          marginBottom: 24,
          opacity: badgeSpring,
          transform: `translateY(${interpolate(badgeSpring, [0, 1], [24, 0])}px)`,
        }}
      >
        UPDATE RESMI • OFFLINE-FIRST
      </div>

      {/* Hero Title */}
      <div
        style={{
          textAlign: "center",
          opacity: titleSpring,
          transform: `translateY(${interpolate(titleSpring, [0, 1], [30, 0])}px)`,
          marginBottom: 26,
        }}
      >
        <div
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: 20,
          }}
        >
          <span
            style={{
              fontSize: 92,
              fontWeight: 800,
              color: PIECER_COLORS.white,
              letterSpacing: "-0.03em",
              lineHeight: 1,
            }}
          >
            PIECER
          </span>
          <span
            style={{
              fontSize: 42,
              fontWeight: 800,
              color: PIECER_COLORS.ink,
              backgroundColor: PIECER_COLORS.mint,
              padding: "10px 24px",
              borderRadius: 20,
              letterSpacing: "-0.02em",
            }}
          >
            v1.6.0
          </span>
        </div>
        <div
          style={{
            fontSize: 32,
            fontWeight: 600,
            color: PIECER_COLORS.mist,
            marginTop: 18,
          }}
        >
          Nyatet keuangan jauh lebih cepat & mulus
        </div>
      </div>

      {/* 3 Sequential Feature Pills */}
      <div
        style={{
          display: "flex",
          gap: 14,
          marginBottom: 20,
        }}
      >
        {highlights.map((h) => {
          const sp = spring({ frame: Math.max(0, frame - h.delay), fps, config: APPLE_SPRING });
          return (
            <div
              key={h.label}
              style={{
                padding: "12px 22px",
                borderRadius: 16,
                backgroundColor: PIECER_COLORS.charcoal,
                border: "1.5px solid rgba(255,255,255,0.12)",
                color: h.color,
                fontSize: 22,
                fontWeight: 700,
                opacity: sp,
                transform: `scale(${interpolate(sp, [0, 1], [0.84, 1])})`,
              }}
            >
              {h.label}
            </div>
          );
        })}
      </div>

      {/* Phone Preview Sliding Up */}
      <div
        style={{
          position: "absolute",
          top: 390,
          opacity: phoneSpring,
          transform: `translateY(${phoneY - 260}px) scale(${phoneScale})`,
          transformOrigin: "top center",
        }}
      >
        <PhoneFrameV160 activeTabIndex={0}>
          <div
            style={{
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              marginTop: 6,
              marginBottom: 20,
            }}
          >
            <span style={{ fontSize: 32, fontWeight: 800, color: PIECER_COLORS.white }}>
              Selamat pagi
            </span>
            <div
              style={{
                padding: "8px 18px",
                borderRadius: 999,
                backgroundColor: "rgba(52, 211, 153, 0.14)",
                border: "1px solid rgba(52, 211, 153, 0.4)",
                color: PIECER_COLORS.mint,
                fontSize: 18,
                fontWeight: 700,
              }}
            >
              120ms Transisi Ringan
            </div>
          </div>

          {/* Wallet Stack Preview */}
          <div style={{ position: "relative", paddingTop: 22, marginBottom: 22 }}>
            <div
              style={{
                position: "absolute",
                top: 0,
                left: 36,
                right: 36,
                height: 44,
                borderRadius: 24,
                backgroundColor: "#242427",
                border: "1px solid rgba(255,255,255,0.08)",
              }}
            />
            <div
              style={{
                position: "absolute",
                top: 10,
                left: 18,
                right: 18,
                height: 44,
                borderRadius: 24,
                backgroundColor: "#1E1E21",
                border: "1px solid rgba(255,255,255,0.1)",
              }}
            />
            <div
              style={{
                position: "relative",
                borderRadius: 28,
                backgroundColor: PIECER_COLORS.charcoal,
                border: "1.5px solid rgba(255,255,255,0.14)",
                padding: "26px 28px",
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: 14, marginBottom: 14 }}>
                <div
                  style={{
                    width: 42,
                    height: 42,
                    borderRadius: "50%",
                    backgroundColor: PIECER_COLORS.graphite,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                  }}
                >
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none">
                    <rect x="3" y="6" width="18" height="13" rx="3" stroke={PIECER_COLORS.white} strokeWidth="2" />
                    <path d="M16 12H21" stroke={PIECER_COLORS.white} strokeWidth="2" strokeLinecap="round" />
                  </svg>
                </div>
                <span style={{ fontSize: 22, fontWeight: 700, color: PIECER_COLORS.white }}>
                  Semua dompet
                </span>
              </div>
              <div
                style={{
                  fontSize: 52,
                  fontWeight: 800,
                  color: PIECER_COLORS.white,
                  letterSpacing: "-0.02em",
                  marginBottom: 18,
                }}
              >
                Rp3.373.000
              </div>
              <div style={{ display: "flex", justifyContent: "space-between" }}>
                <div>
                  <div style={{ fontSize: 16, color: PIECER_COLORS.stone }}>Pemasukan siklus ini</div>
                  <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.mint, marginTop: 4 }}>
                    Rp2.826.000
                  </div>
                </div>
                <div>
                  <div style={{ fontSize: 16, color: PIECER_COLORS.stone }}>Pengeluaran siklus ini</div>
                  <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.coral, marginTop: 4 }}>
                    Rp57.000
                  </div>
                </div>
              </div>
            </div>
          </div>

          {/* Boleh Jajan Hari Ini */}
          <div
            style={{
              borderRadius: 26,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.09)",
              padding: "24px 28px",
              marginBottom: 20,
            }}
          >
            <div style={{ fontSize: 20, fontWeight: 600, color: PIECER_COLORS.white, marginBottom: 8 }}>
              Boleh Jajan Hari Ini
            </div>
            <div style={{ fontSize: 44, fontWeight: 800, color: PIECER_COLORS.mint }}>
              Rp185.866
            </div>
            <div style={{ fontSize: 16, color: PIECER_COLORS.stone, marginTop: 6 }}>
              15 hari tersisa bulan ini
            </div>
          </div>
        </PhoneFrameV160>
      </div>
    </AbsoluteFill>
  );
};
