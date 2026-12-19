import React from "react";
import { AbsoluteFill, Audio, Sequence, staticFile, useCurrentFrame } from "remotion";
import { ActWhipLayer } from "../components/ActWhipLayer";
import { PersistentStudioBackdrop } from "../components/PersistentStudioBackdrop";
import { SubtitleBarV160 } from "./SubtitleBarV160";
import { V160_S } from "./timeline";
import { Act1Hook } from "./acts/Act1Hook";
import { Act2NavPill } from "./acts/Act2NavPill";
import { Act3WalletStack } from "./acts/Act3WalletStack";
import { Act4SuccessScreen } from "./acts/Act4SuccessScreen";
import { Act5QuickEntry } from "./acts/Act5QuickEntry";
import { Act6RemindersInsights } from "./acts/Act6RemindersInsights";
import { Act7Closing } from "./acts/Act7Closing";

export const MainCompV160: React.FC = () => {
  const frame = useCurrentFrame();

  // Adaptive ambient glow matching active Act
  let glowColor = "rgba(52, 211, 153, 0.14)";
  let glowSecondary = "rgba(255, 255, 255, 0.05)";

  if (frame >= V160_S.a4.from && frame < V160_S.a5.from) {
    const localA4 = frame - V160_S.a4.from;
    if (localA4 < 198) {
      glowColor = "rgba(248, 113, 113, 0.16)"; // Coral
    } else if (localA4 < 252) {
      glowColor = "rgba(52, 211, 153, 0.16)"; // Mint
    } else {
      glowColor = "rgba(96, 165, 250, 0.16)"; // Sky Blue
    }
  } else if (frame >= V160_S.a5.from && frame < V160_S.a6.from) {
    glowColor = "rgba(96, 165, 250, 0.13)";
    glowSecondary = "rgba(52, 211, 153, 0.08)";
  }

  return (
    <AbsoluteFill>
      {/* 1. Persistent Full-Bleed Studio Backdrop (separated from camera) */}
      <PersistentStudioBackdrop glowColor={glowColor} glowSecondary={glowSecondary} />

      {/* 2. Contiguous Zero-Overlap Sequences */}
      <Sequence from={V160_S.a1.from} durationInFrames={V160_S.a1.dur}>
        <ActWhipLayer dur={V160_S.a1.dur} enter="none" exit="whip-left">
          <Act1Hook />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={V160_S.a2.from} durationInFrames={V160_S.a2.dur}>
        <ActWhipLayer dur={V160_S.a2.dur} enter="whip-left" exit="whip-up">
          <Act2NavPill />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={V160_S.a3.from} durationInFrames={V160_S.a3.dur}>
        <ActWhipLayer dur={V160_S.a3.dur} enter="whip-up" exit="whip-left">
          <Act3WalletStack />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={V160_S.a4.from} durationInFrames={V160_S.a4.dur}>
        <ActWhipLayer dur={V160_S.a4.dur} enter="zoom-punch" exit="whip-left">
          <Act4SuccessScreen />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={V160_S.a5.from} durationInFrames={V160_S.a5.dur}>
        <ActWhipLayer dur={V160_S.a5.dur} enter="whip-left" exit="whip-left">
          <Act5QuickEntry />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={V160_S.a6.from} durationInFrames={V160_S.a6.dur}>
        <ActWhipLayer dur={V160_S.a6.dur} enter="whip-left" exit="whip-up">
          <Act6RemindersInsights />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={V160_S.a7.from} durationInFrames={V160_S.a7.dur}>
        <ActWhipLayer dur={V160_S.a7.dur} enter="zoom-punch" exit="none">
          <Act7Closing />
        </ActWhipLayer>
      </Sequence>

      {/* 3. Medium TikTok-Safe 1-Line Subtitle (outside camera zoom, no logo/username) */}
      <SubtitleBarV160 />

      {/* 4. Mastered 48kHz Stereo Audio (VO + Peak-Aligned SFX, no BGM) */}
      <Audio src={staticFile("master_v160_audio.wav")} />
    </AbsoluteFill>
  );
};
