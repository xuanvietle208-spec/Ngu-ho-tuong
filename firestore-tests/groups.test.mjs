// Kiểm tra firestore.rules phần quản lý nhóm online: đổi tên, mời thành viên ra, xóa nhóm.
//
// Chạy (cần Node.js và Java):
//   cd firestore-tests
//   npm install
//   npm test
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, updateDoc, deleteDoc, writeBatch, serverTimestamp } from 'firebase/firestore';
import { readFileSync } from 'fs';

const env = await initializeTestEnvironment({
  projectId: 'demo-groups',
  firestore: { rules: readFileSync('../firestore.rules', 'utf8'), host: '127.0.0.1', port: 8080 },
});
let pass = 0, failed = 0;
async function t(name, fn) {
  try { await fn(); pass++; console.log('  ok   ' + name); }
  catch (e) { failed++; console.log('  FAIL ' + name + ' -> ' + String(e.message).split('\n')[0]); }
}

const G = 'sharedGroups/g1';
// Dựng dữ liệu mẫu bỏ qua Rules: an là chủ nhóm, binh và chi là thành viên.
async function seed() {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, G), { name: 'Nhóm phòng', ownerUid: 'an', memberUids: ['an', 'binh', 'chi'], createdAt: new Date() });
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

const an = env.authenticatedContext('an').firestore();
const binh = env.authenticatedContext('binh').firestore();
const anon = env.unauthenticatedContext().firestore();

console.log('Đổi tên nhóm');
await seed();
await t('chủ nhóm đổi tên', () => assertSucceeds(updateDoc(doc(an, G), { name: 'Phòng 302' })));
await t('thành viên không đổi được tên', () => assertFails(updateDoc(doc(binh, G), { name: 'Của Bình' })));
await t('chưa đăng nhập không đổi được', () => assertFails(updateDoc(doc(anon, G), { name: 'X' })));
await t('tên rỗng bị từ chối', () => assertFails(updateDoc(doc(an, G), { name: '   ' })));
await t('tên quá 100 ký tự bị từ chối', () => assertFails(updateDoc(doc(an, G), { name: 'a'.repeat(101) })));
await t('không đổi kèm trường khác', () => assertFails(updateDoc(doc(an, G), { name: 'Y', ownerUid: 'binh' })));

console.log('Mời thành viên ra');
await seed();
await t('thành viên không mời được người khác ra', () => assertFails(updateDoc(doc(binh, G), {
  memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh', 'chi'],
})));
await t('không mời chủ nhóm ra', () => assertFails(updateDoc(doc(an, G), {
  memberUids: ['binh', 'chi'], ledgerUids: ['an', 'binh', 'chi'],
})));
await t('không mời hai người cùng lúc', () => assertFails(updateDoc(doc(an, G), {
  memberUids: ['an'], ledgerUids: ['an', 'binh', 'chi'],
})));
await t('phải giữ người bị mời trong ledgerUids', () => assertFails(updateDoc(doc(an, G), {
  memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh'],
})));
await t('không lén thêm người mới', () => assertFails(updateDoc(doc(an, G), {
  memberUids: ['an', 'binh', 'dung'], ledgerUids: ['an', 'binh', 'chi'],
})));
await t('chủ nhóm mời chi ra', () => assertSucceeds(updateDoc(doc(an, G), {
  memberUids: ['an', 'binh'], ledgerUids: ['an', 'binh', 'chi'],
})));
await t('chi không còn đọc được nhóm', () => assertFails(getDoc(doc(env.authenticatedContext('chi').firestore(), G))));

console.log('Xóa nhóm');
await seed();
await t('thành viên không xóa được khoản chi', () => assertFails(deleteDoc(doc(binh, G + '/expenses/e1'))));
await t('thành viên không xóa được nhóm', () => assertFails(deleteDoc(doc(binh, G))));
await t('chưa đăng nhập không xóa được', () => assertFails(deleteDoc(doc(anon, G))));
await t('chủ nhóm đánh dấu đang xóa trước khi xóa', () => assertSucceeds(updateDoc(doc(an, G), { deletingAt: serverTimestamp() })));
await t('chủ nhóm xóa dữ liệu con sau khi đánh dấu', async () => {
  const batch = writeBatch(an);
  batch.delete(doc(an, G + '/expenses/e1'));
  batch.delete(doc(an, G + '/payments/chi_0'));
  batch.delete(doc(an, G + '/names/binh'));
  batch.delete(doc(an, 'groupInvites/ABC123'));
  await assertSucceeds(batch.commit());
});
await t('chủ nhóm xóa nhóm sau cùng', () => assertSucceeds(deleteDoc(doc(an, G))));

console.log('Quy tắc cũ vẫn giữ');
await seed();
await t('thành viên vẫn tự rời nhóm được', () => assertSucceeds(updateDoc(doc(binh, G), {
  memberUids: ['an', 'chi'], ledgerUids: ['an', 'binh', 'chi'],
})));
await t('chủ nhóm vẫn không tự rời được', () => assertFails(updateDoc(doc(an, G), {
  memberUids: ['binh', 'chi'], ledgerUids: ['an', 'binh', 'chi'],
})));

console.log(`\n${pass} đạt, ${failed} lỗi`);
await env.cleanup();
process.exit(failed ? 1 : 0);
