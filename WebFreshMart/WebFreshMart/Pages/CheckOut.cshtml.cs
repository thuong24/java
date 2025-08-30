using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using static WebFreshMart.Pages.CartModel;

namespace WebFreshMart.Pages
{
    public class CheckOutModel : PageModel
    {
		private readonly HttpClient _httpClient;
        private readonly ILogger<CheckOutModel> _logger;
        public CheckOutModel(IHttpClientFactory httpClientFactory, ILogger<CheckOutModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _logger = logger;
        }

        public CartViewModel Cart { get; set; } = new();
        public List<CouponDto> Coupons { get; set; } = new();
        public string PaymentStatus { get; set; }
        public string AuthToken { get; set; } = "";
        public CouponApplicationResult CouponResult { get; set; }
        [BindProperty]
        public CouponApplicationRequest CouponInput { get; set; } = new();
        public async Task OnGetAsync()
        {
            // Đọc query param paymentStatus
            PaymentStatus = Request.Query["paymentStatus"]; // 🔥 Sửa đúng key: paymentStatus

            AuthToken = Request.Cookies["AuthToken"];
            var sessionId = Request.Cookies["sessionId"];
            var UserId = Request.Cookies["UserId"];

            // Lấy giỏ hàng từ API
            var response = await _httpClient.GetAsync(
                $"http://localhost:8080/api/v1/carts?userId={UserId}&sessionId={sessionId}"
            );

            if (response.IsSuccessStatusCode)
            {
                var json = await response.Content.ReadAsStringAsync();
                Cart = JsonSerializer.Deserialize<CartViewModel>(json, new JsonSerializerOptions
                {
                    PropertyNameCaseInsensitive = true
                });
            }
            else
            {
                Cart = new CartViewModel();
            }
            var couponResponse = await _httpClient.GetAsync("http://localhost:8080/api/v1/coupons/n");
            if (couponResponse.IsSuccessStatusCode)
            {
                var couponJson = await couponResponse.Content.ReadAsStringAsync();
                Coupons = JsonSerializer.Deserialize<List<CouponDto>>(couponJson, new JsonSerializerOptions
                {
                    PropertyNameCaseInsensitive = true
                });
            }
            else
            {
                Coupons = new List<CouponDto>();
            }
        }

        public async Task<IActionResult> OnPostApplyCouponAsync()
        {
            _logger.LogInformation("OnPostApplyCouponAsync: CouponInput={CouponInput}", JsonSerializer.Serialize(CouponInput));

            if (!ModelState.IsValid || string.IsNullOrEmpty(CouponInput.Code))
            {
                _logger.LogWarning("Invalid ModelState or empty CouponInput.Code");
                ModelState.AddModelError("CouponInput.Code", "Vui lòng nhập mã giảm giá.");
                TempData["CouponCode"] = CouponInput.Code; // Lưu lại mã để hiển thị
                await OnGetAsync();
                return Page();
            }

            if (CouponInput.OrderTotal <= 0)
            {
                _logger.LogWarning("Invalid CouponInput.OrderTotal: {OrderTotal}", CouponInput.OrderTotal);
                ModelState.AddModelError(string.Empty, "Tổng giá trị đơn hàng không hợp lệ.");
                TempData["CouponCode"] = CouponInput.Code;
                await OnGetAsync();
                return Page();
            }

            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            _httpClient.DefaultRequestHeaders.Add("Accept", "application/json");
            AuthToken = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(AuthToken))
            {
                _logger.LogError("AuthToken is missing");
                ModelState.AddModelError(string.Empty, "Vui lòng đăng nhập để áp dụng mã giảm giá.");
                TempData["CouponCode"] = CouponInput.Code;
                await OnGetAsync();
                return Page();
            }
            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", AuthToken);

            try
            {
                _logger.LogInformation("Sending apply coupon request: {Request}", JsonSerializer.Serialize(CouponInput));
                var requestContent = new StringContent(
                    JsonSerializer.Serialize(CouponInput),
                    System.Text.Encoding.UTF8,
                    "application/json"
                );
                var response = await _httpClient.PostAsync("coupons/apply", requestContent);
                var content = await response.Content.ReadAsStringAsync();
                _logger.LogInformation("Apply coupon response: StatusCode={StatusCode}, Content={Content}", response.StatusCode, content);

                if (!response.IsSuccessStatusCode)
                {
                    _logger.LogWarning("Apply coupon failed: StatusCode={StatusCode}, Content={Content}", response.StatusCode, content);
                    ModelState.AddModelError(string.Empty, $"Lỗi khi áp dụng mã giảm giá: {content}");
                    TempData["CouponCode"] = CouponInput.Code;
                    await OnGetAsync();
                    return Page();
                }

                CouponResult = JsonSerializer.Deserialize<CouponApplicationResult>(
                    content,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
                );

                if (CouponResult == null || !CouponResult.IsValid)
                {
                    _logger.LogWarning("Invalid coupon result: {CouponResult}", JsonSerializer.Serialize(CouponResult));
                    ModelState.AddModelError(string.Empty, CouponResult?.Message ?? "Lỗi khi áp dụng mã giảm giá.");
                    TempData["CouponCode"] = CouponInput.Code;
                    await OnGetAsync();
                    return Page();
                }

                _logger.LogInformation("Coupon applied successfully: {CouponResult}", JsonSerializer.Serialize(CouponResult));
                TempData["Success"] = $"Áp dụng mã giảm giá thành công! Số tiền giảm: {CouponResult.DiscountAmount:N0} ₫. Tổng sau giảm: {CouponResult.DiscountedTotal:N0} ₫.";
                TempData["CouponCode"] = CouponInput.Code;
                TempData["CouponResult"] = JsonSerializer.Serialize(CouponResult);
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError("HTTP error applying coupon: {Message}", ex.Message);
                ModelState.AddModelError(string.Empty, $"Lỗi khi áp dụng mã giảm giá: {ex.Message}");
                TempData["CouponCode"] = CouponInput.Code;
            }
            catch (JsonException ex)
            {
                _logger.LogError("JSON deserialization error: {Message}", ex.Message);
                ModelState.AddModelError(string.Empty, $"Lỗi khi xử lý dữ liệu: {ex.Message}");
                TempData["CouponCode"] = CouponInput.Code;
            }
            catch (Exception ex)
            {
                _logger.LogError("Unexpected error: {Message}", ex.Message);
                ModelState.AddModelError(string.Empty, $"Lỗi không xác định: {ex.Message}");
                TempData["CouponCode"] = CouponInput.Code;
            }

            await OnGetAsync();
            return Page();
        }

        public class CouponDto
        {
            public long Id { get; set; }
            public string Code { get; set; }
            public double DiscountPercentage { get; set; }
            public double MinOrderValue { get; set; }
            public double MaxDiscountValue { get; set; }
            public DateTime ExpiresAt { get; set; }
            public int MaxUsage { get; set; }
            public int UsedCount { get; set; }
        }

        public class CouponApplicationRequest
        {
            public string Code { get; set; }
            public decimal OrderTotal { get; set; }
        }

        public class CouponApplicationResult
        {
            public string Code { get; set; }
            public decimal DiscountAmount { get; set; }
            public decimal DiscountedTotal { get; set; }
            public string Message { get; set; }
            public bool IsValid { get; set; }
        }
    }
}
