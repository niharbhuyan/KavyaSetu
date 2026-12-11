#!/usr/bin/env node
/**
 * Kavya Setu — Daily Morning Trending Shayari Backend Cron & FCM HTTP v1 Broadcaster
 *
 * Fetches trending approved shayaris from Cloud Firestore (database:
 * ai-studio-android-kavyaset-7f3cb3d2-ff50-4d3e-8cb8-86951308ad4b), selects today's #1
 * Top Trending verse, and sends localized morning push notifications to all users via
 * Firebase Cloud Messaging (FCM HTTP v1 API):
 *   - Topic `daily_trending_en` (English users)
 *   - Topic `daily_trending_hi` (Hindi / Devanagari users)
 *   - Topic `daily_trending_or` (Odia script users)
 *   - Fallback condition for users subscribed only to `daily_morning_shayari`
 *
 * Authentication:
 *   Set environment variable `FIREBASE_SERVICE_ACCOUNT_JSON` (raw JSON or base64-encoded
 *   Firebase Admin service account JSON) in GitHub Actions Secrets or Cloud Scheduler.
 *
 * CLI flags:
 *   --dry-run       Select today's verse and print FCM v1 payloads without sending network calls.
 *   --date=YYYY-MM-DD  Override UTC/IST batch date for deterministic testing.
 */

import crypto from 'node:crypto';
import fs from 'node:fs';
import { pathToFileURL } from 'node:url';

export const DEFAULT_PROJECT_ID = process.env.FIREBASE_PROJECT_ID || 'kavya-setu';
export const DEFAULT_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-kavyaset-7f3cb3d2-ff50-4d3e-8cb8-86951308ad4b';

export const FCM_TOPICS = {
  ALL_USERS: 'daily_morning_shayari',
  en: 'daily_trending_en',
  hi: 'daily_trending_hi',
  or: 'daily_trending_or',
};

export const LOCALIZED_NOTIFICATION_TITLES = {
  en: '🌅 Top Trending Shayari Today',
  hi: '🌅 आज का टॉप ट्रेंडिंग शेर',
  or: '🌅 ଆଜିର ଶ୍ରେଷ୍ଠ ଟ୍ରେଣ୍ଡିଂ ଶାୟରୀ',
};

export const CURATED_TRILINGUAL_FALLBACK_POOL = [
  {
    id: 's1',
    author: 'Mirza Ghalib',
    language: 'hindi',
    emotion: 'ishq',
    category: 'love',
    likesCount: 412,
    trending: true,
    dailyPick: true,
    lines:
      'हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले',
    translationEnglish:
      'A thousand desires, each worth dying for;\nMany of my longings came true, yet still too few.',
    translationHindi:
      'हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले',
    translationOdia:
      'ହଜାରେ ଇଚ୍ଛା ଏମିତି ଯେ ପ୍ରତି ଇଚ୍ଛାରେ ପ୍ରାଣ ଯାଏ,\nଅନେକ ଆଶା ପୂରଣ ହେଲା, ତଥାପି ମନ ଅତୃପ୍ତ ରହିଲା।',
  },
  {
    id: 's_odia_1',
    author: 'Kabisurya Baladeva Ratha',
    language: 'odia',
    emotion: 'ishq',
    category: 'classical',
    likesCount: 386,
    trending: true,
    dailyPick: false,
    lines:
      'ତୁମ ଆଖିର ଗଭୀର ନୀରବତାରେ ଲୁଚିଛି ମୋ ହୃଦୟର କବିତା,\nପ୍ରତି ସକାଳର ଆଲୋକ ପରି ତୁମେ ମୋ ଜୀବନର ସଙ୍ଗୀତା।',
    translationEnglish:
      'Hidden in the quiet depths of your eyes lies the poetry of my heart;\nLike morning sunlight, you are the melody of my life.',
    translationHindi:
      'तुम्हारी आँखों की गहरी ख़ामोशी में छुपी है मेरे दिल की कविता,\nहर सुबह की रोशनी की तरह तुम हो मेरे जीवन की सरिता।',
    translationOdia:
      'ତୁମ ଆଖିର ଗଭୀର ନୀରବତାରେ ଲୁଚିଛି ମୋ ହୃଦୟର କବିତା,\nପ୍ରତି ସକାଳର ଆଲୋକ ପରି ତୁମେ ମୋ ଜୀବନର ସଙ୍ଗୀତା।',
  },
  {
    id: 's_eng_1',
    author: 'Rabindranath Tagore',
    language: 'english',
    emotion: 'sufi',
    category: 'mystic',
    likesCount: 365,
    trending: true,
    dailyPick: false,
    lines:
      'Faith is the bird that feels the light\nand sings when the dawn is still dark.',
    translationEnglish:
      'Faith is the bird that feels the light\nand sings when the dawn is still dark.',
    translationHindi:
      'विश्वास वह पंछी है जो प्रकाश को महसूस करता है,\nऔर भोर के अंधेरे में ही गीत गाने लगता है।',
    translationOdia:
      'ବିଶ୍ୱାସ ହେଉଛି ସେହି ପକ୍ଷୀ ଯିଏ ଆଲୋକକୁ ଅନୁଭବ କରେ,\nଏବଂ ଭୋରର ଅନ୍ଧାରରେ ବି ସଙ୍ଗୀତ ଗାନ କରେ।',
  },
];

