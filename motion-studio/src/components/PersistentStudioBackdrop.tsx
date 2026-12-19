import React from "react";
import { AbsoluteFill } from "remotion";
import { PIECER_COLORS } from "../theme";

interface PersistentStudioBackdropProps {
  camX?: number;
  camY?: number;
  camScale?: number;
  glowColor?: string;
  glowSecondary?: string;
  glowPos?: { x: number; y: number };
}

export const PersistentStudioBackdrop: React.FC<PersistentStudioBackdropProps> = ({
  camX = 0,
  camY = 0,
  camScale = 1,
  glowColor = "rgba(52, 211, 153, 0.14)",
  glowSecondary = "rgba(255, 255, 255, 0.05)",
  glowPos = { x: 50, y: 38 },
}) => {
  // Parallax 0.28x terhadap kamera agar zoom 0.95x..1.32x & whip tidak pernah bocor tepi
  const px = -camX * 0.28;
  const py = -camY * 0.28;
  const pScale = 1 + (camScale - 1) * 0.28;

  return (
    <AbsoluteFill
      style={{
        backgroundColor: PIECER_COLORS.ink,
        overflow: "hidden",
        pointerEvents: "none",
      }}
    >
      <div
        style={{
          position: "absolute",
          inset: -220,
          transform: `translate3d(${px.toFixed(1)}px, ${py.toFixed(1)}px, 0) scale(${pScale.toFixed(4)})`,
          transformOrigin: "center center",
        }}
      >
        {/* Ambient radial glow adaptif per babak */}
        <div
          style={{
            position: "absolute",
            inset: 0,
            background: `
              radial-gradient(circle at ${glowPos.x}% ${glowPos.y}%, ${glowColor} 0%, transparent 52%),
              radial-gradient(circle at ${100 - glowPos.x}% ${100 - glowPos.y}%, ${glowSecondary} 0%, transparent 48%)
            `,
          }}
        />

        {/* Dual architectural grid (48px + 192px) */}
        <div
          style={{
            position: "absolute",
            inset: 0,
            backgroundImage: `
              linear-gradient(to right, rgba(255,255,255,0.025) 1px, transparent 1px),
              linear-gradient(to bottom, rgba(255,255,255,0.025) 1px, transparent 1px),
              linear-gradient(to right, rgba(255,255,255,0.05) 1px, transparent 1px),
              linear-gradient(to bottom, rgba(255,255,255,0.05) 1px, transparent 1px)
            `,
            backgroundSize: "48px 48px, 48px 48px, 192px 192px, 192px 192px",
          }}
        />

        {/* Dot-matrix 96px */}
        <div
          style={{
            position: "absolute",
            inset: 0,
            backgroundImage: "radial-gradient(rgba(255,255,255,0.09) 1px, transparent 1px)",
            backgroundSize: "96px 96px",
            backgroundPosition: "24px 24px",
          }}
        />

        {/* Diagonal softbox light wash */}
        <div
          style={{
            position: "absolute",
            inset: 0,
            background:
              "linear-gradient(128deg, rgba(255,255,255,0.045) 0%, rgba(255,255,255,0.01) 34%, transparent 62%)",
          }}
        />

        {/* Optical rings */}
        <svg
          width="100%"
          height="100%"
          viewBox="0 0 1520 2360"
          style={{ position: "absolute", inset: 0, opacity: 0.12 }}
        >
          <circle
            cx="760"
            cy="1180"
            r="420"
            fill="none"
            stroke="rgba(255,255,255,0.22)"
            strokeWidth="1"
            strokeDasharray="6 10"
          />
          <circle
            cx="760"
            cy="1180"
            r="680"
            fill="none"
            stroke="rgba(255,255,255,0.12)"
            strokeWidth="1"
          />
        </svg>

        {/* Edge ruler ticks */}
        <div
          style={{
            position: "absolute",
            left: 240,
            top: 220,
            bottom: 220,
            width: 8,
            backgroundImage:
              "repeating-linear-gradient(to bottom, rgba(255,255,255,0.16) 0px, rgba(255,255,255,0.16) 1px, transparent 1px, transparent 24px)",
            opacity: 0.45,
          }}
        />
        <div
          style={{
            position: "absolute",
            right: 240,
            top: 220,
            bottom: 220,
            width: 8,
            backgroundImage:
              "repeating-linear-gradient(to bottom, rgba(255,255,255,0.16) 0px, rgba(255,255,255,0.16) 1px, transparent 1px, transparent 24px)",
            opacity: 0.45,
          }}
        />
      </div>

      {/* Soft vignette */}
      <div
        style={{
          position: "absolute",
          inset: 0,
          background:
            "radial-gradient(ellipse at center, transparent 58%, rgba(0, 0, 0, 0.58) 100%)",
        }}
      />
    </AbsoluteFill>
  );
};
