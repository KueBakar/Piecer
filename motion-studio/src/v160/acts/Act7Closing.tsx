import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { ClickRipple, MouseCursor } from "../../components/CursorAndRipple";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../../theme";

const COMMENT_TEXT = "Uang";

export const Act7Closing: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const headerSpring = spring({ frame, fps, config: APPLE_SPRING });
  const ctaSpring = spring({ frame: Math.max(0, frame - 125), fps, config: APPLE_SPRING });
  const sheetSpring = spring({ frame: Math.max(0, frame - 144), fps, config: APPLE_SPRING });

  const typedLen = Math.floor(
    interpolate(frame, [182, 204], [0, COMMENT_TEXT.length], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
    })
  );
  const typedComment = COMMENT_TEXT.slice(0, typedLen);

  const sendClick = 216;
  const isSent = frame >= sendClick + 2;
  const replyToastSpring = spring({ frame: Math.max(0, frame - (sendClick + 10)), fps, config: APPLE_SPRING });

  // Deterministic Send Button center: sheet left=80, width=920, right=1000, padRight=24, btn=66 -> X=943
  // Sheet top=760, height=490, bottom=1250, padBottom=24, btn=66 -> Y=1193
  const btnX = 943;
  const btnY = 1193;

  const cursorOp =
    frame >= 194 && frame < 254
      ? Math.min(
          interpolate(frame, [194, 202], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }),
          interpolate(frame, [242, 254], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })
        )
      : 0;
  const cursorX = interpolate(frame, [194, 212], [680, btnX], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });
  const cursorY = interpolate(frame, [194, 212], [1340, btnY], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  const badges = [
    { text: "100% Gratis", delay: 16, color: PIECER_COLORS.mint },
    { text: "Offline-First", delay: 78, color: PIECER_COLORS.white },
    { text: "Tanpa Iklan & Akun", delay: 102, color: PIECER_COLORS.sky },
  ];

  return (
    <AbsoluteFill style={{ fontFamily: FONT_SANS }}>
      {/* Top Headline (NO logo, NO username) */}
      <div
        style={{
          position: "absolute",
          top: 170,
          left: 60,
          right: 60,
          textAlign: "center",
          opacity: headerSpring,
          transform: `translateY(${interpolate(headerSpring, [0, 1], [30, 0])}px)`,
        }}
      >
        <div
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: 18,
            marginBottom: 22,
          }}
        >
          <span
            style={{
              fontSize: 82,
              fontWeight: 800,
              color: PIECER_COLORS.white,
              letterSpacing: "-0.03em",
            }}
          >
            PIECER
          </span>
          <span
            style={{
              fontSize: 38,
              fontWeight: 800,
              color: PIECER_COLORS.ink,
              backgroundColor: PIECER_COLORS.mint,
              padding: "8px 22px",
              borderRadius: 18,
            }}
          >
            v1.6.0
          </span>
        </div>

        <div style={{ display: "flex", justifyContent: "center", gap: 14, flexWrap: "wrap" }}>
          {badges.map((b) => {
            const sp = spring({ frame: Math.max(0, frame - b.delay), fps, config: APPLE_SPRING });
            return (
              <div
                key={b.text}
                style={{
                  padding: "12px 24px",
                  borderRadius: 999,
                  backgroundColor: PIECER_COLORS.charcoal,
                  border: "1.5px solid rgba(255,255,255,0.14)",
                  color: b.color,
                  fontSize: 23,
                  fontWeight: 700,
                  opacity: sp,
                  transform: `scale(${interpolate(sp, [0, 1], [0.84, 1])})`,
                }}
              >
                {b.text}
              </div>
            );
          })}
        </div>
      </div>

      {/* Main CTA Card */}
      <div
        style={{
          position: "absolute",
          top: 470,
          left: 80,
          width: 920,
          borderRadius: 34,
          backgroundColor: "rgba(52, 211, 153, 0.12)",
          border: "1.5px solid rgba(52, 211, 153, 0.45)",
          padding: "32px 36px",
          textAlign: "center",
          opacity: ctaSpring,
          transform: `translateY(${interpolate(ctaSpring, [0, 1], [32, 0])}px)`,
        }}
      >
        <div style={{ fontSize: 44, fontWeight: 800, color: PIECER_COLORS.white, marginBottom: 10 }}>
          Komen <span style={{ color: PIECER_COLORS.mint }}>"Uang"</span> di bawah
        </div>
        <div style={{ fontSize: 26, fontWeight: 600, color: PIECER_COLORS.snow }}>
          Nanti bakal aku kirimin link downloadnya
        </div>
      </div>

      {/* Authentic TikTok Comment Bottom Sheet (deterministic position above subtitle!) */}
      {frame >= 144 && (
        <div
          style={{
            position: "absolute",
            top: 760,
            left: 80,
            width: 920,
            height: 490,
            borderRadius: 34,
            backgroundColor: "#161618",
            border: "1.5px solid rgba(255,255,255,0.14)",
            boxShadow: "0 30px 80px rgba(0,0,0,0.7)",
            overflow: "hidden",
            display: "flex",
            flexDirection: "column",
            opacity: sheetSpring,
            transform: `translateY(${interpolate(sheetSpring, [0, 1], [60, 0])}px)`,
          }}
        >
          {/* Sheet Header */}
          <div
            style={{
              padding: "20px 28px",
              borderBottom: "1px solid rgba(255,255,255,0.08)",
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
            }}
          >
            <span style={{ fontSize: 22, fontWeight: 700, color: PIECER_COLORS.white }}>
              Komentar
            </span>
            <span style={{ fontSize: 18, color: PIECER_COLORS.stone, fontWeight: 600 }}>
              Balasan otomatis aktif
            </span>
          </div>

          {/* Comment Preview List */}
          <div
            style={{
              flex: 1,
              padding: "24px 28px",
              display: "flex",
              flexDirection: "column",
              gap: 18,
            }}
          >
            {isSent ? (
              <>
                <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
                  <div
                    style={{
                      width: 44,
                      height: 44,
                      borderRadius: "50%",
                      backgroundColor: PIECER_COLORS.graphite,
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      fontSize: 18,
                      fontWeight: 700,
                      color: PIECER_COLORS.white,
                    }}
                  >
                    U
                  </div>
                  <div>
                    <div style={{ fontSize: 17, color: PIECER_COLORS.stone, fontWeight: 600 }}>
                      Pengguna TikTok
                    </div>
                    <div style={{ fontSize: 24, color: PIECER_COLORS.white, fontWeight: 700 }}>
                      Uang
                    </div>
                  </div>
                </div>

                <div
                  style={{
                    marginLeft: 56,
                    padding: "16px 22px",
                    borderRadius: 20,
                    backgroundColor: "rgba(52, 211, 153, 0.14)",
                    border: `1.5px solid ${PIECER_COLORS.mint}`,
                    opacity: replyToastSpring,
                    transform: `translateY(${interpolate(replyToastSpring, [0, 1], [16, 0])}px)`,
                  }}
                >
                  <div style={{ fontSize: 19, fontWeight: 700, color: PIECER_COLORS.mint, marginBottom: 4 }}>
                    Link download PIECER v1.6.0 terkirim!
                  </div>
                  <div style={{ fontSize: 17, color: PIECER_COLORS.snow }}>
                    Cek DM / balasan komentarmu sekarang.
                  </div>
                </div>
              </>
            ) : (
              <div style={{ fontSize: 21, color: PIECER_COLORS.stone, paddingTop: 28 }}>
                Ketik <span style={{ color: PIECER_COLORS.mint, fontWeight: 700 }}>Uang</span> untuk mendapatkan link download APK resmi...
              </div>
            )}
          </div>

          {/* Comment Input Bar */}
          <div
            style={{
              marginTop: "auto",
              padding: "18px 24px 24px",
              borderTop: "1px solid rgba(255,255,255,0.08)",
              display: "flex",
              alignItems: "center",
              gap: 14,
            }}
          >
            <div
              style={{
                flex: 1,
                height: 66,
                borderRadius: 999,
                backgroundColor: PIECER_COLORS.charcoal,
                border: "1.5px solid rgba(255,255,255,0.14)",
                padding: "0 26px",
                display: "flex",
                alignItems: "center",
                fontSize: 24,
                fontWeight: 600,
                color: PIECER_COLORS.white,
              }}
            >
              {isSent ? (
                <span style={{ color: PIECER_COLORS.stone }}>Tulis komentar...</span>
              ) : (
                <>
                  <span>{typedComment}</span>
                  {frame >= 174 && frame < sendClick && frame % 16 < 9 && (
                    <span style={{ color: PIECER_COLORS.mint }}>|</span>
                  )}
                </>
              )}
            </div>

            <div
              style={{
                width: 66,
                height: 66,
                borderRadius: "50%",
                backgroundColor: typedComment.length > 0 && !isSent ? PIECER_COLORS.mint : PIECER_COLORS.graphite,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
              }}
            >
              <svg width="26" height="26" viewBox="0 0 24 24" fill="none">
                <path
                  d="M12 19V5M12 5L6 11M12 5L18 11"
                  stroke={typedComment.length > 0 && !isSent ? PIECER_COLORS.ink : PIECER_COLORS.white}
                  strokeWidth="2.6"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </svg>
            </div>
          </div>
        </div>
      )}

      <ClickRipple x={btnX} y={btnY} clickFrame={sendClick} color={PIECER_COLORS.mint} />
      {cursorOp > 0 && <MouseCursor x={cursorX} y={cursorY} clickFrame={sendClick} opacity={cursorOp} />}
    </AbsoluteFill>
  );
};
