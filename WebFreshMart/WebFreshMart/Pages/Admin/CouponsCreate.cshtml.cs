using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Threading.Tasks;
using Microsoft.Extensions.Logging;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class CouponsCreateModel : PageModel
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<CouponsCreateModel> _logger;

        public CouponsCreateModel(IHttpClientFactory httpClientFactory, ILogger<CouponsCreateModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            _logger = logger;
        }

        [BindProperty]
        public CouponDto Coupon { get; set; } = new CouponDto();

        public IActionResult OnGet()
        {
            var token = Request.Cookies["AuthToken"];
            var userId = Request.Cookies["UserId"];
            if (string.IsNullOrEmpty(token) || string.IsNullOrEmpty(userId))
            {
                _logger.LogWarning("No JWT token or UserId found in cookie");
                return RedirectToPage("/Login");
            }

            return Page();
        }

        public async Task<IActionResult> OnPostAsync()
        {
            _logger.LogInformation("OnPostAsync called at {Time}", DateTime.Now);

            if (!ModelState.IsValid)
            {
                _logger.LogWarning("ModelState is invalid: {Errors}", ModelState.Values.SelectMany(v => v.Errors).Select(e => e.ErrorMessage));
                return Page();
            }

            var token = Request.Cookies["AuthToken"];
            var userId = Request.Cookies["UserId"];
            if (string.IsNullOrEmpty(token) || string.IsNullOrEmpty(userId))
            {
                _logger.LogWarning("No JWT token or UserId found in cookie");
                return RedirectToPage("/Login");
            }

            _logger.LogInformation("Coupon: Code={Code}, DiscountPercentage={DiscountPercentage}, MinOrderValue={MinOrderValue}, MaxDiscountValue={MaxDiscountValue}, ExpiresAt={ExpiresAt}, MaxUsage={MaxUsage}",
                Coupon.Code, Coupon.DiscountPercentage, Coupon.MinOrderValue, Coupon.MaxDiscountValue, Coupon.ExpiresAt, Coupon.MaxUsage);

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            var jsonContent = JsonSerializer.Serialize(Coupon, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase });
            var content = new StringContent(jsonContent, Encoding.UTF8, "application/json");

            try
            {
                _logger.LogInformation("Sending POST request to /coupons with content: {Content}", jsonContent);
                var response = await _httpClient.PostAsync("coupons", content);

                _logger.LogInformation("Response Status: {StatusCode}, Reason: {Reason}", (int)response.StatusCode, response.ReasonPhrase);

                if (response.IsSuccessStatusCode)
                {
                    var responseContent = await response.Content.ReadAsStringAsync();
                    _logger.LogInformation("Response Content: {Content}", responseContent);
                    TempData["Success"] = "Tạo mã giảm giá thành công!";
                    return RedirectToPage("/Admin/Coupons");
                }
                else
                {
                    var errorResponse = await response.Content.ReadAsStringAsync();
                    _logger.LogError("Failed to create coupon: {Error}", errorResponse);
                    var error = JsonSerializer.Deserialize<ErrorResponse>(errorResponse, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                    string errorMessage = error?.Loi ?? "Không thể tạo mã giảm giá.";
                    if (response.StatusCode == System.Net.HttpStatusCode.BadRequest)
                    {
                        errorMessage = error?.ChiTiet != null && error.ChiTiet.ContainsKey("code") ? error.ChiTiet["code"] :
                                       error?.ChiTiet != null && error.ChiTiet.ContainsKey("discountPercentage") ? error.ChiTiet["discountPercentage"] :
                                       error?.ChiTiet != null && error.ChiTiet.ContainsKey("minOrderValue") ? error.ChiTiet["minOrderValue"] :
                                       error?.ChiTiet != null && error.ChiTiet.ContainsKey("maxDiscountValue") ? error.ChiTiet["maxDiscountValue"] :
                                       error?.ChiTiet != null && error.ChiTiet.ContainsKey("expiresAt") ? error.ChiTiet["expiresAt"] :
                                       error?.ChiTiet != null && error.ChiTiet.ContainsKey("maxUsage") ? error.ChiTiet["maxUsage"] :
                                       errorMessage;
                    }
                    TempData["Error"] = errorMessage;
                    return Page();
                }
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError(ex, "Failed to create coupon.");
                TempData["Error"] = "Đã xảy ra lỗi khi tạo mã giảm giá. Vui lòng thử lại sau.";
                return Page();
            }
        }

        public class CouponDto
        {
            public string Code { get; set; }
            public double DiscountPercentage { get; set; }
            public double MinOrderValue { get; set; }
            public double MaxDiscountValue { get; set; }
            public DateTime ExpiresAt { get; set; }
            public int? MaxUsage { get; set; }
            public int UsedCount { get; set; }
        }

        public class ErrorResponse
        {
            public string Loi { get; set; }
            public int MaTrangThai { get; set; }
            public Dictionary<string, string> ChiTiet { get; set; }
        }
    }
}