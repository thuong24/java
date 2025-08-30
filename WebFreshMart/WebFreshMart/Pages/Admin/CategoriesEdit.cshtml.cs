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
    public class CategoriesEditModel : PageModel
    {
        private readonly HttpClient _httpClient;
        [BindProperty]
        public CategoryDto Category { get; set; } = new();
        public List<SelectListItem> ParentCategories { get; set; } = new();

        public CategoriesEditModel(IHttpClientFactory httpClientFactory)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
        }

        public async Task<IActionResult> OnGetAsync(int id)
        {
            var response = await _httpClient.GetAsync($"categories/n/{id}");
            if (!response.IsSuccessStatusCode)
            {
                return NotFound();
            }
            Category = JsonSerializer.Deserialize<CategoryDto>(await response.Content.ReadAsStringAsync(), new JsonSerializerOptions { PropertyNameCaseInsensitive = true });

            var allCategoriesResponse = await _httpClient.GetAsync("categories/n");
            allCategoriesResponse.EnsureSuccessStatusCode();
            var allCategories = JsonSerializer.Deserialize<List<CategoryDto>>(await allCategoriesResponse.Content.ReadAsStringAsync(), new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<CategoryDto>();
            ParentCategories = allCategories.Where(c => c.Id != id).Select(c => new SelectListItem { Value = c.Id.ToString(), Text = c.Name }).ToList();
            return Page();
        }

        public async Task<IActionResult> OnPostAsync(int id)
        {
            if (!ModelState.IsValid)
            {
                return Page();
            }

            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                return RedirectToPage("/Login"); // Chuyển hướng nếu không có token
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            var content = new StringContent(JsonSerializer.Serialize(Category, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase }), Encoding.UTF8, "application/json");
            var response = await _httpClient.PutAsync($"categories/{id}", content);
            if (response.IsSuccessStatusCode)
            {
                return RedirectToPage("/Admin/Categories");
            }
            ModelState.AddModelError(string.Empty, "Không thể cập nhật danh mục.");
            return Page();
        }
    }
}