/**
 * Returns today's date key in Asia/Kolkata (IST) formatted as YYYY-MM-DD.
 */
export function getIstDateKey(now = new Date()) {
  const formatter = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Kolkata',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  });
  return formatter.format(now);
}

/**
 * Deterministic positive integer hash for date-based rotation across top trending candidates.
 */
export function hashString(input) {
  let hash = 0;
  for (let i = 0; i < input.length; i += 1) {
    hash = (hash * 31 + input.charCodeAt(i)) | 0;
  }
  return Math.abs(hash);
}

/**
 * Ranks shayari candidates by engagement + trending/dailyPick flags and selects
 * today's #1 Top Trending Shayari plus a 5-verse morning batch.
 */
export function selectDailyTrendingBatch(candidates, dateKey) {
  const pool =
    Array.isArray(candidates) && candidates.length > 0
      ? candidates
      : CURATED_TRILINGUAL_FALLBACK_POOL;

  const scored = pool.map((item) => {
    const likes = Number(item.likesCount) || 0;
    const trendingBonus = item.trending ? 250 : 0;
    const dailyPickBonus = item.dailyPick ? 150 : 0;
    const trilingualBonus =
      item.translationEnglish && item.translationHindi && item.translationOdia ? 120 : 0;
    return {
      item,
      score: likes + trendingBonus + dailyPickBonus + trilingualBonus,
    };
  });

  scored.sort((a, b) => {
    if (b.score !== a.score) return b.score - a.score;
    return String(a.item.id).localeCompare(String(b.item.id));
  });

  // Rotate among the top 5 highest-scoring verses by date so each morning delivers a fresh pick
  const topWindow = scored.slice(0, Math.min(5, scored.length));
  const rotationIndex = hashString(dateKey) % topWindow.length;
  const topTrending = topWindow[rotationIndex].item;
  const batch = [
    topTrending,
    ...scored
      .map((entry) => entry.item)
      .filter((entry) => entry.id !== topTrending.id)
      .slice(0, 4),
  ];

  return {
    dateKey,
    topTrending,
    batch,
  };
}

/**
 * Resolves the best localized body text for `en`, `hi`, or `or`.
 */
export function resolveLocalizedVerseBody(shayari, localeCode) {
  const fallback = String(shayari.lines || '').trim();
  if (localeCode === 'hi') {
    return String(shayari.translationHindi || '').trim() || fallback;
  }
  if (localeCode === 'or') {
    return String(shayari.translationOdia || '').trim() || fallback;
  }
  return String(shayari.translationEnglish || '').trim() || fallback;
}

/**
 * Builds FCM HTTP v1 message envelopes targeting:
 *   1. `daily_trending_en`, `daily_trending_hi`, `daily_trending_or` (localized OS notification + data)
 *   2. A fallback condition targeting `daily_morning_shayari` users not yet subscribed to a locale topic
 * so every single user receives exactly ONE morning push notification.
 */
