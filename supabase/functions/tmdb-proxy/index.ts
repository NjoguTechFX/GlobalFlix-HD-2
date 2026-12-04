// Supabase Edge Function: tmdb-proxy
// Accepts GET (?endpoint=/trending/all/week&...) or POST ({ endpoint, params })

const TMDB_BASE = "https://api.themoviedb.org/3";

const ALLOWED_PATH_PATTERNS: RegExp[] = [
  /^trending\/all\/week$/,
  /^movie\/top_rated$/,
  /^movie\/popular$/,
  /^movie\/now_playing$/,
  /^tv\/popular$/,
  /^tv\/top_rated$/,
  /^discover\/movie$/,
  /^discover\/tv$/,
  /^search\/multi$/,
  /^tv\/\d+$/,
  /^tv\/\d+\/season\/\d+$/,
];

const ALLOWED_QUERY_PARAMS = new Set([
  "language",
  "page",
  "query",
  "include_adult",
  "with_genres",
  "sort_by",
]);

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  if (req.method !== "GET" && req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }

  const tmdbKey = Deno.env.get("TMDB_API_KEY")?.trim();
  if (!tmdbKey) {
    return new Response(
      JSON.stringify({ error: "TMDB_API_KEY secret is not set in Supabase" }),
      {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      },
    );
  }

  let rawEndpoint = "/trending/all/week";
  const params: Record<string, string> = {};

  if (req.method === "POST") {
    const body = await req.json().catch(() => ({}));
    rawEndpoint = String(body.endpoint || body.path || "/trending/all/week");
    if (body.params && typeof body.params === "object") {
      for (const [k, v] of Object.entries(body.params)) {
        if (v !== undefined && v !== null) params[k] = String(v);
      }
    }
  } else {
    const url = new URL(req.url);
    rawEndpoint = url.searchParams.get("endpoint") || url.searchParams.get("path") || "/trending/all/week";
    url.searchParams.forEach((value, key) => {
      if (key !== "endpoint" && key !== "path") params[key] = value;
    });
  }

  const normalizedPath = rawEndpoint.replace(/^\/+|\/+$/g, "");
  const isAllowedPath = ALLOWED_PATH_PATTERNS.some((pattern) => pattern.test(normalizedPath));
  if (!isAllowedPath) {
    return new Response(JSON.stringify({ error: "Disallowed TMDB endpoint" }), {
      status: 400,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }

  const targetUrl = new URL(`${TMDB_BASE}/${normalizedPath}`);
  for (const [key, value] of Object.entries(params)) {
    if (ALLOWED_QUERY_PARAMS.has(key) && value.length <= 200) {
      targetUrl.searchParams.set(key, value);
    }
  }

  const isBearerToken = tmdbKey.startsWith("eyJ") || tmdbKey.length > 48;
  const upstreamHeaders: Record<string, string> = { Accept: "application/json" };
  if (isBearerToken) {
    upstreamHeaders["Authorization"] = `Bearer ${tmdbKey}`;
  } else {
    targetUrl.searchParams.set("api_key", tmdbKey);
  }

  try {
    const tmdbResponse = await fetch(targetUrl.toString(), {
      method: "GET",
      headers: upstreamHeaders,
    });
    const bodyText = await tmdbResponse.text();
    const cacheSeconds = normalizedPath.startsWith("search/") ? 60 : 900;

    return new Response(bodyText, {
      status: tmdbResponse.status,
      headers: {
        ...corsHeaders,
        "Content-Type": "application/json",
        "Cache-Control": `public, max-age=${cacheSeconds}`,
      },
    });
  } catch (err) {
    return new Response(
      JSON.stringify({ error: (err as Error).message || "Proxy request failed" }),
      {
        status: 502,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      },
    );
  }
});
