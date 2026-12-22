// Kiểm tra firestore.rules: bộ đếm sổ (ledgerRev), hủy khoản chi khi có người đã rời nhóm,
// và đánh dấu nhóm đang xóa (deletingAt).
//
// Chạy (cần Node.js và Java):
//   cd firestore-tests
//   npm install
//   npm test
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, updateDoc, deleteDoc, writeBatch, increment, serverTimestamp } from 'firebase/firestore';
import { readFileSync } from 'fs';

const env = await initializeTestEnvironment({
  projectId: 'demo-ledger',
  firestore: { rules: readFileSync('../firestore.rules', 'utf8'), host: '127.0.0.1', port: 8080 },
});
let pass = 0, failed = 0;
async function t(name, fn) {
  try { await fn(); pass++; console.log('  ok   ' + name); }
  catch (e) { failed++; console.log('  FAIL ' + name + ' -> ' + String(e.message).split('\n')[0]); }
}

const G = 'sharedGroups/g1';
// an là chủ nhóm; binh và chi là thành viên. e1: binh trả 60.000, chia cho binh và chi.
async function seed(groupExtra = {}) {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, G), {
      name: 'Nhóm phòng', ownerUid: 'an', memberUids: ['an', 'binh', 'chi'], createdAt: new Date(), ...groupExtra,
    });
    await setDoc(doc(db, G + '/names/binh'), { name: 'Bình' });
    await setDoc(doc(db, G + '/expenses/e1'), {
      title: 'Ăn trưa', amount: 60000, paidBy: 'binh', participants: ['binh', 'chi'], author: 'binh', createdAt: new Date(),
    });
    await setDoc(doc(db, G + '/payments/chi_0'), {
      sender: 'chi', receiver: 'binh', amount: 30000, seq: 0, status: 'confirmed', createdAt: new Date(),
    });
    await setDoc(doc(db, 'groupInvites/ABC123'), { groupId: 'g1', ownerUid: 'an', createdAt: new Date() });
  });
}

const as = (uid) => env.authenticatedContext(uid).firestore();
const an = as('an'), binh = as('binh'), chi = as('chi'), dung = as('dung');

const expenseDoc = (extra = {}) => ({
  title: 'Cà phê', amount: 40000, paidBy: 'binh', participants: ['binh', 'chi'], author: 'binh',
  createdAt: serverTimestamp(), ...extra,
});
// Ghi một khoản chi kèm (hoặc không kèm) tăng bộ đếm sổ trong cùng một lô, giống giao dịch của app.
function addExpense(db, { by = 'binh', id = 'e2', bump = 1, extra = {} } = {}) {
  const b = writeBatch(db);
  b.set(doc(db, G + '/expenses/' + id), expenseDoc({ author: by, ...extra }));
  if (bump) b.update(doc(db, G), { ledgerRev: increment(bump) });
  return b.commit();
}
function voidExpense(db, { id = 'e1', bump = 1 } = {}) {
  const b = writeBatch(db);
  b.update(doc(db, G + '/expenses/' + id), { voidedAt: serverTimestamp() });
  if (bump) b.update(doc(db, G), { ledgerRev: increment(bump) });
  return b.commit();
}
function addPayment(db, { bump = 1 } = {}) {
  const b = writeBatch(db);
  b.set(doc(db, G + '/payments/chi_1'), {
    sender: 'chi', receiver: 'binh', amount: 10000, seq: 1, status: 'pending', createdAt: serverTimestamp(),
  });
  if (bump) b.update(doc(db, G), { ledgerRev: increment(bump) });
  return b.commit();
}
function resolvePayment(db, { bump = 1 } = {}) {
  const b = writeBatch(db);
  b.update(doc(db, G + '/payments/chi_1'), { status: 'confirmed', resolvedAt: serverTimestamp() });
  if (bump) b.update(doc(db, G), { ledgerRev: increment(bump) });
  return b.commit();
}

console.log('Bộ đếm sổ: khoản chi');
await seed();
await t('thành viên ghi khoản chi kèm tăng bộ đếm', () => assertSucceeds(addExpense(binh)));
await seed();
await t('ghi khoản chi mà không tăng bộ đếm bị từ chối', () => assertFails(addExpense(binh, { bump: 0 })));
await seed();
await t('tăng bộ đếm quá 1 bị từ chối', () => assertFails(addExpense(binh, { bump: 2 })));
await seed({ ledgerRev: 5 });
await t('bộ đếm đã có giá trị: tăng đúng 1 thì được', () => assertSucceeds(addExpense(binh)));
await seed();
await t('người ngoài nhóm không ghi được', () => assertFails(addExpense(dung, { by: 'dung' })));

console.log('Chia theo số tiền');
// Khoản chi mẫu 40.000 chia cho binh và chi
const withShares = (shares, extra = {}) => addExpense(binh, { extra: { shares, ...extra } });
await seed();
await t('các phần cộng đúng khoản chi', () => assertSucceeds(withShares({ binh: 25000, chi: 15000 })));
await seed();
await t('các phần thiếu bị từ chối', () => assertFails(withShares({ binh: 25000, chi: 14999 })));
await t('các phần vượt bị từ chối', () => assertFails(withShares({ binh: 25000, chi: 15001 })));
await t('thiếu phần của một người bị từ chối', () => assertFails(withShares({ binh: 40000 })));
await t('phần của người không cùng chia bị từ chối', () => assertFails(withShares({ binh: 20000, an: 20000 })));
await t('thừa người bị từ chối', () => assertFails(withShares({ binh: 20000, chi: 10000, an: 10000 })));
await t('phần âm bị từ chối', () => assertFails(withShares({ binh: 50000, chi: -10000 })));
await t('phần bằng 0 bị từ chối', () => assertFails(withShares({ binh: 40000, chi: 0 })));
await t('phần lẻ bị từ chối', () => assertFails(withShares({ binh: 20000.5, chi: 19999.5 })));
await t('phần là chữ bị từ chối', () => assertFails(withShares({ binh: 40000, chi: 'x' })));
await t('phần quá lớn không bù được cho phần sai', async () => {
  await assertFails(withShares({ binh: 1000000000040000, chi: 'x' }));
  await assertFails(withShares({ binh: 1000000000040000, chi: -1 }));
});
await t('không phải bảng thì bị từ chối', () => assertFails(withShares([25000, 15000])));
await t('bảng rỗng bị từ chối', () => assertFails(withShares({})));
const many = (n) => {
  const ids = ['an', 'binh', 'chi', ...Array.from({ length: 30 }, (_, i) => 'm' + i)].slice(0, n);
  return [ids, { participants: ids, amount: n * 1000, categoryId: 'food' }, Object.fromEntries(ids.map((id) => [id, 1000]))];
};
for (const [n, ok] of [[15, true], [16, false]]) {
  const [ids, extra, shares] = many(n);
  await seed({ memberUids: ids });
  await t(`${n} người ${ok ? 'thì được' : 'bị từ chối'}`, () => (ok ? assertSucceeds : assertFails)(withShares(shares, extra)));
}
await t('16 người chia đều vẫn được', () => assertSucceeds(addExpense(binh, { extra: many(16)[1] })));
await seed();
await withShares({ binh: 25000, chi: 15000 });
await t('không sửa được phần đã ghi', () => assertFails((() => {
  const b = writeBatch(binh);
  b.update(doc(binh, G + '/expenses/e2'), { shares: { binh: 1, chi: 39999 }, voidedAt: serverTimestamp() });
  b.update(doc(binh, G), { ledgerRev: increment(1) });
  return b.commit();
})()));
await t('hủy được khoản chia theo số tiền', () => assertSucceeds(voidExpense(binh, { id: 'e2' })));

console.log('Bộ đếm sổ: tự tăng bộ đếm');
await seed();
await t('thành viên tăng bộ đếm đúng 1', () => assertSucceeds(updateDoc(doc(binh, G), { ledgerRev: increment(1) })));
await seed();
await t('không tăng quá 1', () => assertFails(updateDoc(doc(binh, G), { ledgerRev: increment(3) })));
await t('không đặt lùi về 0', () => assertFails(updateDoc(doc(binh, G), { ledgerRev: 0 })));
await t('người ngoài nhóm không tăng được', () => assertFails(updateDoc(doc(dung, G), { ledgerRev: increment(1) })));
await t('không đổi kèm trường khác', () => assertFails(updateDoc(doc(binh, G), { ledgerRev: increment(1), name: 'X' })));

console.log('Bộ đếm sổ: thanh toán');
await seed();
await t('ghi thanh toán kèm tăng bộ đếm', () => assertSucceeds(addPayment(chi)));
await seed();
await t('ghi thanh toán không tăng bộ đếm bị từ chối', () => assertFails(addPayment(chi, { bump: 0 })));
await seed();
await addPayment(chi);
await t('xác nhận thanh toán kèm tăng bộ đếm', () => assertSucceeds(resolvePayment(binh)));
await seed();
await addPayment(chi);
await t('xác nhận thanh toán không tăng bộ đếm bị từ chối', () => assertFails(resolvePayment(binh, { bump: 0 })));

