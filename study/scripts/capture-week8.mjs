import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { existsSync } from "node:fs";
import { mkdir, readFile, rm, writeFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

// demo 프로필 서버에 실제 HTTP 요청을 보내고, 응답을 Postman 스타일 화면으로 만들어 Edge/Chrome으로 캡처합니다.
// 실행: node scripts/capture-week8.mjs http://127.0.0.1:8080
const baseUrl = process.argv[2] ?? "http://127.0.0.1:8080";
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const output = path.join(root, "docs/evidence/week8");
const browser = [
  "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
  "C:/Program Files/Google/Chrome/Application/chrome.exe",
].find(existsSync);
assert.ok(browser, "Edge 또는 Chrome이 필요합니다.");

let token = null;
const records = [];
async function send(label, method, route, body, expected, code, { auth = true, file } = {}) {
  const headers = {};
  if (body) headers["Content-Type"] = "application/json";
  if (auth && token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(baseUrl + route, { method, headers, body: body ? JSON.stringify(body) : undefined });
  const result = await response.json();
  assert.equal(response.status, expected, label);
  if (code) assert.equal(result.code, code, label);
  records.push({ label, method, url: baseUrl + route, headers, request: body ?? null,
    status: response.status, statusText: response.statusText, response: result, file });
  return result;
}

const id = Date.now().toString().slice(-6);
const email = `week8-${id}@example.com`;
await send("회원가입", "POST", "/members", { email, password: "Umc!1234", nickname: "팔주차" + id }, 201, "COMMON201");
token = (await send("로그인", "POST", "/auth/login", { email, password: "Umc!1234" }, 200, "COMMON200")).result.accessToken;
await send("즐겨찾기 등록 성공", "POST", "/favorites", { movieId: 550 }, 201, "COMMON201", { file: "01-favorite-create-201" });
await send("즐겨찾기 중복 등록", "POST", "/favorites", { movieId: 550 }, 409, "FAVORITE409_1", { file: "02-favorite-duplicate-409" });
await send("내 즐겨찾기 목록 조회", "GET", "/favorites", null, 200, "COMMON200", { file: "03-favorite-list-200" });
await send("즐겨찾기 여부 조회", "GET", "/favorites/550", null, 200, "COMMON200", { file: "04-favorite-status-200" });
await send("즐겨찾기 해제", "DELETE", "/favorites/550", null, 200, "COMMON200", { file: "05-favorite-delete-200" });
await send("영화 기록 저장 성공", "POST", "/movie-records",
  { movieId: 238, score: 5, comment: "다시 보고 싶은 영화입니다.", addToFavorites: true }, 201, "COMMON201",
  { file: "06-movie-record-201" });

const esc = v => String(v).replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;");
const highlight = json => esc(JSON.stringify(json, null, 2))
  .replace(/(&quot;|")([^"]+)"(?=:)/g, '<span class="k">"$2"</span>')
  .replace(/: "([^"]*)"/g, ': <span class="s">"$1"</span>')
  .replace(/: (-?\d+(?:\.\d+)?)/g, ': <span class="n">$1</span>')
  .replace(/: (true|false|null)/g, ': <span class="b">$1</span>');
const style = `body{margin:0;font:14px/1.5 "Segoe UI","Malgun Gothic",sans-serif;background:#fff;color:#212121;width:1100px}
.bar{display:flex;gap:8px;padding:14px 18px;border-bottom:1px solid #e6e6e6}.m{font-weight:700;padding:8px 12px;border:1px solid #ddd;border-radius:4px 0 0 4px;min-width:64px}
.GET{color:#0f8a3a}.POST{color:#ad7a03}.DELETE{color:#c22a2a}.url{flex:1;padding:8px 12px;border:1px solid #ddd;border-left:0;font-family:Consolas,monospace}
.send{background:#0265d2;color:#fff;padding:8px 22px;border-radius:4px;font-weight:600}.tabs{padding:8px 18px;color:#6b6b6b;border-bottom:1px solid #eee}.tabs b{color:#212121;border-bottom:2px solid #ff6c37;padding-bottom:6px;margin-right:16px}
.tabs span{margin-right:16px}pre{margin:0;padding:12px 18px;font:13.5px/1.6 Consolas,"Malgun Gothic",monospace;white-space:pre-wrap;word-break:break-all}
.res{display:flex;justify-content:space-between;padding:10px 18px;border-top:1px solid #e6e6e6;border-bottom:1px solid #eee}.ok{color:#0f8a3a;font-weight:600}.err{color:#c22a2a;font-weight:600}
.k{color:#a31515}.s{color:#0451a5}.n{color:#098658}.b{color:#0000ff}.hdr{padding:10px 18px;font-family:Consolas,monospace;color:#555;font-size:13px}.title{padding:10px 18px;font-weight:600;background:#fafafa;border-bottom:1px solid #eee}`;

await mkdir(output, { recursive: true });
const shots = [];
for (const r of records.filter(r => r.file)) {
  const tokenHeader = r.headers.Authorization ? `Authorization: Bearer ${r.headers.Authorization.slice(7, 27)}...` : "";
  const html = `<!doctype html><meta charset="utf-8"><style>${style}</style>
<div class="title">UMC 8주차 · ${esc(r.label)}</div>
<div class="bar"><span class="m ${r.method}">${r.method}</span><span class="url">${esc(r.url)}</span><span class="send">Send</span></div>
<div class="tabs"><span>Params</span><span>Authorization</span><span>Headers</span><b>Body</b></div>
<div class="hdr">${esc(tokenHeader)}${r.request ? "<br>Content-Type: application/json" : ""}</div>
<pre>${r.request ? highlight(r.request) : '<span style="color:#999">This request does not have a body</span>'}</pre>
<div class="res"><b>Response</b><span class="${r.status < 400 ? "ok" : "err"}">${r.status} ${esc(r.statusText)}</span></div>
<pre>${highlight(r.response)}</pre>`;
  shots.push({ name: r.file, html, height: 300 + (JSON.stringify(r.request ?? {}, null, 2).split("\n").length
    + JSON.stringify(r.response, null, 2).split("\n").length) * 23 });
}

const code = await readFile(path.join(root, "src/main/java/com/umc/study/service/MovieRecordService.java"), "utf8");
const lines = code.split(/\r?\n/);
const start = lines.findIndex(l => l.includes("// 평점과 즐겨찾기는"));
const codeHtml = lines.slice(start, start + 31).map((l, i) => {
  let h = esc(l).replace(/(@Transactional)/, '<span style="background:#fff3b0;color:#795e26;font-weight:700">$1</span>')
    .replace(/(\/\/.*)$/, '<span style="color:#008000">$1</span>');
  return `<span style="color:#999;display:inline-block;width:40px">${start + i + 1}</span>${h}`;
}).join("\n");
shots.push({ name: "07-transactional-code", height: 31 * 22 + 120, html: `<!doctype html><meta charset="utf-8"><style>${style}</style>
<div class="title">MovieRecordService.java — 평점 + 즐겨찾기를 하나의 @Transactional로 저장</div><pre>${codeHtml}</pre>` });

for (const shot of shots) {
  const htmlPath = path.join(output, shot.name + ".html");
  await writeFile(htmlPath, shot.html);
  execFileSync(browser, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
    `--window-size=1100,${Math.ceil(shot.height)}`, `--screenshot=${path.join(output, shot.name + ".png")}`,
    pathToFileURL(htmlPath).href], { stdio: "ignore" });
  await rm(htmlPath);
}
await writeFile(path.join(output, "http-records.json"),
  JSON.stringify({ capturedAt: new Date().toISOString(), environment: "Spring Boot demo profile / H2",
    records: records.map(({ headers, ...r }) => r) }, null, 2) + "\n");
console.log(`캡처 ${shots.length}장 생성: ${output}`);
