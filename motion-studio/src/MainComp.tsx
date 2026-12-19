import React from "react";
import { AbsoluteFill, Audio, Sequence, staticFile, useCurrentFrame } from "remotion";
import { Act1Hook } from "./acts/Act1Hook";
import { Act2Conflict } from "./acts/Act2Conflict";
import { Act3Reveal } from "./acts/Act3Reveal";
import { Act4QuickEntry } from "./acts/Act4QuickEntry";
import { Act5Dashboard } from "./acts/Act5Dashboard";
import { Act6Stats } from "./acts/Act6Stats";
import { Act7Closing } from "./acts/Act7Closing";
import { ActWhipLayer } from "./components/ActWhipLayer";
import { PersistentStudioBackdrop } from "./components/PersistentStudioBackdrop";
import { SubtitleBar } from "./components/SubtitleBar";
import { WatermarkBadge } from "./components/WatermarkBadge";
import { S } from "./data/timeline";

export const MainComp: React.FC = () => {
  const frame = useCurrentFrame();

  // Adaptive glow per act (Coral for problem Acts 1-2, Mint for PIECER Acts 3-7)
  const isProblemPhase = frame < S.a3.from;
  const glowColor = isProblemPhase
    ? "rgba(248, 113, 113, 0.14)"
    : "rgba(52, 211, 153, 0.14)";
  const glowSecondary = isProblemPhase
    ? "rgba(251, 191, 36, 0.06)"
    : "rgba(255, 255, 255, 0.06)";

  return (
    <AbsoluteFill>
      {/* 1. Persistent Full-Bleed Studio Backdrop (separated from camera) */}
      <PersistentStudioBackdrop glowColor={glowColor} glowSecondary={glowSecondary} />

      {/* 2. Contiguous Zero-Overlap Act Sequences */}
      <Sequence from={S.a1.from} durationInFrames={S.a1.dur}>
        <ActWhipLayer dur={S.a1.dur} enter="none" exit="whip-left">
          <Act1Hook />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={S.a2.from} durationInFrames={S.a2.dur}>
        <ActWhipLayer dur={S.a2.dur} enter="whip-left" exit="whip-up">
          <Act2Conflict />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={S.a3.from} durationInFrames={S.a3.dur}>
        <ActWhipLayer dur={S.a3.dur} enter="zoom-punch" exit="whip-left">
          <Act3Reveal />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={S.a4.from} durationInFrames={S.a4.dur}>
        <ActWhipLayer dur={S.a4.dur} enter="whip-left" exit="whip-left">
          <Act4QuickEntry />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={S.a5.from} durationInFrames={S.a5.dur}>
        <ActWhipLayer dur={S.a5.dur} enter="whip-left" exit="whip-left">
          <Act5Dashboard />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={S.a6.from} durationInFrames={S.a6.dur}>
        <ActWhipLayer dur={S.a6.dur} enter="whip-left" exit="whip-up">
          <Act6Stats />
        </ActWhipLayer>
      </Sequence>

      <Sequence from={S.a7.from} durationInFrames={S.a7.dur}>
        <ActWhipLayer dur={S.a7.dur} enter="zoom-punch" exit="none">
          <Act7Closing />
        </ActWhipLayer>
      </Sequence>

      {/* 3. Persistent Watermark & 1-Line Subtitle (outside camera zoom) */}
      <WatermarkBadge />
      <SubtitleBar />

      {/* 4. Mastered 48kHz Stereo Audio (VO + Peak-Aligned SFX, no BGM) */}
      <Audio src={staticFile("master_audio.wav")} />
    </AbsoluteFill>
  );
};
