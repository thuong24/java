using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Threading.Tasks;
using Microsoft.Extensions.Logging;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class BlogsCreateModel : PageModel
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<BlogsCreateModel> _logger;

        public BlogsCreateModel(IHttpClientFactory httpClientFactory, ILogger<BlogsCreateModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            _logger = logger;
        }

        [BindProperty]
        public BlogDto Blog { get; set; } = new BlogDto();

        [BindProperty]
        public IFormFile Image { get; set; }

        public IActionResult OnGet()
        {
            var token = Request.Cookies["AuthToken"];
            var userId = Request.Cookies["UserId"];
            if (string.IsNullOrEmpty(token) || string.IsNullOrEmpty(userId))
            {
                _logger.LogWarning("No JWT token or UserId found in cookie");
                return RedirectToPage("/Login");
            }

            return Page();
        }

        public async Task<IActionResult> OnPostAsync()
        {
            _logger.LogInformation("OnPostAsync called at {Time}", DateTime.Now);

            if (!ModelState.IsValid)
            {
                _logger.LogWarning("ModelState is invalid: {Errors}", ModelState.Values.SelectMany(v => v.Errors).Select(e => e.ErrorMessage));
                return Page();
            }

            // Lấy token và userId từ cookie
            var token = Request.Cookies["AuthToken"];
            var userId = Request.Cookies["UserId"];
            if (string.IsNullOrEmpty(token) || string.IsNullOrEmpty(userId))
            {
                _logger.LogWarning("No JWT token or UserId found in cookie");
                return RedirectToPage("/Login");
            }

            // Gán userId từ cookie vào BlogDto
            if (long.TryParse(userId, out var parsedUserId))
            {
                Blog.UserId = parsedUserId;
            }
            else
            {
                _logger.LogError("Invalid UserId format in cookie: {UserId}", userId);
                TempData["Error"] = "ID người dùng không hợp lệ.";
                return Page();
            }

            // Kiểm tra binding
            _logger.LogInformation("Blog: Title={Title}, Content={Content}, UserId={UserId}, Image={ImageName}",
                Blog.Title, Blog.Content, Blog.UserId, Image?.FileName);

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            // Tạo multipart/form-data
            using var formData = new MultipartFormDataContent();

            // Chuyển BlogDto sang JSON (chỉ gửi các trường cần thiết)
            var requestDto = new
            {
                title = Blog.Title,
                content = Blog.Content,
                userId = Blog.UserId
            };
            var blogJson = JsonSerializer.Serialize(requestDto, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase });
            _logger.LogInformation("Serialized Blog JSON: {Json}", blogJson);
            formData.Add(new StringContent(blogJson, Encoding.UTF8, "application/json"), "blog");

            // Thêm file ảnh nếu có
            if (Image != null && Image.Length > 0)
            {
                _logger.LogInformation("Adding image: {FileName}, Size={Size}, ContentType={ContentType}",
                    Image.FileName, Image.Length, Image.ContentType);
                var streamContent = new StreamContent(Image.OpenReadStream());
                streamContent.Headers.ContentType = new MediaTypeHeaderValue(Image.ContentType);
                formData.Add(streamContent, "image", Image.FileName);
            }

            // Gửi POST sang backend
            try
            {
                _logger.LogInformation("Sending POST request to /blogs");
                var response = await _httpClient.PostAsync("blogs", formData);

                _logger.LogInformation("Response Status: {StatusCode}, Reason: {Reason}", (int)response.StatusCode, response.ReasonPhrase);

                if (response.IsSuccessStatusCode)
                {
                    var responseContent = await response.Content.ReadAsStringAsync();
                    _logger.LogInformation("Response Content: {Content}", responseContent);
                    TempData["Success"] = "Tạo bài viết thành công!";
                    return RedirectToPage("/Admin/Blogs");
                }
                else
                {
                    var errorResponse = await response.Content.ReadAsStringAsync();
                    _logger.LogError("Failed to create blog: {Error}", errorResponse);
                    var error = JsonSerializer.Deserialize<ErrorResponse>(errorResponse, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                    string errorMessage = error?.Loi ?? "Không thể tạo bài viết.";
                    if (response.StatusCode == System.Net.HttpStatusCode.BadRequest)
                    {
                        errorMessage = error?.ChiTiet != null && error.ChiTiet.ContainsKey("title") ? error.ChiTiet["title"] :
                                       error?.ChiTiet != null && error.ChiTiet.ContainsKey("content") ? error.ChiTiet["content"] :
                                       error?.ChiTiet != null && error.ChiTiet.ContainsKey("image") ? error.ChiTiet["image"] :
                                       errorMessage;
                    }
                    TempData["Error"] = errorMessage;
                    return Page();
                }
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError(ex, "Failed to create blog.");
                TempData["Error"] = "Đã xảy ra lỗi khi tạo bài viết. Vui lòng thử lại sau.";
                return Page();
            }
        }
    }
}