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
    public class CouponsEditModel : PageModel
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<CouponsEditModel> _logger;

        public CouponsEditModel(IHttpClientFactory httpClientFactory, ILogger<CouponsEditModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            _logger = logger;
        }

        [BindProperty]
        public CouponDto Coupon { get; set; } = new CouponDto();

        public async Task<IActionResult> OnGetAsync(long id)
        {
            var token = Request.Cookies["AuthToken"];
            var userId = Request.Cookies["UserId"];
            if (string.IsNullOrEmpty(token) || string.IsNullOrEmpty(userId))
            {
                _logger.LogWarning("No JWT token or UserId found in cookie");
                return RedirectToPage("/Login");
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            try
            {
                var response = await _httpClient.GetAsync($"coupons/n/{id}");
                if (response.IsSuccessStatusCode)
                {
                    var content = await response.Content.ReadAsStringAsync();
                    _logger.LogInformation("Fetched coupon: {Content}", content);
                    Coupon = JsonSerializer.Deserialize<CouponDto>(content, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                    return Page();
                }
                else
                {
                    var errorResponse = await response.Content.ReadAsStringAsync();
                    _logger.LogError("Failed to fetch coupon {Id}: {Error}", id, errorResponse);
                    TempData["Error"] = "Không tìm thấy mã giảm giá.";
                    return RedirectToPage("/Admin/Coupons");
                }
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError(ex, "Failed to fetch coupon {Id}.", id);
                TempData["Error"] = "Đã xảy ra lỗi khi tải mã giảm giá.";
                return RedirectToPage("/Admin/Coupons");
            }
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

            _logger.LogInformation("Coupon: Id={Id}, Code={Code}, DiscountPercentage={DiscountPercentage}, MinOrderValue={MinOrderValue}, MaxDiscountValue={MaxDiscountValue}, ExpiresAt={ExpiresAt}, MaxUsage={MaxUsage}, UsedCount={UsedCount}",
                Coupon.Id, Coupon.Code, Coupon.DiscountPercentage, Coupon.MinOrderValue, Coupon.MaxDiscountValue, Coupon.ExpiresAt, Coupon.MaxUsage, Coupon.UsedCount);

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            var jsonContent = JsonSerializer.Serialize(Coupon, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase });
            var content = new StringContent(jsonContent, Encoding.UTF8, "application/json");

            try
            {
                _logger.LogInformation("Sending PUT request to /coupons/{Id} with content: {Content}", Coupon.Id, jsonContent);
                var response = await _httpClient.PutAsync($"coupons/{Coupon.Id}", content);

                _logger.LogInformation("Response Status: {StatusCode}, Reason: {Reason}", (int)response.StatusCode, response.ReasonPhrase);

                if (response.IsSuccessStatusCode)
                {
                    var responseContent = await response.Content.ReadAsStringAsync();
                    _logger.LogInformation("Response Content: {Content}", responseContent);
                    TempData["Success"] = "Cập nhật mã giảm giá thành công!";
                    return RedirectToPage("/Admin/Coupons");
                }
                else
                {
                    var errorResponse = await response.Content.ReadAsStringAsync();
                    _logger.LogError("Failed to update coupon: {Error}", errorResponse);
                    var error = JsonSerializer.Deserialize<ErrorResponse>(errorResponse, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                    string errorMessage = error?.Loi ?? "Không thể cập nhật mã giảm giá.";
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
                _logger.LogError(ex, "Failed to update coupon {Id}.", Coupon.Id);
                TempData["Error"] = "Đã xảy ra lỗi khi cập nhật mã giảm giá. Vui lòng thử lại sau.";
                return Page();
            }
        }

        public class CouponDto
        {
            public long Id { get; set; }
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