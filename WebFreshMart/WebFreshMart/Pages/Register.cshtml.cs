using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Text;

namespace WebFreshMart.Pages
{
    public class RegisterModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public RegisterModel(IHttpClientFactory httpClientFactory)
        {
            _httpClientFactory = httpClientFactory;
        }

        [BindProperty]
        public string FirstName { get; set; }

        [BindProperty]
        public string LastName { get; set; }

        [BindProperty]
        public string Email { get; set; }

        [BindProperty]
        public string Password { get; set; }

        public string Message { get; set; }

        public void OnGet() { }

        public async Task<IActionResult> OnPostAsync()
        {
            if (string.IsNullOrWhiteSpace(Email) || string.IsNullOrWhiteSpace(Password))
            {
                Message = "Email và mật khẩu không được để trống.";
                return Page();
            }

            var username = $"{FirstName?.Trim()} {LastName?.Trim()}".Trim();

            var user = new RegisterUserDto
            {
                Username = username,
                Email = Email.Trim(),
                Password = Password
            };

            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080");

            var options = new JsonSerializerOptions
            {
                PropertyNamingPolicy = JsonNamingPolicy.CamelCase
            };

            var json = JsonSerializer.Serialize(user, options);
            var content = new StringContent(json, Encoding.UTF8, "application/json");

            var response = await client.PostAsync("/api/v1/auth/register", content);

            if (response.IsSuccessStatusCode)
            {
                TempData["Message"] = "Đăng ký thành công. Vui lòng kiểm tra email để xác minh.";
                return RedirectToPage("/Verify");
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                Message = $"Đăng ký thất bại: {error}";
                return Page();
            }
        }

        public class RegisterUserDto
        {
            public string Username { get; set; }
            public string Email { get; set; }
            public string Password { get; set; }
        }
    }
}
