import React from "react";
import { FONT_SANS, PIECER_COLORS } from "../theme";

interface PhoneFrameProps {
  activeTab?: "home" | "transaksi" | "statistik" | "none";
  hideBottomNav?: boolean;
  topBarTitle?: string;
  showCloseIcon?: boolean;
  children: React.ReactNode;
}

export const PhoneFrame: React.FC<PhoneFrameProps> = ({
  activeTab = "home",
  hideBottomNav = false,
  topBarTitle = "PIECER",
  showCloseIcon = false,
  children,
}) => {
  return (
    <div
      style={{
        width: 780,
        height: 1520,
        borderRadius: 56,
        backgroundColor: PIECER_COLORS.ink,
        border: "3px solid rgba(255,255,255,0.16)",
        boxShadow:
          "0 40px 100px rgba(0,0,0,0.85), inset 0 1px 0 rgba(255,255,255,0.12)",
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
          color: PIECER_COLORS.white,
          fontSize: 18,
          fontWeight: 600,
          flexShrink: 0,
        }}
      >
        <span>19:20</span>
        {/* Camera punch-hole */}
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
          {/* Wi-Fi */}
          <svg width="20" height="16" viewBox="0 0 24 18" fill="none">
            <path
              d="M2 6C7.5 1 16.5 1 22 6M5.5 10C9 6.8 15 6.8 18.5 10M9 14C10.7 12.4 13.3 12.4 15 14"
              stroke={PIECER_COLORS.white}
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
              border: "1.5px solid rgba(255,255,255,0.7)",
              padding: 2,
              display: "flex",
              alignItems: "center",
            }}
          >
            <div
              style={{
                width: "65%",
                height: "100%",
                backgroundColor: PIECER_COLORS.white,
                borderRadius: 1.5,
              }}
            />
          </div>
        </div>
      </div>

      {/* App Top Bar */}
      <div
        style={{
          height: 64,
          padding: "0 28px",
          display: "flex",
          alignItems: "center",
          gap: 18,
          flexShrink: 0,
        }}
      >
        {showCloseIcon && (
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
            <path
              d="M18 6L6 18M6 6L18 18"
              stroke={PIECER_COLORS.white}
              strokeWidth="2.4"
              strokeLinecap="round"
            />
          </svg>
        )}
        <span
          style={{
            fontSize: 24,
            fontWeight: 700,
            color: PIECER_COLORS.white,
            letterSpacing: showCloseIcon ? "0em" : "0.04em",
          }}
        >
          {topBarTitle}
        </span>
      </div>

      {/* Screen Body */}
      <div
        style={{
          flex: 1,
          padding: "8px 26px 20px",
          display: "flex",
          flexDirection: "column",
          overflow: "hidden",
        }}
      >
        {children}
      </div>

      {/* Bottom Navigation Bar */}
      {!hideBottomNav && (
        <div
          style={{
            height: 108,
            backgroundColor: "#141416",
            borderTop: "1px solid rgba(255,255,255,0.08)",
            padding: "0 26px",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            flexShrink: 0,
          }}
        >
          {/* Home */}
          <NavTab
            label="Home"
            active={activeTab === "home"}
            icon={
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
                <path
                  d="M3 10.5L12 3L21 10.5V20C21 20.55 20.55 21 20 21H15V14H9V21H4C3.45 21 3 20.55 3 20V10.5Z"
                  fill={activeTab === "home" ? PIECER_COLORS.white : "none"}
                  stroke={activeTab === "home" ? PIECER_COLORS.white : PIECER_COLORS.stone}
                  strokeWidth="2"
                />
              </svg>
            }
          />
          {/* Transaksi */}
          <NavTab
            label="Transaksi"
            active={activeTab === "transaksi"}
            icon={
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
                <rect
                  x="5"
                  y="3"
                  width="14"
                  height="18"
                  rx="2.5"
                  stroke={activeTab === "transaksi" ? PIECER_COLORS.white : PIECER_COLORS.stone}
                  strokeWidth="2"
                />
                <path
                  d="M9 8H15M9 12H15M9 16H12"
                  stroke={activeTab === "transaksi" ? PIECER_COLORS.white : PIECER_COLORS.stone}
                  strokeWidth="2"
                  strokeLinecap="round"
                />
              </svg>
            }
          />
          {/* White + FAB */}
          <div
            style={{
              width: 72,
              height: 72,
              borderRadius: "50%",
              backgroundColor: PIECER_COLORS.white,
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              boxShadow: "0 8px 24px rgba(255,255,255,0.18)",
            }}
          >
            <svg width="30" height="30" viewBox="0 0 24 24" fill="none">
              <path
                d="M12 5V19M5 12H19"
                stroke={PIECER_COLORS.ink}
                strokeWidth="2.6"
                strokeLinecap="round"
              />
            </svg>
          </div>
          {/* Statistik */}
          <NavTab
            label="Statistik"
            active={activeTab === "statistik"}
            icon={
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
                <path
                  d="M6 18V12M12 18V6M18 18V10"
                  stroke={activeTab === "statistik" ? PIECER_COLORS.white : PIECER_COLORS.stone}
                  strokeWidth="3"
                  strokeLinecap="round"
                />
              </svg>
            }
          />
          {/* Lainnya */}
          <NavTab
            label=""
            active={false}
            icon={
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
                <circle cx="6" cy="12" r="2" fill={PIECER_COLORS.stone} />
                <circle cx="12" cy="12" r="2" fill={PIECER_COLORS.stone} />
                <circle cx="18" cy="12" r="2" fill={PIECER_COLORS.stone} />
              </svg>
            }
          />
        </div>
      )}
    </div>
  );
};

const NavTab: React.FC<{
  label: string;
  active: boolean;
  icon: React.ReactNode;
}> = ({ label, active, icon }) => (
  <div
    style={{
      width: 94,
      height: 76,
      borderRadius: 24,
      backgroundColor: active ? PIECER_COLORS.graphite : "transparent",
      display: "flex",
      flexDirection: "column",
      alignItems: "center",
      justifyContent: "center",
      gap: 4,
    }}
  >
    {icon}
    {active && label && (
      <span
        style={{
          fontSize: 13,
          fontWeight: 600,
          color: PIECER_COLORS.white,
        }}
      >
        {label}
      </span>
    )}
  </div>
);
