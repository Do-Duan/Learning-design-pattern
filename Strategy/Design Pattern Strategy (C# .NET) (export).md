# Design Pattern: Strategy (C#/.NET)

Tài liệu học tập, soạn ngày 23/12/2026

**Strategy** định nghĩa một nhóm thuật toán, đóng gói mỗi thuật toán vào một lớp riêng và cho phép thay thế chúng cho nhau mà không phải sửa nơi sử dụng.

## 1. Ví dụ thực tế, unit test và code sample

### Ví dụ đời thường

Bạn cần ra sân bay. Mục tiêu không đổi, nhưng cách đi có thể là xe buýt (rẻ, chậm), taxi (đắt, tiện) hoặc xe máy công nghệ (nhanh, ít hành lý). Bạn chọn cách đi tùy tình huống.

Trong phần mềm bán hàng, bài toán tương tự là tính phí vận chuyển.

| Thành phần | Vai trò | Trong ví dụ |
| --- | --- | --- |
| Strategy | Giao diện chung | `IShippingStrategy` |
| Concrete Strategy | Một thuật toán cụ thể | `StandardShipping`, `ExpressShipping`, `StorePickup` |
| Context | Nơi sử dụng thuật toán | `ShippingCalculator` |

*Diagram: Đổi cách tính phí mà không sửa nơi sử dụng (Strategy pattern · tính phí vận chuyển)*

+ ShippingCalculator · Context: người đi sân bay
+ IShippingStrategy · Strategy: một cách đi
+ StandardShipping · như xe buýt: rẻ
+ ExpressShipping · như taxi: đắt hơn
+ StorePickup · như tự đi: không mất phí
+ cài đặt interface
+ ShippingCalculator → IShippingStrategy: gọi
+ IShippingStrategy ← StandardShipping, ExpressShipping, StorePickup

### Vấn đề khi chưa dùng pattern

```csharp
if (type == "standard") { /* công thức A */ }
else if (type == "express") { /* công thức B */ }
else if (type == "pickup") { /* công thức C */ }
// Thêm hình thức mới là phải sửa hàm này và test lại tất cả
```

### Code sample

```csharp
namespace Strategy.Shipping;

public record Order(decimal WeightKg);

public interface IShippingStrategy
{
    string Code { get; }
    decimal Calculate(Order order);
}

public class StandardShipping : IShippingStrategy
{
    public string Code => "standard";
    // 15.000đ cho kg đầu, mỗi kg thêm 5.000đ (tính theo tỷ lệ)
    public decimal Calculate(Order order) =>
        15_000m + Math.Max(0m, order.WeightKg - 1) * 5_000m;
}

public class ExpressShipping : IShippingStrategy
{
    public string Code => "express";
    public decimal Calculate(Order order) => 30_000m + order.WeightKg * 8_000m;
}

public class StorePickup : IShippingStrategy
{
    public string Code => "pickup";
    public decimal Calculate(Order order) => 0m;
}

public class ShippingCalculator(IEnumerable<IShippingStrategy> strategies)
{
    private readonly Dictionary<string, IShippingStrategy> _map =
        strategies.ToDictionary(s => s.Code, StringComparer.OrdinalIgnoreCase);

    public decimal Calculate(string code, Order order) =>
        _map.TryGetValue(code, out var strategy)
            ? strategy.Calculate(order)
            : throw new NotSupportedException($"Không hỗ trợ: {code}");
}
```

Đăng ký với Dependency Injection trong ASP.NET Core:

```csharp
builder.Services.AddSingleton<IShippingStrategy, StandardShipping>();
builder.Services.AddSingleton<IShippingStrategy, ExpressShipping>();
builder.Services.AddSingleton<IShippingStrategy, StorePickup>();
builder.Services.AddSingleton<ShippingCalculator>();
```

Thêm hình thức giao hàng mới chỉ cần viết một lớp và một dòng đăng ký, `ShippingCalculator` giữ nguyên (nguyên tắc Open/Closed).

### Cách dùng unit test

Tạo project và chạy test (.NET 8 trở lên):

```bash
dotnet new classlib -o Shipping
dotnet new xunit -o Shipping.Tests
dotnet add Shipping.Tests reference Shipping
dotnet test Shipping.Tests
```

Nguyên tắc: test **từng strategy** để kiểm tra công thức, và test **context** bằng một strategy giả để kiểm tra việc chọn đúng thuật toán.

```csharp
using Strategy.Shipping;
using Xunit;

public class ShippingTests
{
    [Theory]
    [InlineData(0.5, 15000)]
    [InlineData(1, 15000)]
    [InlineData(3, 25000)]
    public void Standard_tinh_dung_phi(double kg, double expected)
    {
        var fee = new StandardShipping().Calculate(new Order((decimal)kg));
        Assert.Equal((decimal)expected, fee);
    }

    [Fact]
    public void Express_tinh_dung_phi() =>
        Assert.Equal(46_000m, new ExpressShipping().Calculate(new Order(2)));

    private class FakeShipping : IShippingStrategy
    {
        public string Code => "fake";
        public decimal Calculate(Order order) => 123m;
    }

    [Fact]
    public void Calculator_chon_dung_strategy()
    {
        var sut = new ShippingCalculator([new StorePickup(), new FakeShipping()]);
        Assert.Equal(123m, sut.Calculate("FAKE", new Order(1)));
    }

    [Fact]
    public void Calculator_bao_loi_khi_ma_khong_ton_tai()
    {
        var sut = new ShippingCalculator([]);
        Assert.Throws<NotSupportedException>(() => sut.Calculate("drone", new Order(1)));
    }
}
```

### Khi nào nên và không nên dùng

- Nên dùng khi có nhiều cách làm cùng một việc, cần đổi lúc chạy, hoặc chuỗi `if/switch` cứ dài thêm.
- Không cần dùng khi chỉ có một, hai trường hợp đơn giản và ít thay đổi. Một `Func<Order, decimal>` đôi khi cũng đủ thay cho cả interface.

## 2. Ví dụ trong .NET

| Strategy interface | Context | Thuật toán thay được |
| --- | --- | --- |
| `IComparer<T>` | `List<T>.Sort`, LINQ `OrderBy` | Cách so sánh thứ tự |
| `IEqualityComparer<T>` | `Dictionary`, `HashSet`, `Distinct` | Cách so sánh bằng nhau và băm |
| `JsonNamingPolicy` | `JsonSerializer` | Cách đặt tên thuộc tính JSON |
| `IAuthenticationHandler` | Authentication middleware của ASP.NET Core | Cookie, JWT Bearer, ... |

```csharp
using System.Text.Json;

var names = new List<string> { "an", "Bình", "An" };

// Đổi cách sắp xếp bằng cách đổi strategy
names.Sort(StringComparer.Ordinal);
names.Sort(StringComparer.OrdinalIgnoreCase);

// Đổi cách so sánh khóa
var set = new HashSet<string>(StringComparer.OrdinalIgnoreCase) { "an", "AN" };
// set.Count == 1

// Đổi cách đặt tên JSON
var options = new JsonSerializerOptions
{
    PropertyNamingPolicy = JsonNamingPolicy.SnakeCaseLower
};
var json = JsonSerializer.Serialize(new { FullName = "An" }, options);
// {"full_name":"An"}
```

Điểm chung: lớp của framework không đổi, bạn đưa vào đối tượng quyết định *cách làm*.

## 3. Bài tập nâng cao: bộ máy khuyến mãi

### Đề bài

Viết `DiscountEngine` nhận nhiều strategy và chọn **một** khuyến mãi có lợi nhất cho khách.

1. Khách VIP được giảm 10% giá trị giỏ hàng.
2. Giỏ từ 500.000đ được giảm 50.000đ.
3. Ngày đôi (1/1, 2/2, ..., 12/12) giảm 15%, tối đa 100.000đ.
4. Số tiền giảm không vượt quá giá trị giỏ hàng.
5. Nếu hai khuyến mãi bằng nhau, chọn cái đăng ký trước.
6. Không có khuyến mãi phù hợp thì trả về `None` với số tiền 0.

### Khung code

```csharp
namespace Strategy.Discounts;

public record Cart(decimal Subtotal, bool IsVip, DateOnly Date);
public record DiscountResult(string Name, decimal Amount);

public interface IDiscountStrategy
{
    string Name { get; }
    decimal GetDiscount(Cart cart);
}

// TODO: VipDiscount, BigOrderDiscount, DoubleDayDiscount

public class DiscountEngine(IEnumerable<IDiscountStrategy> strategies)
{
    public DiscountResult Best(Cart cart) => throw new NotImplementedException();
}
```

### Unit test cần vượt qua

```csharp
using Strategy.Discounts;
using Xunit;

public class DiscountTests
{
    private static readonly DiscountEngine Engine = new(
        [new VipDiscount(), new BigOrderDiscount(), new DoubleDayDiscount()]);

    [Theory]
    [InlineData(1_000_000, true, 3, 5, "Vip", 100_000)]
    [InlineData(600_000, false, 3, 5, "BigOrder", 50_000)]
    [InlineData(1_000_000, false, 12, 12, "DoubleDay", 100_000)]
    [InlineData(1_000_000, true, 12, 12, "Vip", 100_000)]
    [InlineData(100_000, false, 3, 5, "None", 0)]
    public void Chon_khuyen_mai_tot_nhat(
        int subtotal, bool vip, int month, int day, string name, int amount)
    {
        var cart = new Cart(subtotal, vip, new DateOnly(2026, month, day));
        Assert.Equal(new DiscountResult(name, amount), Engine.Best(cart));
    }

    private class Huge : IDiscountStrategy
    {
        public string Name => "Huge";
        public decimal GetDiscount(Cart cart) => 999_999m;
    }

    [Fact]
    public void Khong_giam_qua_gia_tri_gio()
    {
        var cart = new Cart(10_000m, false, new DateOnly(2026, 3, 5));
        Assert.Equal(10_000m, new DiscountEngine([new Huge()]).Best(cart).Amount);
    }
}
```

### Thử thách thêm

- Thêm mã giảm giá theo voucher mà không sửa `DiscountEngine`, kèm test.
- Cho phép cộng dồn khuyến mãi: tách quy tắc “chọn tốt nhất” và “cộng dồn” thành một strategy thứ hai.

### Lời giải tham khảo

Hãy tự làm trước khi xem.

```csharp
public class VipDiscount : IDiscountStrategy
{
    public string Name => "Vip";
    public decimal GetDiscount(Cart c) => c.IsVip ? c.Subtotal * 0.10m : 0m;
}

public class BigOrderDiscount : IDiscountStrategy
{
    public string Name => "BigOrder";
    public decimal GetDiscount(Cart c) => c.Subtotal >= 500_000m ? 50_000m : 0m;
}

public class DoubleDayDiscount : IDiscountStrategy
{
    public string Name => "DoubleDay";
    public decimal GetDiscount(Cart c) =>
        c.Date.Day == c.Date.Month ? Math.Min(c.Subtotal * 0.15m, 100_000m) : 0m;
}

public class DiscountEngine(IEnumerable<IDiscountStrategy> strategies)
{
    public DiscountResult Best(Cart cart) =>
        strategies
            .Select(s => new DiscountResult(s.Name, Math.Min(s.GetDiscount(cart), cart.Subtotal)))
            .Where(r => r.Amount > 0)
            .OrderByDescending(r => r.Amount) // sắp xếp ổn định: giữ thứ tự đăng ký
            .FirstOrDefault() ?? new DiscountResult("None", 0m);
}
```
