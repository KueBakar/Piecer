import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { ClickRipple, MouseCursor } from "../../components/CursorAndRipple";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../../theme";
import { PhoneFrameV160 } from "../PhoneFrameV160";

export const Act2NavPill: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });

  // Focal zoom 1.22x onto the bottom Floating Pill (frames 102..342), then ease out when (+) opens Tambah Transaksi
  const zoomIn = interpolate(frame, [100, 126], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomOut = interpolate(frame, [354, 382], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomFactor = zoomIn - zoomOut;
  const camScale = 1 + zoomFactor * 0.22;
  const camY = -zoomFactor * 460;

  // Draggable knob tab index: starts at 0, dragged 0 -> 1 -> 2 -> 3 across frames 228..290, snaps cleanly to 3
  let activeTab = 0;
  if (frame >= 228 && frame < 292) {
    activeTab = interpolate(frame, [228, 290], [0, 3], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.inOut(Easing.cubic),
    });
  } else if (frame >= 292) {
    activeTab = 3;
  }

  // (+) button click at frame 340 -> rotates 45deg, opens Tambah Transaksi with crisp 120ms (4 frame) fade + scale
  const plusClickFrame = 340;
  const plusRot = interpolate(frame, [plusClickFrame, plusClickFrame + 8], [0, 45], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });
  const modalOpen = frame >= plusClickFrame + 2;
  const modalProg = interpolate(frame, [plusClickFrame + 2, plusClickFrame + 7], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  // Cursor path inside 1080x1920 stage (where PhoneFrameV160 is centered at x=150..930, y=200..1720)
  // Pill slot centers: [311, 425, 539, 653], (+) center: 787, y: 1641
  let cursorOp = 0;
  let cursorX = 311;
  let cursorY = 1641;
  let activeClick: number | undefined = undefined;

  if (frame >= 200 && frame < 375) {
    cursorOp = Math.min(
      interpolate(frame, [200, 210], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }),
      interpolate(frame, [360, 375], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })
    );
  }

  if (frame < 226) {
    cursorX = interpolate(frame, [200, 222], [540, 311], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.out(Easing.cubic),
    });
    cursorY = interpolate(frame, [200, 222], [1480, 1641], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.out(Easing.cubic),
    });
    activeClick = 225;
  } else if (frame < 304) {
    cursorX = 311 + activeTab * 114;
    cursorY = 1641;
    if (frame >= 242 && frame < 260) activeClick = 248;
    else if (frame >= 262 && frame < 280) activeClick = 268;
    else if (frame >= 282 && frame < 300) activeClick = 288;
  } else {
    cursorX = interpolate(frame, [304, 334], [653, 787], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.inOut(Easing.cubic),
    });
    cursorY = 1641;
    activeClick = plusClickFrame;
  }

  const roundedTab = Math.round(activeTab);
  const tabTitles = ["Home", "Transaksi", "Statistik", "Lainnya"];

  const topPillOpacity = Math.min(
    enterSpring,
    interpolate(frame, [92, 106], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })
  );

  return (
    <AbsoluteFill style={{ fontFamily: FONT_SANS }}>
      {/* Floating Context Pill at Top of Stage (fades out cleanly before zoom-in) */}
      <div
        style={{
          position: "absolute",
          top: 96,
          left: 0,
          right: 0,
          display: "flex",
          justifyContent: "center",
          zIndex: 40,
          opacity: topPillOpacity,
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 14,
            padding: "12px 26px",
            borderRadius: 999,
            backgroundColor: "rgba(28, 28, 30, 0.92)",
            border: "1.5px solid rgba(255,255,255,0.14)",
          }}
        >
          <span
            style={{
              width: 10,
              height: 10,
              borderRadius: "50%",
              backgroundColor: PIECER_COLORS.mint,
            }}
          />
          <span style={{ fontSize: 22, fontWeight: 700, color: PIECER_COLORS.white }}>
            {frame < 225
              ? "Navigasi Pil Melayang • 4 Tab Simetris + (+)"
              : frame < 340
              ? `Tarik Knob Indikator → ${tabTitles[roundedTab]}`
              : "Transisi Fade 120ms • Ringan di HP Lama"}
          </span>
        </div>
      </div>

      {/* Camera Wrapper containing Phone + Synchronized Cursor */}
      <AbsoluteFill
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          transform: `translate3d(0, ${camY.toFixed(1)}px, 0) scale(${camScale.toFixed(4)})`,
          transformOrigin: "center center",
        }}
      >
        <div
          style={{
            transform: `translateY(${interpolate(enterSpring, [0, 1], [40, 0])}px)`,
            opacity: enterSpring,
          }}
        >
          <PhoneFrameV160
            activeTabIndex={activeTab}
            hideBottomNav={modalOpen}
            hideTopBar={modalOpen}
            plusRotationDeg={plusRot}
            topBarTitle={roundedTab === 0 ? "PIECER" : tabTitles[roundedTab]}
          >
            {/* Dynamic Screen Body depending on dragged tab or opened modal */}
            {!modalOpen ? (
              <>
                {/* Main screen card adapting to active tab */}
                <div
                  style={{
                    borderRadius: 28,
                    backgroundColor: PIECER_COLORS.charcoal,
                    border: "1px solid rgba(255,255,255,0.09)",
                    padding: "28px",
                    marginTop: 12,
                    marginBottom: 20,
                  }}
                >
                  <div style={{ fontSize: 18, color: PIECER_COLORS.stone, marginBottom: 8 }}>
                    Tab Aktif Saat Ini
                  </div>
                  <div style={{ fontSize: 40, fontWeight: 800, color: PIECER_COLORS.white, marginBottom: 14 }}>
                    {tabTitles[roundedTab]}
                  </div>
                  <div style={{ fontSize: 20, color: PIECER_COLORS.mint, fontWeight: 600 }}>
                    {roundedTab === 0 && "Tumpukan dompet, Pieces & insight"}
                    {roundedTab === 1 && "Riwayat catatan pengeluaran & pemasukan"}
                    {roundedTab === 2 && "Grafik tren & ringkasan kategori"}
                    {roundedTab === 3 && "Pengingat, dompet, & pengaturan"}
                  </div>
                </div>

                {/* Spec Feature Cards inside Phone */}
                <div
                  style={{
                    borderRadius: 26,
                    backgroundColor: PIECER_COLORS.charcoal,
                    border: "1px solid rgba(255,255,255,0.08)",
                    padding: "24px 26px",
                    marginBottom: 18,
                    display: "flex",
                    flexDirection: "column",
                    gap: 14,
                  }}
                >
                  <div style={{ fontSize: 20, fontWeight: 700, color: PIECER_COLORS.white }}>
                    Pembaruan Navigasi v1.6.0
                  </div>
                  {[
                    "4 slot sama lebar, ikon tepat di tengah",
                    "Kapsul simetris ditarik dengan haptic",
                    "Garis tepi halus, tanpa efek cair berat",
                    "Gradien bawah merata tanpa garis keras",
                  ].map((item, idx) => (
                    <div
                      key={item}
                      style={{
                        display: "flex",
                        alignItems: "center",
                        gap: 12,
                        padding: "12px 16px",
                        borderRadius: 14,
                        backgroundColor: "rgba(255,255,255,0.04)",
                        border:
                          frame >= 120 + idx * 14
                            ? "1px solid rgba(52, 211, 153, 0.35)"
                            : "1px solid rgba(255,255,255,0.06)",
                      }}
                    >
                      <div
                        style={{
                          width: 8,
                          height: 8,
                          borderRadius: "50%",
                          backgroundColor: PIECER_COLORS.mint,
                        }}
                      />
                      <span style={{ fontSize: 18, color: PIECER_COLORS.snow, fontWeight: 500 }}>
                        {item}
                      </span>
                    </div>
                  ))}
                </div>
              </>
            ) : (
              /* Smooth 120ms Fade + Scale Tambah Transaksi screen */
              <div
                style={{
                  flex: 1,
                  display: "flex",
                  flexDirection: "column",
                  opacity: modalProg,
                  transform: `scale(${0.94 + modalProg * 0.06})`,
                  paddingTop: 12,
                }}
              >
                <div style={{ display: "flex", alignItems: "center", gap: 16, marginBottom: 24 }}>
                  <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
                    <path d="M18 6L6 18M6 6L18 18" stroke={PIECER_COLORS.white} strokeWidth="2.4" strokeLinecap="round" />
                  </svg>
                  <span style={{ fontSize: 26, fontWeight: 700, color: PIECER_COLORS.white }}>
                    Tambah Transaksi
                  </span>
                  <span
                    style={{
                      marginLeft: "auto",
                      fontSize: 15,
                      fontWeight: 700,
                      color: PIECER_COLORS.mint,
                      backgroundColor: "rgba(52,211,153,0.14)",
                      padding: "6px 14px",
                      borderRadius: 999,
                    }}
                  >
                    Pil tersembunyi
                  </span>
                </div>

                <div
                  style={{
                    height: 84,
                    borderRadius: 20,
                    border: `2px solid ${PIECER_COLORS.white}`,
                    padding: "0 22px",
                    display: "flex",
                    alignItems: "center",
                    fontSize: 23,
                    color: PIECER_COLORS.stone,
                    marginBottom: 28,
                  }}
                >
                  ketik cepat transaksi...
                </div>

                <div
                  style={{
                    textAlign: "center",
                    fontSize: 64,
                    fontWeight: 800,
                    color: PIECER_COLORS.coral,
                    margin: "40px 0",
                  }}
                >
                  Rp0
                </div>

                <div
                  style={{
                    marginTop: "auto",
                    padding: "16px 20px",
                    borderRadius: 18,
                    backgroundColor: PIECER_COLORS.charcoal,
                    border: "1px solid rgba(52,211,153,0.3)",
                    textAlign: "center",
                    fontSize: 19,
                    fontWeight: 600,
                    color: PIECER_COLORS.mint,
                  }}
                >
                  Terbuka dalam 120ms tanpa frame drop
                </div>
              </div>
            )}
          </PhoneFrameV160>
        </div>

        {/* Synchronized Click Ripples & Mouse Cursor in Stage Space */}
        <ClickRipple x={311} y={1641} clickFrame={225} color={PIECER_COLORS.mint} />
        <ClickRipple x={425} y={1641} clickFrame={248} color={PIECER_COLORS.white} />
        <ClickRipple x={539} y={1641} clickFrame={268} color={PIECER_COLORS.white} />
        <ClickRipple x={653} y={1641} clickFrame={288} color={PIECER_COLORS.white} />
        <ClickRipple x={787} y={1641} clickFrame={plusClickFrame} color={PIECER_COLORS.mint} />

        {cursorOp > 0 && (
          <MouseCursor x={cursorX} y={cursorY} clickFrame={activeClick} opacity={cursorOp} />
        )}
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
