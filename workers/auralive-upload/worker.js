const WORKER_NAME = "Aura Live Media Upload Worker";

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, HEAD, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization, Range",
    "Access-Control-Expose-Headers": "Content-Length, Content-Range, Accept-Ranges"
  };
}

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json",
      ...corsHeaders(),
      "Cache-Control": "no-store"
    }
  });
}

function sanitizeSegment(raw, fallback) {
  const clean = String(raw || "")
    .trim()
    .toLowerCase()
    .replace(/\s+/g, "_")
    .replace(/[^a-z0-9_-]/g, "")
    .slice(0, 40);
  return clean || fallback;
}

function sanitizeFileKey(rawName) {
  const clean = String(rawName || "")
    .replace(/^\/+/, "")
    .replace(/\.\.+/g, ".")
    .replace(/[^a-zA-Z0-9._\/-]/g, "_");
  return clean || `media_${Date.now()}.webp`;
}

function buildObjectKey(form, file) {
  const explicitName = form.get("name");
  if (explicitName && String(explicitName).includes("/")) {
    return sanitizeFileKey(explicitName);
  }
  const uid = sanitizeSegment(form.get("uid"), "1001");
  const userName = sanitizeSegment(form.get("userName"), "user");
  const folder = sanitizeSegment(form.get("folder"), "photos");
  const fileName = sanitizeFileKey(explicitName || file.name || `${folder}_${Date.now()}.webp`).split("/").pop();
  return `users/${uid}_${userName}/${folder}/${fileName}`;
}

function publicUrlFor(url, env, key) {
  const customBase = (env?.R2_PUBLIC_BASE || "").trim().replace(/\/+$/, "");
  if (customBase) return `${customBase}/${key}`;
  const encodedPath = key.split("/").map(encodeURIComponent).join("/");
  return `${url.origin}/media/${encodedPath}`;
}

async function handleUpload(request, env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const contentType = request.headers.get("content-type") || "";
  if (!contentType.includes("multipart/form-data")) {
    return jsonResponse({ error: "Expected multipart/form-data" }, 400);
  }

  const form = await request.formData();
  const file = form.get("file");
  if (!file || typeof file.stream !== "function") {
    return jsonResponse({ error: "Missing file field" }, 400);
  }

  const key = buildObjectKey(form, file);
  const lowerKey = key.toLowerCase();
  const fallbackContentType = inferContentTypeFromKey(lowerKey) || "image/webp";
  const resolvedContentType = file.type || fallbackContentType;
  await env.MEDIA_BUCKET.put(key, file.stream(), {
    httpMetadata: {
      contentType: resolvedContentType,
      cacheControl: "public, max-age=31536000, immutable"
    }
  });

  return jsonResponse({
    ok: true,
    worker: WORKER_NAME,
    bucket: "auralive-media",
    name: key,
    size: file.size || 0,
    contentType: resolvedContentType,
    url: publicUrlFor(url, env, key)
  });
}

function inferContentTypeFromKey(key) {
  const lower = String(key || "").toLowerCase();
  if (lower.endsWith(".mp4")) return "video/mp4";
  if (lower.endsWith(".webm")) return "video/webm";
  if (lower.endsWith(".mov")) return "video/quicktime";
  if (lower.endsWith(".m4v")) return "video/x-m4v";
  if (lower.endsWith(".svga")) return "application/octet-stream";
  if (lower.endsWith(".webp")) return "image/webp";
  if (lower.endsWith(".png")) return "image/png";
  if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
  if (lower.endsWith(".gif")) return "image/gif";
  if (lower.endsWith(".avif")) return "image/avif";
  return "";
}

function inferMediaKindFromKey(key) {
  const lower = String(key || "").toLowerCase();
  if (lower.endsWith(".svga")) return "svga";
  if (/\.(mp4|webm|mov|m4v)$/.test(lower)) return "video";
  if (/\.(webp|png|jpe?g|avif|gif)$/.test(lower)) return "image";
  return "";
}

