package com.example.fresh.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "Orders")
@Data
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer orderId;

    @ManyToOne
    @JoinColumn(name = "UserID", nullable = true)
    private User user;

    @Column
    @Enumerated(EnumType.STRING)
    private Method method;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column
    @Enumerated(EnumType.STRING)
    private Status status = Status.Pending;

    @Column
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus = PaymentStatus.Pending;

    @Column(length = 255)
    private String shippingAddress;

    @Column(columnDefinition = "TEXT")
    private String orderNotes;

    @Column
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column
    private LocalDateTime deliveredAt;

    public enum Method {
        VNPAY, QRCODE, COD
    }

    // public enum Status {
    //     Pending, Processing, Completed, Delivered, Cancelled
    // }

    // public enum PaymentStatus {
    //     Pending, Paid, Failed
    // }
    

public enum Status {
    Pending("Chờ xử lý"),
    Processing("Đang xử lý"),
    Completed("Hoàn tất"),
    Delivered("Đã giao"),
    Cancelled("Đã hủy");

    private final String viName;

    Status(String viName) {
        this.viName = viName;
    }

    public String getViName() {
        return viName;
    }
}

public enum PaymentStatus {
    Pending("Chờ thanh toán"),
    Paid("Đã thanh toán"),
    Failed("Thanh toán thất bại");

    private final String viName;

    PaymentStatus(String viName) {
        this.viName = viName;
    }

    public String getViName() {
        return viName;
    }
}

}

// Dưới đây là nghĩa tiếng Việt của các **enum** trong class `Order`:

// ---

// ### 🔹 `Method` – Phương thức thanh toán

// | Enum     | Nghĩa tiếng Việt                                  |
// | -------- | ------------------------------------------------- |
// | `VNPAY`  | Thanh toán qua cổng VNPAY                         |
// | `QRCODE` | Thanh toán bằng mã QR (quét QR)                   |
// | `COD`    | Thanh toán khi nhận hàng (COD – Cash On Delivery) |

// ---

// ### 🔹 `Status` – Trạng thái đơn hàng

// | Enum         | Nghĩa tiếng Việt                        |
// | ------------ | --------------------------------------- |
// | `Pending`    | Chờ xử lý (mới đặt hàng, chưa xử lý)    |
// | `Processing` | Đang xử lý (đã xác nhận, đang chuẩn bị) |
// | `Completed`  | Hoàn tất (đơn đã hoàn tất)              |
// | `Delivered`  | Đã giao hàng                            |
// | `Cancelled`  | Đã hủy                                  |

// ---

// ### 🔹 `PaymentStatus` – Trạng thái thanh toán

// | Enum      | Nghĩa tiếng Việt    |
// | --------- | ------------------- |
// | `Pending` | Chưa thanh toán     |
// | `Paid`    | Đã thanh toán       |
// | `Failed`  | Thanh toán thất bại |

// ---

// Muốn đẹp hơn, có thể thêm annotation `@JsonProperty` hoặc custom để khi trả API trả tiếng Việt thay vì enum tiếng Anh.

// ---

// Bạn có muốn mình làm **bản enum tiếng Việt trả về API** không (ví dụ API trả `"Đã giao hàng"` thay vì `"Delivered"`)?
