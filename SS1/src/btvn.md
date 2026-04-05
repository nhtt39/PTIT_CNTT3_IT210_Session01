Bài 1:

Đoạn code sai:
    public RechargeService() {
    // Lỗi: Tự khởi tạo thủ công (Hard-code dependency)
    this.gateway = new InternalPaymentGateway();
}

Giải thích lý do làm mất đi khả năng linh hoạt:

Khớp nối chặt: RechargeService bị phụ thuộc vào một class cụ thể (InternalPaymentGateway) thay vì một Interface trừu tượng.

Vi phạm Inversion of Control (IoC): Class tự quản lý và khởi tạo dependency của nó thay vì nhường quyền kiểm soát (đảo ngược) cho bên ngoài (như framework hoặc người gọi hàm) xử lý.

Vi phạm Open/Closed Principle (OCP): Khi cần thêm cổng Momo hay ZaloPay, bắt buộc phải mở file RechargeService ra để sửa code (đổi class được new), dễ gây lỗi cho hệ thống đang chạy ổn định.

Khó Unit Test: Không thể dễ dàng tráo đổi cổng thanh toán thật bằng một Mock Object để test độc lập logic của RechargeService.

Bài 2:
Nguyên nhân là do đặc thù của Singleton Scope (phạm vi mặc định) trong Spring:

Chỉ có duy nhất một Object (Single Instance): Khi khai báo @Component mà không chỉ định scope, Spring IoC Container mặc định khởi tạo duy nhất một object PlaySession để dùng chung cho toàn bộ ứng dụng.

Dùng chung bộ nhớ (Shared State): Vì tất cả các máy trạm đều đang gọi chung vào một object PlaySession duy nhất này, nên biến playTime trở thành dữ liệu dùng chung.

Dữ liệu bị can thiệp chéo: Khi máy số 01 thao tác cộng/trừ giờ, nó đang làm thay đổi giá trị playTime của cái object duy nhất đó. Lúc này, máy số 02 đọc dữ liệu từ cùng object đó nên sẽ thấy thời gian và tiền bị thay đổi theo, dẫn đến lỗi toàn bộ hệ thống xài chung một bộ đếm.

Bài 3:

Output:

Thành công: Đơn hàng được tạo, tài khoản bị trừ tiền, kho bị trừ số lượng, trả về thông báo "Đặt món thành công".

Thất bại (Dính bẫy dữ liệu): Giao dịch bị hủy toàn bộ, trả về thông báo lỗi cụ thể minh bạch ("Hết hàng" hoặc "Không đủ số dư").

2. Thiết kế Kiến trúc (Loose Coupling & DI)

Để đảm bảo tính lỏng lẻo (Loose Coupling), OrderFoodService tuyệt đối không dùng từ khóa new để tạo trực tiếp các class kết nối Database. Thay vào đó, kiến trúc sẽ dựa trên các Interface.

Các Interface: Khai báo InventoryRepository (chứa hàm kiểm tra/trừ kho) và UserAccountRepository (chứa hàm kiểm tra/trừ số dư).

Dependency Injection: OrderFoodService sẽ khai báo hai Interface này là các dependency. Khi ứng dụng khởi chạy, IoC Container (ApplicationContext) sẽ tự động tìm các bản cài đặt (implementation) phù hợp và "tiêm" chúng vào OrderFoodService thông qua Constructor.

3. Các bước xử lý logic (Luồng nghiệp vụ)

Dưới đây là các bước tuần tự để xử lý nghiệp vụ, bao gồm việc chặn đứng các lỗi logic tiềm ẩn:

Getty Images

Bước 1: Tiếp nhận yêu cầu

OrderFoodService nhận Input (userId, foodId, quantity) từ phía client.

Bước 2: Kiểm tra kho (Bẫy dữ liệu 1)

Gọi InventoryRepository.getStock(foodId) để lấy số lượng tồn kho hiện tại.

Kiểm tra: Nếu stock < quantity (hoặc stock == 0).

Xử lý: Ngừng ngay lập tức (Throw Exception) và trả về thông báo: "Xin lỗi, món ăn này đã hết hoặc không đủ số lượng phục vụ."

Bước 3: Tính tiền & Kiểm tra số dư (Bẫy dữ liệu 2)

Truy xuất giá món ăn, tính tổng tiền: totalPrice = price * quantity.

Gọi UserAccountRepository.getBalance(userId) để lấy số dư tài khoản.

Kiểm tra: Nếu balance < totalPrice (hoặc đang bị âm tiền do nợ cước).

Xử lý: Ngừng ngay lập tức (Throw Exception) và trả về thông báo: "Số dư tài khoản không đủ. Vui lòng nạp thêm tiền để gọi món."

Bước 4: Thực thi giao dịch (Giai đoạn trừ liệu)

Lưu ý: Hai hành động dưới đây phải được đặt trong cùng một Transaction (giao dịch) để đảm bảo nếu một hành động thất bại, hành động kia sẽ được hoàn tác (Rollback), tránh việc trừ tiền mà không trừ kho hoặc ngược lại.

Gọi InventoryRepository.deductStock(foodId, quantity) để giảm số lượng trong kho.

Gọi UserAccountRepository.deductBalance(userId, totalPrice) để trừ tiền tài khoản.

Bước 5: Hoàn tất

Lưu thông tin đơn hàng vào database để báo cho quầy bếp.

Trả về trạng thái thành công cho người dùng.

Bài 4:


## 1. So sánh Constructor Injection và Field Injection

| Tiêu chí | Constructor Injection (Đề xuất) | Field Injection |
| :--- | :--- | :--- |
| **Cách tiêm** | Qua tham số hàm khởi tạo. | Trực tiếp vào biến (vd: `@Autowired`). |
| **Tính bất biến** | **Tốt** (Hỗ trợ từ khóa `final`). | **Kém** (Không dùng được `final`). |
| **Bảo đảm an toàn** | **Cao** (Báo lỗi compile nếu thiếu dependency). | **Thấp** (Dễ gặp `NullPointerException` lúc runtime). |
| **Khả năng Unit Test** | **Dễ** (Truyền mock object trực tiếp). | **Khó** (Phụ thuộc framework/thư viện test). |

## 2. Giải quyết bẫy dữ liệu (Đứt mạng SMS)
Việc đứt mạng là lỗi Runtime, không do cách chọn DI. Xử lý bằng cách: Bọc logic gọi SMS trong `try-catch`. Nếu SMS lỗi, hệ thống catch exception và **vẫn tiếp tục dùng `EmailSender`** để gửi thông báo thay thế.

## 3. Chốt lựa chọn
**👉 Quyết định: Constructor Injection.**
* **Lý do:** Bắt buộc `NotificationService` phải có đủ cả 2 sender ngay khi khởi tạo, đảm bảo tính toàn vẹn (Best practice). Khi kết hợp với `try-catch`, service vẫn hoạt động ổn định nhờ `EmailSender` (đã được tiêm an toàn từ đầu) dù `SmsSender` gặp sự cố.

Bài 5:

