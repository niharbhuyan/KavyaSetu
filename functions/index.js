/**
 * Firebase Cloud Functions (Gen 2) — Two-Phase Daily Trending Shayari Backend
 *
 * Deploy with: `firebase deploy --only functions`
 *
 * Phase 1 — `refreshNightlyTrendingShayari`:
 *   Runs every night at 12:05 AM Asia/Kolkata (IST).
 *   Re-ranks approved shayaris across English, Hindi, and Odia + emotions (Love, Sadness, Motivation),
 *   updates `trending` / `dailyPick` flags on `shayaris/{id}`, and writes today's refreshed batch
 *   to `daily_trending_batches/{YYYY-MM-DD}` and `daily_trending_batches/latest`.
 *
 * Phase 2 — `sendDailyMorningTrendingShayari`:
 *   Runs every morning at 8:00 AM Asia/Kolkata (IST).
 *   Reads the nightly-refreshed top trending shayari from `daily_trending_batches/{YYYY-MM-DD}`
 *   (falling back to a live refresh if missing), broadcasts localized FCM HTTP v1 push notifications
 *   to `daily_trending_en`, `daily_trending_hi`, `daily_trending_or`, and `daily_morning_shayari`
 *   fallback, and marks `morningPushSent: true`.
 */

const { onSchedule } = require('firebase-functions/v2/scheduler');
const { onRequest } = require('firebase-functions/v2/https');
const logger = require('firebase-functions/logger');
const admin = require('firebase-admin');
const { getFirestore, FieldValue } = require('firebase-admin/firestore');

if (!admin.apps.length) {
  admin.initializeApp();
}

const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-kavyaset-7f3cb3d2-ff50-4d3e-8cb8-86951308ad4b';

const DAILY_BATCH_COLLECTION = 'daily_trending_batches';

const FCM_TOPICS = {
  ALL_USERS: 'daily_morning_shayari',
  en: 'daily_trending_en',
  hi: 'daily_trending_hi',
  or: 'daily_trending_or',
};

const TITLES = {
  en: '🌅 Top Trending Shayari Today',
  hi: '🌅 आज का टॉप ट्रेंडिंग शेर',
  or: '🌅 ଆଜିର ଶ୍ରେଷ୍ଠ ଟ୍ରେଣ୍ଡିଂ ଶାୟରୀ',
};

const FALLBACK_SHAYARI = {
  id: 's1',
  author: 'Mirza Ghalib',
  language: 'hindi',
  emotion: 'ishq',
  category: 'love',
  likesCount: 412,
  lines:
    'हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले',
  translationEnglish:
    'A thousand desires, each worth dying for;\nMany of my longings came true, yet still too few.',
  translationHindi:
    'हज़ारों ख़्वाहिशें ऐसी कि हर ख़्वाहिश पे दम निकले\nबहुत निकले मिरे अरमान लेकिन फिर भी कम निकले',
  translationOdia:
    'ହଜାରେ ଇଚ୍ଛା ଏମିତି ଯେ ପ୍ରତି ଇଚ୍ଛାରେ ପ୍ରାଣ ଯାଏ,\nଅନେକ ଆଶା ପୂରଣ ହେଲା, ତଥାପି ମନ ଅତୃପ୍ତ ରହିଲା।',
};

function getIstDateKey(now = new Date()) {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Kolkata',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).format(now);
}

function hashString(input) {
  let hash = 0;
  for (let i = 0; i < input.length; i += 1) {
    hash = (hash * 31 + input.charCodeAt(i)) | 0;
  }
  return Math.abs(hash);
}

/**
 * Phase 1: Nightly refresh of trending shayari rankings & Firestore batch snapshot.
 */
