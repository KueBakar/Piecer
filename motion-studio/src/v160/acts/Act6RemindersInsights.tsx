import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { ClickRipple, MouseCursor } from "../../components/CursorAndRipple";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../../theme";
import { PhoneFrameV160 } from "../PhoneFrameV160";

const INSIGHTS = [
  {
    title: "Akhir Pekan vs Hari Kerja",
    body: "Rata-rata belanja akhir pekan 15% lebih hemat daripada hari kerja.",
    accent: PIECER_COLORS.mint,
  },
  {
    title: "Rasio Tabungan",
    body: "Pengeluaran siklus ini melebihi pemasukan sebesar Rp20.000.",
    accent: PIECER_COLORS.coral,
  },
  {
    title: "Kategori Terbesar",
    body: "Pengeluaran terbesarmu siklus ini ada di Jajan (Rp33.000, 56% dari total keluar).",
    accent: PIECER_COLORS.amber,
  },
  {
    title: "Hari Tanpa Jajan",
    body: "Ada 7 hari tanpa pengeluaran di siklus ini. Pertahankan!",
    accent: PIECER_COLORS.sky,
  },
];

export const Act6RemindersInsights: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });
  const isInsightsPhase = frame >= 170;

  // Notification banner slides in at f 44, tapped at f 128
  const notifSpring = spring({ frame: Math.max(0, frame - 44), fps, config: APPLE_SPRING });
  const tundaClick = 128;
  const isSnoozed = frame >= tundaClick + 2;

  // Focal zoom 1.14x on notification banner (64..152) then smoothly transitions to Insights
  const zoomIn = interpolate(frame, [62, 86], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomOut = interpolate(frame, [148, 174], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomFactor = isInsightsPhase ? 0 : zoomIn - zoomOut;
  const camScale = 1 + zoomFactor * 0.14;
  const camY = zoomFactor * 410;

  // Cursor clicks "TUNDA 1 JAM" pill inside notification banner at (540, 404)
  const cursorOp =
    frame >= 94 && frame < 156
      ? Math.min(
          interpolate(frame, [94, 102], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }),
          interpolate(frame, [144, 156], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })
        )
      : 0;
  const cursorX = interpolate(frame, [94, 122], [730, 540], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });
  const cursorY = interpolate(frame, [94, 122], [600, 404], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.out(Easing.cubic),
  });

  // Insight horizontal scroll offset
  const insightScrollX = interpolate(frame, [180, 275], [0, -520], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.cubic),
  });

  return (
    <AbsoluteFill style={{ fontFamily: FONT_SANS }}>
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
          {!isInsightsPhase ? (
            /* HALF 1: Pengaturan Pengingat (Light Mode, Screenshot 8) + Push Notification (Screenshot 7) */
            <PhoneFrameV160
              lightMode
              hideBottomNav
              showBackIcon
              topBarTitle="Pengaturan Pengingat"
            >
              {/* Android Push Notification Banner Overlay (Screenshot 7) */}
              {frame >= 44 && (
                <div
                  style={{
                    position: "absolute",
                    top: -54,
                    left: 14,
                    right: 14,
                    borderRadius: 28,
                    backgroundColor: "#141416",
                    border: "1.5px solid rgba(255,255,255,0.16)",
                    padding: "20px 22px",
                    boxShadow: "0 24px 60px rgba(0,0,0,0.45)",
                    zIndex: 25,
                    transform: `translateY(${interpolate(notifSpring, [0, 1], [-180, 0])}px)`,
                    opacity: notifSpring,
                  }}
                >
                  <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 10 }}>
                    <div
                      style={{
                        width: 24,
                        height: 24,
                        borderRadius: "50%",
                        backgroundColor: PIECER_COLORS.white,
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                      }}
                    >
                      <div
                        style={{
                          width: 12,
                          height: 12,
                          borderRadius: "50%",
                          backgroundColor: PIECER_COLORS.ink,
                        }}
                      />
                    </div>
                    <span style={{ fontSize: 16, fontWeight: 700, color: PIECER_COLORS.mist }}>
                      PIECER • Baru saja
                    </span>
                    {isSnoozed && (
                      <span
                        style={{
                          marginLeft: "auto",
                          fontSize: 14,
                          fontWeight: 700,
                          color: PIECER_COLORS.mint,
                        }}
                      >
                        Ditunda 1 jam!
                      </span>
                    )}
                  </div>
                  <div style={{ fontSize: 21, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 6 }}>
                    PIECER
                  </div>
                  <div style={{ fontSize: 18, color: PIECER_COLORS.snow, lineHeight: 1.35, marginBottom: 16 }}>
                    Catatan kecil hari ini bikin keuanganmu tetap rapi besok.
                  </div>
                  <div style={{ display: "flex", gap: 8 }}>
                    {["CATAT SEKARANG", "TUNDA 1 JAM", "HARI INI TIDAK ADA"].map((btn, idx) => (
                      <div
                        key={btn}
                        style={{
                          flex: 1,
                          padding: "10px 8px",
                          borderRadius: 999,
                          backgroundColor:
                            idx === 1 && isSnoozed ? PIECER_COLORS.mint : "#262629",
                          color: idx === 1 && isSnoozed ? PIECER_COLORS.ink : PIECER_COLORS.white,
                          fontSize: 13,
                          fontWeight: 800,
                          textAlign: "center",
                          whiteSpace: "nowrap",
                        }}
                      >
                        {btn}
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {/* Light Mode Card 1: Aktifkan Pengingat */}
              <div
                style={{
                  borderRadius: 26,
                  backgroundColor: PIECER_COLORS.white,
                  border: "1px solid rgba(13,13,15,0.08)",
                  padding: "24px",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  marginTop: 12,
                  marginBottom: 22,
                }}
              >
                <div>
                  <div style={{ fontSize: 22, fontWeight: 700, color: PIECER_COLORS.ink, marginBottom: 4 }}>
                    Aktifkan pengingat
                  </div>
                  <div style={{ fontSize: 17, color: PIECER_COLORS.stone }}>
                    Ulangi sampai mencatat hari ini (jam tenang aktif)
                  </div>
                </div>
                <div
                  style={{
                    width: 66,
                    height: 38,
                    borderRadius: 999,
                    backgroundColor: PIECER_COLORS.ink,
                    padding: 4,
                    display: "flex",
                    justifyContent: "flex-end",
                    alignItems: "center",
                  }}
                >
                  <div
                    style={{
                      width: 30,
                      height: 30,
                      borderRadius: "50%",
                      backgroundColor: PIECER_COLORS.white,
                    }}
                  />
                </div>
              </div>

              {/* Templat cepat */}
              <div style={{ fontSize: 18, fontWeight: 600, color: PIECER_COLORS.stone, marginBottom: 10 }}>
                Templat cepat
              </div>
              <div
                style={{
                  borderRadius: 26,
                  backgroundColor: PIECER_COLORS.white,
                  border: "1px solid rgba(13,13,15,0.08)",
                  padding: "20px",
                  display: "flex",
                  flexWrap: "wrap",
                  gap: 10,
                  marginBottom: 22,
                }}
              >
                {["Sekali sehari 20.00", "Tiga kali sehari", "Setelah makan (12.30 dan 19.00)"].map((t) => (
                  <div
                    key={t}
                    style={{
                      padding: "12px 20px",
                      borderRadius: 999,
                      border: "1px solid rgba(13,13,15,0.14)",
                      fontSize: 17,
                      fontWeight: 700,
                      color: PIECER_COLORS.ink,
                    }}
                  >
                    {t}
                  </div>
                ))}
              </div>

              {/* Jadwal waktu (maks. 5) */}
              <div style={{ fontSize: 18, fontWeight: 600, color: PIECER_COLORS.stone, marginBottom: 10 }}>
                Jadwal waktu (maks. 5)
              </div>
              <div
                style={{
                  borderRadius: 26,
                  backgroundColor: PIECER_COLORS.white,
                  border: "1px solid rgba(13,13,15,0.08)",
                  padding: "14px 24px",
                  marginBottom: 22,
                }}
              >
                {["08:00", "13:00", "20:00"].map((tm, idx) => (
                  <div
                    key={tm}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "space-between",
                      padding: "18px 0",
                      borderBottom: idx < 2 ? "1px solid rgba(13,13,15,0.08)" : "none",
                    }}
                  >
                    <span style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.ink }}>{tm}</span>
                    <div
                      style={{
                        width: 58,
                        height: 34,
                        borderRadius: 999,
                        backgroundColor: PIECER_COLORS.ink,
                        padding: 3,
                        display: "flex",
                        justifyContent: "flex-end",
                        alignItems: "center",
                      }}
                    >
                      <div style={{ width: 26, height: 26, borderRadius: "50%", backgroundColor: PIECER_COLORS.white }} />
                    </div>
                  </div>
                ))}
              </div>

              {/* Hari aktif */}
              <div style={{ fontSize: 18, fontWeight: 600, color: PIECER_COLORS.stone, marginBottom: 10 }}>
                Hari aktif & interval ulangi
              </div>
              <div style={{ display: "flex", gap: 8 }}>
                {["Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"].map((d) => (
                  <div
                    key={d}
                    style={{
                      flex: 1,
                      padding: "14px 0",
                      borderRadius: 999,
                      backgroundColor: "rgba(52, 211, 153, 0.16)",
                      textAlign: "center",
                      fontSize: 17,
                      fontWeight: 700,
                      color: PIECER_COLORS.ink,
                    }}
                  >
                    {d}
                  </div>
                ))}
              </div>
            </PhoneFrameV160>
          ) : (
            /* HALF 2: 8 Insight Baru Carousel + 7-Day Bar Chart (Screenshots 1, 2, 3) */
            <PhoneFrameV160 activeTabIndex={0}>
              {/* Header Badge */}
              <div
                style={{
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  marginTop: 8,
                  marginBottom: 18,
                }}
              >
                <span style={{ fontSize: 28, fontWeight: 800, color: PIECER_COLORS.white }}>
                  Insight
                </span>
                <span
                  style={{
                    padding: "7px 16px",
                    borderRadius: 999,
                    backgroundColor: "rgba(52, 211, 153, 0.15)",
                    border: "1px solid rgba(52, 211, 153, 0.45)",
                    color: PIECER_COLORS.mint,
                    fontSize: 17,
                    fontWeight: 800,
                  }}
                >
                  8 Insight Baru
                </span>
              </div>

              {/* Horizontal Carousel of Insights */}
              <div style={{ overflow: "hidden", marginBottom: 24 }}>
                <div
                  style={{
                    display: "flex",
                    gap: 16,
                    transform: `translateX(${insightScrollX}px)`,
                  }}
                >
                  {INSIGHTS.map((ins) => (
                    <div
                      key={ins.title}
                      style={{
                        minWidth: 480,
                        borderRadius: 26,
                        backgroundColor: PIECER_COLORS.charcoal,
                        border: "1.5px solid rgba(255,255,255,0.1)",
                        padding: "24px 26px",
                      }}
                    >
                      <div
                        style={{
                          fontSize: 18,
                          fontWeight: 700,
                          color: ins.accent,
                          marginBottom: 10,
                        }}
                      >
                        {ins.title}
                      </div>
                      <div
                        style={{
                          fontSize: 22,
                          fontWeight: 600,
                          color: PIECER_COLORS.white,
                          lineHeight: 1.4,
                        }}
                      >
                        {ins.body}
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              {/* Pieces Summary Card */}
              <div
                style={{
                  borderRadius: 26,
                  backgroundColor: PIECER_COLORS.charcoal,
                  border: "1px solid rgba(255,255,255,0.08)",
                  padding: "24px 28px",
                  display: "flex",
                  alignItems: "center",
                  gap: 24,
                  marginBottom: 22,
                }}
              >
                <svg width="110" height="110" viewBox="0 0 120 120">
                  <circle cx="60" cy="60" r="46" fill="none" stroke="rgba(255,255,255,0.08)" strokeWidth="15" />
                  <circle
                    cx="60"
                    cy="60"
                    r="46"
                    fill="none"
                    stroke={PIECER_COLORS.mint}
                    strokeWidth="15"
                    strokeDasharray="289"
                    strokeDashoffset="44"
                    strokeLinecap="round"
                    transform="rotate(-90 60 60)"
                  />
                </svg>
                <div style={{ flex: 1 }}>
                  <div style={{ fontSize: 24, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 10 }}>
                    Pieces
                  </div>
                  <div style={{ display: "flex", justifyContent: "space-between", fontSize: 19, marginBottom: 6 }}>
                    <span style={{ color: PIECER_COLORS.stone }}>Keinginan</span>
                    <span style={{ color: PIECER_COLORS.coral, fontWeight: 700 }}>-Rp24.700</span>
                  </div>
                  <div style={{ display: "flex", justifyContent: "space-between", fontSize: 19 }}>
                    <span style={{ color: PIECER_COLORS.stone }}>Tabungan</span>
                    <span style={{ color: PIECER_COLORS.mint, fontWeight: 700 }}>Rp24.700</span>
                  </div>
                </div>
              </div>

              {/* Pengeluaran 7 Hari Terakhir (Screenshots 1-3) */}
              <div
                style={{
                  borderRadius: 28,
                  backgroundColor: PIECER_COLORS.charcoal,
                  border: "1px solid rgba(255,255,255,0.08)",
                  padding: "26px 28px",
                  flex: 1,
                  marginBottom: 92,
                  display: "flex",
                  flexDirection: "column",
                }}
              >
                <div style={{ fontSize: 22, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 24 }}>
                  Pengeluaran 7 Hari Terakhir
                </div>
                <div
                  style={{
                    flex: 1,
                    display: "flex",
                    alignItems: "flex-end",
                    justifyContent: "space-between",
                    gap: 14,
                    paddingBottom: 10,
                  }}
                >
                  {[
                    { day: "Jum 11", h: 240, active: false },
                    { day: "Sab 12", h: 14, active: false },
                    { day: "Min 13", h: 14, active: false },
                    { day: "Sen 14", h: 14, active: false },
                    { day: "Sel 15", h: 14, active: false },
                    { day: "Rab 16", h: 14, active: false },
                    { day: "Kam 17", h: 38, active: true },
                  ].map((b) => (
                    <div
                      key={b.day}
                      style={{
                        flex: 1,
                        display: "flex",
                        flexDirection: "column",
                        alignItems: "center",
                        gap: 12,
                      }}
                    >
                      <div
                        style={{
                          width: "68%",
                          height: b.h,
                          borderRadius: 14,
                          backgroundColor:
                            b.h > 20
                              ? b.active
                                ? PIECER_COLORS.coral
                                : "rgba(248, 113, 113, 0.72)"
                              : "rgba(255,255,255,0.08)",
                        }}
                      />
                      <span
                        style={{
                          fontSize: 15,
                          fontWeight: b.active ? 700 : 500,
                          color: b.active ? PIECER_COLORS.white : PIECER_COLORS.stone,
                        }}
                      >
                        {b.day}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            </PhoneFrameV160>
          )}
        </div>

        {/* Click Ripple & Cursor on TUNDA 1 JAM */}
        {!isInsightsPhase && (
          <>
            <ClickRipple x={540} y={404} clickFrame={tundaClick} color={PIECER_COLORS.mint} />
            {cursorOp > 0 && (
              <MouseCursor x={cursorX} y={cursorY} clickFrame={tundaClick} opacity={cursorOp} />
            )}
          </>
        )}
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
