# Nonbuff — Ứng dụng đặt đơn SMM API v2 (Android)

Ứng dụng Android gọn nhẹ kết nối trực tiếp tới **SubSieuToc** (`https://subsieutoc.com/api/v2`) và mọi trang web hỗ trợ chuẩn **SMM API v2**. Không cần treo máy, không cần proxy — chỉ cần mở app, chọn gói, dán link và bấm buff.

## Tính năng chính

- **Xem số dư trực tiếp:** Tự động tải và cập nhật số dư tài khoản ngay trên thanh tiêu đề.
- **Lọc & tìm kiếm dịch vụ nhanh:** Có sẵn bộ lọc nhanh (`TikTok View`, `TikTok`, `Facebook`, `YouTube`, `Instagram`, `Tất cả`) kèm thanh tìm kiếm theo tên hoặc ID gói.
- **Tự tách link sạch & buff nhiều link:** Dán trực tiếp đoạn chia sẻ TikTok (`vt.tiktok.com/...`) app sẽ tự trích xuất link, hỗ trợ mỗi dòng 1 link và tự tính tổng tiền tạm tính.
- **Theo dõi tiến độ & Bảo hành (Refill):** Tự lưu mã đơn vào máy để kiểm tra trạng thái (`Chờ xử lý`, `Đang chạy`, `Hoàn thành`...), tra cứu mã đơn ngoài và bấm bảo hành nhanh cho gói có hỗ trợ Refill.
- **Bảo mật API Key:** API Key chỉ được lưu cục bộ trên điện thoại/giả lập, không gắn cứng trong mã nguồn GitHub.

## Cách build APK tự động trên GitHub

1. Đẩy toàn bộ thư mục `Nonbuff` lên nhánh `main` của kho GitHub.
2. Mở tab **Actions → Build Nonbuff APK**, chờ tích xanh và tải `app-release.apk` trong mục **Artifacts → Nonbuff-APK**.
3. Cài đặt lên điện thoại hoặc LDPlayer, vào tab **Cài đặt API**, dán API Key của bạn rồi bấm **LƯU & KIỂM TRA KẾT NỐI**.
