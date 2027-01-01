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

/** Resolves an existing top-level folder regardless of its exact casing (Wallpapers vs wallpapers). */
async function findTopLevelPrefixes(env, baseName) {
  const top = await env.MEDIA_BUCKET.list({ delimiter: "/", limit: 1000 });
  const target = baseName.toLowerCase().replace(/\/+$/, "");
  const matches = (top.delimitedPrefixes || []).filter(
    (prefix) => prefix.replace(/\/+$/, "").toLowerCase() === target
  );
  return matches.length > 0 ? matches : [`${target}/`];
}

async function listObjectsByPrefix(env, prefix) {
  const out = [];
  let cursor;
  let truncated = true;
  let safety = 0;
  while (truncated && safety < 10) {
    safety += 1;
    const listed = await env.MEDIA_BUCKET.list({
      prefix,
      ...(cursor ? { cursor } : {}),
      limit: 500
    });
    for (const obj of (listed.objects || [])) out.push(obj);
    truncated = !!listed.truncated;
    cursor = listed.cursor;
  }
  return out;
}

async function handleListCatalog(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const requestedCategory = (url.searchParams.get("category") || "").trim().toLowerCase();
  const wantHidden = url.searchParams.get("hidden") === "1";
  const publicItems = [];
  const hiddenItems = [];
  const seenKeys = new Set();

  // Scan only the known cosmetic top-level folders (never the whole bucket),
  // so a wallpaper can never leak into the chat-bubble section or vice versa.
  const top = await env.MEDIA_BUCKET.list({ delimiter: "/", limit: 1000 });
  const cosmeticPrefixes = (top.delimitedPrefixes || []).filter(
    (prefix) => classifyCatalogPrefix(prefix + "file") !== null
  );

  for (const prefix of cosmeticPrefixes) {
    const objects = await listObjectsByPrefix(env, prefix);
    for (const obj of objects) {
      const key = obj.key || "";
      if (seenKeys.has(key)) continue;
      seenKeys.add(key);
      const baseName = key.split("/").pop() || "";
      if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
        continue;
      }
      const meta = classifyCatalogPrefix(key);
      if (!meta) continue;
      if (requestedCategory && meta.category !== requestedCategory) continue;
      if (!wantHidden && meta.hidden) continue;
      const mediaType = inferMediaKindFromKey(key);
      if (!mediaType) continue;

      const parsed = parseCatalogFilename(baseName, meta.defaultPrice);
      const idPrefix = meta.hidden ? `r2_hidden_${meta.category}` : `r2_${meta.category}`;
      const entry = {
        id: `${idPrefix}_${parsed.slug}`,
        key,
        name: parsed.name,
        category: meta.category,
        folder: key.split("/")[0],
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
  // ONLY the wallpapers folder: frames, bubbles, entries, patti or user uploads never appear here.
  const wallpaperPrefixes = await findTopLevelPrefixes(env, "wallpapers");
  const objects = [];
  for (const prefix of wallpaperPrefixes) {
    objects.push(...await listObjectsByPrefix(env, prefix));
  }
  for (const obj of objects) {
    const key = obj.key || "";
    const isImage = imageExtRe.test(key);
    const isVideo = videoExtRe.test(key);
    if (!isImage && !isVideo) continue;
    const baseName = key.split("/").pop() || key;
    if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) continue;
    const withoutExt = baseName.replace(mediaExtRe, "");
    const priceMatch = withoutExt.match(/^(.*?)[_-](\d+)$/);
    const cleanTitle = (priceMatch ? priceMatch[1] : withoutExt)
      .replace(/[_-]+/g, " ")
      .trim() || "Wallpaper";
    const listedPrice = priceMatch ? parseInt(priceMatch[2], 10) : NaN;
    items.push({
      key,
      category: "wallpaper",
      folder: "wallpapers",
      name: cleanTitle,
      fileName: baseName,
      // Video wallpapers are paid: price comes from the trailing number in the file name, default 400.
      priceDiamonds: isVideo ? (Number.isFinite(listedPrice) ? listedPrice : 400) : 0,
      isPaid: isVideo,
      mediaType: isVideo ? "video" : "image",
      size: obj.size || 0,
      uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
      url: publicUrlFor(url, env, key)
    });
  }
  items.sort((a, b) => (b.uploaded || "").localeCompare(a.uploaded || ""));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    folder: "wallpapers/",
    count: items.length,
    wallpapers: items
  });
}