function classifyCatalogPrefix(key) {
  const clean = String(key || "").replace(/^\/+/, "");
  const slashIdx = clean.indexOf("/");
  if (slashIdx <= 0) return null;
  const folderRaw = clean.slice(0, slashIdx).trim().toLowerCase().replace(/[\s-]+/g, "_");
  switch (folderRaw) {
    case "frames":
    case "frame":
      return { category: "frame", hidden: false, defaultPrice: 150 };
    case "entry":
    case "entries":
      return { category: "entry", hidden: false, defaultPrice: 120 };
    case "chat_bubble":
    case "chat_bubbles":
    case "chat_buble":
    case "chat_bubles":
    case "bubble":
    case "bubbles":
      return { category: "chat_bubble", hidden: false, defaultPrice: 80 };
    case "special_uid":
    case "special_uids":
    case "special_sid":
    case "special_sids":
    case "sid":
      return { category: "special_uid", hidden: false, defaultPrice: 400 };
    case "gift_patti":
    case "gift_pattis":
    case "patti":
      return { category: "gift_patti", hidden: false, defaultPrice: 200 };
    case "gifts":
    case "gift":
      return { category: "gift", hidden: false, defaultPrice: 100 };
    case "hidden_frames":
    case "hidden_frame":
      return { category: "frame", hidden: true, defaultPrice: 0 };
    case "hidden_entry":
    case "hidden_entries":
      return { category: "entry", hidden: true, defaultPrice: 0 };
    case "hidden_chat_bubble":
    case "hidden_chat_bubbles":
    case "hidden_bubble":
    case "hidden_bubbles":
      return { category: "chat_bubble", hidden: true, defaultPrice: 0 };
    case "hidden_uid":
    case "hidden_uids":
    case "hidden_sid":
    case "hidden_sids":
      return { category: "special_uid", hidden: true, defaultPrice: 0 };
    case "hidden_gift":
    case "hidden_gifts":
      return { category: "gift", hidden: true, defaultPrice: 0 };
    case "hidden_gift_patti":
    case "hidden_gift_pattis":
    case "hidden_patti":
      return { category: "gift_patti", hidden: true, defaultPrice: 0 };
    default:
      return null;
  }
}

function parseCatalogFilename(baseName, defaultPrice) {
  const withoutExt = baseName.replace(/\.[^.]+$/, "");
  const priceMatch = withoutExt.match(/^(.*?)[_-](\d+)$/);
  const rawName = (priceMatch ? priceMatch[1] : withoutExt)
    .replace(/[_-]+/g, " ")
    .trim();
  const parsedPrice = priceMatch ? parseInt(priceMatch[2], 10) : defaultPrice;
  const slug = withoutExt.toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "") || "item";
  return {
    name: rawName || "Special Item",
    priceDiamonds: Number.isFinite(parsedPrice) && parsedPrice >= 0 ? parsedPrice : defaultPrice,
    slug
  };
}

async function handleListCatalog(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const publicItems = [];
  const hiddenItems = [];
  let cursor;
  let truncated = true;
  let safety = 0;

  while (truncated && safety < 10) {
    safety += 1;
    const listed = await env.MEDIA_BUCKET.list({
      ...(cursor ? { cursor } : {}),
      limit: 500
    });
    for (const obj of (listed.objects || [])) {
      const key = obj.key || "";
      const baseName = key.split("/").pop() || "";
      if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
        continue;
      }
      const meta = classifyCatalogPrefix(key);
      if (!meta) continue;
      const mediaType = inferMediaKindFromKey(key);
      if (!mediaType) continue;

      const parsed = parseCatalogFilename(baseName, meta.defaultPrice);
      const idPrefix = meta.hidden ? `r2_hidden_${meta.category}` : `r2_${meta.category}`;
      const entry = {
        id: `${idPrefix}_${parsed.slug}`,
        key,
        name: parsed.name,
        category: meta.category,
        priceDiamonds: meta.hidden ? 0 : parsed.priceDiamonds,
        mediaType,
        hidden: meta.hidden,
        size: obj.size || 0,
        uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
        url: publicUrlFor(url, env, key)
      };
      if (meta.hidden) {
        hiddenItems.push(entry);
      } else {
        publicItems.push(entry);
      }
    }
    truncated = !!listed.truncated;
    cursor = listed.cursor;
  }

  publicItems.sort((a, b) => (b.uploaded || "").localeCompare(a.uploaded || ""));
  hiddenItems.sort((a, b) => (b.uploaded || "").localeCompare(a.uploaded || ""));

  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    count: publicItems.length,
    hiddenCount: hiddenItems.length,
    items: publicItems,
    hiddenItems
  });
}

