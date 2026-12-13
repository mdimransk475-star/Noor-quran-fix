import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require(fs.existsSync('./node_modules/@firebase/rules-unit-testing')
  ? '@firebase/rules-unit-testing'
  : '/usr/local/lib/node_modules/@firebase/rules-unit-testing');

const PROJECT_ID = 'gen-lang-client-0670910286';
const DATABASE_ID = 'ai-studio-android-noorqura-a0c5e926-cbe6-423a-ad93-9e78d914ee6e';

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync('firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test.after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test('Unauthenticated access is denied across collections', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(unauthDb.collection('surahs').get());
  await assertFails(unauthDb.collection('reciters').get());
  await assertFails(unauthDb.collection('users').doc('u1').get());
  await assertFails(unauthDb.collection('quran_audio').get());
});

test('Signed-in ordinary user can read catalog and manage own profile, but cannot self-promote or write catalog', async () => {
  const userDb = testEnv.authenticatedContext('user_1', {
    email: 'reader@example.com',
    email_verified: true,
  }).firestore(DATABASE_ID);

  // Can read catalog
  await assertSucceeds(userDb.collection('surahs').get());
  await assertSucceeds(userDb.collection('reciters').get());

  // Can create own user doc with role=user, status=active
  await assertSucceeds(
    userDb.collection('users').doc('user_1').set({
      uid: 'user_1',
      email: 'reader@example.com',
      displayName: 'Reader One',
      role: 'user',
      status: 'active',
    })
  );

  // Cannot self-promote to admin on create
  await assertFails(
    userDb.collection('users').doc('user_2').set({
      uid: 'user_2',
      email: 'attacker@example.com',
      displayName: 'Attacker',
      role: 'admin',
      status: 'active',
    })
  );

  // Cannot elevate own role on update
  await assertFails(
    userDb.collection('users').doc('user_1').update({
      role: 'admin',
    })
  );

  // Cannot write to admins, surahs, reciters, quran_audio
  await assertFails(
    userDb.collection('admins').doc('user_1').set({
      uid: 'user_1',
      email: 'reader@example.com',
      grantedBy: 'self',
    })
  );
  await assertFails(
    userDb.collection('reciters').doc('r1').set({
      id: 'r1',
      nameEn: 'Fake',
      nameBn: 'Fake',
      photoUrl: '',
      streamBaseUrl: '',
    })
  );
});

test('Email spoofing without email_verified=true does NOT grant admin privileges', async () => {
  const spoofedDb = testEnv.authenticatedContext('spoof_uid', {
    email: 'jeetrock475@gmail.com',
    email_verified: false,
  }).firestore(DATABASE_ID);

  await assertFails(
    spoofedDb.collection('reciters').doc('r_spoof').set({
      id: 'r_spoof',
      nameEn: 'Spoofed',
      nameBn: 'Spoofed',
      photoUrl: '',
      streamBaseUrl: '',
    })
  );
});

test('Verified bootstrapped admin can manage surahs, reciters, audio, images, settings, and users', async () => {
  const adminDb = testEnv.authenticatedContext('admin_uid', {
    email: 'jeetrock475@gmail.com',
    email_verified: true,
  }).firestore(DATABASE_ID);

  const longStoragePhotoUrl =
    'https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0670910286.firebasestorage.app/o/reciter_photos%2Falafasy_1700000000.jpg?alt=media&token=' +
    'a'.repeat(120);

  await assertSucceeds(
    adminDb.collection('surahs').doc('1').set({
      number: 1,
      arabicName: 'الفاتحة',
      bengaliName: 'আল ফাতিহা',
      englishName: 'Al-Fatihah',
      ayahCount: 7,
      revelationType: 'MAKKAH',
      backgroundImageUrl: longStoragePhotoUrl,
    })
  );

  await assertSucceeds(
    adminDb.collection('reciters').doc('alafasy').set({
      id: 'alafasy',
      nameEn: 'Mishary Rashid Alafasy',
      nameBn: 'মিশারি রাশিদ আল-আফাসি',
      photoUrl: longStoragePhotoUrl,
      streamBaseUrl: 'https://server8.mp3quran.net/afs/',
    })
  );

  await assertSucceeds(
    adminDb.collection('quran_audio').doc('aud_1').set({
      id: 'aud_1',
      title: 'Surah Al-Fatihah',
      surahNumber: 1,
      surahName: 'Al-Fatihah',
      reciterId: 'alafasy',
      reciterName: 'Mishary Rashid Alafasy',
      audioType: 'Complete Surah',
      audioUrl: 'https://example.com/001.mp3',
    })
  );

  // Rejects insecure http:// or non-HTTPS audio URLs
  await assertFails(
    adminDb.collection('quran_audio').doc('aud_bad_http').set({
      id: 'aud_bad_http',
      title: 'Insecure Link',
      surahNumber: 1,
      surahName: 'Al-Fatihah',
      reciterId: 'alafasy',
      reciterName: 'Mishary Rashid Alafasy',
      audioType: 'Complete Surah',
      audioUrl: 'http://example.com/001.mp3',
    })
  );

  await assertFails(
    adminDb.collection('background_audio').doc('bg_bad_http').set({
      id: 'bg_bad_http',
      title: 'Bad Bg',
      category: 'Nature',
      audioUrl: '/001.mp3',
      isActive: true,
    })
  );

  await assertSucceeds(
    adminDb.collection('background_audio').doc('bg_1').set({
      id: 'bg_1',
      title: 'Dawn Ambience',
      category: 'Nature',
      audioUrl: 'https://example.com/dawn.mp3',
      isActive: true,
    })
  );

  await assertSucceeds(
    adminDb.collection('background_images').doc('img_1').set({
      id: 'img_1',
      title: 'Emerald Dome',
      imageUrl: 'https://example.com/dome.jpg',
      assignedSurahNumber: 1,
    })
  );

  // Admin can delete built-in or custom reciters / write isDeleted tombstone
  await assertSucceeds(
    adminDb.collection('reciters').doc('alafasy').set({
      id: 'alafasy',
      nameEn: 'Mishary Rashid Alafasy',
      nameBn: 'মিশারি রাশিদ আল-আফাসি',
      photoUrl: longStoragePhotoUrl,
      streamBaseUrl: 'https://server8.mp3quran.net/afs/',
      isDeleted: true,
    })
  );
  await assertSucceeds(adminDb.collection('reciters').doc('alafasy').delete());
});

