using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class CategoriesModel : PageModel
    {
        private readonly HttpClient _httpClient;
        public List<CategoryDto> Categories { get; set; } = new();

        public CategoriesModel(IHttpClientFactory httpClientFactory)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/"); // Địa chỉ API Spring Boot
        }

        public async Task OnGetAsync()
        {
            try
            {
                var response = await _httpClient.GetAsync("categories/n");
                response.EnsureSuccessStatusCode();
                var content = await response.Content.ReadAsStringAsync();
                Categories = JsonSerializer.Deserialize<List<CategoryDto>>(content, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<CategoryDto>();
            }
            catch (HttpRequestException ex)
            {
                // Xử lý lỗi (có thể thêm log hoặc thông báo)
                ModelState.AddModelError(string.Empty, "Không thể tải danh sách danh mục.");
            }
        }

        public async Task<IActionResult> OnPostDeleteAsync(int id)
        {
            // Lấy token từ cookie
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                return RedirectToPage("/Login"); // Chuyển hướng nếu không có token
            }

            // Thêm token vào header Authorization
            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            var response = await _httpClient.DeleteAsync($"categories/{id}");
            if (response.IsSuccessStatusCode)
            {
                return RedirectToPage();
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                ModelState.AddModelError(string.Empty, $"Không thể xóa danh mục. Lỗi: {error}");
            }
            return Page();
        }

        public class CategoryDto
        {
            public int Id { get; set; }
            public string Name { get; set; }
            public int? ParentId { get; set; }
        }
    }
}