async function handleListEmojis(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const items = [];
  const emojiPrefixes = await findTopLevelPrefixes(env, "emoji");
  const objects = [];
  for (const prefix of emojiPrefixes) {
    objects.push(...await listObjectsByPrefix(env, prefix));
  }
  for (const obj of objects) {
    const key = obj.key || "";
    const baseName = key.split("/").pop() || "";
    if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
      continue;
    }
    const lower = key.toLowerCase();
    let mediaType = "";
    if (lower.endsWith(".svga")) mediaType = "svga";
    else if (lower.endsWith(".svg")) mediaType = "svg";
    else if (lower.endsWith(".json")) mediaType = "lottie";
    else if (lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".m4v")) mediaType = "mp4";
    if (!mediaType) continue;
    const cleanTitle = baseName
      .replace(/\.[^.]+$/, "")
      .replace(/[_-]+/g, " ")
      .trim() || "Emoji";
    items.push({
      id: `r2_emoji_${baseName.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`,
      key,
      name: cleanTitle,
      mediaType,
      size: obj.size || 0,
      uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
      url: publicUrlFor(url, env, key)
    });
  }
  items.sort((a, b) => (b.uploaded || "").localeCompare(a.uploaded || ""));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    folder: "emoji/",
    count: items.length,
    emojis: items
  });
}

function normalizeVipSlot(raw) {
  const s = String(raw || "").trim().toLowerCase().replace(/[\s-]+/g, "_");
  switch (s) {
    case "nameplate":
    case "nameplates":
    case "name_plate":
    case "name_plates":
    case "title":
    case "vip_title":
      return "nameplate";
    case "entry":
    case "entries":
    case "entry_effect":
    case "royal_entry":
      return "entry";
    case "frame":
    case "frames":
    case "tiara":
    case "avatar_frame":
      return "frame";
    case "bubble":
    case "bubbles":
    case "chat_bubble":
    case "chat_bubbles":
    case "chat_skin":
      return "bubble";
    case "gift_tassel":
    case "gift_tassels":
    case "special_gift_tassel":
    case "tassel":
    case "tassels":
      return "gift_tassel";
    case "car":
    case "cars":
    case "vehicle":
    case "rare_vehicle":
      return "car";
    case "profile_bg":
    case "profile_background":
    case "bg":
    case "background":
    case "card_skin":
    case "card":
    case "distinguished_card":
    case "profile_card":
    case "profile_cards":
      return "profile_card";
    default:
      return "";
  }
}

function parseVipLevelFromKey(subPath, baseName) {
  const targets = [baseName.replace(/\.[^.]+$/, ""), subPath];
  for (const t of targets) {
    const m1 = String(t || "").match(/(?:vip|level|v)[\s_-]*([1-7])\b/i)
      || String(t || "").match(/(?:^|[^0-9])([1-7])(?:$|[^0-9])/);
    if (m1) {
      const n = parseInt(m1[1], 10);
      if (n >= 1 && n <= 7) return n;
    }
  }
  return 0;
}

async function handleListVipAssets(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const items = [];
  const vipPrefixes = await findTopLevelPrefixes(env, "vip");
  const objects = [];
  for (const prefix of vipPrefixes) {
    objects.push(...await listObjectsByPrefix(env, prefix));
  }
  for (const obj of objects) {
    const key = obj.key || "";
    const baseName = key.split("/").pop() || "";
    if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
      continue;
    }
    const mediaType = inferMediaKindFromKey(key);
    if (!mediaType) continue;
    const parts = key.split("/").filter(Boolean);
    let slot = "";
    for (let i = 1; i < parts.length - 1; i += 1) {
      slot = normalizeVipSlot(parts[i]);
      if (slot) break;
    }
    if (!slot) {
      const nameNoExt = baseName.replace(/\.[^.]+$/, "").toLowerCase();
      for (const candidate of ["nameplate", "entry", "frame", "bubble", "gift_tassel", "car", "profile_card"]) {
        if (nameNoExt.includes(candidate)) {
          slot = candidate;
          break;
        }
      }
    }
    if (!slot) continue;
    const vipLevel = parseVipLevelFromKey(parts.slice(1).join("/"), baseName);
    if (vipLevel < 1 || vipLevel > 7) continue;
    const cleanTitle = baseName.replace(/\.[^.]+$/, "").replace(/[_-]+/g, " ").trim() || `VIP ${vipLevel} ${slot}`;
    items.push({
      id: `r2_vip_${vipLevel}_${slot}`,
      key,
      name: cleanTitle,
      slot,
      vipLevel,
      mediaType,
      size: obj.size || 0,
      uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
      url: publicUrlFor(url, env, key)
    });
  }
  items.sort((a, b) => a.vipLevel - b.vipLevel || a.slot.localeCompare(b.slot) || (b.uploaded || "").localeCompare(a.uploaded || ""));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    folder: "vip/",
    count: items.length,
    items
  });
}

