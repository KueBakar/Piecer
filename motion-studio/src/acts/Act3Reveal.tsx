import React from "react";
import { AbsoluteFill, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { PiecerLogo } from "../components/PiecerLogo";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../theme";

export const Act3Reveal: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const logoSpring = spring({ frame: Math.max(0, frame - 8), fps, config: APPLE_SPRING });
  const titleSpring = spring({ frame: Math.max(0, frame - 24), fps, config: APPLE_SPRING });
  const taglineSpring = spring({ frame: Math.max(0, frame - 265), fps, config: APPLE_SPRING });

  const sliceOffset = interpolate(logoSpring, [0, 1], [18, 0]);

  const badges = [
    { label: "100% Gratis", delay: 110, accent: PIECER_COLORS.mint },
    { label: "Offline-First", delay: 165, accent: PIECER_COLORS.mint },
    { label: "Tanpa Iklan", delay: 205, accent: PIECER_COLORS.white },
    { label: "Tanpa Akun", delay: 235, accent: PIECER_COLORS.white },
  ];

  return (
    <AbsoluteFill
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        justifyContent: "center",
        padding: "160px 64px 200px",
        fontFamily: FONT_SANS,
      }}
    >
      {/* Official PIECER Logo Reveal */}
      <div
        style={{
          transform: `scale(${interpolate(logoSpring, [0, 1], [0.7, 1])})`,
          opacity: logoSpring,
          marginBottom: 34,
        }}
      >
        <PiecerLogo size={184} sliceOffset={sliceOffset} />
      </div>

      {/* App Name */}
      <div
        style={{
          fontSize: 78,
          fontWeight: 800,
          color: PIECER_COLORS.white,
          letterSpacing: "0.08em",
          marginBottom: 14,
          opacity: titleSpring,
          transform: `translateY(${interpolate(titleSpring, [0, 1], [24, 0])}px)`,
        }}
      >
        PIECER
      </div>

      <div
        style={{
          fontSize: 28,
          fontWeight: 500,
          color: PIECER_COLORS.stone,
          marginBottom: 48,
          opacity: titleSpring,
        }}
      >
        Pencatat Keuangan Android Native
      </div>

      {/* 2x2 Feature Pills Grid */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: "1fr 1fr",
          gap: 18,
          width: 720,
          marginBottom: 48,
        }}
      >
        {badges.map((b, i) => {
          const s = spring({
            frame: Math.max(0, frame - b.delay),
            fps,
            config: APPLE_SPRING,
          });
          return (
            <div
              key={i}
              style={{
                padding: "22px 26px",
                borderRadius: 24,
                backgroundColor: PIECER_COLORS.charcoal,
                border: `1.5px solid ${
                  b.accent === PIECER_COLORS.mint
                    ? "rgba(52, 211, 153, 0.42)"
                    : "rgba(255,255,255,0.14)"
                }`,
                display: "flex",
                alignItems: "center",
                gap: 14,
                opacity: s,
                transform: `scale(${interpolate(s, [0, 1], [0.88, 1])})`,
              }}
            >
              <div
                style={{
                  width: 12,
                  height: 12,
                  borderRadius: "50%",
                  backgroundColor: b.accent,
                  flexShrink: 0,
                }}
              />
              <span
                style={{
                  fontSize: 25,
                  fontWeight: 700,
                  color: PIECER_COLORS.white,
                }}
              >
                {b.label}
              </span>
            </div>
          );
        })}
      </div>

      {/* Core Privacy Tagline */}
      <div
        style={{
          padding: "20px 36px",
          borderRadius: 999,
          backgroundColor: "rgba(52, 211, 153, 0.12)",
          border: "1.5px solid rgba(52, 211, 153, 0.45)",
          opacity: taglineSpring,
          transform: `translateY(${interpolate(taglineSpring, [0, 1], [20, 0])}px)`,
        }}
      >
        <span
          style={{
            fontSize: 30,
            fontWeight: 800,
            color: PIECER_COLORS.mint,
          }}
        >
          Datamu tinggal di HP-mu.
        </span>
      </div>
    </AbsoluteFill>
  );
};
