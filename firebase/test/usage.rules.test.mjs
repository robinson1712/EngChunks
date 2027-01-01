// Test rules của bộ đếm lượt Gemini theo tài khoản (việc 103): users/{uid}/usage/ai
import { after, before, beforeEach, describe, test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc, updateDoc, deleteDoc, runTransaction } from 'firebase/firestore';

let env;

const address = process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8080';
const colon = address.lastIndexOf(':');
const host = address.slice(0, colon);
const port = Number(address.slice(colon + 1));

/** Ngày theo giờ Việt Nam (UTC+7), lệch [offset] ngày so với hôm nay. */
const vnDay = (offset = 0) => new Date(Date.now() + 7 * 3600_000 + offset * 86_400_000).toISOString().slice(0, 10);
const today = () => vnDay(0);
const yesterday = () => vnDay(-1);
const tomorrow = () => vnDay(1);

const usage = (used, day = today()) => ({ day, used });
const PATH = 'users/u1/usage/ai';

const db = (uid) => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).firestore();
const mine = () => doc(db('u1'), PATH);
/** Người không phải chủ: người khác, admin, khách. */
const strangers = [['người khác', 'u2'], ['admin', 'admin1'], ['người chưa đăng nhập', null]];

/** Ghi dữ liệu sẵn, bỏ qua rules. */
async function seed(write) {
  await env.withSecurityRulesDisabled(async (ctx) => write(ctx.firestore()));
}
const seedUsage = (data, path = PATH) => seed((f) => setDoc(doc(f, path), data));

/** Đọc bộ đếm, bỏ qua rules. */
async function stored(path = PATH) {
  let data;
  await seed(async (f) => { data = (await getDoc(doc(f, path))).data(); });
  return data;
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-engchunks-usage',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host, port },
  });
});
beforeEach(async () => {
  await env.clearFirestore();
  await seed(async (f) => {
    await setDoc(doc(f, 'users/admin1'), { displayName: 'Admin', email: 'admin@example.com', photoUrl: null, role: 'admin', totalXp: 0, weeklyXp: 0, weekId: '2026-W52', streak: 0, updatedAt: 1 });
  });
});
after(async () => { await env.cleanup(); });

describe('việc 103: ai được đọc, ghi, xoá', () => {
  test('việc 103, AC-15: chủ tài khoản đọc được khi chưa có bộ đếm', async () => {
    const snap = await assertSucceeds(getDoc(mine()));
    assert.equal(snap.exists(), false);
  });
  test('việc 103, AC-15: chủ tài khoản đọc được bộ đếm của mình', async () => {
    const seeded = usage(7);
    await seedUsage(seeded);
    const snap = await assertSucceeds(getDoc(mine()));
    assert.deepEqual(snap.data(), seeded);
  });
  test('việc 103, AC-15: chủ tài khoản đọc được bộ đếm của ngày cũ', async () => {
    await seedUsage(usage(30, yesterday()));
    await assertSucceeds(getDoc(mine()));
  });

  for (const [label, uid] of strangers) {
    test(`việc 103, AC-15: ${label} không đọc được bộ đếm, có hay chưa`, async () => {
      await assertFails(getDoc(doc(db(uid), PATH)));
      await seedUsage(usage(5));
      await assertFails(getDoc(doc(db(uid), PATH)));
    });
    test(`việc 103, AC-15: ${label} không tạo được bộ đếm hộ`, async () => {
      await assertFails(setDoc(doc(db(uid), PATH), usage(1)));
    });
    test(`việc 103, AC-15: ${label} không tăng hay đặt lại được bộ đếm`, async () => {
      await seedUsage(usage(5));
      await assertFails(setDoc(doc(db(uid), PATH), usage(6)));
      await assertFails(updateDoc(doc(db(uid), PATH), { used: 6 }));
      await seedUsage(usage(30, yesterday()));
      await assertFails(setDoc(doc(db(uid), PATH), usage(1)));
    });
  }

  test('việc 103, AC-15: admin đã được seed đúng (đọc được hồ sơ người khác) nhưng không đọc được bộ đếm', async () => {
    await seed((f) => setDoc(doc(f, 'users/u1'), { displayName: 'Sơn', role: 'learner' }));
    await seedUsage(usage(5));
    await assertSucceeds(getDoc(doc(db('admin1'), 'users/u1')));
    await assertFails(getDoc(doc(db('admin1'), PATH)));
  });
  test('việc 103, AC-15: không ai xoá được bộ đếm', async () => {
    await seedUsage(usage(5));
    for (const uid of ['u1', 'u2', 'admin1', null]) {
      await assertFails(deleteDoc(doc(db(uid), PATH)));
    }
  });
  test('việc 103, AC-15: chủ tài khoản không xoá được bộ đếm của ngày cũ', async () => {
    await seedUsage(usage(30, yesterday()));
    await assertFails(deleteDoc(mine()));
  });
});

