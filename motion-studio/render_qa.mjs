import fs from "fs";
import path from "path";
import { createRequire } from "module";

const require = createRequire(path.resolve("package.json"));
const { bundle } = require("@remotion/bundler");
const { selectComposition, renderStill } = require("@remotion/renderer");

const BROWSER_EXEC = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const QA_FRAMES = [80, 140, 186, 190, 280, 420, 640, 820, 1028, 1200, 1500, 1770];
const outDir = path.resolve("qa_frames");
fs.mkdirSync(outDir, { recursive: true });

console.log("Bundling Remotion project...");
const serveUrl = await bundle({
  entryPoint: path.resolve("src/index.tsx"),
  publicDir: path.resolve("public"),
});

const comp = await selectComposition({
  serveUrl,
  id: "MainComp",
  browserExecutable: BROWSER_EXEC,
});

for (const fr of QA_FRAMES) {
  const output = path.join(outDir, `qa_${fr}.png`);
  await renderStill({
    composition: comp,
    serveUrl,
    output,
    frame: fr,
    browserExecutable: BROWSER_EXEC,
  });
  console.log(`Rendered qa_${fr}.png`);
}

const coverComp = await selectComposition({
  serveUrl,
  id: "CoverComp",
  browserExecutable: BROWSER_EXEC,
});
await renderStill({
  composition: coverComp,
  serveUrl,
  output: path.resolve("PIECER_COVER_GRID_SAFE.png"),
  frame: 0,
  browserExecutable: BROWSER_EXEC,
});
console.log("Rendered PIECER_COVER_GRID_SAFE.png");