async function handleListWallpapers(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const imageExtRe = /\.(webp|png|jpe?g|avif)$/i;
  const videoExtRe = /\.(mp4|webm|mov|m4v)$/i;
  const mediaExtRe = /\.(webp|png|jpe?g|avif|mp4|webm|mov|m4v)$/i;
  const items = [];
  let cursor;
  let truncated = true;
  let safety = 0;
  while (truncated && safety < 10) {
    safety += 1;
    const listed = await env.MEDIA_BUCKET.list({
      ...(cursor ? { cursor } : {}),
      limit: 500
    });
    for (const obj of (listed.objects || [])) {
      const key = obj.key || "";
      const isImage = imageExtRe.test(key);
      const isVideo = videoExtRe.test(key);
      if (!isImage && !isVideo) continue;
      // Include anything inside wallpapers/ or any non-user-folder media uploaded to bucket root
      if (key.startsWith("wallpapers/") || !key.startsWith("users/")) {
        const baseName = key.split("/").pop() || key;
        const cleanTitle = baseName
          .replace(mediaExtRe, "")
          .replace(/[_-]+/g, " ")
          .trim() || "Wallpaper";
        items.push({
          key,
          name: cleanTitle,
          mediaType: isVideo ? "video" : "image",
          size: obj.size || 0,
          uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
          url: publicUrlFor(url, env, key)
        });
      }
    }
    truncated = !!listed.truncated;
    cursor = listed.cursor;
  }
  items.sort((a, b) => (b.uploaded || "").localeCompare(a.uploaded || ""));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    count: items.length,
    wallpapers: items
  });
}

async function handleServeMedia(request, env, rawKey) {
  if (!env.MEDIA_BUCKET) {
    return new Response("MEDIA_BUCKET not bound", { status: 500, headers: corsHeaders() });
  }
  const key = rawKey.split("/").map(decodeURIComponent).join("/");
  if (!key) return new Response("Not found", { status: 404, headers: corsHeaders() });

  const hasRange = request.headers.has("range");
  const obj = hasRange
    ? await env.MEDIA_BUCKET.get(key, { range: request.headers })
    : await env.MEDIA_BUCKET.get(key);

  if (!obj) {
    return new Response("Not found", { status: 404, headers: corsHeaders() });
  }

  const headers = new Headers(corsHeaders());
  obj.writeHttpMetadata(headers);
  if (!headers.has("Content-Type")) {
    const inferred = inferContentTypeFromKey(key);
    if (inferred) headers.set("Content-Type", inferred);
  }
  headers.set("etag", obj.httpEtag);
  headers.set("Accept-Ranges", "bytes");
  if (!headers.has("Cache-Control")) {
    headers.set("Cache-Control", "public, max-age=31536000, immutable");
  }

  let status = 200;
  if (hasRange && obj.range && typeof obj.range.offset === "number") {
    const start = obj.range.offset;
    const len = typeof obj.range.length === "number" ? obj.range.length : (obj.size - start);
    headers.set("Content-Range", `bytes ${start}-${start + len - 1}/${obj.size}`);
    headers.set("Content-Length", String(len));
    status = 206;
  } else {
    headers.set("Content-Length", String(obj.size));
  }

  return new Response(request.method === "HEAD" ? null : obj.body, { status, headers });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: corsHeaders() });
    }

    if (url.pathname === "/health" && (request.method === "GET" || request.method === "HEAD")) {
      return jsonResponse({
        ok: true,
        service: WORKER_NAME,
        projectId: env?.FIREBASE_PROJECT_ID || "aura-live-19050",
        bucket: "auralive-media",
        bucketBound: !!env.MEDIA_BUCKET
      });
    }

    if ((url.pathname === "/" || url.pathname === "/upload") && request.method === "POST") {
      return handleUpload(request, env, url);
    }

    if (url.pathname === "/wallpapers" && (request.method === "GET" || request.method === "HEAD")) {
      return handleListWallpapers(env, url);
    }

    if (url.pathname === "/catalog" && (request.method === "GET" || request.method === "HEAD")) {
      return handleListCatalog(env, url);
    }

    if (url.pathname === "/" && (request.method === "GET" || request.method === "HEAD")) {
      return jsonResponse({
        ok: true,
        service: WORKER_NAME,
        bucket: "auralive-media",
        endpoints: {
          upload: "POST / or POST /upload (multipart file + name/uid/userName/folder)",
          wallpapers: "GET /wallpapers (lists uploaded image & video wallpapers in auralive-media)",
          catalog: "GET /catalog (lists frames, entry, chat_bubble, special_uid, gift_patti, gifts & hidden admin items)",
          media: "GET /media/<key>",
          health: "GET /health"
        }
      });
    }

    if (url.pathname.startsWith("/media/") && (request.method === "GET" || request.method === "HEAD")) {
      return handleServeMedia(request, env, url.pathname.slice("/media/".length));
    }

    if ((request.method === "GET" || request.method === "HEAD") && url.pathname.length > 1) {
      return handleServeMedia(request, env, url.pathname.slice(1));
    }

    return jsonResponse({ error: "Not found" }, 404);
  }
};
