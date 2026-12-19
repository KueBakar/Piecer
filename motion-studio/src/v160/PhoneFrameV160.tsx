import React from "react";
import { FONT_SANS, PIECER_COLORS } from "../theme";

interface PhoneFrameV160Props {
  activeTabIndex?: number; // 0..3 continuous float for draggable knob demo!
  hideBottomNav?: boolean;
  hideTopBar?: boolean;
  topBarTitle?: string;
  showCloseIcon?: boolean;
  showBackIcon?: boolean;
  lightMode?: boolean;
  plusRotationDeg?: number;
  pillScale?: number;
  pillOffsetY?: number;
  children: React.ReactNode;
}

export const PhoneFrameV160: React.FC<PhoneFrameV160Props> = ({
  activeTabIndex = 0,
  hideBottomNav = false,
  hideTopBar = false,
  topBarTitle = "PIECER",
  showCloseIcon = false,
  showBackIcon = false,
  lightMode = false,
  plusRotationDeg = 0,
  pillScale = 1,
  pillOffsetY = 0,
  children,
}) => {
  const bg = lightMode ? PIECER_COLORS.snow : PIECER_COLORS.ink;
  const fg = lightMode ? PIECER_COLORS.ink : PIECER_COLORS.white;
  const pillBg = lightMode ? "rgba(255, 255, 255, 0.94)" : "rgba(24, 24, 27, 0.94)";
  const pillBorder = lightMode ? "1.5px solid rgba(13, 13, 15, 0.12)" : "1.5px solid rgba(255, 255, 255, 0.14)";
  const capsuleBg = lightMode ? "rgba(13, 13, 15, 0.09)" : "rgba(255, 255, 255, 0.13)";
  const iconMuted = lightMode ? "rgba(13, 13, 15, 0.58)" : "rgba(255, 255, 255, 0.62)";
  const plusBtnBg = lightMode ? PIECER_COLORS.ink : PIECER_COLORS.white;
  const plusBtnFg = lightMode ? PIECER_COLORS.white : PIECER_COLORS.ink;

  // Pill width = 4 equal slots of 114px + 12px horizontal padding = 480px
  const slotWidth = 114;
  const pillPad = 10;
  const clampedTab = Math.max(0, Math.min(3, activeTabIndex));
  const capsuleLeft = pillPad + clampedTab * slotWidth;

  return (
    <div
      style={{
        width: 780,
        height: 1520,
        borderRadius: 56,
        backgroundColor: bg,
        border: lightMode ? "3px solid rgba(255,255,255,0.35)" : "3px solid rgba(255,255,255,0.16)",
        boxShadow: "0 40px 100px rgba(0,0,0,0.85), inset 0 1px 0 rgba(255,255,255,0.12)",
        display: "flex",
        flexDirection: "column",
        overflow: "hidden",
        position: "relative",
        fontFamily: FONT_SANS,
      }}
    >
      {/* Android Status Bar */}
      <div
        style={{
          height: 54,
          padding: "0 34px",
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          color: fg,
          fontSize: 18,
          fontWeight: 600,
          flexShrink: 0,
          zIndex: 5,
        }}
      >
        <span>09:23</span>
        <div
          style={{
            width: 24,
            height: 24,
            borderRadius: "50%",
            backgroundColor: "#000000",
            border: "1.5px solid rgba(255,255,255,0.12)",
          }}
        />
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <svg width="20" height="16" viewBox="0 0 24 18" fill="none">
            <path
              d="M2 6C7.5 1 16.5 1 22 6M5.5 10C9 6.8 15 6.8 18.5 10M9 14C10.7 12.4 13.3 12.4 15 14"
              stroke={fg}
              strokeWidth="2.2"
              strokeLinecap="round"
            />
          </svg>
          <span style={{ fontSize: 17 }}>65%</span>
          <div
            style={{
              width: 30,
              height: 15,
              borderRadius: 4,
              border: `1.5px solid ${lightMode ? "rgba(13,13,15,0.7)" : "rgba(255,255,255,0.7)"}`,
              padding: 2,
              display: "flex",
              alignItems: "center",
            }}
          >
            <div
              style={{
                width: "65%",
                height: "100%",
                backgroundColor: fg,
                borderRadius: 1.5,
              }}
            />
          </div>
        </div>
      </div>

      {/* App Top Bar */}
      {!hideTopBar && (
        <div
          style={{
            height: 60,
            padding: "0 28px",
            display: "flex",
            alignItems: "center",
            gap: 18,
            flexShrink: 0,
            zIndex: 5,
          }}
        >
          {showCloseIcon && (
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
              <path d="M18 6L6 18M6 6L18 18" stroke={fg} strokeWidth="2.4" strokeLinecap="round" />
            </svg>
          )}
          {showBackIcon && (
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
              <path
                d="M19 12H5M5 12L12 19M5 12L12 5"
                stroke={fg}
                strokeWidth="2.4"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          )}
          <span
            style={{
              fontSize: 24,
              fontWeight: 700,
              color: fg,
              letterSpacing: showCloseIcon || showBackIcon ? "0em" : "0.04em",
            }}
          >
            {topBarTitle}
          </span>
        </div>
      )}

      {/* Screen Body */}
      <div
        style={{
          flex: 1,
          padding: hideTopBar ? "10px 26px 24px" : "8px 26px 24px",
          display: "flex",
          flexDirection: "column",
          overflow: "hidden",
          position: "relative",
        }}
      >
        {children}
      </div>

      {/* Floating Pill Navigation (v1.6.0 exact design!) */}
      {!hideBottomNav && (
        <>
          {/* Smooth single-gradient bottom edge fade (no hard line!) */}
          <div
            style={{
              position: "absolute",
              left: 0,
              right: 0,
              bottom: 0,
              height: 168,
              background: lightMode
                ? "linear-gradient(to top, rgba(244,244,245,0.98) 0%, rgba(244,244,245,0.82) 48%, rgba(244,244,245,0) 100%)"
                : "linear-gradient(to top, rgba(13,13,15,0.98) 0%, rgba(13,13,15,0.82) 48%, rgba(13,13,15,0) 100%)",
              pointerEvents: "none",
              zIndex: 12,
            }}
          />

          {/* Centered Floating Group: 4-tab Pill + Separate Circular (+) Button */}
          <div
            style={{
              position: "absolute",
              left: 0,
              right: 0,
              bottom: 30,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              gap: 18,
              zIndex: 15,
              transform: `translateY(${pillOffsetY}px) scale(${pillScale})`,
            }}
          >
            {/* Floating Pill Container (hairline border instead of drop shadow!) */}
            <div
              style={{
                width: slotWidth * 4 + pillPad * 2,
                height: 98,
                borderRadius: 999,
                backgroundColor: pillBg,
                border: pillBorder,
                position: "relative",
                display: "flex",
                alignItems: "center",
                padding: `0 ${pillPad}px`,
              }}
            >
              {/* Symmetrical capsule active indicator (draggable knob!) */}
              <div
                style={{
                  position: "absolute",
                  left: capsuleLeft,
                  top: 9,
                  width: slotWidth,
                  height: 78,
                  borderRadius: 999,
                  backgroundColor: capsuleBg,
                }}
              />

              {/* Slot 0: Home */}
              <div
                style={{
                  width: slotWidth,
                  height: 78,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  zIndex: 2,
                }}
              >
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none">
                  <path
                    d="M3 10.5L12 3L21 10.5V20C21 20.55 20.55 21 20 21H15V14.5H9V21H4C3.45 21 3 20.55 3 20V10.5Z"
                    fill={Math.round(clampedTab) === 0 ? fg : "none"}
                    stroke={Math.round(clampedTab) === 0 ? fg : iconMuted}
                    strokeWidth="2"
                    strokeLinejoin="round"
                  />
                </svg>
              </div>

              {/* Slot 1: Transaksi */}
              <div
                style={{
                  width: slotWidth,
                  height: 78,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  zIndex: 2,
                }}
              >
                <svg width="26" height="26" viewBox="0 0 24 24" fill="none">
                  <path
                    d="M5 3H19V21L16.5 19.2L14 21L12 19.2L10 21L7.5 19.2L5 21V3Z"
                    stroke={Math.round(clampedTab) === 1 ? fg : iconMuted}
                    strokeWidth="2.1"
                    strokeLinejoin="round"
                  />
                  <path
                    d="M8.5 8H15.5M8.5 12H15.5M8.5 16H12.5"
                    stroke={Math.round(clampedTab) === 1 ? fg : iconMuted}
                    strokeWidth="2"
                    strokeLinecap="round"
                  />
                </svg>
              </div>

              {/* Slot 2: Statistik */}
              <div
                style={{
                  width: slotWidth,
                  height: 78,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  zIndex: 2,
                }}
              >
                <svg width="26" height="26" viewBox="0 0 24 24" fill="none">
                  <rect
                    x="4"
                    y="12"
                    width="3.6"
                    height="8"
                    rx="1.2"
                    fill={Math.round(clampedTab) === 2 ? fg : iconMuted}
                  />
                  <rect
                    x="10.2"
                    y="5"
                    width="3.6"
                    height="15"
                    rx="1.2"
                    fill={Math.round(clampedTab) === 2 ? fg : iconMuted}
                  />
                  <rect
                    x="16.4"
                    y="9"
                    width="3.6"
                    height="11"
                    rx="1.2"
                    fill={Math.round(clampedTab) === 2 ? fg : iconMuted}
                  />
                </svg>
              </div>

              {/* Slot 3: Lainnya (three dots) */}
              <div
                style={{
                  width: slotWidth,
                  height: 78,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  zIndex: 2,
                }}
              >
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none">
                  <circle cx="6" cy="12" r="2.2" fill={Math.round(clampedTab) === 3 ? fg : iconMuted} />
                  <circle cx="12" cy="12" r="2.2" fill={Math.round(clampedTab) === 3 ? fg : iconMuted} />
                  <circle cx="18" cy="12" r="2.2" fill={Math.round(clampedTab) === 3 ? fg : iconMuted} />
                </svg>
              </div>
            </div>

            {/* Separate Circular (+) Button */}
            <div
              style={{
                width: 98,
                height: 98,
                borderRadius: "50%",
                backgroundColor: plusBtnBg,
                border: lightMode ? "1.5px solid rgba(255,255,255,0.16)" : "1.5px solid rgba(13,13,15,0.15)",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
              }}
            >
              <svg
                width="34"
                height="34"
                viewBox="0 0 24 24"
                fill="none"
                style={{ transform: `rotate(${plusRotationDeg}deg)` }}
              >
                <path
                  d="M12 5V19M5 12H19"
                  stroke={plusBtnFg}
                  strokeWidth="2.5"
                  strokeLinecap="round"
                />
              </svg>
            </div>
          </div>
        </>
      )}
    </div>
  );
};
