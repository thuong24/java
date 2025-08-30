using System;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Threading.Tasks;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class OrderDetailsModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;
        private readonly ILogger<OrderDetailsModel> _logger;

        public OrderDetailsModel(IHttpClientFactory httpClientFactory, ILogger<OrderDetailsModel> logger)
        {
            _httpClientFactory = httpClientFactory;
            _logger = logger;
        }

        public OrderDto Order { get; set; }

        public async Task<IActionResult> OnGetAsync(int id)
        {
            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            client.DefaultRequestHeaders.Add("Accept", "application/json");

            // Add Authorization header
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogWarning("AuthToken cookie is missing.");
                ModelState.AddModelError(string.Empty, "Không tìm thấy AuthToken. Vui lòng đăng nhập lại.");
                return RedirectToPage("/Login");
            }
            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            try
            {
                var response = await client.GetAsync($"orders/{id}");
                var content = await response.Content.ReadAsStringAsync();

                if (!response.IsSuccessStatusCode)
                {
                    ModelState.AddModelError(string.Empty, $"Lỗi khi lấy chi tiết đơn hàng: HTTP {response.StatusCode}");
                    return Page();
                }

                // Deserialize directly to OrderDto
                Order = JsonSerializer.Deserialize<OrderDto>(
                    content,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
                );

                if (Order == null)
                {
                    ModelState.AddModelError(string.Empty, "Không tìm thấy đơn hàng.");
                    return Page();
                }

            }
            catch (HttpRequestException ex)
            {
                ModelState.AddModelError(string.Empty, $"Lỗi khi lấy chi tiết đơn hàng: {ex.Message}");
                return Page();
            }
            catch (JsonException ex)
            {
                ModelState.AddModelError(string.Empty, $"Lỗi khi xử lý dữ liệu đơn hàng: {ex.Message}");
                return Page();
            }
            catch (Exception ex)
            {
                ModelState.AddModelError(string.Empty, $"Lỗi không xác định: {ex.Message}");
                return Page();
            }

            return Page();
        }

        public async Task<IActionResult> OnPostUpdateStatusAsync(int id, string status)
        {
            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            client.DefaultRequestHeaders.Add("Accept", "application/json");
            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", Request.Cookies["AuthToken"]);

            try
            {
                _logger.LogInformation($"Calling API: PUT orders/{id}/status with status: {status}");
                var requestBody = new { status };
                var content = new StringContent(
                    JsonSerializer.Serialize(requestBody),
                    System.Text.Encoding.UTF8,
                    "application/json"
                );

                var response = await client.PutAsync($"orders/{id}/status", content);
                _logger.LogInformation($"API response status: {response.StatusCode}");
                var responseContent = await response.Content.ReadAsStringAsync();
                _logger.LogInformation($"API response content: {responseContent}");

                if (!response.IsSuccessStatusCode)
                {
                    ModelState.AddModelError(string.Empty, $"Lỗi khi cập nhật trạng thái đơn hàng: HTTP {response.StatusCode}");
                    // Reload order details to display current state
                    return await OnGetAsync(id);
                }

                Order = JsonSerializer.Deserialize<OrderDto>(
                    responseContent,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
                );

                TempData["Success"] = "Cập nhật trạng thái đơn hàng thành công.";
                return Page();
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError($"HTTP error: {ex.Message}");
                ModelState.AddModelError(string.Empty, $"Lỗi khi cập nhật trạng thái đơn hàng: {ex.Message}");
                return await OnGetAsync(id);
            }
            catch (JsonException ex)
            {
                _logger.LogError($"JSON deserialization error: {ex.Message}");
                ModelState.AddModelError(string.Empty, $"Lỗi khi xử lý dữ liệu đơn hàng: {ex.Message}");
                return await OnGetAsync(id);
            }
            catch (Exception ex)
            {
                _logger.LogError($"Unexpected error: {ex.Message}");
                ModelState.AddModelError(string.Empty, $"Lỗi không xác định: {ex.Message}");
                return await OnGetAsync(id);
            }
        }
        public class OrderDto
        {
            public long OrderId { get; set; }
            public long? UserId { get; set; }
            public string Method { get; set; }
            public DateTime? CreatedAt { get; set; }
            public DateTime? DeliveredAt { get; set; }
            public string Status { get; set; }
            public string PaymentStatus { get; set; }
            public decimal TotalAmount { get; set; }
            public string ShippingAddress { get; set; }
            public string OrderNotes { get; set; }
            public List<OrderItemDto> OrderItems { get; set; } = new();
        }

        public class OrderItemDto
        {
            public long OrderItemId { get; set; }
            public long ProductId { get; set; }
            public long OrderId { get; set; }
            public decimal UnitPrice { get; set; }
            public int Quantity { get; set; }
        }
    }
}