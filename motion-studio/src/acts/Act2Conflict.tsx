import React from "react";
import { AbsoluteFill, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { APPLE_SPRING, FONT_MONO, FONT_SANS, PIECER_COLORS } from "../theme";

export const Act2Conflict: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const mainSpring = spring({ frame, fps, config: APPLE_SPRING });
  const packetProgress = interpolate(frame, [45, 130], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
  });

  const dataRows = [
    { label: "Saldo Rekening", val: "Rp15.420.000", delay: 20 },
    { label: "Riwayat Belanja", val: "384 transaksi", delay: 34 },
    { label: "Catatan Pribadi", val: "Terunggah ke Cloud", delay: 48 },
  ];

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
      <div
        style={{
          fontSize: 44,
          fontWeight: 800,
          color: PIECER_COLORS.white,
          textAlign: "center",
          marginBottom: 44,
          letterSpacing: "-0.02em",
          opacity: mainSpring,
          transform: `translateY(${interpolate(mainSpring, [0, 1], [30, 0])}px)`,
        }}
      >
        Kenapa Data Keuangan
        <br />
        <span style={{ color: PIECER_COLORS.coral }}>Harus Masuk Server?</span>
      </div>

      {/* Node Diagram: HP Kamu -> External Server */}
      <div
        style={{
          width: 820,
          borderRadius: 32,
          backgroundColor: PIECER_COLORS.charcoal,
          border: "1.5px solid rgba(255,255,255,0.12)",
          padding: 36,
          boxShadow: "0 32px 80px rgba(0,0,0,0.7)",
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            marginBottom: 36,
          }}
        >
          {/* Local Phone Node */}
          <div
            style={{
              width: 220,
              padding: "22px 20px",
              borderRadius: 24,
              backgroundColor: PIECER_COLORS.graphite,
              border: "1px solid rgba(255,255,255,0.12)",
              textAlign: "center",
            }}
          >
            <div style={{ fontSize: 16, color: PIECER_COLORS.stone, marginBottom: 6 }}>
              PERANGKAT
            </div>
            <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.white }}>
              HP Kamu
            </div>
          </div>

          {/* Transfer track */}
          <div
            style={{
              flex: 1,
              height: 4,
              margin: "0 20px",
              backgroundColor: "rgba(248, 113, 113, 0.25)",
              borderRadius: 4,
              position: "relative",
            }}
          >
            <div
              style={{
                width: `${packetProgress * 100}%`,
                height: "100%",
                backgroundColor: PIECER_COLORS.coral,
                borderRadius: 4,
              }}
            />
            <div
              style={{
                position: "absolute",
                top: -30,
                left: "50%",
                transform: "translateX(-50%)",
                fontFamily: FONT_MONO,
                fontSize: 15,
                fontWeight: 700,
                color: PIECER_COLORS.coral,
                whiteSpace: "nowrap",
              }}
            >
              UPLOAD DATA...
            </div>
          </div>

          {/* Remote Server Node */}
          <div
            style={{
              width: 220,
              padding: "22px 20px",
              borderRadius: 24,
              backgroundColor: "rgba(248, 113, 113, 0.12)",
              border: "1.5px solid rgba(248, 113, 113, 0.5)",
              textAlign: "center",
            }}
          >
            <div style={{ fontSize: 16, color: PIECER_COLORS.coral, marginBottom: 6 }}>
              EKSTERNAL
            </div>
            <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.white }}>
              Server Asing
            </div>
          </div>
        </div>

        {/* Data rows */}
        <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          {dataRows.map((row, idx) => {
            const s = spring({
              frame: Math.max(0, frame - row.delay),
              fps,
              config: APPLE_SPRING,
            });
            return (
              <div
                key={idx}
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  padding: "18px 24px",
                  borderRadius: 18,
                  backgroundColor: "#141416",
                  border: "1px solid rgba(255,255,255,0.06)",
                  opacity: s,
                  transform: `translateY(${interpolate(s, [0, 1], [18, 0])}px)`,
                }}
              >
                <span style={{ fontSize: 21, fontWeight: 600, color: PIECER_COLORS.mist }}>
                  {row.label}
                </span>
                <span
                  style={{
                    fontFamily: FONT_MONO,
                    fontSize: 19,
                    fontWeight: 700,
                    color: PIECER_COLORS.coral,
                  }}
                >
                  {row.val}
                </span>
              </div>
            );
          })}
        </div>
      </div>
    </AbsoluteFill>
  );
};
