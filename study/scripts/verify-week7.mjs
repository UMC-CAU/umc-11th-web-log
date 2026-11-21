import assert from "node:assert/strict";
import { mkdir, writeFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

// 실제 HTTP 검증과 동일한 순서의 Postman 컬렉션을 함께 관리합니다.
// node scripts/verify-week7.mjs --collection-only
// node scripts/verify-week7.mjs http://127.0.0.1:18087
const project = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const steps = [
  { id: "signup-a", label: "A 회원가입", method: "POST", route: "/members", status: 201, code: "COMMON201",
    body: { email: "{{emailA}}", password: "Umc!1234", nickname: "{{nicknameA}}" }, save: ["memberA", "memberId"] },
  { id: "signup-b", label: "B 회원가입", method: "POST", route: "/members", status: 201, code: "COMMON201",
    body: { email: "{{emailB}}", password: "Umc!1234", nickname: "{{nicknameB}}" } },
  { id: "login-a", label: "A 로그인 성공", method: "POST", route: "/auth/login", status: 200, code: "COMMON200",
    body: { email: "{{emailA}}", password: "Umc!1234" }, save: ["tokenA", "accessToken"] },
  { id: "login-b", label: "B 로그인 성공", method: "POST", route: "/auth/login", status: 200, code: "COMMON200",
    body: { email: "{{emailB}}", password: "Umc!1234" }, save: ["tokenB", "accessToken"] },
  { id: "rating-create", label: "A 평점 등록 성공", method: "POST", route: "/ratings", token: "tokenA", status: 201, code: "COMMON201",
    body: { movieId: 550, score: 5, comment: "내가 작성한 평점" }, save: ["ratingId", "ratingId"] },
  { id: "rating-duplicate", label: "동일 영화 중복 평점", method: "POST", route: "/ratings", token: "tokenA", status: 409,
    code: "RATING409_1", body: { movieId: 550, score: 4 } },
  { id: "rating-update", label: "A 본인 평점 수정", method: "PATCH", route: "/ratings/{{ratingId}}", token: "tokenA",
    status: 200, code: "COMMON200", body: { score: 3, comment: "본인이 수정한 평점" } },
  { id: "rating-forbidden", label: "B가 A 평점 수정 시도", method: "PATCH", route: "/ratings/{{ratingId}}", token: "tokenB",
    status: 403, code: "RATING403_1", body: { score: 1 } },
  { id: "token-missing", label: "토큰 없이 내 정보 조회", method: "GET", route: "/members/me", status: 401, code: "AUTH401_2" },
  { id: "rating-missing", label: "존재하지 않는 평점 삭제", method: "DELETE", route: "/ratings/999999999", token: "tokenA",
    status: 404, code: "RATING404_1" },
  { id: "rating-delete", label: "A 본인 평점 삭제", method: "DELETE", route: "/ratings/{{ratingId}}", token: "tokenA",
    status: 200, code: "COMMON200" },
  { id: "rating-list", label: "삭제 후 공개 평점 목록", method: "GET", route: "/members/{{memberA}}/ratings", status: 200 },
  { id: "profile-get", label: "토큰으로 내 정보 조회", method: "GET", route: "/members/me", token: "tokenA", status: 200, code: "COMMON200" },
  { id: "profile-same", label: "본인 닉네임 유지 허용", method: "PATCH", route: "/members/me", token: "tokenA", status: 200,
    code: "COMMON200", body: { nickname: "{{nicknameA}}" } },
  { id: "profile-conflict", label: "다른 회원의 닉네임 사용 차단", method: "PATCH", route: "/members/me", token: "tokenA",
    status: 409, code: "MEMBER409_1", body: { nickname: "{{nicknameB}}" } },
  { id: "profile-update", label: "내 닉네임 수정", method: "PATCH", route: "/members/me", token: "tokenA", status: 200,
    code: "COMMON200", body: { nickname: "{{updatedNickname}}" } },
  { id: "wrong-password", label: "틀린 비밀번호 로그인", method: "POST", route: "/auth/login", status: 401, code: "AUTH401_1",
    body: { email: "{{emailA}}", password: "wrong" } },
  { id: "unknown-email", label: "없는 이메일 로그인", method: "POST", route: "/auth/login", status: 401, code: "AUTH401_1",
    body: { email: "{{unknownEmail}}", password: "wrong" } },
  { id: "token-malformed", label: "잘못된 토큰 차단", method: "GET", route: "/members/me", token: "malformedToken",
    status: 401, code: "AUTH401_3" },
];

const variables = ["emailA", "emailB", "nicknameA", "nicknameB", "updatedNickname", "unknownEmail", "memberA", "ratingId", "tokenA", "tokenB"];
const reset = [
  "const runId = String(Date.now());",
  'pm.collectionVariables.set("emailA", `week7-a-${runId}@example.com`);',
  'pm.collectionVariables.set("emailB", `week7-b-${runId}@example.com`);',
  'pm.collectionVariables.set("unknownEmail", `unknown-${runId}@example.com`);',
  'pm.collectionVariables.set("nicknameA", "회원A" + runId.slice(-7));',
  'pm.collectionVariables.set("nicknameB", "회원B" + runId.slice(-7));',
  'pm.collectionVariables.set("updatedNickname", "수정" + runId.slice(-7));',
  'for (const name of ["tokenA", "tokenB", "memberA", "ratingId"]) pm.collectionVariables.set(name, "");',
];
const collection = {
  info: { name: "UMC 7주차 JWT 로그인·인증·인가", schema: "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    description: "01부터 순서대로 실행하세요. 첫 요청이 새 실습 계정을 준비합니다. 로그인 응답에서 토큰과 등록 응답에서 ratingId를 자동 저장합니다. 내보내거나 공유하기 전 tokenA/tokenB 값을 비우세요." },
  variable: [{ key: "baseUrl", value: "http://localhost:8080" }, ...variables.map(key => ({ key, value: "" })),
    { key: "malformedToken", value: "not-a-jwt" }],
  item: steps.map((step, index) => {
    const tests = [`pm.test("HTTP ${step.status}", () => pm.response.to.have.status(${step.status}));`, "const data = pm.response.json();"];
    if (step.code) tests.push(`pm.test("${step.code}", () => pm.expect(data.code).to.eql("${step.code}"));`);
    if (step.save) tests.push(`pm.collectionVariables.set("${step.save[0]}", data.result.${step.save[1]});`);
    if (step.id === "rating-list") tests.push('pm.test("삭제 후 빈 목록", () => pm.expect(data).to.eql([]));');
    if (step.id === "rating-create") tests.push('pm.test("요청에 memberId 없음", () => pm.expect(JSON.parse(pm.request.body.raw)).not.to.have.property("memberId"));');
    if (step.id === "wrong-password") tests.push('pm.collectionVariables.set("loginFailure", JSON.stringify(data));');
    if (step.id === "unknown-email") tests.push('pm.test("로그인 실패 원인 숨김", () => pm.expect(JSON.stringify(data)).to.eql(pm.collectionVariables.get("loginFailure")));');
    const item = { name: `${String(index + 1).padStart(2, "0")} ${step.label}`, request: {
      method: step.method, url: "{{baseUrl}}" + step.route,
      auth: step.token ? { type: "bearer", bearer: [{ key: "token", value: `{{${step.token}}}`, type: "string" }] } : { type: "noauth" },
      header: step.body ? [{ key: "Content-Type", value: "application/json" }] : [],
      ...(step.body ? { body: { mode: "raw", raw: JSON.stringify(step.body, null, 2), options: { raw: { language: "json" } } } } : {}),
    }, event: [{ listen: "test", script: { type: "text/javascript", exec: tests } }] };
    if (index === 0) item.event.unshift({ listen: "prerequest", script: { type: "text/javascript", exec: reset } });
    return item;
  }),
};
await writeFile(path.join(project, "docs/week7.postman_collection.json"), JSON.stringify(collection, null, 2) + "\n");
if (process.argv.includes("--collection-only")) {
  console.log("Postman collection generated; no requests sent.");
  process.exit(0);
}

const baseUrl = process.argv[2] ?? "http://127.0.0.1:18087";
const runId = String(Date.now());
const values = { emailA: `week7-a-${runId}@example.com`, emailB: `week7-b-${runId}@example.com`,
  nicknameA: "회원A" + runId.slice(-7), nicknameB: "회원B" + runId.slice(-7), updatedNickname: "수정" + runId.slice(-7),
  unknownEmail: `unknown-${runId}@example.com`, malformedToken: "not-a-jwt" };
const resolve = text => text.replace(/\{\{(\w+)\}\}/g, (_, name) => {
  assert.ok(values[name] !== undefined, `Missing scenario variable: ${name}`);
  return values[name];
});
// 토큰과 비밀번호는 기록에 저장하지 않습니다. JWT_SECRET은 읽지도 않습니다.
const sanitize = value => JSON.parse(JSON.stringify(value, (key, data) =>
  ["password", "accessToken"].includes(key) ? "[REDACTED]" : data));
const records = [];
let loginFailure;
for (const step of steps) {
  const url = baseUrl + resolve(step.route);
  const body = step.body ? JSON.parse(resolve(JSON.stringify(step.body))) : undefined;
  const headers = { ...(body ? { "Content-Type": "application/json" } : {}),
    ...(step.token ? { Authorization: `Bearer ${values[step.token]}` } : {}) };
  const response = await fetch(url, { method: step.method, headers, body: body ? JSON.stringify(body) : undefined });
  const data = await response.json();
  assert.equal(response.status, step.status, step.label);
  if (step.code) assert.equal(data.code, step.code, step.label);
  if (step.save) values[step.save[0]] = data.result[step.save[1]];
  if (step.id === "rating-list") assert.deepEqual(data, []);
  if (step.id === "profile-get") { assert.equal(data.result.email, values.emailA); assert.ok(data.result.createdAt); }
  if (step.id === "rating-create") { assert.equal("memberId" in body, false); assert.ok(data.result.createdAt); }
  if (step.id === "wrong-password") loginFailure = data;
  if (step.id === "unknown-email") assert.deepEqual(data, loginFailure);
  records.push({ id: step.id, label: step.label, method: step.method, url, request: sanitize(body ?? null),
    authorization: step.token ? `Bearer [${step.token} REDACTED]` : null, status: response.status, response: sanitize(data) });
}
const output = path.join(project, "docs/evidence/week7");
await mkdir(output, { recursive: true });
const capturedAt = new Date().toISOString();
await writeFile(path.join(output, "http-records.json"), JSON.stringify({ capturedAt,
  environment: "Spring Boot demo / H2", note: "실제 HTTP 응답. 토큰·비밀번호는 저장하지 않음. Postman 화면 캡처 아님.", records }, null, 2) + "\n");
const escape = value => String(value).replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;");
const pretty = value => JSON.stringify(value, null, 2);
const cards = records.map(record => `<article id="${record.id}"><h2>${escape(record.label)} <b>HTTP ${record.status}</b></h2>
  <p>${record.method} ${escape(record.url)}</p><p>${escape(record.authorization ?? "Authorization 헤더 없음")}</p>
  <div><section><h3>요청</h3><pre>${escape(pretty(record.request))}</pre></section>
  <section><h3>실제 응답</h3><pre>${escape(pretty(record.response))}</pre></section></div></article>`).join("\n");
await writeFile(path.join(output, "http-report.html"), `<!doctype html><html lang="ko"><meta charset="utf-8">
<title>7주차 실제 HTTP 검증 기록</title><style>
body{font:16px/1.6 system-ui,sans-serif;max-width:1180px;margin:36px auto;padding:0 24px;background:#f3f5f8;color:#172033}
article{background:white;border:1px solid #dae0ea;border-radius:12px;margin:24px 0;padding:24px;break-inside:avoid}
h2{font-size:20px}b{float:right;color:#146349}article>div{display:grid;grid-template-columns:1fr 1fr;gap:20px}
pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#f4f6fa;padding:18px;font:14px/1.6 Consolas,monospace}
@media(max-width:700px){article>div{grid-template-columns:1fr}}
</style><h1>7주차 JWT 로그인·인증·인가 검증</h1><p>${escape(capturedAt)} · demo / H2</p>
<p>실행 중인 서버에서 받은 실제 HTTP 응답입니다. 토큰과 비밀번호는 제거했습니다. Postman 화면 캡처가 아닙니다.</p>${cards}</html>`);
console.log(`${records.length}개 실제 HTTP 시나리오 통과. 비밀값을 제외한 기록: ${output}`);
