// Test Firestore Security Rules trên Firebase Emulator: npm test
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { collection, doc, getCountFromServer, getDoc, getDocs, limit, orderBy, query, serverTimestamp, setDoc, updateDoc, deleteDoc, where } from 'firebase/firestore';

let env;
const WEEK = '2026-W52';

const learner = (extra = {}) => ({ displayName: 'Sơn', email: 'son@example.com', photoUrl: null, role: 'learner', totalXp: 0, weeklyXp: 0, weekId: WEEK, streak: 0, updatedAt: 1, ...extra });
// Hồ sơ không có trường role (app mới)
const noRole = (extra = {}) => {
  const { role, ...rest } = learner(extra);
  return rest;
};
const topic = (extra = {}) => ({ name: 'Thời gian rảnh', emoji: '🎧', order: 1, status: 'PUBLISHED', updatedAt: 1, ...extra });
const question = (extra = {}) => ({ topicId: 'free', text: 'What do you do in your free time?', chunkIds: ['a', 'b', 'c', 'd', 'e'], status: 'PUBLISHED', order: 0, hint: '', sampleAnswer: '', updatedAt: 1, ...extra });
const chunk = (extra = {}) => ({ topicId: 'free', text: 'chill out', meaning: 'thư giãn', example: 'I chill out with a book.', exampleVi: '', variants: [], updatedAt: 1, ...extra });
const card = (extra = {}) => ({ text: 'chill out', meaning: 'thư giãn', topicId: 'free', example: '', level: 0, nextReview: '2026-12-26', mastered: false, updatedAt: 1, deleted: false, ...extra });
const result = (extra = {}) => ({ questionId: 'q1', transcript: 'I chill out.', usedChunkIds: ['a'], gameResults: [true, true, false], scores: [100, 100, 0, 80], xp: 30, date: '2026-12-25', createdAt: 1, ...extra });

const db = (uid) => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).firestore();

/** Ghi dữ liệu sẵn, bỏ qua rules. */
async function seed(write) {
  await env.withSecurityRulesDisabled(async (ctx) => write(ctx.firestore()));
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-engchunks',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 },
  });
});
beforeEach(async () => {
  await env.clearFirestore();
  await seed(async (f) => {
    await setDoc(doc(f, 'users/admin1'), learner({ displayName: 'Admin', role: 'admin' }));
  });
});
after(async () => { await env.cleanup(); });

