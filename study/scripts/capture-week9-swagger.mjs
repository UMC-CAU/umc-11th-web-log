// Swagger UI를 실제 브라우저(Edge)로 조작하면서 9주차 인증 화면을 캡처합니다.
// 준비: npm i playwright-core, 서버 실행: ./gradlew bootRun --args='--spring.profiles.active=demo'
// 실행: node scripts/capture-week9-swagger.mjs http://localhost:8080 docs/evidence/week9
import { chromium } from "playwright-core";
import { mkdir } from "node:fs/promises";
import path from "node:path";

const base = process.argv[2] ?? "http://localhost:8080";
const out = process.argv[3] ?? "docs/evidence/week9";
await mkdir(out, { recursive: true });
const shot = name => path.join(out, name);

const browser = await chromium.launch({
  executablePath: "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
});
const page = await browser.newPage({ viewport: { width: 1360, height: 900 }, deviceScaleFactor: 1.5, locale: "ko-KR" });
await page.goto(`${base}/swagger-ui.html`);
await page.waitForSelector(".opblock");
await page.addStyleTag({ content: ".swagger-ui .topbar{display:none} body{background:#fff}" });

const op = (method, p) => page.locator(`.opblock.opblock-${method}`, {
  has: page.locator(`.opblock-summary-path[data-path="${p}"]`),
}).first();

async function expand(method, p) {
  const block = op(method, p);
  if (!(await block.locator(".opblock-body").count())) {
    await block.locator(".opblock-summary").first().click();
    await block.locator(".opblock-body .responses-wrapper").waitFor();
  }
  await block.locator(".opblock-body .loading-container").waitFor({ state: "detached" }).catch(() => {});
  await page.waitForTimeout(300);
  return block;
}

async function execute(block, body) {
  const tryOut = block.locator(".try-out__btn");
  if ((await tryOut.textContent()).includes("Try it out")) await tryOut.click();
  if (body !== undefined) await block.locator("textarea.body-param__text").fill(body);
  const before = await block.locator(".live-responses-table .response-col_status").count();
  await block.locator("button.execute").click();
  await block.locator(".live-responses-table .response-col_status").first().waitFor();
  await page.waitForTimeout(400);
  return before;
}

async function liveStatus(block) {
  return (await block.locator(".live-responses-table tbody .response-col_status").first().textContent()).trim();
}

async function liveShot(block, file) {
  const style = await page.addStyleTag({ content:
    ".responses-inner > div > div > h4, .responses-inner .responses-table:not(.live-responses-table){display:none!important}" });
  await block.locator(".responses-wrapper").screenshot({ path: shot(file) });
  await style.evaluate(e => e.remove());
}

// 01. 전체 목록 (자물쇠 = 토큰 필요)
await page.screenshot({ path: shot("01-swagger-overview.png"), fullPage: true });

// 02. 즐겨찾기 등록 API 펼친 화면 (설명, 요청 예시, 201/400/401/409)
const favorite = await expand("post", "/favorites");
await favorite.screenshot({ path: shot("02-favorite-post-docs.png") });
await favorite.locator(".opblock-summary").first().click();

// 03~04. 회원가입 → 로그인 (공개 API, 자물쇠 없음)
const id = Date.now().toString().slice(-6);
const email = `week9-${id}@umc.com`;
const signUp = await expand("post", "/members");
await execute(signUp, JSON.stringify({ email, password: "Umc1234!", nickname: `구주차${id.slice(-4)}` }, null, 2));
console.log("signup", await liveStatus(signUp));
await liveShot(signUp, "03-signup-201.png");
await signUp.locator(".opblock-summary").first().click();

const login = await expand("post", "/auth/login");
await execute(login, JSON.stringify({ email, password: "Umc1234!" }, null, 2));
console.log("login", await liveStatus(login));
const loginText = await login.locator(".live-responses-table .response-col_description pre").first().textContent();
const token = JSON.parse(loginText).result.accessToken;
await liveShot(login, "04-login-200-token.png");
await login.locator(".opblock-summary").first().click();

// 05. Authorize 버튼에 토큰 넣기
await page.locator(".auth-wrapper .btn.authorize").click();
const modal = page.locator(".modal-ux");
await modal.locator("input").first().fill(token);
await modal.locator(".auth-btn-wrapper button.authorize").click();
await modal.locator(".auth-btn-wrapper button.btn-done").waitFor();
await modal.screenshot({ path: shot("05-authorize-token.png") });
await modal.locator(".auth-btn-wrapper button.btn-done").click();

// 06~07. 같은 영화를 두 번 즐겨찾기 → 201, 409
const fav = await expand("post", "/favorites");
await execute(fav, JSON.stringify({ movieId: 550 }, null, 2));
console.log("favorite#1", await liveStatus(fav));
await liveShot(fav, "06-favorite-201.png");
await execute(fav);
await page.waitForFunction(() => [...document.querySelectorAll(".live-responses-table tbody .response-col_status")]
  .some(e => e.textContent.trim() === "409"));
console.log("favorite#2", await liveStatus(fav));
await liveShot(fav, "07-favorite-409.png");
await fav.locator(".opblock-summary").first().click();

// 08. 미션: 평점/내 정보/즐겨찾기 문서 (태그 영역)
for (const [name, file] of [["회원", "08-docs-member.png"], ["평점", "09-docs-rating.png"], ["즐겨찾기", "10-docs-favorite.png"]]) {
  const section = page.locator(".opblock-tag-section", { has: page.locator(`.opblock-tag[data-tag="${name}"]`) });
  await section.screenshot({ path: shot(file) });
}

// 11. 미션: 토큰을 담아 평점 등록 → 201, 12. 같은 영화 다시 → 409 RATING409_1
const rating = await expand("post", "/ratings");
await rating.screenshot({ path: shot("11-rating-post-docs.png") });
await execute(rating, JSON.stringify({ movieId: 550, score: 5, comment: "다시 봐도 명작입니다." }, null, 2));
console.log("rating#1", await liveStatus(rating));
await liveShot(rating, "12-rating-201.png");
await execute(rating);
await page.waitForFunction(() => [...document.querySelectorAll(".live-responses-table tbody .response-col_status")]
  .some(e => e.textContent.trim() === "409"));
console.log("rating#2", await liveStatus(rating));
await liveShot(rating, "13-rating-409.png");

await browser.close();
