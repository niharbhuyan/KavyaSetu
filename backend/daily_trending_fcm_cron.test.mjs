import test from 'node:test';
import assert from 'node:assert/strict';
import {
  CURATED_TRILINGUAL_FALLBACK_POOL,
  FCM_TOPICS,
  buildMorningFcmMessages,
  parseFirestoreShayariDoc,
  resolveLocalizedVerseBody,
  runDailyTrendingCron,
  selectDailyTrendingBatch,
} from './daily_trending_fcm_cron.mjs';

test('selectDailyTrendingBatch ranks trending trilingual shayaris and rotates deterministically by date', () => {
  const resultA = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, '2026-12-11');
  const resultASameDay = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, '2026-12-11');
  assert.equal(resultA.topTrending.id, resultASameDay.topTrending.id);
  assert.ok(resultA.batch.length >= 3);
  assert.equal(resultA.batch[0].id, resultA.topTrending.id);
});

test('resolveLocalizedVerseBody returns English, Hindi Devanagari, and Odia scripts', () => {
  const sample = CURATED_TRILINGUAL_FALLBACK_POOL[0];
  assert.ok(resolveLocalizedVerseBody(sample, 'en').includes('thousand desires'));
  assert.ok(resolveLocalizedVerseBody(sample, 'hi').includes('हज़ारों'));
  assert.ok(resolveLocalizedVerseBody(sample, 'or').includes('ହଜାରେ'));
});

test('buildMorningFcmMessages targets en/hi/or topics plus all-users fallback without duplicates', () => {
  const sample = CURATED_TRILINGUAL_FALLBACK_POOL[0];
  const messages = buildMorningFcmMessages(sample, '2026-12-11');
  assert.equal(messages.length, 4);

  const topics = messages.map((m) => m.payload.message.topic).filter(Boolean);
  assert.deepEqual(topics, [FCM_TOPICS.en, FCM_TOPICS.hi, FCM_TOPICS.or]);

  const fallback = messages.find((m) => m.payload.message.condition);
  assert.ok(fallback);
  assert.ok(fallback.payload.message.condition.includes(`'${FCM_TOPICS.ALL_USERS}' in topics`));
  assert.ok(fallback.payload.message.condition.includes(`!('${FCM_TOPICS.en}' in topics`));

  const hiMsg = messages.find((m) => m.payload.message.topic === FCM_TOPICS.hi);
  assert.ok(hiMsg.payload.message.notification.title.includes('आज का टॉप ट्रेंडिंग शेर'));
  assert.equal(hiMsg.payload.message.data.batch_date, '2026-12-11');
  assert.equal(hiMsg.payload.message.data.deep_link, 'shayari://detail?id=s1');

  const orMsg = messages.find((m) => m.payload.message.topic === FCM_TOPICS.or);
  assert.ok(orMsg.payload.message.notification.title.includes('ଆଜିର ଶ୍ରେଷ୍ଠ ଟ୍ରେଣ୍ଡିଂ ଶାୟରୀ'));
});

test('parseFirestoreShayariDoc decodes Firestore REST document fields cleanly', () => {
  const parsed = parseFirestoreShayariDoc({
    name: 'projects/kavya-setu/databases/db/documents/shayaris/verse_42',
    fields: {
      lines: { stringValue: 'तन्हाई में भी तेरी याद साथ है' },
      author: { stringValue: 'Jaun Elia' },
      language: { stringValue: 'hindi' },
      likesCount: { integerValue: '512' },
      trending: { booleanValue: true },
      translationEnglish: { stringValue: 'Even in solitude your memory stays' },
      translationHindi: { stringValue: 'तन्हाई में भी तेरी याद साथ है' },
      translationOdia: { stringValue: 'ଏକାକୀତାରେ ବି ତୁମ ସ୍ମୃତି ସାଥିରେ ଅଛି' },
    },
  });
  assert.equal(parsed.id, 'verse_42');
  assert.equal(parsed.likesCount, 512);
  assert.equal(parsed.trending, true);
  assert.equal(parsed.author, 'Jaun Elia');
});

test('runDailyTrendingCron executes cleanly in dry-run mode', async () => {
  const result = await runDailyTrendingCron({ dryRun: true, dateKey: '2026-12-11' });
  assert.equal(result.dryRun, true);
  assert.equal(result.dispatchedCount, 4);
  assert.ok(result.selection.topTrending.id);
});
