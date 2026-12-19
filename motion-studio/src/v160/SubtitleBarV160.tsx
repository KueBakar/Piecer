import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import { FONT_SANS, PIECER_COLORS } from "../theme";
import { V160_SUBTITLES } from "./timeline";

export const SubtitleBarV160: React.FC = () => {
  const frame = useCurrentFrame();
  const cue = V160_SUBTITLES.find((c) => frame >= c.from && frame <= c.to);
  if (!cue) return null;

  const op = Math.min(
    interpolate(frame, [cue.from, cue.from + 4], [0, 1], { extrapolateRight: "clamp" }),
    interpolate(frame, [cue.to - 4, cue.to], [1, 0], { extrapolateLeft: "clamp" })
  );

  return (
    <div
      style={{
        position: "absolute",
        bottom: 132,
        left: 0,
        right: 0,
        display: "flex",
        justifyContent: "center",
        pointerEvents: "none",
        zIndex: 100,
        opacity: op,
      }}
    >
      <div
        style={{
          backgroundColor: "rgba(13, 13, 15, 0.94)",
          border: "1.5px solid rgba(255, 255, 255, 0.16)",
          borderRadius: 999,
          padding: "13px 28px",
          boxShadow: "0 14px 36px rgba(0, 0, 0, 0.65)",
          maxWidth: 980,
        }}
      >
        <span
          style={{
            fontFamily: FONT_SANS,
            fontSize: 31,
            fontWeight: 700,
            color: PIECER_COLORS.snow,
            whiteSpace: "nowrap",
            letterSpacing: "-0.01em",
          }}
        >
          {cue.before}
          <span style={{ color: cue.highlightColor || PIECER_COLORS.mint }}>
            {cue.highlight}
          </span>
          {cue.after}
        </span>
      </div>
    </div>
  );
};
