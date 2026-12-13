import React from "react";
import { AbsoluteFill, useCurrentFrame } from "remotion";

const easeOutExpo = (t: number) => {
  const c = Math.max(0, Math.min(1, t));
  return c === 1 ? 1 : 1 - Math.pow(2, -10 * c);
};

const easeInExpo = (t: number) => {
  const c = Math.max(0, Math.min(1, t));
  return c === 0 ? 0 : Math.pow(2, 10 * c - 10);
};

export const ActWhipLayer: React.FC<{
  dur: number;
  enter?: "whip-left" | "whip-up" | "zoom-punch" | "none";
  exit?: "whip-left" | "whip-up" | "zoom-punch" | "none";
  children: React.ReactNode;
}> = ({ dur, enter = "whip-left", exit = "whip-left", children }) => {
  const f = useCurrentFrame();
  const inFrames = 10;
  const outFrames = 7;

  let tx = 0;
  let ty = 0;
  let sc = 1;
  let blurPx = 0;

  if (enter !== "none" && f < inFrames) {
    const rem = 1 - easeOutExpo(f / inFrames);
    if (enter === "whip-left") tx += rem * 920;
    if (enter === "whip-up") ty += rem * 960;
    if (enter === "zoom-punch") sc *= 0.84 + (1 - rem) * 0.16;
    blurPx = Math.max(blurPx, rem * 11);
  }
  if (exit !== "none" && f > dur - outFrames) {
    const outE = easeInExpo((f - (dur - outFrames)) / outFrames);
    if (exit === "whip-left") tx -= outE * 980;
    if (exit === "whip-up") ty -= outE * 980;
    if (exit === "zoom-punch") sc *= 1 + outE * 0.22;
    blurPx = Math.max(blurPx, outE * 12);
  }

  const opIn = enter === "none" ? 1 : Math.min(1, f / 3);
  const opOut = exit === "none" ? 1 : Math.min(1, (dur - f) / 2.5);

  return (
    <AbsoluteFill
      style={{
        opacity: Math.max(0, Math.min(opIn, opOut)),
        transform: `translate3d(${tx.toFixed(1)}px, ${ty.toFixed(1)}px, 0) scale(${sc.toFixed(4)})`,
        filter: blurPx > 0.4 ? `blur(${blurPx.toFixed(1)}px)` : undefined,
      }}
    >
      {children}
    </AbsoluteFill>
  );
};