console.log('Hủy khoản chi');
await seed();
await t('người ghi hủy khoản chi kèm tăng bộ đếm', () => assertSucceeds(voidExpense(binh)));
await seed();
await t('hủy khoản chi không tăng bộ đếm bị từ chối', () => assertFails(voidExpense(binh, { bump: 0 })));
await seed();
await t('thành viên khác không hủy được', () => assertFails(voidExpense(chi)));
await seed();
await t('chủ nhóm hủy được khoản chi của thành viên', () => assertSucceeds(voidExpense(an)));
await t('khoản đã hủy thì chủ nhóm không hủy lại', () => assertFails(voidExpense(an)));
await seed();
await t('chủ nhóm hủy mà không tăng bộ đếm bị từ chối', () => assertFails(voidExpense(an, { bump: 0 })));
await t('chủ nhóm không sửa được số tiền khoản chi', () => assertFails((() => {
  const b = writeBatch(an);
  b.update(doc(an, G + '/expenses/e1'), { voidedAt: serverTimestamp(), amount: 1 });
  b.update(doc(an, G), { ledgerRev: increment(1) });
  return b.commit();
})()));
await seed({ memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh', 'chi'] });
await t('chi đã rời nhóm: chủ nhóm cũng không hủy được', () => assertFails(voidExpense(an)));
await seed({ deletingAt: new Date() });
await t('nhóm đang xóa: chủ nhóm không hủy được', () => assertFails(voidExpense(an)));
await seed({ memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh', 'chi'] });
await t('chi đã rời nhóm: không hủy được khoản chi có chi', () => assertFails(voidExpense(binh)));
await seed({ memberUids: ['an', 'chi'], ledgerUids: ['an', 'binh', 'chi'] });
await t('người trả đã rời nhóm: không hủy được khoản chi đó', () => assertFails(voidExpense(binh)));
await seed({ memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh', 'chi'] });
await t('khoản chi không liên quan người đã rời vẫn hủy được', async () => {
  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), G + '/expenses/e9'), {
      title: 'Riêng', amount: 1000, paidBy: 'binh', participants: ['binh'], author: 'binh', createdAt: new Date(),
    });
  });
  await assertSucceeds(voidExpense(binh, { id: 'e9' }));
});

console.log('Mời ra rồi ghi chen khoản chi');
await seed({ memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh', 'chi'] });
await t('sau khi chi bị mời ra, không ghi được khoản chi có chi', () => assertFails(addExpense(binh)));

console.log('Đánh dấu đang xóa');
await seed();
await t('chủ nhóm đánh dấu đang xóa', () => assertSucceeds(updateDoc(doc(an, G), { deletingAt: serverTimestamp() })));
await seed();
await t('thành viên không đánh dấu được', () => assertFails(updateDoc(doc(binh, G), { deletingAt: serverTimestamp() })));
// Date hiện tại có thể trùng request.time tới mili giây trên emulator.
await t('từ chối mốc thời gian không khớp máy chủ', () => assertFails(updateDoc(doc(an, G), { deletingAt: new Date(0) })));
await t('không đánh dấu kèm trường khác', () => assertFails(updateDoc(doc(an, G), { deletingAt: serverTimestamp(), name: 'Y' })));
await seed({ deletingAt: new Date() });
await t('đã đánh dấu thì không đánh dấu lại', () => assertFails(updateDoc(doc(an, G), { deletingAt: serverTimestamp() })));

console.log('Nhóm đang xóa dở không ghi thêm');
await seed({ deletingAt: new Date() });
await t('không ghi thêm khoản chi', () => assertFails(addExpense(binh)));
await t('không ghi thêm thanh toán', () => assertFails(addPayment(chi)));
await t('không đổi tên hiển thị', () => assertFails(setDoc(doc(binh, G + '/names/binh'), { name: 'Bình 2' })));
await t('không tăng bộ đếm', () => assertFails(updateDoc(doc(binh, G), { ledgerRev: increment(1) })));
await t('không đổi tên nhóm', () => assertFails(updateDoc(doc(an, G), { name: 'Đổi' })));
await t('không mời ai ra', () => assertFails(updateDoc(doc(an, G), {
  memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh', 'chi'],
})));

console.log('Xóa nhóm');
await seed();
await t('chưa đánh dấu: chủ nhóm không xóa được khoản chi', () => assertFails(deleteDoc(doc(an, G + '/expenses/e1'))));
await t('chưa đánh dấu: chủ nhóm không xóa được thanh toán', () => assertFails(deleteDoc(doc(an, G + '/payments/chi_0'))));
await t('chưa đánh dấu: chủ nhóm không xóa được nhóm', () => assertFails(deleteDoc(doc(an, G))));
await updateDoc(doc(an, G), { deletingAt: serverTimestamp() });
await t('đã đánh dấu: thành viên vẫn không xóa được gì', () => assertFails(deleteDoc(doc(binh, G + '/expenses/e1'))));
await t('đã đánh dấu: thành viên không xóa được nhóm', () => assertFails(deleteDoc(doc(binh, G))));
await t('đã đánh dấu: chủ nhóm xóa dữ liệu con', async () => {
  const b = writeBatch(an);
  b.delete(doc(an, G + '/expenses/e1'));
  b.delete(doc(an, G + '/payments/chi_0'));
  b.delete(doc(an, G + '/names/binh'));
  b.delete(doc(an, 'groupInvites/ABC123'));
  await assertSucceeds(b.commit());
});
await t('đã đánh dấu: chủ nhóm xóa nhóm sau cùng', () => assertSucceeds(deleteDoc(doc(an, G))));

console.log('Xóa nhóm bị gián đoạn rồi làm tiếp');
await seed({ deletingAt: new Date() });
await env.withSecurityRulesDisabled(async (ctx) => {
  // Lần trước mới xóa được khoản chi thì dừng
  await deleteDoc(doc(ctx.firestore(), G + '/expenses/e1'));
});
await t('làm tiếp: xóa phần còn lại', async () => {
  const b = writeBatch(an);
  b.delete(doc(an, G + '/payments/chi_0'));
  b.delete(doc(an, G + '/names/binh'));
  b.delete(doc(an, 'groupInvites/ABC123'));
  await assertSucceeds(b.commit());
});
await t('làm tiếp: xóa nhóm', () => assertSucceeds(deleteDoc(doc(an, G))));

console.log(`\n${pass} đạt, ${failed} lỗi`);
await env.cleanup();
process.exit(failed ? 1 : 0);
