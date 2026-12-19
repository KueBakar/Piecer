import React from "react";
import { FONT_SANS, PIECER_COLORS } from "../theme";
import { PiecerLogo } from "./PiecerLogo";

export const WatermarkBadge: React.FC = () => {
  return (
    <div
      style={{
        position: "absolute",
        top: 64,
        left: 52,
        right: 52,
        display: "flex",
        alignItems: "center",
        justifyContent: "space-between",
        pointerEvents: "none",
        zIndex: 90,
      }}
    >
      <div
        style={{
          display: "flex",
          alignItems: "center",
          gap: 10,
          backgroundColor: "rgba(28, 28, 30, 0.78)",
          border: "1px solid rgba(255, 255, 255, 0.1)",
          borderRadius: 999,
          padding: "8px 16px 8px 10px",
          backdropFilter: "blur(10px)",
        }}
      >
        <PiecerLogo size={26} withContainer={false} />
        <span
          style={{
            fontFamily: FONT_SANS,
            fontSize: 18,
            fontWeight: 700,
            color: PIECER_COLORS.white,
            letterSpacing: "0.06em",
          }}
        >
          PIECER
        </span>
      </div>

      <div
        style={{
          backgroundColor: "rgba(28, 28, 30, 0.78)",
          border: "1px solid rgba(255, 255, 255, 0.1)",
          borderRadius: 999,
          padding: "8px 16px",
        }}
      >
        <span
          style={{
            fontFamily: FONT_SANS,
            fontSize: 18,
            fontWeight: 600,
            color: PIECER_COLORS.mist,
          }}
        >
          @0_qih
        </span>
      </div>
    </div>
  );
};
