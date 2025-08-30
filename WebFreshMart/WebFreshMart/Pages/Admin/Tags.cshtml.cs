using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Threading.Tasks;
using System.Collections.Generic;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class TagsModel : PageModel
    {
        private readonly IHttpClientFactory _clientFactory;

        public TagsModel(IHttpClientFactory clientFactory)
        {
            _clientFactory = clientFactory;
        }

        public List<TagDto> Tags { get; set; } = new List<TagDto>();

        public async Task OnGetAsync()
        {
            var client = _clientFactory.CreateClient();
            var response = await client.GetAsync("http://localhost:8080/api/v1/tags/n");

            if (response.IsSuccessStatusCode)
            {
                var json = await response.Content.ReadAsStringAsync();
                Tags = JsonSerializer.Deserialize<List<TagDto>>(json, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
            }
            else
            {
                TempData["Error"] = "Không thể tải danh sách tag.";
            }
        }

        public async Task<IActionResult> OnPostDeleteAsync(int id)
        {
            var client = _clientFactory.CreateClient();
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                return RedirectToPage("/Login"); // Chuyển hướng nếu không có token
            }

            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
            var response = await client.DeleteAsync($"http://localhost:8080/api/v1/tags/{id}");

            if (response.IsSuccessStatusCode)
            {
                TempData["Success"] = "Xóa tag thành công.";
            }
            else
            {
                var errorContent = await response.Content.ReadAsStringAsync();
                var error = JsonSerializer.Deserialize<ErrorResponse>(errorContent, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                TempData["Error"] = error.Loi ?? "Không thể xóa tag.";
            }

            return RedirectToPage();
        }
    }

    // Lớp DTO để ánh xạ dữ liệu từ API
    public class TagDto
    {
        public int Id { get; set; }
        public string Name { get; set; }
    }

    // Lớp phụ để xử lý phản hồi lỗi từ API
    public class ErrorResponse
    {
        public string Loi { get; set; }
        public Dictionary<string, string> ChiTiet { get; set; }
        public int MaTrangThai { get; set; }
    }
}