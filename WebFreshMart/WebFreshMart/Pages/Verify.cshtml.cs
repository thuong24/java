using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Json;
using System.Text.Json;
using System.Text;

namespace WebFreshMart.Pages
{
    public class VerifyModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public VerifyModel(IHttpClientFactory httpClientFactory)
        {
            _httpClientFactory = httpClientFactory;
        }

        [BindProperty(SupportsGet = true)]
        public string email { get; set; }

        [BindProperty]
        public string verificationCode { get; set; }

        public string Message { get; set; }

        public void OnGet() { }

        // Xác thực tài khoản
        public async Task<IActionResult> OnPostAsync()
        {
            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080");

            var verifyRequest = new
            {
                email = email,
                verificationCode = verificationCode
            };

            var options = new JsonSerializerOptions
            {
                PropertyNamingPolicy = JsonNamingPolicy.CamelCase
            };

            var json = JsonSerializer.Serialize(verifyRequest, options);
            var content = new StringContent(json, Encoding.UTF8, "application/json");

            var response = await client.PostAsync("/api/v1/auth/verify", content);

            if (response.IsSuccessStatusCode)
            {
                TempData["Message"] = "Xác thực thành công. Bạn có thể đăng nhập.";
                return RedirectToPage("/Login");
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                Message = $"Xác thực thất bại: {error}";
                return Page();
            }
        }

        // Gửi lại mã xác minh
        public async Task<IActionResult> OnPostResendAsync()
        {
            if (string.IsNullOrWhiteSpace(email))
            {
                Message = "Vui lòng nhập email để gửi lại mã.";
                return Page();
            }

            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080");

            var response = await client.GetAsync($"/api/v1/auth/resend-code?email={Uri.EscapeDataString(email)}");

            if (response.IsSuccessStatusCode)
            {
                Message = "Mã xác minh đã được gửi lại đến email của bạn.";
            }
            else
            {
                var error = await response.Content.ReadAsStringAsync();
                Message = $"Không thể gửi lại mã: {error}";
            }

            return Page();
        }
    }
}
