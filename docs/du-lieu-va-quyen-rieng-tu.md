# Dữ liệu cá nhân và sổ nhóm

## Dữ liệu trên máy

Mỗi Firebase UID có một tệp Room riêng. Đăng xuất sẽ chờ lần ghi đang chạy rồi đóng database. Tùy chọn giao diện và ẩn số dư dùng chung trên máy. Quy tắc chuyển thiết bị và sao lưu Android chỉ đưa tệp tùy chọn hiển thị vào danh sách cho phép. Chuyển dữ liệu tài chính giữa hai thiết bị bằng tính năng Sao lưu trong app.

## Sao lưu thủ công

- Mỗi lần sao lưu tạo một bản đang tải lên dưới `users/{uid}/backups`. Dữ liệu cũ được kiểm tra trước khi thay thế.
- Giao dịch Firestore chuyển trạng thái sang `complete` và cập nhật `users/{uid}/backupState/current` cùng lúc. Nếu hai thiết bị dùng cùng phiên bản, một thiết bị phải tải lại trước khi thay thế. Cần cả hai thiết bị chạy phiên bản sử dụng con trỏ này.
- Bản cũ chưa có con trỏ vẫn được đọc theo metadata. Dữ liệu sai hoặc thiếu không được ghi đè Room. Số dư âm được chấp nhận. Số tiền giao dịch và hạn mức phải dương.
- Khôi phục ví và giao dịch cần xác nhận. Người dùng có thể đã xóa ví trống cuối cùng nhưng vẫn còn mục tiêu tiết kiệm.

## Yêu cầu xóa tài khoản

Người dùng mở **Tài khoản → Yêu cầu xóa tài khoản** và xác thực lại. Ứng dụng ghi một yêu cầu cho UID đó, không ghi mật khẩu vào Firestore. Sau khi máy chủ xác nhận, người dùng có thể chọn xóa dữ liệu Room của tài khoản trên máy hiện tại và đăng xuất. Thao tác cục bộ không tác động tới máy khác hoặc các file người dùng đã xuất.

Việc xử lý từ phía quản trị hiện là thủ công. Ứng dụng khách không có quyền xử lý yêu cầu của người khác. Các bước dành cho người vận hành có quyền quản trị như sau.

1. Kiểm tra `accountDeletionRequests/{uid}`, thời điểm yêu cầu và tài khoản tương ứng. Chỉ xử lý yêu cầu hợp lệ. Ghi nhận trạng thái `processing` trước khi bắt đầu và theo dõi đến khi hoàn tất.
2. Kiểm tra nhóm đang sở hữu, khoản chưa tất toán và yêu cầu chuyển tiền chưa xử lý. Thống nhất cách bàn giao nhóm và xử lý công nợ. Giữ lịch sử cần đối chiếu theo chính sách đã công bố. Không tự xóa cả nhóm của nhiều người.
3. Xử lý các mã mời, yêu cầu tham gia, tên hiển thị và liên kết thành viên. Khi ẩn danh, giữ nguyên thứ tự chia tiền và kiểm tra công nợ của những người còn lại.
4. Ngăn phiên tiếp tục ghi trong thời gian xử lý. Dọn toàn bộ bản sao lưu, cả bản tải dở, từng bộ sưu tập con và con trỏ hiện tại. Chỉ xóa tài liệu cha sẽ để lại các tài liệu con.
5. Xử lý các báo cáo liên quan theo chính sách lưu giữ. Hoàn tất xóa Firebase Authentication, xác minh không còn truy cập được, thông báo kết quả và dọn yêu cầu theo chính sách. Nếu có lỗi, kiểm tra trạng thái từng bước trước khi tiếp tục.

## Báo cáo vi phạm

Từ danh sách thành viên hoặc chi tiết khoản chi, người dùng có thể gửi báo cáo cho người quản lý. Các bản ghi nằm dưới `moderationReports/{reporterUid}/groups/{groupId}/flags/{type}_{target}`. Mỗi mục chỉ ghi mã đối tượng, loại và thời điểm. Người xử lý cần xác minh ngữ cảnh, hạn chế truy cập, ghi nhận kết quả và dọn báo cáo khi hết nhu cầu. Báo cáo không tự động thay đổi số dư, xóa chi phí hay loại thành viên.

## Phạm vi bảo đảm

- Android dùng dữ liệu máy chủ kiểm tra lại công nợ và xác nhận phiên bản sổ trong giao dịch thay đổi thành viên. Mọi lần ghi chi phí và thanh toán của ứng dụng phải tăng `ledgerRev`. Firestore Rules kiểm tra quyền và thay đổi thành viên. Việc tính tổng nợ trên nhiều tài liệu vẫn do ứng dụng thực hiện. Nếu cần kiểm soát độc lập với ứng dụng, chuyển thao tác thay đổi thành viên sang dịch vụ tin cậy.
- Các đường dẫn mới cần phiên bản `firestore.rules` tương ứng. Các bài test trong `firestore-tests` chỉ sử dụng dự án demo cục bộ. Không có thao tác tự triển khai.
- Điều khoản và nội dung quyền riêng tư trong app là bản nháp. Cần bổ sung thông tin đơn vị, liên hệ, thời hạn xử lý, thời hạn lưu giữ và trang yêu cầu xóa ngoài ứng dụng khi đã xác định đơn vị vận hành.
