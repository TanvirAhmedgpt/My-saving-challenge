import assert from 'node:assert/strict';
import fs from 'node:fs';
import { after, before, beforeEach, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  serverTimestamp,
  setDoc,
  updateDoc,
  query,
  where,
} from 'firebase/firestore';

const PROJECT_ID = 'gen-lang-client-0345807662';
const ADMIN_EMAIL = 'mimibd01862414612@gmail.com';
let testEnv;

function validUserPayload(uid, overrides = {}) {
  return {
    userId: uid,
    displayName: 'Test User',
    deviceModel: 'Samsung SM-A546E',
    manufacturer: 'Samsung',
    androidVersion: 'Android 14 (SDK 34)',
    locationLabel: 'Dhaka, Bangladesh',
    selectedMethod: 'challenge_365',
    challengeTitle: 'My 365 Goal',
    totalSaved: 500,
    totalWithdrawn: 0,
    netSaved: 500,
    targetAmount: 66795,
    streakDays: 3,
    openCount: 1,
    appVersion: '1.0',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    lastOpenAt: serverTimestamp(),
    ...overrides,
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync('firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv?.cleanup();
});

test('unauthenticated read/write is denied', async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(db, 'userAnalytics', 'u1')));
  await assertFails(setDoc(doc(db, 'userAnalytics', 'u1'), validUserPayload('u1')));
});

test('regular user can create/update own analytics doc without spoofing developerCongrats', async () => {
  const db = testEnv.authenticatedContext('u1', { email: 'user1@example.com', email_verified: true }).firestore();
  await assertSucceeds(setDoc(doc(db, 'userAnalytics', 'u1'), validUserPayload('u1')));
  await assertSucceeds(updateDoc(doc(db, 'userAnalytics', 'u1'), { openCount: 2, updatedAt: serverTimestamp() }));
  // Cannot spoof developerCongrats fields
  await assertFails(
    updateDoc(doc(db, 'userAnalytics', 'u1'), {
      developerCongratsId: 'fake',
      developerCongratsMessage: 'fake congrats',
      updatedAt: serverTimestamp(),
    })
  );
  // Cannot create another user's doc or list all users
  await assertFails(setDoc(doc(db, 'userAnalytics', 'u2'), validUserPayload('u2')));
  await assertFails(getDocs(collection(db, 'userAnalytics')));
  await assertSucceeds(getDocs(query(collection(db, 'userAnalytics'), where('userId', '==', 'u1'))));
});

test('verified developer admin can list all users and send live congrats + broadcast', async () => {
  const u1 = testEnv.authenticatedContext('u1', { email: 'user1@example.com', email_verified: true }).firestore();
  await assertSucceeds(setDoc(doc(u1, 'userAnalytics', 'u1'), validUserPayload('u1')));

  const admin = testEnv.authenticatedContext('dev', { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(getDocs(collection(admin, 'userAnalytics')));
  await assertSucceeds(
    updateDoc(doc(admin, 'userAnalytics', 'u1'), {
      developerCongratsId: 'c_123',
      developerCongratsMessage: 'অভিনন্দন!',
      developerCongratsAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(admin, 'appBroadcast', 'latest'), {
      message: 'আজকের সঞ্চয় টিপস!',
      authorName: 'মোহাম্মদ তানভীর আহমেদ',
      latestVersionCode: 5,
      latestVersionName: '1.2',
      updateDownloadUrl: 'https://github.com/example/app/releases/latest',
      updateNotes: 'নতুন অটো-আপডেট যুক্ত হয়েছে',
      githubRepo: 'example/app',
      updatedAt: serverTimestamp(),
    })
  );
  // Reject non-https updateDownloadUrl
  await assertFails(
    setDoc(doc(admin, 'appBroadcast', 'latest'), {
      message: 'bad url',
      authorName: 'মোহাম্মদ তানভীর আহমেদ',
      updateDownloadUrl: 'http://insecure.example.com/app.apk',
      updatedAt: serverTimestamp(),
    })
  );
  // Regular user can read broadcast, cannot write it
  await assertSucceeds(getDoc(doc(u1, 'appBroadcast', 'latest')));
  await assertFails(
    setDoc(doc(u1, 'appBroadcast', 'latest'), {
      message: 'hack',
      authorName: 'hacker',
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(deleteDoc(doc(u1, 'admins', 'u1')));
});

test('unverified email claiming admin email is denied admin privileges', async () => {
  const spoof = testEnv.authenticatedContext('spoof', { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(getDocs(collection(spoof, 'userAnalytics')));
  await assertFails(
    setDoc(doc(spoof, 'appBroadcast', 'latest'), {
      message: 'spoof',
      authorName: 'spoof',
      updatedAt: serverTimestamp(),
    })
  );
});
