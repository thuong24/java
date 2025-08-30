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
    public class OrdersModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;
        private readonly ILogger<OrdersModel> _logger;

        public OrdersModel(IHttpClientFactory httpClientFactory, ILogger<OrdersModel> logger)
        {
            _httpClientFactory = httpClientFactory;
            _logger = logger;
        }

        public OrderPageDto OrderPage { get; set; } = new OrderPageDto { Orders = new List<OrderDto>() };
        public int CurrentPage { get; set; }
        public int TotalPages { get; set; }
        public int PageSize { get; set; } = 10;
        public string Sort { get; set; } = "createdAt,asc";

        public async Task<IActionResult> OnGetAsync(int page = 0, int size = 10, string sort = "createdAt,asc")
        {
            // Validate sort parameter
            if (string.IsNullOrWhiteSpace(sort) || !sort.Contains(",") ||
                !(sort.EndsWith(",asc") || sort.EndsWith(",desc")))
            {
                ModelState.AddModelError(string.Empty, "Tham số sort không hợp lệ. Vui lòng sử dụng định dạng 'field,asc' hoặc 'field,desc'.");
                return Page();
            }

            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            client.DefaultRequestHeaders.Add("Accept", "application/json");

            // Add Authorization header
            var token = Request.Cookies["AuthToken"];
            if (!string.IsNullOrEmpty(token))
            {
                client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
            }
            else
            {
                ModelState.AddModelError(string.Empty, "Không tìm thấy AuthToken. Vui lòng đăng nhập lại.");
                return Page();
            }

            try
            {
                var query = $"?page={page}&size={size}&sort={sort}";
                _logger.LogInformation($"Calling API: orders{query}");
                var response = await client.GetAsync($"orders{query}");
                response.EnsureSuccessStatusCode();
                var content = await response.Content.ReadAsStringAsync();
                _logger.LogInformation($"API response content: {content}");

                var jsonResponse = JsonSerializer.Deserialize<ResponseWrapper>(
                    content,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
                );

                if (jsonResponse == null || jsonResponse.Data == null || jsonResponse.Data.Content == null)
                {
                    ModelState.AddModelError(string.Empty, "Dữ liệu đơn hàng không hợp lệ hoặc rỗng.");
                    return Page();
                }

                OrderPage = new OrderPageDto
                {
                    Orders = jsonResponse.Data.Content,
                    CurrentPage = jsonResponse.Data.CurrentPage,
                    TotalItems = jsonResponse.Data.TotalElements,
                    TotalPages = jsonResponse.Data.TotalPages,
                    PageSize = jsonResponse.Data.Size
                };

                _logger.LogInformation($"Deserialized OrderPage: {JsonSerializer.Serialize(OrderPage, new JsonSerializerOptions { WriteIndented = true })}");

                if (OrderPage.Orders == null || !OrderPage.Orders.Any())
                {
                    ModelState.AddModelError(string.Empty, "Không có đơn hàng nào để hiển thị.");
                    return Page();
                }

                CurrentPage = OrderPage.CurrentPage;
                TotalPages = OrderPage.TotalPages;
                PageSize = OrderPage.PageSize;
                Sort = sort;
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError($"HTTP error: {ex.Message}");
                ModelState.AddModelError(string.Empty, $"Lỗi khi lấy danh sách đơn hàng: {ex.Message}");
                return Page();
            }
            catch (JsonException ex)
            {
                _logger.LogError($"JSON deserialization error: {ex.Message}");
                ModelState.AddModelError(string.Empty, $"Lỗi khi xử lý dữ liệu đơn hàng: {ex.Message}");
                return Page();
            }
            catch (Exception ex)
            {
                _logger.LogError($"Unexpected error: {ex.Message}");
                ModelState.AddModelError(string.Empty, $"Lỗi không xác định: {ex.Message}");
                return Page();
            }

            return Page();
        }

        public class ResponseWrapper
        {
            public int Code { get; set; }
            public string Message { get; set; }
            public OrderPageData Data { get; set; }
        }

        public class OrderPageData
        {
            public List<OrderDto> Content { get; set; }
            public int CurrentPage { get; set; }
            public long TotalElements { get; set; }
            public int TotalPages { get; set; }
            public int Size { get; set; }
        }

        public class OrderDto
        {
            public long OrderId { get; set; }
            public long? UserId { get; set; }
            public string Method { get; set; }
            public DateTime? CreatedAt { get; set; }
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

        public class OrderPageDto
        {
            public List<OrderDto> Orders { get; set; }
            public int CurrentPage { get; set; }
            public long TotalItems { get; set; }
            public int TotalPages { get; set; }
            public int PageSize { get; set; }
        }
    }
}