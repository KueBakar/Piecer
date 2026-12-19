import fs from "fs";
import path from "path";
import { createRequire } from "module";

const require = createRequire(path.resolve("package.json"));
const { bundle } = require("@remotion/bundler");
const { selectComposition, renderStill } = require("@remotion/renderer");

const BROWSER_EXEC = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const QA_FRAMES = [120, 226, 229, 495, 567, 842, 1068, 1452, 1600, 1910, 2096, 2470];
const outDir = path.resolve("qa_v160");
fs.mkdirSync(outDir, { recursive: true });

console.log("Bundling Remotion V160 project...");
const serveUrl = await bundle({
  entryPoint: path.resolve("src/index.tsx"),
  publicDir: path.resolve("public"),
});

const comp = await selectComposition({
  serveUrl,
  id: "V160Main",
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
  id: "V160Cover",
  browserExecutable: BROWSER_EXEC,
});
await renderStill({
  composition: coverComp,
  serveUrl,
  output: path.resolve("PIECER_V160_COVER.png"),
  frame: 0,
  browserExecutable: BROWSER_EXEC,
});
console.log("Rendered PIECER_V160_COVER.png");
