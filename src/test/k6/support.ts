// What every performance script in this directory shares: where the deliverable under test is, the token its virtual
// users present, and the read-only scenario each script drives at its own load profile. Business logic and
// per-endpoint correctness are already covered elsewhere (the Postman collection run, the unit suite); this only
// measures how the running deliverable behaves under concurrent load.
//
// Neither variable has a built-in default: PERF_BASE_URL because the API's version segment and port are assigned
// dynamically, PERF_TOKEN because the identity provider limits logins, so the run shares one access token instead of
// logging in on every iteration. K6PerformanceSupport - the way these scripts are meant to be run - sets both; a bare
// "k6 run" without them fails fast with a clear message instead of quietly hitting the wrong place.
import { check } from "k6";
import http from "k6/http";
import type { Params } from "k6/http";

function requireEnv(name: string): string {
  const value = __ENV[name];
  if (!value) {
    throw new Error(
      `Missing required environment variable '${name}'. Run this script through K6PerformanceSupport ` +
        "(PerformanceSmokeIT/NightlyPerformanceIT), which supplies it automatically; only pass it yourself when " +
        "pointing k6 at an already-running instance.",
    );
  }
  return value;
}

const BASE_URL = requireEnv("PERF_BASE_URL").replace(/\/$/, "");
const TOKEN = requireEnv("PERF_TOKEN");

// PerformanceScriptsConsistencyTest reads these calls: the path is a literal, the second argument of get().
function get(name: string, path: string, params: Params): void {
  check(http.get(`${BASE_URL}${path}`, params), { [`${name}: 200`]: (r) => r.status === 200 });
}

/**
 * One virtual user's pass through the read-only scenario: list every domain resource - the same six reads every
 * performance script in this directory drives at its own load profile.
 */
export function readScenario(): void {
  const auth: Params = { headers: { Authorization: `Bearer ${TOKEN}` } };

  get("root", "/", auth);
  get("schools", "/schools", auth);
  get("parents", "/parents", auth);
  get("kids", "/kids", auth);
  get("teachers", "/teachers", auth);
  get("classrooms", "/classrooms", auth);
}
