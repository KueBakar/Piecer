import React from "react";
import { PIECER_COLORS } from "../theme";

interface PiecerLogoProps {
  size?: number;
  sliceOffset?: number;
  color?: string;
  accentSliceColor?: string;
  withContainer?: boolean;
}

/**
 * Exact PIECER vector geometry from app/src/main/res/drawable/ic_launcher_foreground.xml
 */
export const PiecerLogo: React.FC<PiecerLogoProps> = ({
  size = 120,
  sliceOffset = 0,
  color = PIECER_COLORS.white,
  accentSliceColor,
  withContainer = true,
}) => {
  const svg = (
    <svg
      width={withContainer ? size * 0.68 : size}
      height={withContainer ? size * 0.68 : size}
      viewBox="16 16 76 76"
      fill="none"
    >
      {/* Lingkaran utama (3/4 pie) */}
      <path d="M52,56 L52,26 A30,30 0 1,0 82,56 Z" fill={color} />
      {/* Potongan pie terpisah di kanan atas */}
      <g transform={`translate(${sliceOffset}, ${-sliceOffset})`}>
        <path
          d="M58,50 L58,22 A28,28 0 0,1 86,50 Z"
          fill={accentSliceColor || color}
        />
      </g>
    </svg>
  );

  if (!withContainer) return svg;

  return (
    <div
      style={{
        width: size,
        height: size,
        borderRadius: Math.round(size * 0.26),
        backgroundColor: PIECER_COLORS.charcoal,
        border: `1.5px solid rgba(255,255,255,0.14)`,
        boxShadow:
          "0 24px 60px rgba(0,0,0,0.65), inset 0 1px 0 rgba(255,255,255,0.12)",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
      }}
    >
      {svg}
    </div>
  );
};
