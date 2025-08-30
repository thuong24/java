using System.Net.Http.Headers;
using System.Text.Json;
using System.Text;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using Microsoft.AspNetCore.Mvc.Rendering;
using static WebFreshMart.Pages.Admin.ManufacturersModel;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class ManufacturersCreateModel : PageModel
    {
        private readonly HttpClient _httpClient;
        [BindProperty]
        public CreateManufacturersDto Manufacturer { get; set; } = new();

        public ManufacturersCreateModel(IHttpClientFactory httpClientFactory)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
        }

        public async Task<IActionResult> OnGetAsync()
        {
            var response = await _httpClient.GetAsync("manufacturers/n");
            response.EnsureSuccessStatusCode();
            var manufacturers = JsonSerializer.Deserialize<List<ManufacturerDto>>(await response.Content.ReadAsStringAsync(), new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<ManufacturerDto>();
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

            var content = new StringContent(JsonSerializer.Serialize(Manufacturer, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase }), Encoding.UTF8, "application/json");
            var response = await _httpClient.PostAsync("manufacturers", content);
            if (response.IsSuccessStatusCode)
            {
                return RedirectToPage("/Admin/Manufacturers");
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                ModelState.AddModelError(string.Empty, $"Không thể tạo nhà sản xuất. Lỗi: {error}");
            }
            return Page();
        }
        public class CreateManufacturersDto
        {
            public string Name { get; set; }
        }
    }
}
