// Test Firestore Security Rules trên Firebase Emulator: npm test
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { collection, doc, getCountFromServer, getDoc, getDocs, limit, orderBy, query, serverTimestamp, setDoc, updateDoc, deleteDoc, where } from 'firebase/firestore';

let env;
const WEEK = '2026-W52';

const learner = (extra = {}) => ({ displayName: 'Sơn', email: 'son@example.com', photoUrl: null, role: 'learner', totalXp: 0, weeklyXp: 0, weekId: WEEK, streak: 0, updatedAt: 1, ...extra });
// Hồ sơ không có trường role (app việc 91–98 tạo)
const noRole = (extra = {}) => {
  const { role, ...rest } = learner(extra);
  return rest;
};
// Đúng 6 trường như app ghi lúc đăng nhập lần đầu
const appProfile = (extra = {}) => ({ displayName: 'Sơn', email: 'son@example.com', photoUrl: null, createdAt: serverTimestamp(), lastLoginAt: serverTimestamp(), updatedAt: 1, ...extra });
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

describe('việc 99: tạo hồ sơ', () => {
  const mine = () => doc(db('u1'), 'users/u1');

  test('việc 99, AC-12: tạo hồ sơ không có role', async () => {
    await assertSucceeds(setDoc(mine(), noRole()));
  });
  test('việc 99, AC-12: tạo hồ sơ đúng 6 trường như app', async () => {
    await assertSucceeds(setDoc(mine(), appProfile()));
  });
  test('việc 99, AC-12: tạo hồ sơ 6 trường kèm role learner', async () => {
    await assertSucceeds(setDoc(mine(), appProfile({ role: 'learner' })));
  });
  test('việc 99, AC-12: role admin hoặc giá trị lạ bị từ chối khi tạo', async () => {
    for (const role of ['admin', 'superuser', 'Admin', 'Learner', '', null, true]) {
      await assertFails(setDoc(mine(), appProfile({ role })));
    }
  });
  test('việc 99, AC-12: người khác và khách không tạo được hồ sơ không role', async () => {
    await assertFails(setDoc(doc(db('u2'), 'users/u1'), appProfile()));
    await assertFails(setDoc(doc(db('admin1'), 'users/u1'), appProfile()));
    await assertFails(setDoc(doc(db(null), 'users/u1'), appProfile()));
  });
});

