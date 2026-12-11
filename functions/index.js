/**
 * Firebase Cloud Functions (Gen 2) — Daily Morning Trending Shayari Scheduler & FCM Broadcaster
 *
 * Deploy with: `firebase deploy --only functions`
 * Schedule: Runs every morning at 8:00 AM Asia/Kolkata (IST).
 * Queries Firestore (`ai-studio-android-kavyaset-7f3cb3d2-ff50-4d3e-8cb8-86951308ad4b`) for
 * approved trending shayaris, selects today's #1 Top Trending verse, and broadcasts localized
 * FCM pushes to all users across English (`daily_trending_en`), Hindi (`daily_trending_hi`),
 * Odia (`daily_trending_or`), and the global fallback topic (`daily_morning_shayari`).
 */

const { onSchedule } = require('firebase-functions/v2/scheduler');
const { onRequest } = require('firebase-functions/v2/https');
const logger = require('firebase-functions/logger');
const admin = require('firebase-admin');
const { getFirestore } = require('firebase-admin/firestore');

if (!admin.apps.length) {
  admin.initializeApp();
}

const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-kavyaset-7f3cb3d2-ff50-4d3e-8cb8-86951308ad4b';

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

function hashDate(dateKey) {
  let hash = 0;
  for (let i = 0; i < dateKey.length; i += 1) {
    hash = (hash * 31 + dateKey.charCodeAt(i)) | 0;
  }
  return Math.abs(hash);
}

async function fetchAndBroadcastMorningTrending(dateKey = getIstDateKey()) {
  const db = getFirestore(admin.app(), FIRESTORE_DATABASE_ID);
  const snapshot = await db
    .collection('shayaris')
    .where('moderationStatus', '==', 'APPROVED')
    .limit(50)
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
        (item.translationEnglish && item.translationHindi && item.translationOdia ? 120 : 0),
    }))
    .sort((a, b) => b.score - a.score);

  const windowSize = Math.min(5, ranked.length);
  const top = ranked[hashDate(dateKey) % windowSize].item;

  const shayariId = String(top.id || `daily_${dateKey}`);
  const author = String(top.author || 'Classical Master');
  const bodyEn = String(top.translationEnglish || top.lines || '').trim();
  const bodyHi = String(top.translationHindi || top.lines || '').trim();
  const bodyOr = String(top.translationOdia || top.lines || '').trim();

  const sharedData = {
    type: 'daily_trending',
    batch_date: dateKey,
    shayari_id: shayariId,
    author,
    language: String(top.language || 'hindi'),
    category: String(top.category || 'love'),
    emotion: String(top.emotion || 'ishq'),
    likes: String(Number(top.likesCount) || 120),
    lines: String(top.lines || bodyEn),
    title_en: TITLES.en,
    title_hi: TITLES.hi,
    title_or: TITLES.or,
    translation_en: bodyEn,
    translation_hi: bodyHi,
    translation_or: bodyOr,
    deep_link: `shayari://detail?id=${encodeURIComponent(shayariId)}`,
  };

  const messaging = admin.messaging();
  const targets = [
    { topic: FCM_TOPICS.en, title: TITLES.en, body: bodyEn, code: 'en' },
    { topic: FCM_TOPICS.hi, title: TITLES.hi, body: bodyHi, code: 'hi' },
    { topic: FCM_TOPICS.or, title: TITLES.or, body: bodyOr, code: 'or' },
  ];

  const messageIds = [];
  for (const t of targets) {
    const id = await messaging.send({
      topic: t.topic,
      notification: { title: t.title, body: `${t.body}\n— ${author}` },
      data: { ...sharedData, title: t.title, body: t.body, target_locale: t.code },
      android: {
        priority: 'high',
        collapseKey: `daily_trending_${dateKey}_${t.code}`,
        notification: { channelId: 'shayari_daily_channel' },
      },
    });
    messageIds.push({ topic: t.topic, id });
  }

  const fallbackCondition =
    `'${FCM_TOPICS.ALL_USERS}' in topics && !('${FCM_TOPICS.en}' in topics || '${FCM_TOPICS.hi}' in topics || '${FCM_TOPICS.or}' in topics)`;

  const fallbackId = await messaging.send({
    condition: fallbackCondition,
    notification: { title: TITLES.en, body: `${bodyEn}\n— ${author}` },
    data: { ...sharedData, title: TITLES.en, body: bodyEn, target_locale: 'all' },
    android: {
      priority: 'high',
      collapseKey: `daily_trending_${dateKey}_all`,
      notification: { channelId: 'shayari_daily_channel' },
    },
  });
  messageIds.push({ topic: `${FCM_TOPICS.ALL_USERS}_fallback`, id: fallbackId });

  logger.info('Daily Morning Trending Shayari broadcast sent', {
    dateKey,
    shayariId,
    author,
    messageIds,
  });

  return { dateKey, shayariId, author, messageIds };
}

exports.sendDailyMorningTrendingShayari = onSchedule(
  {
    schedule: '0 8 * * *',
    timeZone: 'Asia/Kolkata',
    region: 'asia-south1',
    retryCount: 2,
  },
  async () => {
    await fetchAndBroadcastMorningTrending();
  }
);

exports.triggerDailyMorningTrendingHttp = onRequest(
  { region: 'asia-south1' },
  async (req, res) => {
    const expectedSecret = process.env.CRON_TRIGGER_SECRET || '';
    const authHeader = req.get('Authorization') || '';
    if (!expectedSecret || authHeader !== `Bearer ${expectedSecret}`) {
      res.status(401).json({ error: 'Unauthorized' });
      return;
    }
    try {
      const result = await fetchAndBroadcastMorningTrending();
      res.status(200).json({ ok: true, ...result });
    } catch (err) {
      logger.error('Failed manual daily trending broadcast', err);
      res.status(500).json({ error: err.message });
    }
  }
);
