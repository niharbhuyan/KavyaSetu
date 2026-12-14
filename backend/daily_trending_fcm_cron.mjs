#!/usr/bin/env node
/**
 * Kavya Setu — Two-Phase Daily Automated Trending Shayari Backend & FCM HTTP v1 Broadcaster
 *
 * Phase 1 — Nightly Refresh (`--mode=nightly-refresh`, runs every night at 12:05 AM IST):
 *   - Queries Cloud Firestore (`ai-studio-android-kavyaset-7f3cb3d2-ff50-4d3e-8cb8-86951308ad4b`)
 *     for approved shayaris across English, Hindi, and Odia and emotions (Love, Sadness, Motivation).
 *   - Re-ranks and rotates a fresh 5-verse trending batch with #1 Top Trending Shayari of the Day.
 *   - Updates `trending` and `dailyPick` flags on `shayaris/{id}` documents in Firestore.
 *   - Persists the nightly batch snapshot to `daily_trending_batches/{YYYY-MM-DD}` and
 *     `daily_trending_batches/latest` (with `morningPushSent: false`).
 *
 * Phase 2 — Morning Push Notification (`--mode=morning-push`, runs every morning at 8:00 AM IST):
 *   - Loads today's nightly-refreshed batch from `daily_trending_batches/{YYYY-MM-DD}` (falling back
 *     to live refresh if the nightly batch has not been created yet).
 *   - Dispatches localized FCM HTTP v1 push notifications featuring the #1 Top Trending Shayari to:
 *       - Topic `daily_trending_en` (English users)
 *       - Topic `daily_trending_hi` (Hindi / Devanagari users)
 *       - Topic `daily_trending_or` (Odia script users)
 *       - Fallback condition for users subscribed only to `daily_morning_shayari`
 *   - Marks `morningPushSent: true` on `daily_trending_batches/{YYYY-MM-DD}` and `latest`.
 *
 * Authentication:
 *   Set environment variable `FIREBASE_SERVICE_ACCOUNT_JSON` (raw JSON or base64-encoded
 *   Firebase Admin service account JSON) in GitHub Actions Secrets or Cloud Scheduler.
 *
 * CLI flags:
 *   --mode=nightly-refresh | morning-push | full   (default: full)
 *   --dry-run          Run without sending live Firestore writes or FCM pushes.
 *   --date=YYYY-MM-DD  Override IST batch date for deterministic testing.
 *   --force            Re-send morning push even if `morningPushSent` is already true.
 */

import crypto from 'node:crypto';
import fs from 'node:fs';
import { pathToFileURL } from 'node:url';

export const DEFAULT_PROJECT_ID = process.env.FIREBASE_PROJECT_ID || 'kavya-setu';
export const DEFAULT_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-kavyaset-7f3cb3d2-ff50-4d3e-8cb8-86951308ad4b';