describe('việc 99: chủ hồ sơ cập nhật', () => {
  const mine = () => doc(db('u1'), 'users/u1');

  test('việc 99, AC-13: hồ sơ 6 trường cập nhật được tên, giờ đăng nhập và ghi XP lần đầu', async () => {
    await assertSucceeds(setDoc(mine(), appProfile()));
    await assertSucceeds(updateDoc(mine(), { displayName: 'Sơn mới', lastLoginAt: serverTimestamp(), updatedAt: 2 }));
    await assertSucceeds(updateDoc(mine(), { weeklyXp: 100, totalXp: 100, weekId: WEEK, streak: 1, updatedAt: 3 }));
  });
  test('việc 99, AC-13: hồ sơ không role vẫn theo luật XP và trường', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), noRole()));
    await assertSucceeds(updateDoc(mine(), { weeklyXp: 100, totalXp: 100 }));
    await assertFails(updateDoc(mine(), { weeklyXp: 201, totalXp: 201 }));
    await assertFails(updateDoc(mine(), { weeklyXp: 99 }));
    await assertFails(updateDoc(mine(), { totalXp: 99 }));
    await assertFails(updateDoc(mine(), { displayName: '' }));
    await assertFails(updateDoc(mine(), { isPremium: true }));
  });
  test('việc 99, AC-13: thêm role learner vào hồ sơ chưa có role', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), noRole()));
    await assertSucceeds(updateDoc(mine(), { role: 'learner', updatedAt: 2 }));
  });
  test('việc 99, AC-13: thêm role learner cùng lúc cập nhật giờ đăng nhập', async () => {
    await assertSucceeds(setDoc(mine(), appProfile()));
    await assertSucceeds(updateDoc(mine(), { role: 'learner', lastLoginAt: serverTimestamp(), updatedAt: 2 }));
  });
  test('việc 99, AC-13: tài khoản admin vẫn cập nhật được hồ sơ của mình', async () => {
    const own = doc(db('admin1'), 'users/admin1');
    await assertSucceeds(updateDoc(own, { displayName: 'Admin mới', lastLoginAt: serverTimestamp(), updatedAt: 2 }));
    await assertSucceeds(updateDoc(own, { weeklyXp: 100, totalXp: 100 }));
  });
  test('việc 99, AC-13: người khác và khách không cập nhật được hồ sơ không role', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), noRole()));
    for (const uid of ['u2', null]) {
      await assertFails(updateDoc(doc(db(uid), 'users/u1'), { updatedAt: 2 }));
      await assertFails(updateDoc(doc(db(uid), 'users/u1'), { role: 'learner', updatedAt: 2 }));
      await assertFails(deleteDoc(doc(db(uid), 'users/u1')));
    }
  });

  for (const [label, data] of [['role learner', learner()], ['chưa có role', noRole()]]) {
    test(`việc 99, AC-14: hồ sơ ${label} không tự đặt admin bằng updateDoc`, async () => {
      await seed((f) => setDoc(doc(f, 'users/u1'), data));
      await assertFails(updateDoc(mine(), { role: 'admin' }));
      await assertFails(updateDoc(mine(), { role: 'admin', updatedAt: 2 }));
      await assertFails(updateDoc(mine(), { role: 'admin', displayName: 'Sơn mới', weeklyXp: 50, totalXp: 50 }));
    });
    test(`việc 99, AC-14: hồ sơ ${label} không tự đặt admin bằng setDoc ghi đè`, async () => {
      await seed((f) => setDoc(doc(f, 'users/u1'), data));
      await assertFails(setDoc(mine(), learner({ role: 'admin' })));
      await assertFails(setDoc(mine(), { role: 'admin' }, { merge: true }));
      // đối chứng: ghi đè cùng dữ liệu nhưng không đổi role thì được
      await assertSucceeds(setDoc(mine(), { ...data, updatedAt: 2 }));
    });
  }
  test('việc 99, AC-14: hồ sơ 6 trường không tự đặt admin', async () => {
    await assertSucceeds(setDoc(mine(), appProfile()));
    await assertFails(updateDoc(mine(), { role: 'admin' }));
    await assertFails(setDoc(mine(), appProfile({ role: 'admin' })));
  });
});

