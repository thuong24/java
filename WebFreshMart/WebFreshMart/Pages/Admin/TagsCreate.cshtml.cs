using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Threading.Tasks;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class TagsCreateModel : PageModel
    {
        private readonly IHttpClientFactory _clientFactory;

        public TagsCreateModel(IHttpClientFactory clientFactory)
        {
            _clientFactory = clientFactory;
        }

        [BindProperty]
        public CreateTagsDto Tags { get; set; } = new();

        public void OnGet()
        {
            Tags = new CreateTagsDto();
        }

        public async Task<IActionResult> OnPostAsync()
        {
            if (!ModelState.IsValid)
            {
                return Page();
            }

            var client = _clientFactory.CreateClient();
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                return RedirectToPage("/Login"); // Chuyển hướng nếu không có token
            }

            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
            var content = new StringContent(JsonSerializer.Serialize(Tags, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase }), Encoding.UTF8, "application/json");
            var response = await client.PostAsync("http://localhost:8080/api/v1/tags", content);
            if (response.IsSuccessStatusCode)
            {
                TempData["Success"] = "Tạo tag thành công.";
                return RedirectToPage("/Admin/Tags");
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                ModelState.AddModelError(string.Empty, $"Không thể tạo tag. Lỗi: {error}");
                return Page();
            }           
        }
        public class CreateTagsDto
        {
            public string Name { get; set; }
        }
    }
}