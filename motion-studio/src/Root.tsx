import React from "react";
import { Composition, staticFile } from "remotion";
import { MainComp } from "./MainComp";
import { CoverComp } from "./CoverComp";
import { FPS, TOTAL_FRAMES } from "./data/timeline";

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
    </>
  );
};