describe('việc 103: tạo mới', () => {
  test('việc 103, AC-2: tạo used 1 của hôm nay thì được', async () => {
    await assertSucceeds(setDoc(mine(), usage(1)));
  });
  for (const used of [0, -1, 2, 30, 31]) {
    test(`việc 103, AC-17: tạo mới với used ${used} bị từ chối`, async () => {
      await assertFails(setDoc(mine(), usage(used)));
    });
  }
  test('việc 103, AC-11: tạo bộ đếm ghi hôm qua bị từ chối', async () => {
    await assertFails(setDoc(mine(), usage(1, yesterday())));
  });
  test('việc 103, AC-11: tạo bộ đếm ghi ngày mai bị từ chối', async () => {
    await assertFails(setDoc(mine(), usage(1, tomorrow())));
  });
});

describe('việc 103: cùng ngày', () => {
  for (const old of [1, 5, 29]) {
    test(`việc 103, AC-17: từ ${old} tăng đúng 1 thì được`, async () => {
      await seedUsage(usage(old));
      await assertSucceeds(setDoc(mine(), usage(old + 1)));
    });
  }
  test('việc 103, AC-17: tạo rồi tăng liên tiếp qua rules', async () => {
    await assertSucceeds(setDoc(mine(), usage(1)));
    await assertSucceeds(setDoc(mine(), usage(2)));
    await assertSucceeds(setDoc(mine(), usage(3)));
  });
  test('việc 103, AC-17: giữ nguyên số cũ bị từ chối', async () => {
    await seedUsage(usage(5));
    await assertFails(setDoc(mine(), usage(5)));
  });
  test('việc 103, AC-17: giảm số bị từ chối', async () => {
    await seedUsage(usage(5));
    await assertFails(setDoc(mine(), usage(4)));
    await assertFails(setDoc(mine(), usage(1)));
    await assertFails(setDoc(mine(), usage(0)));
  });
  test('việc 103, AC-17: nhảy cóc 2 bị từ chối', async () => {
    await seedUsage(usage(5));
    await assertFails(setDoc(mine(), usage(7)));
  });
  test('việc 103, AC-16: lượt thứ 31 bị từ chối', async () => {
    await seedUsage(usage(30));
    await assertFails(setDoc(mine(), usage(31)));
    await assertFails(updateDoc(mine(), { used: 31 }));
  });
  test('việc 103, AC-4: đã 30 thì máy khác hay cài lại cũng không đặt lại được về 1', async () => {
    await seedUsage(usage(30));
    await assertFails(setDoc(mine(), usage(1)));
    assert.equal((await stored()).used, 30);
  });
});

describe('việc 103: sang ngày mới', () => {
  for (const old of [1, 5, 30]) {
    test(`việc 103, AC-2: ngày cũ used ${old} thì hôm nay ghi used 1 được`, async () => {
      await seedUsage(usage(old, yesterday()));
      await assertSucceeds(setDoc(mine(), usage(1)));
    });
  }
  test('việc 103, AC-2: bộ đếm của nhiều ngày trước cũng đếm lại từ 1', async () => {
    await seedUsage(usage(30, vnDay(-400)));
    await assertSucceeds(setDoc(mine(), usage(1)));
  });
  test('việc 103, AC-17: ngày mới ghi used 2 hoặc số cũ cộng 1 bị từ chối', async () => {
    await seedUsage(usage(5, yesterday()));
    await assertFails(setDoc(mine(), usage(2)));
    await assertFails(setDoc(mine(), usage(6)));
    await assertFails(setDoc(mine(), usage(5)));
    await assertFails(setDoc(mine(), usage(0)));
  });
});

describe('việc 103: ngày không phải hôm nay', () => {
  for (const [label, offset] of [['hôm qua', -1], ['ngày mai', 1]]) {
    test(`việc 103, AC-11: bộ đếm đang ghi ${label} thì không ghi tiếp vào ${label} được`, async () => {
      await seedUsage(usage(5, vnDay(offset)));
      await assertFails(setDoc(mine(), usage(6, vnDay(offset))));
      await assertFails(updateDoc(mine(), { used: 6 }));
      await assertFails(setDoc(mine(), usage(1, vnDay(offset))));
    });
    test(`việc 103, AC-11: bộ đếm hôm nay không chuyển sang ${label} được`, async () => {
      await seedUsage(usage(5));
      await assertFails(setDoc(mine(), usage(1, vnDay(offset))));
      await assertFails(setDoc(mine(), usage(6, vnDay(offset))));
    });
  }
});

