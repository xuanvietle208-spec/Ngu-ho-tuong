// Kiểm tra firestore.rules (phần sao lưu users/{uid}/backups) bằng Firestore Emulator.
//
// Chạy (cần Node.js và Java):
//   cd firestore-tests
//   npm install
//   npm test
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { runTransaction, doc, setDoc, getDoc, updateDoc, deleteDoc, writeBatch, serverTimestamp, collection, getDocs } from 'firebase/firestore';
import { readFileSync } from 'fs';

const env = await initializeTestEnvironment({
  projectId: 'demo-backup',
  firestore: { rules: readFileSync('../firestore.rules', 'utf8'), host: '127.0.0.1', port: 8080 },
});
let pass = 0, failed = 0;
async function t(name, fn) {
  try { await fn(); pass++; console.log('  ok   ' + name); }
  catch (e) { failed++; console.log('  FAIL ' + name + ' -> ' + String(e.message).split('\n')[0]); }
}
const counts = { wallets: 1, txns: 800, budgets: 0, goals: 0, categories: 0 };
const meta = (extra = {}) => ({ schema: 1, status: 'uploading', createdAt: serverTimestamp(), counts, ...extra });
const item = (extra = {}) => ({ pos: 0, id: 'x', name: 'Cash', balance: -10, iconKey: 'cash', ...extra });

const txn = (pos, extra = {}) => ({
  pos, id: pos + 1, title: 'Lunch', categoryId: 'food', walletId: 'x', type: 'EXPENSE', amount: 50, day: 20260110, ...extra
});
await env.clearFirestore();
const alice = env.authenticatedContext('alice').firestore();
const bob = env.authenticatedContext('bob').firestore();
const anon = env.unauthenticatedContext().firestore();
const B = (db, id = 'b1') => doc(db, 'users/alice/backups/' + id);
const I = (db, col, i, id = 'b1') => doc(db, `users/alice/backups/${id}/${col}/${i}`);

const recent = env.authenticatedContext('alice', {auth_time: Math.floor(Date.now()/1000)}).firestore();
const stale = env.authenticatedContext('alice', {auth_time: 10}).firestore();
const removal = db => doc(db,'accountDeletionRequests/alice');
const request = {status:'pending', requestedAt:serverTimestamp()};
await t('cần xác thực gần đây để yêu cầu xóa', () => assertFails(setDoc(removal(stale),request)));
await t('không ghi thêm email', () => assertFails(setDoc(removal(recent),{...request,email:'a'})));
await t('ghi yêu cầu xóa cho chính mình', () => assertSucceeds(setDoc(removal(recent),request)));
await t('không sửa trạng thái yêu cầu', () => assertFails(updateDoc(removal(recent),{status:'done'})));
await t('người khác không đọc yêu cầu', () => assertFails(getDoc(removal(bob))));
await env.withSecurityRulesDisabled(async ctx => {
  const db=ctx.firestore();
  await setDoc(doc(db,'sharedGroups/demo'),{memberUids:['alice','bob']});
  await setDoc(doc(db,'sharedGroups/demo/expenses/lunch'),{author:'bob'});
});
const flag = (db, uid, type, target) => doc(db,'moderationReports/'+uid+'/groups/demo/flags/'+type+'_'+target);
const flagData = (type,target) => ({type,target,createdAt:serverTimestamp()});
await t('báo cáo khoản chi', () => assertSucceeds(setDoc(flag(alice,'alice','expense','lunch'),flagData('expense','lunch'))));
await t('báo cáo thành viên', () => assertSucceeds(setDoc(flag(alice,'alice','member','bob'),flagData('member','bob'))));
await t('giữ kín báo cáo', () => assertFails(getDoc(flag(bob,'alice','member','bob'))));
await t('không báo cáo thành viên lạ', () => assertFails(setDoc(flag(alice,'alice','member','xyz'),flagData('member','xyz'))));
await t('không báo cáo sai người gửi', () => assertFails(setDoc(flag(bob,'alice','member','alice'),flagData('member','alice'))));
const empty = {wallets:0, txns:0, budgets:0, goals:0, categories:0};
await t('chặn bản hoàn toàn trống', () => assertFails(setDoc(B(alice,'empty'),meta({counts:empty}))));
await t('giữ tiết kiệm khi không còn ví', () => assertSucceeds(setDoc(B(alice,'savings'),meta({counts:{...empty,goals:1}}))));
console.log('Meta');
await t('chủ tạo meta uploading', () => assertSucceeds(setDoc(B(alice), meta())));
await t('người khác không tạo được meta của alice', () => assertFails(setDoc(B(bob, 'b9'), meta())));
await t('chưa đăng nhập không tạo được', () => assertFails(setDoc(B(anon, 'b9'), meta())));
await t('không tạo meta với status complete', () => assertFails(setDoc(B(alice, 'b2'), meta({ status: 'complete' }))));
await t('không tạo meta thừa trường', () => assertFails(setDoc(B(alice, 'b2'), meta({ extra: 1 }))));
await t('counts có khóa lạ bị từ chối', () => assertFails(setDoc(B(alice, 'b2'), meta({ counts: { ...counts, hack: 1 } }))));
await t('bob không đọc được meta của alice', () => assertFails(getDoc(B(bob))));
await t('alice đọc được meta', () => assertSucceeds(getDoc(B(alice))));