describe('users/{uid}', () => {
  test('AC-16: tạo hồ sơ có role learner như app cũ', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1'), learner()));
  });
  test('AC-16: tạo hồ sơ không có role', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1'), noRole()));
  });
  test('AC-7, AC-16: tạo hồ sơ đúng 6 trường như app mới', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1'), {
      displayName: 'Sơn', email: 'son@example.com', photoUrl: null,
      createdAt: serverTimestamp(), lastLoginAt: serverTimestamp(), updatedAt: 1,
    }));
    await assertSucceeds(updateDoc(doc(db('u1'), 'users/u1'), { lastLoginAt: serverTimestamp(), updatedAt: 2 }));
  });
  test('không tạo hồ sơ cho người khác hoặc khi chưa đăng nhập', async () => {
    await assertFails(setDoc(doc(db('u2'), 'users/u1'), learner()));
    await assertFails(setDoc(doc(db(null), 'users/u1'), learner()));
  });
  test('không thêm trường lạ, tên rỗng hoặc XP âm', async () => {
    await assertFails(setDoc(doc(db('u1'), 'users/u1'), learner({ isPremium: true })));
    await assertFails(setDoc(doc(db('u1'), 'users/u1'), learner({ displayName: '' })));
    await assertFails(setDoc(doc(db('u1'), 'users/u1'), learner({ totalXp: -5 })));
  });
  test('tạo hồ sơ với XP tuần quá 100 bị chặn', async () => {
    await assertFails(setDoc(doc(db('u1'), 'users/u1'), learner({ weeklyXp: 150 })));
  });
  test('AC-15: chỉ chủ hồ sơ đọc được, role admin cũ không đọc được của người khác', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner()));
    await assertSucceeds(getDoc(doc(db('u1'), 'users/u1')));
    await assertFails(getDoc(doc(db('admin1'), 'users/u1')));
    await assertFails(getDoc(doc(db('u2'), 'users/u1')));
    await assertFails(getDoc(doc(db(null), 'users/u1')));
    await assertFails(getDocs(collection(db('admin1'), 'users')));
  });
  test('AC-15: không ai sửa hoặc xoá hồ sơ của người khác', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner()));
    for (const uid of ['admin1', 'u2', null]) {
      await assertFails(updateDoc(doc(db(uid), 'users/u1'), { updatedAt: 2 }));
      await assertFails(updateDoc(doc(db(uid), 'users/u1'), { role: 'admin', updatedAt: 2 }));
      await assertFails(deleteDoc(doc(db(uid), 'users/u1')));
    }
  });
  for (const [label, uid, data] of [
    ['không có role', 'u1', noRole()],
    ['role learner', 'u1', learner()],
    ['role admin', 'admin1', learner({ role: 'admin' })],
  ]) {
    test(`AC-17: chủ hồ sơ ${label} cập nhật được, luật XP và trường như cũ`, async () => {
      await seed((f) => setDoc(doc(f, `users/${uid}`), data));
      const mine = () => doc(db(uid), `users/${uid}`);
      await assertSucceeds(updateDoc(mine(), { displayName: 'Sơn mới', lastLoginAt: serverTimestamp(), updatedAt: 2 }));
      await assertSucceeds(updateDoc(mine(), { weeklyXp: 100, totalXp: 100 }));
      await assertFails(updateDoc(mine(), { weeklyXp: 201, totalXp: 201 }));
      await assertFails(updateDoc(mine(), { totalXp: 10 }));
      await assertFails(updateDoc(mine(), { displayName: '' }));
      await assertFails(updateDoc(mine(), { isPremium: true }));
    });
  }
  test('XP tuần tăng tối đa 100 mỗi lần ghi', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner({ weeklyXp: 40, totalXp: 40 })));
    await assertSucceeds(updateDoc(doc(db('u1'), 'users/u1'), { weeklyXp: 140, totalXp: 140 }));
    await assertFails(updateDoc(doc(db('u1'), 'users/u1'), { weeklyXp: 241, totalXp: 241 }));
  });
  test('XP tuần và XP tổng không được giảm trong cùng tuần', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner({ weeklyXp: 40, totalXp: 40 })));
    await assertFails(updateDoc(doc(db('u1'), 'users/u1'), { weeklyXp: 10 }));
    await assertFails(updateDoc(doc(db('u1'), 'users/u1'), { totalXp: 10 }));
  });
  test('sang tuần mới thì XP tuần bắt đầu lại, vẫn ≤ 100', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner({ weeklyXp: 90, totalXp: 300 })));
    await assertSucceeds(updateDoc(doc(db('u1'), 'users/u1'), { weekId: '2026-W53', weeklyXp: 20, totalXp: 320 }));
    await assertFails(updateDoc(doc(db('u1'), 'users/u1'), { weekId: '2027-W01', weeklyXp: 101, totalXp: 421 }));
  });
  test('không ai xoá được hồ sơ', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner()));
    await assertFails(deleteDoc(doc(db('u1'), 'users/u1')));
    await assertFails(deleteDoc(doc(db('admin1'), 'users/u1')));
  });
});

