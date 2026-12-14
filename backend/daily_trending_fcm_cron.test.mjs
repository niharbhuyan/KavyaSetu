import test from 'node:test';
import assert from 'node:assert/strict';
import {
  CURATED_TRILINGUAL_FALLBACK_POOL,
  FCM_TOPICS,
  buildFirestoreBatchDocument,
  buildMorningFcmMessages,
  parseFirestoreDailyBatchDoc,
  parseFirestoreShayariDoc,
  resolveLocalizedVerseBody,
  runDailyTrendingCron,
  runMorningTrendingPush,
  runNightlyTrendingRefresh,
  selectDailyTrendingBatch,
} from './daily_trending_fcm_cron.mjs';

test('selectDailyTrendingBatch ranks trending trilingual shayaris across languages and rotates deterministically by date', () => {
  const resultA = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, '2026-12-11');
  const resultASameDay = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, '2026-12-11');
  assert.equal(resultA.topTrending.id, resultASameDay.topTrending.id);
  assert.equal(resultA.batch.length, 5);
  assert.equal(resultA.batch[0].id, resultA.topTrending.id);

  // Dedicated fresh #1 trending pick for each supported language (English, Hindi, Odia)
  assert.equal(resultA.topByLanguage.en.language, 'english');
  assert.equal(resultA.topByLanguage.hi.language, 'hindi');
  assert.equal(resultA.topByLanguage.or.language, 'odia');
  const batchIds = new Set(resultA.batch.map((item) => item.id));
  assert.ok(batchIds.has(resultA.topByLanguage.en.id));
  assert.ok(batchIds.has(resultA.topByLanguage.hi.id));
  assert.ok(batchIds.has(resultA.topByLanguage.or.id));

  // Batch contains English, Hindi, and Odia coverage
  const languages = new Set(resultA.batch.map((item) => item.language));
  assert.ok(languages.has('english'));
  assert.ok(languages.has('hindi'));
  assert.ok(languages.has('odia'));
});

test('resolveLocalizedVerseBody returns English, Hindi Devanagari, and Odia scripts', () => {
  const sample = CURATED_TRILINGUAL_FALLBACK_POOL[0];
  assert.ok(resolveLocalizedVerseBody(sample, 'en').includes('thousand desires'));
  assert.ok(resolveLocalizedVerseBody(sample, 'hi').includes('हज़ारों'));
  assert.ok(resolveLocalizedVerseBody(sample, 'or').includes('ହଜାରେ'));
});

test('buildFirestoreBatchDocument and parseFirestoreDailyBatchDoc round-trip nightly batch cleanly', () => {
  const selection = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, '2026-12-12');
  const docPayload = buildFirestoreBatchDocument(selection, {
    morningPushSent: false,
    nowIso: '2026-12-11T18:35:00.000Z',
  });
  const parsed = parseFirestoreDailyBatchDoc({
    name: 'projects/kavya-setu/databases/db/documents/daily_trending_batches/2026-12-12',
    fields: docPayload.fields,
  });
  assert.equal(parsed.batchDate, '2026-12-12');
  assert.equal(parsed.topTrendingId, selection.topTrending.id);
  assert.equal(parsed.topTrendingEnglishId, selection.topByLanguage.en.id);
  assert.equal(parsed.topTrendingHindiId, selection.topByLanguage.hi.id);
  assert.equal(parsed.topTrendingOdiaId, selection.topByLanguage.or.id);
  assert.equal(parsed.morningPushSent, false);
  assert.equal(parsed.batchShayariIds.length, 5);
  assert.equal(parsed.topTrending.author, selection.topTrending.author);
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
  assert.equal(hiMsg.payload.message.android.notification.channel_id, 'shayari_daily_channel');

  const orMsg = messages.find((m) => m.payload.message.topic === FCM_TOPICS.or);
  assert.ok(orMsg.payload.message.notification.title.includes('ଆଜିର ଶ୍ରେଷ୍ଠ ଟ୍ରେଣ୍ଡିଂ ଶାୟରୀ'));
});

test('buildMorningFcmMessages dispatches each language native #1 trending verse when given a full selection', () => {
  const selection = selectDailyTrendingBatch(CURATED_TRILINGUAL_FALLBACK_POOL, '2026-12-12');
  const messages = buildMorningFcmMessages(selection, '2026-12-12');
  assert.equal(messages.length, 4);

  const enMsg = messages.find((m) => m.payload.message.topic === FCM_TOPICS.en);
  const hiMsg = messages.find((m) => m.payload.message.topic === FCM_TOPICS.hi);
  const orMsg = messages.find((m) => m.payload.message.topic === FCM_TOPICS.or);

  assert.equal(enMsg.payload.message.data.shayari_id, selection.topByLanguage.en.id);
  assert.equal(hiMsg.payload.message.data.shayari_id, selection.topByLanguage.hi.id);
  assert.equal(orMsg.payload.message.data.shayari_id, selection.topByLanguage.or.id);
  assert.equal(enMsg.payload.message.data.deep_link, `shayari://detail?id=${selection.topByLanguage.en.id}`);
  assert.equal(hiMsg.payload.message.data.deep_link, `shayari://detail?id=${selection.topByLanguage.hi.id}`);
  assert.equal(orMsg.payload.message.data.deep_link, `shayari://detail?id=${selection.topByLanguage.or.id}`);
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

test('two-phase nightly refresh and morning push execute cleanly in dry-run mode', async () => {
  const nightly = await runNightlyTrendingRefresh({ dryRun: true, dateKey: '2026-12-12' });
  assert.equal(nightly.mode, 'nightly-refresh');
  assert.equal(nightly.dryRun, true);
  assert.equal(nightly.selection.batch.length, 5);
  assert.equal(nightly.firestoreBatchDoc.fields.morningPushSent.booleanValue, false);
  assert.equal(
    nightly.firestoreBatchDoc.fields.topTrendingEnglishId.stringValue,
    nightly.selection.topByLanguage.en.id
  );
  assert.equal(
    nightly.firestoreBatchDoc.fields.topTrendingHindiId.stringValue,
    nightly.selection.topByLanguage.hi.id
  );
  assert.equal(
    nightly.firestoreBatchDoc.fields.topTrendingOdiaId.stringValue,
    nightly.selection.topByLanguage.or.id
  );

  const morning = await runMorningTrendingPush({ dryRun: true, dateKey: '2026-12-12' });
  assert.equal(morning.mode, 'morning-push');
  assert.equal(morning.dryRun, true);
  assert.equal(morning.dispatchedCount, 4);
  assert.equal(morning.selection.topTrending.id, nightly.selection.topTrending.id);

  const full = await runDailyTrendingCron({ mode: 'full', dryRun: true, dateKey: '2026-12-12' });
  assert.equal(full.mode, 'full');
  assert.equal(full.dryRun, true);
  assert.equal(full.dispatchedCount, 4);
});