async function refreshNightlyTrendingBatch(dateKey = getIstDateKey()) {
  const db = getFirestore(admin.app(), FIRESTORE_DATABASE_ID);
  const snapshot = await db
    .collection('shayaris')
    .where('moderationStatus', '==', 'APPROVED')
    .limit(60)
    .get();

  const docs = snapshot.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
  const pool = docs.length > 0 ? docs : [FALLBACK_SHAYARI];

  const ranked = pool
    .map((item) => ({
      item,
      score:
        (Number(item.likesCount) || 0) +
        (item.trending ? 250 : 0) +
        (item.dailyPick ? 150 : 0) +
        (item.translationEnglish && item.translationHindi && item.translationOdia ? 120 : 0) +
        (hashString(`${item.id}:${dateKey}`) % 40),
    }))
    .sort((a, b) => b.score - a.score);

  const windowSize = Math.min(5, ranked.length);
  const top = ranked[hashString(dateKey) % windowSize].item;

  const pickTopForLang = (langName, localeCode) => {
    const matches = ranked.filter(
      (entry) => String(entry.item.language || '').toLowerCase() === langName
    );
    if (matches.length === 0) return top;
    const langWin = matches.slice(0, Math.min(3, matches.length));
    return langWin[hashString(`${dateKey}:${localeCode}`) % langWin.length].item;
  };

  const topEn = pickTopForLang('english', 'en');
  const topHi = pickTopForLang('hindi', 'hi');
  const topOr = pickTopForLang('odia', 'or');

  const batch = [];
  const usedIds = new Set();
  for (const priorityItem of [top, topHi, topOr, topEn]) {
    if (priorityItem && !usedIds.has(priorityItem.id) && batch.length < 5) {
      batch.push(priorityItem);
      usedIds.add(priorityItem.id);
    }
  }
  for (const entry of ranked) {
    if (batch.length >= 5) break;
    if (!usedIds.has(entry.item.id)) {
      batch.push(entry.item);
      usedIds.add(entry.item.id);
    }
  }

  const batchIds = batch.map((item) => String(item.id));
  const batchIdSet = new Set(batchIds);

  // Atomically update `trending` and `dailyPick` flags on affected shayaris + persist batch snapshot
  const writeBatch = db.batch();
  let updatedFlagCount = 0;

  for (const docSnap of snapshot.docs) {
    const data = docSnap.data();
    const desiredDailyPick = docSnap.id === top.id;
    const desiredTrending = batchIdSet.has(docSnap.id);
    if (Boolean(data.dailyPick) !== desiredDailyPick || Boolean(data.trending) !== desiredTrending) {
      writeBatch.update(docSnap.ref, {
        trending: desiredTrending,
        dailyPick: desiredDailyPick,
        updatedAt: FieldValue.serverTimestamp(),
      });
      updatedFlagCount += 1;
    }
  }

  const bodyEn = String(top.translationEnglish || top.lines || '').trim();
  const bodyHi = String(top.translationHindi || top.lines || '').trim();
  const bodyOr = String(top.translationOdia || top.lines || '').trim();

  const batchPayload = {
    batchDate: dateKey,
    topTrendingId: String(top.id || `daily_${dateKey}`),
    topTrendingEnglishId: String(topEn.id || top.id || `daily_${dateKey}`),
    topTrendingHindiId: String(topHi.id || top.id || `daily_${dateKey}`),
    topTrendingOdiaId: String(topOr.id || top.id || `daily_${dateKey}`),
    topTrendingAuthor: String(top.author || 'Classical Master'),
    topTrendingLanguage: String(top.language || 'hindi'),
    topTrendingEmotion: String(top.emotion || 'ishq'),
    topTrendingCategory: String(top.category || 'love'),
    topTrendingLines: String(top.lines || bodyEn),
    translationEnglish: bodyEn,
    translationHindi: bodyHi,
    translationOdia: bodyOr,
    likesCount: Number(top.likesCount) || 120,
    batchShayariIds: batchIds,
    morningPushSent: false,
    refreshedAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  };

  writeBatch.set(db.collection(DAILY_BATCH_COLLECTION).doc(dateKey), batchPayload, { merge: true });
  writeBatch.set(db.collection(DAILY_BATCH_COLLECTION).doc('latest'), batchPayload, { merge: true });
  await writeBatch.commit();

  logger.info('Nightly trending shayari refresh completed', {
    dateKey,
    topTrendingId: batchPayload.topTrendingId,
    topTrendingEnglishId: batchPayload.topTrendingEnglishId,
    topTrendingHindiId: batchPayload.topTrendingHindiId,
    topTrendingOdiaId: batchPayload.topTrendingOdiaId,
    batchIds,
    updatedFlagCount,
  });

  return {
    dateKey,
    topTrending: {
      id: batchPayload.topTrendingId,
      author: batchPayload.topTrendingAuthor,
      language: batchPayload.topTrendingLanguage,
      emotion: batchPayload.topTrendingEmotion,
      category: batchPayload.topTrendingCategory,
      lines: batchPayload.topTrendingLines,
      translationEnglish: bodyEn,
      translationHindi: bodyHi,
      translationOdia: bodyOr,
      likesCount: batchPayload.likesCount,
    },
    topByLanguage: { en: topEn, hi: topHi, or: topOr },
    batchShayariIds: batchIds,
    updatedFlagCount,
  };
}