test('Broadcast stories allow authenticated reads and strict admin-only writes with valid media types', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  const userDb = testEnv.authenticatedContext('reader_9', {
    email: 'reader9@example.com',
    email_verified: true,
  }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', {
    email: 'jeetrock475@gmail.com',
    email_verified: true,
  }).firestore(DATABASE_ID);

  // Unauthenticated read fails
  await assertFails(unauthDb.collection('broadcast_stories').get());

  // Ordinary user can read, cannot publish or delete
  await assertSucceeds(userDb.collection('broadcast_stories').get());
  await assertFails(
    userDb.collection('broadcast_stories').doc('s_user').set({
      id: 's_user',
      title: 'Unauthorized',
      caption: 'Nope',
      mediaType: 'TEXT',
      mediaUrl: '',
      expiresAtMs: Date.now() + 86400000,
      isActive: true,
    })
  );

  // Admin can publish valid TEXT and VIDEO broadcast stories
  await assertSucceeds(
    adminDb.collection('broadcast_stories').doc('s_text').set({
      id: 's_text',
      title: 'Jumuah Reminder',
      caption: 'Read Surah Al-Kahf today',
      mediaType: 'TEXT',
      mediaUrl: '',
      accentHex: '#1E6F5C',
      expiresAtMs: Date.now() + 86400000,
      isActive: true,
    })
  );
  await assertSucceeds(
    adminDb.collection('broadcast_stories').doc('s_vid').set({
      id: 's_vid',
      title: 'Peaceful Rain Reel',
      caption: 'Reflect upon the creation',
      mediaType: 'VIDEO',
      mediaUrl: 'https://cdn.example.com/rain.mp4',
      expiresAtMs: Date.now() + 86400000,
      isActive: true,
    })
  );

  // Non-HTTPS video URL is rejected
  await assertFails(
    adminDb.collection('broadcast_stories').doc('s_bad_vid').set({
      id: 's_bad_vid',
      title: 'Bad Video',
      caption: 'http is blocked',
      mediaType: 'VIDEO',
      mediaUrl: 'http://cdn.example.com/rain.mp4',
      expiresAtMs: Date.now() + 86400000,
      isActive: true,
    })
  );

  // Admin can delete story; ordinary user cannot
  await assertFails(userDb.collection('broadcast_stories').doc('s_text').delete());
  await assertSucceeds(adminDb.collection('broadcast_stories').doc('s_text').delete());

  // Admin can publish Permanent AUDIO Islamic story & archive/unarchive it
  await assertSucceeds(
    adminDb.collection('broadcast_stories').doc('s_audio_perm').set({
      id: 's_audio_perm',
      title: 'Friday Khutbah Audio',
      caption: 'Listen & reflect',
      mediaType: 'AUDIO',
      mediaUrl: 'https://cdn.example.com/khutbah.mp3',
      category: 'AudioReminder',
      status: 'published',
      expiresAtMs: 0,
      isActive: true,
    })
  );
  await assertSucceeds(
    adminDb.collection('broadcast_stories').doc('s_audio_perm').update({
      status: 'archived',
    })
  );
  // Non-HTTPS AUDIO story URL is rejected
  await assertFails(
    adminDb.collection('broadcast_stories').doc('s_bad_audio').set({
      id: 's_bad_audio',
      title: 'Bad Audio',
      caption: '',
      mediaType: 'AUDIO',
      mediaUrl: 'http://cdn.example.com/khutbah.mp3',
      expiresAtMs: 0,
      isActive: true,
    })
  );
});

