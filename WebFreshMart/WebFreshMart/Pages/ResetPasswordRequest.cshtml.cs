using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;

namespace WebFreshMart.Pages
{
    public class ResetPasswordRequestModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public ResetPasswordRequestModel(IHttpClientFactory httpClientFactory)
        {
            _httpClientFactory = httpClientFactory;
        }

        [BindProperty]
        public string Email { get; set; }
        public string Message { get; set; }
        public string ErrorMessage { get; set; }

        public void OnGet() { }

        public async Task<IActionResult> OnPostAsync()
        {
            var client = _httpClientFactory.CreateClient();
            var response = await client.GetAsync($"http://localhost:8080/api/v1/auth/reset-password-request?email={Email}");

            if (response.IsSuccessStatusCode)
            {
                Message = "Mã xác nhận đã được gửi tới email của bạn.";
                return RedirectToPage("/ResetPassword");
            }
            else
            {
                ErrorMessage = "Không thể gửi mã. Hãy kiểm tra lại email.";
            }

            return Page();
        }
    }
}