/**
 * Phase 2: Morning FCM push notification featuring each language's fresh #1 Top Trending shayari.
 */
async function broadcastMorningTrendingPush(dateKey = getIstDateKey(), { force = false } = {}) {
  const db = getFirestore(admin.app(), FIRESTORE_DATABASE_ID);
  const dateRef = db.collection(DAILY_BATCH_COLLECTION).doc(dateKey);
  const latestRef = db.collection(DAILY_BATCH_COLLECTION).doc('latest');

  let batchSnap = await dateRef.get();
  let top;
  let topByLanguage;

  if (batchSnap.exists) {
    const data = batchSnap.data();
    if (data.morningPushSent === true && !force) {
      logger.info('Morning push already sent for date; skipping duplicate.', {
        dateKey,
        topTrendingId: data.topTrendingId,
      });
      return { dateKey, skippedAlreadySent: true, shayariId: data.topTrendingId, messageIds: [] };
    }
    top = {
      id: data.topTrendingId,
      author: data.topTrendingAuthor,
      language: data.topTrendingLanguage,
      emotion: data.topTrendingEmotion,
      category: data.topTrendingCategory,
      lines: data.topTrendingLines,
      translationEnglish: data.translationEnglish,
      translationHindi: data.translationHindi,
      translationOdia: data.translationOdia,
      likesCount: data.likesCount,
    };

    const loadOrFallback = async (docId) => {
      if (!docId || docId === top.id) return top;
      const snap = await db.collection('shayaris').doc(String(docId)).get();
      return snap.exists ? { id: snap.id, ...snap.data() } : top;
    };
    const [enDoc, hiDoc, orDoc] = await Promise.all([
      loadOrFallback(data.topTrendingEnglishId),
      loadOrFallback(data.topTrendingHindiId),
      loadOrFallback(data.topTrendingOdiaId),
    ]);
    topByLanguage = { en: enDoc, hi: hiDoc, or: orDoc };
  } else {
    const refreshed = await refreshNightlyTrendingBatch(dateKey);
    top = refreshed.topTrending;
    topByLanguage = refreshed.topByLanguage;
  }

  const resolveBody = (verse, localeCode) => {
    const fallback = String(verse.lines || '').trim();
    if (localeCode === 'hi') return String(verse.translationHindi || '').trim() || fallback;
    if (localeCode === 'or') return String(verse.translationOdia || '').trim() || fallback;
    return String(verse.translationEnglish || '').trim() || fallback;
  };

  const buildData = (verse, code, title, body) => {
    const shayariId = String(verse.id || `daily_${dateKey}`);
    const author = String(verse.author || 'Classical Master');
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
      target_locale: code,
      title_en: TITLES.en,
      title_hi: TITLES.hi,
      title_or: TITLES.or,
      translation_en: resolveBody(verse, 'en'),
      translation_hi: resolveBody(verse, 'hi'),
      translation_or: resolveBody(verse, 'or'),
      deep_link: `shayari://detail?id=${encodeURIComponent(shayariId)}`,
    };
  };

  const messaging = admin.messaging();
  const targets = [
    { topic: FCM_TOPICS.en, title: TITLES.en, code: 'en', verse: topByLanguage.en || top },
    { topic: FCM_TOPICS.hi, title: TITLES.hi, code: 'hi', verse: topByLanguage.hi || top },
    { topic: FCM_TOPICS.or, title: TITLES.or, code: 'or', verse: topByLanguage.or || top },
  ];

  const messageIds = [];
  for (const t of targets) {
    const body = resolveBody(t.verse, t.code);
    const author = String(t.verse.author || 'Classical Master');
    const id = await messaging.send({
      topic: t.topic,
      notification: { title: t.title, body: `${body}\n— ${author}` },
      data: buildData(t.verse, t.code, t.title, body),
      android: {
        priority: 'high',
        collapseKey: `daily_trending_${dateKey}_${t.code}`,
        notification: { channelId: 'shayari_daily_channel' },
      },
    });
    messageIds.push({ topic: t.topic, shayariId: t.verse.id, id });
  }

  const fallbackCondition =
    `'${FCM_TOPICS.ALL_USERS}' in topics && !('${FCM_TOPICS.en}' in topics || '${FCM_TOPICS.hi}' in topics || '${FCM_TOPICS.or}' in topics)`;
  const fallbackBodyEn = resolveBody(top, 'en');
  const fallbackAuthor = String(top.author || 'Classical Master');

  const fallbackId = await messaging.send({
    condition: fallbackCondition,
    notification: { title: TITLES.en, body: `${fallbackBodyEn}\n— ${fallbackAuthor}` },
    data: buildData(top, 'all', TITLES.en, fallbackBodyEn),
    android: {
      priority: 'high',
      collapseKey: `daily_trending_${dateKey}_all`,
      notification: { channelId: 'shayari_daily_channel' },
    },
  });
  messageIds.push({ topic: `${FCM_TOPICS.ALL_USERS}_fallback`, shayariId: top.id, id: fallbackId });

  const statusUpdate = {
    morningPushSent: true,
    morningPushSentAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  };
  await Promise.all([
    dateRef.set(statusUpdate, { merge: true }),
    latestRef.set(statusUpdate, { merge: true }),
  ]);

  logger.info('Daily Morning Trending Shayari per-language broadcast sent', {
    dateKey,
    shayariId: top.id,
    author: fallbackAuthor,
    messageIds,
  });

  return { dateKey, shayariId: top.id, author: fallbackAuthor, messageIds };
}

