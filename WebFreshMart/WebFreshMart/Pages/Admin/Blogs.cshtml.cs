using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Threading.Tasks;
using System.Collections.Generic;
using Microsoft.Extensions.Logging;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class BlogsModel : PageModel
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<BlogsModel> _logger;

        public BlogPageDto BlogPage { get; set; } = new BlogPageDto();

        public BlogsModel(IHttpClientFactory httpClientFactory, ILogger<BlogsModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            _logger = logger;
        }

        public async Task OnGetAsync(int page = 0, int size = 10)
        {
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogWarning("No JWT token found in cookie");
                Response.Redirect("/Login");
                return;
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            try
            {
                var response = await _httpClient.GetAsync($"blogs/n?page={page}&size={size}");
                response.EnsureSuccessStatusCode();
                var content = await response.Content.ReadAsStringAsync();
                _logger.LogInformation("Fetched blogs: {Content}", content);
                var pageData = JsonSerializer.Deserialize<BlogPageResponse>(content, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                BlogPage = new BlogPageDto
                {
                    Blogs = pageData.Content ?? new List<BlogDto>(),
                    CurrentPage = pageData.Pageable.PageNumber,
                    TotalPages = pageData.TotalPages,
                    PageSize = pageData.Pageable.PageSize
                };
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError(ex, "Failed to fetch blogs list.");
                TempData["Error"] = "Không thể tải danh sách bài viết.";
            }
        }

        public async Task<IActionResult> OnPostDeleteAsync(int id)
        {
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogWarning("No JWT token found in cookie");
                return RedirectToPage("/Login");
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            _logger.LogInformation("Attempting to delete blog with id: {Id}", id);
            try
            {
                var response = await _httpClient.DeleteAsync($"blogs/{id}");
                if (response.IsSuccessStatusCode)
                {
                    _logger.LogInformation("Successfully deleted blog with id: {Id}", id);
                    TempData["Success"] = "Xóa bài viết thành công!";
                }
                else
                {
                    var errorResponse = await response.Content.ReadAsStringAsync();
                    var error = JsonSerializer.Deserialize<ErrorResponse>(errorResponse, new JsonSerializerOptions { PropertyNameCaseInsensitive = true });
                    _logger.LogError("Failed to delete blog {Id}. Status: {StatusCode}, Error: {Error}", id, (int)response.StatusCode, errorResponse);
                    if (errorResponse.Contains("foreign key constraint fails"))
                    {
                        TempData["Error"] = "Không thể xóa bài viết vì có dữ liệu liên quan. Vui lòng xóa hoặc cập nhật dữ liệu liên quan trước.";
                    }
                    else
                    {
                        TempData["Error"] = error.Loi ?? "Không thể xóa bài viết.";
                    }
                }
            }
            catch (HttpRequestException ex)
            {
                _logger.LogError(ex, "Failed to delete blog {Id}.", id);
                TempData["Error"] = "Đã xảy ra lỗi khi xóa bài viết.";
            }

            return RedirectToPage();
        }
    }

    public class BlogPageDto
    {
        public List<BlogDto> Blogs { get; set; } = new List<BlogDto>();
        public int CurrentPage { get; set; }
        public int TotalPages { get; set; }
        public int PageSize { get; set; }
    }

    public class BlogDto
    {
        public int BlogId { get; set; }
        public string Title { get; set; }
        public string Content { get; set; }
        public string? ImageUrl { get; set; }
        public DateTime CreatedAt { get; set; }
        public long? UserId { get; set; }
        public int CommentCount { get; set; }
    }

    public class BlogPageResponse
    {
        public List<BlogDto> Content { get; set; }
        public PageableResponse Pageable { get; set; }
        public int TotalPages { get; set; }
        public long TotalElements { get; set; }
        public int Number { get; set; }
        public int Size { get; set; }
    }

    public class PageableResponse
    {
        public int PageNumber { get; set; }
        public int PageSize { get; set; }
        public SortResponse Sort { get; set; }
    }

    public class SortResponse
    {
        public bool Sorted { get; set; }
        public bool Unsorted { get; set; }
        public bool Empty { get; set; }
    }

}