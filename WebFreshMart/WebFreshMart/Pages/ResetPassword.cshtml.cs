using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;

namespace WebFreshMart.Pages
{
    public class ResetPasswordModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public ResetPasswordModel(IHttpClientFactory httpClientFactory)
        {
            _httpClientFactory = httpClientFactory;
        }

        [BindProperty]
        public string Email { get; set; }

        [BindProperty]
        public string VerificationCode { get; set; }

        [BindProperty]
        public string NewPassword { get; set; }

        public string Message { get; set; }
        public string ErrorMessage { get; set; }

        public void OnGet() { }

        public async Task<IActionResult> OnPostAsync()
        {
            var client = _httpClientFactory.CreateClient();
            var query = $"email={Email}&verificationCode={VerificationCode}&newPassword={NewPassword}";
            var response = await client.PutAsync($"http://localhost:8080/api/v1/auth/reset-password?{query}", null);

            if (response.IsSuccessStatusCode)
            {
                Message = "Đặt lại mật khẩu thành công.";
                return RedirectToPage("/Login");
            }
            else
            {
                ErrorMessage = "Không thể đặt lại mật khẩu. Vui lòng kiểm tra lại thông tin.";
            }

            return Page();
        }
    }
}