function normalizeLevelSlot(raw) {
  const s = String(raw || "").trim().toLowerCase().replace(/[\s-]+/g, "_");
  switch (s) {
    case "level_icon":
    case "levelicon":
    case "level_icons":
    case "icon":
    case "icons":
    case "badge":
    case "badges":
      return "level_icon";
    case "entry_show":
    case "entryshow":
    case "entry_shows":
    case "entry":
    case "entries":
    case "show":
    case "shows":
      return "entry_show";
    default:
      return "";
  }
}

function parseMinLevelFromKey(subPath, baseName) {
  const targets = [baseName.replace(/\.[^.]+$/, ""), subPath];
  for (const t of targets) {
    const clean = String(t || "");
    const m1 = clean.match(/(?:lv|level|lvl|v)[\s._-]*(\d{1,3})\b/i);
    if (m1) {
      const n = parseInt(m1[1], 10);
      if (n >= 0 && n <= 200) return n;
    }
    const m2 = clean.match(/(?:^|[^0-9])(\d{1,3})[\s~_-]+\d{1,3}(?:$|[^0-9])/);
    if (m2) {
      const n = parseInt(m2[1], 10);
      if (n >= 0 && n <= 200) return n;
    }
    const m3 = clean.match(/(?:^|[^0-9])(\d{1,3})(?:$|[^0-9])/);
    if (m3) {
      const n = parseInt(m3[1], 10);
      if (n >= 0 && n <= 200) return n;
    }
  }
  return -1;
}

async function handleListLevelAssets(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const items = [];
  const levelPrefixes = await findTopLevelPrefixes(env, "level");
  const objects = [];
  for (const prefix of levelPrefixes) {
    objects.push(...await listObjectsByPrefix(env, prefix));
  }
  for (const obj of objects) {
    const key = obj.key || "";
    const baseName = key.split("/").pop() || "";
    if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
      continue;
    }
    const mediaType = inferMediaKindFromKey(key);
    if (!mediaType) continue;
    const parts = key.split("/").filter(Boolean);
    let slot = "";
    for (let i = 1; i < parts.length - 1; i += 1) {
      slot = normalizeLevelSlot(parts[i]);
      if (slot) break;
    }
    if (!slot) {
      const nameNoExt = baseName.replace(/\.[^.]+$/, "").toLowerCase();
      if (nameNoExt.includes("entry") || nameNoExt.includes("show")) {
        slot = "entry_show";
      } else if (nameNoExt.includes("icon") || nameNoExt.includes("badge") || nameNoExt.includes("lv")) {
        slot = "level_icon";
      }
    }
    if (!slot) continue;
    const minLevel = parseMinLevelFromKey(parts.slice(1).join("/"), baseName);
    if (minLevel < 0 || minLevel > 200) continue;
    const cleanTitle = baseName.replace(/\.[^.]+$/, "").replace(/[_-]+/g, " ").trim() || `Lv.${minLevel} ${slot}`;
    items.push({
      id: `r2_level_${slot}_${minLevel}`,
      key,
      name: cleanTitle,
      slot,
      minLevel,
      mediaType,
      size: obj.size || 0,
      uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
      url: publicUrlFor(url, env, key)
    });
  }
  items.sort((a, b) => a.slot.localeCompare(b.slot) || a.minLevel - b.minLevel || (b.uploaded || "").localeCompare(a.uploaded || ""));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    folder: "level/",
    count: items.length,
    items
  });
}