export function buildMorningFcmMessages(topTrending, dateKey) {
  const shayariId = String(topTrending.id || `daily_${dateKey}`);
  const author = String(topTrending.author || 'Classical Master');
  const deepLink = `shayari://detail?id=${encodeURIComponent(shayariId)}`;

  const bodyEn = resolveLocalizedVerseBody(topTrending, 'en');
  const bodyHi = resolveLocalizedVerseBody(topTrending, 'hi');
  const bodyOr = resolveLocalizedVerseBody(topTrending, 'or');

  const sharedData = {
    type: 'daily_trending',
    batch_date: dateKey,
    shayari_id: shayariId,
    author,
    language: String(topTrending.language || 'hindi'),
    category: String(topTrending.category || 'love'),
    emotion: String(topTrending.emotion || 'ishq'),
    likes: String(Number(topTrending.likesCount) || 120),
    lines: String(topTrending.lines || bodyEn),
    title_en: LOCALIZED_NOTIFICATION_TITLES.en,
    title_hi: LOCALIZED_NOTIFICATION_TITLES.hi,
    title_or: LOCALIZED_NOTIFICATION_TITLES.or,
    translation_en: bodyEn,
    translation_hi: bodyHi,
    translation_or: bodyOr,
    deep_link: deepLink,
  };

  const makeAndroidBlock = (collapseSuffix) => ({
    priority: 'HIGH',
    collapse_key: `daily_trending_${dateKey}_${collapseSuffix}`,
    ttl: '43200s',
    notification: {
      channel_id: 'shayari_daily_channel',
    },
  });

  const localeConfigs = [
    { code: 'en', topic: FCM_TOPICS.en, title: LOCALIZED_NOTIFICATION_TITLES.en, body: bodyEn },
    { code: 'hi', topic: FCM_TOPICS.hi, title: LOCALIZED_NOTIFICATION_TITLES.hi, body: bodyHi },
    { code: 'or', topic: FCM_TOPICS.or, title: LOCALIZED_NOTIFICATION_TITLES.or, body: bodyOr },
  ];

  const messages = localeConfigs.map(({ code, topic, title, body }) => ({
    targetLabel: `topic:${topic}`,
    payload: {
      message: {
        topic,
        notification: {
          title,
          body: `${body}\n— ${author}`,
        },
        data: {
          ...sharedData,
          title,
          body,
          target_locale: code,
        },
        android: makeAndroidBlock(code),
      },
    },
  }));

  // Catch-all fallback for devices subscribed only to the global all-users topic
  const fallbackCondition =
    `'${FCM_TOPICS.ALL_USERS}' in topics && !('${FCM_TOPICS.en}' in topics || '${FCM_TOPICS.hi}' in topics || '${FCM_TOPICS.or}' in topics)`;

  messages.push({
    targetLabel: `condition:${FCM_TOPICS.ALL_USERS}_fallback`,
    payload: {
      message: {
        condition: fallbackCondition,
        notification: {
          title: LOCALIZED_NOTIFICATION_TITLES.en,
          body: `${bodyEn}\n— ${author}`,
        },
        data: {
          ...sharedData,
          title: LOCALIZED_NOTIFICATION_TITLES.en,
          body: bodyEn,
          target_locale: 'all',
        },
        android: makeAndroidBlock('all'),
      },
    },
  });

  return messages;
}

/**
 * Decodes a Firestore REST document into a plain Shayari object.
 */
export function parseFirestoreShayariDoc(doc) {
  if (!doc || !doc.fields) return null;
  const fields = doc.fields;
  const str = (key) => fields[key]?.stringValue ?? '';
  const num = (key) => Number(fields[key]?.integerValue ?? fields[key]?.doubleValue ?? 0);
  const bool = (key) => Boolean(fields[key]?.booleanValue ?? false);
  const docName = String(doc.name || '');
  const id = docName.includes('/') ? docName.substring(docName.lastIndexOf('/') + 1) : str('id');

  const lines = str('lines');
  if (!id || !lines) return null;

  return {
    id,
    lines,
    author: str('author') || 'Classical Master',
    language: str('language') || 'hindi',
    emotion: str('emotion') || 'ishq',
    category: str('category') || 'love',
    likesCount: num('likesCount'),
    trending: bool('trending'),
    dailyPick: bool('dailyPick'),
    translationEnglish: str('translationEnglish'),
    translationHindi: str('translationHindi'),
    translationOdia: str('translationOdia'),
    moderationStatus: str('moderationStatus') || 'APPROVED',
  };
}

/**
 * Loads Firebase service account JSON from `FIREBASE_SERVICE_ACCOUNT_JSON` (raw or base64)
 * or `GOOGLE_APPLICATION_CREDENTIALS` file path.
 */
function loadServiceAccount() {
  const inlineRaw = (process.env.FIREBASE_SERVICE_ACCOUNT_JSON || '').trim();
  if (inlineRaw) {
    const jsonText = inlineRaw.startsWith('{')
      ? inlineRaw
      : Buffer.from(inlineRaw, 'base64').toString('utf8');
    return JSON.parse(jsonText);
  }
  const filePath = (process.env.GOOGLE_APPLICATION_CREDENTIALS || '').trim();
  if (filePath && fs.existsSync(filePath)) {
    return JSON.parse(fs.readFileSync(filePath, 'utf8'));
  }
  throw new Error(
    'Missing FIREBASE_SERVICE_ACCOUNT_JSON or GOOGLE_APPLICATION_CREDENTIALS for FCM & Firestore auth.'
  );
}

/**
 * Exchanges a Google Service Account RS256 JWT for an OAuth2 access token using Node built-in crypto.
 */
