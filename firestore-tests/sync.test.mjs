// Kiểm tra firestore.rules cho các truy vấn đồng bộ tăng dần sổ nhóm (OnlineExpenseRepository.ledger):
// lọc theo createdAt/voidedAt/resolvedAt từ một mốc, đếm count(), và đọc ledgerRev của nhóm.
//
// Chạy (cần Node.js và Java):
//   cd firestore-tests
//   npm install
//   npm test
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, getDocs, collection, query, where, getCountFromServer, Timestamp } from 'firebase/firestore';
import { readFileSync } from 'fs';

const env = await initializeTestEnvironment({
  projectId: 'demo-sync',
  firestore: { rules: readFileSync('../firestore.rules', 'utf8'), host: '127.0.0.1', port: 8080 },
});
let pass = 0, failed = 0;
async function t(name, fn) {
  try { await fn(); pass++; console.log('  ok   ' + name); }
  catch (e) { failed++; console.log('  FAIL ' + name + ' -> ' + String(e.message).split('\n')[0]); }
}

const G = 'sharedGroups/g1';
const old = Timestamp.fromMillis(1_000_000);
const mark = Timestamp.fromMillis(2_000_000);
const late = Timestamp.fromMillis(3_000_000);

await env.clearFirestore();
await env.withSecurityRulesDisabled(async (ctx) => {
  const db = ctx.firestore();
  await setDoc(doc(db, G), { name: 'Nhóm', ownerUid: 'an', memberUids: ['an', 'binh'], ledgerRev: 4, createdAt: old });
  const expense = { amount: 10, paidBy: 'an', participants: ['an', 'binh'], author: 'an' };
  await setDoc(doc(db, G + '/expenses/cu'), { ...expense, title: 'Cũ', createdAt: old });
  await setDoc(doc(db, G + '/expenses/huy'), { ...expense, title: 'Hủy sau mốc', createdAt: old, voidedAt: late });
  await setDoc(doc(db, G + '/expenses/moi'), { ...expense, title: 'Mới', createdAt: late });
  await setDoc(doc(db, G + '/payments/binh_0'), {
    sender: 'binh', receiver: 'an', amount: 5, seq: 0, status: 'confirmed', createdAt: old, resolvedAt: late,
  });
});

const an = env.authenticatedContext('an').firestore();
const la = env.authenticatedContext('la').firestore();
const expenses = (db) => collection(db, G + '/expenses');
const payments = (db) => collection(db, G + '/payments');
const ids = (snap) => snap.docs.map((d) => d.id).sort().join(',');

console.log('Thành viên');
await t('đọc khoản chi tạo từ mốc', async () => {
  const snap = await assertSucceeds(getDocs(query(expenses(an), where('createdAt', '>=', mark))));
  if (ids(snap) !== 'moi') throw new Error(ids(snap));
});
await t('đọc khoản chi bị hủy từ mốc', async () => {
  const snap = await assertSucceeds(getDocs(query(expenses(an), where('voidedAt', '>=', mark))));
  if (ids(snap) !== 'huy') throw new Error(ids(snap));
});
await t('đọc thanh toán đổi trạng thái từ mốc', async () => {
  const snap = await assertSucceeds(getDocs(query(payments(an), where('resolvedAt', '>=', mark))));
  if (ids(snap) !== 'binh_0') throw new Error(ids(snap));
});
await t('đếm khoản chi trên máy chủ', async () => {
  const snap = await assertSucceeds(getCountFromServer(expenses(an)));
  if (snap.data().count !== 3) throw new Error(String(snap.data().count));
});
await t('đếm thanh toán trên máy chủ', () => assertSucceeds(getCountFromServer(payments(an))));
await t('đọc ledgerRev của nhóm', async () => {
  const snap = await assertSucceeds(getDoc(doc(an, G)));
  if (snap.get('ledgerRev') !== 4) throw new Error(String(snap.get('ledgerRev')));
});

console.log('Người ngoài nhóm');
await t('không đọc phần thay đổi', () => assertFails(getDocs(query(expenses(la), where('createdAt', '>=', mark)))));
await t('không đếm được khoản chi', () => assertFails(getCountFromServer(expenses(la))));
await t('không đếm được thanh toán', () => assertFails(getCountFromServer(payments(la))));

console.log(`\n${pass} đạt, ${failed} lỗi`);
await env.cleanup();
process.exit(failed ? 1 : 0);
