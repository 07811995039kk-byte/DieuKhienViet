# Điều Khiển Việt — Ứng Dụng Remote Hồng Ngoại Cho Xiaomi 14 (HyperOS)

Ứng dụng điều khiển hồng ngoại (IR Remote) **tiếng Việt 100%, không quảng cáo, chạy hoàn toàn offline**, thiết kế tối ưu cho **Xiaomi 14 (HyperOS / Android 14 & 15)**, tổng hợp những điểm mạnh nhất của **Xiaomi Mi Remote**, **ZazaRemote** và **AnyMote**.

## Tính năng nổi bật

1. **Hỗ trợ đầy đủ 15 giao thức Điều hòa (AC) thực tế có tính Checksum chính xác**:
   - **Daikin** (280-bit ARC433/452/470 & 152-bit ARC480)
   - **Panasonic** (27-byte DKE/NKE/RKR Inverter / Nanoe-G)
   - **LG** (28-bit LG2 DualCool & LG1 Tiêu chuẩn)
   - **Casper / Midea / Comfee / Funiki / Nagakawa / Sumikura / Reetech / Beko / Kangaroo / Sunhouse / Carrier / Asanzo** (Coolix 24-bit & Midea 48-bit)
   - **Gree / Tosot** (64-bit YAN1F/YB1F)
   - **Samsung** (112-bit Digital Inverter / WindFree)
   - **Mitsubishi Electric & Mitsubishi Heavy** (144-bit)
   - **Toshiba** (72-bit RAS/Inverter)
   - **Sharp** (104-bit Plasmacluster)
   - **TCL / Electrolux** (112-bit)
   - **Haier / Aqua / Sanyo** (104-bit)
   - **Fujitsu / General / Hitachi** (128-bit)
   - Màn hình LCD ảo hiển thị nhiệt độ lớn, chọn chế độ (Lạnh / Khô / Quạt / Auto / Sưởi), 5 mức gió, Đảo dọc/ngang, Turbo, Ngủ ngon, Eco, Đèn LED và Hẹn giờ tắt.

2. **Hỗ trợ 11 giao thức IR cho Tivi, Quạt, TV Box, Loa, Máy chiếu, Đèn LED, Máy ảnh**:
   - `NEC`, `NEC-Ext`, `Samsung32`, `Sony SIRC 12/15/20-bit (40kHz phát 3 khung)`, `Philips RC5 / RC6 (tự động đảo Toggle bit)`, `Panasonic Kaseikyo`, `Sharp 15-bit`, `JVC 16-bit`, `Pronto Hex`, `Raw (µs)`.
   - **Tivi**: Samsung, LG, Sony Bravia, Xiaomi/Mi TV, TCL, Panasonic, Toshiba, Sharp, Casper, Coocaa/Skyworth, Philips, Asanzo, Hisense, Darling, JVC...
   - **Quạt điện & Quạt điều hòa**: Mitsubishi, Panasonic/KDK, Senko, Asia/Lifan/Vinawind, Hatari, Xiaomi, Kangaroo, Sunhouse, Daikiosan, Boss, Dyson...
   - **Đầu thu / TV Box Việt Nam**: Viettel TV360, FPT Play Box, VNPT MyTV, K+, VTVcab/SCTV, Xiaomi Mi Box, Android Box (X96/TX3/H96/MXQ), DVB-T2...
   - **Loa / Amply / Soundbar**: Sony, Samsung, LG, JBL, Paramax, Arirang, Dalton, Edifier, Yamaha, Bose...
   - **Đèn LED RGB 24/44 phím, Đèn năng lượng mặt trời Solar, Đèn trần IR** và **Máy ảnh (Canon RC-6, Nikon ML-L3, Sony RMT-DSLR1, Pentax)**.

3. **Dò mã thông minh như Mi Remote + Phòng thí nghiệm DIY như ZazaRemote**:
   - Tìm hãng không cần gõ dấu tiếng Việt (`dieu hoa`, `quat`, `casper`...), thử từng bộ mã 1/N → bấm thử → xác nhận thiết bị phản hồi → lưu theo từng phòng.
   - **Nhập file `.ir` từ cộng đồng Flipper-IRDB** hoặc tự nhập mã **Pronto Hex / NEC / Raw** cho bất kỳ thiết bị hiếm nào.

4. **Tối ưu đặc biệt cho Xiaomi 14 (HyperOS)**:
   - Xử lý an toàn `ConsumerIrManager` trên luồng nền, tự khớp dải tần sóng mang phần cứng, tự phục hồi khi HyperOS restart service, kèm trang **Chẩn đoán mắt hồng ngoại Xiaomi 14**.

---

## Cách biên dịch ra file `.apk` để cài lên Xiaomi 14

### Cách 1: Nhấp đúp `build_apk.bat` trên Windows (nếu máy đã có JDK 17 & Android SDK)
1. Mở thư mục này và chạy file **`build_apk.bat`**.
2. Script sẽ tự tải Gradle 8.9 (nếu chưa có), chạy unit test và tạo file **`DieuKhienViet-Xiaomi14.apk`** ngay tại thư mục gốc.

### Cách 2: Mở bằng Android Studio
1. Mở Android Studio → **Open** → chọn thư mục `c:\Users\Nobita\Downloads\Remote`.
2. Đợi Gradle Sync hoàn tất → chọn menu **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. File APK xuất ra tại `app\build\outputs\apk\debug\app-debug.apk`.

### Cách 3: Build APK tự động trên mây bằng GitHub Actions (KHÔNG cần cài Android Studio)
1. Đẩy thư mục này lên một repository GitHub bất kỳ (Public hoặc Private).
2. Vào tab **Actions → Build DieuKhienViet APK → Run workflow**.
3. Sau ~2 phút, tải về file `DieuKhienViet-Xiaomi14-APK` chứa sẵn cả bản Debug và Release `.apk`.

## Hướng dẫn cài đặt lên Xiaomi 14
1. Chép file `.apk` sang điện thoại Xiaomi 14 (qua cáp USB, Zalo/Telegram hoặc Google Drive).
2. Nhấn vào file `.apk` → cho phép **Cài đặt ứng dụng từ nguồn không xác định**.
3. Sau khi cài xong, mở **Cài đặt ứng dụng → Tiết kiệm pin → Không hạn chế** để HyperOS không chặn mắt hồng ngoại.
4. Lưu ý trên Xiaomi 14 mắt phát IR nằm ẩn ở cụm camera sau — hãy hướng phần đầu/camera máy về phía điều hòa hoặc tivi khi bấm.
