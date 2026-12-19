// Kiểm tra firestore.rules phần quản lý nhóm online: đổi tên, mời thành viên ra, xóa nhóm.
//
// Chạy (cần Node.js và Java):
//   cd firestore-tests
//   npm install
//   npm test
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, updateDoc, deleteDoc, writeBatch, serverTimestamp, deleteField } from 'firebase/firestore';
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

console.log('Nhóm đang xóa: không mời, không nhận yêu cầu, không duyệt');
const dung = env.authenticatedContext('dung').firestore();
// Dựng nhóm có sẵn một mã mời đã có người xin vào; deleting = true thì nhóm đã được đánh dấu đang xóa.
async function seedInvite(deleting) {
  await seed();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'groupInvites/REQ111'), {
      groupId: 'g1', ownerUid: 'an', createdAt: new Date(), requesterUid: 'dung', requesterName: 'Dũng',
    });
    await setDoc(doc(db, 'groupInvites/OPEN22'), { groupId: 'g1', ownerUid: 'an', createdAt: new Date() });
    await updateDoc(doc(db, G), { activeInviteCode: 'REQ111' });
    if (deleting) await updateDoc(doc(db, G), { deletingAt: new Date() });
  });
}
async function approveBatch() {
  const batch = writeBatch(an);
  batch.update(doc(an, G), {
    memberUids: ['an', 'binh', 'chi', 'dung'], lastInviteCode: 'REQ111', activeInviteCode: deleteField(),
  });
  batch.delete(doc(an, 'groupInvites/REQ111'));
  return batch.commit();
}
function newInvite() {
  const batch = writeBatch(an);
  batch.set(doc(an, 'groupInvites/NEW333'), { groupId: 'g1', ownerUid: 'an', createdAt: serverTimestamp() });
  batch.update(doc(an, G), { activeInviteCode: 'NEW333' });
  return batch.commit();
}

await seedInvite(false);
await t('đối chứng: nhóm bình thường tạo được mã mới', async () => {
  await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), G), { activeInviteCode: deleteField() }));
  await assertSucceeds(newInvite());
});
await seedInvite(false);
await t('đối chứng: nhóm bình thường nhận được yêu cầu vào', () =>
  assertSucceeds(updateDoc(doc(dung, 'groupInvites/OPEN22'), { requesterUid: 'dung', requesterName: 'Dũng' })));
await seedInvite(false);
await t('đối chứng: nhóm bình thường duyệt được thành viên', () => assertSucceeds(approveBatch()));

await seedInvite(true);
await t('nhóm đang xóa: không tạo được mã mời mới', async () => {
  await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), G), { activeInviteCode: deleteField() }));
  await assertFails(newInvite());
});
await t('nhóm đang xóa: không tạo được mã mời dù không gắn vào nhóm', () =>
  assertFails(setDoc(doc(an, 'groupInvites/NEW444'), { groupId: 'g1', ownerUid: 'an', createdAt: serverTimestamp() })));
await seedInvite(true);
await t('nhóm đang xóa: mã cũ không nhận thêm yêu cầu vào', () =>
  assertFails(updateDoc(doc(dung, 'groupInvites/OPEN22'), { requesterUid: 'dung', requesterName: 'Dũng' })));
await t('nhóm đang xóa: không duyệt được thành viên', () => assertFails(approveBatch()));
await t('nhóm đang xóa: không gắn mã mời mới vào nhóm', () =>
  assertFails(updateDoc(doc(an, G), { activeInviteCode: 'OPEN22' })));
await t('nhóm đang xóa: chủ nhóm vẫn từ chối được yêu cầu để dọn mã', async () => {
  const batch = writeBatch(an);
  batch.update(doc(an, G), { activeInviteCode: deleteField() });
  batch.delete(doc(an, 'groupInvites/REQ111'));
  await assertSucceeds(batch.commit());
});
await t('nhóm đang xóa: chủ nhóm dọn mã rồi xóa nhóm, không còn mã sót lại', async () => {
  const batch = writeBatch(an);
  batch.delete(doc(an, 'groupInvites/OPEN22'));
  batch.delete(doc(an, G + '/expenses/e1'));
  batch.delete(doc(an, G + '/payments/chi_0'));
  batch.delete(doc(an, G + '/names/binh'));
  await assertSucceeds(batch.commit());
  await assertSucceeds(deleteDoc(doc(an, G)));
  await env.withSecurityRulesDisabled(async (ctx) => {
    const left = await getDoc(doc(ctx.firestore(), 'groupInvites/OPEN22'));
    if (left.exists()) throw new Error('mã mời còn sót lại');
  });
});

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