test('V6 background_videos, public_info_items, and user listening_stats enforce strict ownership and admin-only writes', async () => {
  const userDb = testEnv.authenticatedContext('user_v6', {
    email: 'reader_v6@example.com',
    email_verified: true,
  }).firestore(DATABASE_ID);
  const otherDb = testEnv.authenticatedContext('other_v6', {
    email: 'other@example.com',
    email_verified: true,
  }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', {
    email: 'jeetrock475@gmail.com',
    email_verified: true,
  }).firestore(DATABASE_ID);

  // Ordinary users can read background_videos & public_info_items, never write/delete
  await assertSucceeds(userDb.collection('background_videos').get());
  await assertSucceeds(userDb.collection('public_info_items').get());
  await assertFails(
    userDb.collection('background_videos').doc('vid_u').set({
      id: 'vid_u',
      title: 'User Hack Video',
      category: 'Nature',
      videoUrl: 'https://cdn.example.com/v.mp4',
      isActive: true,
    })
  );
  await assertFails(
    userDb.collection('public_info_items').doc('info_u').set({
      id: 'info_u',
      title: 'User Promo',
      itemType: 'LINK',
      actionUrl: 'https://example.com',
      sortOrder: 1,
      isActive: true,
    })
  );

  // Admin can CRUD background_videos and public_info_items with valid HTTPS URLs
  await assertSucceeds(
    adminDb.collection('background_videos').doc('vid_1').set({
      id: 'vid_1',
      title: 'Peaceful Rain Loop',
      category: 'Rain',
      videoUrl: 'https://cdn.example.com/rain.mp4',
      thumbnailUrl: 'https://cdn.example.com/rain.jpg',
      suggestedAmbienceId: 'gentle_rain',
      isActive: true,
      sortOrder: 10,
    })
  );
  await assertFails(
    adminDb.collection('background_videos').doc('vid_http').set({
      id: 'vid_http',
      title: 'Bad Scheme',
      category: 'Rain',
      videoUrl: 'http://cdn.example.com/rain.mp4',
      isActive: true,
    })
  );

  await assertSucceeds(
    adminDb.collection('public_info_items').doc('info_1').set({
      id: 'info_1',
      title: 'Free Ramadan Challenge',
      itemType: 'CHALLENGE',
      actionUrl: 'https://noorquran.app/challenge',
      contactValue: '@noorquran',
      sortOrder: 1,
      isActive: true,
    })
  );
  await assertFails(
    adminDb.collection('public_info_items').doc('info_bad_url').set({
      id: 'info_bad_url',
      title: 'Bad URL',
      itemType: 'LINK',
      actionUrl: 'http://insecure.example.com',
      sortOrder: 2,
      isActive: true,
    })
  );

  // User listening_stats: owner read/write allowed, other user denied
  await assertSucceeds(
    userDb.collection('users').doc('user_v6').collection('listening_stats').doc('summary').set({
      longestSessionSeconds: 420,
      lastAudioQariId: 'minshawi',
      lastAudioSurahNumber: 36,
      lastAudioPositionMs: 18000,
    })
  );
  await assertSucceeds(
    userDb.collection('users').doc('user_v6').collection('listening_stats').doc('summary').get()
  );
  await assertFails(
    otherDb.collection('users').doc('user_v6').collection('listening_stats').doc('summary').get()
  );
  await assertFails(
    otherDb.collection('users').doc('user_v6').collection('listening_stats').doc('summary').set({
      longestSessionSeconds: 99999,
    })
  );
});

