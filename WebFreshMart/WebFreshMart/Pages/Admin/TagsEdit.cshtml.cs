using System.Net.Http.Headers;
using System.Text.Json;
using System.Text;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class TagsEditModel : PageModel
    {
        private readonly HttpClient _httpClient;
        [BindProperty]
        public CreateTagsDto Tag { get; set; } = new();

        public TagsEditModel(IHttpClientFactory httpClientFactory)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
        }

        public async Task<IActionResult> OnGetAsync(int id)
        {
            var response = await _httpClient.GetAsync($"tags/n/{id}");
            if (response.IsSuccessStatusCode)
            {
                var content = await response.Content.ReadAsStringAsync();
                var tagData = JsonSerializer.Deserialize<TagDto>(content,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                if (tagData != null)
                {
                    // Ánh xạ từ ManufacturerDto sang CreateManufacturersDto
                    Tag = new CreateTagsDto
                    {
                        Id = tagData.Id,
                        Name = tagData.Name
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
                ModelState.AddModelError(string.Empty, $"Không thể tải thông tin tag. Lỗi: {errorContent}");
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

            var content = new StringContent(JsonSerializer.Serialize(Tag, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase }), Encoding.UTF8, "application/json");
            var response = await _httpClient.PutAsync($"tags/{id}", content);
            if (response.IsSuccessStatusCode)
            {
                return RedirectToPage("/Admin/Tags");
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                ModelState.AddModelError(string.Empty, $"Không thể sửa tag. Lỗi: {error}");
            }
            return Page();
        }
        public class CreateTagsDto
        {
            public int Id { get; set; }
            public string Name { get; set; }
        }
    }
}
