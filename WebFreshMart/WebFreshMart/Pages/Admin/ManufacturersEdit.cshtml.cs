using System.Net.Http.Headers;
using System.Text.Json;
using System.Text;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using static WebFreshMart.Pages.Admin.ManufacturersCreateModel;
using static WebFreshMart.Pages.Admin.ManufacturersModel;
using Microsoft.AspNetCore.Mvc.Rendering;
using static WebFreshMart.Pages.Admin.CategoriesModel;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class ManufacturersEditModel : PageModel
    {
        private readonly HttpClient _httpClient;
        [BindProperty]
        public CreateManufacturersDto Manufacturer { get; set; } = new();

        public ManufacturersEditModel(IHttpClientFactory httpClientFactory)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
        }

        public async Task<IActionResult> OnGetAsync(int id)
        {
            var response = await _httpClient.GetAsync($"manufacturers/n/{id}");
            if (response.IsSuccessStatusCode)
            {
                var content = await response.Content.ReadAsStringAsync();
                var manufacturerData = JsonSerializer.Deserialize<ManufacturerDto>(content,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                if (manufacturerData != null)
                {
                    // Ánh xạ từ ManufacturerDto sang CreateManufacturersDto
                    Manufacturer = new CreateManufacturersDto
                    {
                        ManufacturerId = manufacturerData.ManufacturerId,
                        Name = manufacturerData.Name
                    };
                }
                else
                {
                    return NotFound();
                }
                return Page();
            }
            else
            {
                var errorContent = await response.Content.ReadAsStringAsync();
                ModelState.AddModelError(string.Empty, $"Không thể tải thông tin nhà sản xuất. Lỗi: {errorContent}");
                return Page();
            }
        }

        public async Task<IActionResult> OnPostAsync(int id)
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
            var response = await _httpClient.PutAsync($"manufacturers/{id}", content);
            if (response.IsSuccessStatusCode)
            {
                return RedirectToPage("/Admin/Manufacturers");
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                ModelState.AddModelError(string.Empty, $"Không thể sửa nhà sản xuất. Lỗi: {error}");
            }
            return Page();
        }
        public class CreateManufacturersDto
        {
            public int ManufacturerId { get; set; }
            public string Name { get; set; }
        }
    }
}