test('V7 story_series, story_episodes, user story_progress, and video sound fields enforce strict security rules', async () => {
  const userDb = testEnv.authenticatedContext('user_v7', {
    email: 'reader_v7@example.com',
    email_verified: true,
  }).firestore(DATABASE_ID);
  const otherDb = testEnv.authenticatedContext('other_v7', {
    email: 'other_v7@example.com',
    email_verified: true,
  }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', {
    email: 'jeetrock475@gmail.com',
    email_verified: true,
  }).firestore(DATABASE_ID);

  // Ordinary user can read series/episodes, cannot create/update/delete
  await assertSucceeds(userDb.collection('story_series').get());
  await assertSucceeds(userDb.collection('story_episodes').get());
  await assertFails(
    userDb.collection('story_series').doc('ser_hack').set({
      id: 'ser_hack',
      title: 'Hack Series',
      status: 'published',
      isActive: true,
    })
  );
  await assertFails(
    userDb.collection('story_episodes').doc('ep_hack').set({
      id: 'ep_hack',
      seriesId: 'ser_1',
      title: 'Hack Episode',
      audioUrl: 'https://cdn.example.com/ep.m4a',
      episodeNumber: 1,
      durationSec: 120,
      status: 'published',
      isActive: true,
    })
  );

  // Admin can create valid series and episodes
  await assertSucceeds(
    adminDb.collection('story_series').doc('ser_1').set({
      id: 'ser_1',
      title: 'Seerah Reflections',
      titleBn: 'সীরাহ আলোচনা',
      description: 'Deep reflections on Prophetic history.',
      category: 'Seerah',
      coverImageUrl: 'https://cdn.example.com/cover.jpg',
      creatorName: 'Noor Studio',
      language: 'English',
      status: 'published',
      sortOrder: 1,
      isFeatured: true,
      isActive: true,
    })
  );

  await assertSucceeds(
    adminDb.collection('story_episodes').doc('ep_1').set({
      id: 'ep_1',
      seriesId: 'ser_1',
      title: 'Episode 1: Patience',
      description: 'Recorded episode.',
      audioUrl: 'https://cdn.example.com/ep1.m4a',
      coverImageUrl: 'https://cdn.example.com/ep1.jpg',
      episodeNumber: 1,
      durationSec: 360,
      publishAtMs: 0,
      status: 'published',
      isActive: true,
    })
  );

  // Scheduled future episode with valid status allowed
  await assertSucceeds(
    adminDb.collection('story_episodes').doc('ep_sched').set({
      id: 'ep_sched',
      seriesId: 'ser_1',
      title: 'Episode 2: Scheduled',
      audioUrl: 'https://cdn.example.com/ep2.m4a',
      episodeNumber: 2,
      durationSec: 400,
      publishAtMs: Date.now() + 86400000,
      status: 'scheduled',
      isActive: true,
    })
  );

  // Reject insecure http:// audioUrl and invalid episodeNumber
  await assertFails(
    adminDb.collection('story_episodes').doc('ep_bad_url').set({
      id: 'ep_bad_url',
      seriesId: 'ser_1',
      title: 'Insecure Audio',
      audioUrl: 'http://cdn.example.com/ep.m4a',
      episodeNumber: 1,
      durationSec: 100,
      status: 'published',
      isActive: true,
    })
  );
  await assertFails(
    adminDb.collection('story_episodes').doc('ep_bad_num').set({
      id: 'ep_bad_num',
      seriesId: 'ser_1',
      title: 'Zero Episode',
      audioUrl: 'https://cdn.example.com/ep.m4a',
      episodeNumber: 0,
      durationSec: 100,
      status: 'published',
      isActive: true,
    })
  );

  // Background video with sound defaults
  await assertSucceeds(
    adminDb.collection('background_videos').doc('vid_sound').set({
      id: 'vid_sound',
      title: 'Ocean Breeze With Sound',
      category: 'Waves',
      videoUrl: 'https://cdn.example.com/waves.mp4',
      hasAudio: true,
      defaultMuted: false,
      defaultVolume: 0.65,
      isActive: true,
      sortOrder: 5,
    })
  );
  await assertFails(
    adminDb.collection('background_videos').doc('vid_bad_vol').set({
      id: 'vid_bad_vol',
      title: 'Too Loud',
      category: 'Waves',
      videoUrl: 'https://cdn.example.com/waves.mp4',
      hasAudio: true,
      defaultMuted: false,
      defaultVolume: 1.5,
      isActive: true,
    })
  );

  // Broadcast story with discussion/article fields
  await assertSucceeds(
    adminDb.collection('broadcast_stories').doc('s_article').set({
      id: 's_article',
      title: 'Ethics in Business',
      caption: 'Summary',
      contentKind: 'ARTICLE',
      articleBody: 'Detailed Islamic discussion text...',
      mediaType: 'TEXT',
      mediaUrl: '',
      expiresAtMs: 0,
      isActive: true,
    })
  );

  // User story_progress: owner read/write allowed, other user denied
  await assertSucceeds(
    userDb.collection('users').doc('user_v7').collection('story_progress').doc('ep_1').set({
      episodeId: 'ep_1',
      seriesId: 'ser_1',
      positionMs: 45000,
      durationMs: 360000,
      completed: false,
      updatedAtMs: Date.now(),
    })
  );
  await assertSucceeds(
    userDb.collection('users').doc('user_v7').collection('story_progress').doc('ep_1').get()
  );
  await assertFails(
    otherDb.collection('users').doc('user_v7').collection('story_progress').doc('ep_1').get()
  );
});

