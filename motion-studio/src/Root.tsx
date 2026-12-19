import React from "react";
import { Composition, staticFile } from "remotion";
import { MainComp } from "./MainComp";
import { CoverComp } from "./CoverComp";
import { FPS, TOTAL_FRAMES } from "./data/timeline";
import { MainCompV160 } from "./v160/MainCompV160";
import { CoverCompV160 } from "./v160/CoverCompV160";
import { V160_FPS, V160_TOTAL_FRAMES } from "./v160/timeline";

// Load local Plus Jakarta Sans fonts
const link = document.createElement("link");
link.rel = "stylesheet";
link.href = staticFile("fonts/fonts.css");
document.head.appendChild(link);

export const RemotionRoot: React.FC = () => {
  return (
    <>
      <Composition
        id="MainComp"
        component={MainComp}
        durationInFrames={TOTAL_FRAMES}
        fps={FPS}
        width={1080}
        height={1920}
      />
      <Composition
        id="CoverComp"
        component={CoverComp}
        durationInFrames={1}
        fps={FPS}
        width={1080}
        height={1920}
      />
      <Composition
        id="V160Main"
        component={MainCompV160}
        durationInFrames={V160_TOTAL_FRAMES}
        fps={V160_FPS}
        width={1080}
        height={1920}
      />
      <Composition
        id="V160Cover"
        component={CoverCompV160}
        durationInFrames={1}
        fps={V160_FPS}
        width={1080}
        height={1920}
      />
    </>
  );
};
