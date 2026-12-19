import React from "react";
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from "remotion";
import { ClickRipple, MouseCursor } from "../../components/CursorAndRipple";
import { APPLE_SPRING, FONT_SANS, PIECER_COLORS } from "../../theme";
import { PhoneFrameV160 } from "../PhoneFrameV160";

interface WalletData {
  name: string;
  type: string;
  balance: number;
  income: string;
  expense: string;
  tint: string;
  icon: "all" | "ewallet" | "cash";
}

const WALLETS: WalletData[] = [
  {
    name: "Semua dompet",
    type: "Total saldo",
    balance: 15000,
    income: "Rp38.000",
    expense: "Rp57.000",
    tint: "#1C1C1E",
    icon: "all",
  },
  {
    name: "OVO",
    type: "E-wallet",
    balance: 495000,
    income: "Rp250.000",
    expense: "Rp120.000",
    tint: "#231F29",
    icon: "ewallet",
  },
  {
    name: "Tunai",
    type: "Cash",
    balance: 2863000,
    income: "Rp2.788.000",
    expense: "Rp35.000",
    tint: "#19231F",
    icon: "cash",
  },
];

function formatRp(n: number): string {
  return "Rp" + Math.round(n).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ".");
}

export const Act3WalletStack: React.FC = () => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enterSpring = spring({ frame, fps, config: APPLE_SPRING });

  // Focal zoom 1.14x on the Wallet Stack (frames 85..345)
  const zoomIn = interpolate(frame, [85, 112], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomOut = interpolate(frame, [355, 382], [0, 1], {
    extrapolateLeft: "clamp",
    extrapolateRight: "clamp",
    easing: Easing.inOut(Easing.poly(4)),
  });
  const zoomFactor = zoomIn - zoomOut;
  const camScale = 1 + zoomFactor * 0.14;
  const camY = zoomFactor * 220;

  // Card switch timestamps: tap 1 at f196 (-> OVO), tap 2 at f256 (-> Tunai)
  const tap1 = 196;
  const tap2 = 256;
  const eyeTap = 348;

  const activeIdx = frame < tap1 + 8 ? 0 : frame < tap2 + 8 ? 1 : 2;
  const hideBalance = frame >= eyeTap + 2;

  // Lift/tuck animation for outgoing card
  let frontLiftY = 0;
  let frontLiftScale = 1;
  let frontLiftOp = 1;
  if (frame >= tap1 && frame < tap1 + 14) {
    const t = (frame - tap1) / 14;
    if (t < 0.55) {
      const k = Easing.out(Easing.cubic)(t / 0.55);
      frontLiftY = -k * 64;
      frontLiftScale = 1 - k * 0.05;
      frontLiftOp = 1 - k * 0.35;
    } else {
      const k = Easing.out(Easing.cubic)((t - 0.55) / 0.45);
      frontLiftY = (1 - k) * 28;
      frontLiftScale = 0.96 + k * 0.04;
      frontLiftOp = 0.7 + k * 0.3;
    }
  } else if (frame >= tap2 && frame < tap2 + 14) {
    const t = (frame - tap2) / 14;
    if (t < 0.55) {
      const k = Easing.out(Easing.cubic)(t / 0.55);
      frontLiftY = -k * 64;
      frontLiftScale = 1 - k * 0.05;
      frontLiftOp = 1 - k * 0.35;
    } else {
      const k = Easing.out(Easing.cubic)((t - 0.55) / 0.45);
      frontLiftY = (1 - k) * 28;
      frontLiftScale = 0.96 + k * 0.04;
      frontLiftOp = 0.7 + k * 0.3;
    }
  }

  // Balance count-up animation when switching cards
  let displayBalance = WALLETS[activeIdx].balance;
  if (activeIdx === 1) {
    const p = interpolate(frame, [tap1 + 8, tap1 + 42], [0.2, 1], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.out(Easing.cubic),
    });
    displayBalance = WALLETS[1].balance * p;
  } else if (activeIdx === 2) {
    const p = interpolate(frame, [tap2 + 8, tap2 + 78], [0.15, 1], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.out(Easing.cubic),
    });
    displayBalance = WALLETS[2].balance * p;
  }

  const frontWallet = WALLETS[activeIdx];
  const backWallet1 = WALLETS[(activeIdx + 1) % 3];
  const backWallet2 = WALLETS[(activeIdx + 2) % 3];

  // Cursor inside 1080x1920 stage:
  // Phone top-left (150, 200). StatusBar 54 + TopBar 60 + Greeting ~74 -> Wallet card center ~(540, 565)
  // Eye button at right of greeting row: x = 150 + 26 + 728 - 29 = 875, y = 200 + 54 + 60 + 8 + 29 = 351
  let cursorOp = 0;
  let cursorX = 540;
  let cursorY = 565;
  let currentClick: number | undefined = undefined;

  if (frame >= 166 && frame < 378) {
    cursorOp = Math.min(
      interpolate(frame, [166, 176], [0, 1], { extrapolateLeft: "clamp", extrapolateRight: "clamp" }),
      interpolate(frame, [364, 378], [1, 0], { extrapolateLeft: "clamp", extrapolateRight: "clamp" })
    );
  }
  if (frame < 224) {
    cursorX = interpolate(frame, [166, 190], [740, 540], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.out(Easing.cubic),
    });
    cursorY = interpolate(frame, [166, 190], [760, 565], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.out(Easing.cubic),
    });
    currentClick = tap1;
  } else if (frame < 290) {
    cursorX = 540;
    cursorY = 565;
    currentClick = tap2;
  } else {
    cursorX = interpolate(frame, [318, 344], [540, 875], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.inOut(Easing.cubic),
    });
    cursorY = interpolate(frame, [318, 344], [565, 351], {
      extrapolateLeft: "clamp",
      extrapolateRight: "clamp",
      easing: Easing.inOut(Easing.cubic),
    });
    currentClick = eyeTap;
  }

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
          <PhoneFrameV160 activeTabIndex={0}>
            {/* Greeting Row + Eye Toggle (Screenshot 6) */}
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                marginTop: 8,
                marginBottom: 20,
              }}
            >
              <span style={{ fontSize: 34, fontWeight: 800, color: PIECER_COLORS.white }}>
                Selamat pagi
              </span>
              <div
                style={{
                  width: 58,
                  height: 58,
                  borderRadius: "50%",
                  backgroundColor: hideBalance ? PIECER_COLORS.white : PIECER_COLORS.charcoal,
                  border: "1px solid rgba(255,255,255,0.14)",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                }}
              >
                <svg width="26" height="26" viewBox="0 0 24 24" fill="none">
                  <path
                    d="M2 12C4.5 7 8 5 12 5C16 5 19.5 7 22 12C19.5 17 16 19 12 19C8 19 4.5 17 2 12Z"
                    stroke={hideBalance ? PIECER_COLORS.ink : PIECER_COLORS.white}
                    strokeWidth="2"
                  />
                  <circle
                    cx="12"
                    cy="12"
                    r="3"
                    fill={hideBalance ? PIECER_COLORS.ink : PIECER_COLORS.white}
                  />
                  {hideBalance && (
                    <path
                      d="M4 20L20 4"
                      stroke={PIECER_COLORS.ink}
                      strokeWidth="2.2"
                      strokeLinecap="round"
                    />
                  )}
                </svg>
              </div>
            </div>

            {/* Stacked Wallet Cards (2 peeking behind!) */}
            <div style={{ position: "relative", paddingTop: 28, marginBottom: 14 }}>
              {/* Back-most peeking card */}
              <div
                style={{
                  position: "absolute",
                  top: 0,
                  left: 38,
                  right: 38,
                  height: 56,
                  borderRadius: 24,
                  backgroundColor: backWallet2.tint,
                  border: "1px solid rgba(255,255,255,0.09)",
                }}
              />
              {/* Middle peeking card */}
              <div
                style={{
                  position: "absolute",
                  top: 12,
                  left: 18,
                  right: 18,
                  height: 56,
                  borderRadius: 26,
                  backgroundColor: backWallet1.tint,
                  border: "1px solid rgba(255,255,255,0.11)",
                }}
              />

              {/* Front Active Wallet Card */}
              <div
                style={{
                  position: "relative",
                  borderRadius: 30,
                  backgroundColor: frontWallet.tint,
                  border: "1.5px solid rgba(255,255,255,0.15)",
                  padding: "26px 28px",
                  boxShadow: "0 20px 50px rgba(0,0,0,0.5)",
                  transform: `translateY(${frontLiftY}px) scale(${frontLiftScale})`,
                  opacity: frontLiftOp,
                }}
              >
                <div
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    marginBottom: 16,
                  }}
                >
                  <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
                    <div
                      style={{
                        width: 44,
                        height: 44,
                        borderRadius: "50%",
                        backgroundColor: "rgba(255,255,255,0.1)",
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                      }}
                    >
                      <svg width="21" height="21" viewBox="0 0 24 24" fill="none">
                        <rect
                          x="3"
                          y="6"
                          width="18"
                          height="13"
                          rx="3"
                          stroke={PIECER_COLORS.white}
                          strokeWidth="2"
                        />
                        <path
                          d="M16 12H21"
                          stroke={PIECER_COLORS.white}
                          strokeWidth="2"
                          strokeLinecap="round"
                        />
                      </svg>
                    </div>
                    <span style={{ fontSize: 23, fontWeight: 700, color: PIECER_COLORS.white }}>
                      {frontWallet.name}
                    </span>
                  </div>
                  <span style={{ fontSize: 18, fontWeight: 600, color: PIECER_COLORS.stone }}>
                    {frontWallet.type}
                  </span>
                </div>

                {/* Counting-up Balance */}
                <div
                  style={{
                    fontSize: 54,
                    fontWeight: 800,
                    color: PIECER_COLORS.white,
                    letterSpacing: "-0.02em",
                    marginBottom: 24,
                  }}
                >
                  {hideBalance ? "Rp •••••••" : formatRp(displayBalance)}
                </div>

                <div style={{ display: "flex", justifyContent: "space-between" }}>
                  <div>
                    <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginBottom: 4 }}>
                      Pemasukan siklus ini
                    </div>
                    <div style={{ fontSize: 25, fontWeight: 700, color: PIECER_COLORS.mint }}>
                      {hideBalance ? "Rp •••••" : frontWallet.income}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginBottom: 4 }}>
                      Pengeluaran siklus ini
                    </div>
                    <div style={{ fontSize: 25, fontWeight: 700, color: PIECER_COLORS.coral }}>
                      {hideBalance ? "Rp •••••" : frontWallet.expense}
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Pagination Indicator Dots */}
            <div
              style={{
                display: "flex",
                justifyContent: "center",
                gap: 8,
                marginBottom: 22,
              }}
            >
              {[0, 1, 2].map((i) => (
                <div
                  key={i}
                  style={{
                    width: i === activeIdx ? 28 : 9,
                    height: 9,
                    borderRadius: 999,
                    backgroundColor: i === activeIdx ? PIECER_COLORS.white : "rgba(255,255,255,0.28)",
                  }}
                />
              ))}
            </div>

            {/* Boleh Jajan Hari Ini */}
            <div
              style={{
                borderRadius: 28,
                backgroundColor: PIECER_COLORS.charcoal,
                border: "1px solid rgba(255,255,255,0.08)",
                padding: "24px 28px",
                marginBottom: 18,
              }}
            >
              <div style={{ fontSize: 21, fontWeight: 700, color: PIECER_COLORS.white, marginBottom: 8 }}>
                Boleh Jajan Hari Ini
              </div>
              <div style={{ fontSize: 44, fontWeight: 800, color: PIECER_COLORS.mint }}>
                {hideBalance ? "Rp •••••" : "Rp185.866"}
              </div>
              <div style={{ fontSize: 17, color: PIECER_COLORS.stone, marginTop: 6 }}>
                15 hari tersisa bulan ini
              </div>
            </div>

            {/* Pieces Ring Card */}
            <div
              style={{
                borderRadius: 28,
                backgroundColor: PIECER_COLORS.charcoal,
                border: "1px solid rgba(255,255,255,0.08)",
                padding: "24px 28px",
                display: "flex",
                alignItems: "center",
                gap: 24,
              }}
            >
              <svg width="110" height="110" viewBox="0 0 120 120">
                <circle
                  cx="60"
                  cy="60"
                  r="46"
                  fill="none"
                  stroke="rgba(255,255,255,0.08)"
                  strokeWidth="15"
                />
                <circle
                  cx="60"
                  cy="60"
                  r="46"
                  fill="none"
                  stroke={PIECER_COLORS.mint}
                  strokeWidth="15"
                  strokeDasharray="289"
                  strokeDashoffset="52"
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
                  <span style={{ color: PIECER_COLORS.coral, fontWeight: 700 }}>
                    {hideBalance ? "Rp ••••" : "-Rp23.700"}
                  </span>
                </div>
                <div style={{ display: "flex", justifyContent: "space-between", fontSize: 19 }}>
                  <span style={{ color: PIECER_COLORS.stone }}>Tabungan</span>
                  <span style={{ color: PIECER_COLORS.mint, fontWeight: 700 }}>
                    {hideBalance ? "Rp ••••" : "Rp24.700"}
                  </span>
                </div>
              </div>
            </div>
          </PhoneFrameV160>
        </div>

        {/* Click Ripples & Mouse Cursor */}
        <ClickRipple x={540} y={565} clickFrame={tap1} color={PIECER_COLORS.mint} />
        <ClickRipple x={540} y={565} clickFrame={tap2} color={PIECER_COLORS.mint} />
        <ClickRipple x={875} y={351} clickFrame={eyeTap} color={PIECER_COLORS.white} />

        {cursorOp > 0 && (
          <MouseCursor x={cursorX} y={cursorY} clickFrame={currentClick} opacity={cursorOp} />
        )}
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
