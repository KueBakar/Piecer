import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import { PIECER_COLORS } from "../theme";

interface CursorProps {
  x: number;
  y: number;
  clickFrame?: number;
  opacity?: number;
}

export const MouseCursor: React.FC<CursorProps> = ({
  x,
  y,
  clickFrame,
  opacity = 1,
}) => {
  const frame = useCurrentFrame();

  let pressScale = 1;
  if (clickFrame !== undefined) {
    if (frame >= clickFrame && frame < clickFrame + 4) {
      pressScale = interpolate(frame, [clickFrame, clickFrame + 3], [1, 0.86], {
        extrapolateRight: "clamp",
      });
    } else if (frame >= clickFrame + 4 && frame <= clickFrame + 9) {
      pressScale = interpolate(frame, [clickFrame + 4, clickFrame + 9], [0.86, 1], {
        extrapolateRight: "clamp",
      });
    }
  }

  return (
    <div
      style={{
        position: "absolute",
        left: x - 6,
        top: y - 3,
        opacity,
        transform: `scale(${pressScale})`,
        transformOrigin: "6px 3px",
        pointerEvents: "none",
        zIndex: 60,
        filter: "drop-shadow(0 6px 12px rgba(0,0,0,0.65))",
      }}
    >
      <svg width="38" height="44" viewBox="0 0 28 32" fill="none">
        <path
          d="M3 2L3 24.5L9.2 18.8L14.2 28.8L18.1 26.8L13.1 17L21.5 16.5L3 2Z"
          fill={PIECER_COLORS.white}
          stroke={PIECER_COLORS.ink}
          strokeWidth="2.2"
          strokeLinejoin="round"
        />
      </svg>
    </div>
  );
};

export const ClickRipple: React.FC<{
  x: number;
  y: number;
  clickFrame: number;
  color?: string;
}> = ({ x, y, clickFrame, color = PIECER_COLORS.mint }) => {
  const frame = useCurrentFrame();
  if (frame < clickFrame || frame > clickFrame + 18) return null;

  const t = (frame - clickFrame) / 18;
  const radius = interpolate(t, [0, 1], [8, 54]);
  const opacity = interpolate(t, [0, 0.2, 1], [0.85, 0.65, 0]);

  return (
    <div
      style={{
        position: "absolute",
        left: x - radius,
        top: y - radius,
        width: radius * 2,
        height: radius * 2,
        borderRadius: "50%",
        border: `3px solid ${color}`,
        opacity,
        pointerEvents: "none",
        zIndex: 55,
      }}
    />
  );
};
