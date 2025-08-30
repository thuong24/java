using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using Microsoft.AspNetCore.Mvc.Rendering;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using static WebFreshMart.Pages.Admin.CategoriesModel;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class CategoriesCreateModel : PageModel
    {
        private readonly HttpClient _httpClient;
        [BindProperty]
        public CreateCategoryDto Category { get; set; } = new();
        public List<SelectListItem> ParentCategories { get; set; } = new();

        public CategoriesCreateModel(IHttpClientFactory httpClientFactory)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
        }

        public async Task<IActionResult> OnGetAsync()
        {
            var response = await _httpClient.GetAsync("categories/n");
            response.EnsureSuccessStatusCode();
            var categories = JsonSerializer.Deserialize<List<CategoryDto>>(await response.Content.ReadAsStringAsync(), new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<CategoryDto>();
            ParentCategories = categories.Select(c => new SelectListItem { Value = c.Id.ToString(), Text = c.Name }).ToList();
            return Page();
        }

        public async Task<IActionResult> OnPostAsync()
        {
            if (!ModelState.IsValid)
            {
                return Page();
            }

            // Lấy token từ cookie
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                return RedirectToPage("/Login"); // Chuyển hướng nếu không có token
            }

            // Thêm token vào header Authorization
            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            var content = new StringContent(JsonSerializer.Serialize(Category, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase }), Encoding.UTF8, "application/json");
            var response = await _httpClient.PostAsync("categories", content);
            if (response.IsSuccessStatusCode)
            {
                return RedirectToPage("/Admin/Categories");
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                ModelState.AddModelError(string.Empty, $"Không thể tạo danh mục. Lỗi: {error}");
            }
            return Page();
        }
        public class CreateCategoryDto
        {
            public string Name { get; set; }
            public int? ParentId { get; set; }
        }
    }
}