describe('việc 103: đúng hai trường, đúng kiểu', () => {
  const bad = [
    ['trường lạ', () => ({ ...usage(6), word: 'chill out' })],
    ['thiếu day', () => ({ used: 6 })],
    ['thiếu used', () => ({ day: today() })],
    ['tài liệu rỗng', () => ({})],
    ['used là chuỗi', () => usage('6')],
    ['used là số lẻ', () => usage(6.5)],
    ['used null', () => usage(null)],
    ['used boolean', () => usage(true)],
    ['day là số', () => usage(6, 20270101)],
    ['day null', () => usage(6, null)],
    ['day thiếu số 0', () => usage(6, '2027-1-1')],
    ['day không có thật', () => usage(6, '2027-99-99')],
    ['day rỗng', () => usage(6, '')],
    ['day kèm giờ', () => usage(6, `${today()}T00:00:00`)],
  ];
  // khi tạo mới used đúng phải là 1, nên thay 6 bằng 1 để chỉ còn một chỗ sai
  const asCreate = (data) => {
    if (data.used === 6) return { ...data, used: 1 };
    if (data.used === '6') return { ...data, used: '1' };
    if (data.used === 6.5) return { ...data, used: 1.5 };
    return data;
  };

  for (const [label, make] of bad) {
    test(`việc 103, AC-16: tạo mới với ${label} bị từ chối`, async () => {
      await assertFails(setDoc(mine(), asCreate(make())));
    });
    test(`việc 103, AC-16: ghi đè bộ đếm hôm nay với ${label} bị từ chối`, async () => {
      await seedUsage(usage(5));
      await assertFails(setDoc(mine(), make()));
    });
  }
  test('việc 103, AC-16: thêm trường lạ bằng updateDoc khi tăng lượt bị từ chối', async () => {
    await seedUsage(usage(5));
    await assertFails(updateDoc(mine(), { used: 6, word: 'chill out' }));
  });
});

describe('việc 103: tài liệu khác trong usage', () => {
  for (const name of ['other', 'ai2', 'AI']) {
    const path = `users/u1/usage/${name}`;
    test(`việc 103, AC-18: usage/${name} không ai đọc, ghi, xoá được`, async () => {
      for (const uid of ['u1', 'u2', 'admin1', null]) {
        await assertFails(getDoc(doc(db(uid), path)));
        await assertFails(setDoc(doc(db(uid), path), usage(1)));
      }
      await seedUsage(usage(5), path);
      for (const uid of ['u1', 'u2', 'admin1', null]) {
        await assertFails(getDoc(doc(db(uid), path)));
        await assertFails(setDoc(doc(db(uid), path), usage(6)));
        await assertFails(deleteDoc(doc(db(uid), path)));
      }
    });
  }
});

describe('việc 103: nhiều lượt cùng lúc', () => {
  /** Một lượt từ một máy riêng: true nếu đã ghi, false nếu thấy hết lượt; ném lỗi nếu giao dịch thua. */
  const takeTurn = () => {
    const f = db('u1');
    const ref = doc(f, PATH);
    return runTransaction(f, async (t) => {
      const old = (await t.get(ref)).data();
      const used = old && old.day === today() ? old.used : 0;
      if (used >= 30) return false;
      t.set(ref, usage(used + 1));
      return true;
    });
  };
  const race = async (n) => {
    const results = await Promise.allSettled(Array.from({ length: n }, takeTurn));
    return results.filter((r) => r.status === 'fulfilled' && r.value === true).length;
  };

  for (const [label, start, makeSeed] of [
    ['chưa có bộ đếm', 0, null],
    ['đang là 5', 5, () => usage(5)],
    ['bộ đếm của hôm qua', 0, () => usage(30, yesterday())],
  ]) {
    test(`việc 103, AC-5: ${label}, số cuối bằng đúng số giao dịch thành công`, async () => {
      if (makeSeed) await seedUsage(makeSeed());
      const succeeded = await race(5);
      assert.ok(succeeded >= 1, 'phải có ít nhất một lượt được ghi');
      const end = await stored();
      assert.equal(end.used, start + succeeded);
      assert.equal(end.day, today());
    });
  }
  test('việc 103, AC-3: đã 30 thì giao dịch chỉ đọc vẫn xong, không bị báo là từ chối', async () => {
    await seedUsage(usage(30));
    assert.equal(await assertSucceeds(takeTurn()), false);
    assert.equal((await stored()).used, 30);
  });
  test('việc 103, AC-5: đang là 29 mà hai lượt cùng lúc thì đúng một lượt được ghi', async () => {
    await seedUsage(usage(29));
    assert.equal(await race(2), 1);
    assert.equal((await stored()).used, 30);
  });
});
