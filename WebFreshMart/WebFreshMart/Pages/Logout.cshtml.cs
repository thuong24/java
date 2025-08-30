using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Threading.Tasks;

namespace WebFreshMart.Pages
{
    public class LogoutModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public LogoutModel(IHttpClientFactory httpClientFactory)
        {
            _httpClientFactory = httpClientFactory;
        }

        public async Task<IActionResult> OnGetAsync()
        {
            var token = Request.Cookies["AuthToken"];

            if (!string.IsNullOrEmpty(token))
            {
                var client = _httpClientFactory.CreateClient();
                client.BaseAddress = new Uri("http://localhost:8080");
                client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

                try
                {
                    var response = await client.PostAsync("/api/v1/auth/logout", null);
                    if (response.IsSuccessStatusCode)
                    {
                        TempData["Message"] = "Đăng xuất thành công!";
                    }
                    else
                    {
                        TempData["Error"] = "Đã xảy ra lỗi khi gọi API đăng xuất.";
                    }
                }
                catch (Exception ex)
                {
                    TempData["Error"] = $"Đã xảy ra lỗi khi đăng xuất: {ex.Message}";
                }
            }

            // Xóa cookie
            Response.Cookies.Delete("AuthToken");
            Response.Cookies.Delete("UserId");

            return RedirectToPage("/Login");
        }
    }
}