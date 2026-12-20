# Ngu-ho-tuong

Ứng dụng Android quản lý chi tiêu cá nhân và chia tiền nhóm.

Bài tập lớn môn **Nhập môn Công nghệ phần mềm (IT3180)**, Đại học Bách khoa Hà Nội.

<p>
  <img src="docs/images/tong-quan.png" alt="Màn Tổng quan" width="200">
  <img src="docs/images/giao-dich.png" alt="Màn Giao dịch" width="200">
  <img src="docs/images/bao-cao.png" alt="Màn Báo cáo" width="200">
  <img src="docs/images/ngan-sach.png" alt="Màn Ngân sách" width="200">
</p>

<sub>Ảnh chụp trên máy ảo với dữ liệu mẫu.</sub>

## Mục lục

- [Tính năng](#tính-năng)
- [Công nghệ](#công-nghệ)
- [Kiến trúc](#kiến-trúc)
- [Cài đặt](#cài-đặt)
- [Kiểm thử](#kiểm-thử)
- [Dữ liệu và bảo mật](#dữ-liệu-và-bảo-mật)
- [Quy trình đóng góp](#quy-trình-đóng-góp)
- [Thành viên](#thành-viên)

## Tính năng

**Ví và giao dịch**
- Nhiều ví (tiền mặt, ngân hàng, ví điện tử); ghi thu, chi và chuyển tiền giữa các ví
- Giao dịch lặp hằng tháng
- Tìm kiếm, lọc, sửa ngày, xóa giao dịch; cảnh báo khi việc xóa làm số dư bị âm
- Danh mục thu chi tự tạo

**Kế hoạch**
- Ngân sách tháng theo danh mục, cảnh báo từ 80% hạn mức và khi vượt
- Mục tiêu tiết kiệm: nạp, rút, theo dõi tiến độ

**Báo cáo**
- Biểu đồ thu chi theo tuần, tháng, năm; cơ cấu chi theo danh mục; xu hướng 6 tháng
- Xuất báo cáo ra PDF hoặc CSV (mở được bằng Excel)

**Chia tiền nhóm (trực tuyến)**
- Tạo nhóm, mời bằng mã có hạn 10 phút, chủ nhóm duyệt người vào
- Ghi khoản chi chung, chia đều cho những người tham gia
- Tính ai nợ ai và gợi ý cách trả; người nhận xác nhận khoản đã trả
- Đổi tên, xóa nhóm, mời thành viên ra, rời nhóm

**Tài khoản và tiện ích**
- Đăng ký, đăng nhập, đặt lại mật khẩu bằng email
- Sao lưu và khôi phục dữ liệu cá nhân trên đám mây
- Khóa ứng dụng bằng khóa màn hình hoặc sinh trắc học của máy
- Giao diện sáng, tối; hỗ trợ điện thoại và máy tính bảng

### Chưa hoàn thiện

| Phần | Hiện trạng |
|---|---|
| Quét hóa đơn | Mới là bản mẫu giao diện với dữ liệu cố định, chưa nhận dạng ảnh thật |
| Thông báo | Nút chuông chưa có chức năng |
| Đăng nhập Google, xóa tài khoản | Chưa làm |
| Đồng bộ dữ liệu cá nhân | Chỉ sao lưu và khôi phục thủ công, chưa tự đồng bộ giữa các máy |

## Công nghệ

| Thành phần | Sử dụng |
|---|---|
| Ngôn ngữ | Kotlin 2.2, Coroutines, Flow |
| Giao diện | Jetpack Compose, Material 3 |
| Lưu trên máy | Room |
| Đám mây | Firebase Authentication, Cloud Firestore |
| Build | Gradle 9.5, Android Gradle Plugin 9.3, KSP |
| Kiểm thử | JUnit 4, Firebase Emulator |
| Nền tảng | `minSdk` 24 (Android 7.0), `targetSdk` 36, `compileSdk` 37.1 |

## Kiến trúc

Ứng dụng theo mô hình **MVVM**. Màn hình Compose chỉ hiển thị và gửi thao tác; ViewModel giữ trạng thái; repository là nơi duy nhất đọc ghi dữ liệu.

```mermaid
flowchart LR
    UI["Màn hình Compose<br/>ui/screens"] --> VM["ViewModel<br/>ui/viewmodel"]
    VM --> REPO["Repository<br/>data"]
    VM --> DOMAIN["Nghiệp vụ<br/>domain"]
    REPO --> ROOM[("Room<br/>ví, giao dịch, kế hoạch")]
    REPO --> FS[("Firestore<br/>nhóm, lời mời, sao lưu")]
    REPO --> AUTH["Firebase Auth"]
```

```text
app/src/main/java/com/example/myapp/
├── data/          repository, mô hình dữ liệu, Room, Firestore, xuất file
├── domain/        tính toán thuần: số dư, ngân sách, báo cáo, lịch lặp
├── di/            khởi tạo phụ thuộc (AppContainer)
└── ui/
    ├── screens/   các màn hình
    ├── viewmodel/ trạng thái của từng màn
    ├── navigation/
    └── theme/     màu, chữ, hình khối
app/src/test/      unit test
firestore.rules    quyền truy cập Firestore
firestore-tests/   test cho firestore.rules
design/            script sinh biểu tượng
```

## Cài đặt

### Yêu cầu

- Android Studio bản hỗ trợ Android Gradle Plugin 9.3
- JDK 21 (dùng bản đi kèm Android Studio là được)
- Android SDK Platform 37.1
- Máy ảo hoặc điện thoại chạy Android 7.0 trở lên

### 1. Tải mã nguồn

```bash
git clone https://github.com/xuanvietle208-spec/Ngu-ho-tuong.git
cd Ngu-ho-tuong
```

### 2. Cấu hình Firebase

File `app/google-services.json` **không nằm trong repo**, thiếu file này thì không build được.

- **Thành viên nhóm:** xin file từ người quản lý dự án Firebase.
- **Người khác:** tạo dự án Firebase riêng:
  1. Thêm ứng dụng Android với tên gói `com.example.myapp`, tải `google-services.json` về thư mục `app/`.
  2. Bật **Authentication** với phương thức Email/Password.
  3. Tạo **Cloud Firestore**.
  4. Triển khai quyền truy cập, thay `<project_id>` bằng mã dự án ghi trong `google-services.json`:

     ```bash
     npx firebase-tools login
     npx firebase-tools deploy --only firestore:rules --project <project_id>
     ```

> [!WARNING]
> Lệnh deploy ghi đè toàn bộ Rules đang có trên dự án. Luôn chỉ rõ `--project`, vì dự án mặc định trong `.firebaserc` có thể khác dự án mà file cấu hình của bạn đang dùng.

### 3. Build và chạy

Mở thư mục bằng Android Studio rồi bấm **Run**, hoặc dùng dòng lệnh:

```bash
./gradlew :app:assembleDebug     # tạo APK tại app/build/outputs/apk/debug/
./gradlew :app:installDebug      # cài lên máy đang kết nối
```

Trên Windows (PowerShell) thay `./gradlew` bằng `.\gradlew.bat`.

## Kiểm thử

**Unit test** (không cần máy ảo, vẫn cần `google-services.json`):

```bash
./gradlew :app:testDebugUnitTest
```

**Test quyền truy cập Firestore**, chạy trên Firebase Emulator, không đụng dữ liệu thật. Cần Node.js và JDK 25 trở lên (yêu cầu của Firebase CLI):

```bash
cd firestore-tests
npm install
npm test
```

## Dữ liệu và bảo mật

| Dữ liệu | Nơi lưu |
|---|---|
| Ví, giao dịch, ngân sách, mục tiêu, danh mục | Trên máy, mỗi tài khoản một cơ sở dữ liệu Room riêng |
| Bản sao lưu của các dữ liệu trên | Firestore, chỉ khi người dùng bấm sao lưu; mỗi lần thay bản trước |
| Nhóm, khoản chi chung, thanh toán, lời mời | Firestore |
| Mật khẩu | Firebase Authentication quản lý, ứng dụng không lưu |

- Quyền đọc ghi trên đám mây được kiểm tra ở phía máy chủ bằng [`firestore.rules`](firestore.rules).
- Khi sửa Rules, cập nhật test trong `firestore-tests/` và triển khai cùng bản ứng dụng tương ứng.
- Không đưa `google-services.json`, khóa hay mật khẩu lên repo.

## Quy trình đóng góp

1. Tạo nhánh từ `main`: `feature/<tên>` cho tính năng, `fix/<tên>` cho sửa lỗi.
2. Chia commit nhỏ, mỗi commit một ý, mô tả bằng tiếng Việt.
3. Trước khi mở pull request, chạy build và unit test; nếu sửa Rules thì chạy thêm test Rules.
4. Mô tả pull request: thay đổi gì, cần chú ý gì khi review, đã kiểm tra những gì.
5. Cần người khác duyệt trước khi merge; merge bằng **Create a merge commit**.

## Thành viên

| GitHub | Tên trong lịch sử commit |
|---|---|
| [@xuanvietle208-spec](https://github.com/xuanvietle208-spec) | Xuân Việt |
| [@nongductoan](https://github.com/nongductoan) | toantute |
| [@Bitayto](https://github.com/Bitayto) | Bitayto |
| [@quangvinh070406-lab](https://github.com/quangvinh070406-lab) | Phạm Quang Vinh |
| [@CanhCutVuiVe](https://github.com/CanhCutVuiVe) | viettien |

## Giấy phép

Dự án phục vụ môn học, hiện chưa kèm giấy phép mã nguồn mở. Phông chữ Be Vietnam Pro dùng theo giấy phép [SIL Open Font License](app/licenses/BeVietnamPro-OFL.txt).