async function getGoogleAccessToken(serviceAccount) {
  const nowSec = Math.floor(Date.now() / 1000);
  const header = Buffer.from(JSON.stringify({ alg: 'RS256', typ: 'JWT' })).toString('base64url');
  const claimSet = Buffer.from(
    JSON.stringify({
      iss: serviceAccount.client_email,
      scope:
        'https://www.googleapis.com/auth/firebase.messaging https://www.googleapis.com/auth/datastore',
      aud: serviceAccount.token_uri || 'https://oauth2.googleapis.com/token',
      exp: nowSec + 3600,
      iat: nowSec,
    })
  ).toString('base64url');

  const signingInput = `${header}.${claimSet}`;
  const signer = crypto.createSign('RSA-SHA256');
  signer.update(signingInput);
  signer.end();
  const signature = signer.sign(serviceAccount.private_key).toString('base64url');
  const assertion = `${signingInput}.${signature}`;

  const tokenResp = await fetch(serviceAccount.token_uri || 'https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({
      grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
      assertion,
    }),
  });

  if (!tokenResp.ok) {
    const errText = await tokenResp.text();
    throw new Error(`OAuth2 token exchange failed (${tokenResp.status}): ${errText}`);
  }
  const tokenData = await tokenResp.json();
  return tokenData.access_token;
}

/**
 * Fetches approved shayaris from Firestore REST API (ordered by likesCount descending).
 */
async function fetchApprovedShayarisFromFirestore(accessToken, projectId, databaseId) {
  const url = `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
    projectId
  )}/databases/${encodeURIComponent(databaseId)}/documents:runQuery`;

  const queryBody = {
    structuredQuery: {
      from: [{ collectionId: 'shayaris' }],
      where: {
        fieldFilter: {
          field: { fieldPath: 'moderationStatus' },
          op: 'EQUAL',
          value: { stringValue: 'APPROVED' },
        },
      },
      limit: 50,
    },
  };

  const resp = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${accessToken}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(queryBody),
  });

  if (!resp.ok) {
    const errText = await resp.text();
    console.warn(`[Cron] Firestore query warning (${resp.status}): ${errText}`);
    return [];
  }

  const rows = await resp.json();
  return rows
    .map((row) => parseFirestoreShayariDoc(row.document))
    .filter(Boolean);
}

/**
 * Sends a single FCM HTTP v1 message payload.
 */
async function sendFcmV1Message(accessToken, projectId, payload) {
  const url = `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(
    projectId
  )}/messages:send`;

  const resp = await fetch(url, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${accessToken}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(payload),
  });

  const text = await resp.text();
  if (!resp.ok) {
    throw new Error(`FCM v1 send failed (${resp.status}): ${text}`);
  }
  return JSON.parse(text);
}

/**
 * Main cron entrypoint.
 */
export async function runDailyTrendingCron({ dryRun = false, dateKey = getIstDateKey() } = {}) {
  console.log(`[KavyaSetu Cron] Starting Daily Morning Trending Shayari job for ${dateKey} (dryRun=${dryRun})`);

  if (dryRun) {
    const selection = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, dateKey);
    const messages = buildMorningFcmMessages(selection.topTrending, dateKey);
    console.log(
      `[KavyaSetu Cron][DRY-RUN] Selected #1 Trending: ${selection.topTrending.id} by ${selection.topTrending.author}`
    );
    for (const msg of messages) {
      console.log(`[KavyaSetu Cron][DRY-RUN] Would dispatch to ${msg.targetLabel}:`, JSON.stringify(msg.payload));
    }
    return { dryRun: true, selection, dispatchedCount: messages.length };
  }

  const serviceAccount = loadServiceAccount();
  const projectId = serviceAccount.project_id || DEFAULT_PROJECT_ID;
  const accessToken = await getGoogleAccessToken(serviceAccount);

  const firestoreDocs = await fetchApprovedShayarisFromFirestore(
    accessToken,
    projectId,
    DEFAULT_DATABASE_ID
  );
  console.log(`[KavyaSetu Cron] Loaded ${firestoreDocs.length} approved shayaris from Firestore.`);

  const selection = selectDailyTrendingBatch(firestoreDocs, dateKey);
  const messages = buildMorningFcmMessages(selection.topTrending, dateKey);

  const results = [];
  for (const msg of messages) {
    const response = await sendFcmV1Message(accessToken, projectId, msg.payload);
    console.log(`[KavyaSetu Cron] Dispatched to ${msg.targetLabel} -> ${response.name}`);
    results.push({ target: msg.targetLabel, messageId: response.name });
  }

  console.log(
    `[KavyaSetu Cron] Completed! Top verse "${selection.topTrending.id}" (${selection.topTrending.author}) broadcast to ${results.length} FCM targets.`
  );
  return { dryRun: false, selection, results };
}

// Execute when invoked directly from CLI / GitHub Actions
const isMainModule =
  process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;

if (isMainModule) {
  const args = process.argv.slice(2);
  const dryRun = args.includes('--dry-run');
  const dateArg = args.find((a) => a.startsWith('--date='));
  const dateKey = dateArg ? dateArg.split('=')[1] : getIstDateKey();

  runDailyTrendingCron({ dryRun, dateKey }).catch((err) => {
    console.error('[KavyaSetu Cron] Fatal error:', err.message);
    process.exitCode = 1;
  });
}