function normalizeAppIconSlotKey(key) {
  const parts = String(key || "").split("/").filter(Boolean);
  if (parts.length < 2) return "";
  const relParts = parts.slice(1);
  const lastIdx = relParts.length - 1;
  relParts[lastIdx] = relParts[lastIdx].replace(/\.[^.]+$/, "");
  const cleanSegs = relParts
    .map((p) => p.trim().toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, ""))
    .filter(Boolean);
  if (cleanSegs.length === 0) return "";
  let joined = cleanSegs.join("_");
  if (cleanSegs.length >= 2 && cleanSegs[1].startsWith(`${cleanSegs[0]}_`)) {
    joined = cleanSegs.slice(1).join("_");
  }
  return joined.replace(/_+/g, "_");
}

function inferAppIconMediaType(key) {
  const lower = String(key || "").toLowerCase();
  if (lower.endsWith(".svga")) return "svga";
  if (lower.endsWith(".svg")) return "svg";
  if (lower.endsWith(".json")) return "lottie";
  if (/\.(webp|png|jpe?g|avif|gif)$/.test(lower)) return "image";
  return "";
}

async function handleListAppIcons(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const top = await env.MEDIA_BUCKET.list({ delimiter: "/", limit: 1000 });
  const targetFolders = new Set(["app_icon", "app_icons", "app icon", "app icons", "appicon", "appicons"]);
  const matchedPrefixes = (top.delimitedPrefixes || []).filter((prefix) =>
    targetFolders.has(prefix.replace(/\/+$/, "").trim().toLowerCase())
  );
  const prefixes = matchedPrefixes.length > 0 ? matchedPrefixes : ["app_icon/"];
  const objects = [];
  for (const prefix of prefixes) {
    objects.push(...await listObjectsByPrefix(env, prefix));
  }
  const items = [];
  const seenSlots = new Set();
  for (const obj of objects) {
    const key = obj.key || "";
    const baseName = key.split("/").pop() || "";
    if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
      continue;
    }
    const mediaType = inferAppIconMediaType(key);
    if (!mediaType) continue;
    const slotKey = normalizeAppIconSlotKey(key);
    if (!slotKey || seenSlots.has(slotKey)) continue;
    seenSlots.add(slotKey);
    const cleanTitle = baseName.replace(/\.[^.]+$/, "").replace(/[_-]+/g, " ").trim() || slotKey;
    items.push({
      id: `app_icon_${slotKey}`,
      key,
      slotKey,
      name: cleanTitle,
      mediaType,
      size: obj.size || 0,
      etag: obj.httpEtag || "",
      uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
      url: publicUrlFor(url, env, key)
    });
  }
  items.sort((a, b) => a.slotKey.localeCompare(b.slotKey));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    folder: "app_icon/",
    count: items.length,
    items
  });
}

async function handleListBanners(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const top = await env.MEDIA_BUCKET.list({ delimiter: "/", limit: 1000 });
  const targetFolders = new Set(["banner", "banners"]);
  const matchedPrefixes = (top.delimitedPrefixes || []).filter((prefix) =>
    targetFolders.has(prefix.replace(/\/+$/, "").trim().toLowerCase())
  );
  const prefixes = matchedPrefixes.length > 0 ? matchedPrefixes : ["banner/"];
  const objects = [];
  for (const prefix of prefixes) {
    objects.push(...await listObjectsByPrefix(env, prefix));
  }
  const items = [];
  for (const obj of objects) {
    const key = obj.key || "";
    const baseName = key.split("/").pop() || "";
    if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
      continue;
    }
    const lower = key.toLowerCase();
    if (!/\.(webp|png|jpe?g|avif|gif)$/i.test(lower)) continue;
    const cleanTitle = baseName.replace(/\.[^.]+$/, "").replace(/[_-]+/g, " ").trim() || "Banner";
    items.push({
      id: `r2_banner_${baseName.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`,
      key,
      name: cleanTitle,
      mediaType: "image",
      size: obj.size || 0,
      uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
      url: publicUrlFor(url, env, key)
    });
  }
  items.sort((a, b) => (b.uploaded || "").localeCompare(a.uploaded || ""));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    folder: "banner/",
    count: items.length,
    items
  });
}

