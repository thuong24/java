using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class UsersEditModel : PageModel
    {
        [BindProperty(SupportsGet = true, Name = "id")]
        public long UserId { get; set; }

        public IActionResult OnGet()
        {
            // Không cần logic lấy dữ liệu ở đây vì sẽ dùng AJAX
            return Page();
        }
    }
}