// Scheduled Phase 1: Nightly Trending Refresh at 12:05 AM IST every night
exports.refreshNightlyTrendingShayari = onSchedule(
  {
    schedule: '5 0 * * *',
    timeZone: 'Asia/Kolkata',
    region: 'asia-south1',
    retryCount: 2,
  },
  async () => {
    await refreshNightlyTrendingBatch();
  }
);

// Scheduled Phase 2: Morning Push Notification at 8:00 AM IST every morning
exports.sendDailyMorningTrendingShayari = onSchedule(
  {
    schedule: '0 8 * * *',
    timeZone: 'Asia/Kolkata',
    region: 'asia-south1',
    retryCount: 2,
  },
  async () => {
    await broadcastMorningTrendingPush();
  }
);

// Authenticated Manual HTTP Trigger supporting ?mode=nightly-refresh|morning-push|full
exports.triggerDailyMorningTrendingHttp = onRequest(
  { region: 'asia-south1' },
  async (req, res) => {
    const expectedSecret = process.env.CRON_TRIGGER_SECRET || '';
    const authHeader = req.get('Authorization') || '';
    if (!expectedSecret || authHeader !== `Bearer ${expectedSecret}`) {
      res.status(401).json({ error: 'Unauthorized' });
      return;
    }
    const mode = String(req.query.mode || 'full').toLowerCase();
    const force = req.query.force === 'true';
    try {
      if (mode === 'nightly-refresh' || mode === 'nightly') {
        const result = await refreshNightlyTrendingBatch();
        res.status(200).json({ ok: true, mode: 'nightly-refresh', ...result });
        return;
      }
      if (mode === 'morning-push' || mode === 'morning') {
        const result = await broadcastMorningTrendingPush(getIstDateKey(), { force });
        res.status(200).json({ ok: true, mode: 'morning-push', ...result });
        return;
      }
      const refresh = await refreshNightlyTrendingBatch();
      const push = await broadcastMorningTrendingPush(refresh.dateKey, { force });
      res.status(200).json({ ok: true, mode: 'full', refresh, push });
    } catch (err) {
      logger.error('Failed manual daily trending trigger', err);
      res.status(500).json({ error: err.message });
    }
  }
);
