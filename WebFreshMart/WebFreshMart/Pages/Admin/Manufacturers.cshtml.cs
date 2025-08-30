using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using Microsoft.Extensions.Logging;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class ManufacturersModel : PageModel
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<ManufacturersModel> _logger;

        public List<ManufacturerDto> Manufacturers { get; set; } = new();

        public ManufacturersModel(IHttpClientFactory httpClientFactory, ILogger<ManufacturersModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            _logger = logger;
        }

        public async Task OnGetAsync()
        {
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                Response.Redirect("/Login");
                return;
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            try
            {
                var response = await _httpClient.GetAsync("manufacturers/n");
                response.EnsureSuccessStatusCode();
                var content = await response.Content.ReadAsStringAsync();
                _logger.LogInformation("Fetched manufacturers: {Content}", content);
                Manufacturers = JsonSerializer.Deserialize<List<ManufacturerDto>>(content, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<ManufacturerDto>();
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError(ex, "Failed to fetch manufacturers list.");
                ModelState.AddModelError(string.Empty, "Không thể tải danh sách nhà sản xuất.");
            }
        }

        public async Task<IActionResult> OnPostDeleteAsync(int id)
        {
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogWarning("No JWT token found in cookie");
                return RedirectToPage("/Login");
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            _logger.LogInformation("Attempting to delete manufacturer with id: {Id}", id);
            var response = await _httpClient.DeleteAsync($"manufacturers/{id}");
            if (response.IsSuccessStatusCode)
            {
                _logger.LogInformation("Successfully deleted manufacturer with id: {Id}", id);
                TempData["Success"] = "Xóa nhà sản xuất thành công!";
                return RedirectToPage();
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                _logger.LogError("Failed to delete manufacturer {Id}. Status: {StatusCode}, Error: {Error}", id, (int)response.StatusCode, error);
                // Kiểm tra lỗi khóa ngoại hoặc lỗi khác
                if (error.Contains("foreign key constraint fails"))
                {
                    TempData["Error"] = "Không thể xóa nhà sản xuất vì có sản phẩm liên quan. Vui lòng xóa hoặc cập nhật các sản phẩm liên quan trước.";
                }
                else
                {
                    TempData["Error"] = $"Không thể xóa nhà sản xuất. Lỗi: {error}";
                }
            }
            return RedirectToPage(); // Giữ redirect để hiển thị thông báo
        }

        public class ManufacturerDto
        {
            public int ManufacturerId { get; set; }
            public string Name { get; set; }
        }
    }
}