describe('sổ tay và lịch sử của người học', () => {
  test('chỉ chủ tài khoản đọc/ghi thẻ', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1/cards/c1'), card()));
    await assertSucceeds(getDoc(doc(db('u1'), 'users/u1/cards/c1')));
    await assertFails(getDoc(doc(db('u2'), 'users/u1/cards/c1')));
    await assertFails(setDoc(doc(db('u2'), 'users/u1/cards/c2'), card()));
  });
  test('thẻ sai dữ liệu bị chặn', async () => {
    await assertFails(setDoc(doc(db('u1'), 'users/u1/cards/c1'), card({ text: '' })));
    await assertFails(setDoc(doc(db('u1'), 'users/u1/cards/c1'), card({ level: -1 })));
    await assertFails(setDoc(doc(db('u1'), 'users/u1/cards/c1'), card({ owner: 'u2' })));
  });
  test('đánh dấu xoá thẻ để đồng bộ', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1/cards/c1'), card()));
    await assertSucceeds(updateDoc(doc(db('u1'), 'users/u1/cards/c1'), { deleted: true, updatedAt: 2 }));
  });
  test('thẻ lưu từ phần Từ vựng có nghĩa dài vẫn ghi được', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1/cards/vocab-7'), card({ text: 'serialization', meaning: 'x'.repeat(213), topicId: 'vocab' })));
    await assertFails(setDoc(doc(db('u1'), 'users/u1/cards/vocab-8'), card({ meaning: 'x'.repeat(501) })));
  });
  test('tiến độ từ vựng: chỉ chủ tài khoản, id là số', async () => {
    const v = { level: 1, nextReview: '2026-12-28', mastered: false, updatedAt: 1 };
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1/vocab/42'), v));
    await assertFails(setDoc(doc(db('u1'), 'users/u1/vocab/abc'), v));
    await assertFails(setDoc(doc(db('u2'), 'users/u1/vocab/43'), v));
    await assertFails(setDoc(doc(db('u1'), 'users/u1/vocab/44'), { ...v, level: -1 }));
  });
  test('XP theo ngày chỉ tăng, id là ngày', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1/days/2026-12-25'), { xp: 30, updatedAt: 1 }));
    await assertSucceeds(updateDoc(doc(db('u1'), 'users/u1/days/2026-12-25'), { xp: 50, updatedAt: 2 }));
    await assertFails(updateDoc(doc(db('u1'), 'users/u1/days/2026-12-25'), { xp: 10, updatedAt: 3 }));
    await assertFails(setDoc(doc(db('u1'), 'users/u1/days/hom-nay'), { xp: 1, updatedAt: 1 }));
    await assertFails(getDoc(doc(db('u2'), 'users/u1/days/2026-12-25')));
  });
  test('lịch sử chỉ được thêm, không sửa', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1/results/r1'), result()));
    await assertFails(updateDoc(doc(db('u1'), 'users/u1/results/r1'), { xp: 200 }));
    await assertFails(deleteDoc(doc(db('u1'), 'users/u1/results/r1')));
    await assertFails(setDoc(doc(db('u1'), 'users/u1/results/r2'), result({ xp: 5000 })));
    await assertFails(getDoc(doc(db('u2'), 'users/u1/results/r1')));
  });
});

describe('leaderboard/{weekId}/entries/{uid}', () => {
  const entry = (xp) => ({ displayName: 'Sơn', photoUrl: null, xp, updatedAt: 1 });
  test('tạo điểm tuần của mình, tối đa 100', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), `leaderboard/${WEEK}/entries/u1`), entry(60)));
    await assertFails(setDoc(doc(db('u2'), `leaderboard/${WEEK}/entries/u2`), entry(101)));
  });
  test('không ghi điểm hộ người khác', async () => {
    await assertFails(setDoc(doc(db('u2'), `leaderboard/${WEEK}/entries/u1`), entry(10)));
  });
  test('mỗi lần ghi chỉ tăng ≤ 100 và không giảm', async () => {
    await seed((f) => setDoc(doc(f, `leaderboard/${WEEK}/entries/u1`), entry(50)));
    await assertSucceeds(updateDoc(doc(db('u1'), `leaderboard/${WEEK}/entries/u1`), { xp: 150, updatedAt: 2 }));
    await assertFails(updateDoc(doc(db('u1'), `leaderboard/${WEEK}/entries/u1`), { xp: 251, updatedAt: 3 }));
    await assertFails(updateDoc(doc(db('u1'), `leaderboard/${WEEK}/entries/u1`), { xp: 10, updatedAt: 3 }));
  });
  test('mã tuần sai định dạng bị chặn', async () => {
    await assertFails(setDoc(doc(db('u1'), 'leaderboard/tuan-nay/entries/u1'), entry(10)));
  });
  test('người đã đăng nhập đọc được top 20', async () => {
    await seed((f) => setDoc(doc(f, `leaderboard/${WEEK}/entries/u1`), entry(50)));
    await assertSucceeds(getDocs(query(collection(db('u2'), `leaderboard/${WEEK}/entries`), orderBy('xp', 'desc'), limit(20))));
    await assertFails(getDocs(query(collection(db(null), `leaderboard/${WEEK}/entries`), orderBy('xp', 'desc'), limit(20))));
  });
  test('đếm số người hơn điểm để tính hạng ngoài top', async () => {
    await seed(async (f) => {
      for (const [u, xp] of [['u1', 90], ['u3', 70], ['u4', 20]]) await setDoc(doc(f, `leaderboard/${WEEK}/entries/${u}`), entry(xp));
    });
    const snap = await assertSucceeds(getCountFromServer(query(collection(db('u2'), `leaderboard/${WEEK}/entries`), where('xp', '>', 40))));
    if (snap.data().count !== 2) throw new Error(`count = ${snap.data().count}`);
    await assertFails(getCountFromServer(query(collection(db(null), `leaderboard/${WEEK}/entries`), where('xp', '>', 40))));
  });
});

describe('nội dung bài học', () => {
  beforeEach(async () => {
    await seed(async (f) => {
      await setDoc(doc(f, 'topics/free'), topic());
      await setDoc(doc(f, 'topics/hidden'), topic({ status: 'HIDDEN' }));
      await setDoc(doc(f, 'topics/draft'), topic({ status: 'DRAFT' }));
      await setDoc(doc(f, 'questions/q1'), question());
      await setDoc(doc(f, 'questions/q2'), question({ status: 'HIDDEN' }));
      await setDoc(doc(f, 'questions/q-draft'), question({ status: 'DRAFT' }));
      await setDoc(doc(f, 'chunks/a'), chunk());
    });
  });

  // admin1 có role 'admin' trong hồ sơ: phải bị đối xử như mọi người
  const everyone = [['người dùng', 'u1'], ['tài khoản role admin', 'admin1'], ['khách', null]];

  for (const [label, uid] of everyone) {
    test(`AC-13: ${label} không tạo, sửa, xoá được topics, questions, chunks`, async () => {
      const f = db(uid);
      for (const [path, data] of [['topics/new', topic()], ['questions/new', question()], ['chunks/new', chunk()]]) {
        await assertFails(setDoc(doc(f, path), data));
      }
      for (const path of ['topics/free', 'questions/q1', 'chunks/a']) {
        await assertFails(updateDoc(doc(f, path), { updatedAt: 2 }));
        await assertFails(deleteDoc(doc(f, path)));
      }
    });
    test(`AC-14: ${label} đọc được bài đã xuất bản và mọi chunks`, async () => {
      const f = db(uid);
      await assertSucceeds(getDoc(doc(f, 'topics/free')));
      await assertSucceeds(getDoc(doc(f, 'questions/q1')));
      await assertSucceeds(getDocs(query(collection(f, 'topics'), where('status', '==', 'PUBLISHED'))));
      await assertSucceeds(getDocs(query(collection(f, 'questions'), where('status', '==', 'PUBLISHED'))));
      await assertSucceeds(getDoc(doc(f, 'chunks/a')));
      await assertSucceeds(getDocs(collection(f, 'chunks')));
    });
    test(`AC-14: ${label} không đọc được bài Ẩn/Nháp, không truy vấn không lọc`, async () => {
      const f = db(uid);
      for (const path of ['topics/hidden', 'topics/draft', 'questions/q2', 'questions/q-draft']) {
        await assertFails(getDoc(doc(f, path)));
      }
      for (const name of ['topics', 'questions']) {
        await assertFails(getDocs(collection(f, name)));
        await assertFails(getDocs(query(collection(f, name), where('status', '==', 'HIDDEN'))));
      }
    });
  }
});
