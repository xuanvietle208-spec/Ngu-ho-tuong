# Icon bổ sung bản C (lưới 32, cùng quy ước s/S4/g/G/K/I với gen.py): nút thao tác, mũi tên, trạng thái và danh mục mở rộng.
# rr() và circ() do export_kt.py truyền vào qua init_globals.
CL = "M9.5 25a6 6 0 0 1-1-11.9A8.2 8.2 0 0 1 24 12.5 6.3 6.3 0 0 1 23 25z"
HEART = "M16 27C6 21 4 15.5 5 12c1.2-4.5 7-6 11-1.6 4-4.4 9.8-2.9 11 1.6 1 3.5-1 9-11 15z"
BS = "M11 6.5h15a3 3 0 0 1 3 3v13a3 3 0 0 1-3 3H11L3 16z"
PLANE = "M16 3c1.3 0 2 1 2 2.5V12l10 6.5v2.5l-10-3v5.5l3 2.2V30l-5-1.5L11 30v-1.3l3-2.2V18l-10 3v-2.5L14 12V5.5C14 4 14.7 3 16 3z"
WRENCH = "M21.5 5a6.5 6.5 0 0 0-6.2 8.6L5.7 23.2a2.7 2.7 0 0 0 3.8 3.8l9.6-9.6A6.5 6.5 0 0 0 27 10.5l-3.6 3.6-3.8-.8-.8-3.8L22.4 6A6.5 6.5 0 0 0 21.5 5z"
SHIRT = "M11 5L4 9.5l3.5 5.5 2.5-1.5V27h12V13.5l2.5 1.5L28 9.5 21 5a5 5 0 0 1-10 0z"
PAW = "M16 15c-4 0-7.5 5-7.5 8.2 0 2.3 1.8 3.5 4 3.5 1.4 0 2.4-.7 3.5-.7s2.1.7 3.5.7c2.2 0 4-1.2 4-3.5C23.5 20 20 15 16 15z"
PAD = "M9 9h14a6 6 0 0 1 5.7 4.3l1.2 5.2a3.4 3.4 0 0 1-5.9 3L21 20H11l-3 1.5a3.4 3.4 0 0 1-5.9-3l1.2-5.2A6 6 0 0 1 9 9z"
LOAF = "M6 24V15a7.5 7.5 0 0 1 7.5-7.5h5A7.5 7.5 0 0 1 26 15v9a2.5 2.5 0 0 1-2.5 2.5h-15A2.5 2.5 0 0 1 6 24z"
EYE = "M4 16c3-5.5 7-8.5 12-8.5s9 3 12 8.5c-3 5.5-7 8.5-12 8.5S7 21.5 4 16z"
BULB = "M16 4.5a8 8 0 0 0-4.5 14.6V22h9v-2.9A8 8 0 0 0 16 4.5z"
DROP = "M16 4.5C11.5 10.5 7 14.5 7 19.5a9 9 0 0 0 18 0c0-5-4.5-9-9-15z"