function normalizeFamilySlot(raw) {
  const s = String(raw || "").trim().toLowerCase().replace(/[\s-]+/g, "_");
  switch (s) {
    case "nameplate":
    case "nameplates":
    case "tag":
    case "tags":
    case "badge":
    case "badges":
    case "patti":
      return "nameplate";
    case "crest":
    case "crests":
    case "emblem":
    case "frame":
    case "frames":
      return "crest";
    case "level_badge":
    case "level_badges":
    case "level":
    case "levels":
    case "shield":
      return "level_badge";
    case "star_frame":
    case "star_frames":
    case "star":
    case "stars":
      return "star_frame";
    default:
      return "";
  }
}

async function handleListFamilyAssets(env, url) {
  if (!env.MEDIA_BUCKET) {
    return jsonResponse({ error: "MEDIA_BUCKET R2 binding not configured (bucket: auralive-media)" }, 500);
  }
  const items = [];
  const familyPrefixes = await findTopLevelPrefixes(env, "family");
  const objects = [];
  for (const prefix of familyPrefixes) {
    objects.push(...await listObjectsByPrefix(env, prefix));
  }
  for (const obj of objects) {
    const key = obj.key || "";
    const baseName = key.split("/").pop() || "";
    if (!baseName || baseName.startsWith(".") || baseName.toLowerCase() === "readme.txt" || (obj.size || 0) === 0) {
      continue;
    }
    const mediaType = inferMediaKindFromKey(key);
    if (!mediaType) continue;
    const parts = key.split("/").filter(Boolean);
    let slot = "";
    for (let i = 1; i < parts.length - 1; i += 1) {
      slot = normalizeFamilySlot(parts[i]);
      if (slot) break;
    }
    const nameNoExt = baseName.replace(/\.[^.]+$/, "").toLowerCase();
    if (!slot) {
      if (nameNoExt.includes("crest") || nameNoExt.includes("emblem")) {
        slot = "crest";
      } else if (nameNoExt.includes("level") || nameNoExt.includes("shield")) {
        slot = "level_badge";
      } else if (nameNoExt.includes("charm") || nameNoExt.includes("wealth") || nameNoExt.includes("active") || nameNoExt.includes("star")) {
        slot = "star_frame";
      } else {
        slot = "nameplate";
      }
    }
    let tag = "";
    if (slot === "star_frame") {
      if (nameNoExt.includes("charm")) tag = "charm";
      else if (nameNoExt.includes("wealth")) tag = "wealth";
      else if (nameNoExt.includes("active")) tag = "active";
    }
    const parsedLv = parseMinLevelFromKey(parts.slice(1).join("/"), baseName);
    const minLevel = parsedLv >= 1 ? parsedLv : 1;
    const cleanTitle = baseName.replace(/\.[^.]+$/, "").replace(/[_-]+/g, " ").trim() || `Family ${slot}`;
    items.push({
      id: `r2_family_${slot}_${tag || minLevel}_${baseName.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`,
      key,
      name: cleanTitle,
      slot,
      minLevel,
      tag,
      mediaType,
      size: obj.size || 0,
      uploaded: obj.uploaded ? obj.uploaded.toISOString() : "",
      url: publicUrlFor(url, env, key)
    });
  }
  items.sort((a, b) => a.slot.localeCompare(b.slot) || a.minLevel - b.minLevel || (b.uploaded || "").localeCompare(a.uploaded || ""));
  return jsonResponse({
    ok: true,
    bucket: "auralive-media",
    folder: "family/",
    count: items.length,
    items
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

// ---- Agora RTC AccessToken2 (version 007) ----
// Implements AgoraIO/Tools/AgoraDynamicKey/nodejs/src/AccessToken2.js using
// Web Crypto + CompressionStream("deflate") so no npm packages are needed.
const DEFAULT_AGORA_APP_ID = "4288d3bebadb4e94b4eef3b3fe609d88";
const AGORA_RTC_SERVICE_TYPE = 1;
const AGORA_PRIVILEGE_JOIN_CHANNEL = 1;
const AGORA_PRIVILEGE_PUBLISH_AUDIO_STREAM = 2;
const AGORA_PRIVILEGE_PUBLISH_VIDEO_STREAM = 3;
const AGORA_PRIVILEGE_PUBLISH_DATA_STREAM = 4;
const AGORA_TOKEN_TTL_SECONDS = 24 * 60 * 60;
const AGORA_TOKEN_MIN_TTL_SECONDS = 60 * 60;
const textEncoder = new TextEncoder();
const uuidRe = /^[0-9a-fA-F]{32}$/;

function u16(value) {
  const bytes = new Uint8Array(2);
  new DataView(bytes.buffer).setUint16(0, value & 0xffff, true);
  return bytes;
}

function u32(value) {
  const bytes = new Uint8Array(4);
  new DataView(bytes.buffer).setUint32(0, value >>> 0, true);
  return bytes;
}

function concatBytes(...parts) {
  const total = parts.reduce((sum, part) => sum + part.length, 0);
  const out = new Uint8Array(total);
  let offset = 0;
  for (const part of parts) {
    out.set(part, offset);
    offset += part.length;
  }
  return out;
}

function putBytes(bytes) {
  return concatBytes(u16(bytes.length), bytes);
}

function putString(value) {
  return putBytes(textEncoder.encode(String(value ?? "")));
}

async function hmacSha256(keyBytes, messageBytes) {
  const key = await crypto.subtle.importKey(
    "raw",
    keyBytes,
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  return new Uint8Array(await crypto.subtle.sign("HMAC", key, messageBytes));
}

async function zlibDeflate(bytes) {
  const stream = new CompressionStream("deflate");
  const writer = stream.writable.getWriter();
  writer.write(bytes);
  writer.close();
  return new Uint8Array(await new Response(stream.readable).arrayBuffer());
}

function base64FromBytes(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i += 1) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

async function buildAgoraRtcToken({ appId, appCertificate, channelName, uid, ttlSeconds }) {
  const issueTs = Math.floor(Date.now() / 1000);
  const expire = issueTs + ttlSeconds;
  const salt = Math.floor(Math.random() * 99999999) + 1;

  // __signing(): HMAC(uint32(issueTs), appCertificate) -> HMAC(uint32(salt), signing)
  let signing = await hmacSha256(u32(issueTs), textEncoder.encode(appCertificate));
  signing = await hmacSha256(u32(salt), signing);

  // ServiceRtc.pack(): type + privileges(ordered map) + channelName + uidString
  // Grant all RTC privileges so audience -> broadcaster role switches never drop authentication.
  const privileges = [
    [AGORA_PRIVILEGE_JOIN_CHANNEL, expire],
    [AGORA_PRIVILEGE_PUBLISH_AUDIO_STREAM, expire],
    [AGORA_PRIVILEGE_PUBLISH_VIDEO_STREAM, expire],
    [AGORA_PRIVILEGE_PUBLISH_DATA_STREAM, expire]
  ];
  const privilegeParts = [u16(privileges.length)];
  for (const [privilege, privilegeExpire] of privileges) {
    privilegeParts.push(u16(privilege), u32(privilegeExpire));
  }
  const rtcService = concatBytes(
    u16(AGORA_RTC_SERVICE_TYPE),
    ...privilegeParts,
    putString(channelName),
    putString(uid === 0 ? "" : String(uid))
  );

  const signingInfo = concatBytes(
    putString(appId),
    u32(issueTs),
    u32(expire),
    u32(salt),
    u16(1),
    rtcService
  );
  const signature = await hmacSha256(signing, signingInfo);
  const content = concatBytes(putBytes(signature), signingInfo);
  const compressed = await zlibDeflate(content);
  return {
    token: `007${base64FromBytes(compressed)}`,
    issueTs,
    expire
  };
}

const AGORA_RTM_SERVICE_TYPE = 2;
const AGORA_RTM_PRIVILEGE_LOGIN = 1;

/** AccessToken2 with ServiceRtm (RTM 2.x login token), same App ID & certificate as RTC. */
async function buildAgoraRtmToken({ appId, appCertificate, rtmUserId, ttlSeconds }) {
  const issueTs = Math.floor(Date.now() / 1000);
  const expire = issueTs + ttlSeconds;
  const salt = Math.floor(Math.random() * 99999999) + 1;

  let signing = await hmacSha256(u32(issueTs), textEncoder.encode(appCertificate));
  signing = await hmacSha256(u32(salt), signing);

  // ServiceRtm.pack(): type (uint16) + privileges map + userId (length-prefixed string)
  const rtmService = concatBytes(
    u16(AGORA_RTM_SERVICE_TYPE),
    u16(1),
    u16(AGORA_RTM_PRIVILEGE_LOGIN),
    u32(expire),
    putString(rtmUserId)
  );
  const signingInfo = concatBytes(
    putString(appId),
    u32(issueTs),
    u32(expire),
    u32(salt),
    u16(1),
    rtmService
  );
  const signature = await hmacSha256(signing, signingInfo);
  const content = concatBytes(putBytes(signature), signingInfo);
  const compressed = await zlibDeflate(content);
  return {
    token: `007${base64FromBytes(compressed)}`,
    issueTs,
    expire
  };
}

function agoraCertificateConfigured(env) {
  const cert = String(env?.AGORA_APP_CERTIFICATE || env?.AGORA_CERTIFICATE || "").trim();
  return uuidRe.test(cert);
}

async function handleAgoraRtmToken(request, env, url) {
  const params = new URLSearchParams(url.search);
  if (request.method === "POST") {
    try {
      const body = await request.json();
      if (body && typeof body === "object") {
        for (const [key, value] of Object.entries(body)) {
          if (value !== undefined && value !== null) params.set(key, String(value));
        }
      }
    } catch (_) {
      return jsonResponse({ ok: false, error: "Expected JSON body for POST" }, 400);
    }
  }
  const rtmUserId = (params.get("userId") || params.get("uid") || "").trim();
  if (!rtmUserId || rtmUserId.length > 64) {
    return jsonResponse({ ok: false, error: "Valid userId (1-64 chars) is required" }, 400);
  }
  const appId = String(env?.AGORA_APP_ID || DEFAULT_AGORA_APP_ID).trim();
  const appCertificate = String(env?.AGORA_APP_CERTIFICATE || env?.AGORA_CERTIFICATE || "").trim();
  if (!uuidRe.test(appId) || !uuidRe.test(appCertificate)) {
    return jsonResponse({ ok: false, error: "AGORA_APP_CERTIFICATE not configured", configured: false }, 503);
  }
  const built = await buildAgoraRtmToken({
    appId,
    appCertificate,
    rtmUserId,
    ttlSeconds: AGORA_TOKEN_TTL_SECONDS
  });
  return jsonResponse({
    ok: true,
    appId,
    userId: rtmUserId,
    token: built.token,
    issueTs: built.issueTs,
    expireAt: built.expire
  });
}

async function handleAgoraToken(request, env, url) {
  const params = new URLSearchParams(url.search);
  if (request.method === "POST") {
    try {
      const body = await request.json();
      if (body && typeof body === "object") {
        for (const [key, value] of Object.entries(body)) {
          if (value !== undefined && value !== null) {
            params.set(key, String(value));
          }
        }
      }
    } catch (_) {
      return jsonResponse({ ok: false, error: "Expected JSON body for POST" }, 400);
    }
  }

  const channelName = (params.get("channelName") || params.get("channel") || "").trim();
  const channelBytes = textEncoder.encode(channelName).length;
  if (!channelName || channelBytes > 64) {
    return jsonResponse({ ok: false, error: "Valid channelName (1-64 bytes) is required" }, 400);
  }

  const uidRaw = (params.get("uid") || "0").trim();
  if (!/^\d+$/.test(uidRaw)) {
    return jsonResponse({ ok: false, error: "uid must be a non-negative integer" }, 400);
  }
  const uid = Number(uidRaw);
  if (!Number.isSafeInteger(uid) || uid > 4294967295) {
    return jsonResponse({ ok: false, error: "uid out of uint32 range" }, 400);
  }

  const appId = String(env?.AGORA_APP_ID || DEFAULT_AGORA_APP_ID).trim();
  const appCertificate = String(env?.AGORA_APP_CERTIFICATE || env?.AGORA_CERTIFICATE || "").trim();
  if (!uuidRe.test(appId) || !uuidRe.test(appCertificate)) {
    return jsonResponse({
      ok: false,
      error: "AGORA_APP_CERTIFICATE secret (32-char Primary Certificate) is not configured on this worker",
      appId,
      configured: false
    }, 503);
  }

  const ttlRaw = Number(params.get("ttl") || AGORA_TOKEN_TTL_SECONDS);
  const ttlSeconds = Number.isFinite(ttlRaw)
    ? Math.min(AGORA_TOKEN_TTL_SECONDS, Math.max(AGORA_TOKEN_MIN_TTL_SECONDS, Math.floor(ttlRaw)))
    : AGORA_TOKEN_TTL_SECONDS;

  const built = await buildAgoraRtcToken({
    appId,
    appCertificate,
    channelName,
    uid,
    ttlSeconds
  });

  return jsonResponse({
    ok: true,
    appId,
    channelName,
    uid,
    token: built.token,
    issueTs: built.issueTs,
    expireAt: built.expire,
    ttlSeconds
  });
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
        bucketBound: !!env.MEDIA_BUCKET,
        agoraTokenConfigured: agoraCertificateConfigured(env)
      });
    }

    if (url.pathname === "/agora-token" && (request.method === "GET" || request.method === "POST")) {
      return handleAgoraToken(request, env, url);
    }

    if (url.pathname === "/rtm-token" && (request.method === "GET" || request.method === "POST")) {
      return handleAgoraRtmToken(request, env, url);
    }

    if ((url.pathname === "/" || url.pathname === "/upload") && request.method === "POST") {
      return handleUpload(request, env, url);
    }

    if (url.pathname === "/wallpapers" && (request.method === "GET" || request.method === "HEAD")) {
      return handleListWallpapers(env, url);
    }

    if (url.pathname === "/emojis" && (request.method === "GET" || request.method === "HEAD")) {
      return handleListEmojis(env, url);
    }

    if (url.pathname === "/catalog" && (request.method === "GET" || request.method === "HEAD")) {
      return handleListCatalog(env, url);
    }

    if (url.pathname === "/vip" && (request.method === "GET" || request.method === "HEAD")) {
      return handleListVipAssets(env, url);
    }

    if (url.pathname === "/level" && (request.method === "GET" || request.method === "HEAD")) {
      return handleListLevelAssets(env, url);
    }

    if ((url.pathname === "/app-icons" || url.pathname === "/app_icons" || url.pathname === "/icons") && (request.method === "GET" || request.method === "HEAD")) {
      return handleListAppIcons(env, url);
    }

    if ((url.pathname === "/banners" || url.pathname === "/banner") && (request.method === "GET" || request.method === "HEAD")) {
      return handleListBanners(env, url);
    }

    if ((url.pathname === "/family" || url.pathname === "/families") && (request.method === "GET" || request.method === "HEAD")) {
      return handleListFamilyAssets(env, url);
    }

    if (url.pathname === "/" && (request.method === "GET" || request.method === "HEAD")) {
      return jsonResponse({
        ok: true,
        service: WORKER_NAME,
        bucket: "auralive-media",
        endpoints: {
          upload: "POST / or POST /upload (multipart file + name/uid/userName/folder)",
          wallpapers: "GET /wallpapers (lists uploaded image & video wallpapers in auralive-media)",
          emojis: "GET /emojis (lists emoji/*.svga and emoji/*.mp4 profile emojis in auralive-media)",
          catalog: "GET /catalog (lists frames, entry, chat_bubble, special_uid, gift_patti, gifts & hidden admin items)",
          vip: "GET /vip (lists vip/nameplate, vip/frame, vip/bubble, vip/entry, vip/gift_tassel, vip/profile_card, vip/car)",
          level: "GET /level (lists level/level_icon and level/entry_show assets)",
          appIcons: "GET /app-icons (lists app_icon/* dynamic UI icons)",
          banners: "GET /banners (lists banner/* promotional banner images)",
          family: "GET /family (lists family/nameplate, family/crest, family/level_badge, family/star_frame assets)",
          agoraToken: "GET|POST /agora-token?channel=<roomId>&uid=<numericUid> (Agora RTC AccessToken2)",
          rtmToken: "GET|POST /rtm-token?userId=<uid> (Agora Signaling RTM 2.x login token)",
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
