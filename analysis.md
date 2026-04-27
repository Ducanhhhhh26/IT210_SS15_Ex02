# Phân tích logic nghiệp vụ

**2 điểm sai sót trong cách đặt tên hàm so với quy tắc nghiệp vụ:**
1. **Sai điều kiện về giá (`PriceLessThan`):** Theo nghiệp vụ, khách hàng muốn lọc sản phẩm có giá "nhỏ hơn hoặc bằng" (`<=`) mức giá nhập vào. Từ khóa `LessThan` trong Spring Data JPA chỉ tương đương với phép toán nhỏ hơn (`<`). Do đó, những sản phẩm có giá trị bằng chính xác mức giá tối đa (ví dụ 10.000.000 VNĐ) sẽ bị loại bỏ khỏi kết quả.
2. **Thiếu điều kiện về số lượng tồn kho:** Phương thức hiện tại chỉ lọc theo hai trường là `Category` (danh mục) và `Price` (giá), hoàn toàn bỏ qua trường `stockQuantity`. Điều này dẫn đến việc hệ thống lấy cả những sản phẩm có `stockQuantity = 0` (đã hết hàng) hiển thị cho người dùng.

**Ví dụ dữ liệu (Test case) chứng minh:**
Giả sử trong database có 4 sản phẩm thuộc danh mục "Điện thoại":
- **Sản phẩm A:** Giá = 10.000.000 VNĐ | Tồn kho = 5 (Còn hàng)
- **Sản phẩm B:** Giá = 10.000.000 VNĐ | Tồn kho = 0 (Hết hàng)
- **Sản phẩm C:** Giá = 9.000.000 VNĐ | Tồn kho = 2 (Còn hàng)
- **Sản phẩm D:** Giá = 9.000.000 VNĐ | Tồn kho = 0 (Hết hàng)

**Kịch bản:** Người dùng lọc "Điện thoại" với mức giá tối đa là `10.000.000`.
- **Kết quả từ code cũ (`findByCategoryAndPriceLessThan`):** Chỉ trả về **Sản phẩm C** và **Sản phẩm D** (vì chỉ lấy giá `< 10.000.000`). Trả về cả **Sản phẩm D** dù đã hết hàng và bỏ quên **Sản phẩm A** (còn hàng, giá bằng).
- **Kết quả mong muốn đúng nghiệp vụ:** Chỉ trả về **Sản phẩm A** và **Sản phẩm C**.

---

# Phân tích lỗi tính năng Hủy đơn hàng khẩn cấp

## Phần 1 - Phân tích logic
Câu lệnh `UPDATE` bằng JPQL trong Spring Data JPA không được thực thi thành công vì thiếu annotation `@Modifying`. 

Mặc định, các phương thức khởi tạo bằng `@Query` trong Spring Data JPA được coi là khối lệnh `SELECT` (chỉ đọc dữ liệu - Read-only). Khi không có `@Modifying`, JPA sẽ cố gắng thực thi truy vấn theo dạng `executeQuery()` của JDBC (dành cho SELECT) thay vì `executeUpdate()` (dành cho INSERT, UPDATE, DELETE). Do đó, câu lệnh UPDATE không làm thay đổi dữ liệu trong cơ sở dữ liệu.

Ngoài ra, thao tác thay đổi dữ liệu cần một Transaction hoạt động, do đó bắt buộc phải có annotation `@Transactional` ở hàm này hoặc ở Service gọi nó.

## Phần 2 - Xử lý bẫy dữ liệu (Edge case)
* **`orderId` là số âm:** Nên chặn lại và ném lỗi/kiểm tra xác thực đầu vào (Validation) ngay từ tầng Controller hoặc Service để đảm bảo tính hợp lệ, không cần phải gọi xuống Database nữa.
* **Đơn hàng đã ở trạng thái `DELIVERED`:** Có thể quản lý tại tầng Service hoặc xử lý triệt để ngay tại câu `UPDATE` của Repository. Chúng ta sẽ giới hạn chỉ cho phép `UPDATE` khi trạng thái không phải là hoàn tất giao hàng (`DELIVERED` hoặc `CANCELLED` trước đó). Điều này tránh hiện tượng ghi đè dữ liệu. Ví dụ: `UPDATE Order o SET o.status = 'CANCELLED' WHERE o.id = :orderId AND o.status NOT IN ('DELIVERED', 'CANCELLED')`
