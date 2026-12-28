// Test Firestore Security Rules trên Firebase Emulator: npm test
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { collection, doc, getCountFromServer, getDoc, getDocs, limit, orderBy, query, setDoc, updateDoc, deleteDoc, where } from 'firebase/firestore';

let env;
const WEEK = '2026-W52';

const learner = (extra = {}) => ({ displayName: 'Sơn', email: 'son@example.com', photoUrl: null, role: 'learner', totalXp: 0, weeklyXp: 0, weekId: WEEK, streak: 0, updatedAt: 1, ...extra });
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
  test('tự tạo hồ sơ learner khi đăng nhập lần đầu', async () => {
    await assertSucceeds(setDoc(doc(db('u1'), 'users/u1'), learner()));
  });
  test('không tự tạo hồ sơ admin', async () => {
    await assertFails(setDoc(doc(db('u1'), 'users/u1'), learner({ role: 'admin' })));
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
  test('chỉ chủ hồ sơ và admin đọc được', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner()));
    await assertSucceeds(getDoc(doc(db('u1'), 'users/u1')));
    await assertSucceeds(getDoc(doc(db('admin1'), 'users/u1')));
    await assertFails(getDoc(doc(db('u2'), 'users/u1')));
    await assertFails(getDoc(doc(db(null), 'users/u1')));
  });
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
  test('learner không tự nâng mình lên admin', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner()));
    await assertFails(updateDoc(doc(db('u1'), 'users/u1'), { role: 'admin' }));
  });
  test('admin đổi được vai trò người khác nhưng không sửa XP của họ', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner({ weeklyXp: 10 })));
    await assertSucceeds(updateDoc(doc(db('admin1'), 'users/u1'), { role: 'admin', updatedAt: 2 }));
    await assertFails(updateDoc(doc(db('admin1'), 'users/u1'), { weeklyXp: 100 }));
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
      await setDoc(doc(f, 'topics/draft'), topic({ status: 'DRAFT' }));
      await setDoc(doc(f, 'questions/q1'), question());
      await setDoc(doc(f, 'questions/q2'), question({ status: 'HIDDEN' }));
      await setDoc(doc(f, 'chunks/a'), chunk());
    });
  });
  test('ai cũng đọc được bài đã xuất bản (kể cả khách)', async () => {
    await assertSucceeds(getDoc(doc(db(null), 'topics/free')));
    await assertSucceeds(getDoc(doc(db('u1'), 'questions/q1')));
    await assertSucceeds(getDoc(doc(db(null), 'chunks/a')));
    await assertSucceeds(getDocs(query(collection(db('u1'), 'questions'), where('status', '==', 'PUBLISHED'))));
  });
  test('người học không thấy bài Nháp/Ẩn, không truy vấn tất cả', async () => {
    await assertFails(getDoc(doc(db('u1'), 'topics/draft')));
    await assertFails(getDoc(doc(db('u1'), 'questions/q2')));
    await assertFails(getDocs(collection(db('u1'), 'questions')));
  });
  test('admin đọc tất cả', async () => {
    await assertSucceeds(getDocs(collection(db('admin1'), 'questions')));
    await assertSucceeds(getDoc(doc(db('admin1'), 'topics/draft')));
  });
  test('chỉ admin thêm/sửa/xoá bài', async () => {
    await assertFails(setDoc(doc(db('u1'), 'questions/q3'), question()));
    await assertFails(updateDoc(doc(db('u1'), 'questions/q1'), { status: 'HIDDEN' }));
    await assertFails(deleteDoc(doc(db('u1'), 'chunks/a')));
    await assertSucceeds(setDoc(doc(db('admin1'), 'questions/q3'), question({ status: 'DRAFT' })));
    await assertSucceeds(updateDoc(doc(db('admin1'), 'questions/q1'), { status: 'HIDDEN', updatedAt: 2 }));
    await assertSucceeds(setDoc(doc(db('admin1'), 'chunks/b'), chunk({ text: 'hang out', example: 'We hang out.' })));
    await assertSucceeds(deleteDoc(doc(db('admin1'), 'questions/q2')));
  });
  test('admin ghi dữ liệu sai vẫn bị chặn', async () => {
    await assertFails(setDoc(doc(db('admin1'), 'questions/q4'), question({ chunkIds: ['a', 'b'] })));
    await assertFails(setDoc(doc(db('admin1'), 'questions/q4'), question({ status: 'LIVE' })));
    await assertFails(setDoc(doc(db('admin1'), 'questions/q4'), question({ text: 'Hi' })));
    await assertFails(setDoc(doc(db('admin1'), 'chunks/c'), chunk({ meaning: '' })));
    await assertFails(setDoc(doc(db('admin1'), 'topics/t'), topic({ name: '' })));
  });
});

describe('bộ thẻ tự tạo (AC-38)', () => {
  const deck = (extra = {}) => ({ name: 'Du lịch', updatedAt: 1, deleted: false, ...extra });
  const path = 'users/u1/decks/deck-1';
  const mine = () => doc(db('u1'), path);

  // AC-38
  test('chủ tài khoản tạo và đọc được bộ', async () => {
    await assertSucceeds(setDoc(mine(), deck()));
    await assertSucceeds(getDoc(mine()));
    await assertSucceeds(getDocs(collection(db('u1'), 'users/u1/decks')));
  });

  // AC-38
  test('người khác, kể cả admin, không đọc/ghi được', async () => {
    await seed((f) => setDoc(doc(f, path), deck()));
    for (const uid of ['u2', 'admin1']) {
      await assertFails(getDoc(doc(db(uid), path)));
      await assertFails(getDocs(collection(db(uid), 'users/u1/decks')));
      await assertFails(setDoc(doc(db(uid), path), deck({ updatedAt: 2 })));
      await assertFails(deleteDoc(doc(db(uid), path)));
    }
  });

  // AC-38
  test('chưa đăng nhập không đọc/ghi được', async () => {
    await seed((f) => setDoc(doc(f, path), deck()));
    await assertFails(getDoc(doc(db(), path)));
    await assertFails(setDoc(doc(db(), path), deck({ updatedAt: 2 })));
  });

  // AC-38
  test('tên 1 và 60 ký tự được nhận', async () => {
    await assertSucceeds(setDoc(mine(), deck({ name: 'a' })));
    await assertSucceeds(setDoc(mine(), deck({ name: 'a'.repeat(60) })));
  });

  // AC-38
  test('tên rỗng hoặc 61 ký tự bị từ chối', async () => {
    await assertFails(setDoc(mine(), deck({ name: '' })));
    await assertFails(setDoc(mine(), deck({ name: 'a'.repeat(61) })));
  });

  // AC-38
  test('thừa trường bị từ chối', async () => {
    await assertFails(setDoc(mine(), deck({ owner: 'u1' })));
  });

  // AC-38
  test('thiếu từng trường bị từ chối', async () => {
    for (const field of ['name', 'updatedAt', 'deleted']) {
      const data = deck();
      delete data[field];
      await assertFails(setDoc(mine(), data));
    }
  });

  // AC-38
  test('sai kiểu bị từ chối', async () => {
    for (const bad of [{ name: 5 }, { updatedAt: '1' }, { updatedAt: 1.5 }, { deleted: 'false' }]) {
      await assertFails(setDoc(mine(), deck(bad)));
    }
  });

  // AC-36, AC-38
  test('đánh dấu xoá bộ để đồng bộ', async () => {
    await seed((f) => setDoc(doc(f, path), deck()));
    await assertSucceeds(updateDoc(mine(), { deleted: true, updatedAt: 2 }));
  });
});