describe('việc 99: quyền admin và nội dung', () => {
  beforeEach(async () => {
    await seed(async (f) => {
      await setDoc(doc(f, 'users/u1'), learner());
      await setDoc(doc(f, 'users/norole'), noRole({ weeklyXp: 10, totalXp: 10 }));
      await setDoc(doc(f, 'users/weird'), learner({ role: 'superuser' }));
      await setDoc(doc(f, 'users/upper'), learner({ role: 'Admin' }));
      await setDoc(doc(f, 'topics/free'), topic());
      await setDoc(doc(f, 'topics/hidden'), topic({ status: 'HIDDEN' }));
      await setDoc(doc(f, 'topics/draft'), topic({ status: 'DRAFT' }));
      await setDoc(doc(f, 'questions/q1'), question());
      await setDoc(doc(f, 'questions/q2'), question({ status: 'HIDDEN' }));
      await setDoc(doc(f, 'questions/q-draft'), question({ status: 'DRAFT' }));
      await setDoc(doc(f, 'chunks/a'), chunk());
    });
  });

  const notAdmins = [
    ['người học', 'u1'],
    ['hồ sơ chưa có role', 'norole'],
    ['chưa có hồ sơ', 'ghost'],
    ['role lạ', 'weird'],
    ['role sai hoa thường', 'upper'],
    ['khách', null],
  ];

  for (const [label, uid] of notAdmins) {
    test(`việc 99, AC-15: ${label} không đọc được hồ sơ người khác`, async () => {
      const f = db(uid);
      await assertFails(getDoc(doc(f, 'users/admin1')));
      await assertFails(getDocs(collection(f, 'users')));
    });
    test(`việc 99, AC-15: ${label} không đọc được bài Nháp/Ẩn, không truy vấn không lọc`, async () => {
      const f = db(uid);
      for (const path of ['topics/hidden', 'topics/draft', 'questions/q2', 'questions/q-draft']) {
        await assertFails(getDoc(doc(f, path)));
      }
      for (const name of ['topics', 'questions']) {
        await assertFails(getDocs(collection(f, name)));
        for (const status of ['DRAFT', 'HIDDEN']) {
          await assertFails(getDocs(query(collection(f, name), where('status', '==', status))));
        }
      }
    });
    test(`việc 99, AC-15: ${label} vẫn đọc được bài đã xuất bản`, async () => {
      const f = db(uid);
      await assertSucceeds(getDoc(doc(f, 'topics/free')));
      await assertSucceeds(getDoc(doc(f, 'questions/q1')));
      await assertSucceeds(getDoc(doc(f, 'chunks/a')));
      await assertSucceeds(getDocs(query(collection(f, 'topics'), where('status', '==', 'PUBLISHED'))));
      await assertSucceeds(getDocs(query(collection(f, 'questions'), where('status', '==', 'PUBLISHED'))));
      await assertSucceeds(getDocs(collection(f, 'chunks')));
    });
    test(`việc 99, AC-17: ${label} không tạo, sửa, xoá được topics, questions, chunks`, async () => {
      const f = db(uid);
      for (const [path, data] of [['topics/new', topic()], ['questions/new', question()], ['chunks/new', chunk()]]) {
        await assertFails(setDoc(doc(f, path), data));
      }
      for (const path of ['topics/free', 'questions/q1', 'chunks/a']) {
        await assertFails(updateDoc(doc(f, path), { updatedAt: 2 }));
        await assertFails(deleteDoc(doc(f, path)));
      }
    });
  }

  const asAdmin = (path) => doc(db('admin1'), path);

  test('việc 99, AC-16: admin đọc được hồ sơ người khác, kể cả chưa có role', async () => {
    await assertSucceeds(getDoc(asAdmin('users/u1')));
    await assertSucceeds(getDoc(asAdmin('users/norole')));
  });
  test('việc 99, AC-16: admin đọc và truy vấn được mọi trạng thái', async () => {
    const f = db('admin1');
    for (const path of ['topics/hidden', 'topics/draft', 'questions/q2', 'questions/q-draft']) {
      await assertSucceeds(getDoc(doc(f, path)));
    }
    for (const name of ['topics', 'questions']) {
      await assertSucceeds(getDocs(collection(f, name)));
      await assertSucceeds(getDocs(query(collection(f, name), where('status', '==', 'DRAFT'))));
    }
  });
  test('việc 99, AC-16: admin tạo, sửa, xoá được topics, questions, chunks', async () => {
    for (const [path, data] of [['topics/new', topic({ status: 'DRAFT' })], ['questions/new', question({ status: 'HIDDEN' })], ['chunks/new', chunk()]]) {
      await assertSucceeds(setDoc(asAdmin(path), data));
      await assertSucceeds(updateDoc(asAdmin(path), { updatedAt: 2 }));
      await assertSucceeds(deleteDoc(asAdmin(path)));
    }
  });
  test('việc 99, AC-10, AC-16: admin ghi đúng giới hạn thì được', async () => {
    const ids = (n) => Array.from({ length: n }, (_, i) => `c${i}`);
    for (const extra of [{ text: 'x'.repeat(5) }, { text: 'x'.repeat(200) }, { chunkIds: ids(5) }, { chunkIds: ids(10) }]) {
      await assertSucceeds(setDoc(asAdmin('questions/edge'), question(extra)));
    }
    for (const extra of [{ text: 'x' }, { text: 'x'.repeat(80) }, { meaning: 'x' }, { meaning: 'x'.repeat(120) }, { example: 'x' }, { example: 'x'.repeat(200) }, { exampleVi: 'x'.repeat(200) }]) {
      await assertSucceeds(setDoc(asAdmin('chunks/edge'), chunk(extra)));
    }
    for (const extra of [{ name: 'x' }, { name: 'x'.repeat(60) }, { emoji: 'x'.repeat(16) }]) {
      await assertSucceeds(setDoc(asAdmin('topics/edge'), topic(extra)));
    }
  });
  test('việc 99, AC-10, AC-16: admin ghi quá giới hạn 1 thì bị từ chối', async () => {
    const ids = (n) => Array.from({ length: n }, (_, i) => `c${i}`);
    for (const extra of [{ text: 'x'.repeat(4) }, { text: 'x'.repeat(201) }, { chunkIds: ids(4) }, { chunkIds: ids(11) }, { status: 'LIVE' }]) {
      await assertFails(setDoc(asAdmin('questions/edge'), question(extra)));
    }
    for (const extra of [{ text: '' }, { text: 'x'.repeat(81) }, { meaning: '' }, { meaning: 'x'.repeat(121) }, { example: '' }, { example: 'x'.repeat(201) }, { exampleVi: 'x'.repeat(201) }]) {
      await assertFails(setDoc(asAdmin('chunks/edge'), chunk(extra)));
    }
    for (const extra of [{ name: '' }, { name: 'x'.repeat(61) }, { emoji: 'x'.repeat(17) }]) {
      await assertFails(setDoc(asAdmin('topics/edge'), topic(extra)));
    }
  });
  test('việc 99, AC-16: admin sửa bài thành sai định dạng bị từ chối', async () => {
    await assertFails(updateDoc(asAdmin('questions/q1'), { status: 'LIVE' }));
    await assertFails(updateDoc(asAdmin('questions/q1'), { chunkIds: ['a', 'b', 'c', 'd'] }));
    await assertFails(updateDoc(asAdmin('chunks/a'), { meaning: '' }));
    await assertFails(updateDoc(asAdmin('topics/free'), { name: '' }));
  });
  test('việc 99, AC-16: admin đổi được role của hồ sơ chưa có role', async () => {
    await assertSucceeds(updateDoc(asAdmin('users/norole'), { role: 'admin', updatedAt: 2 }));
    await assertSucceeds(updateDoc(asAdmin('users/norole'), { role: 'learner', updatedAt: 3 }));
  });
  test('việc 99, AC-16: admin không đổi được XP hay tên của hồ sơ chưa có role', async () => {
    const other = asAdmin('users/norole');
    await assertFails(updateDoc(other, { weeklyXp: 50, totalXp: 50 }));
    await assertFails(updateDoc(other, { totalXp: 50, updatedAt: 2 }));
    await assertFails(updateDoc(other, { role: 'admin', weeklyXp: 50, updatedAt: 2 }));
    await assertFails(updateDoc(other, { displayName: 'Đổi tên', updatedAt: 2 }));
    await assertFails(setDoc(other, noRole({ role: 'admin', weeklyXp: 50, totalXp: 50, updatedAt: 2 })));
  });
  test('việc 99, AC-16: người được cấp admin có quyền ngay, bị bỏ quyền thì mất', async () => {
    await assertFails(getDoc(doc(db('norole'), 'questions/q2')));
    await assertSucceeds(updateDoc(asAdmin('users/norole'), { role: 'admin', updatedAt: 2 }));
    await assertSucceeds(getDoc(doc(db('norole'), 'questions/q2')));
    await assertSucceeds(updateDoc(asAdmin('users/norole'), { role: 'learner', updatedAt: 3 }));
    await assertFails(getDoc(doc(db('norole'), 'questions/q2')));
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

describe('users/{uid}/lessons', () => {
  const lessonWord = (i = 0, extra = {}) => ({ id: 0x60000000 + i, word: 'hot dog', meaning: 'xúc xích', example: '', exampleVi: '', ...extra });
  const words = (n, extra = {}) => Array.from({ length: n }, (_, i) => lessonWord(i, extra));
  const lesson = (extra = {}) => ({ title: 'Bài 1', words: words(1), updatedAt: 1, ...extra });
  const without = (key) => {
    const data = lesson();
    delete data[key];
    return data;
  };
  const at = (uid, id = 'l1') => doc(db(uid), `users/u1/lessons/${id}`);
  const all = (uid) => collection(db(uid), 'users/u1/lessons');

  test('việc 102, AC-26: chủ tài khoản tạo, đọc, liệt kê, sửa, xoá được', async () => {
    await assertSucceeds(setDoc(at('u1'), lesson()));
    await assertSucceeds(getDoc(at('u1')));
    await assertSucceeds(getDocs(all('u1')));
    await assertSucceeds(setDoc(at('u1'), lesson({ title: 'Bài mới', updatedAt: 2 })));
    await assertSucceeds(updateDoc(at('u1'), { words: words(2) }));
    await assertSucceeds(deleteDoc(at('u1')));
  });
  test('việc 102, AC-26: chủ tài khoản liệt kê được khi chưa có bài nào', async () => {
    await assertSucceeds(getDocs(all('u1')));
  });
  for (const [label, uid] of [['người khác', 'u2'], ['admin', 'admin1'], ['người chưa đăng nhập', null]]) {
    test(`việc 102, AC-26: ${label} không đọc, liệt kê, tạo, sửa, xoá được`, async () => {
      await seed((f) => setDoc(doc(f, 'users/u1/lessons/l1'), lesson()));
      await assertFails(getDoc(at(uid)));
      await assertFails(getDocs(all(uid)));
      await assertFails(setDoc(at(uid, 'l2'), lesson()));
      await assertFails(setDoc(at(uid), lesson({ title: 'Ghi đè' })));
      await assertFails(updateDoc(at(uid), { words: words(2) }));
      await assertFails(deleteDoc(at(uid)));
    });
  }

  test('việc 102, AC-27: trường lạ bị từ chối', async () => {
    await assertFails(setDoc(at('u1'), lesson({ owner: 'u1' })));
    await assertFails(setDoc(at('u1'), lesson({ deleted: false })));
  });
  test('việc 102, AC-27: thiếu từng trường bị từ chối', async () => {
    for (const key of ['title', 'words', 'updatedAt']) {
      await assertFails(setDoc(at('u1'), without(key)));
    }
    await assertFails(setDoc(at('u1'), {}));
  });
  test('việc 102, AC-27: sai kiểu bị từ chối', async () => {
    for (const title of [5, true, null, ['Bài']]) {
      await assertFails(setDoc(at('u1'), lesson({ title })));
    }
    for (const value of ['abc', 1, null, { a: 1 }]) {
      await assertFails(setDoc(at('u1'), lesson({ words: value })));
    }
    for (const updatedAt of ['1', true, null]) {
      await assertFails(setDoc(at('u1'), lesson({ updatedAt })));
    }
  });
  test('việc 102, AC-27: tên 1 và 60 ký tự được, rỗng và 61 bị từ chối', async () => {
    await assertSucceeds(setDoc(at('u1'), lesson({ title: 'x' })));
    await assertSucceeds(setDoc(at('u1'), lesson({ title: 'x'.repeat(60) })));
    await assertSucceeds(setDoc(at('u1'), lesson({ title: 'ệ'.repeat(60) })));
    await assertFails(setDoc(at('u1'), lesson({ title: '' })));
    await assertFails(setDoc(at('u1'), lesson({ title: 'x'.repeat(61) })));
  });
  test('việc 102, AC-27: 1 và 50 từ được, 0 và 51 từ bị từ chối', async () => {
    await assertSucceeds(setDoc(at('u1'), lesson({ words: words(1) })));
    await assertSucceeds(setDoc(at('u1'), lesson({ words: words(50) })));
    await assertFails(setDoc(at('u1'), lesson({ words: [] })));
    await assertFails(setDoc(at('u1'), lesson({ words: words(51) })));
  });
  test('việc 102, AC-27: bài đúng giới hạn của form được nhận', async () => {
    const max = { word: 'x'.repeat(80), meaning: 'x'.repeat(120), example: 'x'.repeat(200), exampleVi: 'x'.repeat(200) };
    await assertSucceeds(setDoc(at('u1'), lesson({ title: 'x'.repeat(60), words: words(50, max) })));
  });
  test('việc 102, AC-27: bài Sổ tay cũ có từ 200 và nghĩa 500 ký tự được nhận', async () => {
    const old = { word: 'x'.repeat(200), meaning: 'x'.repeat(500) };
    await assertSucceeds(setDoc(at('u1'), lesson({ title: 'Từ trong Sổ tay cũ', words: words(50, old) })));
  });
  test('việc 102, AC-27: sửa một phần thành bài sai cũng bị từ chối', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1/lessons/l1'), lesson()));
    await assertFails(updateDoc(at('u1'), { words: [] }));
    await assertFails(updateDoc(at('u1'), { words: words(51) }));
    await assertFails(updateDoc(at('u1'), { words: 'abc' }));
    await assertFails(updateDoc(at('u1'), { title: '' }));
    await assertFails(updateDoc(at('u1'), { title: 'x'.repeat(61) }));
    await assertFails(updateDoc(at('u1'), { owner: 'u1' }));
    // đối chứng
    await assertSucceeds(updateDoc(at('u1'), { words: words(50) }));
  });
});

describe('việc 102: cardsMoved trong hồ sơ', () => {
  const profile = (uid) => doc(db(uid), 'users/u1');

  for (const [label, data] of [['role learner', learner()], ['chưa có role', noRole()]]) {
    test(`việc 102, AC-28: hồ sơ ${label} ghi được cardsMoved true hoặc false`, async () => {
      await seed((f) => setDoc(doc(f, 'users/u1'), data));
      await assertSucceeds(updateDoc(profile('u1'), { cardsMoved: true }));
      await assertSucceeds(updateDoc(profile('u1'), { cardsMoved: false }));
      await assertSucceeds(setDoc(profile('u1'), { cardsMoved: true }, { merge: true }));
    });
    test(`việc 102, AC-28: hồ sơ ${label} không ghi được cardsMoved kiểu khác`, async () => {
      await seed((f) => setDoc(doc(f, 'users/u1'), data));
      for (const cardsMoved of ['true', 'false', 1, 0, null, [], {}]) {
        await assertFails(updateDoc(profile('u1'), { cardsMoved }));
      }
    });
  }
  test('việc 102, AC-28: hồ sơ 6 trường của app ghi được cardsMoved', async () => {
    await assertSucceeds(setDoc(profile('u1'), appProfile()));
    await assertSucceeds(setDoc(profile('u1'), { cardsMoved: true }, { merge: true }));
  });
  test('việc 102, AC-28: hồ sơ đã có cardsMoved vẫn ghi XP và giờ đăng nhập theo luật cũ', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner({ cardsMoved: true })));
    await assertSucceeds(updateDoc(profile('u1'), { weeklyXp: 100, totalXp: 100, updatedAt: 2 }));
    await assertSucceeds(updateDoc(profile('u1'), { lastLoginAt: serverTimestamp(), updatedAt: 3 }));
    await assertFails(updateDoc(profile('u1'), { weeklyXp: 201, totalXp: 201 }));
    await assertFails(updateDoc(profile('u1'), { role: 'admin' }));
    await assertFails(updateDoc(profile('u1'), { isPremium: true }));
  });
  test('việc 102, AC-28: người khác, admin, khách không ghi được cardsMoved', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), learner()));
    for (const uid of ['u2', 'admin1', null]) {
      await assertFails(updateDoc(profile(uid), { cardsMoved: true }));
    }
  });
});
