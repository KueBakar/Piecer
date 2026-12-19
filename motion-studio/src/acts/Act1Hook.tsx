import React from "react";
import { AbsoluteFill, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../theme";

export const Act1Hook: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const cardEnter = spring({ frame, fps, config: APPLE_SPRING });
  const modalEnter = spring({ frame: Math.max(0, frame - 55), fps, config: APPLE_SPRING });
  const adBannerEnter = spring({ frame: Math.max(0, frame - 108), fps, config: APPLE_SPRING });

  const cardY = interpolate(cardEnter, [0, 1], [60, 0]);
  const modalScale = interpolate(modalEnter, [0, 1], [0.88, 1]);
  const adY = interpolate(adBannerEnter, [0, 1], [120, 0]);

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
      {/* Headline tag */}
      <div
        style={{
          marginBottom: 28,
          padding: "10px 22px",
          borderRadius: 999,
          backgroundColor: "rgba(248, 113, 113, 0.14)",
          border: "1px solid rgba(248, 113, 113, 0.38)",
          color: PIECER_COLORS.coral,
          fontSize: 22,
          fontWeight: 700,
          letterSpacing: "0.04em",
          opacity: cardEnter,
        }}
      >
        MASALAH APP KEUANGAN BIASA
      </div>

      {/* Bloated Generic Finance App Window */}
      <div
        style={{
          width: 820,
          borderRadius: 36,
          backgroundColor: PIECER_COLORS.charcoal,
          border: "1.5px solid rgba(255,255,255,0.12)",
          boxShadow: "0 36px 90px rgba(0,0,0,0.75)",
          overflow: "hidden",
          transform: `translateY(${cardY}px)`,
          opacity: cardEnter,
          position: "relative",
        }}
      >
        {/* App Header */}
        <div
          style={{
            padding: "24px 32px",
            borderBottom: "1px solid rgba(255,255,255,0.08)",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
          }}
        >
          <span style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.mist }}>
            DompetCloud Pro
          </span>
          <span
            style={{
              fontSize: 16,
              fontWeight: 700,
              color: PIECER_COLORS.amber,
              backgroundColor: "rgba(251, 191, 36, 0.14)",
              padding: "6px 14px",
              borderRadius: 999,
            }}
          >
            UPGRADE VIP
          </span>
        </div>

        {/* Fake blurred background content */}
        <div style={{ padding: "36px 32px 48px", opacity: 0.35 }}>
          <div style={{ fontSize: 18, color: PIECER_COLORS.stone, marginBottom: 10 }}>
            Saldo Bulan Ini
          </div>
          <div style={{ fontSize: 44, fontWeight: 800, color: PIECER_COLORS.white, marginBottom: 28 }}>
            Rp •••••••
          </div>
          <div
            style={{
              height: 92,
              borderRadius: 20,
              backgroundColor: PIECER_COLORS.graphite,
              marginBottom: 16,
            }}
          />
          <div
            style={{
              height: 92,
              borderRadius: 20,
              backgroundColor: PIECER_COLORS.graphite,
            }}
          />
        </div>

        {/* Blocking Login Wall Overlay (appears frame 55) */}
        {frame >= 55 && (
          <div
            style={{
              position: "absolute",
              inset: "74px 28px 110px",
              borderRadius: 28,
              backgroundColor: "#141416",
              border: `1.5px solid rgba(248, 113, 113, 0.45)`,
              boxShadow: "0 24px 60px rgba(0,0,0,0.85)",
              padding: "36px 34px",
              display: "flex",
              flexDirection: "column",
              justifyContent: "center",
              transform: `scale(${modalScale})`,
              opacity: modalEnter,
            }}
          >
            <div
              style={{
                fontSize: 30,
                fontWeight: 800,
                color: PIECER_COLORS.white,
                marginBottom: 10,
              }}
            >
              Masuk atau Daftar Akun Dulu
            </div>
            <div
              style={{
                fontSize: 20,
                color: PIECER_COLORS.stone,
                marginBottom: 26,
                lineHeight: 1.4,
              }}
            >
              Wajib verifikasi email, nomor HP, dan sinkronisasi cloud sebelum mencatat.
            </div>
            <div
              style={{
                height: 58,
                borderRadius: 16,
                backgroundColor: PIECER_COLORS.graphite,
                border: "1px solid rgba(255,255,255,0.1)",
                display: "flex",
                alignItems: "center",
                padding: "0 20px",
                color: PIECER_COLORS.stone,
                fontSize: 19,
                marginBottom: 14,
              }}
            >
              email@kamu.com
            </div>
            <div
              style={{
                height: 58,
                borderRadius: 16,
                backgroundColor: PIECER_COLORS.coral,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                color: PIECER_COLORS.ink,
                fontSize: 20,
                fontWeight: 800,
              }}
            >
              Login untuk Lanjut
            </div>
          </div>
        )}

        {/* Intrusive Ad Banner (appears frame 108) */}
        <div
          style={{
            margin: "0 24px 24px",
            height: 84,
            borderRadius: 20,
            backgroundColor: "rgba(248, 113, 113, 0.16)",
            border: "1.5px solid rgba(248, 113, 113, 0.5)",
            padding: "0 24px",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            transform: `translateY(${adY}px)`,
            opacity: adBannerEnter,
          }}
        >
          <div>
            <div style={{ fontSize: 14, fontWeight: 700, color: PIECER_COLORS.coral }}>
              IKLAN VIDEO • 00:30
            </div>
            <div style={{ fontSize: 20, fontWeight: 700, color: PIECER_COLORS.white }}>
              Tonton iklan dulu atau bayar langganan!
            </div>
          </div>
          <div
            style={{
              padding: "10px 18px",
              borderRadius: 12,
              backgroundColor: PIECER_COLORS.coral,
              color: PIECER_COLORS.ink,
              fontSize: 16,
              fontWeight: 800,
            }}
          >
            SKIP 28s
          </div>
        </div>
      </div>
    </AbsoluteFill>
  );
};
