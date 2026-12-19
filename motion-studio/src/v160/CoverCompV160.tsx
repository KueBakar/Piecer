import React from "react";
import { AbsoluteFill } from "remotion";
import { PersistentStudioBackdrop } from "../components/PersistentStudioBackdrop";
import { FONT_SANS, PIECER_COLORS } from "../theme";

export const CoverCompV160: React.FC = () => {
  return (
    <AbsoluteFill style={{ fontFamily: FONT_SANS }}>
      <PersistentStudioBackdrop
        glowColor="rgba(52, 211, 153, 0.2)"
        glowSecondary="rgba(96, 165, 250, 0.08)"
      />

      {/* Grid-safe center container: 920x960 (safe for 9:16, 4:5, and 1:1 TikTok grid!) */}
      <AbsoluteFill
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        <div
          style={{
            width: 920,
            height: 940,
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            textAlign: "center",
            padding: "36px 40px",
          }}
        >
          {/* Version Pill (No logo icon, no username) */}
          <div
            style={{
              padding: "11px 28px",
              borderRadius: 999,
              backgroundColor: "rgba(52, 211, 153, 0.14)",
              border: "1.5px solid rgba(52, 211, 153, 0.48)",
              color: PIECER_COLORS.mint,
              fontSize: 25,
              fontWeight: 800,
              letterSpacing: "0.08em",
              marginBottom: 28,
            }}
          >
            UPDATE TERBARU • v1.6.0
          </div>

          {/* Bold Typography Hero */}
          <div
            style={{
              fontSize: 88,
              fontWeight: 800,
              color: PIECER_COLORS.white,
              lineHeight: 1.06,
              letterSpacing: "-0.03em",
              marginBottom: 22,
            }}
          >
            PIECER <span style={{ color: PIECER_COLORS.mint }}>v1.6.0</span>
          </div>

          <div
            style={{
              fontSize: 34,
              fontWeight: 600,
              color: PIECER_COLORS.snow,
              lineHeight: 1.32,
              marginBottom: 38,
            }}
          >
            Pil Melayang, Kartu Dompet,
            <br />
            & Ketik Cepat Makin Pintar
          </div>

          {/* Mini Preview Card matching PIECER UI */}
          <div
            style={{
              width: 760,
              borderRadius: 32,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1.5px solid rgba(255,255,255,0.14)",
              padding: "26px 30px",
              boxShadow: "0 28px 70px rgba(0,0,0,0.65)",
              marginBottom: 34,
              textAlign: "left",
            }}
          >
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                marginBottom: 14,
              }}
            >
              <span style={{ fontSize: 22, fontWeight: 700, color: PIECER_COLORS.mist }}>
                Semua dompet
              </span>
              <span
                style={{
                  fontSize: 18,
                  fontWeight: 700,
                  color: PIECER_COLORS.mint,
                  backgroundColor: "rgba(52,211,153,0.14)",
                  padding: "6px 16px",
                  borderRadius: 999,
                }}
              >
                100% Gratis • Offline
              </span>
            </div>
            <div
              style={{
                fontSize: 54,
                fontWeight: 800,
                color: PIECER_COLORS.white,
                letterSpacing: "-0.02em",
                marginBottom: 16,
              }}
            >
              Rp3.373.000
            </div>
            <div style={{ display: "flex", gap: 12 }}>
              <span
                style={{
                  padding: "8px 18px",
                  borderRadius: 999,
                  backgroundColor: "rgba(248,113,113,0.14)",
                  color: PIECER_COLORS.coral,
                  fontSize: 18,
                  fontWeight: 700,
                }}
              >
                Pengeluaran
              </span>
              <span
                style={{
                  padding: "8px 18px",
                  borderRadius: 999,
                  backgroundColor: "rgba(52,211,153,0.14)",
                  color: PIECER_COLORS.mint,
                  fontSize: 18,
                  fontWeight: 700,
                }}
              >
                Pemasukan
              </span>
              <span
                style={{
                  padding: "8px 18px",
                  borderRadius: 999,
                  backgroundColor: "rgba(96,165,250,0.14)",
                  color: PIECER_COLORS.sky,
                  fontSize: 18,
                  fontWeight: 700,
                }}
              >
                Transfer
              </span>
            </div>
          </div>

          {/* CTA Pill */}
          <div
            style={{
              padding: "14px 34px",
              borderRadius: 999,
              backgroundColor: PIECER_COLORS.white,
              color: PIECER_COLORS.ink,
              fontSize: 25,
              fontWeight: 800,
            }}
          >
            Komen "Uang" untuk Link Download
          </div>
        </div>
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
