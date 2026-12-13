import React from "react";
import { AbsoluteFill } from "remotion";
import { PersistentStudioBackdrop } from "./components/PersistentStudioBackdrop";
import { PiecerLogo } from "./components/PiecerLogo";
import { FONT_SANS, PIECER_COLORS } from "./theme";

export const CoverComp: React.FC = () => {
  return (
    <AbsoluteFill style={{ fontFamily: FONT_SANS }}>
      <PersistentStudioBackdrop
        glowColor="rgba(52, 211, 153, 0.22)"
        glowSecondary="rgba(255, 255, 255, 0.08)"
      />

      {/* Grid-safe center container: 940x1000 */}
      <AbsoluteFill
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        <div
          style={{
            width: 900,
            height: 920,
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            textAlign: "center",
            padding: "40px 44px",
          }}
        >
          <div style={{ marginBottom: 34 }}>
            <PiecerLogo size={172} />
          </div>

          <div
            style={{
              padding: "10px 26px",
              borderRadius: 999,
              backgroundColor: "rgba(52, 211, 153, 0.14)",
              border: "1.5px solid rgba(52, 211, 153, 0.45)",
              color: PIECER_COLORS.mint,
              fontSize: 24,
              fontWeight: 800,
              letterSpacing: "0.06em",
              marginBottom: 28,
            }}
          >
            100% GRATIS • OFFLINE-FIRST
          </div>

          <div
            style={{
              fontSize: 72,
              fontWeight: 800,
              color: PIECER_COLORS.white,
              lineHeight: 1.12,
              letterSpacing: "-0.025em",
              marginBottom: 24,
            }}
          >
            Catat Keuangan
            <br />
            <span style={{ color: PIECER_COLORS.mint }}>Tanpa Iklan & Akun</span>
          </div>

          <div
            style={{
              fontSize: 30,
              fontWeight: 500,
              color: PIECER_COLORS.mist,
              marginBottom: 42,
            }}
          >
            Datamu tinggal di HP-mu • PIECER
          </div>

          <div
            style={{
              padding: "14px 30px",
              borderRadius: 999,
              backgroundColor: PIECER_COLORS.charcoal,
              border: "1px solid rgba(255,255,255,0.14)",
              fontSize: 24,
              fontWeight: 700,
              color: PIECER_COLORS.white,
            }}
          >
            @0_qih
          </div>
        </div>
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
