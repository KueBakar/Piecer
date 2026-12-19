import React from "react";
import { interpolate, useCurrentFrame } from "remotion";
import { SUBTITLE_CUES } from "../data/timeline";
import { FONT_SANS, PIECER_COLORS } from "../theme";

export const SubtitleBar: React.FC = () => {
  const frame = useCurrentFrame();
  const cue = SUBTITLE_CUES.find((c) => frame >= c.from && frame <= c.to);
  if (!cue) return null;

  const op = Math.min(
    interpolate(frame, [cue.from, cue.from + 4], [0, 1], { extrapolateRight: "clamp" }),
    interpolate(frame, [cue.to - 4, cue.to], [1, 0], { extrapolateLeft: "clamp" })
  );

  return (
    <div
      style={{
        position: "absolute",
        bottom: 122,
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
          backgroundColor: "rgba(20, 20, 19, 0.93)",
          border: "1px solid rgba(255, 255, 255, 0.12)",
          borderRadius: 999,
          padding: "13px 26px",
          boxShadow: "0 12px 32px rgba(0, 0, 0, 0.55)",
        }}
      >
        <span
          style={{
            fontFamily: FONT_SANS,
            fontSize: 28,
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