EXTRA = [
    # ---- Nút thao tác & trạng thái ----
    ("search", "Tìm kiếm", "ui", [("K", circ(13.5, 13.5, 8.5)), ("s", circ(13.5, 13.5, 8.5)), ("g", "M20 20l7 7")]),
    ("visibility", "Hiện", "ui", [("K", EYE), ("s", EYE), ("G", circ(16, 16, 3.8))]),
    ("visibility_off", "Ẩn", "ui", [("s", EYE), ("G", circ(16, 16, 3.6)), ("g", "M6 5l20 22")]),
    ("add", "Thêm", "ui", [("s", "M16 6v20M6 16h20")]),
    ("close", "Đóng", "ui", [("s", "M8 8l16 16M24 8L8 24")]),
    ("check", "Xong", "ui", [("s", "M6 16.5l7 7L26 9")]),
    ("delete", "Xóa", "ui", [
        ("K", rr(8, 9, 16, 18, 3)), ("s", "M5 9h22"), ("s", "M12 9V6.5A1.5 1.5 0 0 1 13.5 5h5A1.5 1.5 0 0 1 20 6.5V9"),
        ("s", "M8 9l1 15a3 3 0 0 0 3 3h8a3 3 0 0 0 3-3l1-15"), ("g", "M13.5 14v8M18.5 14v8")]),
    ("edit", "Sửa", "ui", [
        ("K", "M6 26l1.4-6L20 7.4a2.8 2.8 0 0 1 4 0l.6.6a2.8 2.8 0 0 1 0 4L12 24.6z"),
        ("s", "M6 26l1.4-6L20 7.4a2.8 2.8 0 0 1 4 0l.6.6a2.8 2.8 0 0 1 0 4L12 24.6z"), ("g", "M17.5 10l4.5 4.5")]),
    ("edit_note", "Ghi chú", "ui", [
        ("s", "M24 16.5V9a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v14a4 4 0 0 0 4 4h8"), ("s", "M9 11h10M9 16.5h6"),
        ("K", "M18 26l1-4 8-8a2 2 0 0 1 3 3l-8 8z"), ("g", "M18 26l1-4 8-8a2 2 0 0 1 3 3l-8 8z")]),
    ("calendar_month", "Lịch", "ui", [
        ("K", rr(4, 7, 24, 21, 4)), ("s", rr(4, 7, 24, 21, 4)), ("g", "M4 14h24"), ("s", "M10 4v5M22 4v5"),
        ("I", circ(11, 20, 1.2)), ("I", circ(16, 20, 1.2)), ("I", circ(21, 20, 1.2))]),
    ("north_east", "Chi", "ui", [("s", "M9 23L23 9"), ("g", "M12.5 9H23v10.5")]),
    ("south_west", "Thu", "ui", [("s", "M23 9L9 23"), ("g", "M19.5 23H9V12.5")]),
    ("cloud_upload", "Sao lưu", "ui", [("K", CL), ("s", CL), ("g", "M16 22v-7M12.8 17.8L16 14.6l3.2 3.2")]),
    ("cloud_download", "Khôi phục", "ui", [("K", CL), ("s", CL), ("g", "M16 14v7.5M12.8 18.7L16 21.9l3.2-3.2")]),
    ("cloud_done", "Đã đồng bộ", "ui", [("K", CL), ("s", CL), ("g", "M12.5 18.5l2.6 2.6 5.2-5.4")]),
    ("download", "Tải xuống", "ui", [("s", "M5 21v3a3 3 0 0 0 3 3h16a3 3 0 0 0 3-3v-3"), ("g", "M16 5v15M10.5 14.5L16 20l5.5-5.5")]),
    ("info", "Thông tin", "ui", [("K", circ(16, 16, 12)), ("s", circ(16, 16, 12)), ("g", "M16 15v6.5"), ("I", circ(16, 10.8, 1.4))]),
    ("warning", "Cảnh báo", "ui", [("K", "M16 5L28.5 26.5h-25z"), ("s", "M16 5L28.5 26.5h-25z"), ("g", "M16 13v6"), ("I", circ(16, 22.6, 1.3))]),
    ("chevron_right", "Tiếp", "ui", [("s", "M12 7l9 9-9 9")]),
    ("chevron_left", "Lùi", "ui", [("s", "M20 7l-9 9 9 9")]),
    ("arrow_back", "Quay lại", "ui", [("s", "M26 16H7M14.5 8.5L7 16l7.5 7.5")]),
    ("mail", "Thư", "ui", [("K", rr(4, 7, 24, 18, 4)), ("s", rr(4, 7, 24, 18, 4)), ("g", "M5.5 10.5L16 18l10.5-7.5")]),
    ("camera_alt", "Máy ảnh", "ui", [
        ("K", rr(4, 10, 24, 16, 4)), ("s", rr(4, 10, 24, 16, 4)),
        ("s", "M11 10l1.8-3.6a1.5 1.5 0 0 1 1.3-.9h3.8a1.5 1.5 0 0 1 1.3.9L21 10"), ("G", circ(16, 18, 4.4))]),
    ("image", "Ảnh", "ui", [
        ("K", rr(4, 5, 24, 22, 4)), ("s", rr(4, 5, 24, 22, 4)), ("G", circ(11, 12, 2.4)), ("g", "M4.5 23l7-7 5 5 4-4 7 7")]),
    ("qr_code_scanner", "Quét mã", "ui", [
        ("s", "M5 10V7.5A2.5 2.5 0 0 1 7.5 5H10M22 5h2.5A2.5 2.5 0 0 1 27 7.5V10M27 22v2.5a2.5 2.5 0 0 1-2.5 2.5H22M10 27H7.5A2.5 2.5 0 0 1 5 24.5V22"),
        ("G", rr(10.5, 10.5, 4.5, 4.5, 1)), ("G", rr(17, 10.5, 4.5, 4.5, 1)), ("G", rr(10.5, 17, 4.5, 4.5, 1)), ("I", circ(19.3, 19.3, 1.4))]),
    ("backspace", "Xóa số", "ui", [("K", BS), ("s", BS), ("g", "M15.5 12l8 8M23.5 12l-8 8")]),
    ("logout", "Đăng xuất", "ui", [("s", "M13 5.5H8A2.5 2.5 0 0 0 5.5 8v16A2.5 2.5 0 0 0 8 26.5h5"), ("g", "M12 16h16M23 11l5 5-5 5")]),
    ("group_add", "Thêm thành viên", "ui", [
        ("K", circ(12, 11, 4.5)), ("s", circ(12, 11, 4.5)), ("s", "M3.5 26.5a8.5 8.5 0 0 1 17 0"), ("g", "M25 8v8M21 12h8")]),
    ("trending_up", "Tăng", "ui", [("g", "M4 22l8-8 5 5 11-11"), ("s", "M21.5 8H28v6.5")]),
    ("credit_card", "Thẻ", "ui", [("K", rr(3, 7, 26, 18, 4)), ("s", rr(3, 7, 26, 18, 4)), ("g", "M3 13.5h26"), ("G", rr(7, 18.5, 7, 2.6, 1.3))]),
    ("more_horiz", "Thêm", "ui", [("I", circ(7, 16, 2.2)), ("I", circ(16, 16, 2.2)), ("I", circ(25, 16, 2.2))]),
    # ---- Danh mục mở rộng ----
    ("fastfood", "Đồ ăn nhanh", "cat2", [
        ("G", "M5.5 14.5a10.5 8 0 0 1 21 0z"), ("s", "M5.5 14.5h21"), ("s", "M4 19h24"),
        ("K", "M6 23h20v.5a3.5 3.5 0 0 1-3.5 3.5h-13A3.5 3.5 0 0 1 6 23.5z"), ("s", "M6 23h20v.5a3.5 3.5 0 0 1-3.5 3.5h-13A3.5 3.5 0 0 1 6 23.5z")]),
    ("local_cafe", "Cà phê", "cat2", [
        ("g", "M11 3.5v3M16 3.5v3"), ("K", "M6 11h16v8a7 7 0 0 1-7 7h-2a7 7 0 0 1-7-7z"), ("s", "M6 11h16v8a7 7 0 0 1-7 7h-2a7 7 0 0 1-7-7z"),
        ("s", "M22 13h2.5a3 3 0 0 1 0 6H21.5")]),
    ("bakery_dining", "Bánh", "cat2", [("K", LOAF), ("s", LOAF), ("g", "M12 14l2.5 3M17 14l2.5 3")]),
    ("local_bar", "Đồ uống", "cat2", [
        ("K", "M5 6h22L16 17.5z"), ("s", "M5 6h22L16 17.5z"), ("s", "M16 17.5V27M11 27h10"), ("G", circ(22.5, 5, 2))]),
    ("checkroom", "Quần áo", "cat2", [("K", SHIRT), ("s", SHIRT), ("g", "M12.5 9c1 2.2 6 2.2 7 0")]),
    ("content_cut", "Làm đẹp", "cat2", [("K", circ(9, 22.5, 3.5)), ("s", circ(9, 22.5, 3.5)), ("s", circ(9, 9.5, 3.5)), ("g", "M11.7 11.7L27 24M11.7 20.3L27 8")]),
    ("water_drop", "Nước", "cat2", [("K", DROP), ("s", DROP), ("g", "M12 20.5a4.2 4.2 0 0 0 3.2 3.5")]),
    ("wifi", "Wifi", "cat2", [("g", "M2.5 12.5a19 19 0 0 1 27 0"), ("s", "M7 17.5a12.5 12.5 0 0 1 18 0"), ("s", "M11.5 22.2a6 6 0 0 1 9 0"), ("G", circ(16, 26.2, 2))]),
    ("build", "Sửa chữa", "cat2", [("K", WRENCH), ("s", WRENCH), ("G", circ(8.2, 24.8, 1.4))]),
    ("two_wheeler", "Xe máy", "cat2", [
        ("K", circ(7, 21.5, 4.5)), ("s", circ(7, 21.5, 4.5)), ("s", circ(25, 21.5, 4.5)), ("g", "M7 21.5L12.5 13H20l5 8.5"),
        ("s", "M18.5 8.5h4l1.5 3"), ("G", "M11 13h8l-1.2 3.5h-6z")]),
    ("local_gas_station", "Xăng", "cat2", [
        ("K", rr(6, 5, 13, 22, 2.5)), ("s", rr(6, 5, 13, 22, 2.5)), ("G", rr(9.5, 9, 6, 4.5, 1)),
        ("s", "M19 13h2.5a2.5 2.5 0 0 1 2.5 2.5V22a2 2 0 0 0 4 0V11l-4-4"), ("s", "M4 27h17")]),
    ("directions_bus", "Xe buýt", "cat2", [
        ("K", rr(6, 4, 20, 20, 4)), ("s", rr(6, 4, 20, 20, 4)), ("g", "M6 14h20"), ("s", "M11 8.5h10"),
        ("G", circ(11.5, 19.5, 1.8)), ("G", circ(20.5, 19.5, 1.8)), ("s", "M9 24v3M23 24v3")]),
    ("directions_bike", "Xe đạp", "cat2", [
        ("K", circ(7, 21, 4.8)), ("s", circ(7, 21, 4.8)), ("s", circ(25, 21, 4.8)), ("g", "M7 21l5.5-9h9L25 21"),
        ("s", "M16 21l-3.5-9"), ("s", "M10.5 12h4"), ("s", "M19.5 8H23")]),
    ("flight", "Du lịch", "cat2", [("K", PLANE), ("s", PLANE)]),
    ("sports_soccer", "Bóng đá", "cat2", [
        ("K", circ(16, 16, 12)), ("s", circ(16, 16, 12)), ("G", "M16 10.5l4.7 3.4-1.8 5.5h-5.8l-1.8-5.5z"),
        ("g", "M16 10.5V4.5M20.7 13.9l5.4-1.8M18.9 19.4l3.4 4.7M13.1 19.4l-3.4 4.7M11.3 13.9L5.9 12.1")]),
    ("sports_basketball", "Bóng rổ", "cat2", [
        ("K", circ(16, 16, 12)), ("s", circ(16, 16, 12)), ("g", "M4 16h24M16 4v24"), ("s", "M7 7c4.5 3 4.5 15 0 18M25 7c-4.5 3-4.5 15 0 18")]),
    ("sports_tennis", "Tennis", "cat2", [
        ("K", circ(16, 16, 12)), ("s", circ(16, 16, 12)), ("g", "M5.5 9c5.5 3 5.5 11 0 14M26.5 9c-5.5 3-5.5 11 0 14")]),
    ("fitness_center", "Tập gym", "cat2", [
        ("K", rr(7.5, 10, 3.5, 12, 1.5)), ("s", "M4 13v6M8 10v12M24 10v12M28 13v6"), ("s", rr(7.5, 10, 3.5, 12, 1.5)), ("g", "M11 16h10")]),
    ("pool", "Bơi lội", "cat2", [
        ("G", circ(21, 8, 2.6)), ("s", "M7 17.5L15 11l5 3.5"),
        ("g", "M3 22c2.5 0 2.5 2 5 2s2.5-2 5-2 2.5 2 5 2 2.5-2 5-2 2.5 2 4 2"), ("s", "M3 27.5c2.5 0 2.5 1.5 5 1.5s2.5-1.5 5-1.5 2.5 1.5 5 1.5 2.5-1.5 5-1.5")]),
    ("sports_esports", "Game", "cat2", [("K", PAD), ("s", PAD), ("g", "M9.5 13v5M7 15.5h5"), ("G", circ(21.5, 14.5, 1.5)), ("G", circ(24, 17.5, 1.5))]),
    ("movie", "Phim", "cat2", [
        ("K", rr(4, 8, 24, 19, 3)), ("s", rr(4, 8, 24, 19, 3)), ("g", "M4 14h24"), ("s", "M10 8l-3 6M16 8l-3 6M22 8l-3 6")]),
    ("music_note", "Âm nhạc", "cat2", [("s", "M12 22V7l13-3v15"), ("K", circ(8.5, 23, 3.6)), ("G", circ(8.5, 23, 3.6)), ("G", circ(21.5, 20, 3.6))]),
    ("smartphone", "Điện thoại", "cat2", [("K", rr(8, 3, 16, 26, 4)), ("s", rr(8, 3, 16, 26, 4)), ("s", "M14 7h4"), ("g", "M13.5 24.5h5")]),
    ("laptop_mac", "Laptop", "cat2", [
        ("K", rr(6, 6, 20, 14, 2.5)), ("s", rr(6, 6, 20, 14, 2.5)), ("s", "M3 24h26l-1.5 2.5a2 2 0 0 1-1.7 1H6.2a2 2 0 0 1-1.7-1z")]),
    ("favorite", "Tình cảm", "cat2", [("K", HEART), ("s", HEART), ("g", "M10 12.5a4 4 0 0 1 3-2")]),
    ("family_restroom", "Gia đình", "cat2", [
        ("K", circ(10, 8, 3.4)), ("s", circ(10, 8, 3.4)), ("s", "M4 27v-9a6 6 0 0 1 12 0v9"), ("G", circ(23, 13, 2.6)), ("g", "M18.5 27v-5.5a4.5 4.5 0 0 1 9 0V27")]),
    ("child_friendly", "Em bé", "cat2", [
        ("K", circ(16, 17, 10)), ("s", circ(16, 17, 10)), ("g", "M13 20.5a4 4 0 0 0 6 0"), ("I", circ(12.5, 15, 1.2)), ("I", circ(19.5, 15, 1.2)),
        ("g", "M16 7c0-2 2-3 3.5-2")]),
    ("cake", "Sinh nhật", "cat2", [
        ("K", rr(5, 15, 22, 12, 3)), ("s", rr(5, 15, 22, 12, 3)), ("g", "M5 21c2.8 2 4.5-2 7 0s4.5 2 7 0 4.5 2 8 0"), ("s", "M16 15v-4"),
        ("G", "M16 4c2 2.5 2 4.5 0 6.5-2-2-2-4 0-6.5z")]),
    ("volunteer_activism", "Từ thiện", "cat2", [
        ("G", "M16 5.5c-2-2.6-6-1.4-6 1.7 0 2.7 3.5 4.7 6 6.5 2.5-1.8 6-3.8 6-6.5 0-3.1-4-4.3-6-1.7z"),
        ("s", "M3 19.5h5V28H3z"), ("s", "M8 21.5l5-1h7.5a2 2 0 0 1 0 4H15"), ("s", "M8 25l6 2h7.5L29 22")]),
    ("pets", "Thú cưng", "cat2", [
        ("G", circ(8.5, 13, 2.8)), ("G", circ(14, 8, 2.8)), ("G", circ(20.5, 8, 2.8)), ("G", circ(26, 13, 2.8)), ("K", PAW), ("s", PAW)]),
    ("lightbulb", "Ý tưởng", "cat2", [("K", BULB), ("s", BULB), ("s", "M12 26h8"), ("g", "M13 22.5h6")]),
    ("flash_on", "Điện", "cat2", [
        ("K", "M18 3L8 17.5h7L13.5 29 24 14h-7z"), ("s", "M18 3L8 17.5h7L13.5 29 24 14h-7z")]),
]

