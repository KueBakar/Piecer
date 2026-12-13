import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { ClickRipple, MouseCursor } from "../components/CursorAndRipple";
import { PiecerLogo } from "../components/PiecerLogo";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../theme";

export const Act7Closing: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const logoSpring = spring({ frame: Math.max(0, frame - 6), fps, config: APPLE_SPRING });
  const textSpring = spring({ frame: Math.max(0, frame - 22), fps, config: APPLE_SPRING });
  const ctaSpring = spring({ frame: Math.max(0, frame - 55), fps, config: APPLE_SPRING });

  const clickFrame = 142; // Global frame 1770 -> "Klik link di komentar!"
  const clicked = frame >= clickFrame + 2;

  const cursorOpacity = interpolate(frame, [95, 108], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });
  const cursorX = interpolate(frame, [95, 132], [790, 540], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });
  const cursorY = interpolate(frame, [95, 132], [1380, 1152], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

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
      <div
        style={{
          transform: `scale(${interpolate(logoSpring, [0, 1], [0.75, 1])})`,
          opacity: logoSpring,
          marginBottom: 32,
        }}
      >
        <PiecerLogo size={172} />
      </div>

      <div
        style={{
          fontSize: 56,
          fontWeight: 800,
          color: PIECER_COLORS.white,
          textAlign: "center",
          lineHeight: 1.15,
          letterSpacing: "-0.02em",
          marginBottom: 18,
          opacity: textSpring,
          transform: `translateY(${interpolate(textSpring, [0, 1], [24, 0])}px)`,
        }}
      >
        Rapikan Keuanganmu
        <br />
        <span style={{ color: PIECER_COLORS.mint }}>Tanpa Drama.</span>
      </div>

      <div
        style={{
          fontSize: 24,
          fontWeight: 500,
          color: PIECER_COLORS.stone,
          marginBottom: 56,
          opacity: textSpring,
        }}
      >
        Gratis • Offline-First • Tanpa Iklan • @0_qih
      </div>

      {/* CTA Button at (540, 1210) */}
      <div
        style={{
          padding: "26px 56px",
          borderRadius: 999,
          backgroundColor: clicked ? PIECER_COLORS.mint : PIECER_COLORS.white,
          boxShadow: "0 20px 60px rgba(255, 255, 255, 0.16)",
          opacity: ctaSpring,
          transform: `scale(${
            frame >= clickFrame && frame <= clickFrame + 6
              ? 0.94
              : interpolate(ctaSpring, [0, 1], [0.88, 1])
          })`,
        }}
      >
        <span
          style={{
            fontSize: 30,
            fontWeight: 800,
            color: PIECER_COLORS.ink,
          }}
        >
          Klik link di komentar
        </span>
      </div>

      <ClickRipple x={540} y={1152} clickFrame={clickFrame} />
      <MouseCursor x={cursorX} y={cursorY} clickFrame={clickFrame} opacity={cursorOpacity} />
    </AbsoluteFill>
  );
};