export const DAILY_BATCH_COLLECTION = 'daily_trending_batches';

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
    category: 'love',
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
    emotion: 'hausla',
    category: 'inspiration',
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
  {
    id: 's_hi_dard_1',
    author: 'Jaun Elia',
    language: 'hindi',
    emotion: 'dard',
    category: 'sorrow',
    likesCount: 348,
    trending: true,
    dailyPick: false,
    lines:
      'कितनी दिलकश हो तुम कितना दिल-जू हूँ मैं\nक्या सितम है कि हम लोग मर जाएँगे',
    translationEnglish:
      'How enchanting you are, how tender-hearted am I;\nWhat quiet sorrow that even we must one day fade away.',
    translationHindi:
      'कितनी दिलकश हो तुम कितना दिल-जू हूँ मैं\nक्या सितम है कि हम लोग मर जाएँगे',
    translationOdia:
      'ତୁମେ କେତେ ମନୋହର, ମୁଁ କେତେ କୋମଳ ହୃଦୟ,\nକେତେ ଦୁଃଖର କଥା ଯେ ଦିନେ ଆମେ ସବୁ ମିଳେଇ ଯିବା।',
  },
  {
    id: 's_or_hausla_1',
    author: 'Gopabandhu Das',
    language: 'odia',
    emotion: 'hausla',
    category: 'inspiration',
    likesCount: 334,
    trending: true,
    dailyPick: false,
    lines:
      'ମିଶୁ ମୋର ଦେହ ଏ ଦେଶ ମାଟିରେ,\nଦେଶବାସୀ ଚାଲି ଯାଆନ୍ତୁ ପିଠିରେ।',
    translationEnglish:
      'Let my life merge into the soil of this homeland,\nSo my people may march forward with courage.',
    translationHindi:
      'मिल जाए मेरा जीवन इस माटी के संग,\nताकि मेरे देशवासी साहस से आगे बढ़ें।',
    translationOdia:
      'ମିଶୁ ମୋର ଦେହ ଏ ଦେଶ ମାଟିରେ,\nଦେଶବାସୀ ଚାଲି ଯାଆନ୍ତୁ ପିଠିରେ।',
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
 * Ranks shayari candidates by engagement + trending/dailyPick + trilingual coverage and selects:
 *  - A dedicated fresh #1 Top Trending Shayari for EACH language (`en`, `hi`, `or`)
 *  - An overall #1 Top Trending Shayari and balanced 5-verse morning batch across English, Hindi, and Odia
 */
export function selectDailyTrendingBatch(candidates, dateKey) {
  const pool =
    Array.isArray(candidates) && candidates.length > 0
      ? candidates
      : CURATED_TRILINGUAL_FALLBACK_POOL;

  const scoreItem = (item, seedSalt = '') => {
    const likes = Number(item.likesCount) || 0;
    const trendingBonus = item.trending ? 250 : 0;
    const dailyPickBonus = item.dailyPick ? 150 : 0;
    const trilingualBonus =
      item.translationEnglish && item.translationHindi && item.translationOdia ? 120 : 0;
    const dailyJitter = hashString(`${item.id}:${dateKey}:${seedSalt}`) % 40;
    return likes + trendingBonus + dailyPickBonus + trilingualBonus + dailyJitter;
  };

  const scored = pool
    .map((item) => ({ item, score: scoreItem(item) }))
    .sort((a, b) => {
      if (b.score !== a.score) return b.score - a.score;
      return String(a.item.id).localeCompare(String(b.item.id));
    });

  // Rotate among the top 5 highest-scoring verses by date for the overall spotlight
  const topWindow = scored.slice(0, Math.min(5, scored.length));
  const rotationIndex = hashString(dateKey) % topWindow.length;
  const topTrending = topWindow[rotationIndex].item;

  // Select a dedicated fresh #1 Top Trending Shayari for EACH supported language (en, hi, or)
  const pickTopForLanguage = (langName, localeCode) => {
    const langMatches = scored.filter(
      (entry) => String(entry.item.language || '').toLowerCase() === langName
    );
    if (langMatches.length === 0) {
      return topTrending;
    }
    const langWindow = langMatches.slice(0, Math.min(3, langMatches.length));
    const idx = hashString(`${dateKey}:${localeCode}`) % langWindow.length;
    return langWindow[idx].item;
  };

  const topByLanguage = {
    en: pickTopForLanguage('english', 'en'),
    hi: pickTopForLanguage('hindi', 'hi'),
    or: pickTopForLanguage('odia', 'or'),
  };

  const batch = [];
  const usedIds = new Set();

  // Guarantee today's overall #1 plus all 3 per-language #1 picks are in the 5-verse batch
  for (const priorityItem of [topTrending, topByLanguage.hi, topByLanguage.or, topByLanguage.en]) {
    if (priorityItem && !usedIds.has(priorityItem.id) && batch.length < 5) {
      batch.push(priorityItem);
      usedIds.add(priorityItem.id);
    }
  }

  for (const entry of scored) {
    if (batch.length >= 5) break;
    if (!usedIds.has(entry.item.id)) {
      batch.push(entry.item);
      usedIds.add(entry.item.id);
    }
  }

  return {
    dateKey,
    topTrending,
    topByLanguage,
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
 * Builds the Firestore REST document fields for `daily_trending_batches/{dateKey}` and `latest`,
 * including dedicated per-language top trending IDs (`en`, `hi`, `or`).
 */
export function buildFirestoreBatchDocument(
  selection,
  { morningPushSent = false, nowIso = new Date().toISOString() } = {}
) {
  const top = selection.topTrending;
  const topEn = selection.topByLanguage?.en || top;
  const topHi = selection.topByLanguage?.hi || top;
  const topOr = selection.topByLanguage?.or || top;

  const bodyEn = resolveLocalizedVerseBody(top, 'en');
  const bodyHi = resolveLocalizedVerseBody(top, 'hi');
  const bodyOr = resolveLocalizedVerseBody(top, 'or');

  return {
    fields: {
      batchDate: { stringValue: String(selection.dateKey) },
      topTrendingId: { stringValue: String(top.id) },
      topTrendingEnglishId: { stringValue: String(topEn.id) },
      topTrendingHindiId: { stringValue: String(topHi.id) },
      topTrendingOdiaId: { stringValue: String(topOr.id) },
      topTrendingAuthor: { stringValue: String(top.author || 'Classical Master') },
      topTrendingLanguage: { stringValue: String(top.language || 'hindi') },
      topTrendingEmotion: { stringValue: String(top.emotion || 'ishq') },
      topTrendingCategory: { stringValue: String(top.category || 'love') },
      topTrendingLines: { stringValue: String(top.lines || bodyEn) },
      translationEnglish: { stringValue: bodyEn },
      translationHindi: { stringValue: bodyHi },
      translationOdia: { stringValue: bodyOr },
      likesCount: { integerValue: String(Number(top.likesCount) || 120) },
      batchShayariIds: {
        arrayValue: {
          values: selection.batch.map((item) => ({ stringValue: String(item.id) })),
        },
      },
      morningPushSent: { booleanValue: Boolean(morningPushSent) },
      refreshedAt: { timestampValue: nowIso },
      updatedAt: { timestampValue: nowIso },
    },
  };
}

/**
 * Parses a Firestore REST `daily_trending_batches/{id}` document back into a structured batch object.
 */
export function parseFirestoreDailyBatchDoc(doc) {
  if (!doc || !doc.fields) return null;
  const fields = doc.fields;
  const str = (key) => fields[key]?.stringValue ?? '';
  const num = (key) => Number(fields[key]?.integerValue ?? fields[key]?.doubleValue ?? 0);
  const bool = (key) => Boolean(fields[key]?.booleanValue ?? false);

  const topTrendingId = str('topTrendingId');
  const batchDate = str('batchDate');
  const lines = str('topTrendingLines');
  if (!topTrendingId || !batchDate || !lines) return null;

  const batchIdsRaw = fields.batchShayariIds?.arrayValue?.values || [];
  const batchShayariIds = batchIdsRaw.map((v) => v?.stringValue ?? '').filter(Boolean);

  return {
    batchDate,
    topTrendingId,
    topTrendingEnglishId: str('topTrendingEnglishId') || topTrendingId,
    topTrendingHindiId: str('topTrendingHindiId') || topTrendingId,
    topTrendingOdiaId: str('topTrendingOdiaId') || topTrendingId,
    batchShayariIds,
    morningPushSent: bool('morningPushSent'),
    refreshedAt: fields.refreshedAt?.timestampValue ?? '',
    topTrending: {
      id: topTrendingId,
      author: str('topTrendingAuthor') || 'Classical Master',
      language: str('topTrendingLanguage') || 'hindi',
      emotion: str('topTrendingEmotion') || 'ishq',
      category: str('topTrendingCategory') || 'love',
      lines,
      translationEnglish: str('translationEnglish'),
      translationHindi: str('translationHindi'),
      translationOdia: str('translationOdia'),
      likesCount: num('likesCount'),
      trending: true,
      dailyPick: true,
    },
  };
}

/**
 * Builds FCM HTTP v1 message envelopes targeting:
 *   1. `daily_trending_en` (native English top trending shayari)
 *   2. `daily_trending_hi` (native Hindi / Devanagari top trending shayari)
 *   3. `daily_trending_or` (native Odia script top trending shayari)
 *   4. A fallback condition targeting `daily_morning_shayari` users not yet subscribed to a locale topic
 * so every single user receives exactly ONE engaging morning push notification in their language.
 */
export function buildMorningFcmMessages(topTrendingOrSelection, dateKey) {
  const isSelection =
    topTrendingOrSelection &&
    typeof topTrendingOrSelection === 'object' &&
    'topTrending' in topTrendingOrSelection;

  const overallTop = isSelection ? topTrendingOrSelection.topTrending : topTrendingOrSelection;
  const topByLanguage = isSelection && topTrendingOrSelection.topByLanguage
    ? topTrendingOrSelection.topByLanguage
    : { en: overallTop, hi: overallTop, or: overallTop };

  const buildDataForVerse = (verse, localeCode, title, body) => {
    const shayariId = String(verse.id || `daily_${dateKey}`);
    const author = String(verse.author || 'Classical Master');
    const bodyEn = resolveLocalizedVerseBody(verse, 'en');
    const bodyHi = resolveLocalizedVerseBody(verse, 'hi');
    const bodyOr = resolveLocalizedVerseBody(verse, 'or');
    return {
      type: 'daily_trending',
      batch_date: dateKey,
      shayari_id: shayariId,
      author,
      language: String(verse.language || 'hindi'),
      category: String(verse.category || 'love'),
      emotion: String(verse.emotion || 'ishq'),
      likes: String(Number(verse.likesCount) || 120),
      lines: String(verse.lines || body),
      title,
      body,
      target_locale: localeCode,
      title_en: LOCALIZED_NOTIFICATION_TITLES.en,
      title_hi: LOCALIZED_NOTIFICATION_TITLES.hi,
      title_or: LOCALIZED_NOTIFICATION_TITLES.or,
      translation_en: bodyEn,
      translation_hi: bodyHi,
      translation_or: bodyOr,
      deep_link: `shayari://detail?id=${encodeURIComponent(shayariId)}`,
    };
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
    { code: 'en', topic: FCM_TOPICS.en, title: LOCALIZED_NOTIFICATION_TITLES.en, verse: topByLanguage.en || overallTop },
    { code: 'hi', topic: FCM_TOPICS.hi, title: LOCALIZED_NOTIFICATION_TITLES.hi, verse: topByLanguage.hi || overallTop },
    { code: 'or', topic: FCM_TOPICS.or, title: LOCALIZED_NOTIFICATION_TITLES.or, verse: topByLanguage.or || overallTop },
  ];

  const messages = localeConfigs.map(({ code, topic, title, verse }) => {
    const body = resolveLocalizedVerseBody(verse, code);
    const author = String(verse.author || 'Classical Master');
    return {
      targetLabel: `topic:${topic}`,
      payload: {
        message: {
          topic,
          notification: {
            title,
            body: `${body}\n— ${author}`,
          },
          data: buildDataForVerse(verse, code, title, body),
          android: makeAndroidBlock(code),
        },
      },
    };
  });

  // Catch-all fallback for devices subscribed only to the global all-users topic
  const fallbackCondition =
    `'${FCM_TOPICS.ALL_USERS}' in topics && !('${FCM_TOPICS.en}' in topics || '${FCM_TOPICS.hi}' in topics || '${FCM_TOPICS.or}' in topics)`;
  const fallbackBodyEn = resolveLocalizedVerseBody(overallTop, 'en');
  const fallbackAuthor = String(overallTop.author || 'Classical Master');

  messages.push({
    targetLabel: `condition:${FCM_TOPICS.ALL_USERS}_fallback`,
    payload: {
      message: {
        condition: fallbackCondition,
        notification: {
          title: LOCALIZED_NOTIFICATION_TITLES.en,
          body: `${fallbackBodyEn}\n— ${fallbackAuthor}`,
        },
        data: buildDataForVerse(overallTop, 'all', LOCALIZED_NOTIFICATION_TITLES.en, fallbackBodyEn),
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

function firestoreDocBaseUrl(projectId, databaseId) {
  return `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
    projectId
  )}/databases/${encodeURIComponent(databaseId)}/documents`;
}

/**
 * Fetches approved shayaris from Firestore REST API.
 */
async function fetchApprovedShayarisFromFirestore(accessToken, projectId, databaseId) {
  const url = `${firestoreDocBaseUrl(projectId, databaseId)}:runQuery`;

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
      limit: 60,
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
  return rows.map((row) => parseFirestoreShayariDoc(row.document)).filter(Boolean);
}

/**
 * Fetches a persisted nightly trending batch document from Firestore (`daily_trending_batches/{docId}`).
 */
async function fetchDailyTrendingBatchFromFirestore(accessToken, projectId, databaseId, docId) {
  const url = `${firestoreDocBaseUrl(projectId, databaseId)}/${DAILY_BATCH_COLLECTION}/${encodeURIComponent(docId)}`;
  const resp = await fetch(url, {
    method: 'GET',
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (resp.status === 404) return null;
  if (!resp.ok) {
    const errText = await resp.text();
    console.warn(`[Cron] Failed reading ${DAILY_BATCH_COLLECTION}/${docId} (${resp.status}): ${errText}`);
    return null;
  }
  const doc = await resp.json();
  return parseFirestoreDailyBatchDoc(doc);
}

/**
 * Persists the nightly-refreshed batch snapshot to `daily_trending_batches/{dateKey}` and `latest`.
 */
async function writeDailyTrendingBatchToFirestore(
  accessToken,
  projectId,
  databaseId,
  selection,
  { morningPushSent = false } = {}
) {
  const nowIso = new Date().toISOString();
  const payload = buildFirestoreBatchDocument(selection, { morningPushSent, nowIso });
  const baseUrl = firestoreDocBaseUrl(projectId, databaseId);

  for (const docId of [selection.dateKey, 'latest']) {
    const url = `${baseUrl}/${DAILY_BATCH_COLLECTION}/${encodeURIComponent(docId)}`;
    const resp = await fetch(url, {
      method: 'PATCH',
      headers: {
        Authorization: `Bearer ${accessToken}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(payload),
    });
    if (!resp.ok) {
      const errText = await resp.text();
      console.warn(`[Cron] Failed writing ${DAILY_BATCH_COLLECTION}/${docId} (${resp.status}): ${errText}`);
    }
  }
}

/**
 * Updates `trending` and `dailyPick` flags on affected `shayaris/{id}` documents during nightly refresh.
 */
async function updateShayariTrendingFlagsInFirestore(
  accessToken,
  projectId,
  databaseId,
  allFirestoreDocs,
  selection
) {
  if (!Array.isArray(allFirestoreDocs) || allFirestoreDocs.length === 0) return 0;

  const baseUrl = firestoreDocBaseUrl(projectId, databaseId);
  const topId = selection.topTrending.id;
  const batchIdSet = new Set(selection.batch.map((item) => item.id));
  const nowIso = new Date().toISOString();
  let updatedCount = 0;

  for (const doc of allFirestoreDocs) {
    const desiredDailyPick = doc.id === topId;
    const desiredTrending = batchIdSet.has(doc.id);
    if (Boolean(doc.dailyPick) === desiredDailyPick && Boolean(doc.trending) === desiredTrending) {
      continue;
    }

    const url =
      `${baseUrl}/shayaris/${encodeURIComponent(doc.id)}` +
      `?updateMask.fieldPaths=trending&updateMask.fieldPaths=dailyPick&updateMask.fieldPaths=updatedAt`;
    const resp = await fetch(url, {
      method: 'PATCH',
      headers: {
        Authorization: `Bearer ${accessToken}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        fields: {
          trending: { booleanValue: desiredTrending },
          dailyPick: { booleanValue: desiredDailyPick },
          updatedAt: { timestampValue: nowIso },
        },
      }),
    });
    if (resp.ok) {
      updatedCount += 1;
    }
  }
  return updatedCount;
}

/**
 * Marks `morningPushSent = true` on `daily_trending_batches/{dateKey}` and `latest`.
 */
async function markDailyBatchMorningPushSent(accessToken, projectId, databaseId, dateKey) {
  const baseUrl = firestoreDocBaseUrl(projectId, databaseId);
  const nowIso = new Date().toISOString();
  const mask =
    '?updateMask.fieldPaths=morningPushSent&updateMask.fieldPaths=morningPushSentAt&updateMask.fieldPaths=updatedAt';

  for (const docId of [dateKey, 'latest']) {
    const url = `${baseUrl}/${DAILY_BATCH_COLLECTION}/${encodeURIComponent(docId)}${mask}`;
    await fetch(url, {
      method: 'PATCH',
      headers: {
        Authorization: `Bearer ${accessToken}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        fields: {
          morningPushSent: { booleanValue: true },
          morningPushSentAt: { timestampValue: nowIso },
          updatedAt: { timestampValue: nowIso },
        },
      }),
    });
  }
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
 * Phase 1 — Nightly Refresh: refreshes trending shayari rankings & writes today's batch to Firestore.
 */
export async function runNightlyTrendingRefresh({
  dryRun = false,
  dateKey = getIstDateKey(),
} = {}) {
  console.log(
    `[KavyaSetu Nightly Refresh] Refreshing trending shayari catalog for ${dateKey} (dryRun=${dryRun})`
  );

  if (dryRun) {
    const selection = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, dateKey);
    const firestoreBatchDoc = buildFirestoreBatchDocument(selection, { morningPushSent: false });
    console.log(
      `[KavyaSetu Nightly Refresh][DRY-RUN] Selected #1 Top Trending: ${selection.topTrending.id} (${selection.topTrending.author}); batch=${selection.batch.map((i) => i.id).join(',')}`
    );
    return {
      mode: 'nightly-refresh',
      dryRun: true,
      dateKey,
      selection,
      firestoreBatchDoc,
      updatedShayariFlagsCount: selection.batch.length,
    };
  }

  const serviceAccount = loadServiceAccount();
  const projectId = serviceAccount.project_id || DEFAULT_PROJECT_ID;
  const accessToken = await getGoogleAccessToken(serviceAccount);

  const firestoreDocs = await fetchApprovedShayarisFromFirestore(
    accessToken,
    projectId,
    DEFAULT_DATABASE_ID
  );
  const selection = selectDailyTrendingBatch(firestoreDocs, dateKey);
  const updatedShayariFlagsCount = await updateShayariTrendingFlagsInFirestore(
    accessToken,
    projectId,
    DEFAULT_DATABASE_ID,
    firestoreDocs,
    selection
  );
  await writeDailyTrendingBatchToFirestore(accessToken, projectId, DEFAULT_DATABASE_ID, selection, {
    morningPushSent: false,
  });

  console.log(
    `[KavyaSetu Nightly Refresh] Persisted ${DAILY_BATCH_COLLECTION}/${dateKey} & latest (top=${selection.topTrending.id}, updatedFlags=${updatedShayariFlagsCount}).`
  );
  return {
    mode: 'nightly-refresh',
    dryRun: false,
    dateKey,
    selection,
    updatedShayariFlagsCount,
  };
}

/**
 * Phase 2 — Morning Push: loads the nightly-refreshed top trending shayari and broadcasts via FCM.
 */
export async function runMorningTrendingPush({
  dryRun = false,
  dateKey = getIstDateKey(),
  force = false,
} = {}) {
  console.log(
    `[KavyaSetu Morning Push] Preparing morning FCM push for ${dateKey} (dryRun=${dryRun}, force=${force})`
  );

  if (dryRun) {
    const selection = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, dateKey);
    const messages = buildMorningFcmMessages(selection, dateKey);
    console.log(
      `[KavyaSetu Morning Push][DRY-RUN] Would broadcast per-language trending picks (EN=${selection.topByLanguage.en.id}, HI=${selection.topByLanguage.hi.id}, OR=${selection.topByLanguage.or.id}) to ${messages.length} FCM targets.`
    );
    return {
      mode: 'morning-push',
      dryRun: true,
      dateKey,
      selection,
      dispatchedCount: messages.length,
      messages,
    };
  }

  const serviceAccount = loadServiceAccount();
  const projectId = serviceAccount.project_id || DEFAULT_PROJECT_ID;
  const accessToken = await getGoogleAccessToken(serviceAccount);

  let nightlyBatch = await fetchDailyTrendingBatchFromFirestore(
    accessToken,
    projectId,
    DEFAULT_DATABASE_ID,
    dateKey
  );

  if (nightlyBatch && nightlyBatch.morningPushSent && !force) {
    console.log(
      `[KavyaSetu Morning Push] Push already sent for ${dateKey} (top=${nightlyBatch.topTrendingId}). Skipping duplicate broadcast.`
    );
    return {
      mode: 'morning-push',
      dryRun: false,
      skippedAlreadySent: true,
      dateKey,
      topTrendingId: nightlyBatch.topTrendingId,
      results: [],
    };
  }

  let selection;
  const firestoreDocs = await fetchApprovedShayarisFromFirestore(
    accessToken,
    projectId,
    DEFAULT_DATABASE_ID
  );
  if (nightlyBatch) {
    const byId = new Map(firestoreDocs.map((d) => [d.id, d]));
    const fallbackTop = nightlyBatch.topTrending;
    selection = {
      dateKey,
      topTrending: fallbackTop,
      topByLanguage: {
        en: byId.get(nightlyBatch.topTrendingEnglishId) || fallbackTop,
        hi: byId.get(nightlyBatch.topTrendingHindiId) || fallbackTop,
        or: byId.get(nightlyBatch.topTrendingOdiaId) || fallbackTop,
      },
      batch: [fallbackTop],
    };
  } else {
    selection = selectDailyTrendingBatch(firestoreDocs, dateKey);
    await writeDailyTrendingBatchToFirestore(accessToken, projectId, DEFAULT_DATABASE_ID, selection, {
      morningPushSent: false,
    });
  }

  const messages = buildMorningFcmMessages(selection, dateKey);
  const results = [];
  for (const msg of messages) {
    const response = await sendFcmV1Message(accessToken, projectId, msg.payload);
    console.log(`[KavyaSetu Morning Push] Dispatched to ${msg.targetLabel} -> ${response.name}`);
    results.push({ target: msg.targetLabel, messageId: response.name });
  }

  await markDailyBatchMorningPushSent(accessToken, projectId, DEFAULT_DATABASE_ID, dateKey);

  console.log(
    `[KavyaSetu Morning Push] Completed! Top verse "${selection.topTrending.id}" (${selection.topTrending.author}) broadcast to ${results.length} FCM targets.`
  );
  return {
    mode: 'morning-push',
    dryRun: false,
    dateKey,
    selection,
    results,
  };
}

/**
 * Main cron entrypoint supporting `nightly-refresh`, `morning-push`, and `full` (default).
 */
export async function runDailyTrendingCron({
  mode = 'full',
  dryRun = false,
  dateKey = getIstDateKey(),
  force = false,
} = {}) {
  const normalizedMode = String(mode || 'full').toLowerCase().trim();
  if (normalizedMode === 'nightly-refresh' || normalizedMode === 'nightly') {
    return runNightlyTrendingRefresh({ dryRun, dateKey });
  }
  if (normalizedMode === 'morning-push' || normalizedMode === 'morning') {
    return runMorningTrendingPush({ dryRun, dateKey, force });
  }

  // Default 'full' mode runs nightly refresh followed immediately by morning push
  const refreshOutcome = await runNightlyTrendingRefresh({ dryRun, dateKey });
  const pushOutcome = await runMorningTrendingPush({ dryRun, dateKey, force });
  return {
    mode: 'full',
    dryRun,
    dateKey,
    selection: refreshOutcome.selection,
    dispatchedCount: pushOutcome.dispatchedCount ?? pushOutcome.results?.length ?? 0,
    results: pushOutcome.results ?? [],
  };
}

// Execute when invoked directly from CLI / GitHub Actions
const isMainModule =
  process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href;

if (isMainModule) {
  const args = process.argv.slice(2);
  const dryRun = args.includes('--dry-run');
  const force = args.includes('--force');
  const dateArg = args.find((a) => a.startsWith('--date='));
  const modeArg = args.find((a) => a.startsWith('--mode='));
  const dateKey = dateArg ? dateArg.split('=')[1] : getIstDateKey();
  const mode = modeArg ? modeArg.split('=')[1] : 'full';

  runDailyTrendingCron({ mode, dryRun, dateKey, force }).catch((err) => {
    console.error('[KavyaSetu Cron] Fatal error:', err.message);
    process.exitCode = 1;
  });
}