# Ánh xạ icon Material -> khóa bản C (phần chưa có trong brandKeyOf gốc)
EXTRA_MAP = {
    "search": ["Icons.Rounded.Search"], "visibility": ["Icons.Rounded.Visibility"], "visibility_off": ["Icons.Rounded.VisibilityOff"],
    "add": ["Icons.Rounded.Add"], "close": ["Icons.Rounded.Close"], "check": ["Icons.Rounded.Check"],
    "delete": ["Icons.Rounded.Delete"], "edit": ["Icons.Rounded.Edit"], "edit_note": ["Icons.Rounded.EditNote"],
    "calendar_month": ["Icons.Rounded.CalendarMonth"], "north_east": ["Icons.Rounded.NorthEast"], "south_west": ["Icons.Rounded.SouthWest"],
    "cloud_upload": ["Icons.Rounded.CloudUpload"], "cloud_download": ["Icons.Rounded.CloudDownload"], "cloud_done": ["Icons.Rounded.CloudDone"],
    "download": ["Icons.Rounded.Download"], "info": ["Icons.Rounded.Info"], "warning": ["Icons.Rounded.Warning"],
    "chevron_right": ["Icons.Rounded.ChevronRight", "Icons.AutoMirrored.Rounded.KeyboardArrowRight"],
    "chevron_left": ["Icons.AutoMirrored.Rounded.KeyboardArrowLeft"], "arrow_back": ["Icons.AutoMirrored.Rounded.ArrowBack"],
    "mail": ["Icons.Rounded.Mail"], "camera_alt": ["Icons.Rounded.CameraAlt"], "image": ["Icons.Rounded.Image"],
    "qr_code_scanner": ["Icons.Rounded.QrCodeScanner"], "backspace": ["Icons.AutoMirrored.Rounded.Backspace"],
    "logout": ["Icons.AutoMirrored.Rounded.Logout"], "group_add": ["Icons.Rounded.GroupAdd"], "trending_up": ["Icons.Rounded.TrendingUp"],
    "credit_card": ["Icons.Rounded.CreditCard"], "more_horiz": ["Icons.Rounded.MoreHoriz"],
    "fastfood": ["Icons.Rounded.Fastfood"], "local_cafe": ["Icons.Rounded.LocalCafe"], "bakery_dining": ["Icons.Rounded.BakeryDining"],
    "local_bar": ["Icons.Rounded.LocalBar"], "checkroom": ["Icons.Rounded.Checkroom"], "content_cut": ["Icons.Rounded.ContentCut"],
    "water_drop": ["Icons.Rounded.WaterDrop"], "wifi": ["Icons.Rounded.Wifi"], "build": ["Icons.Rounded.Build"],
    "two_wheeler": ["Icons.Rounded.TwoWheeler"], "local_gas_station": ["Icons.Rounded.LocalGasStation"],
    "directions_bus": ["Icons.Rounded.DirectionsBus"], "directions_bike": ["Icons.Rounded.DirectionsBike"], "flight": ["Icons.Rounded.Flight"],
    "sports_soccer": ["Icons.Rounded.SportsSoccer"], "sports_basketball": ["Icons.Rounded.SportsBasketball"],
    "sports_tennis": ["Icons.Rounded.SportsTennis"], "fitness_center": ["Icons.Rounded.FitnessCenter"], "pool": ["Icons.Rounded.Pool"],
    "sports_esports": ["Icons.Rounded.SportsEsports"], "movie": ["Icons.Rounded.Movie"], "music_note": ["Icons.Rounded.MusicNote"],
    "smartphone": ["Icons.Rounded.Smartphone"], "laptop_mac": ["Icons.Rounded.LaptopMac"], "favorite": ["Icons.Rounded.Favorite"],
    "family_restroom": ["Icons.Rounded.FamilyRestroom"], "child_friendly": ["Icons.Rounded.ChildFriendly"], "cake": ["Icons.Rounded.Cake"],
    "volunteer_activism": ["Icons.Rounded.VolunteerActivism"], "pets": ["Icons.Rounded.Pets"], "lightbulb": ["Icons.Rounded.Lightbulb"],
    "flash_on": ["Icons.Rounded.FlashOn"],
}