console.log('Item (cha đang uploading)');
await t('ghi item khi cha uploading', () => assertSucceeds(setDoc(I(alice, 'wallets', '0'), item())));
await t('collection lạ bị từ chối', () => assertFails(setDoc(I(alice, 'secrets', '0'), item())));
await t('thiếu pos bị từ chối', () => assertFails(setDoc(I(alice, 'wallets', '1'), { id: 'x' })));
await t('quá nhiều trường bị từ chối', () => assertFails(setDoc(I(alice, 'wallets', '1'),
  item(Object.fromEntries(Array.from({ length: 13 }, (_, i) => ['f' + i, i]))))));
await t('bob không ghi item vào bản của alice', () => assertFails(setDoc(I(bob, 'wallets', '5'), item())));
await t('không ghi đè item đã có (update)', () => assertFails(setDoc(I(alice, 'wallets', '0'), item({ id: 'y' }))));
await t('lô 400 item cùng lúc (giới hạn get() của rules)', async () => {
  const batch = writeBatch(alice);
  for (let i = 0; i < 400; i++) batch.set(I(alice, 'txns', String(i)), txn(i));
  await assertSucceeds(batch.commit());
});
await t('hai lô liên tiếp', async () => {
  const batch = writeBatch(alice);
  for (let i = 400; i < 800; i++) batch.set(I(alice, 'txns', String(i)), txn(i));
  await assertSucceeds(batch.commit());
});

await t('từ chối số lượng âm', () => assertFails(setDoc(B(alice,'bad'), meta({counts: {...counts, goals: -1}}))));
await t('từ chối khoản chi âm', () => assertFails(setDoc(I(alice,'txns','801'), txn(801, {amount: -1}))));
await t('từ chối hạn mức âm', () => assertFails(setDoc(I(alice,'budgets','0'), {pos:0, categoryId:'food', limit:-10})));
await t('từ chối tiết kiệm âm', () => assertFails(setDoc(I(alice,'goals','0'), {pos:0, name:'A', saved:-1, target:10})));
const head = db => doc(db,'users/alice/backupState/current');
await t('thiết bị khác tài khoản không đọc con trỏ', () => assertFails(getDoc(head(bob))));
await t('không trỏ tới bản chưa hoàn thành', () => assertFails(setDoc(head(alice), {backupId:'01234567890123456789'})));
await t('hoàn thành và cập nhật con trỏ nguyên tử', async () => {
  const backupId = '01234567890123456789';
  const ref = B(alice, backupId);
  await setDoc(ref, meta());
  const batch = writeBatch(alice);
  batch.set(head(alice), {backupId});
  batch.update(ref, {status:'complete'});
  await assertSucceeds(batch.commit());
});
await t('hai máy cùng xác nhận một phiên bản, chỉ một bản hoàn tất', async () => {
  const previous = (await getDoc(head(alice))).data().backupId;
  const ids = ['A'.repeat(20),'B'.repeat(20)];
  await Promise.all(ids.map(id => setDoc(B(alice,id),meta())));
  const complete = backupId => runTransaction(alice, async tx => {
    if ((await tx.get(head(alice))).data().backupId !== previous) return false;
    tx.update(B(alice,backupId), {status:'complete'});
    tx.set(head(alice), {backupId});
    return true;
  });
  const successes = await Promise.all(ids.map(complete));
  const docs = await Promise.all(ids.map(id => getDoc(B(alice,id))));
  if (successes.filter(Boolean).length !== 1 || docs.filter(d => d.data().status === 'complete').length !== 1)
    throw new Error('Hai thiết bị cùng ghi đè bản đã xác nhận');
});
console.log('Cha không tồn tại');
await t('ghi item khi chưa có meta cha', () => assertFails(setDoc(I(alice, 'wallets', '0', 'khong-co'), item())));

console.log('Hoàn tất bản sao lưu');
await t('không sửa trường khác ngoài status', () => assertFails(updateDoc(B(alice), { status: 'complete', schema: 9 })));
await t('không đổi status sang giá trị lạ', () => assertFails(updateDoc(B(alice), { status: 'hacked' })));
await t('bob không đổi được status', () => assertFails(updateDoc(B(bob), { status: 'complete' })));
await t('alice đổi uploading -> complete', () => assertSucceeds(updateDoc(B(alice), { status: 'complete' })));
await t('không đổi ngược complete -> uploading', () => assertFails(updateDoc(B(alice), { status: 'uploading' })));
await t('SAU KHI complete: không thêm item được nữa', () => assertFails(setDoc(I(alice, 'wallets', '9'), item())));
await t('alice vẫn đọc được item của bản complete', () => assertSucceeds(getDoc(I(alice, 'wallets', '0'))));
await t('alice đọc được cả collection', () => assertSucceeds(getDocs(collection(alice, 'users/alice/backups/b1/txns'))));
await t('bob không đọc được item', () => assertFails(getDoc(I(bob, 'wallets', '0'))));

console.log('Dọn bản cũ');
await t('bob không xóa được', () => assertFails(deleteDoc(I(bob, 'wallets', '0'))));
await t('alice xóa item của bản complete', () => assertSucceeds(deleteDoc(I(alice, 'wallets', '0'))));
await t('alice xóa meta', () => assertSucceeds(deleteDoc(B(alice))));

console.log('Quy tắc khác không bị ảnh hưởng');
await t('không đọc được users/alice/khac', () => assertFails(getDoc(doc(alice, 'users/alice/other/1'))));
await t('không ghi được vào users/alice', () => assertFails(setDoc(doc(alice, 'users/alice'), { a: 1 })));

console.log(`\n${pass} đạt, ${failed} lỗi`);
await env.cleanup();
process.exit(failed ? 1 : 0);
